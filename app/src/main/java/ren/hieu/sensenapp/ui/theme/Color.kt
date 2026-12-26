package ren.hieu.sensenapp.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import ren.hieu.sensenapp.domain.Appearance

val LocalAppearanceColors = staticCompositionLocalOf { AppearanceColors(Appearance(), false) }

val SenSenBg @Composable get() = LocalAppearanceColors.current.background
val SenSenToolbarBg @Composable get() = LocalAppearanceColors.current.toolbar
val SenSenToolbarBorder @Composable get() = LocalAppearanceColors.current.grid
val SenSenTextPrimary @Composable get() = LocalAppearanceColors.current.primary
val SenSenTextSecondary @Composable get() = LocalAppearanceColors.current.secondary
val SenSenAccent @Composable get() = LocalAppearanceColors.current.accent
val SenSenOnAccent @Composable get() = LocalAppearanceColors.current.onAccent
val SenSenGridLine @Composable get() = LocalAppearanceColors.current.grid
val SenSenDayHeaderBg @Composable get() = LocalAppearanceColors.current.header

val IosGroupedBg @Composable get() = LocalAppearanceColors.current.grouped
val IosCardBg @Composable get() = LocalAppearanceColors.current.surface
val IosFieldBg @Composable get() = LocalAppearanceColors.current.field
val IosLabel @Composable get() = LocalAppearanceColors.current.primary
val IosSecondaryLabel @Composable get() = LocalAppearanceColors.current.secondary
val IosTertiaryLabel @Composable get() = LocalAppearanceColors.current.secondary
val IosSeparator @Composable get() = LocalAppearanceColors.current.separator
val IosPressed @Composable get() = LocalAppearanceColors.current.primary
val IosChevron @Composable get() = LocalAppearanceColors.current.muted
val IosBlue @Composable get() = LocalAppearanceColors.current.accent
val IosRed @Composable get() = LocalAppearanceColors.current.error
val IosSwitchOff @Composable get() = LocalAppearanceColors.current.separator

val IosGreen = Color(0xFF34C759)
val IosOrange = Color(0xFFFF9500)
val IosIndigo = Color(0xFF5856D6)
val IosTeal = Color(0xFF30B0C7)
val IosPink = Color(0xFFFF2D55)
