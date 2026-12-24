package com.almudier.mygarage.core.presentation.components.display

import android.util.Base64
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import coil3.request.ImageRequest
import coil3.size.Size

private const val DATA_URI_MARKER = ";base64,"

/** An image model for Coil: decodes stored `data:` URIs to bytes, passes other URIs through. */
@Composable
fun rememberPhotoModel(photo: String?): Any? = remember(photo) { photoModel(photo) }

/**
 * The model for a photo that travels between screens. Every size of it shares one decoded image, so
 * the screen that opens has it in its first frame instead of loading it again.
 */
@Composable
fun rememberSharedPhotoModel(photo: String): Any {
    val context = LocalContext.current

    return remember(photo, context) {
        // A photo that was just picked can be a full camera image, too large to decode whole.
        if (!photo.startsWith("data:")) return@remember photo
        ImageRequest.Builder(context)
            .data(photoModel(photo))
            .memoryCacheKey("shared-photo-${photo.length}-${photo.hashCode()}")
            .size(Size.ORIGINAL)
            .build()
    }
}

private fun photoModel(photo: String?): Any? {
    if (photo == null || !photo.startsWith("data:")) return photo
    val start = photo.indexOf(DATA_URI_MARKER)
    if (start < 0) return null
    return runCatching { Base64.decode(photo.substring(start + DATA_URI_MARKER.length), Base64.DEFAULT) }.getOrNull()
}
