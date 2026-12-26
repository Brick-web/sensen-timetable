package ren.hieu.sensenapp.domain

import org.junit.Assert.*
import org.junit.Test
import ren.hieu.sensenapp.data.model.*
import java.time.LocalDateTime

class SectionScheduleTest {
    private val monday = LocalDateTime.parse("2026-09-07T07:00")
    private val legacy = ScheduleExportDto(
        term = TermDto(firstMonday = "2026-09-07"),
        events = listOf(CourseEventDto(name = "实验", weekday = 1, sections = listOf(1), weeks = listOf(1))),
    )

    @Test fun legacyTimetableHasTheSameTenPeriodsInTodayViewAndReminders() {
        assertEquals(10, legacy.periods.size)
        assertEquals("08:00", ScheduleCalculator.todaySchedule(legacy, HolidayCalendarDto(), monday).courses.single().sectionStart)
        assertEquals(monday.plusMinutes(45), ClassReminderPlanner.upcoming(legacy, HolidayCalendarDto(), now = monday).single().fireAt)
    }

    @Test fun storedScheduleRoundTripsAndOldJsonGetsDefaults() {
        val moshi = com.squareup.moshi.Moshi.Builder()
            .add(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory()).build()
        val adapter = moshi.adapter(ScheduleExportDto::class.java)
        assertEquals(SectionSchedule.defaults, adapter.fromJson("{}")!!.periods)
        val updated = legacy.copy(sectionTimes = listOf(SectionTimeDto(1, "09:30", "10:15")))
        assertEquals(updated, adapter.fromJson(adapter.toJson(updated)))
    }

    @Test fun latePeriodAppearsInTodayWidgetAndReminders() {
        val rows = legacy.periods + SectionTimeDto(11, "21:05", "21:50")
        val updated = legacy.copy(sectionTimes = rows, events = listOf(legacy.events.first().copy(sections = listOf(11))))
        val today = ScheduleCalculator.todaySchedule(updated, HolidayCalendarDto(), monday)
        val slots = TodayCourseGrouper.groupForDisplay(today.courses, WidgetSectionMode.ALL, monday, today.periods)
            .flatMap { it.slots }.filter { it.course != null }
        assertEquals("21:05", slots.single().slotStart)
        assertEquals("21:50", slots.single().slotEnd)
        assertEquals(monday.withHour(20).withMinute(50),
            ClassReminderPlanner.upcoming(updated, HolidayCalendarDto(), now = monday).single().fireAt)
    }

    @Test fun rejectsOccupiedRemovedRowsAndConflictsButAcceptsBackToBackPeriods() {
        val first = SectionTimeDto(1, "09:10", "09:55")
        assertNotNull(SectionSchedule.validate(listOf(first), 2))
        assertNotNull(SectionSchedule.validate(listOf(first.copy(end = first.start)), 1))
        assertNotNull(SectionSchedule.validate(listOf(first, SectionTimeDto(2, "09:54", "10:10")), 1))
        assertNull(SectionSchedule.validate(listOf(first, SectionTimeDto(2, "09:55", "10:10")), 2))
    }
}
