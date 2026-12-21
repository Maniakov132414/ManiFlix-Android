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
internal fun MusicPane(modifier: Modifier = Modifier, onBackToTV: (() -> Unit)? = null) {
    val context = LocalContext.current
    val english = AppPreferences.uiLanguage == "en"
    var leaveCinema by remember(context, english) { mutableStateOf<(() -> Unit)?>(null) }
    val web = remember(context, english) {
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
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    return request.isForMainFrame || request.url.scheme != "https"
                }
            }
            val html = context.assets.open("Music.html").bufferedReader().use { it.readText() }
            loadDataWithBaseURL("https://phim.maniakov.bond/Music",
                html.replace("<head>", "<head><script>window.mfEnglish=$english</script>"),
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
    DisposableEffect(web) {
        PlayerSessionHolder.activeEngine?.let { if (it.isPlaying) it.togglePlayPause() }
        onDispose {
            leaveCinema?.invoke()
            web.evaluateJavascript("window.mfSuspend?.()") { web.destroy() }
        }
    }
    AndroidView(factory = { web }, modifier = modifier.fillMaxSize().statusBarsPadding())
}
