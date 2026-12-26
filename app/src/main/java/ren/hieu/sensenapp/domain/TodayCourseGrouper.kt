package ren.hieu.sensenapp.domain

import ren.hieu.sensenapp.data.model.SectionTimeDto
import ren.hieu.sensenapp.data.model.DayCourseItem
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

data class WidgetCourseSlot(
    val course: DayCourseItem?,
    val slotStart: String,
    val slotEnd: String,
)

data class TodayCourseSection(
    val title: String,
    val items: List<DayCourseItem>,
    val slots: List<WidgetCourseSlot> = emptyList(),
)

enum class DayPeriod(val title: String) {
    MORNING("上午课程"),
    AFTERNOON("下午课程"),
    EVENING("晚上课程"),
}

enum class CourseTimeState {
    PAST,
    CURRENT,
    UPCOMING,
}

/** 小组件：全天课表按作息和课程分组；时段课表仅当前时段（含晚上） */
enum class WidgetSectionMode {
    ALL,
    CURRENT_PERIOD,
}

object TodayCourseGrouper {
    val zone: ZoneId = ZoneId.of("Asia/Shanghai")

    fun periodOf(item: DayCourseItem): DayPeriod {
        val hour = item.sectionStart.substringBefore(":").toIntOrNull() ?: 12
        return when {
            hour < 12 -> DayPeriod.MORNING
            hour < 18 -> DayPeriod.AFTERNOON
            else -> DayPeriod.EVENING
        }
    }

    fun currentPeriod(now: LocalTime = LocalTime.now(zone)): DayPeriod {
        return when {
            now.hour < 12 -> DayPeriod.MORNING
            now.hour < 18 -> DayPeriod.AFTERNOON
            else -> DayPeriod.EVENING
        }
    }

    fun timeState(
        item: DayCourseItem,
        now: LocalDateTime = LocalDateTime.now(zone),
    ): CourseTimeState {
        return timeStateForRange(item.sectionStart, item.sectionEnd, now)
    }

    fun slotTimeState(
        slot: WidgetCourseSlot,
        now: LocalDateTime = LocalDateTime.now(zone),
    ): CourseTimeState {
        if (slot.course != null) {
            return timeState(slot.course, now)
        }
        if (slot.slotStart == "—" || slot.slotEnd == "—") {
            return CourseTimeState.UPCOMING
        }
        return timeStateForRange(slot.slotStart, slot.slotEnd, now)
    }

    private fun timeStateForRange(
        startText: String,
        endText: String,
        now: LocalDateTime,
    ): CourseTimeState {
        val start = LocalTime.parse(startText)
        val end = LocalTime.parse(endText)
        val time = now.toLocalTime()
        return when {
            time.isBefore(start) -> CourseTimeState.UPCOMING
            !time.isBefore(end) -> CourseTimeState.PAST
            else -> CourseTimeState.CURRENT
        }
    }

    private fun buildSection(period: DayPeriod, courses: List<DayCourseItem>, times: List<SectionTimeDto>): TodayCourseSection {
        val items = courses.filter { periodOf(it) == period }.sortedBy { it.sectionStart }
        val occupied = courses.flatMap { it.event.sections }.toSet()
        val slots = items.map { WidgetCourseSlot(it, it.sectionStart, it.sectionEnd) }.toMutableList()
        // Keep paired free periods compact, while showing both classes when they occupy adjacent periods.
        times.filter { currentPeriod(LocalTime.parse(it.start)) == period }.chunked(2).forEach { pair ->
            if (pair.none { it.index in occupied }) {
                slots.add(WidgetCourseSlot(null, pair.first().start, pair.last().end))
            }
        }
        if (slots.isEmpty()) slots.add(WidgetCourseSlot(null, "—", "—"))
        return TodayCourseSection(period.title, items, slots.sortedBy { it.slotStart })
    }

    fun groupForDisplay(
        courses: List<DayCourseItem>,
        mode: WidgetSectionMode,
        now: LocalDateTime = LocalDateTime.now(zone),
        times: List<SectionTimeDto> = SectionSchedule.defaults,
    ): List<TodayCourseSection> {
        val periods = if (mode == WidgetSectionMode.CURRENT_PERIOD) listOf(currentPeriod(now.toLocalTime()))
            else DayPeriod.entries.filter { period ->
                courses.any { periodOf(it) == period } ||
                    (period != DayPeriod.EVENING && times.any { currentPeriod(LocalTime.parse(it.start)) == period })
            }.ifEmpty { listOf(currentPeriod(now.toLocalTime())) }
        return periods.map { buildSection(it, courses, times) }
    }

    fun emptySectionHint(mode: WidgetSectionMode): String {
        return when (mode) {
            WidgetSectionMode.ALL -> "无课"
            WidgetSectionMode.CURRENT_PERIOD -> "本时段无课"
        }
    }

    fun periodLabel(item: DayCourseItem): String {
        val start = item.sectionIndex
        val end = item.event.sections.maxOrNull() ?: start
        return if (start == end) "第${start}节" else "第${start}-${end}节"
    }

    fun metaLine(item: DayCourseItem): String {
        val room = item.event.location.ifBlank { "—" }
        val teacher = item.event.teacher.ifBlank { "—" }
        return "${periodLabel(item)} | $room | $teacher"
    }
}
