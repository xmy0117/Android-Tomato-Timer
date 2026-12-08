package com.example.tomatofocus.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

val TomatoRed = Color(0xFFC23B22)
val LeafGreen = Color(0xFF55724F)

private val LightColors = lightColorScheme(
    primary = TomatoRed,
    onPrimary = Color(0xFFFBF6EC),
    primaryContainer = Color(0xFFEADFD0),
    onPrimaryContainer = Color(0xFF1E1A15),
    secondary = LeafGreen,
    onSecondary = Color(0xFFFBF6EC),
    secondaryContainer = Color(0xFFE1E2D3),
    onSecondaryContainer = Color(0xFF1E1A15),
    background = Color(0xFFF1EBDD),
    onBackground = Color(0xFF1E1A15),
    surface = Color(0xFFF7F2E8),
    onSurface = Color(0xFF1E1A15),
    surfaceVariant = Color(0xFFE7DECC),
    onSurfaceVariant = Color(0xFF6F6557),
    outline = Color(0xFFC8BCA6)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE8A294),
    onPrimary = Color(0xFF4A140A),
    primaryContainer = Color(0xFF7A2A1B),
    onPrimaryContainer = Color(0xFFF6E2DC),
    secondary = Color(0xFFA9BE9F),
    onSecondary = Color(0xFF1E2B1A),
    secondaryContainer = Color(0xFF39482F),
    onSecondaryContainer = Color(0xFFE6EBDF),
    background = Color(0xFF171211),
    onBackground = Color(0xFFEAE1DD),
    surface = Color(0xFF1F1A18),
    onSurface = Color(0xFFEAE1DD),
    surfaceVariant = Color(0xFF49423F),
    onSurfaceVariant = Color(0xFFD6C6C1),
    outline = Color(0xFF9F918B)
)

@Composable
fun TomatoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicPrimary: Color? = null,
    dynamicSecondary: Color? = null,
    content: @Composable () -> Unit
) {
    val scheme = remember(darkTheme, dynamicPrimary, dynamicSecondary) {
        when {
            dynamicPrimary == null -> if (darkTheme) DarkColors else LightColors
            darkTheme -> buildDynamicScheme(dynamicPrimary, dynamicSecondary ?: dynamicPrimary, dark = true)
            else -> buildDynamicScheme(dynamicPrimary, dynamicSecondary ?: dynamicPrimary, dark = false)
        }
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

/** 按背景图提取的颜色生成配色：按钮 / FAB / 开关 / 导航高亮都跟着变 */
private fun buildDynamicScheme(primary: Color, secondary: Color, dark: Boolean): ColorScheme {
    return if (dark) {
        val p = ensureTone(primary, dark = true)
        val s = ensureTone(secondary, dark = true)
        DarkColors.copy(
            primary = p,
            onPrimary = onColor(p),
            primaryContainer = mix(primary, Color.Black, 0.55f),
            onPrimaryContainer = mix(primary, Color.White, 0.78f),
            secondary = s,
            onSecondary = onColor(s),
            secondaryContainer = mix(secondary, Color.Black, 0.55f),
            onSecondaryContainer = mix(secondary, Color.White, 0.78f),
            tertiary = s,
            onTertiary = onColor(s),
            tertiaryContainer = mix(secondary, Color.Black, 0.5f),
            onTertiaryContainer = mix(secondary, Color.White, 0.8f)
        )
    } else {
        val p = ensureTone(primary, dark = false)
        val s = ensureTone(secondary, dark = false)
        LightColors.copy(
            primary = p,
            onPrimary = onColor(p),
            primaryContainer = mix(primary, Color.White, 0.82f),
            onPrimaryContainer = darken(primary, 0.45f),
            secondary = s,
            onSecondary = onColor(s),
            secondaryContainer = mix(secondary, Color.White, 0.82f),
            onSecondaryContainer = darken(secondary, 0.45f),
            tertiary = s,
            onTertiary = onColor(s),
            tertiaryContainer = mix(secondary, Color.White, 0.86f),
            onTertiaryContainer = darken(secondary, 0.5f)
        )
    }
}

/** 粗略亮度（0 黑 ~ 1 白） */
private fun luminance(c: Color): Float = 0.299f * c.red + 0.587f * c.green + 0.114f * c.blue

/** 按钮上的文字颜色：底色偏亮用墨色，偏暗用白色 */
private fun onColor(c: Color): Color =
    if (luminance(c) < 0.55f) Color.White else Color(0xFF2B211C)

/** 色调校正：浅色主题太亮就压暗，深色主题太暗就提亮，保证与文字有对比 */
private fun ensureTone(c: Color, dark: Boolean): Color {
    val lum = luminance(c)
    return if (dark) {
        if (lum < 0.42f) mix(c, Color.White, 0.35f) else c
    } else {
        if (lum > 0.58f) mix(c, Color.Black, (lum - 0.48f) * 0.75f) else c
    }
}

private fun mix(a: Color, b: Color, t: Float): Color = Color(
    red = a.red * (1 - t) + b.red * t,
    green = a.green * (1 - t) + b.green * t,
    blue = a.blue * (1 - t) + b.blue * t,
    alpha = 1f
)

private fun darken(c: Color, amount: Float): Color = mix(c, Color.Black, amount)
