package com.xof.renderer.compose

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.xof.engine.runtime.BindingContext
import com.xof.engine.runtime.BindingResolver
import com.xof.engine.spec.ActionSpec
import com.xof.engine.spec.NodeSpec
import kotlinx.serialization.json.*

object DefaultRenderers {

    @Composable
    fun Unknown(node: NodeSpec, ctx: RenderContext) {
        Text("Unknown component type: ${node.type}", modifier = Modifier.padding(12.dp))
    }

    @Composable
    fun Column(node: NodeSpec, ctx: RenderContext) {
        ctx.onImpression(node)
        val spacing = ctx.config.defaultSpacing
        Column(modifier = Modifier.fillMaxSize().padding(spacing.defaultPadding.dp)) {
            node.children.forEach { RenderNode(it, ctx) }
        }
    }

    @Composable
    fun Row(node: NodeSpec, ctx: RenderContext) {
        ctx.onImpression(node)
        Row(modifier = Modifier.fillMaxWidth()) {
            node.children.forEach { RenderNode(it, ctx) }
        }
    }

    @Composable
    fun Text(node: NodeSpec, ctx: RenderContext) {
        ctx.onImpression(node)
        val text = node.props["text"]?.let { BindingResolver.resolveJson(it, ctx.binding) }
        val str = (text as? JsonPrimitive)?.content ?: text?.toString() ?: ""
        
        // Use config for style mapping, fallback to MaterialTheme
        val styleName = (node.props["style"] as? JsonPrimitive)?.contentOrNull ?: "body"
        val textStyle = ctx.config.styleMappings.textStyles[styleName] 
            ?: when (styleName) {
                "title" -> MaterialTheme.typography.titleLarge
                "subtitle" -> MaterialTheme.typography.titleMedium
                else -> MaterialTheme.typography.bodyLarge
            }
        
        Text(str, style = textStyle, modifier = Modifier.padding(vertical = 6.dp))
    }

    @Composable
    fun Button(node: NodeSpec, ctx: RenderContext) {
        ctx.onImpression(node)
        val labelEl = node.props["text"]?.let { BindingResolver.resolveJson(it, ctx.binding) }
        val label = (labelEl as? JsonPrimitive)?.content ?: "Button"
        val onTap = node.actions["onTap"]
        val buttonStyle = ctx.config.componentStyles.buttonStyle
        
        androidx.compose.material3.Button(
            onClick = {
                ctx.onImpression(node)
                onTap?.let { ctx.onAction(it, ctx.binding) }
            },
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = buttonStyle.defaultElevation.dp
            ),
            modifier = Modifier.fillMaxWidth().padding(vertical = buttonStyle.padding.dp)
        ) { Text(label) }
    }

    @Composable
    fun TextField(node: NodeSpec, ctx: RenderContext) {
        ctx.onImpression(node)
        val key = (node.props["stateKey"] as? JsonPrimitive)?.contentOrNull ?: return
        
        // Resolve placeholder binding
        val placeholderEl = node.props["placeholder"]?.let { BindingResolver.resolveJson(it, ctx.binding) }
        val placeholder = (placeholderEl as? JsonPrimitive)?.content ?: placeholderEl?.toString() ?: ""
        
        val textFieldStyle = ctx.config.componentStyles.textFieldStyle

        var value by remember(ctx.binding.state, key) {
            val v = (ctx.binding.state[key] as? JsonPrimitive)?.contentOrNull ?: ""
            mutableStateOf(v)
        }

        OutlinedTextField(
            value = value,
            onValueChange = { new ->
                value = new
                val set = ActionSpec(
                    type = "setState",
                    params = mapOf("key" to JsonPrimitive(key), "value" to JsonPrimitive(new))
                )
                ctx.onAction(set, ctx.binding)
            },
            placeholder = { Text(placeholder) },
            modifier = Modifier.fillMaxWidth().padding(vertical = textFieldStyle.padding.dp)
        )
    }

    @Composable
    fun Card(node: NodeSpec, ctx: RenderContext) {
        ctx.onImpression(node)
        val onTap = node.actions["onTap"]
        val cardStyle = ctx.config.componentStyles.cardStyle
        
        Surface(
            tonalElevation = cardStyle.defaultElevation.dp,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth().padding(vertical = cardStyle.padding.dp)
                .clickable(enabled = onTap != null) { onTap?.let { ctx.onAction(it, ctx.binding) } }
        ) {
            Column(Modifier.padding(horizontal = cardStyle.padding.dp, vertical = cardStyle.padding.dp)) {
                node.children.forEach { RenderNode(it, ctx) }
            }
        }
    }

    @Composable
    fun LazyColumn(node: NodeSpec, ctx: RenderContext) {
        ctx.onImpression(node)
        val itemsExpr = (node.props["items"] as? JsonPrimitive)?.contentOrNull
        val resolved = if (itemsExpr != null) BindingResolver.resolveStringOrJson(itemsExpr, ctx.binding) else JsonNull
        val arr = resolved as? JsonArray ?: JsonArray(emptyList())
        val template = node.itemTemplate

        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            itemsIndexed(arr) { _, item ->
                if (template != null) {
                    val subCtx = ctx.copy(binding = ctx.binding.copy(item = item, config = ctx.binding.config))
                    RenderNode(template, subCtx)
                } else {
                    Text(item.toString(), modifier = Modifier.padding(12.dp))
                }
            }
        }
    }

    @Composable
    fun Spacer(node: NodeSpec, ctx: RenderContext) {
        val h = (node.props["heightDp"] as? JsonPrimitive)?.intOrNull ?: 8
        Spacer(modifier = Modifier.height(h.dp))
    }

    @Composable
    fun Divider(node: NodeSpec, ctx: RenderContext) {
        androidx.compose.material3.HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
    }
}

private val JsonPrimitive.intOrNull: Int?
    get() = this.contentOrNull?.toIntOrNull()
