package com.xof.renderer.compose

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.xof.engine.runtime.BindingResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import platform.Foundation.*
import platform.UIKit.UIImage
import org.jetbrains.skia.Image
import kotlinx.cinterop.*

actual fun registerPlatformDefaults() {
    // Image renderer for iOS using UIKit UIImage
    ComponentRegistry.register("Image") { node, ctx ->
        val srcEl = node.props["url"] ?: node.props["src"] ?: JsonNull
        val resolved = BindingResolver.resolveJson(srcEl, ctx.binding)
        val url = (resolved as? JsonPrimitive)?.content
        if (url.isNullOrBlank()) return@register

        val height = (node.props["heightDp"] as? JsonPrimitive)?.intOrNull ?: 120
        val contentDescription = (node.props["contentDescription"] as? JsonPrimitive)?.content

        var imageBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
        var loadingError by remember { mutableStateOf<String?>(null) }

        LaunchedEffect(url) {
            try {
                val bitmap = withContext(Dispatchers.Default) {
                    loadImageFromUrl(url)
                }
                imageBitmap = bitmap
                loadingError = null
            } catch (e: Exception) {
                loadingError = e.message
            }
        }

        when {
            imageBitmap != null -> {
                Image(
                    bitmap = imageBitmap!!,
                    contentDescription = contentDescription ?: "image",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height.dp)
                        .padding(vertical = 6.dp),
                    contentScale = ContentScale.Crop
                )
            }
            loadingError != null -> {
                androidx.compose.material3.Text(
                    "Failed to load image: $loadingError",
                    modifier = Modifier.padding(8.dp)
                )
            }
            else -> {
                androidx.compose.material3.CircularProgressIndicator(
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private suspend fun loadImageFromUrl(urlString: String): ImageBitmap {
    val url = NSURL.URLWithString(urlString)
        ?: throw IllegalArgumentException("Invalid URL: $urlString")
    
    val data = NSData.dataWithContentsOfURL(url)
        ?: throw IllegalStateException("Failed to load image data from: $urlString")
    
    // Convert NSData directly to ByteArray using the same approach as IosBundleBytesStore
    val byteArray = ByteArray(data.length.toInt())
    byteArray.usePinned { pinned ->
        @Suppress("UNUSED_VARIABLE")
        val result = data.getBytes(pinned.addressOf(0), length = data.length)
    }
    
    // Create Skia Image from the raw image data
    val skiaImage = Image.makeFromEncoded(byteArray)
        ?: throw IllegalStateException("Failed to create Skia Image from image data")
    
    return skiaImage.toComposeImageBitmap()
}

private val JsonPrimitive.intOrNull: Int?
    get() = this.content.toIntOrNull()
