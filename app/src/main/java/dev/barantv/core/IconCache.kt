package dev.barantv.core

import android.content.ComponentName
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.core.graphics.createBitmap
import dev.barantv.TvApp
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val MAX_ICON_BYTES = 4 * 1024 * 1024
private const val BANNER_WIDTH = 256
private const val ICON_HEIGHT = 144

internal class IconCache(private val pm: PackageManager) {
    private val io = Dispatchers.IO.limitedParallelism(2)
    private val cache = object : LruCache<TvApp, Bitmap>(MAX_ICON_BYTES) {
        override fun sizeOf(key: TvApp, value: Bitmap) = value.allocationByteCount
    }

    suspend fun load(app: TvApp): Bitmap? {
        // TvApp includes update time so a replacement cannot reuse yesterday's artwork.
        cache.get(app)?.let { return it }
        return withContext(io) {
            val component = ComponentName.unflattenFromString(app.id) ?: return@withContext null
            try {
                val activity = pm.getActivityInfo(component, 0)
                val bitmap = render { activity.loadBanner(pm) ?: activity.applicationInfo.loadBanner(pm) }
                    ?: render { if (activity.iconResource != 0) activity.loadIcon(pm) else null }
                bitmap?.also { cache.put(app, it) }
            } catch (_: PackageManager.NameNotFoundException) {
                null
            } catch (_: SecurityException) {
                null
            }
        }
    }

    private fun render(resource: () -> Drawable?): Bitmap? {
        return try {
            val icon = resource()?.mutate() ?: return null
            val ratio = icon.intrinsicWidth.toFloat().coerceAtLeast(1f) / icon.intrinsicHeight.coerceAtLeast(1)
            val width = (ICON_HEIGHT * ratio).roundToInt().coerceIn(1, BANNER_WIDTH)
            val height = (width / ratio).roundToInt().coerceIn(1, ICON_HEIGHT)
            createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
                icon.setBounds(0, 0, width, height)
                icon.draw(Canvas(it))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: RuntimeException) {
            // External resources may disappear, be malformed, or reject a software canvas.
            null
        }
    }
}
