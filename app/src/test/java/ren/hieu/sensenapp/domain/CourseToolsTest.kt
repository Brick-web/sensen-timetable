package ren.hieu.sensenapp.domain

import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.*
import org.junit.Test
import ren.hieu.sensenapp.data.model.*

class CourseToolsTest {
    private val date = LocalDate.parse("2026-09-07")
    private val holidays = HolidayCalendarDto()
    private val event = CourseEventDto(name = "历史", teacher = "林老师", location = "205",
        sections = listOf(1), weeks = listOf(1), personalColor = 0x007A75, personalNote = "交报告")
    private val export = ScheduleExportDto(term = TermDto(firstMonday = date.toString(), maxWeek = 1),
        sectionTimes = listOf(SectionTimeDto(1,"08:00","08:45")), events = listOf(event))

    @Test fun allLeadTimesAgreeWithWidgetAndReminderSchedule() {
        val now = date.atTime(7,0)
        for (lead in listOf(5,10,15,20,30)) {
            val trigger = ClassReminderPlanner.upcoming(export, holidays, lead, now).single()
            assertEquals(date.atTime(8,0).minusMinutes(lead.toLong()), trigger.fireAt)
            val times = ScheduleCalculator.refreshTriggerTimes(export, holidays, now, true, lead)
            assertTrue(trigger.fireAt in times)
            if (lead != 15) assertFalse(date.atTime(7,45) in times)
        }
    }

    @Test fun classroomModeIsLimitedToClassTimeAndTerm() {
        val item = ScheduleCalculator.coursesOnDate(export, holidays, date).single()
        assertEquals(CourseTimeState.UPCOMING, TodayCourseGrouper.timeState(item, date.atTime(7,59)))
        assertEquals(CourseTimeState.CURRENT, TodayCourseGrouper.timeState(item, date.atTime(8,0)))
        assertEquals(CourseTimeState.PAST, TodayCourseGrouper.timeState(item, date.atTime(8,45)))
        val later = date.plusWeeks(1)
        assertTrue(ScheduleCalculator.todaySchedule(export, holidays, later.atTime(8,1)).courses.isEmpty())
        assertTrue(ClassReminderPlanner.upcoming(export, holidays, now = later.atStartOfDay()).isEmpty())
        val off = HolidayCalendarDto(holidayMappings = listOf(HolidayMappingDto(calendarDate = date.toString(), kind = "off")))
        assertTrue(ScheduleCalculator.coursesOnDate(export, off, date).isEmpty())
    }

    @Test fun countdownExpiresAtMidnightWithoutLosingOtherDates() {
        val exam = Countdown("数学|期末", date)
        assertEquals(exam, Countdown.decode(exam.encode()))
        assertNull(Countdown.decode("bad-date|考试"))
        assertNull(Countdown.decode("2026-10-25|"))
        assertEquals("还有 1 天", exam.remaining(date.minusDays(1)))
        assertEquals("就是今天", exam.remaining(date))
        val holiday = Countdown("放假", date.plusDays(5))
        val list = listOf(holiday, exam)
        assertEquals(listOf(exam, holiday), Countdown.upcoming(list, date))
        assertEquals(listOf(holiday), Countdown.upcoming(list, date.plusDays(1)))
    }

    @Test fun stylingAndDetailsSurviveRoundTripAndOldDefaults() {
        val a = Appearance().choose(AppearancePreset.Glass).copy(image = "content://photo/123",
            hideWeekend = true, hideEmpty = true, hideNight = true, grid = false,
            teacher = true, period = true, room = false, font = 17)
        assertEquals(a, Appearance.fromIds(a.preset.id,a.cardStyle.id,a.mode.id)
            .restoreOptions(a.image,a.displayOptions()))
        assertEquals(Appearance(), Appearance().restoreOptions(null,null))
        val course = CurriculumWeekBuilder.buildWeekCourses(export, 1).single()
        assertEquals(event.personalNote, course.note)
        assertEquals(event.personalColor, course.customColor)
        assertEquals("林老师 第1节", a.detail(course))
        assertEquals("205", Appearance().detail(course))
    }

    @Test fun hidingEmptyDatesRetainsCalendarIndicesAndLastNightClass() {
        val a = Appearance(hideEmpty = true, hideNight = true)
        val course = CurriculumWeekBuilder.buildWeekCourses(export, 1).single()
        val map = mapOf(2 to listOf(course), 6 to listOf(course))
        assertEquals(listOf(2,6), a.visibleDays(map))
        assertEquals(listOf(2), a.copy(hideWeekend = true).visibleDays(map))
        assertEquals(7, a.visibleDays(emptyMap()).size)
        val starts = listOf("08:00","16:00","18:30","20:00")
        assertEquals(2, a.visiblePeriods(starts, listOf(course)))
        assertEquals(3, a.visiblePeriods(starts, listOf(course.copy(endPeriod = 3))))
        assertEquals(4, Appearance().visiblePeriods(starts, emptyList()))
    }
}
