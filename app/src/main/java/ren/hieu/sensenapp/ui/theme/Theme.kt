package ren.hieu.sensenapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import ren.hieu.sensenapp.domain.Appearance

@Composable
fun SenSenSchoolTheme(
    appearance: Appearance = Appearance(),
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val colors = remember(appearance, systemDark) { AppearanceColors(appearance, systemDark) }
    val scheme = remember(colors) {
        val base = if (colors.dark) darkColorScheme() else lightColorScheme()
        base.copy(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = colors.highlight,
            onPrimaryContainer = colors.primary,
            background = colors.background,
            onBackground = colors.primary,
            surface = colors.surface,
            onSurface = colors.primary,
            surfaceVariant = colors.grouped,
            onSurfaceVariant = colors.secondary,
            surfaceContainerLow = colors.surface,
            surfaceContainer = colors.surface,
            surfaceContainerHigh = colors.surface,
            surfaceContainerHighest = colors.field,
            surfaceTint = Color.Transparent,
            outline = colors.muted,
            outlineVariant = colors.separator,
            error = colors.error,
        )
    }
    CompositionLocalProvider(LocalAppearanceColors provides colors) {
        MaterialTheme(colorScheme = scheme, typography = Typography, content = content)
    }
}
