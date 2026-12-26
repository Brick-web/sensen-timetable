package ren.hieu.sensenapp.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import ren.hieu.sensenapp.domain.Appearance
import ren.hieu.sensenapp.domain.AppearancePreset
import ren.hieu.sensenapp.domain.CardStyle
import ren.hieu.sensenapp.domain.CurriculumPalette

@Immutable
data class CourseColors(val fill: Color, val ink: Color, val border: Color? = null)

private class Palette(val accent: Color, vararg colors: Long) {
    val swatches = colors.map { Color(it) }
}

// 前九门课优先使用不同色相，后九门课使用同组的另一档明度。
private val palettes = mapOf(
    AppearancePreset.Glass to Palette(Color(0xFF225F88), 0xFF549BE1, 0xFF856DDC, 0xFF18A097, 0xFFC672AE, 0xFF3F99B2, 0xFF5B7BCD, 0xFF8164B8, 0xFF52B696, 0xFF429BD9),
    AppearancePreset.Paper to Palette(Color(0xFF37485A), 0xFF687781, 0xFF768475, 0xFF997F79, 0xFF807780, 0xFF696E85, 0xFF618684, 0xFF867D68, 0xFF887290, 0xFF657971),
    AppearancePreset.Morandi to Palette(Color(0xFF645465), 0xFFAF8F91, 0xFF7B948E, 0xFF8391A3, 0xFFA99B86, 0xFF9389A0, 0xFFA97E73, 0xFF9D9C79, 0xFF7C8C9A, 0xFF9B7A85),
    AppearancePreset.Gold to Palette(Color(0xFF815508), 0xFFE8BF67, 0xFFBA9563, 0xFFD39045, 0xFFD7C69C, 0xFFA58445, 0xFFAA8055, 0xFFFFCE83, 0xFFCF9951, 0xFFD8B588),
    AppearancePreset.Candy to Palette(Color(0xFFAE215B), 0xFFFF4581, 0xFF3E78FF, 0xFF00B790, 0xFFFF9029, 0xFFA155FF, 0xFF009ECC, 0xFFFF6051, 0xFF8ABC16, 0xFFED41BD),
    AppearancePreset.Diary to Palette(Color(0xFF76482D), 0xFFB76649, 0xFF67937D, 0xFFC89A50, 0xFF7391B1, 0xFFB67C91, 0xFF6E9373, 0xFFA37F60, 0xFFB79267, 0xFF82729B),
    AppearancePreset.Stars to Palette(Color(0xFF4247A9), 0xFF7189FF, 0xFFBD8EFF, 0xFF4AB5E7, 0xFFF8B965, 0xFF8F83DB, 0xFF598ADF, 0xFF67C9AF, 0xFFB389E4, 0xFF8275E2),
    AppearancePreset.Classic to Palette(
        Color(0xFF2366CF),
        0xFF6D8FA3, 0xFF7A9A88, 0xFFA08F7E, 0xFF8F849E, 0xFF7D9170, 0xFF9A8490,
        0xFF688998, 0xFF8A9680, 0xFF9A8878, 0xFF7B8FA0, 0xFF8E82A0, 0xFF6F9589,
        0xFFA08678, 0xFF8A7D98, 0xFF6F8F9F, 0xFF7F9688, 0xFF9985A0, 0xFF8F9470,
    ),
    AppearancePreset.Sky to Palette(
        Color(0xFF1B62D6),
        0xFF3175DA, 0xFF0396B5, 0xFF6461CD, 0xFF148D83, 0xFF506BA8,
        0xFF9B68BC, 0xFF007DAA, 0xFF468B96, 0xFF4763D3,
    ),
    AppearancePreset.Pine to Palette(
        Color(0xFF08735C),
        0xFF138568, 0xFF749142, 0xFF188699, 0xFFCA8A3B, 0xFF3A8D83,
        0xFF537E61, 0xFF517B98, 0xFF96A055, 0xFF9E7357,
    ),
    AppearancePreset.Iris to Palette(
        Color(0xFF7042C1),
        0xFF8554D5, 0xFF5765C9, 0xFFB65792, 0xFF5C91B2, 0xFFAD74CB,
        0xFF6562A1, 0xFFCE758B, 0xFF796FC4, 0xFF408B97,
    ),
    AppearancePreset.Sakura to Palette(
        Color(0xFFB6356B),
        0xFFD04E81, 0xFFDB7865, 0xFFA36ABB, 0xFFAA5168, 0xFFCC884F,
        0xFF8E76A5, 0xFF46948B, 0xFFBB7190, 0xFF8A6382,
    ),
    AppearancePreset.Amber to Palette(
        Color(0xFFAB5012),
        0xFFD47723, 0xFFCC5C47, 0xFFAD8425, 0xFF498784, 0xFFB66C54,
        0xFF95705A, 0xFF8D8D44, 0xFFAB5870, 0xFF547990,
    ),
)

