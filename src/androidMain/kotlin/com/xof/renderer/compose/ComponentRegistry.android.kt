package com.xof.renderer.compose

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.xof.engine.runtime.BindingResolver
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** Android actuals for platform renderers. */
actual fun registerPlatformDefaults() {
    // Simple image renderer backed by Coil
    ComponentRegistry.register("Image") { node, ctx ->
        val srcEl = node.props["url"] ?: node.props["src"] ?: JsonNull
        val resolved = BindingResolver.resolveJson(srcEl, ctx.binding)
        val url = (resolved as? JsonPrimitive)?.contentOrNull
        if (url.isNullOrBlank()) return@register

        val height = (node.props["heightDp"] as? JsonPrimitive)?.intOrNull ?: 120
        val contentDescription = (node.props["contentDescription"] as? JsonPrimitive)?.contentOrNull

        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(url)
                .crossfade(true)
                .build(),
            contentDescription = contentDescription ?: "image",
            modifier = Modifier
                .fillMaxWidth()
                .height(height.dp)
                .padding(vertical = 6.dp)
        )
    }
}

private val JsonPrimitive.intOrNull: Int?
    get() = this.contentOrNull?.toIntOrNull()


