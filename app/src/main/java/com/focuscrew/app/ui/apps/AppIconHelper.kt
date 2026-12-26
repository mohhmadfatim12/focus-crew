package com.focuscrew.app.ui.apps

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val ICON_TARGET_SIZE_PX = 96
private val appIconCache = LruCache<String, ImageBitmap>(120)

@Composable
fun AppIcon(
    drawable: Drawable?,
    appName: String,
    modifier: Modifier = Modifier,
    cacheKey: String? = null
) {
    val imageBitmap = remember(cacheKey ?: drawable) {
        if (cacheKey != null) {
            appIconCache.get(cacheKey)?.let { return@remember it }
        }
        drawable?.let { d ->
            val bitmap = if (d is BitmapDrawable && d.bitmap != null &&
                d.bitmap.width <= ICON_TARGET_SIZE_PX * 2 && d.bitmap.height <= ICON_TARGET_SIZE_PX * 2
            ) {
                d.bitmap
            } else {
                val b = Bitmap.createBitmap(
                    ICON_TARGET_SIZE_PX,
                    ICON_TARGET_SIZE_PX,
                    Bitmap.Config.ARGB_8888
                )
                val canvas = Canvas(b)
                d.setBounds(0, 0, canvas.width, canvas.height)
                d.draw(canvas)
                b
            }
            val img = bitmap.asImageBitmap()
            if (cacheKey != null) {
                appIconCache.put(cacheKey, img)
            }
            img
        }
    }

    if (imageBitmap != null) {
        Image(
            bitmap = imageBitmap,
            contentDescription = "$appName icon",
            modifier = modifier
                .size(38.dp)
                .clip(RoundedCornerShape(9.dp))
        )
    } else {
        // Fallback letter avatar
        Box(
            modifier = modifier
                .size(38.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = appName.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
