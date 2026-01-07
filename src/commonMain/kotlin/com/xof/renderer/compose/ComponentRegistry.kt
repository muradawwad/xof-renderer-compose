package com.xof.renderer.compose

import com.xof.engine.spec.NodeSpec
import androidx.compose.runtime.Composable

typealias NodeRenderer = @Composable (node: NodeSpec, ctx: RenderContext) -> Unit

object ComponentRegistry {
    private val map = mutableMapOf<String, NodeRenderer>()

    fun register(type: String, renderer: NodeRenderer) { map[type] = renderer }
    fun resolve(type: String): NodeRenderer? = map[type]

    fun registerDefaults() {
        // Compose does not allow direct function references to @Composable functions.
        register("Column") { node, ctx -> DefaultRenderers.Column(node, ctx) }
        register("Row") { node, ctx -> DefaultRenderers.Row(node, ctx) }
        register("Text") { node, ctx -> DefaultRenderers.Text(node, ctx) }
        register("Button") { node, ctx -> DefaultRenderers.Button(node, ctx) }
        register("TextField") { node, ctx -> DefaultRenderers.TextField(node, ctx) }
        register("Card") { node, ctx -> DefaultRenderers.Card(node, ctx) }
        register("LazyColumn") { node, ctx -> DefaultRenderers.LazyColumn(node, ctx) }
        register("Spacer") { node, ctx -> DefaultRenderers.Spacer(node, ctx) }
        register("Divider") { node, ctx -> DefaultRenderers.Divider(node, ctx) }
        registerPlatformDefaults()
    }
}

expect fun registerPlatformDefaults()
