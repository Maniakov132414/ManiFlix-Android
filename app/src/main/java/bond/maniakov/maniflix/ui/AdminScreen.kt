package bond.maniakov.maniflix.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bond.maniakov.maniflix.data.AppState
import bond.maniakov.maniflix.data.ManiFlixApi
import bond.maniakov.maniflix.model.AdminCommentRecord
import bond.maniakov.maniflix.model.AdminMarkerRecord
import bond.maniakov.maniflix.model.AdminReportRecord
import bond.maniakov.maniflix.model.AdminSystemStats
import bond.maniakov.maniflix.model.AdminUserRecord
import bond.maniakov.maniflix.model.AppAnnouncement
import bond.maniakov.maniflix.ui.theme.ManiFlixColors
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private enum class AdminSubTab(val label: String, val icon: ImageVector) {
    ANNOUNCEMENTS("Thông báo", Icons.Rounded.Campaign),
    USERS("Người dùng", Icons.Rounded.Group),
    COMMENTS("Bình luận", Icons.Rounded.ChatBubbleOutline),
    ADS_MARKERS("QC & Mốc cắt", Icons.Rounded.ContentCut),
    SYSTEM("Hệ thống", Icons.Rounded.Dns)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminScreen(
    bottomContentPadding: Dp = 24.dp,
    onBack: (() -> Unit)? = null
) {
    val user = AppState.currentUser
    val token = AppState.authToken
    if (user?.hasAdminAccess != true || token.isBlank()) {
        return
    }

    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val accent = ManiFlixColors.accent()
    val bgColor = ManiFlixColors.background()
    val surface = ManiFlixColors.surface()
    val surfaceElevated = ManiFlixColors.surfaceElevated()
    val textPrimary = ManiFlixColors.textPrimary()
    val textSecondary = ManiFlixColors.textSecondary()
    val borderColor = ManiFlixColors.cardBorder()
    val dangerColor = Color(0xFFFF453A)
    val okColor = Color(0xFF10B981)
    val warnColor = Color(0xFFF59E0B)

    var activeTab by rememberSaveable { mutableStateOf(AdminSubTab.ANNOUNCEMENTS) }
    var isBusy by remember { mutableStateOf(false) }

    var announcements by remember { mutableStateOf<List<AppAnnouncement>>(emptyList()) }
    var fundBannerEnabled by remember { mutableStateOf(AppState.fundBannerEnabled) }
    var users by remember { mutableStateOf<List<AdminUserRecord>>(emptyList()) }
    var comments by remember { mutableStateOf<List<AdminCommentRecord>>(emptyList()) }
    var reports by remember { mutableStateOf<List<AdminReportRecord>>(emptyList()) }
    var markers by remember { mutableStateOf<List<AdminMarkerRecord>>(emptyList()) }
    var systemStats by remember { mutableStateOf<AdminSystemStats?>(null) }

    // Announcement form states
    var annTitle by remember { mutableStateOf("") }
    var annMessage by remember { mutableStateOf("") }
    var annLevel by remember { mutableStateOf("info") }
    var annLinkUrl by remember { mutableStateOf("") }
    var annLinkLabel by remember { mutableStateOf("") }

    // Filter states
    var userSearch by remember { mutableStateOf("") }
    var commentFilter by remember { mutableStateOf("") }

    // Marker form states
    var mkSlug by remember { mutableStateOf("") }
    var mkEp by remember { mutableStateOf("1") }
    var mkType by remember { mutableStateOf("ad") }
    var mkStart by remember { mutableStateOf("") }
    var mkEnd by remember { mutableStateOf("") }
    var mkLabel by remember { mutableStateOf("") }

    suspend fun loadCurrentTab(tab: AdminSubTab) {
        isBusy = true
        try {
            when (tab) {
                AdminSubTab.ANNOUNCEMENTS -> {
                    val (list, fund) = ManiFlixApi.fetchAdminAnnouncements(token)
                    announcements = list
                    fundBannerEnabled = fund
                    AppState.fundBannerEnabled = fund
                }
                AdminSubTab.USERS -> {
                    users = ManiFlixApi.fetchAdminUsers(token)
                }
                AdminSubTab.COMMENTS -> {
                    comments = ManiFlixApi.fetchAdminComments(token)
                }
                AdminSubTab.ADS_MARKERS -> {
                    coroutineScope {
                        val repJob = async { ManiFlixApi.fetchAdminReports(token) }
                        val mkJob = async { ManiFlixApi.fetchAdminMarkers(token) }
                        reports = repJob.await()
                        markers = mkJob.await()
                    }
                }
                AdminSubTab.SYSTEM -> {
                    val stats = ManiFlixApi.fetchAdminSystem(token)
                    systemStats = stats
                    fundBannerEnabled = stats.fundBannerEnabled
                    AppState.fundBannerEnabled = stats.fundBannerEnabled
                }
            }
        } catch (t: Throwable) {
            AppState.showBanner(ManiFlixApi.extractErrorMessage(t, "Không thể tải dữ liệu quản trị"))
        } finally {
            isBusy = false
        }
    }

    LaunchedEffect(activeTab) {
        loadCurrentTab(activeTab)
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = textPrimary,
        unfocusedTextColor = textPrimary,
        cursorColor = accent,
        focusedBorderColor = accent,
        unfocusedBorderColor = borderColor,
        focusedContainerColor = surface,
        unfocusedContainerColor = surface
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = {
                        triggerHaptic(haptic)
                        onBack()
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(surfaceElevated)
                        .border(0.7.dp, borderColor, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Quay lại",
                        tint = textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .border(0.7.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Quản trị hệ thống",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (user.isSuperAdmin) "Super Admin • @${user.username}" else "Quản trị viên • @${user.username}",
                    fontSize = 11.5.sp,
                    color = textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = {
                    triggerHaptic(haptic)
                    scope.launch { loadCurrentTab(activeTab) }
                },
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(surfaceElevated)
                    .border(0.7.dp, borderColor, CircleShape)
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Làm mới",
                        tint = textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // 5-subtab scrollable bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AdminSubTab.entries.forEach { tab ->
                val selected = activeTab == tab
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) accent else surfaceElevated)
                        .border(
                            width = 0.75.dp,
                            color = if (selected) accent else borderColor,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            triggerHaptic(haptic)
                            activeTab = tab
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null,
                        tint = if (selected) ManiFlixColors.onAccent() else textSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = tab.label,
                        fontSize = 12.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) ManiFlixColors.onAccent() else textPrimary,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 6.dp,
                bottom = bottomContentPadding
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeTab) {
                AdminSubTab.ANNOUNCEMENTS -> {
                    item(key = "ann_form") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(surfaceElevated)
                                .border(0.75.dp, borderColor, RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Tạo thông báo nổi mới",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            OutlinedTextField(
                                value = annTitle,
                                onValueChange = { annTitle = it },
                                placeholder = { Text("Tiêu đề (tuỳ chọn)", color = textSecondary, fontSize = 13.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = annMessage,
                                onValueChange = { annMessage = it },
                                placeholder = { Text("Nội dung thông báo...", color = textSecondary, fontSize = 13.sp) },
                                maxLines = 3,
                                shape = RoundedCornerShape(12.dp),
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "info" to "Thông tin",
                                    "important" to "Quan trọng",
                                    "warn" to "Cảnh báo",
                                    "maintenance" to "Bảo trì"
                                ).forEach { (lvl, lbl) ->
                                    val selected = annLevel == lvl
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) accent.copy(alpha = 0.22f) else surface)
                                            .border(
                                                width = if (selected) 1.dp else 0.7.dp,
                                                color = if (selected) accent else borderColor,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable { annLevel = lvl }
                                            .padding(horizontal = 11.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = lbl,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) accent else textPrimary
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = annLinkLabel,
                                    onValueChange = { annLinkLabel = it },
                                    placeholder = { Text("Nhãn link", color = textSecondary, fontSize = 12.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.weight(0.42f)
                                )
                                OutlinedTextField(
                                    value = annLinkUrl,
                                    onValueChange = { annLinkUrl = it },
                                    placeholder = { Text("https://...", color = textSecondary, fontSize = 12.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.weight(0.58f)
                                )
                            }
                            Button(
                                onClick = {
                                    val msg = annMessage.trim()
                                    if (msg.isEmpty()) {
                                        AppState.showBanner("Vui lòng nhập nội dung thông báo")
                                        return@Button
                                    }
                                    scope.launch {
                                        isBusy = true
                                        runCatching {
                                            ManiFlixApi.createAdminAnnouncement(
                                                token = token,
                                                title = annTitle.trim(),
                                                message = msg,
                                                level = annLevel,
                                                linkUrl = annLinkUrl.trim(),
                                                linkLabel = annLinkLabel.trim()
                                            )
                                            annTitle = ""
                                            annMessage = ""
                                            annLinkUrl = ""
                                            annLinkLabel = ""
                                            loadCurrentTab(AdminSubTab.ANNOUNCEMENTS)
                                            AppState.refreshActiveAnnouncement()
                                            AppState.showBanner("Đã đăng thông báo mới")
                                        }.onFailure { t ->
                                            AppState.showBanner(ManiFlixApi.extractErrorMessage(t, "Không thể đăng thông báo"))
                                        }
                                        isBusy = false
                                    }
                                },
                                enabled = !isBusy && annMessage.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                            ) {
                                Text(
                                    text = "Đăng thông báo",
                                    fontWeight = FontWeight.SemiBold,
                                    color = ManiFlixColors.onAccent()
                                )
                            }
                        }
                    }

                    item(key = "ann_fund_toggle") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(surfaceElevated)
                                .border(0.75.dp, borderColor, RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Banner ủng hộ (Web)",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textPrimary
                                )
                                Text(
                                    text = if (fundBannerEnabled) "Đang bật trên trang chủ" else "Đang tắt",
                                    fontSize = 12.sp,
                                    color = textSecondary
                                )
                            }
                            Switch(
                                checked = fundBannerEnabled,
                                onCheckedChange = { next ->
                                    scope.launch {
                                        runCatching {
                                            val updated = ManiFlixApi.setFundBannerEnabled(token, next)
                                            fundBannerEnabled = updated
                                            AppState.fundBannerEnabled = updated
                                        }
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = accent
                                )
                            )
                        }
                    }

                    if (announcements.isEmpty() && !isBusy) {
                        item(key = "ann_empty") {
                            Text(
                                text = "Chưa có thông báo nào.",
                                fontSize = 13.sp,
                                color = textSecondary,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    } else {
                        items(announcements, key = { it.id.ifBlank { it.message + it.createdAt } }) { ann ->
                            val lvlColor = announcementLevelColor(ann.level, accent)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(surfaceElevated)
                                    .border(0.75.dp, if (ann.active) lvlColor.copy(alpha = 0.6f) else borderColor, RoundedCornerShape(16.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = ann.level.uppercase(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = lvlColor,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(lvlColor.copy(alpha = 0.16f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                    Text(
                                        text = if (ann.active) "Đang bật" else "Đã tắt",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (ann.active) okColor else textSecondary
                                    )
                                    Spacer(modifier = Modifier.weight(1f))
                                    Text(
                                        text = formatCommentTimeAgo(ann.createdAt),
                                        fontSize = 11.sp,
                                        color = textSecondary
                                    )
                                }
                                if (ann.title.isNotBlank()) {
                                    Text(
                                        text = ann.title,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textPrimary
                                    )
                                }
                                Text(
                                    text = ann.message,
                                    fontSize = 13.sp,
                                    color = textPrimary.copy(alpha = 0.9f),
                                    lineHeight = 18.sp
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                runCatching {
                                                    ManiFlixApi.toggleAdminAnnouncement(token, ann.id, !ann.active)
                                                    loadCurrentTab(AdminSubTab.ANNOUNCEMENTS)
                                                    AppState.refreshActiveAnnouncement()
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = if (ann.active) "Tắt" else "Kích hoạt",
                                            fontSize = 12.sp,
                                            color = if (ann.active) warnColor else okColor
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                runCatching {
                                                    ManiFlixApi.deleteAdminAnnouncement(token, ann.id)
                                                    loadCurrentTab(AdminSubTab.ANNOUNCEMENTS)
                                                    AppState.refreshActiveAnnouncement()
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("Xoá", fontSize = 12.sp, color = dangerColor)
                                    }
                                }
                            }
                        }
                    }
                }

                AdminSubTab.USERS -> {
                    item(key = "users_search") {
                        OutlinedTextField(
                            value = userSearch,
                            onValueChange = { userSearch = it },
                            placeholder = { Text("Tìm username hoặc tên hiển thị...", color = textSecondary, fontSize = 13.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    val filteredUsers = users.filter { u ->
                        val q = userSearch.trim()
                        q.isEmpty() ||
                            u.username.contains(q, ignoreCase = true) ||
                            u.displayName.contains(q, ignoreCase = true)
                    }

                    items(filteredUsers, key = { it.username }) { u ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(surfaceElevated)
                                .border(0.75.dp, borderColor, RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = u.displayName.ifBlank { u.username },
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "@${u.username} • ${u.favoritesCount} lưu • ${u.historyCount} xem",
                                        fontSize = 11.5.sp,
                                        color = textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                val roleText = when {
                                    u.isSuperAdmin -> "Super Admin"
                                    u.isAdmin -> "Admin"
                                    else -> "User"
                                }
                                val roleCol = if (u.isSuperAdmin || u.isAdmin) accent else textSecondary
                                Text(
                                    text = roleText,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = roleCol,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(roleCol.copy(alpha = 0.14f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }

                            if (u.commentBanned || u.banned) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (u.commentBanned) {
                                        Text(
                                            text = "Cấm bình luận",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = warnColor,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(warnColor.copy(alpha = 0.16f))
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (u.banned) {
                                        Text(
                                            text = "Đã khoá tài khoản",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = dangerColor,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(dangerColor.copy(alpha = 0.16f))
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            if (!u.isSuperAdmin) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AdminActionChip(
                                        label = if (u.isAdmin) "Gỡ Admin" else "Cấp Admin",
                                        tint = accent,
                                        borderColor = borderColor,
                                        onClick = {
                                            scope.launch {
                                                runCatching {
                                                    ManiFlixApi.setAdminUserRole(token, u.username, !u.isAdmin)
                                                    loadCurrentTab(AdminSubTab.USERS)
                                                }.onFailure { t ->
                                                    AppState.showBanner(ManiFlixApi.extractErrorMessage(t, "Lỗi cập nhật quyền"))
                                                }
                                            }
                                        }
                                    )
                                    AdminActionChip(
                                        label = if (u.commentBanned) "Mở bình luận" else "Cấm bình luận",
                                        tint = warnColor,
                                        borderColor = borderColor,
                                        onClick = {
                                            scope.launch {
                                                runCatching {
                                                    ManiFlixApi.setAdminUserStatus(token, u.username, commentBanned = !u.commentBanned)
                                                    loadCurrentTab(AdminSubTab.USERS)
                                                }.onFailure { t ->
                                                    AppState.showBanner(ManiFlixApi.extractErrorMessage(t, "Lỗi cập nhật trạng thái"))
                                                }
                                            }
                                        }
                                    )
                                    AdminActionChip(
                                        label = if (u.banned) "Mở khoá TK" else "Khoá TK",
                                        tint = dangerColor,
                                        borderColor = borderColor,
                                        onClick = {
                                            scope.launch {
                                                runCatching {
                                                    ManiFlixApi.setAdminUserStatus(token, u.username, banned = !u.banned)
                                                    loadCurrentTab(AdminSubTab.USERS)
                                                }.onFailure { t ->
                                                    AppState.showBanner(ManiFlixApi.extractErrorMessage(t, "Lỗi khoá tài khoản"))
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                AdminSubTab.COMMENTS -> {
                    item(key = "comments_filter") {
                        OutlinedTextField(
                            value = commentFilter,
                            onValueChange = { commentFilter = it },
                            placeholder = { Text("Lọc theo slug phim, tác giả hoặc nội dung...", color = textSecondary, fontSize = 13.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    val filteredComments = comments.filter { c ->
                        val q = commentFilter.trim()
                        q.isEmpty() ||
                            c.slug.contains(q, ignoreCase = true) ||
                            c.author.contains(q, ignoreCase = true) ||
                            c.text.contains(q, ignoreCase = true)
                    }

                    if (filteredComments.isEmpty() && !isBusy) {
                        item(key = "comments_empty") {
                            Text(
                                text = "Không có bình luận nào.",
                                fontSize = 13.sp,
                                color = textSecondary,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    } else {
                        items(filteredComments, key = { "${it.slug}_${it.id}" }) { c ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(surfaceElevated)
                                    .border(0.75.dp, borderColor, RoundedCornerShape(16.dp))
                                    .padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = c.author.ifBlank { "Khán giả" },
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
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
                                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                        Text(
                                            text = formatCommentTimeAgo(c.createdAt),
                                            fontSize = 11.sp,
                                            color = textSecondary
                                        )
                                    }
                                    Text(
                                        text = "Phim: ${c.slug}",
                                        fontSize = 11.sp,
                                        color = accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = c.text,
                                        fontSize = 13.sp,
                                        color = textPrimary.copy(alpha = 0.9f),
                                        lineHeight = 18.sp
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            runCatching {
                                                ManiFlixApi.deleteAdminComment(token, c.slug, c.id)
                                                comments = comments.filterNot { it.id == c.id && it.slug == c.slug }
                                                AppState.showBanner("Đã xoá bình luận")
                                            }.onFailure { t ->
                                                AppState.showBanner(ManiFlixApi.extractErrorMessage(t, "Không thể xoá bình luận"))
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(dangerColor.copy(alpha = 0.14f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Xoá bình luận",
                                        tint = dangerColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                AdminSubTab.ADS_MARKERS -> {
                    item(key = "reports_header") {
                        Text(
                            text = "Báo cáo chờ duyệt (${reports.size})",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                    }

                    if (reports.isEmpty()) {
                        item(key = "reports_empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(surfaceElevated)
                                    .border(0.75.dp, borderColor, RoundedCornerShape(16.dp))
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = "Không có báo cáo nào đang chờ duyệt.",
                                    fontSize = 13.sp,
                                    color = textSecondary
                                )
                            }
                        }
                    } else {
                        items(reports, key = { "rep_${it.id}" }) { rep ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(surfaceElevated)
                                    .border(0.75.dp, borderColor, RoundedCornerShape(16.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${rep.slug} • Tập ${rep.ep}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary
                                )
                                Text(
                                    text = "${rep.type.uppercase()} (${rep.reportType}) • ${rep.start.toInt()}s → ${rep.end.toInt()}s" +
                                        if (rep.label.isNotBlank()) " • ${rep.label}" else "",
                                    fontSize = 12.5.sp,
                                    color = textSecondary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                runCatching {
                                                    ManiFlixApi.handleAdminReportAction(token, rep.id, "approve")
                                                    loadCurrentTab(AdminSubTab.ADS_MARKERS)
                                                    AppState.showBanner("Đã duyệt mốc báo cáo")
                                                }.onFailure { t ->
                                                    AppState.showBanner(ManiFlixApi.extractErrorMessage(t, "Lỗi duyệt báo cáo"))
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = okColor),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Duyệt", fontSize = 12.5.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                runCatching {
                                                    ManiFlixApi.handleAdminReportAction(token, rep.id, "reject")
                                                    loadCurrentTab(AdminSubTab.ADS_MARKERS)
                                                    AppState.showBanner("Đã từ chối báo cáo")
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, tint = dangerColor, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Từ chối", fontSize = 12.5.sp, color = dangerColor, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }

                    item(key = "marker_form") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(surfaceElevated)
                                .border(0.75.dp, borderColor, RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Thêm mốc QC / Intro / Outro",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = mkSlug,
                                    onValueChange = { mkSlug = it },
                                    placeholder = { Text("slug-phim", color = textSecondary, fontSize = 12.5.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.weight(0.68f)
                                )
                                OutlinedTextField(
                                    value = mkEp,
                                    onValueChange = { mkEp = it },
                                    placeholder = { Text("Tập", color = textSecondary, fontSize = 12.5.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.weight(0.32f)
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("ad", "intro", "outro", "credit", "recap").forEach { t ->
                                    val selected = mkType == t
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) accent.copy(alpha = 0.22f) else surface)
                                            .border(0.75.dp, if (selected) accent else borderColor, RoundedCornerShape(10.dp))
                                            .clickable { mkType = t }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = t.uppercase(),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) accent else textPrimary
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = mkStart,
                                    onValueChange = { mkStart = it },
                                    placeholder = { Text("Bắt đầu (s)", color = textSecondary, fontSize = 12.5.sp) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = mkEnd,
                                    onValueChange = { mkEnd = it },
                                    placeholder = { Text("Kết thúc (s)", color = textSecondary, fontSize = 12.5.sp) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = mkLabel,
                                onValueChange = { mkLabel = it },
                                placeholder = { Text("Nhãn hiển thị (tuỳ chọn)", color = textSecondary, fontSize = 12.5.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    val s = mkStart.toDoubleOrNull()
                                    val e = mkEnd.toDoubleOrNull()
                                    if (mkSlug.isBlank() || s == null || e == null) {
                                        AppState.showBanner("Vui lòng nhập slug và thời gian hợp lệ")
                                        return@Button
                                    }
                                    val mode = when (mkType) {
                                        "ad" -> "cut"
                                        "credit" -> "mark"
                                        else -> "skip"
                                    }
                                    scope.launch {
                                        runCatching {
                                            ManiFlixApi.saveAdminMarker(
                                                token = token,
                                                slug = mkSlug.trim(),
                                                ep = mkEp.trim().ifBlank { "1" },
                                                type = mkType,
                                                mode = mode,
                                                start = s,
                                                end = e,
                                                label = mkLabel.trim()
                                            )
                                            mkStart = ""
                                            mkEnd = ""
                                            mkLabel = ""
                                            loadCurrentTab(AdminSubTab.ADS_MARKERS)
                                            AppState.showBanner("Đã lưu mốc thời gian")
                                        }.onFailure { t ->
                                            AppState.showBanner(ManiFlixApi.extractErrorMessage(t, "Không thể lưu mốc"))
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                            ) {
                                Text("Lưu mốc", fontWeight = FontWeight.SemiBold, color = ManiFlixColors.onAccent())
                            }
                        }
                    }

                    item(key = "markers_header") {
                        Text(
                            text = "Danh sách mốc hiện có (${markers.size})",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                    }

                    items(markers.take(60), key = { "${it.slug}_${it.ep}_${it.id}_${it.start}" }) { mk ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(surfaceElevated)
                                .border(0.75.dp, borderColor, RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${mk.slug} • Tập ${mk.ep}",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${mk.type.uppercase()} • ${mk.start}s - ${mk.end}s" +
                                        if (mk.label.isNotBlank()) " • ${mk.label}" else "",
                                    fontSize = 12.sp,
                                    color = textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        runCatching {
                                            ManiFlixApi.deleteAdminMarker(token, mk.slug, mk.ep, mk.id, mk.start)
                                            loadCurrentTab(AdminSubTab.ADS_MARKERS)
                                            AppState.showBanner("Đã xoá mốc")
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(dangerColor.copy(alpha = 0.14f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Xoá mốc",
                                    tint = dangerColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                AdminSubTab.SYSTEM -> {
                    item(key = "system_stats") {
                        val stats = systemStats
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(surfaceElevated)
                                .border(0.75.dp, borderColor, RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Tình trạng máy chủ",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            if (stats != null) {
                                AdminStatRow("Thời gian hoạt động", formatServerUptime(stats.uptimeSec), textPrimary, textSecondary)
                                AdminStatRow("Bộ nhớ RSS", "${stats.rssMb} MB", textPrimary, textSecondary)
                                AdminStatRow("Tài khoản đã đăng ký", "${stats.usersCount}", textPrimary, textSecondary)
                                AdminStatRow("Tổng bình luận", "${stats.commentsCount}", textPrimary, textSecondary)
                                AdminStatRow("Báo cáo chờ duyệt", "${stats.reportsCount}", textPrimary, textSecondary)
                            } else {
                                Text("Đang tải thông số...", fontSize = 13.sp, color = textSecondary)
                            }
                        }
                    }

                    item(key = "system_actions") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(surfaceElevated)
                                .border(0.75.dp, borderColor, RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Banner ủng hộ (Fund Banner)",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textPrimary
                                    )
                                    Text(
                                        text = if (fundBannerEnabled) "Đang bật" else "Đang tắt",
                                        fontSize = 12.sp,
                                        color = textSecondary
                                    )
                                }
                                Switch(
                                    checked = fundBannerEnabled,
                                    onCheckedChange = { next ->
                                        scope.launch {
                                            runCatching {
                                                val updated = ManiFlixApi.setFundBannerEnabled(token, next)
                                                fundBannerEnabled = updated
                                                AppState.fundBannerEnabled = updated
                                            }
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = accent
                                    )
                                )
                            }

                            Button(
                                onClick = {
                                    scope.launch {
                                        isBusy = true
                                        runCatching {
                                            ManiFlixApi.clearAdminCache(token)
                                            AppState.showBanner("Đã xoá bộ nhớ đệm máy chủ")
                                        }.onFailure { t ->
                                            AppState.showBanner(ManiFlixApi.extractErrorMessage(t, "Không thể xoá cache"))
                                        }
                                        isBusy = false
                                    }
                                },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                            ) {
                                Text(
                                    text = "Xoá Cache Server & Làm mới Bootstrap",
                                    fontWeight = FontWeight.SemiBold,
                                    color = ManiFlixColors.onAccent()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminActionChip(
    label: String,
    tint: Color,
    borderColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.14f))
            .border(0.7.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = tint
        )
    }
}

@Composable
private fun AdminStatRow(
    label: String,
    value: String,
    textPrimary: Color,
    textSecondary: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 13.sp, color = textSecondary)
        Text(text = value, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
    }
}

private fun announcementLevelColor(level: String, accent: Color): Color = when (level.lowercase()) {
    "important" -> accent
    "warn" -> Color(0xFFF59E0B)
    "maintenance" -> Color(0xFFEF4444)
    else -> Color(0xFF38BDF8)
}

private fun formatServerUptime(sec: Long): String {
    val days = sec / 86_400L
    val hours = (sec % 86_400L) / 3600L
    val mins = (sec % 3600L) / 60L
    return buildString {
        if (days > 0) append("${days}d ")
        append("${hours}h ${mins}m")
    }
}
