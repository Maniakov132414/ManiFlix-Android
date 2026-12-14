package bond.maniakov.maniflix.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bond.maniakov.maniflix.LocalContentWidthDp
import bond.maniakov.maniflix.data.AppPreferences
import bond.maniakov.maniflix.data.AppState
import bond.maniakov.maniflix.data.ManiFlixApi
import bond.maniakov.maniflix.data.UpcomingReminderHelper
import bond.maniakov.maniflix.model.MovieItem
import bond.maniakov.maniflix.model.UpcomingFeedResult
import bond.maniakov.maniflix.model.UpcomingItem
import bond.maniakov.maniflix.ui.theme.ManiFlixColors
import kotlinx.coroutines.launch

private enum class UpcomingTab(val viLabel: String, val enLabel: String) {
    UPCOMING("Sắp chiếu", "Upcoming"),
    UPDATING("Chờ cập nhật", "Updating"),
    AVAILABLE("Vừa có bản xem", "Just arrived"),
    REMINDERS("Đã đặt nhắc", "Reminders")
}

private enum class UpcomingTypeFilter(val key: String, val viLabel: String, val enLabel: String) {
    ALL("all", "Tất cả", "All"),
    MOVIE("movie", "Phim lẻ", "Movies"),
    SERIES("series", "Phim bộ", "Series"),
    ANIME("anime", "Anime", "Anime")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpcomingScreen(
    bottomContentPadding: Dp = 16.dp,
    initialFeed: UpcomingFeedResult? = null,
    onBack: () -> Unit,
    onMovieClick: (slug: String, seedMovie: MovieItem?) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val accent = ManiFlixColors.accent()
    val bgColor = ManiFlixColors.background()
    val surfaceElevated = ManiFlixColors.surfaceElevated()
    val cardBorder = ManiFlixColors.cardBorder()
    val textPrimary = ManiFlixColors.textPrimary()
    val textSecondary = ManiFlixColors.textSecondary()
    val uiLang = AppPreferences.uiLanguage

    var feed by remember { mutableStateOf(initialFeed) }
    var isLoading by remember { mutableStateOf(initialFeed == null) }
    var isRefreshing by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableStateOf(UpcomingTab.UPCOMING) }
    var selectedType by remember { mutableStateOf(UpcomingTypeFilter.ALL) }
    var selectedItem by remember { mutableStateOf<UpcomingItem?>(null) }

    suspend fun loadUpcoming(forceRefresh: Boolean = false) {
        if (forceRefresh) isRefreshing = true else if (feed == null) isLoading = true
        errorMsg = null
        try {
            feed = ManiFlixApi.fetchUpcoming(forceRefresh = forceRefresh)
        } catch (t: Throwable) {
            if (feed == null) {
                errorMsg = ManiFlixApi.extractErrorMessage(
                    t,
                    AppPreferences.tr(
                        "Chưa tải được lịch phim sắp tới. Bạn thử lại nhé.",
                        "Couldn't load upcoming releases right now."
                    )
                )
            }
        } finally {
            isLoading = false
            isRefreshing = false
        }
    }

    LaunchedEffect(Unit) {
        if (feed == null) {
            loadUpcoming(forceRefresh = false)
        }
        UpcomingReminderHelper.checkRemindersAndNotify(context)
    }

    val allFeedMap = remember(feed) {
        val current = feed ?: return@remember emptyMap()
        (current.upcoming + current.updating + current.available).associateBy { it.id }
    }

    val remindedList = remember(UpcomingReminderHelper.reminders, allFeedMap) {
        UpcomingReminderHelper.reminders.map { saved -> allFeedMap[saved.id] ?: saved }
    }

    val tabItems = remember(feed, remindedList, selectedTab, selectedType) {
        val raw = when (selectedTab) {
            UpcomingTab.UPCOMING -> feed?.upcoming.orEmpty()
            UpcomingTab.UPDATING -> feed?.updating.orEmpty()
            UpcomingTab.AVAILABLE -> feed?.available.orEmpty()
            UpcomingTab.REMINDERS -> remindedList
        }
        if (selectedType == UpcomingTypeFilter.ALL) {
            raw
        } else {
            raw.filter { it.category.equals(selectedType.key, ignoreCase = true) }
        }
    }

