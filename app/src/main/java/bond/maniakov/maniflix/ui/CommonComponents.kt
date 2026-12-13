package bond.maniakov.maniflix.ui

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bond.maniakov.maniflix.R
import bond.maniakov.maniflix.data.AppPreferences
import bond.maniakov.maniflix.data.AppState
import bond.maniakov.maniflix.data.ManiFlixApi
import bond.maniakov.maniflix.data.SeasonalThemeManager
import bond.maniakov.maniflix.data.SurfaceStyle
import bond.maniakov.maniflix.model.MovieItem
import bond.maniakov.maniflix.ui.theme.ManiFlixColors
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap

object PosterImageCache {
    private const val MAX_CACHE_BYTES = 64 * 1024 * 1024
    private val loaderScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val memoryCache = object : LruCache<String, ImageBitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            return (value.width * value.height * 4).coerceAtLeast(1)
        }
    }
    private val inflightLoads = ConcurrentHashMap<String, CompletableDeferred<ImageBitmap?>>()

    private fun keyFor(url: String, maxWidthPx: Int, maxHeightPx: Int): String =
        "$url#${maxWidthPx}x$maxHeightPx"

    fun get(url: String, maxWidthPx: Int, maxHeightPx: Int): ImageBitmap? {
        if (url.isBlank()) return null
        return synchronized(memoryCache) { memoryCache.get(keyFor(url, maxWidthPx, maxHeightPx)) }
    }

    suspend fun load(url: String, maxWidthPx: Int, maxHeightPx: Int): ImageBitmap? {
        if (url.isBlank()) return null
        val key = keyFor(url, maxWidthPx, maxHeightPx)
        get(url, maxWidthPx, maxHeightPx)?.let { return it }

        inflightLoads[key]?.let { return it.await() }

        val deferred = CompletableDeferred<ImageBitmap?>()
        val existing = inflightLoads.putIfAbsent(key, deferred)
        if (existing != null) {
            return existing.await()
        }

        loaderScope.launch {
            try {
                val decoded = fetchAndDecode(url, maxWidthPx, maxHeightPx)
                if (decoded != null) {
                    synchronized(memoryCache) { memoryCache.put(key, decoded) }
                }
                deferred.complete(decoded)
            } catch (_: Throwable) {
                deferred.complete(null)
            } finally {
                inflightLoads.remove(key, deferred)
            }
        }

        return deferred.await()
    }

    private fun fetchAndDecode(url: String, maxWidthPx: Int, maxHeightPx: Int): ImageBitmap? {
        val req = Request.Builder()
            .url(url)
            .header("Accept", "image/webp,image/avif,image/*,*/*;q=0.8")
            .get()
            .build()
        val bytes = ManiFlixApi.sharedImageOkHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            resp.body?.bytes()
        } ?: return null
        if (bytes.isEmpty()) return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (bounds.outWidth / (sampleSize * 2) >= maxWidthPx &&
            bounds.outHeight / (sampleSize * 2) >= maxHeightPx
        ) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
        }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null
        return bitmap.asImageBitmap()
    }
}

@Composable
fun CachedPosterImage(
    url: String?,
    fallbackUrl: String? = null,
    contentDescription: String?,
    contentScale: ContentScale = ContentScale.Crop,
    maxWidthPx: Int = 360,
    maxHeightPx: Int = 540,
    modifier: Modifier = Modifier
) {
    val primary = url?.trim().orEmpty()
    val fallback = fallbackUrl?.trim().orEmpty()
    val activePrimary = primary.ifBlank { fallback }
    var useFallback by remember(activePrimary, fallback) { mutableStateOf(false) }
    val resolvedUrl = if (useFallback && fallback.isNotBlank()) fallback else activePrimary

    val syncHit = remember(resolvedUrl, maxWidthPx, maxHeightPx) {
        PosterImageCache.get(resolvedUrl, maxWidthPx, maxHeightPx)
    }
    var loadedBitmap by remember(resolvedUrl, maxWidthPx, maxHeightPx) {
        mutableStateOf(syncHit)
    }

    LaunchedEffect(resolvedUrl, maxWidthPx, maxHeightPx) {
        if (loadedBitmap != null || resolvedUrl.isBlank()) return@LaunchedEffect
        val fetched = PosterImageCache.load(resolvedUrl, maxWidthPx, maxHeightPx)
        if (fetched != null) {
            loadedBitmap = fetched
        } else if (!useFallback && fallback.isNotBlank() && fallback != activePrimary) {
            useFallback = true
        }
    }

    val bmp = loadedBitmap ?: syncHit
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(ManiFlixColors.surfaceElevated())
        )
    }
}

