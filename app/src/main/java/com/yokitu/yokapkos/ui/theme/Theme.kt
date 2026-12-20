package com.yokitu.yokapkos.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/** 预设主题色（不再是锁死的绿）。 */
data class ThemePreset(val label: String, val hex: String)

val ThemePresets = listOf(
    ThemePreset("薄荷", "#4DD0B1"),
    ThemePreset("海蓝", "#3D7BF7"),
    ThemePreset("雾紫", "#8B7BF7"),
    ThemePreset("樱粉", "#F06292"),
    ThemePreset("暖橙", "#EF8A3C"),
    ThemePreset("青柠", "#7CB342"),
    ThemePreset("石墨", "#607D8B"),
    ThemePreset("琥珀", "#D4A017"),
)

/** "#RRGGBB" -> Color，写错了返回 null。 */
fun hexToColor(hex: String): Color? {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6) return null
    val value = clean.toLongOrNull(16) ?: return null
    return Color(0xFF000000L or value)
}

fun colorToHex(color: Color): String = String.format("#%06X", 0xFFFFFF and color.toArgb())

private fun hsvOf(color: Color): FloatArray {
    val out = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), out)
    return out
}

private fun fromHsv(hue: Float, sat: Float, value: Float): Color {
    val h = ((hue % 360f) + 360f) % 360f
    val argb = android.graphics.Color.HSVToColor(
        floatArrayOf(h, sat.coerceIn(0f, 1f), value.coerceIn(0f, 1f))
    )
    return Color(argb)
}

/** 用一个种子色生成整套 Material3 配色，高对比度部分按经验值推。 */
fun schemeFor(seed: Color, dark: Boolean): ColorScheme {
    val base = hsvOf(seed)
    val h = base[0]
    val s = base[1].coerceAtLeast(0.35f)
    val h2 = (h + 26f) % 360f
    val h3 = (h + 300f) % 360f

    return if (dark) {
        darkColorScheme(
            primary = fromHsv(h, s * 0.80f, 0.82f),
            onPrimary = fromHsv(h, s, 0.16f),
            primaryContainer = fromHsv(h, s * 0.85f, 0.30f),
            onPrimaryContainer = fromHsv(h, s * 0.35f, 0.92f),
            secondary = fromHsv(h2, s * 0.45f, 0.80f),
            onSecondary = fromHsv(h2, s, 0.18f),
            secondaryContainer = fromHsv(h2, s * 0.40f, 0.30f),
            onSecondaryContainer = fromHsv(h2, s * 0.35f, 0.90f),
            tertiary = fromHsv(h3, s * 0.50f, 0.82f),
            onTertiary = fromHsv(h3, s, 0.18f),
            tertiaryContainer = fromHsv(h3, s * 0.40f, 0.32f),
            onTertiaryContainer = fromHsv(h3, s * 0.35f, 0.90f),
            background = fromHsv(h, 0.18f, 0.07f),
            onBackground = fromHsv(h, 0.05f, 0.92f),
            surface = fromHsv(h, 0.16f, 0.08f),
            onSurface = fromHsv(h, 0.05f, 0.92f),
            surfaceVariant = fromHsv(h, 0.10f, 0.24f),
            onSurfaceVariant = fromHsv(h, 0.05f, 0.82f),
            outline = fromHsv(h, 0.07f, 0.58f),
            outlineVariant = fromHsv(h, 0.08f, 0.28f),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
        )
    } else {
        lightColorScheme(
            primary = fromHsv(h, s * 0.95f, 0.42f),
            onPrimary = Color.White,
            primaryContainer = fromHsv(h, s * 0.55f, 0.90f),
            onPrimaryContainer = fromHsv(h, s, 0.18f),
            secondary = fromHsv(h2, s * 0.45f, 0.40f),
            onSecondary = Color.White,
            secondaryContainer = fromHsv(h2, s * 0.35f, 0.90f),
            onSecondaryContainer = fromHsv(h2, s * 0.55f, 0.20f),
            tertiary = fromHsv(h3, s * 0.50f, 0.44f),
            onTertiary = Color.White,
            tertiaryContainer = fromHsv(h3, s * 0.35f, 0.92f),
            onTertiaryContainer = fromHsv(h3, s * 0.55f, 0.22f),
            background = fromHsv(h, 0.06f, 0.99f),
            onBackground = Color(0xFF1A1C1B),
            surface = fromHsv(h, 0.05f, 0.98f),
            onSurface = Color(0xFF1A1C1B),
            surfaceVariant = fromHsv(h, 0.12f, 0.92f),
            onSurfaceVariant = fromHsv(h, 0.10f, 0.32f),
            outline = fromHsv(h, 0.08f, 0.52f),
            outlineVariant = fromHsv(h, 0.08f, 0.82f),
            error = Color(0xFFBA1A1A),
            onError = Color.White,
        )
    }
}

private val AppTypography = Typography()

@Composable
fun YokTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    seed: Color? = null,
    content: @Composable () -> Unit,
) {
    val scheme = schemeFor(seed ?: Color(0xFF4DD0B1), darkTheme)
    MaterialTheme(colorScheme = scheme, typography = AppTypography, content = content)
}
