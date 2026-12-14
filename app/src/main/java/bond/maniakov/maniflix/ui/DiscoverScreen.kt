package bond.maniakov.maniflix.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.graphics.Brush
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
import bond.maniakov.maniflix.data.SeasonalThemeManager
import bond.maniakov.maniflix.model.HistoryEntry
import bond.maniakov.maniflix.model.MovieItem
import bond.maniakov.maniflix.model.UpcomingFeedResult
import bond.maniakov.maniflix.model.UpcomingItem
import bond.maniakov.maniflix.ui.theme.ManiFlixColors
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private data class DiscoverCategoryOption(
    val label: String,
    val apiSlug: String?
)

private val DISCOVER_CATEGORIES = listOf(
    DiscoverCategoryOption("Tất cả", null),
    DiscoverCategoryOption("Phim bộ", "phim-bo"),
    DiscoverCategoryOption("Phim lẻ", "phim-le"),
    DiscoverCategoryOption("Hoạt hình", "hoat-hinh"),
    DiscoverCategoryOption("Hành động", "hanh-dong"),
    DiscoverCategoryOption("Cổ trang", "co-trang"),
    DiscoverCategoryOption("Tình cảm", "tinh-cam"),
    DiscoverCategoryOption("Kinh dị", "kinh-di"),
    DiscoverCategoryOption("Viễn tưởng", "vien-tuong")
)

