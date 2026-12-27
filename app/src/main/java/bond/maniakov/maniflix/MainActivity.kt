package bond.maniakov.maniflix

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bond.maniakov.maniflix.data.AppPreferences
import bond.maniakov.maniflix.data.AppState
import bond.maniakov.maniflix.data.CustomFontManager
import bond.maniakov.maniflix.data.SeasonalThemeManager
import bond.maniakov.maniflix.data.UpcomingReminderHelper
import bond.maniakov.maniflix.data.UpdateManager
import bond.maniakov.maniflix.model.MovieItem
import bond.maniakov.maniflix.model.UpcomingFeedResult
import bond.maniakov.maniflix.player.ManiFlixPlayerScreen
import bond.maniakov.maniflix.player.OrientationHelper
import bond.maniakov.maniflix.player.PlayerEngine
import bond.maniakov.maniflix.player.PlayerSessionHolder
import bond.maniakov.maniflix.ui.AdminScreen
import bond.maniakov.maniflix.ui.AuthSheetDialog
import bond.maniakov.maniflix.ui.CachedPosterImage
import bond.maniakov.maniflix.ui.DiscoverScreen
import bond.maniakov.maniflix.ui.LibraryScreen
import bond.maniakov.maniflix.ui.ManiFlixBrandBadge
import bond.maniakov.maniflix.ui.MovieDetailScreen
import bond.maniakov.maniflix.ui.SecretCatalogScreen
import bond.maniakov.maniflix.ui.SearchScreen
import bond.maniakov.maniflix.ui.SettingsScreen
import bond.maniakov.maniflix.ui.TvShellScreen
import bond.maniakov.maniflix.ui.UpcomingScreen
import bond.maniakov.maniflix.ui.UpdatePromptDialog
import bond.maniakov.maniflix.ui.appleGlassSurfaceModifier
import bond.maniakov.maniflix.ui.theme.ManiFlixColors
import bond.maniakov.maniflix.ui.theme.ManiFlixTheme

class MainActivity : ComponentActivity() {
    // Some TV boxes deliver keys to the activity before Compose has window focus.
    var setupKey: ((android.view.KeyEvent) -> Boolean)? = null
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean =
        setupKey?.invoke(event) == true || super.dispatchKeyEvent(event)


    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        AppPreferences.init(applicationContext)
        if (BuildConfig.DEBUG && intent.hasExtra("previewFold")) AppPreferences.hasCompletedLanguageSetup = true
        CustomFontManager.init(applicationContext)
        AppState.init(applicationContext)
        UpcomingReminderHelper.init(applicationContext)
        SeasonalThemeManager.init(applicationContext)
        SeasonalThemeManager.refresh(force = true)
        AppState.onLaunchInternalPlayer = { ctx, movie, servers, serverIdx, episodeIdx, resumeSec ->
            PlayerSessionHolder.open(ctx, movie, servers, serverIdx, episodeIdx, resumeSec)
        }

        handleDeepLink(intent)

