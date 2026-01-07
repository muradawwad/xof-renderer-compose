package com.xof.renderer.compose

import com.xof.engine.runtime.BindingContext
import com.xof.engine.spec.ActionSpec
import com.xof.engine.spec.NodeSpec
import com.xof.renderer.compose.config.RendererConfig
import com.xof.renderer.compose.config.defaultRendererConfig

data class RenderContext(
    val binding: BindingContext,
    val onAction: (ActionSpec, BindingContext) -> Unit,
    val onImpression: (NodeSpec) -> Unit = {},
    val config: RendererConfig = defaultRendererConfig()
)
