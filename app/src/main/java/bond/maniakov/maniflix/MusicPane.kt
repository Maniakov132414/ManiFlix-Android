package bond.maniakov.maniflix

import android.annotation.SuppressLint
import android.graphics.Color
import android.webkit.WebResourceRequest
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
internal fun MusicPane(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val english = AppPreferences.uiLanguage == "en"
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
    DisposableEffect(web) {
        PlayerSessionHolder.activeEngine?.let { if (it.isPlaying) it.togglePlayPause() }
        onDispose {
            web.evaluateJavascript("window.mfSuspend?.()") { web.destroy() }
        }
    }
    AndroidView(factory = { web }, modifier = modifier.fillMaxSize().statusBarsPadding())
}
