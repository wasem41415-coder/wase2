package com.masahati.app.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class MasahatiThemeHolder(val colors: MasahatiColors)

val LocalMasahatiColors = staticCompositionLocalOf { MasahatiThemes.byId("original").colors }

object MasahatiTheme {
    val colors: MasahatiColors
        @Composable get() = LocalMasahatiColors.current
}

private fun MasahatiColors.toMaterialScheme() = if (isDark) {
    darkColorScheme(
        primary = primary, onPrimary = onPrimary, primaryContainer = surface2, onPrimaryContainer = text,
        secondary = accent, onSecondary = onPrimary, secondaryContainer = surface2, onSecondaryContainer = text,
        tertiary = info, onTertiary = onPrimary,
        background = bg, onBackground = text,
        surface = surface, onSurface = text, surfaceVariant = surface2, onSurfaceVariant = muted,
        surfaceContainer = surface2, surfaceContainerHigh = surface3, surfaceContainerLow = surface,
        error = danger, onError = Color.White, errorContainer = danger.copy(alpha = 0.15f),
        outline = line, outlineVariant = line2
    )
} else {
    lightColorScheme(
        primary = primary, onPrimary = onPrimary, primaryContainer = surface2, onPrimaryContainer = text,
        secondary = accent, onSecondary = onPrimary, secondaryContainer = surface2, onSecondaryContainer = text,
        tertiary = info, onTertiary = onPrimary,
        background = bg, onBackground = text,
        surface = surface, onSurface = text, surfaceVariant = surface2, onSurfaceVariant = muted,
        surfaceContainer = surface2, surfaceContainerHigh = surface3, surfaceContainerLow = surface,
        error = danger, onError = Color.White, errorContainer = danger.copy(alpha = 0.12f),
        outline = line, outlineVariant = line2
    )
}

@Composable
fun MasahatiTheme(
    themeId: String,
    content: @Composable () -> Unit
) {
    val meta = MasahatiThemes.byId(themeId)
    val colors = meta.colors
    CompositionLocalProvider(LocalMasahatiColors provides colors) {
        MaterialTheme(
            colorScheme = colors.toMaterialScheme(),
            content = content
        )
    }
}

/** Full-screen themed background: base gradient + theme glows + pattern texture. */
@Composable
fun ThemeBackground(content: @Composable () -> Unit) {
    val c = MasahatiTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(c.bg, c.surface2.copy(alpha = 0.55f), c.bg)))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Soft radial glows (primary top-start, accent bottom-end).
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(c.primary.copy(alpha = if (c.isDark) 0.16f else 0.10f), Color.Transparent),
                    center = Offset(w * 0.85f, h * 0.02f), radius = w * 0.75f
                ),
                center = Offset(w * 0.85f, h * 0.02f), radius = w * 0.75f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(c.accent.copy(alpha = if (c.isDark) 0.13f else 0.08f), Color.Transparent),
                    center = Offset(w * 0.05f, h * 0.98f), radius = w * 0.7f
                ),
                center = Offset(w * 0.05f, h * 0.98f), radius = w * 0.7f
            )
            when (c.pattern) {
                BgPattern.GRID -> {
                    val step = 34.dp.toPx()
                    val lineC = c.primary.copy(alpha = if (c.isDark) 0.06f else 0.07f)
                    var x = 0f
                    while (x <= w) { drawLine(lineC, Offset(x, 0f), Offset(x, h), 1f); x += step }
                    var y = 0f
                    while (y <= h) { drawLine(lineC, Offset(0f, y), Offset(w, y), 1f); y += step }
                }
                BgPattern.DOTS -> {
                    val step = 22.dp.toPx()
                    val dotC = c.primary.copy(alpha = if (c.isDark) 0.10f else 0.12f)
                    var x = step / 2
                    while (x <= w) {
                        var y = step / 2
                        while (y <= h) { drawCircle(dotC, 1.6f, Offset(x, y)); y += step }
                        x += step
                    }
                }
                BgPattern.SCANLINES -> {
                    val step = 4.dp.toPx()
                    val lineC = c.primary.copy(alpha = 0.035f)
                    var y = 0f
                    while (y <= h) { drawLine(lineC, Offset(0f, y), Offset(w, y), 1f); y += step }
                }
                BgPattern.MINIMAL, BgPattern.GLOW -> Unit
            }
        }
        content()
    }
}

/** Status color for a note status (matches the reference ST_VAR mapping). */
@Composable
fun statusColor(status: String): Color {
    val c = MasahatiTheme.colors
    return when (status) {
        "جديدة" -> c.info
        "قيد العمل" -> c.warn
        "مؤجلة" -> c.hold
        "مكتملة" -> c.ok
        else -> c.muted
    }
}

fun systemDark(): Boolean = isSystemInDarkTheme()
