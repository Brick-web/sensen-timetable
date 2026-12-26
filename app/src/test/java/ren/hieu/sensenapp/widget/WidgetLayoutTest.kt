package ren.hieu.sensenapp.widget

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class WidgetLayoutTest {
    private fun bounds(w: Int, h: Int, scale: Float = 1f, density: Float = 2.75f) =
        WidgetBounds(w.toFloat(), h.toFloat(), scale, density)

    private fun WidgetBounds.dayLayout(groups: Int, slots: Int, banner: Boolean) =
        dayLayout(List(groups) { slots }, banner)

    @Test fun tabletEnlargesBothDayWidgetsAndMakesUseOfLandscapeWidth() {
        for (groups in 1..2) {
            val phone = bounds(340, 72 * groups).dayLayout(groups, 2, false)
            val wide = bounds(760, 72 * groups).dayLayout(groups, 2, false)
            val tablet = bounds(760, 190 * groups).dayLayout(groups, 2, false)
            assertTrue(wide.courseSp > phone.courseSp)
            assertTrue(tablet.courseSp > phone.courseSp * 1.4f)
            assertTrue(tablet.titleSp > phone.titleSp)
            assertTrue(tablet.detailSp > phone.detailSp)
            assertTrue(tablet.timeSp > phone.timeSp)
            assertTrue(tablet.timeWidth > phone.timeWidth)
            assertTrue(phone.compact)
            assertFalse(tablet.compact)
            assertFalse(phone.sideBySide)
            assertEquals(groups == 2, tablet.sideBySide)
            // 190dp 高度已能显示课程与教室。再拉高后，长课名才能折行。
            assertEquals(if (groups == 1) 1 else 2, tablet.titleLines)
            assertEquals(2, bounds(760, 270 * groups).dayLayout(groups, 2, false).titleLines)
        }
        assertFalse(bounds(600, 540).dayLayout(2, 2, false).sideBySide)
    }

    @Test fun veryShortWidgetsKeepEverySlotRatherThanClippingTheLastRow() {
        for (groups in 1..2) {
            val h = if (groups == 1) 40 else 70
            val layout = bounds(180, h).dayLayout(groups, 2, true)
            assertTrue(layout.compact)
            assertEquals(0f, layout.headerHeight, 0f)
            assertEquals(0, layout.frame.bannerLines)
            assertTrue(layout.courseSp >= 10f)
            assertTrue(layout.inlineMetaWidth > 0f)
        }
        assertEquals(2, bounds(720, 240).dayLayout(2, 2, true).frame.bannerLines)
    }

    @Test fun dayRowsFitWithBannersEveningSlotsAndLargeSystemFonts() {
        for (w in listOf(180, 250, 340, 420, 540, 600, 768, 1200)) {
            for ((groups, slots) in listOf(1 to 2, 1 to 1, 2 to 2)) {
                val heights = if (groups == 1) listOf(40, 57, 72, 90, 128, 180, 260)
                    else listOf(70, 110, 126, 144, 220, 300, 440, 720)
                for (h in heights) for (scale in listOf(0.85f, 1f, 1.3f, 1.6f, 2f)) {
                    for (banner in listOf(true, false)) {
                        val m = bounds(w, h, scale).dayLayout(groups, slots, banner)
                        val stacked = if (m.sideBySide) 1 else groups
                        val section = m.sectionHeight(slots)
                        val height = m.frame.reservedHeight + stacked * section + (stacked - 1) * m.sectionGap
                        assertEquals(h.toFloat(), height, 0.01f)
                        assertTrue(m.barHeight <= m.rowHeight)
                        assertTrue(m.timeWidth >= 3f * m.timeSp * scale)
                        if (m.headerHeight > 0f) assertTrue(m.titleSp * scale * 1.4f <= m.headerHeight + 0.01f)
                        val lines = if (m.compact) m.courseSp else m.titleLines * m.courseSp + m.detailSp
                        assertTrue("$w x $h scale=$scale $m", lines * scale * 1.4f <= m.rowHeight + 0.01f)
                        val sectionWidth = (w - 2 * m.frame.paddingX -
                            if (m.sideBySide) m.sectionGap else 0f) / if (m.sideBySide) 2 else 1
                        val nameWidth = sectionWidth - 2 * m.rowInset - m.timeWidth - m.barWidth - m.textGap -
                            if (m.compact) m.inlineMetaWidth else 0f
                        assertTrue("$w x $h scale=$scale $m", nameWidth >= 4 * m.courseSp * scale)
                    }
                }
            }
        }
    }

    @Test fun weeklyTypographyAndHeadersGrowWithWidgetSize() {
        for (periods in listOf(8, 10)) {
            val small = bounds(220, 280).weekLayout(periods, false)
            val phone = bounds(360, 340).weekLayout(periods, false)
            val tablet = bounds(760, 580).weekLayout(periods, false)
            val large = bounds(1100, 840).weekLayout(periods, false)
            assertTrue(large.courseSp >= tablet.courseSp)
            assertTrue(phone.courseSp > small.courseSp)
            assertTrue(tablet.courseSp > phone.courseSp * 1.45f)
            assertTrue(tablet.periodSp > phone.periodSp)
            assertTrue(tablet.titleSp > phone.titleSp)
            assertTrue(tablet.daySp > phone.daySp)
            assertTrue(tablet.dateSp > phone.dateSp && tablet.dateSize > phone.dateSize)
            assertTrue(tablet.rangeSp > phone.rangeSp)
            val chip = tablet.chip(tablet.spanHeight(1, 2), outlined = true, hasRoom = true)
            assertTrue(chip.courseSp >= 16f)
            assertTrue(chip.roomSp >= 14f)
            assertTrue(chip.roomLines > 0)
            assertEquals(0, small.chip(small.spanHeight(1, 1), true, true).roomLines)
            assertEquals(0, tablet.chip(tablet.gridHeight, false, false).roomLines)
        }
    }

    @Test fun weeklyGridRespectsCellBoundsAndEndsAtTheSamePixelForMergedClasses() {
        for (w in listOf(220, 250, 320, 360, 540, 720, 840, 1200)) {
            for (h in listOf(240, 280, 350, 420, 480, 600, 900)) {
                for (periods in listOf(1, 8, 10, 15, 24)) for (banner in listOf(true, false)) {
                    for (scale in listOf(0.85f, 1f, 1.3f, 2f)) for (density in listOf(1f, 1.5f, 2.625f, 3.5f)) {
                        val m = bounds(w, h, scale, density).weekLayout(periods, banner)
                        val used = m.frame.reservedHeight + m.titleHeight + m.headerHeight + m.headerGap * 2 + m.gridHeight
                        assertEquals(h.toFloat(), used, 0.01f)
                        assertTrue(m.periodWidth + 7 * m.dateSize + 2 * m.frame.paddingX <= w)
                        var total = 0f
                        for (start in 1..periods) {
                            total += m.spanHeight(start, 1)
                            for (span in 1..minOf(3, periods - start + 1)) {
                                val height = m.spanHeight(start, span)
                                assertTrue(height > 0)
                                assertEquals(m.spanHeight(1, start + span - 1),
                                    m.spanHeight(1, start - 1) + height, 0.01f)
                                for (edge in listOf(0f, 1f)) {
                                    val chip = m.chip(height, outlined = edge != 0f, hasRoom = true)
                                    val lines = chip.courseSp * chip.titleLines + chip.roomSp * chip.roomLines
                                    val required = 2 * (m.cellGap + edge + chip.paddingY) + lines * scale * 1.4f
                                    assertTrue(chip.titleLines >= 1 && chip.courseSp > 0)
                                    assertTrue(required <= height + 0.01f)
                                }
                            }
                        }
                        assertTrue(abs(total - m.gridHeight) * density <= 1.01f)
                    }
                }
            }
        }
    }

    @Test fun wideningShortWeekPreservesCourseSizeAndDensityDoesNotChangeTypography() {
        for (h in listOf(280, 340, 420)) {
            val phone = bounds(350, h).weekLayout(10, false)
            val wide = bounds(760, h).weekLayout(10, false)
            val larger = bounds(1060, h).weekLayout(10, false)
            assertTrue(wide.courseSp > phone.courseSp)
            assertTrue(larger.courseSp >= wide.courseSp)
            assertEquals(wide.courseSp, bounds(760, h, density = 1f).weekLayout(10, false).courseSp, 0.01f)
        }
    }

    @Test fun customSectionsWithEveningUseTheirActualRowCount() {
        val counts = listOf(5, 2, 1)
        val portrait = bounds(480, 400).dayLayout(counts, false)
        assertFalse(portrait.sideBySide)
        val height = counts.map { portrait.sectionHeight(it) }.sum() +
            2 * portrait.sectionGap + portrait.frame.reservedHeight
        assertEquals(400f, height, 0.01f)
        assertTrue(portrait.courseSp > 15f)
        val wide = bounds(1050, 370).dayLayout(counts, false)
        assertTrue(wide.sideBySide)
        assertEquals(370f, wide.frame.reservedHeight + wide.sectionHeight(5), 0.01f)
        assertTrue(wide.courseSp > portrait.courseSp)
    }

    @Test fun textScaleAppliesOnceWhenSpaceAllowsAndInvalidDimensionsHaveFallbacks() {
        val normal = bounds(800, 300).dayLayout(1, 2, false)
        val enlarged = bounds(800, 300, 1.3f).dayLayout(1, 2, false)
        assertEquals(normal.courseSp, enlarged.courseSp, 0.01f)
        assertTrue(enlarged.timeWidth > normal.timeWidth)
        val unknown = WidgetBounds(Float.NaN, 0f, 0f, 0f)
        assertTrue(unknown.dayLayout(2, 2, false).rowHeight > 10f)
        assertTrue(unknown.weekLayout(10, false).spanHeight(10, 1) > 10f)
    }
}
