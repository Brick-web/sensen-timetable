package ren.hieu.sensenapp.domain

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.glance.color.ColorProvider
import org.junit.Assert.*
import org.junit.Test
import ren.hieu.sensenapp.data.model.CourseEventDto
import ren.hieu.sensenapp.data.model.ScheduleExportDto
import ren.hieu.sensenapp.ui.theme.AppearanceColors
import ren.hieu.sensenapp.widget.WidgetColors

class AppearanceTest {
    @Test fun legacyAndUnknownSettingsFallBackIndependently() {
        assertEquals(Appearance(), Appearance.fromIds(null, null, null))
        assertEquals(Appearance(), Appearance.fromIds("removed", "classic", "invalid"))
        assertEquals(CardStyle.Outline, Appearance.fromIds(null, "minimal", null).cardStyle)
        assertEquals(Appearance(AppearancePreset.Pine, CardStyle.Solid, ThemeMode.Dark),
            Appearance.fromIds("pine", "invalid", "dark"))
    }

    @Test fun allSettingsRoundTripAndRespectTheSelectedMode() {
        for (preset in AppearancePreset.entries) for (style in CardStyle.entries) for (mode in ThemeMode.entries) {
            val selection = Appearance(preset, style, mode)
            assertEquals(selection, Appearance.fromIds(preset.id, style.id, mode.id))
            assertEquals(mode != ThemeMode.Light, AppearanceColors(selection, true).dark)
            assertEquals(mode == ThemeMode.Dark, AppearanceColors(selection, false).dark)
        }
    }

    @Test fun choicesAreVisiblyDifferentAndOutlineOnlyUsesABorderWhenSelected() {
        for (dark in listOf(false, true)) {
            val accents = AppearancePreset.entries.map { AppearanceColors(Appearance(it), dark).accent }
            assertEquals(accents.size, accents.distinct().size)
            for (preset in AppearancePreset.entries) {
                val cards = CardStyle.entries.map { style ->
                    val colors = AppearanceColors(Appearance(preset, style), dark)
                    val card = colors.course(0)
                    assertEquals(style == CardStyle.Outline, card.border != null)
                    assertEquals(card, colors.course(CurriculumPalette.SIZE))
                    assertEquals(CurriculumPalette.SIZE, (0 until CurriculumPalette.SIZE).map(colors::course).distinct().size)
                    card
                }
                assertEquals(cards.size, cards.distinct().size)
            }
        }
    }

    @Test fun courseTextAndControlsRemainReadable() {
        for (preset in AppearancePreset.entries) for (style in CardStyle.entries) for (dark in listOf(false, true)) {
            val colors = AppearanceColors(Appearance(preset, style), dark)
            fun checkPair(label: String, ink: Color, fill: Color) {
                val a = ink.luminance() + 0.05f
                val b = fill.luminance() + 0.05f
                val ratio = maxOf(a, b) / minOf(a, b)
                assertTrue("$preset $style dark=$dark $label contrast=$ratio", ratio >= 4.5f)
            }
            checkPair("text", colors.primary, colors.background)
            checkPair("date", colors.secondary, colors.header)
            checkPair("past", colors.pastText, colors.background)
            checkPair("selection", colors.onAccent, colors.accent)
            checkPair("actions", colors.accent, colors.grouped)
            checkPair("toolbar", colors.accent, colors.toolbar)
            checkPair("holiday", colors.error, colors.header)
            checkPair("makeup", colors.makeup, colors.header)
            for (index in 0 until CurriculumPalette.SIZE) {
                val card = colors.course(index)
                checkPair("course $index", card.ink, card.fill)
            }
        }
    }

    @Test fun widgetsUseTheSameColorsAsTheAppIncludingForcedModes() {
        for (preset in AppearancePreset.entries) for (style in CardStyle.entries) for (mode in ThemeMode.entries) {
            val selection = Appearance(preset, style, mode)
            val day = AppearanceColors(selection, false)
            val night = AppearanceColors(selection, true)
            val widget = WidgetColors(selection)
            assertEquals(ColorProvider(day.background, night.background), widget.bgInner)
            assertEquals(ColorProvider(day.accent, night.accent), widget.accent)
            for (index in 0 until CurriculumPalette.SIZE) {
                val light = day.course(index)
                val dark = night.course(index)
                assertEquals(ColorProvider(light.fill, dark.fill), widget.courseFill(index))
                assertEquals(ColorProvider(light.ink, dark.ink), widget.courseInk(index))
                val border = light.border?.let { ColorProvider(it, requireNotNull(dark.border)) }
                assertEquals(border, widget.courseBorder(index))
            }
        }
    }

    @Test fun colorIndicesStayStableAcrossWeeksAndWidgetColumns() {
        val course = CourseEventDto(name = "数学", teacher = "张老师", sections = listOf(1, 2), weeks = listOf(1, 2))
        val export = ScheduleExportDto(events = listOf(
            course, course.copy(name = "历史", weeks = listOf(1), weekday = 2),
            course.copy(teacher = "刘老师", weekday = 3),
        ))
        val first = CurriculumWeekBuilder.buildWeekCourses(export, 1)
        val next = CurriculumWeekBuilder.coursesForColumn(export, 2, 1, null, false)
        assertEquals(first.first().colorIndex, next.single().colorIndex)
        assertEquals(3, first.map { it.colorIndex }.distinct().size)
        val keys = (1..100).map { "课程$it" }
        val indices = CurriculumPalette.indicesForCourses(keys)
        assertEquals(indices, CurriculumPalette.indicesForCourses(keys.reversed()))
        assertTrue(indices.values.all { it in 0 until CurriculumPalette.SIZE })
    }
}