internal fun adaptiveGridColumns(screenWidthDp: Int): Int = when {
    screenWidthDp >= 1100 -> 6
    screenWidthDp >= 840 -> 5
    screenWidthDp >= 600 -> 4
    else -> AppPreferences.gridColumnsPhone.coerceIn(2, 3)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DiscoverScreen(
    bottomContentPadding: Dp = 16.dp,
    onOpenUpcoming: (UpcomingFeedResult?) -> Unit = {},
    onMovieClick: (slug: String, seedMovie: MovieItem?) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val accent = ManiFlixColors.accent()
    val bgColor = ManiFlixColors.background()
    val textPrimary = ManiFlixColors.textPrimary()
    val textSecondary = ManiFlixColors.textSecondary()

    var heroMovies by remember { mutableStateOf<List<MovieItem>>(emptyList()) }
    var seriesMovies by remember { mutableStateOf<List<MovieItem>>(emptyList()) }
    var singleMovies by remember { mutableStateOf<List<MovieItem>>(emptyList()) }
    var animeMovies by remember { mutableStateOf<List<MovieItem>>(emptyList()) }
    var filteredMovies by remember { mutableStateOf<List<MovieItem>>(emptyList()) }
    var upcomingFeed by remember { mutableStateOf<UpcomingFeedResult?>(null) }
    var selectedUpcomingItem by remember { mutableStateOf<UpcomingItem?>(null) }

    var selectedCategory by remember { mutableStateOf(DISCOVER_CATEGORIES.first()) }
    var currentPage by remember { mutableIntStateOf(1) }
    var hasMorePages by remember { mutableStateOf(true) }
    var isLoading by remember { mutableStateOf(true) }
    var isCategoryLoading by remember { mutableStateOf(false) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    suspend fun loadCatalog(refreshing: Boolean = false) {
        if (refreshing) isRefreshing = true else isLoading = true
        errorMessage = null
        scope.launch {
            runCatching {
                ManiFlixApi.fetchUpcoming(forceRefresh = refreshing)
            }.getOrNull()?.let { upcomingFeed = it }
        }
        try {
            val boot = AppState.fetchBootstrapDiscover(forceRefresh = refreshing)
            if (boot.heroMovies.isNotEmpty()) {
                heroMovies = boot.heroMovies
                if (selectedCategory.apiSlug == null) {
                    currentPage = 1
                    hasMorePages = boot.heroMovies.size >= 12
                }
            } else if (heroMovies.isEmpty()) {
                errorMessage = "Không thể tải danh sách phim."
            }
            if (boot.seriesMovies.isNotEmpty()) seriesMovies = boot.seriesMovies
            if (boot.singleMovies.isNotEmpty()) singleMovies = boot.singleMovies
            if (boot.animeMovies.isNotEmpty()) animeMovies = boot.animeMovies

            selectedCategory.apiSlug?.let { catSlug ->
                val catList = runCatching { ManiFlixApi.fetchCategory(catSlug, 1) }.getOrNull().orEmpty()
                filteredMovies = catList
                currentPage = 1
                hasMorePages = catList.size >= 12
            }
        } catch (t: Throwable) {
            if (heroMovies.isEmpty()) {
                errorMessage = t.localizedMessage ?: "Không thể kết nối máy chủ."
            }
        } finally {
            isLoading = false
            isRefreshing = false
        }
    }

    suspend fun selectCategory(cat: DiscoverCategoryOption) {
        selectedCategory = cat
        currentPage = 1
        if (cat.apiSlug == null) {
            filteredMovies = emptyList()
            hasMorePages = heroMovies.size >= 12
            return
        }
        isCategoryLoading = true
        try {
            val items = ManiFlixApi.fetchCategory(cat.apiSlug, 1)
            filteredMovies = items
            hasMorePages = items.size >= 12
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
        if (heroMovies.isEmpty()) {
            loadCatalog()
        }
    }

    val visibleHero = heroMovies.filter { !AppState.isBlocked(it.slug) }
    val featuredHero = visibleHero.take(5)
    val visibleSeries = (seriesMovies.ifEmpty { heroMovies.take(12) })
        .filter { !AppState.isBlocked(it.slug) }
    val visibleSingle = (singleMovies.ifEmpty { heroMovies.drop(4).take(12) })
        .filter { !AppState.isBlocked(it.slug) }
    val visibleAnime = animeMovies.filter { !AppState.isBlocked(it.slug) }
    val visibleUpcoming = remember(upcomingFeed) {
        val feed = upcomingFeed ?: return@remember emptyList()
        (feed.upcoming + feed.updating + feed.available)
            .distinctBy { it.id }
            .take(18)
    }
    val showSeasonalSection = selectedCategory.apiSlug == null &&
        SeasonalThemeManager.seasonalThemeEnabled &&
        !SeasonalThemeManager.activeSeason.equals("none", ignoreCase = true) &&
        SeasonalThemeManager.activeSeason.isNotBlank()
    val visibleSeasonalMovies = remember(SeasonalThemeManager.movies, AppState.blockedMovies) {
        SeasonalThemeManager.movies.filter { !AppState.isBlocked(it.slug) }
    }

    val activeGridItems = remember(selectedCategory, heroMovies, filteredMovies, AppState.blockedMovies) {
        val base = if (selectedCategory.apiSlug == null) heroMovies else filteredMovies
        base.filter { !AppState.isBlocked(it.slug) }
    }

    val pagerState = rememberPagerState(pageCount = { featuredHero.size.coerceAtLeast(1) })
    var heroSlideResetNonce by remember { mutableIntStateOf(0) }
    LaunchedEffect(featuredHero.size, heroSlideResetNonce, selectedCategory.apiSlug) {
        if (featuredHero.size <= 1 || selectedCategory.apiSlug != null) return@LaunchedEffect
        while (true) {
            kotlinx.coroutines.delay(5500L)
            if (!pagerState.isScrollInProgress) {
                val next = (pagerState.currentPage + 1) % featuredHero.size
                pagerState.animateScrollToPage(next)
            }
        }
    }
    val activeHeroUrl = featuredHero.getOrNull(pagerState.currentPage)?.let {
        it.displayPosterUrl.ifBlank { it.displayThumbUrl }
    } ?: featuredHero.firstOrNull()?.displayPosterUrl

    val configuration = LocalConfiguration.current
    val screenWidthDp = (LocalContentWidthDp.current ?: configuration.screenWidthDp)
    val screenHeightDp = configuration.screenHeightDp
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    val isWideScreen = screenWidthDp >= 600
    val isCompactHero = isLandscape || screenHeightDp < 540
    val heroHeight = if (isCompactHero) {
        (screenHeightDp * 0.56f).dp.coerceIn(220.dp, 280.dp)
    } else if (isWideScreen) {
        380.dp
    } else {
        348.dp
    }
    val railCardWidth = if (isWideScreen) 138.dp else 120.dp
    val gridColumns = adaptiveGridColumns(screenWidthDp)
    val gridRows = remember(activeGridItems, gridColumns) {
        activeGridItems.chunked(gridColumns)
    }
    val listState = rememberLazyListState()
    val showHeroSection = featuredHero.isNotEmpty() && selectedCategory.apiSlug == null && !(errorMessage != null && heroMovies.isEmpty())
    val surfaceElevated = ManiFlixColors.surfaceElevated()
    val cardBorder = ManiFlixColors.cardBorder()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { scope.launch { loadCatalog(refreshing = true) } },
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomContentPadding),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                if (!showHeroSection && !isLoading) {
                    item(key = "top_bar_spacer") {
                        Spacer(
                            modifier = Modifier
                                .statusBarsPadding()
                                .height(54.dp)
                        )
                    }
                }

                if (errorMessage != null && heroMovies.isEmpty()) {
                    item(key = "error_state") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp, vertical = 64.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WifiOff,
                                contentDescription = null,
                                tint = textSecondary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = errorMessage ?: "Lỗi kết nối",
                                fontSize = 14.sp,
                                color = textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { scope.launch { loadCatalog() } },
                                colors = ButtonDefaults.buttonColors(containerColor = accent)
                            ) {
                                Text("Thử lại", color = ManiFlixColors.onAccent())
                            }
                        }
                    }
                } else {
                    if (featuredHero.isNotEmpty() && selectedCategory.apiSlug == null) {
                        item(key = "hero_pager") {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    HorizontalPager(
                                        state = pagerState,
                                        contentPadding = PaddingValues(0.dp),
                                        pageSpacing = 0.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) { page ->
                                        val movie = featuredHero[page]
                                        HeroFeaturedCard(
                                            movie = movie,
                                            accent = accent,
                                            bgColor = bgColor,
                                            textPrimary = textPrimary,
                                            textSecondary = textSecondary,
                                            height = heroHeight,
                                            compact = isCompactHero,
                                            onClick = { onMovieClick(movie.slug, movie) }
                                        )
                                    }

                                    if (featuredHero.size > 1) {
                                        IconButton(
                                            onClick = {
                                                triggerHaptic(haptic)
                                                heroSlideResetNonce++
                                                val prev = if (pagerState.currentPage > 0) {
                                                    pagerState.currentPage - 1
                                                } else {
                                                    featuredHero.lastIndex
                                                }
                                                scope.launch { pagerState.animateScrollToPage(prev) }
                                            },
                                            modifier = Modifier
                                                .align(Alignment.CenterStart)
                                                .padding(start = 10.dp)
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(surfaceElevated.copy(alpha = 0.72f))
                                                .border(0.75.dp, cardBorder, CircleShape)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                                contentDescription = "Trước",
                                                tint = textPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                triggerHaptic(haptic)
                                                heroSlideResetNonce++
                                                val next = (pagerState.currentPage + 1) % featuredHero.size
                                                scope.launch { pagerState.animateScrollToPage(next) }
                                            },
                                            modifier = Modifier
                                                .align(Alignment.CenterEnd)
                                                .padding(end = 10.dp)
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(surfaceElevated.copy(alpha = 0.72f))
                                                .border(0.75.dp, cardBorder, CircleShape)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                contentDescription = "Tiếp",
                                                tint = textPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                if (featuredHero.size > 1) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        repeat(featuredHero.size) { index ->
                                            val active = pagerState.currentPage == index
                                            Box(
                                                modifier = Modifier
                                                    .width(if (active) 18.dp else 6.dp)
                                                    .height(5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (active) accent else textSecondary.copy(alpha = 0.35f)
                                                    )
                                                    .clickable {
                                                        heroSlideResetNonce++
                                                        scope.launch { pagerState.animateScrollToPage(index) }
                                                    }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else if (isLoading) {
                        item(key = "hero_skeleton") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(heroHeight)
                                    .background(
                                        Brush.verticalGradient(
                                            0.0f to surfaceElevated,
                                            0.75f to surfaceElevated.copy(alpha = 0.6f),
                                            1.0f to bgColor
                                        )
                                    )
                            )
                        }
                    }

                    if (AppState.visibleHistory.isNotEmpty() && selectedCategory.apiSlug == null) {
                        item(key = "continue_watching") {
                            ContinueWatchingRail(
                                entries = AppState.visibleHistory.take(10),
                                accent = accent,
                                onMovieClick = onMovieClick
                            )
                        }
                    }

                    if (showSeasonalSection) {
                        item(key = "seasonal_greeting") {
                            SeasonalGreetingBanner(
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                        if (visibleSeasonalMovies.isNotEmpty()) {
                            item(key = "rail_seasonal") {
                                HorizontalMovieRail(
                                    title = AppPreferences.tr("Phim gợi ý dịp lễ", "Seasonal Picks"),
                                    items = visibleSeasonalMovies,
                                    cardWidth = railCardWidth,
                                    enableLoopArrows = true,
                                    expandable = true,
                                    gridColumns = gridColumns,
                                    onMovieClick = onMovieClick
                                )
                            }
                        }
                    }

                    if (selectedCategory.apiSlug == null) {
                        if (visibleUpcoming.isNotEmpty()) {
                            item(key = "rail_upcoming") {
                                UpcomingHorizontalRail(
                                    items = visibleUpcoming,
                                    cardWidth = railCardWidth,
                                    onSeeAll = { onOpenUpcoming(upcomingFeed) },
                                    onItemClick = { selectedUpcomingItem = it }
                                )
                            }
                        }
                        if (visibleSeries.isNotEmpty()) {
                            item(key = "rail_series") {
                                HorizontalMovieRail(
                                    title = "Phim bộ mới",
                                    items = visibleSeries,
                                    cardWidth = railCardWidth,
                                    enableLoopArrows = true,
                                    gridColumns = gridColumns,
                                    onMovieClick = onMovieClick
                                )
                            }
                        }
                        if (visibleSingle.isNotEmpty()) {
                            item(key = "rail_single") {
                                HorizontalMovieRail(
                                    title = "Phim lẻ tuyển chọn",
                                    items = visibleSingle,
                                    cardWidth = railCardWidth,
                                    enableLoopArrows = true,
                                    gridColumns = gridColumns,
                                    onMovieClick = onMovieClick
                                )
                            }
                        }
                        if (visibleAnime.isNotEmpty()) {
                            item(key = "rail_anime") {
                                HorizontalMovieRail(
                                    title = "Hoạt hình & Anime",
                                    items = visibleAnime,
                                    cardWidth = railCardWidth,
                                    enableLoopArrows = true,
                                    gridColumns = gridColumns,
                                    onMovieClick = onMovieClick
                                )
                            }
                        }
                    }

                    item(key = "latest_header") {
                        Text(
                            text = if (selectedCategory.apiSlug == null) {
                                "Mới cập nhật"
                            } else {
                                selectedCategory.label
                            },
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    if (isCategoryLoading) {
                        item(key = "category_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = accent, strokeWidth = 2.5.dp)
                            }
                        }
                    } else if (gridRows.isEmpty()) {
                        item(key = "empty_grid") {
                            Text(
                                text = "Chưa có phim trong mục này.",
                                fontSize = 14.sp,
                                color = textSecondary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp)
                            )
                        }
                    } else {
                        items(
                            items = gridRows,
                            key = { row -> "${selectedCategory.label}-${row.joinToString("-") { it.slug }}" },
                            contentType = { "movie_row" }
                        ) { rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(11.dp)
                            ) {
                                rowItems.forEach { movie ->
                                    MoviePosterCard(
                                        movie = movie,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onMovieClick(movie.slug, movie) }
                                    )
                                }
                                repeat(gridColumns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }

                        if (hasMorePages) {
                            item(key = "load_more_footer") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    OutlinedButton(
                                        onClick = { scope.launch { loadMoreMovies() } },
                                        enabled = !isLoadingMore,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                    ) {
                                        if (isLoadingMore) {
                                            CircularProgressIndicator(
                                                color = accent,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Text(
                                                text = "Xem thêm phim",
                                                color = accent,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        SeasonalParticlesOverlay(modifier = Modifier.fillMaxSize())

        selectedUpcomingItem?.let { currentUpcoming ->
            UpcomingDetailBottomSheet(
                item = currentUpcoming,
                onDismiss = { selectedUpcomingItem = null },
                onWatchAvailable = { slug ->
                    selectedUpcomingItem = null
                    onMovieClick(slug, null)
                }
            )
        }

        // Slim transparent Editorial Noir top header: Kinetic Slash badge + scrollable pill chips + profile button
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0.0f to bgColor.copy(alpha = 0.88f),
                        0.68f to bgColor.copy(alpha = 0.50f),
                        1.0f to Color.Transparent
                    )
                )
                .statusBarsPadding()
                .padding(start = 12.dp, end = 10.dp, top = 8.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ManiFlixBrandBadge(
                size = 30.dp,
                modifier = Modifier.clickable {
                    triggerHaptic(haptic)
                    scope.launch {
                        if (selectedCategory.apiSlug != null) {
                            selectCategory(DISCOVER_CATEGORIES.first())
                        }
                        listState.animateScrollToItem(0)
                    }
                }
            )

            LazyRow(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(DISCOVER_CATEGORIES, key = { it.label }) { cat ->
                    val selected = selectedCategory.label == cat.label
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (selected) accent else surfaceElevated.copy(alpha = 0.84f)
                            )
                            .border(
                                width = 0.75.dp,
                                color = if (selected) accent else cardBorder,
                                shape = CircleShape
                            )
                            .clickable {
                                triggerHaptic(haptic)
                                scope.launch { selectCategory(cat) }
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = cat.label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) ManiFlixColors.onAccent() else textPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            IconButton(
                onClick = {
                    triggerHaptic(haptic)
                    AppState.showAuthSheet = true
                },
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(surfaceElevated.copy(alpha = 0.84f))
                    .border(0.75.dp, cardBorder, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountCircle,
                    contentDescription = "Tài khoản",
                    tint = if (AppState.isLoggedIn) accent else textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HeroFeaturedCard(
    movie: MovieItem,
    accent: Color,
    bgColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    height: Dp = 348.dp,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var menuExpanded by remember { mutableStateOf(false) }
    val isFav = AppState.isFavorite(movie.slug)
    val surfaceElevated = ManiFlixColors.surfaceElevated()
    val borderColor = ManiFlixColors.cardBorder()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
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
        val heroPrimary = movie.displayThumbUrl.ifBlank { movie.displayPosterUrl }
        val heroFallback = movie.displayPosterUrl.ifBlank { movie.displayThumbUrl }

        CachedPosterImage(
            url = heroPrimary,
            fallbackUrl = heroFallback,
            contentDescription = movie.name,
            contentScale = ContentScale.Crop,
            maxWidthPx = 960,
            maxHeightPx = 540,
            modifier = Modifier.fillMaxSize()
        )

        // Top seamless blend into bgColor behind slim top bar
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to bgColor.copy(alpha = 0.78f),
                        0.20f to bgColor.copy(alpha = 0.22f),
                        0.36f to Color.Transparent
                    )
                )
        )

        // Bottom seamless blend into bgColor
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.34f to Color.Transparent,
                        0.66f to bgColor.copy(alpha = 0.68f),
                        0.88f to bgColor.copy(alpha = 0.94f),
                        1.0f to bgColor
                    )
                )
        )

        SculptedSnowCapOverlay(
            slotKey = "hero-${movie.slug}",
            showIcicles = true,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .height(28.dp)
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = if (compact) 10.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                movie.quality.takeIf { it.isNotBlank() }?.let { q ->
                    val is4k = q.contains("4K", ignoreCase = true) || q.contains("2160")
                    Text(
                        text = if (is4k) "4K Ultra HD" else q,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (is4k) Color(0xFF090D16) else ManiFlixColors.onAccent(),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (is4k) Color(0xFFFBBF24) else accent)
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
                movie.lang.takeIf { it.isNotBlank() }?.let { lang ->
                    Text(
                        text = lang,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(surfaceElevated.copy(alpha = 0.84f))
                            .border(0.6.dp, borderColor, CircleShape)
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
                if (movie.year > 0) {
                    Text(
                        text = "${movie.year}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textSecondary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(surfaceElevated.copy(alpha = 0.84f))
                            .border(0.6.dp, borderColor, CircleShape)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            val uiLang = AppPreferences.uiLanguage
            Text(
                text = movie.localizedPrimaryTitle(uiLang),
                fontSize = if (compact) 18.sp else 21.sp,
                lineHeight = if (compact) 22.sp else 26.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary,
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis
            )

            if (!compact) {
                movie.localizedSecondaryTitle(uiLang).takeIf { it.isNotBlank() }?.let { origin ->
                    Text(
                        text = origin,
                        fontSize = 12.sp,
                        color = textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(1.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accent)
                        .clickable {
                            triggerHaptic(haptic)
                            scope.launch { AppState.quickWatch(context, movie.slug) }
                        }
                        .padding(horizontal = 16.dp, vertical = if (compact) 7.5.dp else 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = ManiFlixColors.onAccent(),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Xem ngay",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = ManiFlixColors.onAccent(),
                        maxLines = 1
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(surfaceElevated.copy(alpha = 0.88f))
                        .border(0.75.dp, borderColor, CircleShape)
                        .clickable {
                            triggerHaptic(haptic)
                            scope.launch { AppState.toggleFavoriteItem(movie) }
                        }
                        .padding(horizontal = 14.dp, vertical = if (compact) 7.5.dp else 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (isFav) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkAdd,
                        contentDescription = null,
                        tint = if (isFav) accent else textPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (isFav) "Đã lưu" else "Tủ phim",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = textPrimary,
                        maxLines = 1
                    )
                }
            }
        }

        Box(modifier = Modifier.align(Alignment.BottomEnd)) {
            MovieContextDropdownMenu(
                movie = movie,
                expanded = menuExpanded,
                onDismiss = { menuExpanded = false }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContinueWatchingRail(
    entries: List<HistoryEntry>,
    accent: Color,
    onMovieClick: (slug: String, seedMovie: MovieItem?) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val textPrimary = ManiFlixColors.textPrimary()
    val textSecondary = ManiFlixColors.textSecondary()
    val borderColor = ManiFlixColors.cardBorder()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Xem tiếp",
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = textPrimary,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(entries, key = { it.slug }, contentType = { "continue_entry" }) { entry ->
                val cardMovie = remember(entry) { entry.toMovieItem() }
                var menuExpanded by remember { mutableStateOf(false) }

                Column(
                    modifier = Modifier
                        .width(158.dp)
                        .combinedClickable(
                            onClick = {
                                triggerHaptic(haptic)
                                onMovieClick(entry.slug, cardMovie)
                            },
                            onLongClick = {
                                triggerHaptic(haptic, strong = true)
                                menuExpanded = true
                            }
                        ),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(158.dp)
                            .height(94.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ManiFlixColors.surfaceElevated())
                            .border(0.6.dp, borderColor, RoundedCornerShape(10.dp))
                    ) {
                        CachedPosterImage(
                            url = entry.displayPosterUrl,
                            contentDescription = cardMovie.name,
                            contentScale = ContentScale.Crop,
                            maxWidthPx = 320,
                            maxHeightPx = 190,
                            modifier = Modifier.fillMaxSize()
                        )

                        LinearProgressIndicator(
                            progress = { entry.progressRatio.coerceIn(0f, 1f) },
                            color = accent,
                            trackColor = Color.White.copy(alpha = 0.25f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                .height(3.dp)
                                .clip(CircleShape)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = cardMovie.name,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        Box {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(width = 22.dp, height = 20.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .clickable {
                                        triggerHaptic(haptic)
                                        menuExpanded = true
                                    }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreHoriz,
                                    contentDescription = "Tuỳ chọn phim",
                                    tint = textSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }

                            MovieContextDropdownMenu(
                                movie = cardMovie,
                                expanded = menuExpanded,
                                onDismiss = { menuExpanded = false }
                            )
                        }
                    }

                    Text(
                        text = entry.episodeName.takeIf { it.isNotBlank() } ?: "Xem tiếp",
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
private fun HorizontalMovieRail(
    title: String,
    items: List<MovieItem>,
    cardWidth: Dp = 120.dp,
    enableLoopArrows: Boolean = false,
    expandable: Boolean = false,
    gridColumns: Int = 3,
    onMovieClick: (slug: String, seedMovie: MovieItem?) -> Unit
) {
    val textPrimary = ManiFlixColors.textPrimary()
    val accent = ManiFlixColors.accent()
    val surfaceElevated = ManiFlixColors.surfaceElevated()
    val borderColor = ManiFlixColors.cardBorder()
    val railState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var expandedGrid by remember(title) { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (expandable && items.size > 4) {
                Text(
                    text = if (expandedGrid) {
                        AppPreferences.tr("Thu gọn 1 hàng", "Collapse")
                    } else {
                        AppPreferences.tr("Xem tất cả (${items.size})", "See all (${items.size})")
                    },
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(surfaceElevated.copy(alpha = 0.9f))
                        .border(0.75.dp, accent.copy(alpha = 0.45f), CircleShape)
                        .clickable { expandedGrid = !expandedGrid }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            if (enableLoopArrows && !expandedGrid && items.size > 1) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(surfaceElevated.copy(alpha = 0.9f))
                        .border(0.75.dp, borderColor, CircleShape)
                        .clickable {
                            scope.launch {
                                val first = railState.firstVisibleItemIndex
                                val target = if (first <= 0) {
                                    (items.size - 1).coerceAtLeast(0)
                                } else {
                                    (first - 2).coerceAtLeast(0)
                                }
                                railState.animateScrollToItem(target)
                            }
                        }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Trước",
                        tint = textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(surfaceElevated.copy(alpha = 0.9f))
                        .border(0.75.dp, borderColor, CircleShape)
                        .clickable {
                            scope.launch {
                                val first = railState.firstVisibleItemIndex
                                val target = if (!railState.canScrollForward || first + 2 >= items.size) {
                                    0
                                } else {
                                    (first + 2).coerceAtMost(items.lastIndex)
                                }
                                railState.animateScrollToItem(target)
                            }
                        }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Tiếp",
                        tint = textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (expandedGrid) {
            val cols = gridColumns.coerceAtLeast(2)
            val rows = remember(items, cols) { items.chunked(cols) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        rowItems.forEach { movie ->
                            MoviePosterCard(
                                movie = movie,
                                modifier = Modifier.weight(1f),
                                onClick = { onMovieClick(movie.slug, movie) }
                            )
                        }
                        repeat(cols - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            LazyRow(
                state = railState,
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                items(items, key = { it.slug }, contentType = { "movie" }) { movie ->
                    MoviePosterCard(
                        movie = movie,
                        modifier = Modifier.width(cardWidth),
                        onClick = { onMovieClick(movie.slug, movie) }
                    )
                }
            }
        }
    }
}

@Composable
private fun UpcomingHorizontalRail(
    items: List<UpcomingItem>,
    cardWidth: Dp = 120.dp,
    onSeeAll: () -> Unit,
    onItemClick: (UpcomingItem) -> Unit
) {
    val textPrimary = ManiFlixColors.textPrimary()
    val accent = ManiFlixColors.accent()
    val surfaceElevated = ManiFlixColors.surfaceElevated()
    val borderColor = ManiFlixColors.cardBorder()
    val railState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = AppPreferences.tr("Phim sắp tới", "Coming soon"),
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Text(
                text = AppPreferences.tr("Xem tất cả", "See all"),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = accent,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(surfaceElevated.copy(alpha = 0.9f))
                    .border(0.75.dp, accent.copy(alpha = 0.45f), CircleShape)
                    .clickable(onClick = onSeeAll)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )

            if (items.size > 1) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(surfaceElevated.copy(alpha = 0.9f))
                        .border(0.75.dp, borderColor, CircleShape)
                        .clickable {
                            scope.launch {
                                val first = railState.firstVisibleItemIndex
                                val target = if (first <= 0) {
                                    (items.size - 1).coerceAtLeast(0)
                                } else {
                                    (first - 2).coerceAtLeast(0)
                                }
                                railState.animateScrollToItem(target)
                            }
                        }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Trước",
                        tint = textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(surfaceElevated.copy(alpha = 0.9f))
                        .border(0.75.dp, borderColor, CircleShape)
                        .clickable {
                            scope.launch {
                                val first = railState.firstVisibleItemIndex
                                val target = if (!railState.canScrollForward || first + 2 >= items.size) {
                                    0
                                } else {
                                    (first + 2).coerceAtMost(items.lastIndex)
                                }
                                railState.animateScrollToItem(target)
                            }
                        }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Tiếp",
                        tint = textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        LazyRow(
            state = railState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            items(items, key = { it.id }, contentType = { "upcoming_card" }) { item ->
                UpcomingPosterCard(
                    item = item,
                    modifier = Modifier.width(cardWidth),
                    onClick = { onItemClick(item) }
                )
            }
        }
    }
}
