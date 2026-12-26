package ren.hieu.sensenapp.ui.curriculum

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

@Composable
internal fun CourseExtras(note: String, color: Int?, onNote: (String) -> Unit, onColor: (Int?) -> Unit) {
    OutlinedTextField(note, { onNote(it.take(1000)) }, Modifier.fillMaxWidth(),
        label = { Text("课程备注") }, placeholder = { Text("作业、考试安排、要带的物品…") },
        minLines = 2, maxLines = 6)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("课程颜色", Modifier.weight(1f))
        TextButton({ onColor(null) }) { Text(if (color == null) "跟随主题 ✓" else "跟随主题") }
    }
    listOf(0x2666CF,0x007A75,0x658439,0x993CCD,0xAC3472,0xE84946,
        0x36475D,0x488BA4,0x995F41,0xD08C29,0x5F52BF,0xAC7684).chunked(6).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            row.forEach { rgb ->
                Box(Modifier.size(44.dp).clickable { onColor(rgb) }
                    .semantics { contentDescription = "颜色 #" + rgb.toString(16).padStart(6,'0'); selected = color == rgb }
                    .padding(5.dp).background(Color(rgb or 0xFF000000.toInt()), CircleShape),
                    contentAlignment = Alignment.Center) {
                    if (color == rgb) Text("✓", color = Color.White)
                }
            }
        }
    }
}
