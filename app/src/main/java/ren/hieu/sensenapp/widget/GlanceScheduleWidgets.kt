package ren.hieu.sensenapp.widget

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import ren.hieu.sensenapp.MainActivity
import ren.hieu.sensenapp.data.model.DayCourseItem
import ren.hieu.sensenapp.data.model.TodaySchedule
import ren.hieu.sensenapp.domain.CourseTimeState
import ren.hieu.sensenapp.domain.GridCourse
import ren.hieu.sensenapp.domain.TodayCourseGrouper
import ren.hieu.sensenapp.domain.TodayCourseSection
import ren.hieu.sensenapp.domain.WidgetCourseSlot
import ren.hieu.sensenapp.domain.WidgetSectionMode
import java.time.LocalDateTime

// RemoteViews 限制：每个 Row / Column 最多渲染 10 个直接子项，超出部分会被静默丢弃。


@Composable
fun GlancePeriodScheduleContent(
    today: TodaySchedule?,
    presentation: WidgetPresentation = WidgetPresentation(null, null),
) {
    GlanceDayScheduleContent(today, WidgetSectionMode.CURRENT_PERIOD, presentation)
}

@Composable
fun GlanceFullDayScheduleContent(
    today: TodaySchedule?,
    presentation: WidgetPresentation = WidgetPresentation(null, null),
) {
    GlanceDayScheduleContent(today, WidgetSectionMode.ALL, presentation)
}

@Composable
private fun widgetBounds(): WidgetBounds {
    val size = LocalSize.current
    val resources = LocalContext.current.resources
    return WidgetBounds(
        width = if (size.isSpecified) size.width.value else 0f,
        height = if (size.isSpecified) size.height.value else 0f,
        fontScale = resources.configuration.fontScale,
        density = resources.displayMetrics.density,
    )
}

@Composable
private fun GlanceDayScheduleContent(
    today: TodaySchedule?,
    mode: WidgetSectionMode,
    presentation: WidgetPresentation,
) {
    val now = LocalDateTime.now(TodayCourseGrouper.zone)
    val emptyHint = presentation.noClassHintOverride?.takeIf { it.isNotBlank() }
        ?: TodayCourseGrouper.emptySectionHint(mode)
    val sections = today?.let { TodayCourseGrouper.groupForDisplay(it.courses, mode, now, it.periods) }.orEmpty()
    val layout = widgetBounds().dayLayout(
        sectionRows = sections.map { it.slots.size },
        banner = !presentation.bannerText.isNullOrBlank(),
    )
    GlanceWidgetShell(presentation.bannerText, layout.frame) {
        if (today == null) {
            UnboundHint(layout.courseSp)
            return@GlanceWidgetShell
        }
        val date = if (layout.shortDate) today.dateLabel.substringBefore(' ') else today.dateLabel
        if (layout.sideBySide) {
            Row(GlanceModifier.fillMaxWidth().defaultWeight()) {
                sections.forEachIndexed { index, section ->
                    if (index > 0) Spacer(GlanceModifier.width(layout.sectionGap.dp))
                    GlanceSection(
                        section, if (index == 0) date else null, emptyHint, now, layout,
                        GlanceModifier.defaultWeight().fillMaxHeight(),
                    )
                }
            }
        } else {
            sections.forEachIndexed { index, section ->
                if (index > 0) Spacer(GlanceModifier.height(layout.sectionGap.dp))
                GlanceSection(
                    section, if (index == 0) date else null, emptyHint, now, layout,
                    GlanceModifier.fillMaxWidth().height(layout.sectionHeight(section.slots.size).dp),
                )
            }
        }
    }
}