private fun Color.mix(to: Color, fraction: Float) = Color(
    red + (to.red - red) * fraction,
    green + (to.green - green) * fraction,
    blue + (to.blue - blue) * fraction,
)

// 课程名和地点字号小，白字的实色底需要足够深。
private fun Color.forWhiteText(): Color {
    var result = this
    while (result.luminance() > 0.18f) result = result.mix(Color.Black, 0.05f)
    return result
}

/** 应用、外观预览和 Glance 共用同一套配色逻辑。 */
class AppearanceColors(val appearance: Appearance, systemDark: Boolean) {
    val dark = appearance.mode.isDark(systemDark)
    private val palette = palettes.getValue(appearance.preset)
    private val classic = appearance.preset == AppearancePreset.Classic
    private val tint = palette.accent
    val accent = if (dark && appearance.preset == AppearancePreset.Gold) Color(0xFFF2CA76) else if (dark) tint.mix(Color.White, 0.57f) else tint
    val iconFill = tint
    val onAccent = if (dark) Color(0xFF11141B) else Color.White
    val background = when {
            dark && appearance.preset == AppearancePreset.Gold -> Color(0xFF0D0D0D)
            dark && appearance.preset == AppearancePreset.Stars -> Color(0xFF0B1332)
            !dark && appearance.preset == AppearancePreset.Paper -> Color.White
            !dark && appearance.preset == AppearancePreset.Diary -> Color(0xFFFFF7E5)
            !dark && appearance.preset == AppearancePreset.Morandi -> Color(0xFFF3F0ED)
        dark -> Color(0xFF101217).mix(tint, 0.065f)
        classic -> Color.White
        else -> Color.White.mix(tint, 0.025f)
    }
    val surface = if (dark) background.mix(Color.White, 0.055f) else Color.White
    val grouped = when {
        dark -> background
        classic -> Color(0xFFF2F2F7)
        else -> background.mix(tint, 0.055f)
    }
    val field = if (dark) surface.mix(Color.White, 0.075f) else grouped
    val toolbar = when {
        dark -> surface
        classic -> Color(0xFFF8F9FA)
        else -> background.mix(tint, 0.09f)
    }
    val header = when {
        dark -> background.mix(accent, 0.095f)
        classic -> Color(0xFFFAFAFA)
        else -> background.mix(tint, 0.05f)
    }
    val primary = if (dark) Color(0xFFF1F3F8) else Color(0xFF1F2937)
    val secondary = if (dark) Color(0xFFB9C1CE) else Color(0xFF566173)
    val grid = background.mix(primary, if (dark) 0.105f else 0.085f)
    val separator = surface.mix(primary, 0.19f)
    val muted = surface.mix(primary, 0.48f)
    val pastText = background.mix(primary, if (dark) 0.59f else 0.66f)
    val highlight = background.mix(accent, if (dark) 0.17f else 0.10f)
    val error = if (dark) Color(0xFFFF928C) else Color(0xFFC52B30)
    val makeup = if (dark) Color(0xFFFFC078) else Color(0xFFA54D08)

    private val cards = List(CurriculumPalette.SIZE) { index ->
        val colors = palette.swatches
        val base = colors[index % colors.size]
        val hue = if (index < colors.size) base else base.mix(Color(0xFF17223D), 0.30f)
        styled(hue)
    }

    fun custom(rgb: Int): CourseColors = styled(Color(rgb or 0xFF000000.toInt()))

    private fun styled(hue: Color): CourseColors {
        val ink = if (dark) hue.mix(Color.White, 0.65f) else hue.mix(Color(0xFF0A1123), 0.58f)
        return when (appearance.cardStyle) {
            CardStyle.Solid -> CourseColors(hue.forWhiteText(), Color.White)
            CardStyle.Soft -> CourseColors(background.mix(hue, if (dark) 0.32f else 0.20f), ink)
            CardStyle.Outline -> CourseColors(
                fill = background.mix(hue, 0.055f),
                ink = ink,
                border = if (dark) hue.mix(Color.White, 0.21f) else hue,
            )
        }
    }

    fun course(index: Int): CourseColors = cards[index.mod(cards.size)]
}
