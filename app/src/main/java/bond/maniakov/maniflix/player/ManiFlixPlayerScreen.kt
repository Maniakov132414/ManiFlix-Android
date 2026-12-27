package bond.maniakov.maniflix.player

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.view.KeyEvent as AndroidKeyEvent
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView
import bond.maniakov.maniflix.usesTvLayout
import bond.maniakov.maniflix.data.AppPreferences
import bond.maniakov.maniflix.data.CustomFontManager
import bond.maniakov.maniflix.data.ExternalPlayerOption
import bond.maniakov.maniflix.data.SoundProfileMode
import bond.maniakov.maniflix.ui.theme.ManiFlixColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@OptIn(UnstableApi::class)
@Composable
fun ManiFlixPlayerScreen(
    engine: PlayerEngine,
    isInPiP: Boolean = PlayerSessionHolder.isInPiPMode,
    onEnterPiP: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val haptics = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val accentColor = ManiFlixColors.accent()
    val onAccentColor = ManiFlixColors.onAccent()

    var showControls by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var showEpisodeDrawer by remember { mutableStateOf(false) }
    var showAudioDrawer by remember { mutableStateOf(false) }
    var showSubtitleDrawer by remember { mutableStateOf(false) }
    var showAspectSheet by remember { mutableStateOf(false) }
    var showCustomHexDialog by remember { mutableStateOf(false) }
    var showFontImportDialog by remember { mutableStateOf(false) }
    var fontImportBusy by remember { mutableStateOf(false) }
    var fontImportError by remember { mutableStateOf<String?>(null) }

    var isLongPressBoosting by remember { mutableStateOf(false) }
    var seekPulseText by remember { mutableStateOf<String?>(null) }
    var gestureHudIcon by remember { mutableStateOf<ImageVector?>(null) }
    var gestureHudValue by remember { mutableFloatStateOf(0f) }

    var isDraggingScrubber by remember { mutableStateOf(false) }
    var scrubPreviewTime by remember { mutableFloatStateOf(0f) }
    var interactionNonce by remember { mutableStateOf(0) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    val isTvMode = usesTvLayout(context, configuration)
    val canRotateWindow = !isTvMode && activity != null && !OrientationHelper.followsWindow(activity)
    val rootFocusRequester = remember { FocusRequester() }
    val playPauseFocusRequester = remember { FocusRequester() }
    val retryFocusRequester = remember { FocusRequester() }

    val supportsPiP = remember(context, isTvMode) {
        !isTvMode &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }

    fun triggerHaptic(type: HapticFeedbackType = HapticFeedbackType.TextHandleMove) {
        if (AppPreferences.hapticsEnabled) {
            haptics.performHapticFeedback(type)
        }
    }

    val fontFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        fontImportBusy = true
        fontImportError = null
        scope.launch {
            val result = CustomFontManager.importFromUri(context, uri)
            fontImportBusy = false
            result.onSuccess { entry ->
                showFontImportDialog = false
                engine.showToast("Đã chọn font: ${entry.name}")
                triggerHaptic()
            }.onFailure { err ->
                fontImportError = err.message ?: "Không thể nhập tệp font này."
                showFontImportDialog = true
            }
        }
    }

    fun handleClose() {
        OrientationHelper.restoreBrowsingOrientation(activity)
        onClose()
    }

    fun bumpAutoHide() {
        interactionNonce += 1
    }

    fun triggerSeekPulse(text: String) {
        seekPulseText = text
        triggerHaptic()
        scope.launch {
            delay(650L)
            if (seekPulseText == text) {
                seekPulseText = null
            }
        }
    }

    BackHandler(enabled = !isInPiP) {
        handleClose()
    }

    DisposableEffect(activity) {
        val window = activity?.window
        val controller = if (window != null) {
            WindowCompat.getInsetsController(window, window.decorView)
        } else {
            null
        }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())

        if (AppPreferences.autoRotateLandscape) {
            OrientationHelper.setPlayerLandscape(activity, true)
        }

        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            if (window != null) {
                window.attributes = window.attributes.apply {
                    screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
            }
            OrientationHelper.restoreBrowsingOrientation(activity)
        }
    }

    LaunchedEffect(showControls, engine.isPlaying, isDraggingScrubber, interactionNonce, isLocked, isInPiP, showAspectSheet, showSubtitleDrawer, showAudioDrawer, showEpisodeDrawer) {
        if (showControls && engine.isPlaying && !isDraggingScrubber && !isInPiP && !showAspectSheet && !showSubtitleDrawer && !showAudioDrawer && !showEpisodeDrawer) {
            delay(4_000L)
            showControls = false
        }
    }

    LaunchedEffect(isInPiP, showControls, showEpisodeDrawer, showAudioDrawer, showSubtitleDrawer, showAspectSheet, engine.isFailed, engine.isFailed && seekPulseText != null) {
        if (!isInPiP && !showEpisodeDrawer && !showAudioDrawer && !showSubtitleDrawer && !showAspectSheet) {
            if (isTvMode && engine.isFailed && seekPulseText == null) {
                retryFocusRequester.requestFocus()
            } else if (showControls && isTvMode && !isLocked) {
                runCatching { playPauseFocusRequester.requestFocus() }
            } else {
                runCatching { rootFocusRequester.requestFocus() }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { containerSize = it }
            .focusRequester(rootFocusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (isInPiP || keyEvent.type != KeyEventType.KeyDown) {
                    return@onPreviewKeyEvent false
                }
                val code = keyEvent.nativeKeyEvent.keyCode
                // Let the focused button receive both halves of the remote click.
                if (isTvMode && engine.isFailed &&
                    (code == AndroidKeyEvent.KEYCODE_DPAD_CENTER || code == AndroidKeyEvent.KEYCODE_ENTER || code == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER)
                ) return@onPreviewKeyEvent false
                when (code) {
                    AndroidKeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                        engine.togglePlayPause()
                        showControls = true
                        bumpAutoHide()
                        true
                    }
                    AndroidKeyEvent.KEYCODE_MEDIA_PLAY -> {
                        if (!engine.isPlaying) engine.togglePlayPause()
                        showControls = true
                        bumpAutoHide()
                        true
                    }
                    AndroidKeyEvent.KEYCODE_MEDIA_PAUSE -> {
                        if (engine.isPlaying) engine.togglePlayPause()
                        showControls = true
                        bumpAutoHide()
                        true
                    }
                    AndroidKeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                        if (!isLocked) {
                            val sec = AppPreferences.doubleTapSeekSeconds
                            engine.seekRelative(sec.toDouble())
                            triggerSeekPulse("+${sec}s")
                            bumpAutoHide()
                            true
                        } else false
                    }
                    AndroidKeyEvent.KEYCODE_MEDIA_REWIND -> {
                        if (!isLocked) {
                            val sec = AppPreferences.doubleTapSeekSeconds
                            engine.seekRelative(-sec.toDouble())
                            triggerSeekPulse("-${sec}s")
                            bumpAutoHide()
                            true
                        } else false
                    }
                    AndroidKeyEvent.KEYCODE_CHANNEL_UP -> {
                        if (!isLocked && engine.hasNextEpisode) {
                            engine.nextEpisode()
                            showControls = true
                            bumpAutoHide()
                            true
                        } else false
                    }
                    AndroidKeyEvent.KEYCODE_CHANNEL_DOWN -> {
                        if (!isLocked && engine.hasPreviousEpisode) {
                            engine.previousEpisode()
                            showControls = true
                            bumpAutoHide()
                            true
                        } else false
                    }
                    AndroidKeyEvent.KEYCODE_INFO,
                    AndroidKeyEvent.KEYCODE_GUIDE -> {
                        showControls = !showControls
                        if (showControls) bumpAutoHide()
                        true
                    }
                    AndroidKeyEvent.KEYCODE_CAPTIONS -> {
                        if (!isLocked) {
                            showControls = true
                            showSubtitleDrawer = !showSubtitleDrawer
                            bumpAutoHide()
                            true
                        } else false
                    }
                    AndroidKeyEvent.KEYCODE_MENU -> {
                        if (!isLocked) {
                            showControls = true
                            showEpisodeDrawer = !showEpisodeDrawer
                            bumpAutoHide()
                            true
                        } else false
                    }
                    AndroidKeyEvent.KEYCODE_BACK -> {
                        when {
                            showAspectSheet -> { showAspectSheet = false; true }
                            showEpisodeDrawer -> { showEpisodeDrawer = false; true }
                            showAudioDrawer -> { showAudioDrawer = false; true }
                            showSubtitleDrawer -> { showSubtitleDrawer = false; true }
                            isTvMode && showControls -> { showControls = false; true }
                            else -> { handleClose(); true }
                        }
                    }
                    else -> {
                        if (showEpisodeDrawer || showAudioDrawer || showSubtitleDrawer || showAspectSheet) {
                            false
                        } else if (!showControls) {
                            when (code) {
                                AndroidKeyEvent.KEYCODE_DPAD_CENTER,
                                AndroidKeyEvent.KEYCODE_ENTER,
                                AndroidKeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                    if (!isLocked && engine.activeSkipPrompt != null) {
                                        engine.skipActiveMarker()
                                        triggerSeekPulse("Đã bỏ qua")
                                    } else if (!isLocked && engine.activeOutroPrompt != null) {
                                        engine.handleOutroAction()
                                    } else {
                                        engine.togglePlayPause()
                                        showControls = true
                                        bumpAutoHide()
                                    }
                                    true
                                }
                                AndroidKeyEvent.KEYCODE_DPAD_LEFT -> {
                                    if (!isLocked) {
                                        val sec = AppPreferences.doubleTapSeekSeconds
                                        engine.seekRelative(-sec.toDouble())
                                        triggerSeekPulse("-${sec}s")
                                        bumpAutoHide()
                                        true
                                    } else false
                                }
                                AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
                                    if (!isLocked) {
                                        val sec = AppPreferences.doubleTapSeekSeconds
                                        engine.seekRelative(sec.toDouble())
                                        triggerSeekPulse("+${sec}s")
                                        bumpAutoHide()
                                        true
                                    } else false
                                }
                                AndroidKeyEvent.KEYCODE_DPAD_UP,
                                AndroidKeyEvent.KEYCODE_DPAD_DOWN -> {
                                    showControls = true
                                    bumpAutoHide()
                                    true
                                }
                                else -> false
                            }
                        } else {
                            if (code == AndroidKeyEvent.KEYCODE_DPAD_UP ||
                                code == AndroidKeyEvent.KEYCODE_DPAD_DOWN ||
                                code == AndroidKeyEvent.KEYCODE_DPAD_LEFT ||
                                code == AndroidKeyEvent.KEYCODE_DPAD_RIGHT ||
                                code == AndroidKeyEvent.KEYCODE_DPAD_CENTER ||
                                code == AndroidKeyEvent.KEYCODE_ENTER
                            ) {
                                bumpAutoHide()
                            }
                            false
                        }
                    }
                }
            }
    ) {
        // Video surface (pure video in PiP, aspect, free zoom/scale & flip bound)
        val explicitRatio = when (engine.aspectMode) {
            PlayerAspectMode.FREE_CUSTOM -> engine.customAspectRatio.takeIf { it > 0f }
            else -> engine.aspectMode.explicitRatio
        }
        val resizeMode = when (engine.aspectMode) {
            PlayerAspectMode.FIT_SAFE -> AspectRatioFrameLayout.RESIZE_MODE_FIT
            PlayerAspectMode.EDGE_FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            PlayerAspectMode.STRETCH_FULL,
            PlayerAspectMode.RATIO_16_9,
            PlayerAspectMode.RATIO_18_9,
            PlayerAspectMode.RATIO_21_9,
            PlayerAspectMode.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
            PlayerAspectMode.FREE_CUSTOM -> if (engine.customAspectRatio > 0f) {
                AspectRatioFrameLayout.RESIZE_MODE_FILL
            } else {
                AspectRatioFrameLayout.RESIZE_MODE_FIT
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds(),
            contentAlignment = Alignment.Center
        ) {
            val containerRatio = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else 16f / 9f
            val baseVideoModifier = if (explicitRatio != null) {
                if (containerRatio > explicitRatio) {
                    Modifier.fillMaxHeight().aspectRatio(explicitRatio)
                } else {
                    Modifier.fillMaxWidth().aspectRatio(explicitRatio)
                }
            } else {
                Modifier.fillMaxSize()
            }
            val finalScaleX = (if (engine.flipHorizontal) -1f else 1f) * (if (engine.aspectMode == PlayerAspectMode.FREE_CUSTOM) engine.customZoom * engine.customScaleX else 1f)
            val finalScaleY = (if (engine.flipVertical) -1f else 1f) * (if (engine.aspectMode == PlayerAspectMode.FREE_CUSTOM) engine.customZoom * engine.customScaleY else 1f)
            val videoModifier = baseVideoModifier.graphicsLayer {
                scaleX = finalScaleX
                scaleY = finalScaleY
            }

            val subScale = AppPreferences.subtitleScale
            val subColorHex = AppPreferences.subtitleColorHex
            val subStyle = AppPreferences.subtitleStyle
            val subBold = AppPreferences.subtitleBold
            val subPosition = AppPreferences.subtitlePosition
            val subFontKey = AppPreferences.subtitleFontKey
            val subTypeface = remember(subFontKey, subBold, CustomFontManager.customFonts.size) {
                CustomFontManager.resolveAndroidTypeface(context, subFontKey, subBold)
            }

            AndroidView(
                modifier = videoModifier,
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        setKeepContentOnPlayerReset(true)
                        setShutterBackgroundColor(AndroidColor.BLACK)
                        player = engine.exoPlayer
                        this.resizeMode = resizeMode
                        applySubtitleAppearance(this, subScale, subColorHex, subStyle, subPosition, subTypeface)
                    }
                },
                update = { view ->
                    if (view.player !== engine.exoPlayer) {
                        view.player = engine.exoPlayer
                    }
                    if (view.resizeMode != resizeMode) {
                        view.resizeMode = resizeMode
                    }
                    applySubtitleAppearance(view, subScale, subColorHex, subStyle, subPosition, subTypeface)
                }
            )
        }

        if (!isInPiP) {
            // Full-screen touch gesture layer (tap, double-tap seek, long-press boost, vertical brightness/volume)
            val audioManager = remember(context) {
                context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(isLocked) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            var didPinch = false
                            do {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (!isLocked && engine.aspectMode == PlayerAspectMode.FREE_CUSTOM && pressedCount >= 2) {
                                    val zoomChange = event.calculateZoom()
                                    if (zoomChange != 1f && zoomChange.isFinite()) {
                                        didPinch = true
                                        gestureHudIcon = null
                                        engine.updateCustomZoom((engine.customZoom * zoomChange).coerceIn(0.5f, 2.0f))
                                    }
                                    event.changes.forEach { it.consume() }
                                }
                            } while (event.changes.any { it.pressed })
                            if (didPinch) {
                                engine.showToast("Thu phóng: ${(engine.customZoom * 100f).roundToInt()}%")
                            }
                        }
                    }
                    .pointerInput(isLocked, containerSize) {
                        detectTapGestures(
                            onPress = {
                                try {
                                    awaitRelease()
                                } finally {
                                    if (isLongPressBoosting) {
                                        isLongPressBoosting = false
                                        engine.setTemporaryBoostRate(false)
                                    }
                                }
                            },
                            onTap = {
                                showControls = !showControls
                                if (showControls) bumpAutoHide()
                            },
                            onDoubleTap = { offset ->
                                if (isLocked) return@detectTapGestures
                                val width = containerSize.width.coerceAtLeast(1)
                                val delta = AppPreferences.doubleTapSeekSeconds.toDouble()
                                if (offset.x < width / 2f) {
                                    engine.seekRelative(-delta)
                                    triggerSeekPulse("-${delta.toInt()}s")
                                } else {
                                    engine.seekRelative(delta)
                                    triggerSeekPulse("+${delta.toInt()}s")
                                }
                            },
                            onLongPress = {
                                if (isLocked) return@detectTapGestures
                                isLongPressBoosting = true
                                engine.setTemporaryBoostRate(true, AppPreferences.longPressSpeed)
                                triggerHaptic(HapticFeedbackType.LongPress)
                            }
                        )
                    }
                    .pointerInput(isLocked, containerSize) {
                        var isLeftSide = true
                        var startBrightness = 0.5f
                        var accumulatedDy = 0f
                        val maxVol = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
                        var startVolumeRatio = 0.5f

                        detectVerticalDragGestures(
                            onDragStart = { startOffset ->
                                if (isLocked) return@detectVerticalDragGestures
                                val width = containerSize.width.coerceAtLeast(1)
                                isLeftSide = startOffset.x < width / 2f
                                accumulatedDy = 0f
                                if (isLeftSide) {
                                    val lp = activity?.window?.attributes
                                    val raw = lp?.screenBrightness ?: -1f
                                    startBrightness = if (raw in 0.01f..1f) raw else 0.5f
                                } else {
                                    val curVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: (maxVol / 2)
                                    startVolumeRatio = curVol.toFloat() / maxVol.toFloat()
                                }
                            },
                            onVerticalDrag = { _, dragAmount ->
                                if (isLocked) return@detectVerticalDragGestures
                                accumulatedDy += dragAmount
                                val travel = (containerSize.height * 0.55f).coerceAtLeast(240f)
                                val delta = -accumulatedDy / travel
                                if (isLeftSide) {
                                    val next = (startBrightness + delta).coerceIn(0.05f, 1.0f)
                                    activity?.window?.let { win ->
                                        val attrs = win.attributes
                                        attrs.screenBrightness = next
                                        win.attributes = attrs
                                    }
                                    gestureHudIcon = Icons.Rounded.WbSunny
                                    gestureHudValue = next
                                } else {
                                    val next = (startVolumeRatio + delta).coerceIn(0f, 1f)
                                    val targetVol = (next * maxVol).toInt().coerceIn(0, maxVol)
                                    audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                                    gestureHudIcon = Icons.AutoMirrored.Rounded.VolumeUp
                                    gestureHudValue = next
                                }
                            },
                            onDragEnd = {
                                gestureHudIcon = null
                            },
                            onDragCancel = {
                                gestureHudIcon = null
                            }
                        )
                    }
            )

            // Center buffering / error / seek pulse
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                when {
                    seekPulseText != null -> {
                        GlassPill {
                            Text(
                                text = seekPulseText.orEmpty(),
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    engine.isFailed -> {
                        Column(
                            modifier = Modifier
                                .padding(horizontal = 32.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xD9161618))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = "Không thể phát tập này",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (engine.errorMessage.isNotBlank()) {
                                Text(
                                    text = engine.errorMessage,
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Button(
                                modifier = Modifier.focusRequester(retryFocusRequester),
                                onClick = { engine.loadCurrentEpisode() },
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                shape = CircleShape
                            ) {
                                Text("Thử lại", color = onAccentColor, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    engine.isBuffering -> {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
            }

            // Brightness / Volume HUD
            val hudIcon = gestureHudIcon
            if (hudIcon != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(top = 16.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    GlassPill {
                        Icon(
                            imageVector = hudIcon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        LinearProgressIndicator(
                            progress = { gestureHudValue },
                            modifier = Modifier
                                .width(110.dp)
                                .height(4.dp)
                                .clip(CircleShape),
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.28f)
                        )
                    }
                }
            }

            // Long-press boost badge
            if (isLongPressBoosting) {
                val speedText = if (AppPreferences.longPressSpeed % 1f == 0f) {
                    "${AppPreferences.longPressSpeed.toInt()}x"
                } else {
                    "${AppPreferences.longPressSpeed}x"
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(top = 16.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    GlassPill {
                        Icon(
                            imageVector = Icons.Rounded.FastForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = speedText,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            softWrap = false
                        )
                    }
                }
            }

            // Status toast
            engine.statusToast?.let { toast ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(top = 56.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    GlassPill {
                        Text(
                            text = toast,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Skip Intro/Recap or Outro floating prompt (bottom-right)
            if (!isLocked) {
                val bottomPadding = if (showControls) 104.dp else 24.dp
                val skipPrompt = engine.activeSkipPrompt
                val outroPrompt = engine.activeOutroPrompt

                if (skipPrompt != null) {
                    val label = when (skipPrompt.type) {
                        "recap" -> "Bỏ qua tóm tắt"
                        "intro" -> "Bỏ qua phần giới thiệu"
                        else -> "Bỏ qua phân đoạn"
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(end = 20.dp, bottom = bottomPadding),
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        GlassPill(clickable = true, onClick = { engine.skipActiveMarker() }) {
                            Text(
                                text = label,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                softWrap = false
                            )
                            Spacer(Modifier.width(10.dp))
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Đóng",
                                tint = Color.White.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { engine.dismissSkipPrompt() }
                            )
                        }
                    }
                } else if (outroPrompt != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(end = 20.dp, bottom = bottomPadding),
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        GlassPill(clickable = true, onClick = { engine.handleOutroAction() }) {
                            Text(
                                text = if (engine.hasNextEpisode) "Tập tiếp theo" else "Bỏ qua kết thúc",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                softWrap = false
                            )
                            Spacer(Modifier.width(10.dp))
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Đóng",
                                tint = Color.White.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { engine.dismissOutroPrompt() }
                            )
                        }
                    }
                }

                // Undo auto-skip pill (bottom-left)
                if (engine.undoSkipTime != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(start = 20.dp, bottom = bottomPadding),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        GlassPill(clickable = true, onClick = { engine.undoLastSkip() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Hoàn tác",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Main Controls Overlay
            AnimatedVisibility(
                visible = showControls,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                if (isLocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(top = 12.dp, end = 16.dp),
                        contentAlignment = Alignment.TopEnd
                    ) {
                        GlassCircleButton(
                            icon = Icons.Rounded.LockOpen,
                            contentDescription = "Mở khóa",
                            size = 44.dp
                        ) {
                            isLocked = false
                            bumpAutoHide()
                            triggerHaptic()
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.65f),
                                    0.25f to Color.Transparent,
                                    0.72f to Color.Transparent,
                                    1.0f to Color.Black.copy(alpha = 0.78f)
                                )
                            )
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GlassCircleButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = "Đóng trình phát",
                                size = 38.dp,
                                onClick = { handleClose() }
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = engine.movie.localizedPrimaryTitle(bond.maniakov.maniflix.data.AppPreferences.uiLanguage),
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = engine.currentEpisode?.name ?: "Tập 1",
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            val rateLabel = if (engine.playbackRate % 1f == 0f) {
                                "${engine.playbackRate.toInt()}x"
                            } else {
                                "${engine.playbackRate}x"
                            }
                            val boostPctTop = AppPreferences.volumeBoostPct
                            val audioPillText = if (boostPctTop > 100) {
                                "Âm ${boostPctTop}% • $rateLabel"
                            } else {
                                "Âm & Tốc độ ($rateLabel)"
                            }
                            GlassPill(
                                clickable = true,
                                horizontalPadding = 10.dp,
                                onClick = {
                                    bumpAutoHide()
                                    showAudioDrawer = true
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "Âm & Tốc độ",
                                    tint = if (boostPctTop > 150) Color(0xFFF59E0B) else Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = audioPillText,
                                    color = if (boostPctTop > 150) Color(0xFFFCD34D) else Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (supportsPiP) {
                                GlassCircleButton(
                                    icon = Icons.Rounded.PictureInPictureAlt,
                                    contentDescription = "Hình trong hình",
                                    size = 36.dp
                                ) {
                                    OrientationHelper.restoreBrowsingOrientation(activity)
                                    onEnterPiP()
                                }
                            }

                            GlassCircleButton(
                                icon = Icons.Rounded.Lock,
                                contentDescription = "Khóa màn hình",
                                size = 36.dp
                            ) {
                                isLocked = true
                                triggerHaptic()
                            }
                        }

                        // Center Skip/Play Controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(34.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassCircleButton(
                                icon = Icons.Rounded.Replay10,
                                contentDescription = "Tua lùi",
                                size = 50.dp
                            ) {
                                engine.seekRelative(-AppPreferences.doubleTapSeekSeconds.toDouble())
                                bumpAutoHide()
                                triggerHaptic()
                            }

                            GlassCircleButton(
                                icon = if (engine.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (engine.isPlaying) "Tạm dừng" else "Phát",
                                size = 64.dp,
                                modifier = Modifier.focusRequester(playPauseFocusRequester)
                            ) {
                                engine.togglePlayPause()
                                bumpAutoHide()
                                triggerHaptic()
                            }

                            GlassCircleButton(
                                icon = Icons.Rounded.Forward10,
                                contentDescription = "Tua tới",
                                size = 50.dp
                            ) {
                                engine.seekRelative(AppPreferences.doubleTapSeekSeconds.toDouble())
                                bumpAutoHide()
                                triggerHaptic()
                            }
                        }

                        // Bottom Scrubber & Bar
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val displayedTime = if (isDraggingScrubber) {
                                    scrubPreviewTime.toDouble()
                                } else {
                                    engine.currentTime
                                }
                                Text(
                                    text = engine.formatTime(displayedTime),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val maxDuration = engine.duration.coerceAtLeast(1.0).toFloat()
                                    val markers = engine.filteredTimelineMarkers
                                    if (engine.duration > 1.0 && markers.isNotEmpty()) {
                                        Canvas(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp)
                                                .height(4.dp)
                                        ) {
                                            val dur = engine.duration.coerceAtLeast(1.0)
                                            for (mk in markers) {
                                                val st = (mk.start / dur).coerceIn(0.0, 1.0).toFloat()
                                                val en = (engine.effectiveEnd(mk) / dur).coerceIn(st.toDouble(), 1.0).toFloat()
                                                val x = size.width * st
                                                val w = (size.width * (en - st)).coerceAtLeast(4f)
                                                drawRoundRect(
                                                    color = markerSegmentColor(mk.type),
                                                    topLeft = Offset(x, 0f),
                                                    size = Size(w, size.height),
                                                    cornerRadius = CornerRadius(4f, 4f)
                                                )
                                            }
                                        }
                                    }

                                    Slider(
                                        value = if (isDraggingScrubber) {
                                            scrubPreviewTime.coerceIn(0f, maxDuration)
                                        } else {
                                            engine.currentTime.toFloat().coerceIn(0f, maxDuration)
                                        },
                                        onValueChange = { newVal ->
                                            isDraggingScrubber = true
                                            scrubPreviewTime = newVal
                                        },
                                        onValueChangeFinished = {
                                            isDraggingScrubber = false
                                            engine.seek(scrubPreviewTime.toDouble())
                                            bumpAutoHide()
                                        },
                                        valueRange = 0f..maxDuration,
                                        colors = SliderDefaults.colors(
                                            thumbColor = Color.White,
                                            activeTrackColor = accentColor,
                                            inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onPreviewKeyEvent { keyEvent ->
                                                val code = keyEvent.nativeKeyEvent.keyCode
                                                when (code) {
                                                    AndroidKeyEvent.KEYCODE_DPAD_CENTER,
                                                    AndroidKeyEvent.KEYCODE_ENTER,
                                                    AndroidKeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                                        if (keyEvent.type == KeyEventType.KeyDown) {
                                                            if (isDraggingScrubber) {
                                                                isDraggingScrubber = false
                                                            }
                                                            engine.togglePlayPause()
                                                            bumpAutoHide()
                                                            triggerHaptic()
                                                        }
                                                        true
                                                    }
                                                    AndroidKeyEvent.KEYCODE_DPAD_LEFT -> {
                                                        if (keyEvent.type == KeyEventType.KeyDown && !isLocked) {
                                                            isDraggingScrubber = false
                                                            engine.seekRelative(-10.0)
                                                            triggerSeekPulse("-10s")
                                                            bumpAutoHide()
                                                        }
                                                        true
                                                    }
                                                    AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
                                                        if (keyEvent.type == KeyEventType.KeyDown && !isLocked) {
                                                            isDraggingScrubber = false
                                                            engine.seekRelative(10.0)
                                                            triggerSeekPulse("+10s")
                                                            bumpAutoHide()
                                                        }
                                                        true
                                                    }
                                                    else -> false
                                                }
                                            }
                                    )
                                }

                                Text(
                                    text = engine.formatTime(engine.duration),
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 12.sp
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (engine.hasPreviousEpisode) {
                                    GlassCircleButton(
                                        icon = Icons.Rounded.SkipPrevious,
                                        contentDescription = "Tập trước",
                                        size = 32.dp
                                    ) {
                                        engine.previousEpisode()
                                        bumpAutoHide()
                                    }
                                }

                                GlassPill(
                                    clickable = true,
                                    horizontalPadding = 10.dp,
                                    modifier = Modifier.weight(1f, fill = false),
                                    onClick = {
                                        bumpAutoHide()
                                        showEpisodeDrawer = true
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GridView,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Tập & nguồn",
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (engine.hasNextEpisode) {
                                    GlassCircleButton(
                                        icon = Icons.Rounded.SkipNext,
                                        contentDescription = "Tập tiếp theo",
                                        size = 32.dp
                                    ) {
                                        engine.nextEpisode()
                                        bumpAutoHide()
                                    }
                                }

                                Spacer(Modifier.weight(1f))

                                GlassPill(
                                    clickable = true,
                                    horizontalPadding = 9.dp,
                                    onClick = {
                                        bumpAutoHide()
                                        triggerHaptic()
                                        showSubtitleDrawer = true
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Subtitles,
                                        contentDescription = "Phụ đề",
                                        tint = if (engine.selectedSubtitleId != "off") accentColor else Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = engine.currentSubtitleShortLabel,
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                val aspectBadge = if (engine.customZoom != 1f) {
                                    "${engine.aspectMode.title} ${(engine.customZoom * 100f).roundToInt()}%"
                                } else {
                                    engine.aspectMode.title
                                }
                                GlassPill(
                                    clickable = true,
                                    horizontalPadding = 9.dp,
                                    onClick = {
                                        bumpAutoHide()
                                        triggerHaptic()
                                        showAspectSheet = true
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AspectRatio,
                                        contentDescription = "Chỉnh tỉ lệ màn hình",
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = aspectBadge,
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (canRotateWindow) GlassPill(
                                    clickable = true,
                                    horizontalPadding = 9.dp,
                                    onClick = {
                                        OrientationHelper.setPlayerLandscape(activity, !isLandscape)
                                        bumpAutoHide()
                                        triggerHaptic()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ScreenRotation,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (isLandscape) "Dọc" else "Ngang",
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Subtitle Modal Sheet (Tracks + Full Appearance Customization for Touch & TV D-pad)
    if (showSubtitleDrawer) {
        val subSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val colorRows = remember { AppPreferences.SUBTITLE_COLOR_PRESETS.chunked(6) }
        val stylePresets = remember {
            listOf(
                "outline" to "Viền đen",
                "shadow" to "Đổ bóng",
                "box55" to "Nền 55%",
                "box85" to "Nền 85%"
            )
        }
        val positionPresets = remember {
            listOf(
                "low" to "Thấp",
                "mid" to "Giữa",
                "high" to "Cao"
            )
        }
        val previewTypeface = remember(
            AppPreferences.subtitleFontKey,
            AppPreferences.subtitleBold,
            CustomFontManager.customFonts.size
        ) {
            CustomFontManager.resolveAndroidTypeface(
                context,
                AppPreferences.subtitleFontKey,
                AppPreferences.subtitleBold
            )
        }
        val previewFontFamily = remember(previewTypeface) { FontFamily(previewTypeface) }
        val previewColorInt = remember(AppPreferences.subtitleColorHex) {
            runCatching { AndroidColor.parseColor(AppPreferences.subtitleColorHex) }
                .getOrDefault(AndroidColor.WHITE)
        }
        val previewTextColor = Color(previewColorInt)
        val previewBgColor = when (AppPreferences.subtitleStyle) {
            "box55" -> Color(0x8C000000)
            "box85" -> Color(0xD9000000)
            else -> Color.Transparent
        }
        val previewFontSize = (14.5f * (AppPreferences.subtitleScale / 100f).coerceIn(0.75f, 1.45f)).sp

        ModalBottomSheet(
            onDismissRequest = { showSubtitleDrawer = false },
            sheetState = subSheetState,
            containerColor = Color(0xFF141418),
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Phụ đề & Tuỳ chỉnh",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AspectFocusablePill(
                            label = "Đặt lại",
                            selected = false,
                            accentColor = accentColor,
                            onAccentColor = onAccentColor,
                            onClick = {
                                AppPreferences.resetSubtitleStyle()
                                engine.showToast("Đã đặt lại kiểu phụ đề")
                                triggerHaptic()
                            }
                        )
                        AspectFocusablePill(
                            label = "Xong",
                            selected = true,
                            accentColor = accentColor,
                            onAccentColor = onAccentColor,
                            onClick = { showSubtitleDrawer = false }
                        )
                    }
                }

                // Live Subtitle Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF1A1C24), Color(0xFF101116))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(previewBgColor)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val previewSample = "Xin chào, đây là phụ đề mẫu • Subtitle Preview"
                        if (AppPreferences.subtitleStyle == "outline") {
                            Text(
                                text = previewSample,
                                color = Color.Black,
                                fontSize = previewFontSize,
                                fontFamily = previewFontFamily,
                                fontWeight = if (AppPreferences.subtitleBold) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                style = TextStyle(
                                    drawStyle = Stroke(width = 4f, join = StrokeJoin.Round)
                                )
                            )
                        }
                        Text(
                            text = previewSample,
                            color = previewTextColor,
                            fontSize = previewFontSize,
                            fontFamily = previewFontFamily,
                            fontWeight = if (AppPreferences.subtitleBold) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            style = if (AppPreferences.subtitleStyle == "shadow") {
                                TextStyle(
                                    shadow = Shadow(
                                        color = Color.Black.copy(alpha = 0.9f),
                                        offset = Offset(2f, 2f),
                                        blurRadius = 4f
                                    )
                                )
                            } else {
                                TextStyle.Default
                            }
                        )
                    }
                }

                if (engine.availableSubtitles.isEmpty()) {
                    Text(
                        text = "Tập này chưa có phụ đề rời — các tuỳ chỉnh bên dưới vẫn áp dụng cho phụ đề HLS.",
                        fontSize = 12.5.sp,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                } else {
                    Text("Ngôn ngữ phụ đề", fontSize = 12.5.sp, color = Color.White.copy(alpha = 0.72f))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        engine.availableSubtitles.forEach { sub ->
                            val selected = engine.selectedSubtitleId == sub.id
                            AspectFocusablePill(
                                label = sub.label,
                                selected = selected,
                                accentColor = accentColor,
                                onAccentColor = onAccentColor,
                                onClick = {
                                    engine.selectSubtitle(sub.id)
                                    triggerHaptic()
                                }
                            )
                        }
                        AspectFocusablePill(
                            label = "Tắt phụ đề",
                            selected = engine.selectedSubtitleId == "off",
                            accentColor = accentColor,
                            onAccentColor = onAccentColor,
                            onClick = {
                                engine.selectSubtitle("off")
                                triggerHaptic()
                            }
                        )
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                if (engine.availableSubtitles.isNotEmpty()) {
                    val shift = engine.subtitleDelayMs
                    Text(
                        text = "Độ trễ phụ đề   " + java.lang.String.format(java.util.Locale.US, "%+.1f s", shift / 1000.0),
                        fontSize = 14.sp, color = Color.White
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("−0.5 s" to (shift - 500), "Đặt lại" to 0, "+0.5 s" to (shift + 500)).forEach { (title, ms) ->
                            AspectFocusablePill(
                                label = title, selected = false, accentColor = accentColor,
                                onAccentColor = onAccentColor, onClick = { engine.changeSubtitleDelay(ms) }
                            )
                        }
                    }
                    Slider(
                        value = shift.toFloat(), valueRange = -10000f..10000f, steps = 199,
                        onValueChange = { engine.changeSubtitleDelay((it / 100).roundToInt() * 100) }
                    )
                }

                // Size +/- & Slider (60..200%)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Cỡ chữ phụ đề",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        Text(
                            text = "${AppPreferences.subtitleScale}%",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AspectFocusablePill(
                            label = "-10%",
                            selected = false,
                            accentColor = accentColor,
                            onAccentColor = onAccentColor,
                            onClick = {
                                AppPreferences.subtitleScale = (AppPreferences.subtitleScale - 10).coerceIn(60, 200)
                                triggerHaptic()
                            }
                        )
                        Slider(
                            value = AppPreferences.subtitleScale.toFloat(),
                            onValueChange = {
                                AppPreferences.subtitleScale = it.roundToInt().coerceIn(60, 200)
                            },
                            valueRange = 60f..200f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = accentColor,
                                inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                        )
                        AspectFocusablePill(
                            label = "+10%",
                            selected = false,
                            accentColor = accentColor,
                            onAccentColor = onAccentColor,
                            onClick = {
                                AppPreferences.subtitleScale = (AppPreferences.subtitleScale + 10).coerceIn(60, 200)
                                triggerHaptic()
                            }
                        )
                    }
                }

                // 18 Color Swatches (6-column grid) + Custom #RRGGBB Hex Picker
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Màu chữ",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        var hexBtnFocused by remember { mutableStateOf(false) }
                        val isCustomColor = AppPreferences.SUBTITLE_COLOR_PRESETS.none {
                            it.first.equals(AppPreferences.subtitleColorHex, ignoreCase = true)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        isCustomColor -> accentColor.copy(alpha = 0.22f)
                                        hexBtnFocused -> Color.White.copy(alpha = 0.22f)
                                        else -> Color.White.copy(alpha = 0.09f)
                                    }
                                )
                                .border(
                                    width = if (hexBtnFocused) 2.dp else 1.dp,
                                    color = when {
                                        hexBtnFocused -> Color.White
                                        isCustomColor -> accentColor
                                        else -> Color.White.copy(alpha = 0.16f)
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .onFocusChanged { hexBtnFocused = it.isFocused }
                                .clickable {
                                    showCustomHexDialog = true
                                    triggerHaptic()
                                }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(previewTextColor)
                                    .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                            )
                            Text(
                                text = AppPreferences.subtitleColorHex,
                                fontSize = 11.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = "Chọn mã màu HEX",
                                tint = accentColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        colorRows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                rowItems.forEach { (hex, label) ->
                                    val selected = AppPreferences.subtitleColorHex.equals(hex, ignoreCase = true)
                                    val colorInt = remember(hex) { AndroidColor.parseColor(hex) }
                                    val swatchColor = Color(colorInt)
                                    val checkTint = if (AppPreferences.colorLuminance(colorInt.toLong() or 0xFF000000L) > 0.52f) {
                                        Color(0xFF111216)
                                    } else {
                                        Color.White
                                    }
                                    var isFocused by remember { mutableStateOf(false) }
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                                .border(
                                                    width = when {
                                                        isFocused -> 2.5.dp
                                                        selected -> 2.dp
                                                        else -> 1.dp
                                                    },
                                                    color = when {
                                                        isFocused -> Color.White
                                                        selected -> accentColor
                                                        else -> Color.White.copy(alpha = 0.25f)
                                                    },
                                                    shape = CircleShape
                                                )
                                                .onFocusChanged { isFocused = it.isFocused }
                                                .clickable {
                                                    AppPreferences.subtitleColorHex = hex
                                                    triggerHaptic()
                                                }
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = label,
                                                    tint = checkTint,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                repeat(6 - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Font Selector + 2-Option Custom Font Import (URL & File)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Phông chữ phụ đề",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        var linkBtnFocused by remember { mutableStateOf(false) }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    if (linkBtnFocused) Color.White.copy(alpha = 0.22f)
                                    else Color.White.copy(alpha = 0.10f)
                                )
                                .border(
                                    width = if (linkBtnFocused) 2.dp else 1.dp,
                                    color = if (linkBtnFocused) Color.White else Color.White.copy(alpha = 0.18f),
                                    shape = CircleShape
                                )
                                .onFocusChanged { linkBtnFocused = it.isFocused }
                                .clickable {
                                    fontImportError = null
                                    showFontImportDialog = true
                                    triggerHaptic()
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = "Nhập font từ liên kết hoặc tệp",
                                tint = accentColor,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CustomFontManager.BUILTIN_FONTS.forEach { preset ->
                            AspectFocusablePill(
                                label = preset.label,
                                selected = AppPreferences.subtitleFontKey == preset.key,
                                accentColor = accentColor,
                                onAccentColor = onAccentColor,
                                onClick = {
                                    AppPreferences.subtitleFontKey = preset.key
                                    triggerHaptic()
                                }
                            )
                        }
                        CustomFontManager.customFonts.forEach { custom ->
                            val selected = AppPreferences.subtitleFontKey == custom.id
                            var pillFocused by remember { mutableStateOf(false) }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            selected -> accentColor
                                            pillFocused -> Color.White.copy(alpha = 0.22f)
                                            else -> Color.White.copy(alpha = 0.09f)
                                        }
                                    )
                                    .border(
                                        width = if (pillFocused) 2.dp else 1.dp,
                                        color = when {
                                            pillFocused -> Color.White
                                            selected -> accentColor
                                            else -> Color.White.copy(alpha = 0.16f)
                                        },
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .onFocusChanged { pillFocused = it.isFocused }
                                    .clickable {
                                        AppPreferences.subtitleFontKey = custom.id
                                        triggerHaptic()
                                    }
                                    .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                            ) {
                                Text(
                                    text = custom.name,
                                    color = if (selected) onAccentColor else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected || pillFocused) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Xoá font ${custom.name}",
                                    tint = if (selected) onAccentColor.copy(alpha = 0.82f) else Color.White.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clickable {
                                            CustomFontManager.removeCustomFont(context, custom.id)
                                            engine.showToast("Đã xoá font ${custom.name}")
                                            triggerHaptic()
                                        }
                                )
                            }
                        }
                    }
                }

                // 4 Display Styles
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Kiểu viền & nền",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        stylePresets.forEach { (key, label) ->
                            AspectFocusablePill(
                                label = label,
                                selected = AppPreferences.subtitleStyle == key,
                                accentColor = accentColor,
                                onAccentColor = onAccentColor,
                                onClick = {
                                    AppPreferences.subtitleStyle = key
                                    triggerHaptic()
                                }
                            )
                        }
                    }
                }

                // Bold Toggle
                var boldRowFocused by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (boldRowFocused) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.05f))
                        .border(
                            width = if (boldRowFocused) 1.5.dp else 0.7.dp,
                            color = if (boldRowFocused) Color.White else Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .onFocusChanged { boldRowFocused = it.isFocused }
                        .clickable {
                            AppPreferences.subtitleBold = !AppPreferences.subtitleBold
                            triggerHaptic()
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Chữ đậm (Bold)",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                    Switch(
                        checked = AppPreferences.subtitleBold,
                        onCheckedChange = {
                            AppPreferences.subtitleBold = it
                            triggerHaptic()
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = accentColor)
                    )
                }

                // 3 Position Pills
                Column(
                    modifier = Modifier.padding(bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Vị trí hiển thị",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        positionPresets.forEach { (key, label) ->
                            Box(modifier = Modifier.weight(1f)) {
                                val selected = AppPreferences.subtitlePosition == key
                                var posFocused by remember { mutableStateOf(false) }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            when {
                                                selected -> accentColor
                                                posFocused -> Color.White.copy(alpha = 0.22f)
                                                else -> Color.White.copy(alpha = 0.09f)
                                            }
                                        )
                                        .border(
                                            width = if (posFocused) 2.dp else 1.dp,
                                            color = when {
                                                posFocused -> Color.White
                                                selected -> accentColor
                                                else -> Color.White.copy(alpha = 0.16f)
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .onFocusChanged { posFocused = it.isFocused }
                                        .clickable {
                                            AppPreferences.subtitlePosition = key
                                            triggerHaptic()
                                        }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) onAccentColor else Color.White,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (selected || posFocused) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Custom #RRGGBB Hex Color Picker Dialog
    if (showCustomHexDialog) {
        SubtitleHexColorDialog(
            initialHex = AppPreferences.subtitleColorHex,
            accentColor = accentColor,
            onAccentColor = onAccentColor,
            onDismiss = { showCustomHexDialog = false },
            onApply = { chosenHex ->
                AppPreferences.subtitleColorHex = chosenHex
                showCustomHexDialog = false
                triggerHaptic()
            }
        )
    }

    // 2-Option Custom Font Import Dialog (URL & File)
    if (showFontImportDialog) {
        SubtitleFontImportDialog(
            accentColor = accentColor,
            onAccentColor = onAccentColor,
            isBusy = fontImportBusy,
            errorText = fontImportError,
            onDismiss = {
                if (!fontImportBusy) {
                    showFontImportDialog = false
                }
            },
            onImportUrl = { rawUrl ->
                fontImportBusy = true
                fontImportError = null
                scope.launch {
                    val result = CustomFontManager.importFromUrl(context, rawUrl)
                    fontImportBusy = false
                    result.onSuccess { entry ->
                        showFontImportDialog = false
                        engine.showToast("Đã thêm font: ${entry.name}")
                        triggerHaptic()
                    }.onFailure { err ->
                        fontImportError = err.message ?: "Không thể tải font từ liên kết này."
                    }
                }
            },
            onPickFile = {
                fontImportError = null
                fontFileLauncher.launch(arrayOf("*/*"))
            }
        )
    }

    // Episode & Server Modal Sheet
    if (showEpisodeDrawer) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showEpisodeDrawer = false },
            sheetState = sheetState,
            containerColor = Color(0xFF18181B),
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tập & nguồn phát",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { showEpisodeDrawer = false }) {
                        Text("Xong", color = accentColor, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (engine.servers.isNotEmpty()) {
                    Text(
                        text = "Máy chủ",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        engine.servers.forEachIndexed { idx, srv ->
                            val selected = idx == engine.serverIndex
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val maxIdx = (srv.serverData.size - 1).coerceAtLeast(0)
                                    engine.selectEpisode(idx, engine.episodeIndex.coerceAtMost(maxIdx))
                                },
                                label = { Text(srv.serverName, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accentColor,
                                    selectedLabelColor = onAccentColor,
                                    containerColor = Color.White.copy(alpha = 0.08f),
                                    labelColor = Color.White.copy(alpha = 0.85f)
                                )
                            )
                        }
                    }
                }

                val currentServer = engine.servers.getOrNull(engine.serverIndex)
                if (currentServer != null) {
                    Text(
                        text = "Danh sách tập (${currentServer.serverData.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 84.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        itemsIndexed(currentServer.serverData) { epIdx, ep ->
                            val selected = epIdx == engine.episodeIndex
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) accentColor else Color.White.copy(alpha = 0.09f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        engine.selectEpisode(engine.serverIndex, epIdx)
                                        showEpisodeDrawer = false
                                    }
                            ) {
                                Text(
                                    text = ep.name,
                                    color = if (selected) onAccentColor else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Audio / Aspect / Speed / External Player Modal Sheet
    if (showAudioDrawer) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val outputLabel = remember(showAudioDrawer) { SpatialAudioController.currentAudioOutputLabel(context) }

        ModalBottomSheet(
            onDismissRequest = { showAudioDrawer = false },
            sheetState = sheetState,
            containerColor = Color(0xFF18181B),
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Âm thanh & phát",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { showAudioDrawer = false }) {
                        Text("Xong", color = accentColor, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Audio Output Info
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.06f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DiagnosticRow("Đầu ra âm thanh", outputLabel)
                    }
                }

                Text("Cấu hình âm thanh", fontSize = 13.sp, color = Color.White.copy(alpha = 0.7f))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoundProfileMode.entries.forEach { profile ->
                        FilterChip(
                            selected = AppPreferences.soundProfile == profile,
                            onClick = {
                                AppPreferences.soundProfile = profile
                                engine.refreshAudioEffects()
                            },
                            label = { Text(profile.title, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor,
                                selectedLabelColor = onAccentColor,
                                containerColor = Color.White.copy(alpha = 0.08f),
                                labelColor = Color.White
                            )
                        )
                    }
                }

                // Volume Boost > 100% (LoudnessEnhancer: 100%..300%, step 25%)
                val boostPct = AppPreferences.volumeBoostPct
                val isHighBoost = boostPct > 150
                val boostAccent = if (isHighBoost) Color(0xFFF59E0B) else accentColor
                val boostOnAccent = if (isHighBoost) Color(0xFF141008) else onAccentColor

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Khuếch đại âm lượng",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        Text(
                            text = "${boostPct}%",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isHighBoost -> Color(0xFFF59E0B)
                                boostPct > 100 -> accentColor
                                else -> Color.White.copy(alpha = 0.72f)
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(100, 150, 200, 250, 300).forEach { pct ->
                            val selected = boostPct == pct
                            val pillAccent = if (pct > 150) Color(0xFFF59E0B) else accentColor
                            val pillOnAccent = if (pct > 150) Color(0xFF141008) else onAccentColor
                            var pillFocused by remember { mutableStateOf(false) }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            selected -> pillAccent
                                            pillFocused -> Color.White.copy(alpha = 0.22f)
                                            else -> Color.White.copy(alpha = 0.09f)
                                        }
                                    )
                                    .border(
                                        width = if (pillFocused) 2.dp else 1.dp,
                                        color = when {
                                            pillFocused -> Color.White
                                            selected -> pillAccent
                                            else -> Color.White.copy(alpha = 0.16f)
                                        },
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .onFocusChanged { pillFocused = it.isFocused }
                                    .clickable {
                                        engine.updateVolumeBoost(pct, showBanner = true)
                                        triggerHaptic()
                                    }
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = "${pct}%",
                                    color = if (selected) pillOnAccent else if (pct > 150) Color(0xFFFCD34D) else Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected || pillFocused) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Slider(
                        value = boostPct.toFloat(),
                        onValueChange = {
                            engine.updateVolumeBoost(it.roundToInt())
                        },
                        valueRange = 100f..300f,
                        steps = 7,
                        colors = SliderDefaults.colors(
                            thumbColor = if (isHighBoost) Color(0xFFFBBF24) else Color.White,
                            activeTrackColor = boostAccent,
                            inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                        )
                    )
                }

                if (boostPct <= 100) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Âm lượng cơ bản", fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
                            Text("${(AppPreferences.comfortGain * 100).toInt()}%", fontSize = 13.sp, color = Color.White.copy(alpha = 0.65f))
                        }
                        Slider(
                            value = AppPreferences.comfortGain,
                            onValueChange = {
                                AppPreferences.comfortGain = it
                                engine.refreshAudioEffects()
                            },
                            valueRange = 0.5f..1.5f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = boostOnAccent.let { accentColor },
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                            )
                        )
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tỉ lệ & khung hình", fontSize = 13.sp, color = Color.White.copy(alpha = 0.7f))
                    TextButton(
                        onClick = {
                            showAudioDrawer = false
                            showAspectSheet = true
                        }
                    ) {
                        Text("Chỉnh tự do…", color = accentColor, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlayerAspectMode.entries.forEach { mode ->
                        FilterChip(
                            selected = engine.aspectMode == mode,
                            onClick = { engine.updateAspectMode(mode) },
                            label = { Text(mode.title, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor,
                                selectedLabelColor = onAccentColor,
                                containerColor = Color.White.copy(alpha = 0.08f),
                                labelColor = Color.White
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Lật ngang khung hình", fontSize = 14.sp)
                    Switch(
                        checked = engine.flipHorizontal,
                        onCheckedChange = { engine.flipHorizontal = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = accentColor)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Lật dọc khung hình", fontSize = 14.sp)
                    Switch(
                        checked = engine.flipVertical,
                        onCheckedChange = { engine.flipVertical = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = accentColor)
                    )
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                Text("Tốc độ phát", fontSize = 13.sp, color = Color.White.copy(alpha = 0.7f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { rate ->
                        val selected = engine.playbackRate == rate
                        val label = if (rate % 1f == 0f) "${rate.toInt()}x" else "${rate}x"
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) accentColor else Color.White.copy(alpha = 0.1f),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { engine.setRate(rate) }
                        ) {
                            Text(
                                text = label,
                                color = if (selected) onAccentColor else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 9.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                Text("Liên kết & mở ngoài", fontSize = 13.sp, color = Color.White.copy(alpha = 0.7f))
                val targetStream = engine.activeStreamUrl.ifBlank { engine.currentEpisode?.linkM3u8.orEmpty() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = targetStream.isNotBlank()) {
                            clipboard.setText(AnnotatedString(targetStream))
                            engine.showToast("Đã sao chép liên kết HLS")
                            showAudioDrawer = false
                        }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                    Text("Sao chép liên kết .m3u8", fontSize = 14.sp)
                }

                ExternalPlayerOption.entries
                    .filter { it != ExternalPlayerOption.INTERNAL }
                    .forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = targetStream.isNotBlank()) {
                                    val opened = openInExternalPlayer(context, targetStream, option.packageName)
                                    if (!opened) {
                                        engine.showToast("Thiết bị chưa cài ${option.title}")
                                    } else {
                                        showAudioDrawer = false
                                    }
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                            Text("Mở bằng ${option.title}", fontSize = 14.sp)
                        }
                    }

                Spacer(Modifier.height(12.dp))
            }
        }
    }

    // Compact Free Aspect Ratio Glass Sheet (Touch + Android TV D-pad)
    if (showAspectSheet) {
        Dialog(
            onDismissRequest = { showAspectSheet = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xE0141418))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Chỉnh tỉ lệ màn hình",
                            color = Color.White,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AspectFocusablePill(
                                label = "Đặt lại 100%",
                                selected = false,
                                accentColor = accentColor,
                                onAccentColor = onAccentColor,
                                onClick = {
                                    engine.resetCustomAspect()
                                    engine.showToast("Đã đặt lại 100%")
                                    triggerHaptic()
                                }
                            )
                            AspectFocusablePill(
                                label = "Xong",
                                selected = true,
                                accentColor = accentColor,
                                onAccentColor = onAccentColor,
                                onClick = {
                                    showAspectSheet = false
                                    bumpAutoHide()
                                }
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        PlayerAspectMode.entries.forEach { mode ->
                            AspectFocusablePill(
                                label = mode.title,
                                selected = engine.aspectMode == mode,
                                accentColor = accentColor,
                                onAccentColor = onAccentColor,
                                onClick = {
                                    engine.updateAspectMode(mode)
                                    triggerHaptic()
                                }
                            )
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                    AspectAdjustRow(
                        label = "Phóng to (Zoom)",
                        valueText = "${(engine.customZoom * 100f).roundToInt()}%",
                        value = engine.customZoom,
                        valueRange = 0.5f..2.0f,
                        accentColor = accentColor,
                        onAccentColor = onAccentColor,
                        onStep = { delta ->
                            engine.updateCustomZoom(engine.customZoom + delta)
                            triggerHaptic()
                        },
                        onValueChange = { engine.updateCustomZoom(it) }
                    )

                    AspectAdjustRow(
                        label = "Kéo ngang (X)",
                        valueText = "${(engine.customScaleX * 100f).roundToInt()}%",
                        value = engine.customScaleX,
                        valueRange = 0.5f..2.0f,
                        accentColor = accentColor,
                        onAccentColor = onAccentColor,
                        onStep = { delta ->
                            engine.updateCustomScaleX(engine.customScaleX + delta)
                            triggerHaptic()
                        },
                        onValueChange = { engine.updateCustomScaleX(it) }
                    )

                    AspectAdjustRow(
                        label = "Kéo dọc (Y)",
                        valueText = "${(engine.customScaleY * 100f).roundToInt()}%",
                        value = engine.customScaleY,
                        valueRange = 0.5f..2.0f,
                        accentColor = accentColor,
                        onAccentColor = onAccentColor,
                        onStep = { delta ->
                            engine.updateCustomScaleY(engine.customScaleY + delta)
                            triggerHaptic()
                        },
                        onValueChange = { engine.updateCustomScaleY(it) }
                    )

                    val effectiveRatioValue = if (engine.customAspectRatio > 0f) {
                        engine.customAspectRatio
                    } else {
                        16f / 9f
                    }
                    val ratioDisplayText = if (engine.customAspectRatio <= 0f) {
                        "Tự động"
                    } else {
                        "${String.format(Locale.US, "%.2f", engine.customAspectRatio)}:1"
                    }
                    AspectAdjustRow(
                        label = "Tỉ lệ khung (W:H)",
                        valueText = ratioDisplayText,
                        value = effectiveRatioValue,
                        valueRange = 1.0f..2.6f,
                        accentColor = accentColor,
                        onAccentColor = onAccentColor,
                        onStep = { delta ->
                            val base = if (engine.customAspectRatio > 0f) engine.customAspectRatio else (16f / 9f)
                            engine.updateAspectMode(PlayerAspectMode.FREE_CUSTOM)
                            engine.updateCustomAspectRatio((base + delta).coerceIn(1.0f, 2.6f))
                            triggerHaptic()
                        },
                        onValueChange = { next ->
                            engine.updateAspectMode(PlayerAspectMode.FREE_CUSTOM)
                            engine.updateCustomAspectRatio(next)
                        }
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        listOf(
                            0f to "Tự động",
                            (4f / 3f) to "4:3",
                            (16f / 9f) to "16:9",
                            2.0f to "18:9",
                            (21f / 9f) to "21:9",
                            2.39f to "2.39:1"
                        ).forEach { (ratio, label) ->
                            val selected = if (ratio == 0f) {
                                engine.customAspectRatio <= 0f
                            } else {
                                engine.aspectMode == PlayerAspectMode.FREE_CUSTOM &&
                                    kotlin.math.abs(engine.customAspectRatio - ratio) < 0.02f
                            }
                            AspectFocusablePill(
                                label = label,
                                selected = selected,
                                accentColor = accentColor,
                                onAccentColor = onAccentColor,
                                onClick = {
                                    if (ratio == 0f) {
                                        engine.updateCustomAspectRatio(0f)
                                    } else {
                                        engine.updateAspectMode(PlayerAspectMode.FREE_CUSTOM)
                                        engine.updateCustomAspectRatio(ratio)
                                    }
                                    triggerHaptic()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AspectFocusablePill(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onAccentColor: Color,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val bg = when {
        selected -> accentColor
        isFocused -> Color.White.copy(alpha = 0.22f)
        else -> Color.White.copy(alpha = 0.09f)
    }
    val borderColor = when {
        isFocused -> Color.White
        selected -> accentColor
        else -> Color.White.copy(alpha = 0.16f)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(if (isFocused) 2.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) onAccentColor else Color.White,
            fontSize = 12.sp,
            fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun AspectAdjustRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accentColor: Color,
    onAccentColor: Color,
    onStep: (Float) -> Unit,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.88f)
            )
            Text(
                text = valueText,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = accentColor
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AspectFocusablePill(
                label = "-5%",
                selected = false,
                accentColor = accentColor,
                onAccentColor = onAccentColor,
                onClick = { onStep(-0.05f) }
            )
            Slider(
                value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                onValueChange = onValueChange,
                valueRange = valueRange,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
            )
            AspectFocusablePill(
                label = "+5%",
                selected = false,
                accentColor = accentColor,
                onAccentColor = onAccentColor,
                onClick = { onStep(0.05f) }
            )
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 12.sp, color = Color.White.copy(alpha = 0.75f))
        Text(text = value, fontSize = 12.sp, color = Color.White.copy(alpha = 0.58f), fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun GlassPill(
    modifier: Modifier = Modifier,
    clickable: Boolean = false,
    horizontalPadding: androidx.compose.ui.unit.Dp = 12.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val pillModifier = modifier
        .clip(CircleShape)
        .background(if (isFocused && clickable) Color(0xCC24242C) else Color(0xA6141418))
        .border(
            width = if (isFocused && clickable) 2.dp else 1.dp,
            color = if (isFocused && clickable) Color.White else Color.White.copy(alpha = 0.16f),
            shape = CircleShape
        )
        .let { base ->
            if (clickable && onClick != null) {
                base
                    .onFocusChanged { isFocused = it.isFocused }
                    .clickable(onClick = onClick)
            } else {
                base
            }
        }
        .padding(horizontal = horizontalPadding, vertical = 7.dp)

    Row(
        modifier = pillModifier,
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
private fun GlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    size: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (isFocused) Color(0xCC282834) else Color(0xA6141418))
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) Color.White else Color.White.copy(alpha = 0.16f),
                shape = CircleShape
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size((size.value * 0.52f).dp)
        )
    }
}

private fun markerSegmentColor(type: String?): Color = when (type) {
    "ad" -> Color(0xFF22C55E)
    "recap" -> Color(0xFFEC4899)
    "credit", "outro" -> Color(0xFFF59E0B)
    else -> Color(0xFF06B6D4)
}

@OptIn(UnstableApi::class)
private fun applySubtitleAppearance(
    view: PlayerView,
    scale: Int,
    colorHex: String,
    style: String,
    position: String,
    typeface: Typeface
) {
    val subView = view.subtitleView ?: return
    subView.setApplyEmbeddedStyles(false)
    subView.setApplyEmbeddedFontSizes(false)
    subView.setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * (scale.coerceIn(60, 200) / 100f))

    val fgColor = runCatching { AndroidColor.parseColor(colorHex) }.getOrDefault(AndroidColor.WHITE)
    val bgColor = when (style) {
        "box55" -> 0x8C000000.toInt()
        "box85" -> 0xD9000000.toInt()
        else -> AndroidColor.TRANSPARENT
    }
    val edgeType = when (style) {
        "outline" -> CaptionStyleCompat.EDGE_TYPE_OUTLINE
        "shadow" -> CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW
        else -> CaptionStyleCompat.EDGE_TYPE_NONE
    }
    subView.setStyle(
        CaptionStyleCompat(
            fgColor,
            bgColor,
            AndroidColor.TRANSPARENT,
            edgeType,
            AndroidColor.BLACK,
            typeface
        )
    )
    val bottomPadding = when (position) {
        "low" -> 0.04f
        "high" -> 0.16f
        else -> 0.08f
    }
    subView.setBottomPaddingFraction(bottomPadding)
}

@Composable
private fun SubtitleHexColorDialog(
    initialHex: String,
    accentColor: Color,
    onAccentColor: Color,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit
) {
    val initialColorInt = remember(initialHex) {
        runCatching { AndroidColor.parseColor(initialHex) }.getOrDefault(AndroidColor.WHITE)
    }
    var red by remember { mutableIntStateOf(AndroidColor.red(initialColorInt)) }
    var green by remember { mutableIntStateOf(AndroidColor.green(initialColorInt)) }
    var blue by remember { mutableIntStateOf(AndroidColor.blue(initialColorInt)) }
    var hexInput by remember {
        mutableStateOf(String.format(Locale.US, "#%02X%02X%02X", red, green, blue))
    }

    val cleanedHex = remember(hexInput) {
        val t = hexInput.trim().uppercase()
        if (t.startsWith("#")) t else "#$t"
    }
    val isValidHex = remember(cleanedHex) {
        Regex("^#[0-9A-F]{6}$").matches(cleanedHex)
    }
    val previewColor = Color(red, green, blue)

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF18181D))
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Tuỳ chỉnh màu chữ (#RRGGBB)",
                color = Color.White,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0E0F14))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(previewColor)
                        .border(1.5.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                )
                Text(
                    text = "Mẫu phụ đề màu tuỳ chỉnh",
                    color = previewColor,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedTextField(
                value = hexInput,
                onValueChange = { next ->
                    val filtered = next.uppercase().filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }.take(7)
                    hexInput = filtered
                    val normalized = if (filtered.startsWith("#")) filtered else "#$filtered"
                    if (Regex("^#[0-9A-F]{6}$").matches(normalized)) {
                        runCatching { AndroidColor.parseColor(normalized) }.getOrNull()?.let { c ->
                            red = AndroidColor.red(c)
                            green = AndroidColor.green(c)
                            blue = AndroidColor.blue(c)
                        }
                    }
                },
                label = { Text("Mã màu HEX (VD: #FFE066)", fontSize = 12.sp) },
                singleLine = true,
                isError = !isValidHex,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                    focusedLabelColor = accentColor,
                    unfocusedLabelColor = Color.White.copy(alpha = 0.6f),
                    cursorColor = accentColor
                ),
                modifier = Modifier.fillMaxWidth()
            )

            listOf(
                Triple("Đỏ (R)", red, Color(0xFFEF4444)),
                Triple("Lục (G)", green, Color(0xFF22C55E)),
                Triple("Lam (B)", blue, Color(0xFF3B82F6))
            ).forEachIndexed { idx, (label, channelVal, trackCol) ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label, fontSize = 12.sp, color = Color.White.copy(alpha = 0.78f))
                        Text(channelVal.toString(), fontSize = 12.sp, color = Color.White.copy(alpha = 0.78f))
                    }
                    Slider(
                        value = channelVal.toFloat(),
                        onValueChange = { v ->
                            val iv = v.roundToInt().coerceIn(0, 255)
                            when (idx) {
                                0 -> red = iv
                                1 -> green = iv
                                else -> blue = iv
                            }
                            hexInput = String.format(Locale.US, "#%02X%02X%02X", red, green, blue)
                        },
                        valueRange = 0f..255f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = trackCol,
                            inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.height(26.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                AspectFocusablePill(
                    label = "Huỷ",
                    selected = false,
                    accentColor = accentColor,
                    onAccentColor = onAccentColor,
                    onClick = onDismiss
                )
                AspectFocusablePill(
                    label = "Áp dụng",
                    selected = true,
                    accentColor = accentColor,
                    onAccentColor = onAccentColor,
                    onClick = {
                        val finalHex = if (isValidHex) cleanedHex else String.format(Locale.US, "#%02X%02X%02X", red, green, blue)
                        onApply(finalHex)
                    }
                )
            }
        }
    }
}

@Composable
private fun SubtitleFontImportDialog(
    accentColor: Color,
    onAccentColor: Color,
    isBusy: Boolean,
    errorText: String?,
    onDismiss: () -> Unit,
    onImportUrl: (String) -> Unit,
    onPickFile: () -> Unit
) {
    var showUrlBox by remember { mutableStateOf(false) }
    var urlInput by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF18181D))
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Thêm phông chữ phụ đề",
                    color = Color.White,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold
                )
                if (!isBusy) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Đóng",
                        tint = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier
                            .size(20.dp)
                            .clickable(onClick = onDismiss)
                    )
                }
            }

            Text(
                text = "Hỗ trợ định dạng .ttf, .otf, .ttc",
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.65f)
            )

            // Option 1: Dán link font (URL)
            var urlOptFocused by remember { mutableStateOf(false) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(
                        width = if (urlOptFocused) 2.dp else 1.dp,
                        color = if (urlOptFocused) Color.White else Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .onFocusChanged { urlOptFocused = it.isFocused }
                    .clickable(enabled = !isBusy) { showUrlBox = !showUrlBox }
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(19.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dán link font (URL)",
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Tải trực tiếp tệp font từ đường dẫn web",
                            color = Color.White.copy(alpha = 0.62f),
                            fontSize = 11.5.sp
                        )
                    }
                }

                if (showUrlBox) {
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        enabled = !isBusy,
                        placeholder = { Text("https://.../font.ttf", fontSize = 12.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
                            cursorColor = accentColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = { onImportUrl(urlInput) },
                            enabled = !isBusy && urlInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = onAccentColor
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Tải & áp dụng", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Option 2: Tải file font lên
            var fileOptFocused by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(
                        width = if (fileOptFocused) 2.dp else 1.dp,
                        color = if (fileOptFocused) Color.White else Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .onFocusChanged { fileOptFocused = it.isFocused }
                    .clickable(enabled = !isBusy) { onPickFile() }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.UploadFile,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(19.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tải file font lên",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Chọn tệp .ttf, .otf hoặc .ttc từ bộ nhớ thiết bị",
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 11.5.sp
                    )
                }
            }

            if (isBusy) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = accentColor,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Đang kiểm tra và lưu phông chữ...",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }

            if (!errorText.isNullOrBlank()) {
                Text(
                    text = errorText,
                    fontSize = 12.sp,
                    color = Color(0xFFF87171)
                )
            }
        }
    }
}

private fun openInExternalPlayer(context: Context, url: String, packageName: String?): Boolean {
    if (url.isBlank()) return false
    return runCatching {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(url), "video/*")
            if (!packageName.isNullOrBlank()) {
                setPackage(packageName)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
