package ren.hieu.sensenapp.widget

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min

/**
 * 使用桌面为每个实例分配的 dp 尺寸。布局按实际文字占用的高度预留空间，
 * 交给 Glance 时仍使用 sp，避免将系统字体缩放重复应用到字号上。
 */
internal class WidgetBounds(width: Float, height: Float, fontScale: Float, density: Float) {
    val width = width.takeIf { it.isFinite() && it > 0f } ?: 250f
    val height = height.takeIf { it.isFinite() && it > 0f } ?: 0f
    val fontScale = fontScale.takeIf { it.isFinite() && it > 0f }?.coerceAtLeast(1f) ?: 1f
    val density = density.takeIf { it.isFinite() && it > 0f } ?: 1f
}

// TextView 默认包含上下字体留白，中文和数字混排时也要预留。
private const val LINE = 1.4f

internal data class WidgetFrame(
    val paddingX: Float,
    val paddingY: Float,
    val bannerSp: Float,
    val bannerLines: Int,
    val bannerHeight: Float,
    val bannerGap: Float,
) {
    val reservedHeight get() = paddingY * 2 + bannerHeight + bannerGap
}

private fun WidgetBounds.frame(
    paddingX: Float,
    paddingY: Float,
    banner: Boolean,
    sizeSp: Float,
    budget: Float,
): WidgetFrame {
    val gap = (sizeSp / 3).coerceIn(2f, 6f)
    val line = ceil(sizeSp * fontScale * LINE)
    val count = when {
        !banner -> 0
        budget >= line * 2 + gap + 6 -> 2
        budget >= line + gap + 2 -> 1
        else -> 0
    }
    val height = when (count) {
        2 -> line * 2 + 6
        1 -> line + 2
        else -> 0f
    }
    return WidgetFrame(paddingX, paddingY, sizeSp, count, height, if (count == 0) 0f else gap)
}

internal data class DayLayout(
    val frame: WidgetFrame,
    val sideBySide: Boolean,
    val sectionGap: Float,
    val headerHeight: Float,
    val headerGap: Float,
    val rowHeight: Float,
    val rowGap: Float,
    val titleSp: Float,
    val courseSp: Float,
    val detailSp: Float,
    val timeSp: Float,
    val timeWidth: Float,
    val rowInset: Float,
    val barWidth: Float,
    val barHeight: Float,
    val textGap: Float,
    val inlineMetaWidth: Float,
    val compact: Boolean,
    val shortDate: Boolean,
    val titleLines: Int,
) {
    fun sectionHeight(count: Int) = headerHeight + headerGap + rowHeight * count +
        rowGap * (count - 1).coerceAtLeast(0)
}

/** 宽屏可按时段分栏，竖排时根据各时段实际行数分配空间。 */
internal fun WidgetBounds.dayLayout(
    sectionRows: List<Int>,
    banner: Boolean,
): DayLayout {
    val groups = sectionRows.size.coerceAtLeast(1)
    val slots = sectionRows.maxOrNull()?.coerceAtLeast(1) ?: 1
    val h = height.takeIf { it > 0f } ?: (68f * groups)
    val split = groups > 1 && width >= 270f * groups && h <= width * 0.58f
    val stacked = if (split) 1 else groups
    val rows = if (split) slots else sectionRows.sum().coerceAtLeast(groups)
    val sectionH = h / stacked
    val gap = min(floor(sectionH / 42f).coerceIn(1f, 5f), floor(h / rows / 12f))
    val sectionGap = if (split) (width / 38f).coerceIn(12f, 24f) else gap * 2
    val insetX = (width / 32f).coerceIn(5f, 24f)
    val insetY = floor(sectionH / 20f).coerceIn(1f, 10f)
    val sectionW = if (split) (width - insetX * 2 - sectionGap * (groups - 1)) / groups else width - insetX * 2
    val target = (8f + width / 74f + h / (67f * groups)).coerceIn(12f, 24f)
    val preferred = min(target * fontScale, sectionW / 11f).coerceAtLeast(8f)
    val gaps = (stacked - 1) * sectionGap + (rows - stacked) * gap
    val available = h - 2 * insetY - gaps
    val spare = available - rows * min(11f * fontScale, preferred) * LINE
    val frame = frame(insetX, insetY, banner, min(target * 0.8f, 16f), spare)
    val remaining = h - frame.reservedHeight - gaps
    // 宽而扁的组件优先保留课程字号，标题可用的空间不足时让出一行。
    val minCourse = min(preferred, maxOf(11f, preferred * 0.85f))
    val headerBudget = (remaining - rows * minCourse * LINE) / stacked - gap
    val header = if (headerBudget >= 15f) {
        min(ceil((preferred + 1) * LINE), floor(headerBudget))
    } else 0f
    val headerGap = if (header > 0f) gap else 0f
    val row = ((remaining - (header + headerGap) * stacked) / rows).coerceAtLeast(1f)
    val compact = row < preferred * LINE * 1.85f
    val course = min(preferred, row / LINE).coerceAtLeast(1f)
    val detail = course * 0.81f
    val time = course * 0.86f
    val timeWidth = ceil(time * 3.2f)
    val rowInset = (sectionW / 80f).coerceIn(2f, 8f)
    val bar = (course / 4f).coerceIn(2f, 5f)
    val textGap = (course * 0.48f).coerceIn(3f, 11f)
    val textWidth = sectionW - 2 * rowInset - timeWidth - bar - textGap
    val title = if (header > 0f) min(preferred + 1f, header / LINE) else course
    return DayLayout(
        frame = frame,
        sideBySide = split,
        sectionGap = sectionGap,
        headerHeight = header,
        headerGap = headerGap,
        rowHeight = row,
        rowGap = gap,
        titleSp = title / fontScale,
        courseSp = course / fontScale,
        detailSp = detail / fontScale,
        timeSp = time / fontScale,
        timeWidth = timeWidth,
        rowInset = rowInset,
        barWidth = bar,
        barHeight = min(row * 0.78f, course * 2.25f),
        textGap = textGap,
        inlineMetaWidth = if (textWidth >= 7f * course) textWidth * 0.37f else 0f,
        compact = compact,
        shortDate = sectionW < title * 13f,
        titleLines = if (row >= course * LINE * 2.85f) 2 else 1,
    )
}

