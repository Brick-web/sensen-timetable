package ren.hieu.sensenapp.widget

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider
import ren.hieu.sensenapp.domain.Appearance
import ren.hieu.sensenapp.domain.CardStyle
import ren.hieu.sensenapp.ui.theme.AppearanceColors

// 跟随系统时由桌面选择日间/夜间颜色。指定模式时两套颜色相同。
internal class WidgetColors(appearance: Appearance) {
    private val day = AppearanceColors(appearance, systemDark = false)
    private val night = AppearanceColors(appearance, systemDark = true)
    private fun provider(color: (AppearanceColors) -> Color) = ColorProvider(color(day), color(night))

    val bgInner = provider { it.background }
    val textPrimary = provider { it.primary }
    val textSecondary = provider { it.secondary }
    val accent = provider { it.accent }
    val accentSoft = provider { it.accent.copy(alpha = 0.55f) }
    val textPast = provider { it.pastText }
    val barPast = provider { it.separator }
    val rowCurrentBg = provider { it.highlight }
    val todayBgSoft = provider { it.highlight }
    val chipText = provider { it.onAccent }
    val bannerBg = provider { it.highlight }
    val bannerText = provider { it.primary }

    fun fill(index: Int, custom: Int?) = provider { custom?.let(it::custom)?.fill ?: it.course(index).fill }
    fun ink(index: Int, custom: Int?) = provider { custom?.let(it::custom)?.ink ?: it.course(index).ink }
    fun courseFill(index: Int) = provider { it.course(index).fill }
    fun courseInk(index: Int) = provider { it.course(index).ink }
    fun courseBorder(index: Int, custom: Int? = null): ColorProvider? =
        if (day.appearance.cardStyle == CardStyle.Outline) {
            provider { requireNotNull((custom?.let(it::custom) ?: it.course(index)).border) }
        } else null
}

internal val LocalWidgetColors = staticCompositionLocalOf { WidgetColors(Appearance()) }

@Composable
internal fun ScheduleGlanceTheme(appearance: Appearance, content: @Composable () -> Unit) {
    val colors = remember(appearance) { WidgetColors(appearance) }
    CompositionLocalProvider(LocalWidgetColors provides colors, content = content)
}
