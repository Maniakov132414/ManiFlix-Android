package bond.maniakov.maniflix.ui

import android.content.Intent
import android.net.Uri
import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import bond.maniakov.maniflix.data.AccentPreset
import bond.maniakov.maniflix.data.AppPreferences
import bond.maniakov.maniflix.data.AppState
import bond.maniakov.maniflix.data.IntroSkipBehavior
import bond.maniakov.maniflix.data.ManiFlixApi
import bond.maniakov.maniflix.data.SeasonalThemeManager
import bond.maniakov.maniflix.data.SoundProfileMode
import bond.maniakov.maniflix.data.THEME_PRESETS
import bond.maniakov.maniflix.data.UpcomingReminderHelper
import bond.maniakov.maniflix.data.UpdateManager
import bond.maniakov.maniflix.model.EpisodeServer
import bond.maniakov.maniflix.model.FranchiseSeason
import bond.maniakov.maniflix.model.HistoryEntry
import bond.maniakov.maniflix.model.MovieComment
import bond.maniakov.maniflix.model.MovieDetail
import bond.maniakov.maniflix.model.MovieItem
import bond.maniakov.maniflix.model.UpcomingFeedResult
import bond.maniakov.maniflix.model.UpcomingItem
import bond.maniakov.maniflix.player.PlayerEngine
import bond.maniakov.maniflix.ui.theme.ManiFlixColors
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class TvTab(val label: String, val icon: ImageVector) {
    DISCOVER("Trang chủ", Icons.Rounded.VideoLibrary),
    UPCOMING("Sắp tới", Icons.Rounded.Event),
    SEARCH("Tìm kiếm", Icons.Rounded.Search),
    MUSIC("Nhạc", Icons.Rounded.MusicNote),
    LIBRARY("Tủ phim", Icons.Rounded.Bookmarks),
    NETWORK("Kiểm tra mạng", Icons.Rounded.NetworkCheck),
    SECRET("Bí mật", Icons.Rounded.VideoLibrary),
    SETTINGS("Cài đặt", Icons.Rounded.Settings)
}

private data class TvCategoryOption(
    val label: String,
    val apiSlug: String?
)

private val TV_CATEGORIES = listOf(
    TvCategoryOption("Tất cả", null),
    TvCategoryOption("Phim bộ", "phim-bo"),
    TvCategoryOption("Phim lẻ", "phim-le"),
    TvCategoryOption("Hoạt hình", "hoat-hinh"),
    TvCategoryOption("TV Shows", "tv-shows")
)

private val TV_QUICK_TOPICS = listOf(
    "Hành động", "Hoạt hình", "Hài hước", "Kinh dị",
    "Cổ trang", "Viễn tưởng", "Anime", "Tình cảm"
)

private val TV_DPAD_KEYS = listOf(
    "A", "B", "C", "D", "E", "F", "G", "H", "I", "J",
    "K", "L", "M", "N", "O", "P", "Q", "R", "S", "T",
    "U", "V", "W", "X", "Y", "Z", "0", "1", "2", "3",
    "4", "5", "6", "7", "8", "9"
)