@Composable
private fun GlanceSection(
    section: TodayCourseSection,
    date: String?,
    emptyHint: String,
    now: LocalDateTime,
    layout: DayLayout,
    modifier: GlanceModifier,
) {
    val colors = LocalWidgetColors.current
    Column(modifier) {
        if (layout.headerHeight > 0f) {
            Row(
                modifier = GlanceModifier.fillMaxWidth().height(layout.headerHeight.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = section.title.trim(),
                    style = TextStyle(
                        fontSize = layout.titleSp.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    ),
                    maxLines = 1,
                )
                if (!date.isNullOrBlank()) {
                    Text(
                        text = date,
                        modifier = GlanceModifier.defaultWeight(),
                        style = TextStyle(
                            fontSize = (layout.titleSp * 0.82f).sp,
                            color = colors.textSecondary,
                            textAlign = TextAlign.End,
                        ),
                        maxLines = 1,
                    )
                }
            }
            Spacer(GlanceModifier.height(layout.headerGap.dp))
        }
        section.slots.chunked(4).forEachIndexed { index, slots ->
            val gapAfter = if ((index + 1) * 4 < section.slots.size) layout.rowGap else 0f
            val height = layout.rowHeight * slots.size + layout.rowGap * (slots.size - 1) + gapAfter
            Column(GlanceModifier.fillMaxWidth().height(height.dp).padding(bottom = gapAfter.dp)) {
                slots.forEachIndexed { index, slot ->
                    if (index > 0) Spacer(GlanceModifier.height(layout.rowGap.dp))
                    GlanceSlotRow(slot, now, emptyHint, layout, GlanceModifier.defaultWeight())
                }
            }
        }
    }
}