        setContent {
            ManiFlixTheme {
                val isLight = ManiFlixColors.isLight()
                val isPlayerActive = AppState.isPlayerPresented && PlayerSessionHolder.activeEngine != null
                DisposableEffect(isLight, isPlayerActive) {
                    val lightBars = isLight && !isPlayerActive
                    enableEdgeToEdge(
                        statusBarStyle = if (lightBars) {
                            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                        } else {
                            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                        },
                        navigationBarStyle = if (lightBars) {
                            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                        } else {
                            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                        }
                    )
                    onDispose {}
                }

                RootScaffold(
                    onEnterPiP = { enterPiPMode() },
                    onClosePlayer = { closeInternalPlayer() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        SeasonalThemeManager.refresh()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "maniflix" && data.host == "movie") {
            val slug = data.pathSegments.firstOrNull { it.isNotBlank() }
                ?: data.lastPathSegment?.takeIf { it.isNotBlank() && it != "movie" }
            if (!slug.isNullOrBlank()) {
                val resumeParam = data.getQueryParameter("resume")
                AppState.deepLinkAutoWatch = resumeParam == "1" ||
                    resumeParam.equals("true", ignoreCase = true)
                AppState.deepLinkSlug = slug
            }
        }
    }

    fun enterPiPMode() {
        val supportsPiP = !usesTvLayout(this) &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        if (supportsPiP) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            enterPictureInPictureMode(params)
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (
            !usesTvLayout(this) &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE) &&
            AppState.isPlayerPresented &&
            AppPreferences.autoPiP &&
            PlayerSessionHolder.activeEngine != null
        ) {
            enterPiPMode()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        PlayerSessionHolder.isInPiPMode = isInPictureInPictureMode
    }

    private fun closeInternalPlayer() {
        AppState.isPlayerPresented = false
        PlayerSessionHolder.activeEngine?.shutdown()
        PlayerSessionHolder.stopCompletely()
        OrientationHelper.restoreBrowsingOrientation(this)
        AppState.requestImmediateWidgetRefresh()
    }
}

private enum class MainTab(
    val label: String,
    val icon: ImageVector
) {
    DISCOVER("Trang chủ", Icons.Rounded.VideoLibrary),
    SEARCH("Tìm kiếm", Icons.Rounded.Search),
    MUSIC("Nhạc", Icons.Rounded.MusicNote),
    LIBRARY("Tủ phim", Icons.Rounded.Bookmarks),
    SECRET("Bí mật", Icons.Rounded.VideoLibrary),
    ADMIN("Admin", Icons.Rounded.AdminPanelSettings),
    SETTINGS("Cài đặt", Icons.Rounded.Settings)
}

private data class DetailNavEntry(
    val slug: String,
    val seedMovie: MovieItem?
)

internal val LocalContentWidthDp = compositionLocalOf<Int?> { null }

@Composable
private fun RootScaffold(
    onEnterPiP: () -> Unit,
    onClosePlayer: () -> Unit
) {
    var musicSearchRequest by remember { mutableStateOf(0) }
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.DISCOVER) }
    var showUpcomingScreen by rememberSaveable { mutableStateOf(false) }
    var cachedUpcomingFeed by remember { mutableStateOf<UpcomingFeedResult?>(null) }
    val detailStack = remember { mutableStateListOf<DetailNavEntry>() }

    val rootContext = LocalContext.current
    val isTvMode = usesTvLayout(rootContext, LocalConfiguration.current)
    val selectLanguage: (String) -> Unit = { lang ->
        AppPreferences.uiLanguage = lang
        AppPreferences.defaultSubtitleLang = lang
        AppPreferences.hasCompletedLanguageSetup = true
    }
    // Don't mount the TV shell, update dialogs or deep-link player behind setup.
    if (isTvMode && !AppPreferences.hasCompletedLanguageSetup) {
        LanguageOnboardingOverlay(onSelectLanguage = selectLanguage, tv = true)
        return
    }

    LaunchedEffect(Unit) {
        AppState.bootstrapSession()
        AppState.refreshActiveAnnouncement()
        UpdateManager.checkForUpdates(manual = false)
        UpcomingReminderHelper.checkRemindersAndNotify(rootContext)
    }

    val isAdminUser = AppState.isLoggedIn && (AppState.currentUser?.hasAdminAccess == true)
    LaunchedEffect(isAdminUser) {
        if (!isAdminUser && selectedTab == MainTab.ADMIN) {
            selectedTab = MainTab.DISCOVER
        }
    }

    val incomingDeepLink = AppState.deepLinkSlug
    LaunchedEffect(incomingDeepLink) {
        if (!incomingDeepLink.isNullOrBlank()) {
            val autoWatch = AppState.deepLinkAutoWatch
            if (detailStack.lastOrNull()?.slug != incomingDeepLink) {
                detailStack.add(DetailNavEntry(incomingDeepLink, null))
            }
            AppState.deepLinkSlug = null
            AppState.deepLinkAutoWatch = false
            if (autoWatch) {
                AppState.quickWatch(rootContext, incomingDeepLink)
            }
        }
    }

