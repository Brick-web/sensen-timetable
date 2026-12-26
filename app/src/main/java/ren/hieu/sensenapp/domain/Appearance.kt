package ren.hieu.sensenapp.domain

enum class AppearancePreset(val id: String, val label: String) {
    Classic("classic", "森森经典"),
    Sky("sky", "晴空蓝"),
    Pine("pine", "松林绿"),
    Iris("iris", "鸢尾紫"),
    Sakura("sakura", "樱花粉"),
    Amber("amber", "琥珀橙"),
    Glass("glass", "液态玻璃"),
    Paper("paper", "极简白纸"),
    Morandi("morandi", "莫兰迪"),
    Gold("gold", "黑金质感"),
    Candy("candy", "糖果多巴胺"),
    Diary("diary", "手账日记"),
    Stars("stars", "星空夜幕"),
}

enum class CardStyle(val id: String, val label: String) {
    Solid("classic", "实色"),
    Soft("soft", "柔彩"),
    Outline("minimal", "描边"),
}

enum class ThemeMode(val id: String, val label: String) {
    System("system", "跟随系统"),
    Light("light", "浅色"),
    Dark("dark", "深色"),
    ;

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        System -> systemDark
        Light -> false
        Dark -> true
    }
}

data class Appearance(
    val preset: AppearancePreset = AppearancePreset.Classic,
    val cardStyle: CardStyle = CardStyle.Solid,
    val mode: ThemeMode = ThemeMode.System,
    val image: String = "",
    val blur: Int = 0,
    val opacity: Int = 100,
    val radius: Int = 6,
    val font: Int = 12,
    val grid: Boolean = true,
    val hideWeekend: Boolean = false,
    val hideEmpty: Boolean = false,
    val hideNight: Boolean = false,
    val teacher: Boolean = false,
    val room: Boolean = true,
    val period: Boolean = false,
) {
    fun choose(next: AppearancePreset): Appearance {
        val base = copy(preset = next, opacity = 100, radius = 6, blur = 0)
        return when (next) {
            AppearancePreset.Glass -> base.copy(opacity = 74, blur = 16, radius = 14, cardStyle = CardStyle.Soft)
            AppearancePreset.Paper -> base.copy(radius = 3, cardStyle = CardStyle.Outline, mode = ThemeMode.Light)
            AppearancePreset.Morandi -> base.copy(cardStyle = CardStyle.Soft, radius = 9)
            AppearancePreset.Gold -> base.copy(mode = ThemeMode.Dark, cardStyle = CardStyle.Outline)
            AppearancePreset.Candy -> base.copy(radius = 18, cardStyle = CardStyle.Solid)
            AppearancePreset.Diary -> base.copy(mode = ThemeMode.Light, cardStyle = CardStyle.Soft, radius = 4)
            AppearancePreset.Stars -> base.copy(mode = ThemeMode.Dark, cardStyle = CardStyle.Soft, radius = 12)
            else -> base
        }
    }

    fun displayOptions() = listOf(blur, opacity, radius, font, grid, hideWeekend, hideEmpty, hideNight,
        teacher, room, period).joinToString(",")

    fun restoreOptions(path: String?, encoded: String?): Appearance {
        val parts = encoded.orEmpty().split(',')
        fun number(i: Int, fallback: Int, range: IntRange) =
            parts.getOrNull(i)?.toIntOrNull()?.coerceIn(range) ?: fallback
        fun flag(i: Int, fallback: Boolean = false) = parts.getOrNull(i)?.toBooleanStrictOrNull() ?: fallback
        return copy(image = path.orEmpty(), blur = number(0, 0, 0..30), opacity = number(1, 100, 30..100),
            radius = number(2, 6, 0..22), font = number(3, 12, 9..20), grid = flag(4, true),
            hideWeekend = flag(5), hideEmpty = flag(6), hideNight = flag(7),
            teacher = flag(8), room = flag(9, true), period = flag(10))
    }

    companion object {
        // 按稳定 ID 存储，兼容旧版的 classic / minimal 卡片设置。
        fun fromIds(preset: String?, card: String?, mode: String?) = Appearance(
            AppearancePreset.entries.firstOrNull { it.id == preset } ?: AppearancePreset.Classic,
            CardStyle.entries.firstOrNull { it.id == card } ?: CardStyle.Solid,
            ThemeMode.entries.firstOrNull { it.id == mode } ?: ThemeMode.System,
        )
    }
}

fun Appearance.visibleDays(columns: Map<Int, List<GridCourse>>): List<Int> {
    val days = (1..if (hideWeekend) 5 else 7).toList()
    return if (hideEmpty) days.filter { !columns[it].isNullOrEmpty() }.ifEmpty { days } else days
}

fun Appearance.visiblePeriods(starts: List<String>, courses: List<GridCourse>): Int {
    if (!hideNight) return starts.size
    val day = starts.indexOfLast { it < "18:00" } + 1
    return maxOf(day, courses.maxOfOrNull { it.endPeriod } ?: 0, 1).coerceAtMost(starts.size)
}

fun Appearance.detail(course: GridCourse) = listOfNotNull(
    course.room.takeIf { room && it.isNotBlank() },
    course.teacher.takeIf { teacher && it.isNotBlank() },
    (if (course.span == 1) "第${course.startPeriod}节" else "${course.startPeriod}–${course.endPeriod}节").takeIf { period },
).joinToString(" ")