@Composable
private fun GlanceSlotRow(
    slot: WidgetCourseSlot,
    now: LocalDateTime,
    emptyHint: String,
    layout: DayLayout,
    modifier: GlanceModifier,
) {
    val colors = LocalWidgetColors.current
    val course = slot.course
    val state = TodayCourseGrouper.slotTimeState(slot, now)
    val isPast = state == CourseTimeState.PAST
    val isCurrent = course != null && state == CourseTimeState.CURRENT
    val primary = if (isPast) colors.textPast else colors.textPrimary
    val secondary = if (isPast) colors.textPast else colors.textSecondary
    val barColor = when {
        course == null || isPast -> colors.barPast
        isCurrent -> colors.accent
        else -> colors.accentSoft
    }
    val courseStyle = TextStyle(
        fontSize = layout.courseSp.sp,
        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
        color = primary,
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .cornerRadius(8.dp)
            .background(if (isCurrent) colors.rowCurrentBg else colors.bgInner)
            .padding(horizontal = layout.rowInset.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(GlanceModifier.width(layout.timeWidth.dp)) {
            Text(
                text = slot.slotStart,
                style = TextStyle(fontSize = layout.timeSp.sp, fontWeight = FontWeight.Bold, color = primary),
                maxLines = 1,
            )
            if (!layout.compact) {
                Text(
                    text = slot.slotEnd,
                    style = TextStyle(fontSize = layout.detailSp.sp, color = secondary),
                    maxLines = 1,
                )
            }
        }
        Box(
            modifier = GlanceModifier.width(layout.barWidth.dp)
                .height(layout.barHeight.dp)
                .cornerRadius((layout.barWidth / 2).dp)
                .background(barColor),
        ) {}
        Spacer(GlanceModifier.width(layout.textGap.dp))
        if (course == null) {
            Text(
                text = emptyHint,
                style = TextStyle(fontSize = layout.courseSp.sp, color = secondary),
                maxLines = 1,
            )
        } else if (layout.compact) {
            Text(
                text = course.event.name,
                style = courseStyle,
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight(),
            )
            if (layout.inlineMetaWidth > 0f) {
                Text(
                    text = courseMeta(course),
                    style = TextStyle(fontSize = layout.detailSp.sp, color = secondary, textAlign = TextAlign.End),
                    maxLines = 1,
                    modifier = GlanceModifier.width(layout.inlineMetaWidth.dp),
                )
            }
        } else {
            Column(GlanceModifier.defaultWeight()) {
                Text(text = course.event.name, style = courseStyle, maxLines = layout.titleLines)
                Text(
                    text = courseMeta(course),
                    style = TextStyle(fontSize = layout.detailSp.sp, color = secondary),
                    maxLines = 1,
                )
            }
        }
    }
}

private fun courseMeta(item: DayCourseItem): String =
    listOf(item.event.location, item.event.teacher)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .joinToString(" · ")
        .ifEmpty { TodayCourseGrouper.periodLabel(item) }

@Composable
fun GlanceWeekScheduleContent(
    data: WeekWidgetData?,
    presentation: WidgetPresentation = WidgetPresentation(null, null),
) {
    val colors = LocalWidgetColors.current
    val periods = (data?.periodCount ?: ren.hieu.sensenapp.domain.SectionSchedule.defaults.size).coerceAtLeast(1)
    val layout = widgetBounds().weekLayout(periods, !presentation.bannerText.isNullOrBlank())
    GlanceWidgetShell(presentation.bannerText, layout.frame) {
        if (data == null) {
            UnboundHint(layout.titleSp)
            return@GlanceWidgetShell
        }
        Row(
            modifier = GlanceModifier.fillMaxWidth().height(layout.titleHeight.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "第 ${data.weekNum} 周",
                maxLines = 1,
                style = TextStyle(fontSize = layout.titleSp.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary),
            )
            if (data.weekRangeText.isNotBlank()) {
                Text(
                    text = data.weekRangeText,
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1,
                    style = TextStyle(
                        fontSize = layout.rangeSp.sp,
                        textAlign = TextAlign.End,
                        color = colors.textSecondary,
                    ),
                )
            }
        }
        Spacer(GlanceModifier.height(layout.headerGap.dp))
        GlanceWeekHeader(data, layout)
        Spacer(GlanceModifier.height(layout.headerGap.dp))
        GlanceWeekGrid(data, layout)
    }
}

@Composable
private fun GlanceWeekHeader(data: WeekWidgetData, layout: WeekLayout) {
    val colors = LocalWidgetColors.current
    val labels = listOf("一", "二", "三", "四", "五", "六", "日")
    Row(
        modifier = GlanceModifier.fillMaxWidth().height(layout.headerHeight.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(GlanceModifier.width(layout.periodWidth.dp))
        (1..7).forEach { day ->
            val isToday = day == data.todayWeekday
            Column(
                modifier = GlanceModifier.defaultWeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = labels[day - 1],
                    style = TextStyle(
                        fontSize = layout.daySp.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isToday) colors.accent else colors.textSecondary,
                    ),
                )
                Box(
                    modifier = GlanceModifier
                        .size(layout.dateSize.dp)
                        .cornerRadius((layout.dateSize / 2).dp)
                        .background(if (isToday) colors.accent else colors.bgInner),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = data.weekDates.getOrNull(day - 1)?.day?.toString() ?: "",
                        maxLines = 1,
                        style = TextStyle(
                            fontSize = layout.dateSp.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isToday) colors.chipText else colors.textPrimary,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun GlanceWeekGrid(data: WeekWidgetData, layout: WeekLayout) {
    val periods = layout.periods
    val colors = LocalWidgetColors.current
    Row(modifier = GlanceModifier.fillMaxWidth().height(layout.gridHeight.dp)) {
        Column(modifier = GlanceModifier.width(layout.periodWidth.dp).fillMaxHeight()) {
            (1..periods).chunked(8).forEach { chunk ->
                Column {
                    chunk.forEach { period ->
                        Box(
                            modifier = GlanceModifier.fillMaxWidth().height(layout.spanHeight(period, 1).dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "$period",
                                maxLines = 1,
                                style = TextStyle(fontSize = layout.periodSp.sp, color = colors.textSecondary),
                            )
                        }
                    }
                }
            }
        }
        (1..7).forEach { day ->
            val isToday = day == data.todayWeekday
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .fillMaxHeight()
                    .cornerRadius(6.dp)
                    .background(if (isToday) colors.todayBgSoft else colors.bgInner)
                    .padding(horizontal = layout.cellGap.dp),
            ) {
                val courses = data.columnCourses.getOrNull(day - 1).orEmpty().sortedBy { it.startPeriod }
                // Each course may add a gap and a chip. Keep each RemoteViews column below ten children.
                var nextPeriod = 1
                val cells = courses.mapNotNull { course ->
                    if (course.startPeriod < nextPeriod || course.startPeriod > periods) return@mapNotNull null
                    val gapStart = nextPeriod
                    nextPeriod = course.endPeriod.coerceAtMost(periods) + 1
                    gapStart to course
                }
                cells.chunked(4).forEach { chunk ->
                    Column {
                        chunk.forEach { (cursor, course) ->
                            val start = course.startPeriod
                            val end = course.endPeriod.coerceAtMost(periods)
                            if (start > cursor) {
                                Spacer(GlanceModifier.height(layout.spanHeight(cursor, start - cursor).dp))
                            }
                            GlanceWeekCourseChip(course, layout, layout.spanHeight(start, end - start + 1))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlanceWeekCourseChip(course: GridCourse, layout: WeekLayout, height: Float) {
    val colors = LocalWidgetColors.current
    val outline = colors.courseBorder(course.colorIndex, course.customColor)
    val ink = colors.ink(course.colorIndex, course.customColor)
    val chip = layout.chip(height, outlined = outline != null, hasRoom = course.room.isNotBlank())
    Box(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(height.dp)
            .padding(vertical = layout.cellGap.dp),
    ) {
        val frame = if (outline == null) GlanceModifier else
            GlanceModifier.cornerRadius(5.dp).background(outline).padding(1.dp)
        Box(frame.fillMaxSize()) {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(4.dp)
                    .background(colors.fill(course.colorIndex, course.customColor))
                    .padding(horizontal = chip.paddingX.dp, vertical = chip.paddingY.dp),
            ) {
                Text(
                    text = course.title,
                    style = TextStyle(fontSize = chip.courseSp.sp, fontWeight = FontWeight.Medium, color = ink),
                    maxLines = chip.titleLines,
                )
                if (chip.roomLines > 0) {
                    Text(
                        text = course.room,
                        style = TextStyle(fontSize = chip.roomSp.sp, color = ink),
                        maxLines = chip.roomLines,
                    )
                }
            }
        }
    }
}

@Composable
private fun UnboundHint(sizeSp: Float) {
    Text(
        text = "未绑定课表，点击打开森森课表",
        style = TextStyle(fontSize = sizeSp.sp, color = LocalWidgetColors.current.textSecondary),
    )
}

@Composable
private fun GlanceWidgetShell(
    bannerText: String?,
    frame: WidgetFrame,
    content: @Composable ColumnScope.() -> Unit,
) {
    val context = LocalContext.current
    val openApp = actionStartActivity(
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
    )
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(20.dp)
            .background(LocalWidgetColors.current.bgInner)
            .padding(horizontal = frame.paddingX.dp, vertical = frame.paddingY.dp)
            .clickable(openApp),
    ) {
        val banner = bannerText?.trim()
        if (!banner.isNullOrEmpty() && frame.bannerLines > 0) {
            GlanceCloudBanner(banner, frame)
            Spacer(GlanceModifier.height(frame.bannerGap.dp))
        }
        content()
    }
}

@Composable
private fun GlanceCloudBanner(text: String, frame: WidgetFrame) {
    val colors = LocalWidgetColors.current
    Box(
        modifier = GlanceModifier
            .fillMaxWidth()
            .cornerRadius(8.dp)
            .background(colors.bannerBg)
            .height(frame.bannerHeight.dp)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = text,
            style = TextStyle(fontSize = frame.bannerSp.sp, color = colors.bannerText, fontWeight = FontWeight.Medium),
            maxLines = frame.bannerLines,
        )
    }
}