@Composable
fun TvShellScreen(
    activeDetailSlug: String?,
    activeDetailSeed: MovieItem?,
    onMovieClick: (slug: String, seedMovie: MovieItem?) -> Unit,
    onCloseDetail: () -> Unit,
    onClearDetails: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(TvTab.DISCOVER) }
    var beforeMusic by rememberSaveable { mutableStateOf(TvTab.DISCOVER) }
    val bg = ManiFlixColors.background()
    val surface = ManiFlixColors.surface()
    val accent = ManiFlixColors.accent()
    val textPrimary = ManiFlixColors.textPrimary()
    val textSecondary = ManiFlixColors.textSecondary()
    val borderColor = ManiFlixColors.cardBorder()

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) {
                    return@onPreviewKeyEvent false
                }
                when (keyEvent.nativeKeyEvent.keyCode) {
                    AndroidKeyEvent.KEYCODE_PROG_RED -> {
                        onClearDetails()
                        selectedTab = TvTab.DISCOVER
                        true
                    }
                    AndroidKeyEvent.KEYCODE_PROG_GREEN -> {
                        onClearDetails()
                        selectedTab = TvTab.SEARCH
                        true
                    }
                    AndroidKeyEvent.KEYCODE_PROG_YELLOW -> {
                        onClearDetails()
                        selectedTab = TvTab.LIBRARY
                        true
                    }
                    AndroidKeyEvent.KEYCODE_PROG_BLUE,
                    AndroidKeyEvent.KEYCODE_INFO,
                    AndroidKeyEvent.KEYCODE_GUIDE -> {
                        onClearDetails()
                        selectedTab = TvTab.NETWORK
                        true
                    }
                    AndroidKeyEvent.KEYCODE_MENU -> {
                        onClearDetails()
                        selectedTab = TvTab.SETTINGS
                        true
                    }
                    else -> false
                }
            }
            .padding(start = 28.dp, end = 28.dp, top = 20.dp, bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Left 10-foot Editorial Noir Floating Navigation Rail
        Column(
            modifier = Modifier
                .width(208.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(22.dp))
                .background(surface.copy(alpha = 0.96f))
                .border(0.8.dp, borderColor, RoundedCornerShape(22.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ManiFlixBrandBadge(size = 36.dp)
                    Column {
                        Text(
                            text = "ManiFlix",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "Android TV ${UpdateManager.currentVersion}",
                            fontSize = 10.5.sp,
                            color = textSecondary,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                TvTab.entries.filter { it != TvTab.SECRET || AppState.secretMode }.forEach { tab ->
                    val selected = activeDetailSlug == null && selectedTab == tab
                    TvRailButton(
                        icon = tab.icon,
                        label = tab.label,
                        selected = selected,
                        accent = accent,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        onClick = {
                            onClearDetails()
                            if (tab == TvTab.MUSIC && selectedTab != TvTab.MUSIC) beforeMusic = selectedTab
                            selectedTab = tab
                        }
                    )
                }
            }

            // Account card at bottom of TV rail
            val accountName = AppState.currentUser?.let {
                it.displayName.ifBlank { it.username }
            } ?: "Đăng nhập"
            val accountSub = if (AppState.isLoggedIn) "Đã đồng bộ tài khoản" else "Nhấn để đăng nhập"

            TvFocusableCard(
                cornerRadius = 12.dp,
                selected = false,
                scaleOnFocus = 1f,
                onClick = { AppState.showAuthSheet = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ManiFlixColors.surfaceElevated())
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = accountName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = accountSub,
                            fontSize = 10.5.sp,
                            color = textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Right 10-foot Content Stage
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            if (activeDetailSlug != null) {
                TvMovieDetailPane(
                    slug = activeDetailSlug,
                    seedMovie = activeDetailSeed,
                    onBack = onCloseDetail,
                    onSelectMovie = onMovieClick
                )
            } else {
                when (selectedTab) {
                    TvTab.DISCOVER -> TvDiscoverPane(
                        onOpenUpcoming = { selectedTab = TvTab.UPCOMING },
                        onMovieClick = onMovieClick
                    )
                    TvTab.UPCOMING -> TvUpcomingPane(onMovieClick = onMovieClick)
                    TvTab.MUSIC -> Column(Modifier.fillMaxSize().padding(start = 14.dp)) {
                        val returnToTV = { selectedTab = beforeMusic }
                        TvActionPill(
                            label = AppPreferences.tr("Quay lại", "Back"),
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            onClick = returnToTV
                        )
                        bond.maniakov.maniflix.MusicPane(Modifier.weight(1f), onBackToTV = returnToTV)
                    }
                    TvTab.SEARCH -> TvSearchPane(onMovieClick = onMovieClick)
                    TvTab.LIBRARY -> TvLibraryPane(onMovieClick = onMovieClick)
                    TvTab.NETWORK -> DeviceMonitorScreen(
                        bottomContentPadding = 16.dp,
                        onBack = { selectedTab = TvTab.DISCOVER }
                    )
                    TvTab.SECRET -> SecretCatalogScreen(bottomContentPadding = 16.dp, onMovieClick = onMovieClick)
                    TvTab.SETTINGS -> TvSettingsPane()
                }
                if (selectedTab == TvTab.DISCOVER) {
                    SeasonalParticlesOverlay(modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun TvRailButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    textPrimary: Color,
    textSecondary: Color,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val fill = when {
        isFocused -> accent.copy(alpha = 0.26f)
        selected -> accent.copy(alpha = 0.16f)
        else -> Color.Transparent
    }
    val borderCol = when {
        isFocused -> accent
        selected -> accent.copy(alpha = 0.48f)
        else -> Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(fill)
            .border(if (isFocused) 2.dp else 1.dp, borderCol, RoundedCornerShape(12.dp))
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isFocused || selected) accent else textSecondary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Medium,
            color = if (isFocused || selected) textPrimary else textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TvFocusableCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    selected: Boolean = false,
    scaleOnFocus: Float = 1.05f,
    onFocused: (() -> Unit)? = null,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) scaleOnFocus else 1f,
        label = "tvCardScale"
    )
    val accent = ManiFlixColors.accent()
    val borderColor = when {
        isFocused -> accent
        selected -> accent.copy(alpha = 0.72f)
        else -> ManiFlixColors.cardBorder()
    }
    val borderWidth = if (isFocused) 2.5.dp else if (selected) 1.5.dp else 0.7.dp
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .border(borderWidth, borderColor, shape)
            .onFocusChanged {
                isFocused = it.isFocused
                if (it.isFocused) {
                    onFocused?.invoke()
                }
            }
            .clickable(onClick = onClick)
    ) {
        content()
    }
}

@Composable
private fun TvActionPill(
    label: String,
    icon: ImageVector? = null,
    primary: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val accent = ManiFlixColors.accent()
    val onAccent = ManiFlixColors.onAccent()
    val surface = ManiFlixColors.surfaceElevated()
    val textPrimary = ManiFlixColors.textPrimary()

    val bg = when {
        primary -> accent
        selected -> accent.copy(alpha = 0.22f)
        else -> surface
    }
    val borderCol = when {
        isFocused -> if (primary) onAccent else accent
        selected -> accent
        else -> ManiFlixColors.cardBorder()
    }

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(if (isFocused) 2.5.dp else 1.dp, borderCol, CircleShape)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (primary) onAccent else if (selected || isFocused) accent else textPrimary,
                modifier = Modifier.size(17.dp)
            )
        }
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (primary) onAccent else textPrimary,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun TvMovieCard(
    movie: MovieItem,
    modifier: Modifier = Modifier,
    width: Dp = 148.dp,
    onFocused: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val textPrimary = ManiFlixColors.textPrimary()
    val textSecondary = ManiFlixColors.textSecondary()

    Column(
        modifier = modifier.width(width),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        TvFocusableCard(
            cornerRadius = 16.dp,
            scaleOnFocus = 1.06f,
            onFocused = onFocused,
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ManiFlixColors.surfaceElevated())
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

                val badge = movie.quality.takeIf { it.isNotBlank() }
                    ?: movie.episodeCurrent.takeIf { it.isNotBlank() }
                if (!badge.isNullOrBlank()) {
                    Text(
                        text = badge,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xCC111216))
                            .border(0.6.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                            .padding(horizontal = 7.dp, vertical = 2.5.dp)
                    )
                }
            }
        }

        Text(
            text = movie.localizedPrimaryTitle(AppPreferences.uiLanguage),
            fontSize = 13.sp,
            lineHeight = 16.5.sp,
            fontWeight = FontWeight.Medium,
            color = textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        val meta = buildList {
            if (movie.year > 0) add(movie.year.toString())
            if (movie.episodeCurrent.isNotBlank()) add(movie.episodeCurrent)
        }.joinToString(" • ")
        if (meta.isNotBlank()) {
            Text(
                text = meta,
                fontSize = 11.sp,
                color = textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TvDiscoverPane(
    onOpenUpcoming: () -> Unit,
    onMovieClick: (slug: String, seedMovie: MovieItem?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accent = ManiFlixColors.accent()
    val textPrimary = ManiFlixColors.textPrimary()
    val textSecondary = ManiFlixColors.textSecondary()

    var selectedCategory by remember { mutableStateOf(TV_CATEGORIES.first()) }
    var isLoading by remember { mutableStateOf(true) }
    var isCategoryLoading by remember { mutableStateOf(false) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var hasMorePages by remember { mutableStateOf(true) }
    var currentPage by remember { mutableIntStateOf(1) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var heroMovies by remember { mutableStateOf<List<MovieItem>>(emptyList()) }
    var seriesMovies by remember { mutableStateOf<List<MovieItem>>(emptyList()) }
    var singleMovies by remember { mutableStateOf<List<MovieItem>>(emptyList()) }
    var animeMovies by remember { mutableStateOf<List<MovieItem>>(emptyList()) }
    var filteredMovies by remember { mutableStateOf<List<MovieItem>>(emptyList()) }
    var spotlightMovie by remember { mutableStateOf<MovieItem?>(null) }
    var upcomingFeed by remember { mutableStateOf<UpcomingFeedResult?>(null) }
    var selectedUpcoming by remember { mutableStateOf<UpcomingItem?>(null) }

    suspend fun loadCatalog() {
        isLoading = true
        errorMessage = null
        scope.launch {
            runCatching { ManiFlixApi.fetchUpcoming() }.getOrNull()?.let { upcomingFeed = it }
        }
        try {
            val boot = AppState.fetchBootstrapDiscover()
            if (boot.heroMovies.isEmpty()) {
                errorMessage = "Không thể kết nối máy chủ ManiFlix."
            } else {
                heroMovies = boot.heroMovies
                if (spotlightMovie == null) spotlightMovie = boot.heroMovies.firstOrNull()
                hasMorePages = boot.heroMovies.size >= 12
            }
            seriesMovies = boot.seriesMovies
            singleMovies = boot.singleMovies
            animeMovies = boot.animeMovies
            currentPage = 1
        } finally {
            isLoading = false
        }
    }

    suspend fun selectCategory(cat: TvCategoryOption) {
        selectedCategory = cat
        currentPage = 1
        if (cat.apiSlug == null) {
            filteredMovies = emptyList()
            hasMorePages = heroMovies.size >= 12
            spotlightMovie = heroMovies.firstOrNull { !AppState.isBlocked(it.slug) }
            return
        }
        isCategoryLoading = true
        try {
            val items = ManiFlixApi.fetchCategory(cat.apiSlug, 1)
            filteredMovies = items
            hasMorePages = items.size >= 12
            spotlightMovie = items.firstOrNull { !AppState.isBlocked(it.slug) } ?: spotlightMovie
        } catch (_: Throwable) {
            filteredMovies = emptyList()
            hasMorePages = false
        } finally {
            isCategoryLoading = false
        }
    }

    suspend fun loadMoreMovies() {
        if (isLoadingMore || !hasMorePages) return
        isLoadingMore = true
        val nextPage = currentPage + 1
        try {
            val slug = selectedCategory.apiSlug
            val nextItems = if (slug == null) {
                ManiFlixApi.fetchMovies(nextPage)
            } else {
                ManiFlixApi.fetchCategory(slug, nextPage)
            }
            if (nextItems.isEmpty()) {
                hasMorePages = false
            } else {
                if (slug == null) {
                    val existing = heroMovies.mapTo(HashSet()) { it.slug }
                    val unique = nextItems.filter { it.slug !in existing }
                    heroMovies = heroMovies + unique
                    hasMorePages = unique.isNotEmpty()
                } else {
                    val existing = filteredMovies.mapTo(HashSet()) { it.slug }
                    val unique = nextItems.filter { it.slug !in existing }
                    filteredMovies = filteredMovies + unique
                    hasMorePages = unique.isNotEmpty()
                }
                currentPage = nextPage
            }
        } catch (_: Throwable) {
            hasMorePages = false
        } finally {
            isLoadingMore = false
        }
    }

    LaunchedEffect(Unit) {
        if (heroMovies.isEmpty()) loadCatalog()
    }

    val visibleHome = remember(heroMovies, AppState.blockedMovies) {
        heroMovies.filter { !AppState.isBlocked(it.slug) }
    }
    val visibleFiltered = remember(filteredMovies, AppState.blockedMovies) {
        filteredMovies.filter { !AppState.isBlocked(it.slug) }
    }
    val visibleSeries = remember(seriesMovies, heroMovies, AppState.blockedMovies) {
        (seriesMovies.ifEmpty { heroMovies.take(12) }).filter { !AppState.isBlocked(it.slug) }
    }
    val visibleSingle = remember(singleMovies, heroMovies, AppState.blockedMovies) {
        (singleMovies.ifEmpty { heroMovies.drop(4).take(12) }).filter { !AppState.isBlocked(it.slug) }
    }
    val visibleAnime = remember(animeMovies, AppState.blockedMovies) {
        animeMovies.filter { !AppState.isBlocked(it.slug) }
    }
    val showSeasonalSection = selectedCategory.apiSlug == null &&
        SeasonalThemeManager.seasonalThemeEnabled &&
        !SeasonalThemeManager.activeSeason.equals("none", ignoreCase = true) &&
        SeasonalThemeManager.activeSeason.isNotBlank()
    val visibleSeasonalMovies = remember(SeasonalThemeManager.movies, AppState.blockedMovies) {
        SeasonalThemeManager.movies.filter { !AppState.isBlocked(it.slug) }
    }
    val visibleUpcoming = remember(upcomingFeed) {
        val feed = upcomingFeed ?: return@remember emptyList()
        (feed.upcoming + feed.updating + feed.available)
            .distinctBy { it.id }
            .take(18)
    }
    val hero = spotlightMovie ?: visibleHome.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item(key = "tv_categories", contentType = "categories") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(TV_CATEGORIES, key = { it.label }) { cat ->
                        TvActionPill(
                            label = cat.label,
                            selected = selectedCategory == cat,
                            onClick = { scope.launch { selectCategory(cat) } }
                        )
                    }
                }

                TvActionPill(
                    label = "Làm mới",
                    icon = Icons.Rounded.Refresh,
                    onClick = { scope.launch { loadCatalog() } }
                )
            }
        }

        if (isLoading && heroMovies.isEmpty()) {
            item(key = "tv_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = accent)
                }
            }
        } else if (errorMessage != null && heroMovies.isEmpty()) {
            item(key = "tv_error") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = errorMessage ?: "Lỗi kết nối",
                        fontSize = 15.sp,
                        color = textSecondary
                    )
                    TvActionPill(
                        label = "Thử lại",
                        icon = Icons.Rounded.Refresh,
                        primary = true,
                        onClick = { scope.launch { loadCatalog() } }
                    )
                }
            }
        } else {
            if (hero != null) {
                item(key = "tv_spotlight", contentType = "hero") {
                    TvSpotlightBanner(
                        movie = hero,
                        onPlay = { scope.launch { AppState.quickWatch(context, hero.slug) } },
                        onOpenDetail = { onMovieClick(hero.slug, hero) },
                        onToggleFavorite = { scope.launch { AppState.toggleFavoriteItem(hero) } }
                    )
                }
            }

            if (AppState.visibleHistory.isNotEmpty() && selectedCategory.apiSlug == null) {
                item(key = "tv_continue_rail", contentType = "continue_rail") {
                    TvContinueWatchingRail(
                        entries = AppState.visibleHistory.take(12),
                        onFocused = { spotlightMovie = it.toMovieItem() },
                        onMovieClick = { entry -> onMovieClick(entry.slug, entry.toMovieItem()) }
                    )
                }
            }

            if (showSeasonalSection) {
                item(key = "tv_seasonal_greeting", contentType = "seasonal_banner") {
                    SeasonalGreetingBanner()
                }
                if (visibleSeasonalMovies.isNotEmpty()) {
                    item(key = "tv_seasonal_rail", contentType = "rail") {
                        TvMovieHorizontalRail(
                            title = AppPreferences.tr("Phim gợi ý dịp lễ", "Seasonal Picks"),
                            movies = visibleSeasonalMovies,
                            enableLoop = true,
                            expandable = true,
                            onFocused = { spotlightMovie = it },
                            onMovieClick = onMovieClick
                        )
                    }
                }
            }

            if (selectedCategory.apiSlug != null) {
                if (isCategoryLoading) {
                    item(key = "tv_cat_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = accent)
                        }
                    }
                } else {
                    item(key = "tv_cat_rail", contentType = "rail") {
                        TvMovieHorizontalRail(
                            title = selectedCategory.label,
                            movies = visibleFiltered,
                            onFocused = { spotlightMovie = it },
                            onMovieClick = onMovieClick
                        )
                    }
                }
            } else {
                if (visibleUpcoming.isNotEmpty()) {
                    item(key = "tv_upcoming_rail", contentType = "upcoming_rail") {
                        TvUpcomingHorizontalRail(
                            items = visibleUpcoming,
                            onSeeAll = onOpenUpcoming,
                            onItemClick = { selectedUpcoming = it }
                        )
                    }
                }
                if (visibleSeries.isNotEmpty()) {
                    item(key = "tv_series_rail", contentType = "rail") {
                        TvMovieHorizontalRail(
                            title = "Phim bộ mới",
                            movies = visibleSeries,
                            enableLoop = true,
                            onFocused = { spotlightMovie = it },
                            onMovieClick = onMovieClick
                        )
                    }
                }
                if (visibleSingle.isNotEmpty()) {
                    item(key = "tv_single_rail", contentType = "rail") {
                        TvMovieHorizontalRail(
                            title = "Phim lẻ tuyển chọn",
                            movies = visibleSingle,
                            enableLoop = true,
                            onFocused = { spotlightMovie = it },
                            onMovieClick = onMovieClick
                        )
                    }
                }
                if (visibleAnime.isNotEmpty()) {
                    item(key = "tv_anime_rail", contentType = "rail") {
                        TvMovieHorizontalRail(
                            title = "Hoạt hình & Anime",
                            movies = visibleAnime,
                            enableLoop = true,
                            onFocused = { spotlightMovie = it },
                            onMovieClick = onMovieClick
                        )
                    }
                }
                if (visibleHome.isNotEmpty()) {
                    item(key = "tv_latest_rail", contentType = "rail") {
                        TvMovieHorizontalRail(
                            title = "Mới cập nhật",
                            movies = visibleHome,
                            onFocused = { spotlightMovie = it },
                            onMovieClick = onMovieClick
                        )
                    }
                }
            }

            if (hasMorePages) {
                item(key = "tv_load_more") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isLoadingMore) {
                            CircularProgressIndicator(color = accent, modifier = Modifier.size(28.dp))
                        } else {
                            TvActionPill(
                                label = "Tải thêm phim",
                                onClick = { scope.launch { loadMoreMovies() } }
                            )
                        }
                    }
                }
            }
        }
    }

    selectedUpcoming?.let { activeUpcoming ->
        TvUpcomingDetailDialog(
            item = activeUpcoming,
            onDismiss = { selectedUpcoming = null },
            onWatchAvailable = { slug ->
                selectedUpcoming = null
                onMovieClick(slug, null)
            }
        )
    }
}

