package bond.maniakov.maniflix.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import bond.maniakov.maniflix.LocalContentWidthDp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bond.maniakov.maniflix.data.AppPreferences
import bond.maniakov.maniflix.data.AppState
import bond.maniakov.maniflix.data.ManiFlixApi
import bond.maniakov.maniflix.model.EpisodeServer
import bond.maniakov.maniflix.model.FranchiseSeason
import bond.maniakov.maniflix.model.HistoryEntry
import bond.maniakov.maniflix.model.MovieComment
import bond.maniakov.maniflix.model.MovieDetail
import bond.maniakov.maniflix.model.MovieItem
import bond.maniakov.maniflix.ui.theme.ManiFlixColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MovieDetailScreen(
    slug: String,
    seedMovie: MovieItem?,
    bottomContentPadding: Dp = 24.dp,
    onBack: () -> Unit,
    onSelectMovie: (slug: String, seedMovie: MovieItem?) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val accent = ManiFlixColors.accent()
    val bgColor = ManiFlixColors.background()
    val textPrimary = ManiFlixColors.textPrimary()
    val textSecondary = ManiFlixColors.textSecondary()
    val borderColor = ManiFlixColors.cardBorder()
    val isLight = ManiFlixColors.isLight()
    val screenWidthDp = (LocalContentWidthDp.current ?: LocalConfiguration.current.screenWidthDp)
    val isTwoPane = screenWidthDp >= 640

    var detail by remember(slug) { mutableStateOf<MovieDetail?>(null) }
    var servers by remember(slug) { mutableStateOf<List<EpisodeServer>>(emptyList()) }
    var franchiseSeasons by remember(slug) { mutableStateOf<List<FranchiseSeason>>(emptyList()) }
    var relatedMovies by remember(slug) { mutableStateOf<List<MovieItem>>(emptyList()) }
    var selectedServerIdx by remember(slug) { mutableIntStateOf(0) }
    var isFranchiseExpanded by remember(slug) { mutableStateOf(true) }
    var isLoading by remember(slug) { mutableStateOf(true) }
    var errorMsg by remember(slug) { mutableStateOf<String?>(null) }
    var retryNonce by remember(slug) { mutableIntStateOf(0) }
    var menuExpanded by remember { mutableStateOf(false) }

    var likeCount by remember(slug) { mutableIntStateOf(0) }
    var userLiked by remember(slug) { mutableStateOf(false) }
    var comments by remember(slug) { mutableStateOf<List<MovieComment>>(emptyList()) }
    var isCommunityLoading by remember(slug) { mutableStateOf(true) }
    var isLikeBusy by remember(slug) { mutableStateOf(false) }
    var isPostingComment by remember(slug) { mutableStateOf(false) }
    var commentText by remember(slug) { mutableStateOf("") }
    var guestAuthorName by remember(slug) { mutableStateOf("") }
    var commentError by remember(slug) { mutableStateOf<String?>(null) }

    LaunchedEffect(slug, AppState.authToken) {
        isCommunityLoading = true
        runCatching {
            val res = ManiFlixApi.fetchMovieCommunity(
                slug = slug,
                token = AppState.authToken.takeIf { it.isNotBlank() }
            )
            likeCount = res.likes
            userLiked = res.userLiked
            comments = res.comments
        }
        isCommunityLoading = false
    }

    LaunchedEffect(slug, retryNonce) {
        isLoading = true
        errorMsg = null
        val loadedMovie = try {
            val result = ManiFlixApi.fetchMovieDetail(slug)
            detail = result.movie
            servers = result.episodes
            if (result.movie == null) {
                errorMsg = AppPreferences.tr(
                    "Không tìm thấy thông tin cho phim này.",
                    "We couldn't find details for this title."
                )
            }
            result.movie
        } catch (t: Throwable) {
            errorMsg = ManiFlixApi.extractErrorMessage(
                t,
                AppPreferences.tr(
                    "Chưa tải được thông tin phim. Bạn thử lại nhé.",
                    "Couldn't load details right now. Please try again."
                )
            )
            null
        } finally {
            isLoading = false
        }

        if (loadedMovie != null) {
            // Fetch franchise seasons and related titles concurrently without blocking episodes/play button
            launch {
                franchiseSeasons = runCatching {
                    ManiFlixApi.fetchFranchise(slug, loadedMovie.name)
                }.getOrNull().orEmpty()
            }
            launch {
                val firstCatSlug = loadedMovie.category.firstOrNull { it.slug.isNotBlank() }?.slug
                val candidateList = runCatching { ManiFlixApi.fetchRelated(slug) }
                    .getOrNull().orEmpty().ifEmpty {
                        firstCatSlug?.let { cat -> runCatching { ManiFlixApi.fetchCategory(cat, 1) }.getOrNull() }.orEmpty()
                    }.ifEmpty {
                        runCatching { ManiFlixApi.fetchMovies(1) }.getOrNull().orEmpty()
                    }
                relatedMovies = candidateList
                    .filter { it.slug != slug && !AppState.isBlocked(it.slug) }
                    .distinctBy { it.slug }
                    .distinctBy { item ->
                        val title = item.originName.ifBlank { item.name }.trim().lowercase()
                        if (title.isBlank() || item.year == 0 || item.type == "series") item.slug
                        else "$title|"+item.year
                    }
                    .take(12)
            }
        }
    }

    val heroArtworkUrl = detail?.displayPosterUrl?.takeIf { it.isNotBlank() }
        ?: seedMovie?.displayPosterUrl?.takeIf { it.isNotBlank() }
        ?: detail?.displayThumbUrl?.takeIf { it.isNotBlank() }
        ?: seedMovie?.displayThumbUrl

    val resumeEntry = AppState.history.firstOrNull { it.slug == (detail?.slug ?: slug) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        AmbientArtworkBackground(
            imageUrl = heroArtworkUrl,
            height = 420.dp
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = bottomContentPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (isLight) ManiFlixColors.surface().copy(alpha = 0.85f)
                            else Color.Black.copy(alpha = 0.42f)
                        )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Quay lại",
                        tint = textPrimary
                    )
                }
            }

            if (!isTwoPane) {
                DetailHeroHeader(
                    heroArtworkUrl = heroArtworkUrl,
                    detail = detail,
                    seedMovie = seedMovie,
                    posterWidth = 158.dp,
                    posterHeight = 228.dp,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    borderColor = borderColor
                )
                Spacer(modifier = Modifier.height(18.dp))
            }

            if (isLoading) {
                if (isTwoPane) {
                    DetailHeroHeader(
                        heroArtworkUrl = heroArtworkUrl,
                        detail = detail,
                        seedMovie = seedMovie,
                        posterWidth = 180.dp,
                        posterHeight = 260.dp,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        borderColor = borderColor
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = accent, strokeWidth = 2.5.dp)
                }
            } else if (errorMsg != null) {
                if (isTwoPane) {
                    DetailHeroHeader(
                        heroArtworkUrl = heroArtworkUrl,
                        detail = detail,
                        seedMovie = seedMovie,
                        posterWidth = 180.dp,
                        posterHeight = 260.dp,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        borderColor = borderColor
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isTwoPane) 20.dp else 16.dp, vertical = 12.dp)
                        .then(appleGlassSurfaceModifier(cornerRadius = 16.dp))
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = errorMsg ?: "",
                        fontSize = 14.sp,
                        color = textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = {
                            triggerHaptic(haptic)
                            retryNonce++
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = ManiFlixColors.onAccent(),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = AppPreferences.tr("Thử lại", "Try again"),
                            fontWeight = FontWeight.SemiBold,
                            color = ManiFlixColors.onAccent()
                        )
                    }
                }
            } else {
                detail?.let { movie ->
                    val activeEpisodes = servers.getOrNull(selectedServerIdx)?.serverData.orEmpty()
                    val targetIdx = resumeEntry?.episodeIndex
                        ?.takeIf { it in activeEpisodes.indices }
                        ?: 0
                    val playLabel = if (
                        resumeEntry != null &&
                        resumeEntry.episodeName.isNotBlank() &&
                        targetIdx in activeEpisodes.indices
                    ) {
                        "Xem tiếp • ${resumeEntry.episodeName}"
                    } else {
                        "Phát"
                    }

                    val onPlayPrimary = {
                        triggerHaptic(haptic)
                        AppState.startPlayback(
                            context = context,
                            movie = movie,
                            servers = servers,
                            serverIndex = selectedServerIdx,
                            episodeIndex = targetIdx
                        )
                    }
                    val onToggleFavorite = {
                        triggerHaptic(haptic)
                        scope.launch { AppState.toggleFavorite(movie) }
                        Unit
                    }
                    val onPlayEpisode: (Int) -> Unit = { epIdx ->
                        triggerHaptic(haptic)
                        AppState.startPlayback(
                            context = context,
                            movie = movie,
                            servers = servers,
                            serverIndex = selectedServerIdx,
                            episodeIndex = epIdx
                        )
                    }
                    val onToggleLike: () -> Unit = {
                        if (!isLikeBusy) {
                            triggerHaptic(haptic)
                            scope.launch {
                                isLikeBusy = true
                                runCatching {
                                    val res = ManiFlixApi.toggleMovieLike(
                                        slug = slug,
                                        token = AppState.authToken.takeIf { it.isNotBlank() }
                                    )
                                    likeCount = res.likes
                                    userLiked = res.userLiked
                                }.onFailure { t ->
                                    AppState.showBanner(ManiFlixApi.extractErrorMessage(t, "Không thể cập nhật lượt thích"))
                                }
                                isLikeBusy = false
                            }
                        }
                    }
                    val onSubmitComment: () -> Unit = {
                        val trimmed = commentText.trim()
                        if (trimmed.length < 2) {
                            commentError = "Bình luận cần ít nhất 2 ký tự."
                        } else if (!isPostingComment) {
                            triggerHaptic(haptic)
                            scope.launch {
                                isPostingComment = true
                                commentError = null
                                runCatching {
                                    val updated = ManiFlixApi.postMovieComment(
                                        slug = slug,
                                        text = trimmed,
                                        authorName = guestAuthorName.trim(),
                                        token = AppState.authToken.takeIf { it.isNotBlank() }
                                    )
                                    comments = updated
                                    commentText = ""
                                }.onFailure { t ->
                                    commentError = ManiFlixApi.extractErrorMessage(t, "Không thể gửi bình luận.")
                                }
                                isPostingComment = false
                            }
                        }
                    }

                    if (isTwoPane) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(28.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(0.42f),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                DetailHeroHeader(
                                    heroArtworkUrl = heroArtworkUrl,
                                    detail = detail,
                                    seedMovie = seedMovie,
                                    posterWidth = 180.dp,
                                    posterHeight = 260.dp,
                                    textPrimary = textPrimary,
                                    textSecondary = textSecondary,
                                    borderColor = borderColor
                                )

                                DetailActionRow(
                                    movie = movie,
                                    playLabel = playLabel,
                                    hasEpisodes = activeEpisodes.isNotEmpty(),
                                    horizontalPadding = 0.dp,
                                    accent = accent,
                                    textPrimary = textPrimary,
                                    menuExpanded = menuExpanded,
                                    onMenuOpen = {
                                        triggerHaptic(haptic)
                                        menuExpanded = true
                                    },
                                    onMenuDismiss = { menuExpanded = false },
                                    onPlay = onPlayPrimary,
                                    onToggleFavorite = onToggleFavorite
                                )

                                DetailMetadataPills(
                                    movie = movie,
                                    horizontalPadding = 0.dp,
                                    textPrimary = textPrimary
                                )

                                DetailSynopsisSection(
                                    movie = movie,
                                    horizontalPadding = 0.dp,
                                    textPrimary = textPrimary,
                                    textSecondary = textSecondary
                                )

                                DetailCreditsSection(
                                    movie = movie,
                                    horizontalPadding = 0.dp,
                                    textPrimary = textPrimary,
                                    textSecondary = textSecondary
                                )
                            }

                            Column(
                                modifier = Modifier.weight(0.58f),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                DetailFranchiseSection(
                                    slug = slug,
                                    franchiseSeasons = franchiseSeasons,
                                    isFranchiseExpanded = isFranchiseExpanded,
                                    horizontalPadding = 0.dp,
                                    accent = accent,
                                    textPrimary = textPrimary,
                                    textSecondary = textSecondary,
                                    isLight = isLight,
                                    onToggleExpand = {
                                        isFranchiseExpanded = !isFranchiseExpanded
                                        triggerHaptic(haptic)
                                    },
                                    onSelectSeason = { seasonSlug ->
                                        triggerHaptic(haptic)
                                        onSelectMovie(seasonSlug, null)
                                    }
                                )

                                DetailEpisodesSection(
                                    servers = servers,
                                    selectedServerIdx = selectedServerIdx,
                                    resumeEntry = resumeEntry,
                                    horizontalPadding = 0.dp,
                                    accent = accent,
                                    textPrimary = textPrimary,
                                    isLight = isLight,
                                    onSelectServer = { idx ->
                                        selectedServerIdx = idx
                                        triggerHaptic(haptic)
                                    },
                                    onPlayEpisode = onPlayEpisode
                                )

                                DetailCommunitySection(
                                    likeCount = likeCount,
                                    userLiked = userLiked,
                                    isLikeBusy = isLikeBusy,
                                    comments = comments,
                                    isCommunityLoading = isCommunityLoading,
                                    commentText = commentText,
                                    onCommentTextChange = { commentText = it; commentError = null },
                                    guestAuthorName = guestAuthorName,
                                    onGuestAuthorChange = { guestAuthorName = it },
                                    isPostingComment = isPostingComment,
                                    commentError = commentError,
                                    horizontalPadding = 0.dp,
                                    accent = accent,
                                    textPrimary = textPrimary,
                                    textSecondary = textSecondary,
                                    borderColor = borderColor,
                                    onToggleLike = onToggleLike,
                                    onSubmitComment = onSubmitComment
                                )

                                DetailRelatedRail(
                                    relatedMovies = relatedMovies,
                                    horizontalPadding = 0.dp,
                                    cardWidth = 132.dp,
                                    textPrimary = textPrimary,
                                    onSelectMovie = onSelectMovie
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            DetailActionRow(
                                movie = movie,
                                playLabel = playLabel,
                                hasEpisodes = activeEpisodes.isNotEmpty(),
                                horizontalPadding = 16.dp,
                                accent = accent,
                                textPrimary = textPrimary,
                                menuExpanded = menuExpanded,
                                onMenuOpen = {
                                    triggerHaptic(haptic)
                                    menuExpanded = true
                                },
                                onMenuDismiss = { menuExpanded = false },
                                onPlay = onPlayPrimary,
                                onToggleFavorite = onToggleFavorite
                            )

                            DetailMetadataPills(
                                movie = movie,
                                horizontalPadding = 16.dp,
                                textPrimary = textPrimary
                            )

                            DetailFranchiseSection(
                                slug = slug,
                                franchiseSeasons = franchiseSeasons,
                                isFranchiseExpanded = isFranchiseExpanded,
                                horizontalPadding = 16.dp,
                                accent = accent,
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                isLight = isLight,
                                onToggleExpand = {
                                    isFranchiseExpanded = !isFranchiseExpanded
                                    triggerHaptic(haptic)
                                },
                                onSelectSeason = { seasonSlug ->
                                    triggerHaptic(haptic)
                                    onSelectMovie(seasonSlug, null)
                                }
                            )

                            DetailEpisodesSection(
                                servers = servers,
                                selectedServerIdx = selectedServerIdx,
                                resumeEntry = resumeEntry,
                                horizontalPadding = 16.dp,
                                accent = accent,
                                textPrimary = textPrimary,
                                isLight = isLight,
                                onSelectServer = { idx ->
                                    selectedServerIdx = idx
                                    triggerHaptic(haptic)
                                },
                                onPlayEpisode = onPlayEpisode
                            )

                            DetailSynopsisSection(
                                movie = movie,
                                horizontalPadding = 16.dp,
                                textPrimary = textPrimary,
                                textSecondary = textSecondary
                            )

                            DetailCreditsSection(
                                movie = movie,
                                horizontalPadding = 16.dp,
                                textPrimary = textPrimary,
                                textSecondary = textSecondary
                            )

                            DetailCommunitySection(
                                likeCount = likeCount,
                                userLiked = userLiked,
                                isLikeBusy = isLikeBusy,
                                comments = comments,
                                isCommunityLoading = isCommunityLoading,
                                commentText = commentText,
                                onCommentTextChange = { commentText = it; commentError = null },
                                guestAuthorName = guestAuthorName,
                                onGuestAuthorChange = { guestAuthorName = it },
                                isPostingComment = isPostingComment,
                                commentError = commentError,
                                horizontalPadding = 16.dp,
                                accent = accent,
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                borderColor = borderColor,
                                onToggleLike = onToggleLike,
                                onSubmitComment = onSubmitComment
                            )

                            DetailRelatedRail(
                                relatedMovies = relatedMovies,
                                horizontalPadding = 16.dp,
                                cardWidth = 120.dp,
                                textPrimary = textPrimary,
                                onSelectMovie = onSelectMovie
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailHeroHeader(
    heroArtworkUrl: String?,
    detail: MovieDetail?,
    seedMovie: MovieItem?,
    posterWidth: Dp,
    posterHeight: Dp,
    textPrimary: Color,
    textSecondary: Color,
    borderColor: Color
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val posterShape = RoundedCornerShape(12.dp)
        CachedPosterImage(
            url = heroArtworkUrl,
            contentDescription = detail?.name ?: seedMovie?.name,
            contentScale = ContentScale.Crop,
            maxWidthPx = 320,
            maxHeightPx = 480,
            modifier = Modifier
                .size(width = posterWidth, height = posterHeight)
                .clip(posterShape)
                .background(ManiFlixColors.surfaceElevated())
                .border(0.7.dp, borderColor, posterShape)
        )

        Spacer(modifier = Modifier.height(14.dp))

        val uiLang = AppPreferences.uiLanguage
        Text(
            text = detail?.localizedPrimaryTitle(uiLang) ?: seedMovie?.localizedPrimaryTitle(uiLang) ?: "",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp)
        )

        val originName = detail?.localizedSecondaryTitle(uiLang)?.takeIf { it.isNotBlank() }
            ?: seedMovie?.localizedSecondaryTitle(uiLang)?.takeIf { it.isNotBlank() }
        if (!originName.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = originName,
                fontSize = 14.sp,
                color = textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        val metaParts = listOfNotNull(
            (detail?.year?.takeIf { it > 0 } ?: seedMovie?.year?.takeIf { it > 0 })?.toString(),
            detail?.time?.takeIf { it.isNotBlank() } ?: seedMovie?.time?.takeIf { it.isNotBlank() },
            detail?.lang?.takeIf { it.isNotBlank() } ?: seedMovie?.lang?.takeIf { it.isNotBlank() }
        )
        if (metaParts.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = metaParts.joinToString(" • "),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DetailActionRow(
    movie: MovieDetail,
    playLabel: String,
    hasEpisodes: Boolean,
    horizontalPadding: Dp,
    accent: Color,
    textPrimary: Color,
    menuExpanded: Boolean,
    onMenuOpen: () -> Unit,
    onMenuDismiss: () -> Unit,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val menuMovie = remember(movie) { movie.toMovieItem() }
    val isFav = AppState.isFavorite(movie.slug)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = onPlay,
            enabled = hasEpisodes,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = accent,
                disabledContainerColor = accent.copy(alpha = 0.35f)
            ),
            modifier = Modifier
                .weight(1f)
                .height(46.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = ManiFlixColors.onAccent(),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = playLabel,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = ManiFlixColors.onAccent(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = appleGlassSurfaceModifier(cornerRadius = 12.dp)
                .size(46.dp)
                .clickable(onClick = onToggleFavorite)
        ) {
            Icon(
                imageVector = if (isFav) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                contentDescription = "Lưu tủ phim",
                tint = if (isFav) accent else textPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        Box {
            Box(
                contentAlignment = Alignment.Center,
                modifier = appleGlassSurfaceModifier(cornerRadius = 12.dp)
                    .size(46.dp)
                    .clickable(onClick = onMenuOpen)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = "Thêm tuỳ chọn",
                    tint = textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }

            MovieContextDropdownMenu(
                movie = menuMovie,
                expanded = menuExpanded,
                onDismiss = onMenuDismiss
            )
        }
    }
}

@Composable
private fun DetailMetadataPills(
    movie: MovieDetail,
    horizontalPadding: Dp,
    textPrimary: Color
) {
    val pills = buildList {
        movie.quality.takeIf { it.isNotBlank() }?.let { add(it) }
        movie.episodeCurrent.takeIf { it.isNotBlank() }?.let { add(it) }
        movie.country.take(3).forEach { c ->
            c.name.takeIf { it.isNotBlank() }?.let { add(it) }
        }
        movie.category.take(5).forEach { tag ->
            tag.name.takeIf { it.isNotBlank() }?.let { add(it) }
        }
    }.distinct()

    if (pills.isNotEmpty()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            itemsIndexed(pills) { _, pill ->
                Text(
                    text = pill,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = textPrimary,
                    modifier = appleGlassSurfaceModifier(cornerRadius = 50.dp)
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailFranchiseSection(
    slug: String,
    franchiseSeasons: List<FranchiseSeason>,
    isFranchiseExpanded: Boolean,
    horizontalPadding: Dp,
    accent: Color,
    textPrimary: Color,
    textSecondary: Color,
    isLight: Boolean,
    onToggleExpand: () -> Unit,
    onSelectSeason: (String) -> Unit
) {
    if (franchiseSeasons.size <= 1) return
    val uiLang = AppPreferences.uiLanguage

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .then(appleGlassSurfaceModifier(cornerRadius = 14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = FranchiseSeason.localizedHeader(uiLang, franchiseSeasons),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Text(
                text = if (isFranchiseExpanded) AppPreferences.tr("Thu gọn", "Collapse") else AppPreferences.tr("Mở rộng", "Expand"),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = textSecondary
            )

            Spacer(modifier = Modifier.width(4.dp))

            Icon(
                imageVector = if (isFranchiseExpanded) {
                    Icons.Rounded.KeyboardArrowUp
                } else {
                    Icons.Rounded.KeyboardArrowDown
                },
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }

        AnimatedVisibility(visible = isFranchiseExpanded) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                franchiseSeasons.forEach { season ->
                    val isCurrent = season.slug == slug
                    Box(
                        modifier = appleGlassSurfaceModifier(
                            cornerRadius = 10.dp,
                            highlighted = isCurrent
                        )
                            .clickable {
                                if (!isCurrent) {
                                    onSelectSeason(season.slug)
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = season.localizedLabel(uiLang, franchiseSeasons),
                            fontSize = 12.5.sp,
                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isCurrent && isLight) accent else textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailEpisodesSection(
    servers: List<EpisodeServer>,
    selectedServerIdx: Int,
    resumeEntry: HistoryEntry?,
    horizontalPadding: Dp,
    accent: Color,
    textPrimary: Color,
    isLight: Boolean,
    onSelectServer: (Int) -> Unit,
    onPlayEpisode: (Int) -> Unit
) {
    if (servers.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(servers) { idx, srv ->
                val selected = selectedServerIdx == idx
                Box(
                    modifier = appleGlassSurfaceModifier(
                        cornerRadius = 50.dp,
                        highlighted = selected
                    )
                        .clickable { onSelectServer(idx) }
                        .padding(horizontal = 13.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = srv.serverName,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected && isLight) accent else textPrimary
                    )
                }
            }
        }

        val activeServer = servers.getOrNull(selectedServerIdx)
        if (activeServer != null) {
            Text(
                text = "Danh sách tập (${activeServer.serverData.size})",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary,
                modifier = Modifier.padding(horizontal = horizontalPadding)
            )

            val watchedEpIdx = resumeEntry?.episodeIndex
            val rows = activeServer.serverData.chunked(4)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                var runningIndex = 0
                rows.forEach { rowEpisodes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowEpisodes.forEach { ep ->
                            val epIdx = runningIndex++
                            val isWatchedEp = watchedEpIdx == epIdx
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .then(
                                        appleGlassSurfaceModifier(
                                            cornerRadius = 9.dp,
                                            highlighted = isWatchedEp
                                        )
                                    )
                                    .clickable { onPlayEpisode(epIdx) }
                                    .padding(horizontal = 6.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = ep.name,
                                    fontSize = 12.sp,
                                    fontWeight = if (isWatchedEp) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isWatchedEp && isLight) accent else textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        repeat(4 - rowEpisodes.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailSynopsisSection(
    movie: MovieDetail,
    horizontalPadding: Dp,
    textPrimary: Color,
    textSecondary: Color
) {
    if (movie.plainSynopsis.isBlank()) return
    Column(
        modifier = Modifier.padding(horizontal = horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Giới thiệu",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = textPrimary
        )
        Text(
            text = movie.plainSynopsis,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = textSecondary
        )
    }
}

@Composable
private fun DetailCreditsSection(
    movie: MovieDetail,
    horizontalPadding: Dp,
    textPrimary: Color,
    textSecondary: Color
) {
    val directors = movie.director.filter { it.isNotBlank() }
    val actors = movie.actor.filter { it.isNotBlank() }
    if (directors.isEmpty() && actors.isEmpty()) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .then(appleGlassSurfaceModifier(cornerRadius = 14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (directors.isNotEmpty()) {
            DetailMetaLine(
                label = "Đạo diễn",
                value = directors.joinToString(", "),
                textPrimary = textPrimary,
                textSecondary = textSecondary
            )
        }
        if (actors.isNotEmpty()) {
            DetailMetaLine(
                label = "Diễn viên",
                value = actors.take(8).joinToString(", "),
                textPrimary = textPrimary,
                textSecondary = textSecondary
            )
        }
    }
}

@Composable
private fun DetailRelatedRail(
    relatedMovies: List<MovieItem>,
    horizontalPadding: Dp,
    cardWidth: Dp,
    textPrimary: Color,
    onSelectMovie: (slug: String, seedMovie: MovieItem?) -> Unit
) {
    if (relatedMovies.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Có thể bạn cũng thích",
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = textPrimary,
            modifier = Modifier.padding(horizontal = horizontalPadding)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            items(relatedMovies, key = { it.slug }, contentType = { "movie" }) { related ->
                MoviePosterCard(
                    movie = related,
                    modifier = Modifier.width(cardWidth),
                    onClick = { onSelectMovie(related.slug, related) }
                )
            }
        }
    }
}

@Composable
private fun DetailCommunitySection(
    likeCount: Int,
    userLiked: Boolean,
    isLikeBusy: Boolean,
    comments: List<MovieComment>,
    isCommunityLoading: Boolean,
    commentText: String,
    onCommentTextChange: (String) -> Unit,
    guestAuthorName: String,
    onGuestAuthorChange: (String) -> Unit,
    isPostingComment: Boolean,
    commentError: String?,
    horizontalPadding: Dp,
    accent: Color,
    textPrimary: Color,
    textSecondary: Color,
    borderColor: Color,
    onToggleLike: () -> Unit,
    onSubmitComment: () -> Unit
) {
    val isCommentBanned = AppState.currentUser?.commentBanned == true
    val surfaceColor = ManiFlixColors.surface()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .then(appleGlassSurfaceModifier(cornerRadius = 16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Bình luận (${comments.size})",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Row(
                modifier = appleGlassSurfaceModifier(
                    cornerRadius = 10.dp,
                    highlighted = userLiked
                )
                    .clickable(enabled = !isLikeBusy, onClick = onToggleLike)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ThumbUp,
                    contentDescription = "Thích phim",
                    tint = if (userLiked) accent else textSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (userLiked) "Đã thích ($likeCount)" else "Thích ($likeCount)",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (userLiked) accent else textPrimary,
                    maxLines = 1
                )
            }
        }

        if (isCommentBanned) {
            Text(
                text = "Tài khoản của bạn đang bị hạn chế bình luận.",
                fontSize = 12.5.sp,
                color = Color(0xFFFF453A),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFF453A).copy(alpha = 0.12f))
                    .border(0.7.dp, Color(0xFFFF453A).copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            )
        } else {
            if (!AppState.isLoggedIn) {
                OutlinedTextField(
                    value = guestAuthorName,
                    onValueChange = onGuestAuthorChange,
                    placeholder = {
                        Text(
                            text = "Tên hiển thị (tuỳ chọn)",
                            fontSize = 12.5.sp,
                            color = textSecondary
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = textPrimary,
                        unfocusedTextColor = textPrimary,
                        cursorColor = accent,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = borderColor,
                        focusedContainerColor = surfaceColor,
                        unfocusedContainerColor = surfaceColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = onCommentTextChange,
                    placeholder = {
                        Text(
                            text = "Chia sẻ cảm nhận về phim...",
                            fontSize = 13.sp,
                            color = textSecondary
                        )
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = textPrimary,
                        unfocusedTextColor = textPrimary,
                        cursorColor = accent,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = borderColor,
                        focusedContainerColor = surfaceColor,
                        unfocusedContainerColor = surfaceColor
                    ),
                    modifier = Modifier.weight(1f)
                )

                Button(
                    onClick = onSubmitComment,
                    enabled = !isPostingComment && commentText.trim().length >= 2,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        disabledContainerColor = accent.copy(alpha = 0.35f)
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    if (isPostingComment) {
                        CircularProgressIndicator(
                            color = ManiFlixColors.onAccent(),
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Gửi bình luận",
                            tint = ManiFlixColors.onAccent(),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (!commentError.isNullOrBlank()) {
                Text(
                    text = commentError,
                    fontSize = 12.sp,
                    color = Color(0xFFFF453A)
                )
            }
        }

        if (isCommunityLoading && comments.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = accent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else if (comments.isEmpty()) {
            Text(
                text = "Chưa có bình luận nào. Hãy là người đầu tiên để lại ý kiến!",
                fontSize = 12.5.sp,
                color = textSecondary,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                comments.take(30).forEachIndexed { idx, comment ->
                    if (idx > 0) {
                        HorizontalDivider(color = borderColor.copy(alpha = 0.6f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        val initial = comment.author.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "U"
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    if (comment.isAdmin) accent.copy(alpha = 0.22f)
                                    else surfaceColor
                                )
                                .border(
                                    0.7.dp,
                                    if (comment.isAdmin) accent.copy(alpha = 0.65f) else borderColor,
                                    CircleShape
                                )
                        ) {
                            Text(
                                text = initial,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (comment.isAdmin) accent else textPrimary
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = comment.author.ifBlank { "Khán giả" },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (comment.isAdmin) {
                                    Text(
                                        text = "Admin",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(accent.copy(alpha = 0.16f))
                                            .border(0.6.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 1.5.dp)
                                    )
                                } else if (comment.isMember) {
                                    Text(
                                        text = "Thành viên",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF10B981),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF10B981).copy(alpha = 0.14f))
                                            .padding(horizontal = 6.dp, vertical = 1.5.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    text = formatCommentTimeAgo(comment.createdAt),
                                    fontSize = 11.sp,
                                    color = textSecondary,
                                    maxLines = 1
                                )
                            }

                            Text(
                                text = comment.text,
                                fontSize = 13.sp,
                                lineHeight = 18.5.sp,
                                color = textPrimary.copy(alpha = 0.90f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailMetaLine(
    label: String,
    value: String,
    textPrimary: Color,
    textSecondary: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = textSecondary
        )
        Text(
            text = value,
            fontSize = 13.5.sp,
            color = textPrimary,
            lineHeight = 18.sp
        )
    }
}