    val screenWidthDp = LocalContentWidthDp.current ?: LocalConfiguration.current.screenWidthDp
    val gridColumns = adaptiveGridColumns(screenWidthDp)
    val gridRows = remember(tabItems, gridColumns) { tabItems.chunked(gridColumns) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { scope.launch { loadUpcoming(forceRefresh = true) } },
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomContentPadding),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "upcoming_header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(start = 16.dp, end = 16.dp, top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    triggerHaptic(haptic)
                                    onBack()
                                },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(surfaceElevated)
                                    .border(0.75.dp, cardBorder, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = AppPreferences.tr("Quay lại", "Back"),
                                    tint = textPrimary
                                )
                            }

                            Text(
                                text = AppPreferences.tr("Phim sắp tới", "Coming soon"),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary,
                                modifier = Modifier.weight(1f)
                            )

                            IconButton(
                                onClick = {
                                    triggerHaptic(haptic)
                                    scope.launch { loadUpcoming(forceRefresh = true) }
                                },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(surfaceElevated)
                                    .border(0.75.dp, cardBorder, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = AppPreferences.tr("Làm mới", "Refresh"),
                                    tint = textPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        Text(
                            text = AppPreferences.tr(
                                "Những bộ phim sắp ra rạp và chuẩn bị lên sóng.",
                                "Movies and shows heading to theaters and streaming soon."
                            ),
                            fontSize = 13.5.sp,
                            color = textSecondary,
                            lineHeight = 19.sp
                        )
                    }
                }

                item(key = "upcoming_subtabs") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(UpcomingTab.entries, key = { it.name }) { tab ->
                            val count = when (tab) {
                                UpcomingTab.UPCOMING -> feed?.upcoming?.size ?: 0
                                UpcomingTab.UPDATING -> feed?.updating?.size ?: 0
                                UpcomingTab.AVAILABLE -> feed?.available?.size ?: 0
                                UpcomingTab.REMINDERS -> remindedList.size
                            }
                            val selected = selectedTab == tab
                            val labelBase = if (uiLang == "en") tab.enLabel else tab.viLabel
                            val pillLabel = if (count > 0 || tab == UpcomingTab.REMINDERS) {
                                "$labelBase ($count)"
                            } else {
                                labelBase
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) accent else surfaceElevated)
                                    .border(
                                        0.75.dp,
                                        if (selected) accent else cardBorder,
                                        CircleShape
                                    )
                                    .clickable {
                                        triggerHaptic(haptic)
                                        selectedTab = tab
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = pillLabel,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) ManiFlixColors.onAccent() else textPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                item(key = "upcoming_type_filters") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(UpcomingTypeFilter.entries, key = { it.key }) { typeFilter ->
                            val selected = selectedType == typeFilter
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) accent.copy(alpha = 0.16f) else Color.Transparent
                                    )
                                    .border(
                                        0.8.dp,
                                        if (selected) accent else cardBorder,
                                        CircleShape
                                    )
                                    .clickable {
                                        triggerHaptic(haptic)
                                        selectedType = typeFilter
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (uiLang == "en") typeFilter.enLabel else typeFilter.viLabel,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) accent else textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                when {
                    isLoading && feed == null && selectedTab != UpcomingTab.REMINDERS -> {
                        item(key = "upcoming_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 56.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = accent, strokeWidth = 2.5.dp)
                            }
                        }
                    }

                    errorMsg != null && feed == null && selectedTab != UpcomingTab.REMINDERS -> {
                        item(key = "upcoming_error") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WifiOff,
                                    contentDescription = null,
                                    tint = textSecondary,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = errorMsg ?: "",
                                    fontSize = 14.sp,
                                    color = textSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = { scope.launch { loadUpcoming(forceRefresh = true) } },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                                ) {
                                    Text(
                                        text = AppPreferences.tr("Thử lại", "Try again"),
                                        color = ManiFlixColors.onAccent()
                                    )
                                }
                            }
                        }
                    }

                    gridRows.isEmpty() -> {
                        item(key = "upcoming_empty") {
                            val emptyMsg = when (selectedTab) {
                                UpcomingTab.REMINDERS -> AppPreferences.tr(
                                    "Bạn chưa đặt nhắc phim nào. Mở một phim bạn mong chờ rồi chọn Nhắc tôi để nhận thông báo khi phim lên sóng.",
                                    "No reminders saved yet. Open any upcoming title and tap Remind me to get notified when it starts streaming."
                                )
                                UpcomingTab.AVAILABLE -> AppPreferences.tr(
                                    "Chưa có phim nào vừa chuyển sang bản xem trong mục này.",
                                    "No recently arrived titles match this filter yet."
                                )
                                UpcomingTab.UPDATING -> AppPreferences.tr(
                                    "Hiện chưa có phim nào đang chờ cập nhật nguồn xem.",
                                    "Nothing is waiting for stream updates right now."
                                )
                                UpcomingTab.UPCOMING -> AppPreferences.tr(
                                    "Chưa có phim sắp chiếu phù hợp với bộ lọc này.",
                                    "No upcoming releases match this filter."
                                )
                            }
                            Text(
                                text = emptyMsg,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = textSecondary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 32.dp)
                            )
                        }
                    }

                    else -> {
                        items(
                            items = gridRows,
                            key = { row -> "${selectedTab.name}-${selectedType.key}-${row.joinToString("-") { it.id }}" }
                        ) { rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(11.dp)
                            ) {
                                rowItems.forEach { item ->
                                    UpcomingPosterCard(
                                        item = item,
                                        modifier = Modifier.weight(1f),
                                        onClick = { selectedItem = item }
                                    )
                                }
                                repeat(gridColumns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedItem?.let { current ->
        UpcomingDetailBottomSheet(
            item = current,
            onDismiss = { selectedItem = null },
            onWatchAvailable = { slug ->
                selectedItem = null
                onMovieClick(slug, null)
            }
        )
    }
}

@Composable
fun UpcomingPosterCard(
    item: UpcomingItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val uiLang = AppPreferences.uiLanguage
    val accent = ManiFlixColors.accent()
    val primaryText = ManiFlixColors.textPrimary()
    val secondaryText = ManiFlixColors.textSecondary()
    val borderColor = ManiFlixColors.cardBorder()
    val isReminded = UpcomingReminderHelper.isReminded(item.id)
    val isAvailable = item.lifecycle == "available" && item.availableSlug.isNotBlank()
    val isUpdating = item.lifecycle == "updating"
    val cardShape = RoundedCornerShape(16.dp)

    val badgeBg = when {
        isAvailable -> Color(0xFF10B981)
        isUpdating -> Color(0xFFF59E0B)
        else -> Color(0xCC111216)
    }
    val badgeFg = when {
        isAvailable || isUpdating -> Color(0xFF090D16)
        else -> Color.White
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable {
                triggerHaptic(haptic)
                onClick()
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(cardShape)
                .background(ManiFlixColors.surfaceElevated())
                .border(0.75.dp, borderColor, cardShape)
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
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = badgeFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(CircleShape)
                    .background(badgeBg)
                    .border(0.6.dp, Color.White.copy(alpha = 0.22f), CircleShape)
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

        Spacer(modifier = Modifier.height(7.dp))

        Text(
            text = item.localizedTitle(uiLang),
            fontSize = 13.sp,
            lineHeight = 16.5.sp,
            fontWeight = FontWeight.Medium,
            color = primaryText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        val meta = listOfNotNull(
            item.formattedReleaseDate().takeIf { it.isNotBlank() },
            item.categoryLabel(uiLang)
        ).joinToString(" • ")

        if (meta.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = meta,
                fontSize = 11.sp,
                color = secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UpcomingDetailBottomSheet(
    item: UpcomingItem,
    onDismiss: () -> Unit,
    onWatchAvailable: (slug: String) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val uiLang = AppPreferences.uiLanguage
    val accent = ManiFlixColors.accent()
    val surface = ManiFlixColors.surface()
    val surfaceElevated = ManiFlixColors.surfaceElevated()
    val textPrimary = ManiFlixColors.textPrimary()
    val textSecondary = ManiFlixColors.textSecondary()
    val borderColor = ManiFlixColors.cardBorder()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var enrichedItem by remember(item.id) { mutableStateOf(item) }
    var reminderNonce by remember(item.id) { mutableIntStateOf(0) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            AppState.showBanner(
                AppPreferences.tr(
                    "Đã lưu nhắc hẹn. Bật thông báo cho ManiFlix nếu bạn muốn nhận tin đẩy.",
                    "Reminder saved. Enable notifications for ManiFlix if you want push alerts."
                )
            )
        }
    }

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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = surface,
        contentColor = textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(188.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(surfaceElevated)
                    .border(0.75.dp, borderColor, RoundedCornerShape(16.dp))
            ) {
                CachedPosterImage(
                    url = enrichedItem.displayBackdropUrl,
                    fallbackUrl = enrichedItem.displayPosterUrl,
                    contentDescription = enrichedItem.localizedTitle(uiLang),
                    contentScale = ContentScale.Crop,
                    maxWidthPx = 800,
                    maxHeightPx = 450,
                    modifier = Modifier.fillMaxSize()
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.55f to Color.Black.copy(alpha = 0.35f),
                                1.0f to Color.Black.copy(alpha = 0.82f)
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = enrichedItem.countdownLabel(uiLang),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (hasWatchSlug) Color(0xFF090D16) else Color.White,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (hasWatchSlug) Color(0xFF10B981)
                                else if (enrichedItem.lifecycle == "updating") Color(0xFFF59E0B)
                                else Color(0xCC111216)
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                    Text(
                        text = enrichedItem.categoryLabel(uiLang),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xB3111216))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    CachedPosterImage(
                        url = enrichedItem.displayPosterUrl,
                        fallbackUrl = enrichedItem.displayBackdropUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        maxWidthPx = 220,
                        maxHeightPx = 330,
                        modifier = Modifier
                            .width(66.dp)
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(10.dp))
                            .border(0.8.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = enrichedItem.localizedTitle(uiLang),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sec = enrichedItem.localizedSubtitle(uiLang)
                        if (sec.isNotBlank()) {
                            Text(
                                text = sec,
                                fontSize = 12.5.sp,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        val releaseFormatted = enrichedItem.formattedReleaseDate()
                        if (releaseFormatted.isNotBlank()) {
                            Text(
                                text = AppPreferences.tr(
                                    "Lịch ra mắt: $releaseFormatted",
                                    "Release date: $releaseFormatted"
                                ),
                                fontSize = 11.5.sp,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }
                    }
                }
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
                            fontWeight = FontWeight.Medium,
                            color = textPrimary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(surfaceElevated)
                                .border(0.6.dp, borderColor, CircleShape)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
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
                lineHeight = 20.sp,
                color = textSecondary
            )

            if (hasWatchSlug) {
                Button(
                    onClick = {
                        triggerHaptic(haptic)
                        onWatchAvailable(enrichedItem.availableSlug)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier
                        .fillMaxWidth()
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
                        text = AppPreferences.tr("Xem phim ngay", "Watch now"),
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = ManiFlixColors.onAccent()
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        triggerHaptic(haptic)
                        val nowReminded = UpcomingReminderHelper.toggleReminder(enrichedItem)
                        reminderNonce++
                        if (nowReminded) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !UpcomingReminderHelper.hasNotificationPermission(context)
                            ) {
                                runCatching {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            } else {
                                AppState.showBanner(
                                    AppPreferences.tr(
                                        "Sẽ báo bạn ngay khi phim có bản xem",
                                        "We'll notify you as soon as this title starts streaming"
                                    )
                                )
                            }
                        } else {
                            AppState.showBanner(
                                AppPreferences.tr("Đã bỏ nhắc phim này", "Reminder removed")
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Icon(
                        imageVector = if (isReminded) {
                            Icons.Rounded.NotificationsActive
                        } else {
                            Icons.Rounded.NotificationsNone
                        },
                        contentDescription = null,
                        tint = if (isReminded) accent else textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isReminded) {
                            AppPreferences.tr("Đã đặt nhắc", "Reminded")
                        } else {
                            AppPreferences.tr("Nhắc tôi", "Remind me")
                        },
                        color = if (isReminded) accent else textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        maxLines = 1
                    )
                }

                if (trailerUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            triggerHaptic(haptic)
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trailerUrl)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }.onFailure {
                                AppState.showBanner(
                                    AppPreferences.tr(
                                        "Không mở được ứng dụng xem trailer",
                                        "Could not open trailer link"
                                    )
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Slideshow,
                            contentDescription = null,
                            tint = textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = AppPreferences.tr("Xem trailer", "Watch trailer"),
                            color = textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
