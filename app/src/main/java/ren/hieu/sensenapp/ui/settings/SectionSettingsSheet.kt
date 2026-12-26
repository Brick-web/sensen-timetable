package ren.hieu.sensenapp.ui.settings

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ren.hieu.sensenapp.data.model.SectionTimeDto
import ren.hieu.sensenapp.domain.SectionSchedule
import java.time.LocalTime
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SectionSettingsSheet(
    initial: List<SectionTimeDto>,
    lastUsed: Int,
    onSave: (List<SectionTimeDto>) -> Unit,
    onDismiss: () -> Unit,
) {
    var times by rememberSaveable { mutableStateOf(ArrayList(initial.flatMap { listOf(it.start, it.end) })) }
    var count by rememberSaveable { mutableIntStateOf(initial.size) }
    val rows = List(count) { i -> SectionTimeDto(i + 1, times[i * 2], times[i * 2 + 1]) }
    val error = SectionSchedule.validate(rows, lastUsed)
    val context = LocalContext.current
    fun edit(position: Int) {
        val time = LocalTime.parse(times[position])
        TimePickerDialog(context, { _, hour, minute ->
            times = ArrayList(times).apply {
                this[position] = String.format(Locale.ROOT, "%02d:%02d", hour, minute)
            }
        }, time.hour, time.minute, true).show()
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp)) {
            Text("节次与作息", style = MaterialTheme.typography.titleLarge)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("每天节数", Modifier.weight(1f))
                TextButton(enabled = count > 1, onClick = { count-- }) { Text("减少") }
                Text("${count} 节")
                TextButton(enabled = count < SectionSchedule.MAX_COUNT, onClick = {
                    if (count * 2 == times.size) {
                        val end = LocalTime.parse(times.last())
                        val startMinute = (end.toSecondOfDay() / 60 + 10).coerceAtMost(1438)
                        val start = LocalTime.ofSecondOfDay(startMinute * 60L)
                        val finish = LocalTime.ofSecondOfDay((startMinute + 45).coerceAtMost(1439) * 60L)
                        times = ArrayList(times + listOf(start.toString(), finish.toString()))
                    }
                    count++
                }) { Text("增加") }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("节次", Modifier.weight(1f))
                Text("上课", Modifier.weight(1f))
                Text("下课", Modifier.weight(1f))
            }
            LazyColumn(Modifier.weight(1f, fill = false)) {
                itemsIndexed(rows) { i, row ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("第 ${row.index} 节", Modifier.weight(1f))
                        TextButton(modifier = Modifier.weight(1f), onClick = { edit(i * 2) }) { Text(row.start) }
                        TextButton(modifier = Modifier.weight(1f), onClick = { edit(i * 2 + 1) }) { Text(row.end) }
                    }
                }
            }
            if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
            Button(onClick = { onSave(rows) }, enabled = error == null, modifier = Modifier.fillMaxWidth()) { Text("保存") }
        }
    }
}