@Composable
private fun TvSpotlightBanner(
    movie: MovieItem,
    onPlay: () -> Unit,
    onOpenDetail: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val isFav = AppState.isFavorite(movie.slug)
    val surface = ManiFlixColors.surface()
    val backdropUrl = movie.displayThumbUrl.ifBlank { movie.displayPosterUrl }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(surface)
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.34f), ManiFlixColors.cardBorder(), Color.White.copy(alpha = 0.10f))
                ),
                RoundedCornerShape(22.dp)
            )
    ) {
        CachedPosterImage(
            url = backdropUrl,
            fallbackUrl = movie.displayPosterUrl,
            contentDescription = movie.name,
            contentScale = ContentScale.Crop,
            maxWidthPx = 960,
            maxHeightPx = 540,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color.Black.copy(alpha = 0.88f),
                        0.55f to Color.Black.copy(alpha = 0.62f),
                        1.0f to Color.Black.copy(alpha = 0.25f)
                    )
                )
        )

        SculptedSnowCapOverlay(
            slotKey = "tv-hero-${movie.slug}",
            showIcicles = true,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .height(28.dp)
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.68f)
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val meta = buildList {
                if (movie.year > 0) add(movie.year.toString())
                if (movie.quality.isNotBlank()) add(movie.quality)
                if (movie.episodeCurrent.isNotBlank()) add(movie.episodeCurrent)
            }.joinToString(" • ")

            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 1
                )
            }

            val uiLang = AppPreferences.uiLanguage
            Text(
                text = movie.localizedPrimaryTitle(uiLang),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            val secTitle = movie.localizedSecondaryTitle(uiLang)
            if (secTitle.isNotBlank()) {
                Text(
                    text = secTitle,
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TvActionPill(
                    label = if (AppState.hasHistory(movie.slug)) "Xem tiếp" else "Xem ngay",
                    icon = Icons.Rounded.PlayArrow,
                    primary = true,
                    onClick = onPlay
                )
                TvActionPill(
                    label = "Chi tiết",
                    icon = Icons.Rounded.Info,
                    onClick = onOpenDetail
                )
                TvActionPill(
                    label = if (isFav) "Đã lưu" else "Lưu lại",
                    icon = if (isFav) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                    onClick = onToggleFavorite
                )
            }
        }
    }
}

