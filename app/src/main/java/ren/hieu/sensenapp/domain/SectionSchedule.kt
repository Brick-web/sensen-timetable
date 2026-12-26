package ren.hieu.sensenapp.domain

import ren.hieu.sensenapp.data.model.SectionTimeDto
import java.time.LocalTime

object SectionSchedule {
    const val MAX_COUNT = 24

    val defaults = listOf(
        SectionTimeDto(1, "08:00", "08:45"),
        SectionTimeDto(2, "08:55", "09:40"),
        SectionTimeDto(3, "10:00", "10:45"),
        SectionTimeDto(4, "10:55", "11:40"),
        SectionTimeDto(5, "14:00", "14:45"),
        SectionTimeDto(6, "14:55", "15:40"),
        SectionTimeDto(7, "16:00", "16:45"),
        SectionTimeDto(8, "16:55", "17:40"),
        SectionTimeDto(9, "19:00", "19:45"),
        SectionTimeDto(10, "19:55", "20:40"),
    )

    fun validate(rows: List<SectionTimeDto>, lastUsed: Int): String? {
        if (rows.size !in 1..MAX_COUNT) return "每天可设置 1 至 ${MAX_COUNT} 节"
        if (rows.size < lastUsed) return "已有课程使用第 ${lastUsed} 节，请先调整该课程"
        var previousEnd: LocalTime? = null
        rows.forEachIndexed { i, row ->
            val start = runCatching { LocalTime.parse(row.start) }.getOrNull()
            val end = runCatching { LocalTime.parse(row.end) }.getOrNull()
            if (row.index != i + 1 || row.start.length != 5 || row.end.length != 5 || start == null || end == null)
                return "请设置第 ${i + 1} 节的上课和下课时间"
            if (start >= end) return "第 ${i + 1} 节下课时间须晚于上课时间"
            if (previousEnd?.isAfter(start) == true) return "第 ${i + 1} 节与上一节时间重叠"
            previousEnd = end
        }
        return null
    }
}
