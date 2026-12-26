package ren.hieu.sensenapp.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ren.hieu.sensenapp.domain.Appearance
import ren.hieu.sensenapp.domain.AppearancePreset
import ren.hieu.sensenapp.domain.CardStyle
import ren.hieu.sensenapp.domain.ThemeMode
import ren.hieu.sensenapp.ui.curriculum.CourseTile
import ren.hieu.sensenapp.ui.theme.AppearanceColors
import ren.hieu.sensenapp.ui.theme.LocalAppearanceColors
import ren.hieu.sensenapp.ui.theme.SenSenSchoolTheme

private val appearanceSaver = listSaver<Appearance, String>(
    save = { listOf(it.preset.id, it.cardStyle.id, it.mode.id, it.image, it.displayOptions()) },
    restore = { Appearance.fromIds(it[0], it[1], it[2]).restoreOptions(it.getOrNull(3), it.getOrNull(4)) },
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppearanceSheet(
    current: Appearance,
    onSelect: (Appearance) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by rememberSaveable(current, stateSaver = appearanceSaver) { mutableStateOf(current) }
    // 只让面板预览草稿。返回、下滑或点击遮罩均不会写入本地设置。
    SenSenSchoolTheme(draft) {
        val colors = LocalAppearanceColors.current
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.grouped,
            contentColor = colors.primary,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Action("取消", onDismiss)
                Text(
                    "外观自定义",
                    modifier = Modifier.weight(1f),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Action("应用") { onSelect(draft) }
            }
            AppearanceOptions(draft) { draft = it }
        }
    }
}

@Composable
private fun Action(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = LocalAppearanceColors.current.accent, fontSize = 16.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun AppearanceOptions(draft: Appearance, onChange: (Appearance) -> Unit) {
    val colors = LocalAppearanceColors.current
    // 常规竖屏将示例留在顶部，小屏、横屏或大字号时让示例一起滚动。
    val windowHeight = LocalWindowInfo.current.containerSize.height
    val pinPreview = with(LocalDensity.current) { windowHeight.toDp() >= 600.dp && fontScale <= 1.3f }
    if (pinPreview) {
        Box(Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) { TimetablePreview() }
    }
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 8.dp),
    ) {
        if (!pinPreview) TimetablePreview()
        SectionTitle("主题配色")
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppearancePreset.entries.chunked(3).forEach { group ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    group.forEach { preset ->
                        PaletteOption(preset, draft.preset == preset, Modifier.weight(1f)) {
                            onChange(draft.choose(preset))
                        }
                    }
                    repeat(3 - group.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        SectionTitle("课程卡片")
        Segments(CardStyle.entries, draft.cardStyle, { it.label }) { onChange(draft.copy(cardStyle = it)) }
        SectionTitle("明暗模式")
        Segments(ThemeMode.entries, draft.mode, { it.label }) { onChange(draft.copy(mode = it)) }
        SectionTitle("课表显示")
        DisplayOptions(draft, onChange)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "主题配色同步到桌面小组件",
                modifier = Modifier.weight(1f),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = colors.secondary,
            )
            Action("恢复默认") { onChange(Appearance()) }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = LocalAppearanceColors.current.secondary,
        modifier = Modifier.padding(start = 3.dp, top = 15.dp, bottom = 6.dp),
    )
}

private val samples = listOf(
    "高等数学" to "A101", "大学英语" to "B202", "线性代数" to "A305",
    "数据结构" to "C401", "体育" to "操场",
)

@Composable
private fun TimetablePreview() {
    val colors = LocalAppearanceColors.current
    val shape = RoundedCornerShape(14.dp)
    Box(Modifier.fillMaxWidth().clip(shape)) {
        ScheduleBackdrop(Modifier.matchParentSize())
        Row(
            modifier = Modifier.fillMaxWidth()
                .clearAndSetSemantics { contentDescription = "课表预览" }
                .clip(shape).border(1.dp, colors.grid, shape)
                .padding(bottom = 6.dp),
        ) {
            samples.forEachIndexed { index, (name, room) ->
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "周" + "一二三四五"[index],
                        textAlign = TextAlign.Center,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (index == 1) colors.accent else colors.primary,
                        modifier = Modifier.fillMaxWidth().background(colors.header).padding(vertical = 5.dp),
                    )
                    CourseTile(
                        title = name,
                        room = listOfNotNull(room.takeIf { colors.appearance.room }, "林老师".takeIf { colors.appearance.teacher }, "1–2节".takeIf { colors.appearance.period }).joinToString(" "),
                        colorIndex = index,
                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 3.dp)
                            .fillMaxWidth().height(70.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PaletteOption(preset: AppearancePreset, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = LocalAppearanceColors.current
    val swatches = remember(preset) { AppearanceColors(Appearance(preset), systemDark = false) }
    val shape = RoundedCornerShape(14.dp)
    val fill = if (selected) colors.highlight else colors.surface
    Box(
        modifier = modifier
            .clip(shape)
            .background(fill)
            .then(if (selected) Modifier.border(1.5.dp, colors.accent, shape) else Modifier)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy((-5).dp)) {
                repeat(3) { index ->
                    Box(
                        Modifier.size(23.dp)
                            .background(swatches.course(index).fill, CircleShape)
                            .border(1.5.dp, fill, CircleShape),
                    )
                }
            }
            Text(
                preset.label,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = colors.primary,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun <T> Segments(items: List<T>, current: T, label: (T) -> String, onClick: (T) -> Unit) {
    val colors = LocalAppearanceColors.current
    Row(
        Modifier.fillMaxWidth().selectableGroup().background(colors.surface, RoundedCornerShape(14.dp))
            .padding(3.dp),
    ) {
        items.forEach { item ->
            val selected = item == current
            Box(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(11.dp))
                    .background(if (selected) colors.accent else colors.surface)
                    .selectable(selected, role = Role.RadioButton) { onClick(item) }
                    .heightIn(min = 48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label(item),
                    color = if (selected) colors.onAccent else colors.primary,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

@Preview(widthDp = 360, showBackground = true)
@Composable
private fun AppearancePreview() {
    val example = Appearance(AppearancePreset.Pine, CardStyle.Soft, ThemeMode.Light)
    SenSenSchoolTheme(example) {
        Column(Modifier.background(LocalAppearanceColors.current.grouped)) {
            AppearanceOptions(example) {}
        }
    }
}