@Composable
private fun TvContinueWatchingRail(
    entries: List<HistoryEntry>,
    onFocused: (HistoryEntry) -> Unit,
    onMovieClick: (HistoryEntry) -> Unit
) {
    val context = LocalContext.current
    val accent = ManiFlixColors.accent()
    val textPrimary = ManiFlixColors.textPrimary()
    val textSecondary = ManiFlixColors.textSecondary()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Xem tiếp",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = textPrimary
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(entries, key = { it.slug }, contentType = { "continue_entry" }) { entry ->
                Column(
                    modifier = Modifier.width(214.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TvFocusableCard(
                        cornerRadius = 12.dp,
                        scaleOnFocus = 1.05f,
                        onFocused = { onFocused(entry) },
                        onClick = { onMovieClick(entry) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(122.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(ManiFlixColors.surfaceElevated())
                        ) {
                            CachedPosterImage(
                                url = entry.displayPosterUrl,
                                contentDescription = entry.name,
                                contentScale = ContentScale.Crop,
                                maxWidthPx = 320,
                                maxHeightPx = 190,
                                modifier = Modifier.fillMaxSize()
                            )
                            LinearProgressIndicator(
                                progress = { entry.progressRatio.coerceIn(0f, 1f) },
                                color = accent,
                                trackColor = Color.White.copy(alpha = 0.28f),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(4.dp)
                            )
                        }
                    }

                    Text(
                        text = entry.name.ifBlank { entry.slug },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${entry.episodeName.ifBlank { "Tập" }} • ${PlayerEngine.formatTime(entry.currentTime)}",
                        fontSize = 11.sp,
                        color = textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun TvMovieHorizontalRail(
    title: String,
    movies: List<MovieItem>,
    enableLoop: Boolean = false,
    expandable: Boolean = false,
    onFocused: (MovieItem) -> Unit,
    onMovieClick: (slug: String, seedMovie: MovieItem?) -> Unit
) {
    val rowState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var expanded by remember(title) { mutableStateOf(false) }
    val cardRequesters = remember(movies.size) { List(movies.size) { FocusRequester() } }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = ManiFlixColors.textPrimary(),
                modifier = Modifier.weight(1f)
            )

            if (expandable && movies.size > 5) {
                TvActionPill(
                    label = if (expanded) {
                        AppPreferences.tr("Thu gọn 1 hàng", "Collapse")
                    } else {
                        AppPreferences.tr("Xem tất cả (${movies.size})", "See all (${movies.size})")
                    },
                    selected = expanded,
                    onClick = { expanded = !expanded }
                )
            }

            if (enableLoop && !expanded && movies.size > 1) {
                TvActionPill(
                    label = "",
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    onClick = {
                        scope.launch {
                            val first = rowState.firstVisibleItemIndex
                            val target = if (first <= 0) {
                                (movies.size - 1).coerceAtLeast(0)
                            } else {
                                (first - 3).coerceAtLeast(0)
                            }
                            rowState.animateScrollToItem(target)
                        }
                    }
                )
                TvActionPill(
                    label = "",
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    onClick = {
                        scope.launch {
                            val first = rowState.firstVisibleItemIndex
                            val target = if (!rowState.canScrollForward || first + 3 >= movies.size) {
                                0
                            } else {
                                (first + 3).coerceAtMost(movies.lastIndex)
                            }
                            rowState.animateScrollToItem(target)
                        }
                    }
                )
            }
        }

        if (expanded) {
            val cols = 5
            val rows = remember(movies) { movies.chunked(cols) }
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                rows.forEach { rowMovies ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        rowMovies.forEach { movie ->
                            TvMovieCard(
                                movie = movie,
                                modifier = Modifier.weight(1f),
                                onFocused = { onFocused(movie) },
                                onClick = { onMovieClick(movie.slug, movie) }
                            )
                        }
                        repeat(cols - rowMovies.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            LazyRow(
                state = rowState,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                itemsIndexed(movies, key = { _, m -> m.slug }, contentType = { _, _ -> "movie" }) { idx, movie ->
                    TvMovieCard(
                        movie = movie,
                        modifier = Modifier
                            .focusRequester(cardRequesters[idx])
                            .onPreviewKeyEvent { ev ->
                                if (enableLoop && movies.size > 1 && ev.type == KeyEventType.KeyDown &&
                                    idx == movies.lastIndex && ev.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_RIGHT
                                ) {
                                    scope.launch {
                                        rowState.animateScrollToItem(0)
                                        runCatching { cardRequesters[0].requestFocus() }
                                    }
                                    true
                                } else {
                                    false
                                }
                            },
                        onFocused = { onFocused(movie) },
                        onClick = { onMovieClick(movie.slug, movie) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TvSearchPane(
    onMovieClick: (slug: String, seedMovie: MovieItem?) -> Unit
) {
    val scope = rememberCoroutineScope()
    val accent = ManiFlixColors.accent()
    val textPrimary = ManiFlixColors.textPrimary()
    val textSecondary = ManiFlixColors.textSecondary()
    val borderColor = ManiFlixColors.cardBorder()

    var query by rememberSaveable { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var hasSearched by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<MovieItem>>(emptyList()) }

    suspend fun runSearch(raw: String) {
        val q = raw.trim()
        if (q.isEmpty()) {
            results = emptyList()
            hasSearched = false
            return
        }
        isSearching = true
        hasSearched = true
        try {
            results = ManiFlixApi.searchMovies(q, 1)
        } catch (_: Throwable) {
            results = emptyList()
        } finally {
            isSearching = false
        }
    }

    LaunchedEffect(query) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            results = emptyList()
            hasSearched = false
        } else {
            delay(360L)
            runSearch(trimmed)
        }
    }

    val visibleResults = remember(results, AppState.blockedMovies) {
        results.filter { !AppState.isBlocked(it.slug) }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text("Tìm kiếm tên phim, diễn viên...", color = textSecondary) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = textSecondary) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = textPrimary,
                    unfocusedTextColor = textPrimary,
                    focusedBorderColor = accent,
                    unfocusedBorderColor = borderColor,
                    cursorColor = accent
                ),
                modifier = Modifier.weight(1f)
            )

            TvActionPill(
                label = "Xoá 1",
                icon = Icons.AutoMirrored.Rounded.Backspace,
                onClick = { if (query.isNotEmpty()) query = query.dropLast(1) }
            )
            TvActionPill(
                label = "Xoá hết",
                icon = Icons.Rounded.Clear,
                onClick = { query = "" }
            )
            TvActionPill(
                label = "Tìm",
                icon = Icons.Rounded.Search,
                primary = true,
                onClick = { scope.launch { runSearch(query) } }
            )
        }

        // On-screen D-Pad quick keyboard bar for TV boxes without soft keyboard
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TV_DPAD_KEYS.forEach { keyChar ->
                TvKeyboardKey(label = keyChar, accent = accent, textPrimary = textPrimary) {
                    query += keyChar.lowercase()
                }
            }
            TvKeyboardKey(label = "CÁCH", accent = accent, textPrimary = textPrimary) {
                if (query.isNotEmpty() && !query.endsWith(" ")) query += " "
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(TV_QUICK_TOPICS, key = { it }) { topic ->
                TvActionPill(
                    label = topic,
                    selected = query.equals(topic, ignoreCase = true),
                    onClick = { query = topic }
                )
            }
        }

        when {
            isSearching -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = accent)
                }
            }
            visibleResults.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (hasSearched) "Không tìm thấy phim nào cho \"$query\"" else "Chọn chữ cái hoặc nhập tên phim để tìm kiếm",
                        fontSize = 15.sp,
                        color = textSecondary
                    )
                }
            }
            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(6),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    gridItems(visibleResults, key = { it.slug }, contentType = { "movie" }) { movie ->
                        TvMovieCard(
                            movie = movie,
                            width = 140.dp,
                            onClick = { onMovieClick(movie.slug, movie) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvKeyboardKey(
    label: String,
    accent: Color,
    textPrimary: Color,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val onAccent = ManiFlixColors.onAccent()
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isFocused) accent else ManiFlixColors.surfaceElevated())
            .border(
                width = if (isFocused) 2.dp else 0.7.dp,
                color = if (isFocused) onAccent else ManiFlixColors.cardBorder(),
                shape = RoundedCornerShape(8.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isFocused) onAccent else textPrimary,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TvMovieDetailPane(
    slug: String,
    seedMovie: MovieItem?,
    onBack: () -> Unit,
    onSelectMovie: (slug: String, seedMovie: MovieItem?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accent = ManiFlixColors.accent()
    val textPrimary = ManiFlixColors.textPrimary()
    val textSecondary = ManiFlixColors.textSecondary()

    var detail by remember(slug) { mutableStateOf<MovieDetail?>(null) }
    var servers by remember(slug) { mutableStateOf<List<EpisodeServer>>(emptyList()) }
    var franchise by remember(slug) { mutableStateOf<List<FranchiseSeason>>(emptyList()) }
    var selectedServerIdx by remember(slug) { mutableIntStateOf(0) }
    var isLoading by remember(slug) { mutableStateOf(true) }
    var errorMsg by remember(slug) { mutableStateOf<String?>(null) }
    var retryNonce by remember(slug) { mutableIntStateOf(0) }
    var likeCount by remember(slug) { mutableIntStateOf(0) }
    var userLiked by remember(slug) { mutableStateOf(false) }
    var isLikeBusy by remember(slug) { mutableStateOf(false) }
    var comments by remember(slug) { mutableStateOf<List<MovieComment>>(emptyList()) }

    LaunchedEffect(slug, AppState.authToken) {
        runCatching {
            val res = ManiFlixApi.fetchMovieCommunity(
                slug = slug,
                token = AppState.authToken.takeIf { it.isNotBlank() }
            )
            likeCount = res.likes
            userLiked = res.userLiked
            comments = res.comments
        }
    }

    LaunchedEffect(slug, retryNonce) {
        isLoading = true
        errorMsg = null
        val loadedMovie = try {
            val res = ManiFlixApi.fetchMovieDetail(slug)
            detail = res.movie
            servers = res.episodes
            if (res.movie == null) {
                errorMsg = AppPreferences.tr(
                    "Không tìm thấy thông tin cho phim này.",
                    "Could not find details for this title."
                )
            }
            res.movie
        } catch (t: Throwable) {
            errorMsg = ManiFlixApi.extractErrorMessage(
                t,
                AppPreferences.tr(
                    "Chưa tải được thông tin phim. Bạn thử lại nhé.",
                    "Could not load details right now."
                )
            )
            null
        } finally {
            isLoading = false
        }

        val titleHint = loadedMovie?.name.orEmpty().ifBlank { seedMovie?.name.orEmpty() }
        if (loadedMovie != null && titleHint.isNotBlank()) {
            launch {
                franchise = runCatching { ManiFlixApi.fetchFranchise(slug, titleHint) }.getOrDefault(emptyList())
            }
        }
    }

    val historyMatch = AppState.visibleHistory.firstOrNull { it.slug == slug }
    val activeEpisodes = servers.getOrNull(selectedServerIdx)?.serverData.orEmpty()
    val posterUrl = detail?.displayPosterUrl?.ifBlank { detail?.displayThumbUrl.orEmpty() }
        ?: seedMovie?.displayPosterUrl?.ifBlank { seedMovie.displayThumbUrl }.orEmpty()
    val uiLang = AppPreferences.uiLanguage
    val title = detail?.localizedPrimaryTitle(uiLang) ?: seedMovie?.localizedPrimaryTitle(uiLang) ?: slug
    val isFav = AppState.isFavorite(slug)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TvActionPill(
                label = "Quay lại",
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                onClick = onBack
            )
            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(22.dp),
            verticalAlignment = Alignment.Top
        ) {
            CachedPosterImage(
                url = posterUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                maxWidthPx = 320,
                maxHeightPx = 480,
                modifier = Modifier
                    .width(180.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ManiFlixColors.surfaceElevated())
                    .border(0.8.dp, ManiFlixColors.cardBorder(), RoundedCornerShape(14.dp))
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )

                val origin = detail?.localizedSecondaryTitle(uiLang)?.takeIf { it.isNotBlank() }
                    ?: seedMovie?.localizedSecondaryTitle(uiLang).orEmpty()
                if (origin.isNotBlank()) {
                    Text(text = origin, fontSize = 14.sp, color = textSecondary)
                }

                val meta = buildList {
                    val yr = detail?.year ?: seedMovie?.year ?: 0
                    if (yr > 0) add(yr.toString())
                    detail?.quality?.takeIf { it.isNotBlank() }?.let { add(it) }
                    detail?.time?.takeIf { it.isNotBlank() }?.let { add(it) }
                    detail?.episodeCurrent?.takeIf { it.isNotBlank() }?.let { add(it) }
                    detail?.country?.joinToString(", ") { it.name }?.takeIf { it.isNotBlank() }?.let { add(it) }
                }.joinToString(" • ")

                if (meta.isNotBlank()) {
                    Text(text = meta, fontSize = 13.sp, color = accent, fontWeight = FontWeight.SemiBold)
                }

                val genres = detail?.category?.joinToString(", ") { it.name }.orEmpty()
                if (genres.isNotBlank()) {
                    Text(text = "Thể loại: $genres", fontSize = 13.sp, color = textSecondary)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvActionPill(
                        label = if (historyMatch != null) {
                            "Xem tiếp • ${historyMatch.episodeName.ifBlank { "Tập ${historyMatch.episodeIndex + 1}" }}"
                        } else {
                            "Phát ngay"
                        },
                        icon = Icons.Rounded.PlayArrow,
                        primary = true,
                        onClick = {
                            val d = detail
                            if (d != null && servers.isNotEmpty()) {
                                val epIdx = (historyMatch?.episodeIndex ?: 0).coerceIn(
                                    0,
                                    (servers.getOrNull(selectedServerIdx)?.serverData?.size ?: 1) - 1
                                )
                                AppState.startPlayback(context, d, servers, selectedServerIdx, epIdx)
                            } else {
                                scope.launch { AppState.quickWatch(context, slug) }
                            }
                        }
                    )

                    TvActionPill(
                        label = if (isFav) "Đã lưu tủ phim" else "Thêm tủ phim",
                        icon = if (isFav) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                        onClick = {
                            scope.launch {
                                val d = detail
                                if (d != null) {
                                    AppState.toggleFavorite(d)
                                } else if (seedMovie != null) {
                                    AppState.toggleFavoriteItem(seedMovie)
                                }
                            }
                        }
                    )

                    TvActionPill(
                        label = if (userLiked) "Đã thích ($likeCount)" else "Thích ($likeCount)",
                        icon = Icons.Rounded.ThumbUp,
                        selected = userLiked,
                        onClick = {
                            if (!isLikeBusy) {
                                scope.launch {
                                    isLikeBusy = true
                                    runCatching {
                                        val res = ManiFlixApi.toggleMovieLike(
                                            slug = slug,
                                            token = AppState.authToken.takeIf { it.isNotBlank() }
                                        )
                                        likeCount = res.likes
                                        userLiked = res.userLiked
                                    }
                                    isLikeBusy = false
                                }
                            }
                        }
                    )
                }

                val synopsis = detail?.plainSynopsis.orEmpty()
                if (synopsis.isNotBlank()) {
                    Text(
                        text = synopsis,
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                        color = textSecondary,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = accent)
            }
        } else if (errorMsg != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ManiFlixColors.surface())
                    .border(0.8.dp, ManiFlixColors.cardBorder(), RoundedCornerShape(14.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = errorMsg ?: "",
                    fontSize = 14.sp,
                    color = textSecondary,
                    modifier = Modifier.weight(1f)
                )
                TvActionPill(
                    label = AppPreferences.tr("Thử lại", "Try again"),
                    icon = Icons.Rounded.Refresh,
                    primary = true,
                    onClick = { retryNonce++ }
                )
            }
        }

        if (franchise.size > 1) {
            Text(
                text = FranchiseSeason.localizedHeader(uiLang, franchise),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                franchise.forEach { season ->
                    TvActionPill(
                        label = season.localizedLabel(uiLang, franchise),
                        selected = season.slug == slug,
                        onClick = {
                            if (season.slug != slug) {
                                onSelectMovie(season.slug, null)
                            }
                        }
                    )
                }
            }
        }

        if (servers.isNotEmpty()) {
            Text(
                text = "Nguồn phát & Danh sách tập",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsIndexed(servers) { idx, srv ->
                    TvActionPill(
                        label = srv.serverName.ifBlank { "Server ${idx + 1}" },
                        selected = idx == selectedServerIdx,
                        onClick = { selectedServerIdx = idx }
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                activeEpisodes.forEachIndexed { idx, ep ->
                    val isWatching = historyMatch?.episodeIndex == idx
                    TvActionPill(
                        label = ep.name.ifBlank { "Tập ${idx + 1}" },
                        selected = isWatching,
                        onClick = {
                            val d = detail
                            if (d != null) {
                                AppState.startPlayback(context, d, servers, selectedServerIdx, idx)
                            } else {
                                scope.launch { AppState.quickWatch(context, slug) }
                            }
                        }
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ManiFlixColors.surface())
                .border(0.8.dp, ManiFlixColors.cardBorder(), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Bình luận gần đây (${comments.size})",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary
            )
            if (comments.isEmpty()) {
                Text(
                    text = "Chưa có bình luận nào cho phim này.",
                    fontSize = 13.sp,
                    color = textSecondary
                )
            } else {
                comments.take(8).forEach { c ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ManiFlixColors.surfaceElevated())
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = c.author.ifBlank { "Khán giả" },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textPrimary
                            )
                            if (c.isAdmin) {
                                Text(
                                    text = "Admin",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(accent.copy(alpha = 0.16f))
                                        .border(0.6.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = formatCommentTimeAgo(c.createdAt),
                                fontSize = 11.sp,
                                color = textSecondary
                            )
                        }
                        Text(
                            text = c.text,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = textPrimary.copy(alpha = 0.9f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvLibraryPane(
    onMovieClick: (slug: String, seedMovie: MovieItem?) -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val textPrimary = ManiFlixColors.textPrimary()
    val textSecondary = ManiFlixColors.textSecondary()
    var tabIdx by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Đang xem", "Đã lưu", "Đã ẩn")

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            tabs.forEachIndexed { idx, label ->
                TvActionPill(
                    label = label,
                    selected = tabIdx == idx,
                    onClick = { tabIdx = idx }
                )
            }
        }

        when (tabIdx) {
            0 -> {
                if (AppState.visibleHistory.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Chưa có lịch sử xem.", color = textSecondary, fontSize = 15.sp)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(AppState.visibleHistory, key = { it.slug }, contentType = { "tv_history" }) { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TvFocusableCard(
                                    cornerRadius = 12.dp,
                                    scaleOnFocus = 1.02f,
                                    onClick = { onMovieClick(entry.slug, entry.toMovieItem()) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(ManiFlixColors.surface())
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        CachedPosterImage(
                                            url = entry.displayPosterUrl,
                                            contentDescription = entry.name,
                                            contentScale = ContentScale.Crop,
                                            maxWidthPx = 240,
                                            maxHeightPx = 145,
                                            modifier = Modifier
                                                .size(width = 112.dp, height = 66.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.name.ifBlank { entry.slug },
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${entry.episodeName.ifBlank { "Tập ${entry.episodeIndex + 1}" }} • ${PlayerEngine.formatTime(entry.currentTime)}",
                                                fontSize = 12.5.sp,
                                                color = textSecondary
                                            )
                                        }
                                    }
                                }

                                TvActionPill(
                                    label = "Xoá",
                                    icon = Icons.Rounded.DeleteOutline,
                                    onClick = { scope.launch { AppState.deleteHistory(entry.slug) } }
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                if (!AppState.isLoggedIn) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Đăng nhập để đồng bộ Tủ phim đã lưu trên TV & điện thoại.",
                            fontSize = 15.sp,
                            color = textSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        TvActionPill(
                            label = "Đăng nhập ngay",
                            primary = true,
                            onClick = { AppState.showAuthSheet = true }
                        )
                    }
                } else if (AppState.visibleFavorites.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Tủ phim đang trống.", color = textSecondary, fontSize = 15.sp)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(6),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        gridItems(AppState.visibleFavorites, key = { it.slug }, contentType = { "movie" }) { fav ->
                            val item = remember(fav) { fav.toMovieItem() }
                            TvMovieCard(
                                movie = item,
                                width = 140.dp,
                                onClick = { onMovieClick(item.slug, item) }
                            )
                        }
                    }
                }
            }

            else -> {
                if (AppState.blockedMovies.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Chưa có phim nào bị ẩn.", color = textSecondary, fontSize = 15.sp)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(AppState.blockedMovies, key = { it.slug }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ManiFlixColors.surface())
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = item.name.ifBlank { item.slug },
                                    fontSize = 15.sp,
                                    color = textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                TvActionPill(
                                    label = "Hiện lại",
                                    icon = Icons.Rounded.Visibility,
                                    onClick = { AppState.unblockMovie(item.slug) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TvSettingsPane() {
    androidx.compose.runtime.LaunchedEffect(Unit) { AppState.secretSettingsOpens++ }
    val secretModeChange = rememberSecretModeChange()
    val scope = rememberCoroutineScope()
    val accent = ManiFlixColors.accent()
    val textPrimary = ManiFlixColors.textPrimary()
    val textSecondary = ManiFlixColors.textSecondary()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(
            text = AppPreferences.tr("Cài đặt Android TV", "Android TV Settings"),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = textPrimary
        )

        if (AppState.secretSettingsOpens >= 5) SettingsSwitchRow(
            title = AppPreferences.tr("Bí mật", "Secret"),
            checked = AppState.secretMode,
            accent = accent,
            textPrimary = textPrimary,
            borderColor = ManiFlixColors.cardBorder(),
            onCheckedChange = secretModeChange
        )

        // Language & Default Subtitle
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ManiFlixColors.surface())
                .border(0.8.dp, ManiFlixColors.cardBorder(), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = AppPreferences.tr("Ngôn ngữ & Phụ đề mặc định", "Language & Default Subtitle"),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = textPrimary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TvActionPill(
                    label = "Tiếng Việt",
                    selected = AppPreferences.uiLanguage == "vi",
                    onClick = {
                        AppPreferences.uiLanguage = "vi"
                        AppPreferences.hasCompletedLanguageSetup = true
                    }
                )
                TvActionPill(
                    label = "English",
                    selected = AppPreferences.uiLanguage == "en",
                    onClick = {
                        AppPreferences.uiLanguage = "en"
                        AppPreferences.hasCompletedLanguageSetup = true
                    }
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    "vi" to AppPreferences.tr("Phụ đề: Tiếng Việt", "Subtitle: Vietnamese"),
                    "en" to AppPreferences.tr("Phụ đề: English", "Subtitle: English"),
                    "off" to AppPreferences.tr("Phụ đề: Tắt", "Subtitle: Off")
                ).forEach { (code, label) ->
                    TvActionPill(
                        label = label,
                        selected = AppPreferences.defaultSubtitleLang == code,
                        onClick = { AppPreferences.defaultSubtitleLang = code }
                    )
                }
            }
        }

        // Theme presets & accent swatches
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ManiFlixColors.surface())
                .border(0.8.dp, ManiFlixColors.cardBorder(), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val isLight = ManiFlixColors.isLight()
            Text(
                text = "Giao diện & Màu sắc",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = textPrimary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TvActionPill(
                    label = "Chế độ Tối",
                    selected = !isLight,
                    onClick = {
                        AppPreferences.setDarkLightMode(false)
                        scope.launch { AppState.saveAndSyncTheme(AppPreferences.activePresetId) }
                    }
                )
                TvActionPill(
                    label = "Chế độ Sáng",
                    selected = isLight,
                    onClick = {
                        AppPreferences.setDarkLightMode(true)
                        scope.launch { AppState.saveAndSyncTheme(AppPreferences.activePresetId) }
                    }
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                THEME_PRESETS.forEach { preset ->
                    val selected = AppPreferences.activePresetId == preset.id
                    TvActionPill(
                        label = preset.name,
                        selected = selected,
                        onClick = {
                            AppPreferences.applyPreset(preset, isLight = isLight)
                            scope.launch { AppState.saveAndSyncTheme(preset.id) }
                        }
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AccentPreset.entries.forEach { preset ->
                    TvActionPill(
                        label = preset.label,
                        selected = AppPreferences.accentPreset == preset,
                        onClick = {
                            AppPreferences.accentPreset = preset
                            scope.launch { AppState.saveAndSyncTheme("custom") }
                        }
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TvActionPill(
                    label = if (SeasonalThemeManager.seasonalThemeEnabled) {
                        AppPreferences.tr("Chủ đề theo mùa: Bật", "Seasonal theme: On")
                    } else {
                        AppPreferences.tr("Chủ đề theo mùa: Tắt", "Seasonal theme: Off")
                    },
                    selected = SeasonalThemeManager.seasonalThemeEnabled,
                    onClick = {
                        SeasonalThemeManager.seasonalThemeEnabled = !SeasonalThemeManager.seasonalThemeEnabled
                    }
                )
                TvActionPill(
                    label = if (SeasonalThemeManager.autoSeasonalIconEnabled) {
                        AppPreferences.tr("Tự đổi icon theo mùa: Bật", "Auto seasonal icon: On")
                    } else {
                        AppPreferences.tr("Tự đổi icon theo mùa: Tắt", "Auto seasonal icon: Off")
                    },
                    selected = SeasonalThemeManager.autoSeasonalIconEnabled,
                    onClick = {
                        SeasonalThemeManager.autoSeasonalIconEnabled = !SeasonalThemeManager.autoSeasonalIconEnabled
                    }
                )
            }
        }

        // Audio & Playback
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ManiFlixColors.surface())
                .border(0.8.dp, ManiFlixColors.cardBorder(), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Trình phát & Âm thanh",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = textPrimary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SoundProfileMode.entries.forEach { profile ->
                    TvActionPill(
                        label = "Âm thanh: ${profile.title}",
                        selected = AppPreferences.soundProfile == profile,
                        onClick = { AppPreferences.soundProfile = profile }
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IntroSkipBehavior.entries.forEach { intro ->
                    TvActionPill(
                        label = "Intro: ${intro.title}",
                        selected = AppPreferences.introSkipBehavior == intro,
                        onClick = { AppPreferences.introSkipBehavior = intro }
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TvActionPill(
                    label = if (AppPreferences.autoCutAds) "Cắt quảng cáo: Bật" else "Cắt quảng cáo: Tắt",
                    selected = AppPreferences.autoCutAds,
                    onClick = { AppPreferences.autoCutAds = !AppPreferences.autoCutAds }
                )
                TvActionPill(
                    label = if (AppPreferences.autoNextEpisode) "Tự chuyển tập: Bật" else "Tự chuyển tập: Tắt",
                    selected = AppPreferences.autoNextEpisode,
                    onClick = { AppPreferences.autoNextEpisode = !AppPreferences.autoNextEpisode }
                )
                listOf(5, 10, 15, 30).forEach { sec ->
                    TvActionPill(
                        label = "Tua ${sec}s",
                        selected = AppPreferences.doubleTapSeekSeconds == sec,
                        onClick = { AppPreferences.doubleTapSeekSeconds = sec }
                    )
                }
            }
        }

        // App & Updates
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ManiFlixColors.surface())
                .border(0.8.dp, ManiFlixColors.cardBorder(), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Phiên bản ${UpdateManager.displayVersion}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textPrimary
                )
                if (UpdateManager.lastCheckNote.isNotBlank()) {
                    Text(
                        text = UpdateManager.lastCheckNote,
                        fontSize = 12.sp,
                        color = accent
                    )
                }
            }
            TvActionPill(
                label = if (UpdateManager.isChecking) "Đang kiểm tra..." else "Kiểm tra cập nhật",
                primary = true,
                onClick = { scope.launch { UpdateManager.checkForUpdates(manual = true) } }
            )
            TvActionPill(
                label = "Đặt lại mặc định",
                onClick = { AppPreferences.resetToDefaults() }
            )
        }
    }
}

private enum class TvUpcomingTab(val viLabel: String, val enLabel: String) {
    UPCOMING("Sắp chiếu", "Upcoming"),
    UPDATING("Chờ cập nhật", "Updating"),
    AVAILABLE("Vừa có bản xem", "Just arrived"),
    REMINDERS("Đã đặt nhắc", "Reminders")
}

private enum class TvUpcomingTypeFilter(val key: String, val viLabel: String, val enLabel: String) {
    ALL("all", "Tất cả", "All"),
    MOVIE("movie", "Phim lẻ", "Movies"),
    SERIES("series", "Phim bộ", "Series"),
    ANIME("anime", "Anime", "Anime")
}

@Composable
private fun TvUpcomingHorizontalRail(
    items: List<UpcomingItem>,
    onSeeAll: () -> Unit,
    onItemClick: (UpcomingItem) -> Unit
) {
    val rowState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val cardRequesters = remember(items.size) { List(items.size) { FocusRequester() } }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = AppPreferences.tr("Phim sắp tới", "Coming soon"),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = ManiFlixColors.textPrimary(),
                modifier = Modifier.weight(1f)
            )

            TvActionPill(
                label = AppPreferences.tr("Xem tất cả", "See all"),
                onClick = onSeeAll
            )

            if (items.size > 1) {
                TvActionPill(
                    label = "",
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    onClick = {
                        scope.launch {
                            val first = rowState.firstVisibleItemIndex
                            val target = if (first <= 0) {
                                (items.size - 1).coerceAtLeast(0)
                            } else {
                                (first - 3).coerceAtLeast(0)
                            }
                            rowState.animateScrollToItem(target)
                        }
                    }
                )
                TvActionPill(
                    label = "",
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    onClick = {
                        scope.launch {
                            val first = rowState.firstVisibleItemIndex
                            val target = if (!rowState.canScrollForward || first + 3 >= items.size) {
                                0
                            } else {
                                (first + 3).coerceAtMost(items.lastIndex)
                            }
                            rowState.animateScrollToItem(target)
                        }
                    }
                )
            }
        }

        LazyRow(
            state = rowState,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            itemsIndexed(items, key = { _, it -> it.id }, contentType = { _, _ -> "upcoming_tv" }) { idx, item ->
                TvUpcomingCard(
                    item = item,
                    modifier = Modifier
                        .focusRequester(cardRequesters[idx])
                        .onPreviewKeyEvent { ev ->
                            if (items.size > 1 && ev.type == KeyEventType.KeyDown &&
                                idx == items.lastIndex && ev.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_RIGHT
                            ) {
                                scope.launch {
                                    rowState.animateScrollToItem(0)
                                    runCatching { cardRequesters[0].requestFocus() }
                                }
                                true
                            } else {
                                false
                            }
                        },
                    onClick = { onItemClick(item) }
                )
            }
        }
    }
}

@Composable
private fun TvUpcomingCard(
    item: UpcomingItem,
    modifier: Modifier = Modifier,
    width: Dp = 148.dp,
    onClick: () -> Unit
) {
    val uiLang = AppPreferences.uiLanguage
    val accent = ManiFlixColors.accent()
    val textPrimary = ManiFlixColors.textPrimary()
    val textSecondary = ManiFlixColors.textSecondary()
    val isReminded = UpcomingReminderHelper.isReminded(item.id)
    val isAvailable = item.lifecycle == "available" && item.availableSlug.isNotBlank()
    val isUpdating = item.lifecycle == "updating"

    val badgeBg = when {
        isAvailable -> Color(0xFF10B981)
        isUpdating -> Color(0xFFF59E0B)
        else -> Color(0xCC111216)
    }
    val badgeFg = if (isAvailable || isUpdating) Color(0xFF090D16) else Color.White

    Column(
        modifier = modifier.width(width),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        TvFocusableCard(
            cornerRadius = 16.dp,
            scaleOnFocus = 1.06f,
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ManiFlixColors.surfaceElevated())
            ) {
                CachedPosterImage(
                    url = item.displayPosterUrl,
                    fallbackUrl = item.displayBackdropUrl,
                    contentDescription = item.localizedTitle(uiLang),
                    contentScale = ContentScale.Crop,
                    maxWidthPx = 320,
                    maxHeightPx = 480,
                    modifier = Modifier.fillMaxSize()
                )

                Text(
                    text = item.countdownLabel(uiLang),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = badgeFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(badgeBg)
                        .border(0.6.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                        .padding(horizontal = 7.dp, vertical = 2.5.dp)
                )

                if (isReminded) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(accent)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = ManiFlixColors.onAccent(),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }

        Text(
            text = item.localizedTitle(uiLang),
            fontSize = 13.sp,
            lineHeight = 16.5.sp,
            fontWeight = FontWeight.Medium,
            color = textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        val meta = listOfNotNull(
            item.formattedReleaseDate().takeIf { it.isNotBlank() },
            item.categoryLabel(uiLang)
        ).joinToString(" • ")
        if (meta.isNotBlank()) {
            Text(
                text = meta,
                fontSize = 11.sp,
                color = textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TvUpcomingPane(
    onMovieClick: (slug: String, seedMovie: MovieItem?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accent = ManiFlixColors.accent()
    val textPrimary = ManiFlixColors.textPrimary()
    val textSecondary = ManiFlixColors.textSecondary()
    val uiLang = AppPreferences.uiLanguage

    var feed by remember { mutableStateOf<UpcomingFeedResult?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var selectedTab by rememberSaveable { mutableStateOf(TvUpcomingTab.UPCOMING) }
    var selectedType by rememberSaveable { mutableStateOf(TvUpcomingTypeFilter.ALL) }
    var selectedItem by remember { mutableStateOf<UpcomingItem?>(null) }

    suspend fun loadUpcoming(forceRefresh: Boolean = false) {
        isLoading = true
        errorMsg = null
        try {
            feed = ManiFlixApi.fetchUpcoming(forceRefresh = forceRefresh)
        } catch (t: Throwable) {
            if (feed == null) {
                errorMsg = ManiFlixApi.extractErrorMessage(
                    t,
                    AppPreferences.tr(
                        "Chưa tải được lịch phim sắp tới.",
                        "Could not load upcoming titles."
                    )
                )
            }
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadUpcoming(forceRefresh = false)
        UpcomingReminderHelper.checkRemindersAndNotify(context)
    }

    val allFeedMap = remember(feed) {
        val current = feed ?: return@remember emptyMap()
        (current.upcoming + current.updating + current.available).associateBy { it.id }
    }

    val remindedList = remember(UpcomingReminderHelper.reminders, allFeedMap) {
        UpcomingReminderHelper.reminders.map { saved -> allFeedMap[saved.id] ?: saved }
    }

    val itemsToShow = remember(feed, remindedList, selectedTab, selectedType) {
        val raw = when (selectedTab) {
            TvUpcomingTab.UPCOMING -> feed?.upcoming.orEmpty()
            TvUpcomingTab.UPDATING -> feed?.updating.orEmpty()
            TvUpcomingTab.AVAILABLE -> feed?.available.orEmpty()
            TvUpcomingTab.REMINDERS -> remindedList
        }
        if (selectedType == TvUpcomingTypeFilter.ALL) {
            raw
        } else {
            raw.filter { it.category.equals(selectedType.key, ignoreCase = true) }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = AppPreferences.tr("Phim sắp tới", "Coming soon"),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    Text(
                        text = AppPreferences.tr(
                            "Những bộ phim sắp ra rạp và chuẩn bị lên sóng.",
                            "Movies and shows heading to theaters and streaming soon."
                        ),
                        fontSize = 13.sp,
                        color = textSecondary
                    )
                }

                TvActionPill(
                    label = AppPreferences.tr("Làm mới", "Refresh"),
                    icon = Icons.Rounded.Refresh,
                    onClick = { scope.launch { loadUpcoming(forceRefresh = true) } }
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(TvUpcomingTab.entries, key = { it.name }) { tab ->
                    val count = when (tab) {
                        TvUpcomingTab.UPCOMING -> feed?.upcoming?.size ?: 0
                        TvUpcomingTab.UPDATING -> feed?.updating?.size ?: 0
                        TvUpcomingTab.AVAILABLE -> feed?.available?.size ?: 0
                        TvUpcomingTab.REMINDERS -> remindedList.size
                    }
                    val base = if (uiLang == "en") tab.enLabel else tab.viLabel
                    TvActionPill(
                        label = "$base ($count)",
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab }
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(TvUpcomingTypeFilter.entries, key = { it.key }) { filter ->
                    TvActionPill(
                        label = if (uiLang == "en") filter.enLabel else filter.viLabel,
                        selected = selectedType == filter,
                        onClick = { selectedType = filter }
                    )
                }
            }

            when {
                isLoading && feed == null && selectedTab != TvUpcomingTab.REMINDERS -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = accent)
                    }
                }
                errorMsg != null && feed == null && selectedTab != TvUpcomingTab.REMINDERS -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(text = errorMsg ?: "", fontSize = 15.sp, color = textSecondary)
                        Spacer(modifier = Modifier.height(12.dp))
                        TvActionPill(
                            label = AppPreferences.tr("Thử lại", "Try again"),
                            icon = Icons.Rounded.Refresh,
                            primary = true,
                            onClick = { scope.launch { loadUpcoming(forceRefresh = true) } }
                        )
                    }
                }
                itemsToShow.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (selectedTab == TvUpcomingTab.REMINDERS) {
                                AppPreferences.tr(
                                    "Bạn chưa đặt nhắc phim nào.",
                                    "No reminders saved yet."
                                )
                            } else {
                                AppPreferences.tr(
                                    "Chưa có phim nào trong mục này.",
                                    "No titles available in this section."
                                )
                            },
                            fontSize = 15.sp,
                            color = textSecondary
                        )
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        gridItems(itemsToShow, key = { it.id }, contentType = { "upcoming_tv" }) { item ->
                            TvUpcomingCard(
                                item = item,
                                width = 148.dp,
                                onClick = { selectedItem = item }
                            )
                        }
                    }
                }
            }
        }

        selectedItem?.let { current ->
            TvUpcomingDetailDialog(
                item = current,
                onDismiss = { selectedItem = null },
                onWatchAvailable = { slug ->
                    selectedItem = null
                    onMovieClick(slug, null)
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TvUpcomingDetailDialog(
    item: UpcomingItem,
    onDismiss: () -> Unit,
    onWatchAvailable: (slug: String) -> Unit
) {
    val context = LocalContext.current
    val uiLang = AppPreferences.uiLanguage
    val accent = ManiFlixColors.accent()
    val surface = ManiFlixColors.surface()
    val surfaceElevated = ManiFlixColors.surfaceElevated()
    val borderColor = ManiFlixColors.cardBorder()
    val textPrimary = ManiFlixColors.textPrimary()
    val textSecondary = ManiFlixColors.textSecondary()

    var enrichedItem by remember(item.id) { mutableStateOf(item) }
    var reminderNonce by remember(item.id) { mutableIntStateOf(0) }

    LaunchedEffect(item.id) {
        runCatching {
            ManiFlixApi.fetchUpcomingDetail(item.id)
        }.getOrNull()?.let { fresh ->
            enrichedItem = fresh
        }
    }

    val isReminded = remember(enrichedItem.id, UpcomingReminderHelper.remindedIds, reminderNonce) {
        UpcomingReminderHelper.isReminded(enrichedItem.id)
    }
    val hasWatchSlug = enrichedItem.availableSlug.isNotBlank()
    val trailerUrl = enrichedItem.resolvedTrailerUrl

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth(0.86f)
                .clip(RoundedCornerShape(22.dp))
                .background(surface)
                .border(1.dp, borderColor, RoundedCornerShape(22.dp))
                .verticalScroll(rememberScrollState())
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.Top
            ) {
                CachedPosterImage(
                    url = enrichedItem.displayPosterUrl,
                    fallbackUrl = enrichedItem.displayBackdropUrl,
                    contentDescription = enrichedItem.localizedTitle(uiLang),
                    contentScale = ContentScale.Crop,
                    maxWidthPx = 300,
                    maxHeightPx = 450,
                    modifier = Modifier
                        .width(142.dp)
                        .aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(surfaceElevated)
                        .border(0.8.dp, borderColor, RoundedCornerShape(14.dp))
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = enrichedItem.countdownLabel(uiLang),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (hasWatchSlug) Color(0xFF090D16) else Color.White,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (hasWatchSlug) Color(0xFF10B981)
                                    else if (enrichedItem.lifecycle == "updating") Color(0xFFF59E0B)
                                    else accent
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                        Text(
                            text = enrichedItem.categoryLabel(uiLang),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textPrimary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(surfaceElevated)
                                .border(0.6.dp, borderColor, CircleShape)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Text(
                        text = enrichedItem.localizedTitle(uiLang),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )

                    val sec = enrichedItem.localizedSubtitle(uiLang)
                    if (sec.isNotBlank()) {
                        Text(
                            text = sec,
                            fontSize = 13.5.sp,
                            color = textSecondary
                        )
                    }

                    val releaseDateStr = enrichedItem.formattedReleaseDate()
                    if (releaseDateStr.isNotBlank()) {
                        Text(
                            text = AppPreferences.tr(
                                "Lịch ra mắt: $releaseDateStr",
                                "Release date: $releaseDateStr"
                            ),
                            fontSize = 13.sp,
                            color = accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (enrichedItem.genres.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            enrichedItem.genres.forEach { genre ->
                                Text(
                                    text = genre,
                                    fontSize = 11.5.sp,
                                    color = textPrimary,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(surfaceElevated)
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = enrichedItem.overview.ifBlank {
                            AppPreferences.tr(
                                "Nội dung chi tiết đang được cập nhật thêm.",
                                "Synopsis details will be added soon."
                            )
                        },
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = textSecondary,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (hasWatchSlug) {
                    TvActionPill(
                        label = AppPreferences.tr("Xem phim ngay", "Watch now"),
                        icon = Icons.Rounded.PlayArrow,
                        primary = true,
                        onClick = { onWatchAvailable(enrichedItem.availableSlug) }
                    )
                }

                TvActionPill(
                    label = if (isReminded) {
                        AppPreferences.tr("Đã đặt nhắc", "Reminded")
                    } else {
                        AppPreferences.tr("Nhắc tôi", "Remind me")
                    },
                    icon = if (isReminded) {
                        Icons.Rounded.NotificationsActive
                    } else {
                        Icons.Rounded.NotificationsNone
                    },
                    selected = isReminded,
                    onClick = {
                        val nowReminded = UpcomingReminderHelper.toggleReminder(enrichedItem)
                        reminderNonce++
                        AppState.showBanner(
                            if (nowReminded) {
                                AppPreferences.tr(
                                    "Đã lưu nhắc phim sắp tới",
                                    "Saved to your upcoming reminders"
                                )
                            } else {
                                AppPreferences.tr("Đã bỏ nhắc phim này", "Reminder removed")
                            }
                        )
                    }
                )

                if (trailerUrl.isNotBlank()) {
                    TvActionPill(
                        label = AppPreferences.tr("Xem trailer", "Watch trailer"),
                        icon = Icons.Rounded.Slideshow,
                        onClick = {
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trailerUrl)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }.onFailure {
                                AppState.showBanner(
                                    AppPreferences.tr(
                                        "Không mở được liên kết trailer trên thiết bị này",
                                        "Could not open trailer on this TV"
                                    )
                                )
                            }
                        }
                    )
                }

                TvActionPill(
                    label = AppPreferences.tr("Đóng", "Close"),
                    icon = Icons.Rounded.Close,
                    onClick = onDismiss
                )
            }
        }
    }
}
