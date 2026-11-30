package bond.maniakov.maniflix.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Build
import android.view.Display
import bond.maniakov.maniflix.usesTvLayout

/**
 * Controls player screen orientation and preserves landscape/free orientation on TV and large/foldable screens.
 */
object OrientationHelper {

    @Suppress("DEPRECATION")
    fun followsWindow(activity: Activity): Boolean {
        val config = activity.resources.configuration
        val displayId = if (Build.VERSION.SDK_INT >= 30) activity.display?.displayId
            else activity.windowManager.defaultDisplay.displayId
        return activity.isInMultiWindowMode ||
            (displayId != null && displayId != Display.DEFAULT_DISPLAY) ||
            (config.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_DESK ||
            config.smallestScreenWidthDp >= 600 ||
            (config.screenWidthDp >= 840 && config.screenHeightDp >= 480)
    }

    fun setPlayerLandscape(activity: Activity?, landscape: Boolean) {
        val target = activity ?: return
        target.requestedOrientation = when {
            usesTvLayout(target) -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            followsWindow(target) -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            landscape -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            else -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    fun restoreBrowsingOrientation(activity: Activity?) = setPlayerLandscape(activity, false)
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
