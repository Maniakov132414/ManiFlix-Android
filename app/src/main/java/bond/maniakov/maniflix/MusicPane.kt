package bond.maniakov.maniflix

import android.annotation.SuppressLint
import android.graphics.Color
import android.webkit.WebResourceRequest
import android.webkit.WebChromeClient
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import bond.maniakov.maniflix.data.AppPreferences
import bond.maniakov.maniflix.player.PlayerSessionHolder

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun MusicPane(modifier: Modifier = Modifier, searchRequest: Int = 0, onBackToTV: (() -> Unit)? = null) {
    val context = LocalContext.current
    val tv = onBackToTV != null
    val english = AppPreferences.uiLanguage == "en"
    var leaveCinema by remember(context, english) { mutableStateOf<(() -> Unit)?>(null) }
    val web = remember(context, english, tv) {
        WebView(context).apply {
            setBackgroundColor(Color.rgb(11, 11, 16))
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                mediaPlaybackRequiresUserGesture = false
            }
            val music = this
            webChromeClient = object : WebChromeClient() {
                override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                    val host = music.rootView as? FrameLayout
                    if (host == null || leaveCinema != null) {
                        callback.onCustomViewHidden()
                        return
                    }
                    host.addView(view, FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                    view.requestFocus()
                    leaveCinema = {
                        leaveCinema = null
                        host.removeView(view)
                        callback.onCustomViewHidden()
                        music.requestFocus()
                    }
                }

                override fun onHideCustomView() { leaveCinema?.invoke() }
            }
            if (tv) {
                isFocusable = true
                isFocusableInTouchMode = true
                setOnKeyListener { _, code, event ->
                    if (code !in android.view.KeyEvent.KEYCODE_DPAD_UP..android.view.KeyEvent.KEYCODE_DPAD_RIGHT) {
                        false
                    } else {
                        if (event.action == android.view.KeyEvent.ACTION_DOWN) {
                            evaluateJavascript("window.mfDpad?.($code)", null)
                        }
                        true
                    }
                }
            }
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String) {
                    if (tv) view.requestFocus()
                }

                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    return request.isForMainFrame || request.url.scheme != "https"
                }
            }
            val html = context.assets.open("Music.html").bufferedReader().use { it.readText() }
            loadDataWithBaseURL("https://phim.maniakov.bond/Music",
                html.replace("<head>", "<head><script>window.mfTV=$tv;window.mfEnglish=$english</script>"),
                "text/html", "UTF-8", null)
        }
    }
    val returnToTV by rememberUpdatedState(onBackToTV)
    BackHandler(enabled = leaveCinema != null || returnToTV != null) {
        val leave = leaveCinema
        if (leave != null) leave() else {
            web.evaluateJavascript("window.mfBack?.() === true") { handled ->
                if (handled != "true" && web.isAttachedToWindow) returnToTV?.invoke()
            }
        }
    }
    var handledSearch by remember(web) { mutableStateOf(searchRequest) }
    LaunchedEffect(searchRequest) {
        if (searchRequest != handledSearch) {
            handledSearch = searchRequest
            web.requestFocus()
            web.evaluateJavascript("document.getElementById('mfMusicRoot')?.focusMusicSearch?.()", null)
        }
    }
    DisposableEffect(web) {
        PlayerSessionHolder.activeEngine?.let { if (it.isPlaying) it.togglePlayPause() }
        onDispose {
            leaveCinema?.invoke()
            web.evaluateJavascript("window.mfSuspend?.()") { web.destroy() }
        }
    }
    AndroidView(factory = { web }, modifier = modifier.fillMaxSize().statusBarsPadding())
}
