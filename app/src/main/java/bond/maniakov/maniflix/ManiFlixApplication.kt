package bond.maniakov.maniflix

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import bond.maniakov.maniflix.data.ManiFlixApi
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import java.io.File

internal fun usesTvLayout(context: Context, configuration: Configuration = context.resources.configuration): Boolean =
    BuildConfig.IS_TV_BUILD ||
        (configuration.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION ||
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)

class ManiFlixApplication : Application(), ImageLoaderFactory {
    override fun newImageLoader(): ImageLoader {
        val activityManager = getSystemService(ActivityManager::class.java)
        val lowMemory = activityManager?.isLowRamDevice == true || usesTvLayout(this)
        return ImageLoader.Builder(this)
            .okHttpClient { ManiFlixApi.sharedImageOkHttpClient }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(if (lowMemory) 0.15 else 0.22)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "coil_image_cache"))
                    .maxSizeBytes(64L * 1024L * 1024L)
                    .build()
            }
            .allowHardware(true)
            .allowRgb565(lowMemory)
            .crossfade(!lowMemory)
            .build()
    }
}
