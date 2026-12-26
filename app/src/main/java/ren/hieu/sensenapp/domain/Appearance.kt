package ren.hieu.sensenapp.domain

enum class AppearancePreset(val id: String, val label: String) {
    Classic("classic", "森森经典"),
    Sky("sky", "晴空蓝"),
    Pine("pine", "松林绿"),
    Iris("iris", "鸢尾紫"),
    Sakura("sakura", "樱花粉"),
    Amber("amber", "琥珀橙"),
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
) {
    companion object {
        // 按稳定 ID 存储，兼容旧版的 classic / minimal 卡片设置。
        fun fromIds(preset: String?, card: String?, mode: String?) = Appearance(
            AppearancePreset.entries.firstOrNull { it.id == preset } ?: AppearancePreset.Classic,
            CardStyle.entries.firstOrNull { it.id == card } ?: CardStyle.Solid,
            ThemeMode.entries.firstOrNull { it.id == mode } ?: ThemeMode.System,
        )
    }
}