fun triggerHaptic(haptic: HapticFeedback, strong: Boolean = false) {
    if (!AppPreferences.hapticsEnabled) return
    haptic.performHapticFeedback(
        if (strong) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
    )
}

fun formatCommentTimeAgo(timestampMs: Long): String {
    if (timestampMs <= 0L) return "vừa xong"
    val diffSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "vừa xong"
        diffSec < 3600L -> "${diffSec / 60L} phút trước"
        diffSec < 86_400L -> "${diffSec / 3600L} giờ trước"
        else -> "${diffSec / 86_400L} ngày trước"
    }
}

@Composable
fun ManiFlixBrandBadge(
    modifier: Modifier = Modifier,
    size: Dp = 30.dp
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape((size.value * 0.26f).dp)
    val seasonalUrl = if (SeasonalThemeManager.seasonalThemeEnabled) {
        SeasonalThemeManager.headerIconUrl
    } else {
        ""
    }
    val borderCol = if (seasonalUrl.isNotBlank()) {
        Color(SeasonalThemeManager.accentColorHex()).copy(alpha = 0.45f)
    } else {
        Color.White.copy(alpha = 0.16f)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Color(0xFF0E1015))
            .border(0.75.dp, borderCol, shape)
    ) {
        if (seasonalUrl.isNotBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(seasonalUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = "ManiFlix",
                placeholder = painterResource(id = R.drawable.ic_brand_default),
                error = painterResource(id = R.drawable.ic_brand_default),
                fallback = painterResource(id = R.drawable.ic_brand_default),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.ic_brand_default),
                contentDescription = "ManiFlix",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun SeasonalGreetingBanner(
    modifier: Modifier = Modifier
) {
    if (!SeasonalThemeManager.seasonalThemeEnabled) return
    val season = SeasonalThemeManager.activeSeason
    if (season.isBlank() || season.equals("none", ignoreCase = true)) return

    val uiLang = AppPreferences.uiLanguage
    val title = SeasonalThemeManager.seasonTitle(season, uiLang)
    val message = SeasonalThemeManager.resolvedGreeting(uiLang)
    val seasonAccent = Color(SeasonalThemeManager.accentColorHex(season))
    val surface = ManiFlixColors.surfaceElevated()
    val textPrimary = ManiFlixColors.textPrimary()
    val textSecondary = ManiFlixColors.textSecondary()
    val shape = RoundedCornerShape(16.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        seasonAccent.copy(alpha = 0.18f),
                        surface.copy(alpha = 0.94f)
                    )
                )
            )
            .border(0.85.dp, seasonAccent.copy(alpha = 0.48f), shape)
            .padding(horizontal = 13.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ManiFlixBrandBadge(size = 40.dp)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = AppPreferences.tr("Theo mùa", "Seasonal"),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = seasonAccent,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(seasonAccent.copy(alpha = 0.16f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
            if (message.isNotBlank()) {
                Text(
                    text = message,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun KineticSlashBadge(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    val accent = ManiFlixColors.accent()
    val shape = RoundedCornerShape((size.value * 0.28f).dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Color(0xFF121318))
            .border(0.75.dp, Color.White.copy(alpha = 0.14f), shape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = this.size.minDimension / 100f
            // Left slash
            val leftSlash = Path().apply {
                moveTo(22f * s, 69f * s)
                lineTo(33f * s, 30f * s)
                cubicTo(33.8f * s, 27.3f * s, 36.2f * s, 25.5f * s, 39f * s, 25.5f * s)
                lineTo(40.5f * s, 25.5f * s)
                cubicTo(43.2f * s, 25.5f * s, 45.2f * s, 28f * s, 44.5f * s, 30.6f * s)
                lineTo(33.5f * s, 69.5f * s)
                cubicTo(32.8f * s, 72.1f * s, 30.4f * s, 74f * s, 27.6f * s, 74f * s)
                lineTo(26.2f * s, 74f * s)
                cubicTo(23.4f * s, 74f * s, 21.3f * s, 71.6f * s, 22f * s, 69f * s)
                close()
            }
            drawPath(leftSlash, color = Color.White)

            // Right slash
            val rightSlash = Path().apply {
                moveTo(41f * s, 69f * s)
                lineTo(52f * s, 30f * s)
                cubicTo(52.8f * s, 27.3f * s, 55.2f * s, 25.5f * s, 58f * s, 25.5f * s)
                lineTo(59.5f * s, 25.5f * s)
                cubicTo(62.2f * s, 25.5f * s, 64.2f * s, 28f * s, 63.5f * s, 30.6f * s)
                lineTo(52.5f * s, 69.5f * s)
                cubicTo(51.8f * s, 72.1f * s, 49.4f * s, 74f * s, 46.6f * s, 74f * s)
                lineTo(45.2f * s, 74f * s)
                cubicTo(42.4f * s, 74f * s, 40.3f * s, 71.6f * s, 41f * s, 69f * s)
                close()
            }
            drawPath(rightSlash, color = Color.White.copy(alpha = 0.88f))

            // Accent play triangle
            val playTri = Path().apply {
                moveTo(61.5f * s, 39.8f * s)
                lineTo(77.9f * s, 48.7f * s)
                lineTo(61.5f * s, 57.6f * s)
                close()
            }
            drawPath(
                playTri,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFF6B4A), accent)
                )
            )

            // Subtle dot
            drawCircle(
                color = Color.White.copy(alpha = 0.24f),
                radius = 4.5f * s,
                center = Offset(67.5f * s, 68f * s)
            )
        }
    }
}

@Composable
fun appleGlassSurfaceModifier(
    cornerRadius: Dp = 14.dp,
    highlighted: Boolean = false
): Modifier {
    val isLight = ManiFlixColors.isLight()
    val accent = ManiFlixColors.accent()
    val surface = ManiFlixColors.surface()
    val shape = RoundedCornerShape(cornerRadius)

    val fillColor = when {
        highlighted -> accent.copy(alpha = if (isLight) 0.14f else 0.20f)
        AppPreferences.surfaceStyle == SurfaceStyle.MINIMAL -> surface
        else -> ManiFlixColors.surfaceElevated()
    }

    val borderColor = when {
        highlighted -> accent.copy(alpha = 0.85f)
        else -> ManiFlixColors.cardBorder()
    }

    return Modifier
        .clip(shape)
        .background(fillColor)
        .border(width = if (highlighted) 1.dp else 0.7.dp, color = borderColor, shape = shape)
}

@Composable
fun AmbientArtworkBackground(
    imageUrl: String?,
    oled: Boolean = AppPreferences.oledBlackEnabled,
    height: Dp = 360.dp
) {
    val bgColor = ManiFlixColors.background()
    val accent = ManiFlixColors.accent()
    val isLight = ManiFlixColors.isLight()
    val enabled = AppPreferences.ambientArtworkEnabled && !imageUrl.isNullOrBlank()
    val glowAlpha = when {
        !enabled -> if (isLight) 0.08f else if (oled) 0.07f else 0.11f
        isLight -> 0.16f
        oled -> 0.15f
        else -> 0.24f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = glowAlpha),
                        bgColor.copy(alpha = if (oled) 0.96f else 0.85f),
                        bgColor
                    ),
                    center = Offset(320f, 120f),
                    radius = 900f
                )
            )
            .background(
                Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.55f to bgColor.copy(alpha = 0.55f),
                    1.0f to bgColor
                )
            )
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MoviePosterCard(
    movie: MovieItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var menuExpanded by remember { mutableStateOf(false) }

    val cardShape = RoundedCornerShape(16.dp)
    val badgeText = movie.quality.takeIf { it.isNotBlank() }
        ?: movie.episodeCurrent.takeIf { it.isNotBlank() }
    val is4kBadge = badgeText?.let { it.contains("4K", ignoreCase = true) || it.contains("2160") } == true
    val primaryText = ManiFlixColors.textPrimary()
    val secondaryText = ManiFlixColors.textSecondary()
    val borderColor = ManiFlixColors.cardBorder()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {
                    triggerHaptic(haptic)
                    onClick()
                },
                onLongClick = {
                    triggerHaptic(haptic, strong = true)
                    menuExpanded = true
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(cardShape)
                .background(ManiFlixColors.surfaceElevated())
                .border(0.75.dp, borderColor, cardShape)
        ) {
            val primaryUrl = movie.displayPosterUrl.ifBlank { movie.displayThumbUrl }
            val secondaryUrl = movie.displayThumbUrl.ifBlank { movie.displayPosterUrl }

            CachedPosterImage(
                url = primaryUrl,
                fallbackUrl = secondaryUrl,
                contentDescription = movie.name,
                contentScale = ContentScale.Crop,
                maxWidthPx = 320,
                maxHeightPx = 480,
                modifier = Modifier.fillMaxSize()
            )

            if (!badgeText.isNullOrBlank()) {
                val pillBg = if (is4kBadge) {
                    Color(0xFFFBBF24)
                } else {
                    Color(0xCC111216)
                }
                Text(
                    text = badgeText,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (is4kBadge) Color(0xFF090D16) else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(pillBg)
                        .border(0.6.dp, Color.White.copy(alpha = if (is4kBadge) 0.35f else 0.18f), CircleShape)
                        .padding(horizontal = 7.dp, vertical = 2.5.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(7.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = movie.localizedPrimaryTitle(AppPreferences.uiLanguage),
                fontSize = 13.sp,
                lineHeight = 16.5.sp,
                fontWeight = FontWeight.Medium,
                color = primaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(2.dp))

            Box {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 24.dp, height = 22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            triggerHaptic(haptic)
                            menuExpanded = true
                        }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "Tuỳ chọn phim",
                        tint = secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                }

                MovieContextDropdownMenu(
                    movie = movie,
                    expanded = menuExpanded,
                    onDismiss = { menuExpanded = false }
                )
            }
        }

        val yearStr = movie.year.takeIf { it > 0 }?.toString()
        val langStr = movie.lang.takeIf { it.isNotBlank() }
        val metaLine = listOfNotNull(yearStr, langStr ?: if (yearStr != null) "Vietsub" else null)
            .joinToString(" • ")

        if (metaLine.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = metaLine,
                fontSize = 11.sp,
                color = secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MovieContextDropdownMenu(
    movie: MovieItem,
    expanded: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isFavorite = AppState.isFavorite(movie.slug)
    val isBlocked = AppState.isBlocked(movie.slug)
    val hasHistory = AppState.hasHistory(movie.slug)
    val textPrimary = ManiFlixColors.textPrimary()
    val dividerColor = ManiFlixColors.cardBorder()
    val dangerColor = Color(0xFFFF453A)

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = ManiFlixColors.surfaceElevated()
    ) {
        DropdownMenuItem(
            text = { Text("Xem ngay", color = textPrimary) },
            leadingIcon = {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = textPrimary)
            },
            onClick = {
                onDismiss()
                scope.launch { AppState.quickWatch(context, movie.slug) }
            }
        )

        DropdownMenuItem(
            text = {
                Text(
                    if (isFavorite) "Xoá khỏi Tủ phim" else "Thêm vào Tủ phim",
                    color = textPrimary
                )
            },
            leadingIcon = {
                Icon(
                    if (isFavorite) Icons.Rounded.BookmarkRemove else Icons.Rounded.BookmarkAdd,
                    contentDescription = null,
                    tint = if (isFavorite) ManiFlixColors.accent() else textPrimary
                )
            },
            onClick = {
                onDismiss()
                scope.launch { AppState.toggleFavoriteItem(movie) }
            }
        )

        HorizontalDivider(color = dividerColor)

        DropdownMenuItem(
            text = { Text("Thích", color = textPrimary) },
            leadingIcon = {
                Icon(Icons.Rounded.ThumbUp, contentDescription = null, tint = textPrimary)
            },
            onClick = {
                onDismiss()
                AppState.likeMovie(movie)
            }
        )

        DropdownMenuItem(
            text = { Text("Đề xuất ít lại", color = textPrimary) },
            leadingIcon = {
                Icon(Icons.Rounded.ThumbDown, contentDescription = null, tint = textPrimary)
            },
            onClick = {
                onDismiss()
                AppState.dislikeMovie(movie)
            }
        )

        DropdownMenuItem(
            text = {
                Text(
                    if (isBlocked) "Hiện lại phim" else "Ẩn phim",
                    color = if (isBlocked) textPrimary else dangerColor
                )
            },
            leadingIcon = {
                Icon(
                    if (isBlocked) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = null,
                    tint = if (isBlocked) textPrimary else dangerColor
                )
            },
            onClick = {
                onDismiss()
                if (isBlocked) {
                    AppState.unblockMovie(movie.slug)
                } else {
                    AppState.blockMovie(movie)
                }
            }
        )

        if (hasHistory) {
            HorizontalDivider(color = dividerColor)
            DropdownMenuItem(
                text = { Text("Xoá khỏi lịch sử", color = dangerColor) },
                leadingIcon = {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = dangerColor)
                },
                onClick = {
                    onDismiss()
                    scope.launch { AppState.deleteHistory(movie.slug) }
                }
            )
        }

        HorizontalDivider(color = dividerColor)

        DropdownMenuItem(
            text = { Text("Chia sẻ liên kết", color = textPrimary) },
            leadingIcon = {
                Icon(Icons.Rounded.Share, contentDescription = null, tint = textPrimary)
            },
            onClick = {
                onDismiss()
                AppState.shareMovie(context, movie.name, movie.slug)
            }
        )
    }
}
