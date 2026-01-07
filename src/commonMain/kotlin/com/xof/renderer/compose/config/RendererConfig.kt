package com.xof.renderer.compose.config

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Renderer-level configuration for component styles and defaults.
 * This provides default styling for all components rendered by the renderer.
 */
data class RendererConfig(
    val componentStyles: ComponentStyles = ComponentStyles(),
    val defaultSpacing: SpacingConfig = SpacingConfig(),
    val styleMappings: StyleMappings = StyleMappings()
)

/**
 * Component-specific style configurations.
 */
data class ComponentStyles(
    val buttonStyle: ButtonStyle = ButtonStyle(),
    val cardStyle: CardStyle = CardStyle(),
    val textFieldStyle: TextFieldStyle = TextFieldStyle(),
    val textStyle: TextStyle = TextStyle()
)

/**
 * Button style configuration.
 */
data class ButtonStyle(
    val defaultElevation: Float = 2f,
    val padding: Float = 8f,
    val minWidth: Float? = null
)

/**
 * Card style configuration.
 */
data class CardStyle(
    val defaultElevation: Float = 2f,
    val padding: Float = 12f,
    val cornerRadius: Float = 12f
)

/**
 * TextField style configuration.
 */
data class TextFieldStyle(
    val padding: Float = 8f,
    val minHeight: Float? = null
)

/**
 * Spacing configuration for layout components.
 */
data class SpacingConfig(
    val defaultPadding: Float = 16f,
    val defaultSpacing: Float = 8f,
    val smallSpacing: Float = 4f,
    val largeSpacing: Float = 24f
)

/**
 * Style mappings for text styles and component variants.
 */
data class StyleMappings(
    val textStyles: Map<String, TextStyle> = defaultTextStyles()
)

/**
 * Default text style mappings.
 * Maps style names (like "title", "subtitle") to TextStyle objects.
 */
fun defaultTextStyles(): Map<String, TextStyle> = mapOf(
    "title" to TextStyle(
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 32.sp
    ),
    "subtitle" to TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 24.sp
    ),
    "body" to TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 24.sp
    ),
    "caption" to TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 16.sp
    ),
    "label" to TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 20.sp
    )
)

/**
 * Default renderer configuration.
 */
fun defaultRendererConfig(): RendererConfig = RendererConfig()

/**
 * Merge renderer config with overrides.
 * Useful for applying spec-level or app-level overrides.
 */
fun RendererConfig.merge(overrides: RendererConfig): RendererConfig {
    return RendererConfig(
        componentStyles = ComponentStyles(
            buttonStyle = overrides.componentStyles.buttonStyle,
            cardStyle = overrides.componentStyles.cardStyle,
            textFieldStyle = overrides.componentStyles.textFieldStyle,
            textStyle = overrides.componentStyles.textStyle
        ),
        defaultSpacing = overrides.defaultSpacing,
        styleMappings = StyleMappings(
            textStyles = styleMappings.textStyles + overrides.styleMappings.textStyles
        )
    )
}


