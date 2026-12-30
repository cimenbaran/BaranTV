package dev.barantv.ui

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import dev.barantv.R
import dev.barantv.Toggle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// A native PNG decode can outlive cancellation during fast route changes.
private val wallpaperDecoder = Dispatchers.IO.limitedParallelism(1)

@Composable
internal fun Wallpaper(home: Boolean) {
    val prefs = LocalPrefs.current
    val preset = when {
        Toggle.WALLPAPER !in prefs -> null
        Toggle.PURE_DARK in prefs -> R.drawable.ambient_pure_dark
        home -> R.drawable.ambient_mountains
        else -> R.drawable.ambient_dense
    }
    val image = if (preset != null) wallpaperBitmap(preset) else null
    if (image == null) Spacer(Modifier.fillMaxSize().background(Ink))
    else Image(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
}

@Composable
private fun wallpaperBitmap(preset: Int): ImageBitmap? {
    val resources = LocalContext.current.resources
    val accelerated = LocalView.current.isHardwareAccelerated
    val loaded = remember(resources) { mutableStateMapOf<Int, ImageBitmap>() }
    var current by remember(resources) { mutableIntStateOf(0) }

    LaunchedEffect(resources, preset) {
        if (preset !in loaded) {
            // Keep the visible frame during a miss. Home and dense then fit
            // together in two 1080p slots, released when wallpaper is off.
            loaded.keys.firstOrNull { it != current }?.let { loaded.remove(it) }
            val image = withContext(wallpaperDecoder) {
                val options = BitmapFactory.Options().apply {
                    if (accelerated) inPreferredConfig = Bitmap.Config.HARDWARE
                }
                try {
                    BitmapFactory.decodeResource(resources, preset, options)?.asImageBitmap()
                } catch (_: Resources.NotFoundException) {
                    null
                }
            } ?: return@LaunchedEffect
            loaded[preset] = image
        }
        current = preset
    }
    return loaded[preset] ?: loaded[current]
}