    val activeEngine = PlayerSessionHolder.activeEngine
    val isPlayerOverlayVisible = AppState.isPlayerPresented && activeEngine != null
    val isPiP = PlayerSessionHolder.isInPiPMode
    val showMiniPlayer = activeEngine != null && !AppState.isPlayerPresented && !isPiP

    BackHandler(enabled = !isPlayerOverlayVisible && detailStack.isNotEmpty()) {
        detailStack.removeAt(detailStack.lastIndex)
    }
    BackHandler(enabled = !isPlayerOverlayVisible && detailStack.isEmpty() && showUpcomingScreen) {
        showUpcomingScreen = false
    }

    val bg = ManiFlixColors.background()
    val surface = ManiFlixColors.surface()
    val accent = ManiFlixColors.accent()
    val textPrimary = ManiFlixColors.textPrimary()
    val textSecondary = ManiFlixColors.textSecondary()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
    ) {
        val split = if (isTvMode || isPiP) null else windowDivider(constraints.maxWidth, constraints.maxHeight)
        val primary = pane(split, true)
        val secondary = pane(split, false)
        if (split != null) Box(Modifier.fillMaxSize().background(Color.Black))
        val paneSize = with(androidx.compose.ui.platform.LocalDensity.current) { split?.start?.toDp() }
        val isWideScreen = (if (split?.vertical == true) paneSize!! else maxWidth) >= 600.dp &&
            (if (split?.vertical == false) paneSize!! else maxHeight) >= 360.dp
        if (isTvMode) {
            val currentDetail = detailStack.lastOrNull()
            TvShellScreen(
                activeDetailSlug = currentDetail?.slug,
                activeDetailSeed = currentDetail?.seedMovie,
                onMovieClick = { slug, seed ->
                    detailStack.add(DetailNavEntry(slug, seed))
                },
                onCloseDetail = {
                    if (detailStack.isNotEmpty()) {
                        detailStack.removeAt(detailStack.lastIndex)
                    }
                },
                onClearDetails = {
                    detailStack.clear()
                }
            )
        } else {
            Row(modifier = primary.fillMaxSize().windowInsetsPadding(WindowInsets.captionBar)) {
            val borderColor = ManiFlixColors.cardBorder()
            val visibleTabs = MainTab.entries.filter { tab ->
                (tab != MainTab.SECRET || AppState.secretMode) &&
                    (tab != MainTab.ADMIN || isAdminUser)
            }
            if (isWideScreen && !isPlayerOverlayVisible && !isPiP) {
                Column(
                    modifier = Modifier
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
                        .width(78.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(24.dp))
                        .background(surface.copy(alpha = 0.96f))
                        .border(0.8.dp, borderColor, RoundedCornerShape(24.dp))
                        .padding(vertical = 14.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ManiFlixBrandBadge(size = 32.dp)
                    Spacer(modifier = Modifier.height(6.dp))
                    visibleTabs.forEach { tab ->
                        val selected = selectedTab == tab
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) accent.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable {
                                    if (tab == MainTab.SEARCH && selectedTab == MainTab.MUSIC) musicSearchRequest++ else selectedTab = tab
                                    showUpcomingScreen = false
                                    detailStack.clear()
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (selected) accent else textSecondary,
                                modifier = Modifier.size(21.dp)
                            )
                            Text(
                                text = tab.label,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) accent else textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = bg,
                bottomBar = {
                    if (!isPlayerOverlayVisible && !isPiP) {
                        if (isWideScreen) {
                            if (showMiniPlayer && activeEngine != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .navigationBarsPadding()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    MiniPlayerBar(
                                        engine = activeEngine,
                                        onExpand = { AppState.isPlayerPresented = true },
                                        onClose = onClosePlayer,
                                        modifier = Modifier
                                            .widthIn(max = 520.dp)
                                            .fillMaxWidth()
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (showMiniPlayer && activeEngine != null) {
                                    MiniPlayerBar(
                                        engine = activeEngine,
                                        onExpand = { AppState.isPlayerPresented = true },
                                        onClose = onClosePlayer,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(28.dp))
                                        .background(surface.copy(alpha = 0.96f))
                                        .border(0.8.dp, borderColor, RoundedCornerShape(28.dp))
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    visibleTabs.forEach { tab ->
                                        val selected = selectedTab == tab
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(22.dp))
                                                .background(if (selected) accent.copy(alpha = 0.16f) else Color.Transparent)
                                                .clickable {
                                                    if (tab == MainTab.SEARCH && selectedTab == MainTab.MUSIC) musicSearchRequest++ else selectedTab = tab
                                                    showUpcomingScreen = false
                                                    detailStack.clear()
                                                }
                                                .padding(vertical = 7.dp, horizontal = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Icon(
                                                imageVector = tab.icon,
                                                contentDescription = tab.label,
                                                tint = if (selected) accent else textSecondary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = tab.label,
                                                fontSize = 10.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (selected) accent else textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                BoxWithConstraints(Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalContentWidthDp provides maxWidth.value.toInt()) {
                val bottomPadding = innerPadding.calculateBottomPadding() + 12.dp
                val currentDetail = detailStack.lastOrNull().takeIf { split == null }
                if (currentDetail != null) {
                    MovieDetailScreen(
                        slug = currentDetail.slug,
                        seedMovie = currentDetail.seedMovie,
                        bottomContentPadding = bottomPadding,
                        onBack = {
                            if (detailStack.isNotEmpty()) {
                                detailStack.removeAt(detailStack.lastIndex)
                            }
                        },
                        onSelectMovie = { slug, seed ->
                            detailStack.add(DetailNavEntry(slug, seed))
                        }
                    )
                } else {
                    when (selectedTab) {
                        MainTab.DISCOVER -> {
                            if (showUpcomingScreen) {
                                UpcomingScreen(
                                    bottomContentPadding = bottomPadding,
                                    initialFeed = cachedUpcomingFeed,
                                    onBack = { showUpcomingScreen = false },
                                    onMovieClick = { slug, seed ->
                                        detailStack.add(DetailNavEntry(slug, seed))
                                    }
                                )
                            } else {
                                DiscoverScreen(
                                    bottomContentPadding = bottomPadding,
                                    onOpenUpcoming = { feed ->
                                        cachedUpcomingFeed = feed
                                        showUpcomingScreen = true
                                    },
                                    onMovieClick = { slug, seed ->
                                        detailStack.add(DetailNavEntry(slug, seed))
                                    }
                                )
                            }
                        }

                        MainTab.MUSIC -> MusicPane(Modifier.padding(bottom = bottomPadding), searchRequest = musicSearchRequest)
                        MainTab.SEARCH -> SearchScreen(
                            bottomContentPadding = bottomPadding,
                            onMovieClick = { slug, seed ->
                                detailStack.add(DetailNavEntry(slug, seed))
                            }
                        )

                        MainTab.LIBRARY -> LibraryScreen(
                            bottomContentPadding = bottomPadding,
                            onMovieClick = { slug, seed ->
                                detailStack.add(DetailNavEntry(slug, seed))
                            }
                        )

                        MainTab.SECRET -> SecretCatalogScreen(bottomContentPadding = bottomPadding) { slug, seed ->
                            detailStack.add(DetailNavEntry(slug, seed))
                        }

                        MainTab.ADMIN -> {
                            if (isAdminUser) {
                                AdminScreen(bottomContentPadding = bottomPadding)
                            } else {
                                DiscoverScreen(
                                    bottomContentPadding = bottomPadding,
                                    onMovieClick = { slug, seed ->
                                        detailStack.add(DetailNavEntry(slug, seed))
                                    }
                                )
                            }
                        }

                        MainTab.SETTINGS -> SettingsScreen(
                            bottomContentPadding = bottomPadding
                        )
                    }
                }
                }
                }
            }
        }
        }

        if (split != null) {
            BoxWithConstraints(secondary.fillMaxSize().background(bg).windowInsetsPadding(WindowInsets.safeDrawing)) {
                CompositionLocalProvider(LocalContentWidthDp provides maxWidth.value.toInt()) {
                    val detail = detailStack.lastOrNull()
                    when {
                        isPlayerOverlayVisible && activeEngine != null -> CompanionControls(activeEngine)
                        detail != null -> MovieDetailScreen(
                            slug = detail.slug, seedMovie = detail.seedMovie, bottomContentPadding = 16.dp,
                            onBack = { if (detailStack.isNotEmpty()) detailStack.removeAt(detailStack.lastIndex) },
                            onSelectMovie = { slug, seed -> detailStack.add(DetailNavEntry(slug, seed)) }
                        )
                        else -> SearchScreen { slug, seed -> detailStack.add(DetailNavEntry(slug, seed)) }
                    }
                }
            }
        }
        if (isPlayerOverlayVisible && activeEngine != null) {
            Box(
                modifier = primary
                    .fillMaxSize()
                    .background(Color.Black)
                    .windowInsetsPadding(WindowInsets.captionBar)
            ) {
                ManiFlixPlayerScreen(
                    engine = activeEngine,
                    isInPiP = isPiP,
                    onEnterPiP = onEnterPiP,
                    onClose = onClosePlayer
                )
            }
        }

        val activeNotice = AppState.activeAnnouncement
        val showNoticeBanner = activeNotice != null &&
            activeNotice.active &&
            activeNotice.id.isNotBlank() &&
            activeNotice.message.isNotBlank() &&
            activeNotice.id != AppPreferences.dismissedNoticeId &&
            !isPlayerOverlayVisible &&
            !isPiP

        AnimatedVisibility(
            visible = showNoticeBanner,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp, start = 14.dp, end = 14.dp)
        ) {
            if (activeNotice != null) {
                val levelColor = when (activeNotice.level.lowercase()) {
                    "important" -> accent
                    "warn" -> Color(0xFFF59E0B)
                    "maintenance" -> Color(0xFFEF4444)
                    else -> Color(0xFF38BDF8)
                }
                Row(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ManiFlixColors.surfaceElevated().copy(alpha = 0.96f))
                        .border(1.dp, levelColor.copy(alpha = 0.72f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(levelColor.copy(alpha = 0.16f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = null,
                            tint = levelColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (activeNotice.title.isNotBlank()) {
                            Text(
                                text = activeNotice.title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = activeNotice.message,
                            fontSize = 12.sp,
                            lineHeight = 16.5.sp,
                            color = textPrimary.copy(alpha = 0.90f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (activeNotice.linkUrl.isNotBlank()) {
                            Text(
                                text = activeNotice.linkLabel.ifBlank { "Xem chi tiết" },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = levelColor,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(levelColor.copy(alpha = 0.14f))
                                    .clickable {
                                        runCatching {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(activeNotice.linkUrl)).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            rootContext.startActivity(intent)
                                        }
                                    }
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            AppPreferences.dismissedNoticeId = activeNotice.id
                        },
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(surface)
                            .border(0.7.dp, ManiFlixColors.cardBorder(), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Đóng thông báo",
                            tint = textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = !AppState.globalBannerMessage.isNullOrBlank() && !isPiP,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 10.dp, start = 20.dp, end = 20.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ManiFlixColors.surfaceElevated().copy(alpha = 0.96f))
                    .border(0.7.dp, ManiFlixColors.cardBorder(), CircleShape)
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Text(
                    text = AppState.globalBannerMessage.orEmpty(),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (AppState.showAuthSheet) {
            AuthSheetDialog(
                onDismiss = { AppState.showAuthSheet = false }
            )
        }

        if (UpdateManager.showForceBlocker) {
            UpdatePromptDialog(
                isForced = true,
                onDismiss = {}
            )
        } else if (UpdateManager.showSoftPrompt) {
            UpdatePromptDialog(
                isForced = false,
                onDismiss = { UpdateManager.snoozeSoftUpdateFor24Hours() }
            )
        }

        if (!AppPreferences.hasCompletedLanguageSetup) {
            Box(primary.fillMaxSize()) { LanguageOnboardingOverlay(selectLanguage) }
        }
    }
}

@Composable
private fun LanguageOnboardingOverlay(
    onSelectLanguage: (String) -> Unit,
    tv: Boolean = false
) {
    val vietnamese = remember { FocusRequester() }
    val english = remember { FocusRequester() }
    val activity = LocalContext.current as? MainActivity
    var selected by rememberSaveable { mutableStateOf("vi") }
    val commit by rememberUpdatedState(onSelectLanguage)
    if (tv) {
        DisposableEffect(activity) {
            activity?.setupKey = { event ->
                val direction = when (event.keyCode) {
                    19, 21 -> "vi" // up / left
                    20, 22 -> "en" // down / right
                    else -> null
                }
                when {
                    direction != null -> {
                        if (event.action == android.view.KeyEvent.ACTION_DOWN) selected = direction
                        true
                    }
                    event.keyCode in listOf(23, 66, 96, 160) -> {
                        if (event.action == android.view.KeyEvent.ACTION_UP && !event.isCanceled) commit(selected)
                        true
                    }
                    else -> false
                }
            }
            onDispose { activity?.setupKey = null }
        }
        LaunchedEffect(selected) {
            androidx.compose.runtime.withFrameNanos { }
            (if (selected == "vi") vietnamese else english).requestFocus()
        }
    }
    val surface = ManiFlixColors.surface()
    val border = ManiFlixColors.cardBorder()
    val accent = ManiFlixColors.accent()
    val textPrimary = ManiFlixColors.textPrimary()
    val textSecondary = ManiFlixColors.textSecondary()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .padding(24.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(surface)
                .border(1.dp, border, RoundedCornerShape(22.dp))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Chọn ngôn ngữ / Choose Language",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary
            )
            Text(
                text = "Ngôn ngữ giao diện và phụ đề mặc định sẽ được tự động thiết lập theo lựa chọn của bạn.",
                fontSize = 13.sp,
                color = textSecondary
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    Triple("vi", "Tiếng Việt", "Giao diện Tiếng Việt + Phụ đề Tiếng Việt mặc định"),
                    Triple("en", "English", "English UI + English Subtitles by default")
                ).forEach { (code, title, subtitle) ->
                    val first = code == "vi"
                    val focused = tv && selected == code
                    val shape = RoundedCornerShape(14.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(if (focused) accent.copy(alpha = 0.2f) else ManiFlixColors.surfaceElevated())
                            .border(if (focused) 3.dp else 1.dp, if (focused) accent else accent.copy(alpha = 0.45f), shape)
                            .focusRequester(if (first) vietnamese else english)
                            .focusProperties {
                                if (tv && first) {
                                    right = english
                                    down = english
                                } else if (tv) {
                                    left = vietnamese
                                    up = vietnamese
                                }
                            }
                            .clickable { onSelectLanguage(code) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = title,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textPrimary
                        )
                        Text(
                            text = subtitle,
                            fontSize = 12.sp,
                            color = textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPlayerBar(
    engine: PlayerEngine,
    onExpand: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val textPrimary = ManiFlixColors.textPrimary()
    val textSecondary = ManiFlixColors.textSecondary()

    Row(
        modifier = modifier
            .then(appleGlassSurfaceModifier(cornerRadius = 16.dp))
            .clickable { onExpand() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CachedPosterImage(
            url = engine.movie.displayPosterUrl.ifBlank { engine.movie.displayThumbUrl },
            contentDescription = engine.movie.name,
            contentScale = ContentScale.Crop,
            maxWidthPx = 120,
            maxHeightPx = 120,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(ManiFlixColors.surfaceElevated())
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = engine.movie.name,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = engine.currentEpisode?.name?.takeIf { it.isNotBlank() } ?: "Đang phát",
                fontSize = 11.5.sp,
                color = textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(
            onClick = { engine.togglePlayPause() },
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                imageVector = if (engine.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (engine.isPlaying) "Tạm dừng" else "Phát",
                tint = textPrimary
            )
        }

        IconButton(
            onClick = onClose,
            modifier = Modifier.size(30.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Đóng trình phát",
                tint = textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