internal data class WeekLayout(
    val frame: WidgetFrame,
    val periods: Int,
    val titleSp: Float,
    val rangeSp: Float,
    val titleHeight: Float,
    val daySp: Float,
    val dateSp: Float,
    val dateSize: Float,
    val headerHeight: Float,
    val headerGap: Float,
    val periodWidth: Float,
    val periodSp: Float,
    val gridHeight: Float,
    val cellGap: Float,
    val courseSp: Float,
    private val columnWidth: Float,
    private val fontScale: Float,
    private val density: Float,
) {
    // 先对齐节次边界再取差，避免十行分别取整后，末节和跨节卡片错位或被裁掉。
    fun spanHeight(start: Int, span: Int): Float {
        fun boundary(offset: Int) = floor(gridHeight * density * offset / periods)
        return (boundary(start - 1 + span) - boundary(start - 1)) / density
    }

    fun chip(height: Float, outlined: Boolean, hasRoom: Boolean): WeekChip {
        val edge = if (outlined) 1f else 0f
        val inset = (columnWidth / 22f).coerceIn(1f, 4f)
        val vertical = min(inset, (height - courseSp * fontScale * LINE) / 2 - cellGap - edge)
            .coerceAtLeast(0f)
        val space = (height - 2 * (cellGap + edge + vertical)).coerceAtLeast(1f)
        val textWidth = columnWidth - 2 * (cellGap + edge + inset)
        val font = minOf(courseSp * fontScale, space / LINE, textWidth / 2.1f).coerceAtLeast(1f)
        val room = font * 0.86f
        val lines = floor(space / (font * LINE)).toInt().coerceIn(1, 6)
        val showRoom = hasRoom && (space >= (2 * font + room) * LINE ||
            (space >= (font + room) * LINE && textWidth >= font * 4.15f))
        val titleLines = if (showRoom) floor((space / LINE - room) / font).toInt().coerceIn(1, 3) else lines
        val roomLines = if (showRoom) floor((space / LINE - titleLines * font) / room).toInt().coerceIn(1, 2) else 0
        return WeekChip(font / fontScale, room / fontScale, titleLines, roomLines, inset, vertical)
    }
}

internal data class WeekChip(
    val courseSp: Float,
    val roomSp: Float,
    val titleLines: Int,
    val roomLines: Int,
    val paddingX: Float,
    val paddingY: Float,
)

internal fun WidgetBounds.weekLayout(periods: Int, banner: Boolean): WeekLayout {
    val h = height.takeIf { it > 0f } ?: 280f
    val scale = (0.35f + width / 720f + h / 1600f).coerceIn(0.84f, 1.95f)
    // 矮而宽的组件先为每节课保留高度，避免横向拉宽后表头反而挤小课程。
    val headerLimit = h / maxOf(212f, 64f + periods * 17f)
    val type = minOf(scale * fontScale, width / 235f, headerLimit, 2.5f).coerceAtLeast(0.65f)
    val titleHeight = ceil(15 * type * LINE)
    val dateSize = ceil(18 * type)
    val headerHeight = ceil(10 * type * LINE) + dateSize
    val gap = floor(4 * type)
    val insetY = (h / 52f).coerceIn(3f, 14f)
    val insetX = (width / 37f).coerceIn(5f, 23f)
    val fixed = 2 * insetY + titleHeight + headerHeight + 2 * gap
    val frame = frame(insetX, insetY, banner, 11 * type / fontScale, h - fixed - periods * 16f)
    val grid = (h - fixed - frame.bannerHeight - frame.bannerGap).coerceAtLeast(1f)
    val periodWidth = ceil(15 * type)
    val columnWidth = (width - 2 * insetX - periodWidth) / 7f
    val course = minOf(10 * scale * fontScale, columnWidth / 3.05f, grid / periods / 1.6f)
        .coerceIn(1f, 24f)
    return WeekLayout(
        frame = frame,
        periods = periods,
        titleSp = 15 * type / fontScale,
        rangeSp = 12 * type / fontScale,
        titleHeight = titleHeight,
        daySp = 10 * type / fontScale,
        dateSp = 11 * type / fontScale,
        dateSize = dateSize,
        headerHeight = headerHeight,
        headerGap = gap,
        periodWidth = periodWidth,
        periodSp = min(9 * type, grid / periods / LINE) / fontScale,
        gridHeight = grid,
        cellGap = min(type.coerceIn(1f, 2f), grid / periods / 15f),
        courseSp = course / fontScale,
        columnWidth = columnWidth,
        fontScale = fontScale,
        density = density,
    )
}
