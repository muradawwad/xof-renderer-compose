package com.xof.renderer.compose.config

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.xof.engine.spec.ComponentStyle
import com.xof.engine.spec.FeatureConfig

/**
 * Merges feature config with renderer config.
 * Feature config takes precedence over renderer defaults.
 */
fun mergeFeatureConfigWithRenderer(
    featureConfig: FeatureConfig?,
    rendererConfig: RendererConfig
): RendererConfig {
    if (featureConfig == null) return rendererConfig
    
    // Merge text styles from feature config
    val mergedTextStyles = rendererConfig.styleMappings.textStyles.toMutableMap()
    featureConfig.styles.forEach { (styleName, componentStyle) ->
        val existing = mergedTextStyles[styleName] ?: TextStyle()
        mergedTextStyles[styleName] = existing.mergeWith(componentStyle)
    }
    
    // Merge component styles
    val mergedComponentStyles = rendererConfig.componentStyles.copy(
        buttonStyle = rendererConfig.componentStyles.buttonStyle.mergeWith(
            featureConfig.styles["button"]
        ),
        cardStyle = rendererConfig.componentStyles.cardStyle.mergeWith(
            featureConfig.styles["card"]
        ),
        textFieldStyle = rendererConfig.componentStyles.textFieldStyle.mergeWith(
            featureConfig.styles["textField"]
        )
    )
    
    return RendererConfig(
        componentStyles = mergedComponentStyles,
        defaultSpacing = rendererConfig.defaultSpacing,
        styleMappings = StyleMappings(textStyles = mergedTextStyles)
    )
}

/**
 * Merges a TextStyle with ComponentStyle from feature config.
 */
private fun TextStyle.mergeWith(style: ComponentStyle?): TextStyle {
    if (style == null) return this
    return this.copy(
        fontSize = style.fontSize?.sp ?: fontSize,
        fontWeight = style.fontWeight?.let { parseFontWeight(it) } ?: fontWeight
        // Color is handled at app level via theme
    )
}

/**
 * Merges ButtonStyle with ComponentStyle.
 */
private fun ButtonStyle.mergeWith(style: ComponentStyle?): ButtonStyle {
    if (style == null) return this
    return this.copy(
        defaultElevation = style.elevation?.toFloat() ?: defaultElevation,
        padding = style.padding?.toFloat() ?: padding
    )
}

/**
 * Merges CardStyle with ComponentStyle.
 */
private fun CardStyle.mergeWith(style: ComponentStyle?): CardStyle {
    if (style == null) return this
    return this.copy(
        defaultElevation = style.elevation?.toFloat() ?: defaultElevation,
        padding = style.padding?.toFloat() ?: padding
    )
}

/**
 * Merges TextFieldStyle with ComponentStyle.
 */
private fun TextFieldStyle.mergeWith(style: ComponentStyle?): TextFieldStyle {
    if (style == null) return this
    return this.copy(
        padding = style.padding?.toFloat() ?: padding
    )
}

/**
 * Parses font weight string to FontWeight.
 */
private fun parseFontWeight(weight: String): FontWeight {
    return when (weight.lowercase()) {
        "thin", "100" -> FontWeight.Thin
        "extralight", "200" -> FontWeight.ExtraLight
        "light", "300" -> FontWeight.Light
        "normal", "regular", "400" -> FontWeight.Normal
        "medium", "500" -> FontWeight.Medium
        "semibold", "600" -> FontWeight.SemiBold
        "bold", "700" -> FontWeight.Bold
        "extrabold", "800" -> FontWeight.ExtraBold
        "black", "900" -> FontWeight.Black
        else -> FontWeight.Normal
    }
}
