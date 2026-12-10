package com.pass.hype.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream

/**
 * Shows a photo from a file path or `content://` URI (replaces Coil for our few card photos).
 * Decodes off the main thread, downsampled to about [maxSizePx] on the long side, upright per EXIF,
 * and fades in once loaded. [source] can change; a failed load leaves the box empty.
 */
@Composable
fun LocalImage(
    source: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    maxSizePx: Int = 1600,
) {
    val context = LocalContext.current.applicationContext
    val bitmap by produceState<ImageBitmap?>(initialValue = null, source, maxSizePx) {
        value = withContext(Dispatchers.IO) {
            runCatching { decodeSampled(context, source, maxSizePx)?.asImageBitmap() }.getOrNull()
        }
    }
    val alpha by animateFloatAsState(if (bitmap != null) 1f else 0f, label = "image fade")
    Box(modifier) {
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.matchParentSize().alpha(alpha),
            )
        }
    }
}

private fun open(context: Context, source: String): InputStream? =
    if (source.startsWith("content://") || source.startsWith("file://")) {
        context.contentResolver.openInputStream(Uri.parse(source))
    } else {
        File(source).takeIf { it.exists() }?.inputStream()
    }

private fun decodeSampled(context: Context, source: String, maxSize: Int): Bitmap? {
    // 1. Size only, to pick a power-of-two sample size.
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    open(context, source)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSize) sample *= 2

    // 2. Decode.
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val bitmap = open(context, source)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null

    // 3. Turn upright (camera photos store rotation in EXIF).
    val degrees = open(context, source)?.use {
        when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    } ?: 0f
    if (degrees == 0f) return bitmap
    val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(degrees) }, true)
    if (rotated != bitmap) bitmap.recycle()
    return rotated
}
