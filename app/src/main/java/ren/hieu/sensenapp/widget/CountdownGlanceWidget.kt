package ren.hieu.sensenapp.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.clickable
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.layout.*
import androidx.glance.text.*
import androidx.datastore.preferences.core.Preferences
import ren.hieu.sensenapp.MainActivity
import ren.hieu.sensenapp.data.prefs.SettingsStore
import ren.hieu.sensenapp.domain.Countdown
import ren.hieu.sensenapp.domain.TodayCourseGrouper
import java.time.LocalDate

class CountdownGlanceReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CountdownGlanceWidget()
}

class CountdownGlanceWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val store = SettingsStore(context)
        provideContent {
            currentState<Preferences>()
            val size = LocalSize.current
            val colors = WidgetColors(store.appearance)
            val today = LocalDate.now(TodayCourseGrouper.zone)
            val events = Countdown.upcoming(store.countdowns, today)
            val scale = context.resources.configuration.fontScale.coerceAtLeast(1f)
            val height = size.height.value / scale
            val count = minOf(events.size, (height / 90).toInt().coerceIn(1, 3)).coerceAtLeast(1)
            val font = minOf(size.width.value / 7f / scale, (height - 6) / count / 2.8f, 36f).coerceAtLeast(8f)
            Column(GlanceModifier.fillMaxSize().appWidgetBackground().cornerRadius(20.dp)
                .background(colors.bgInner).padding(horizontal = 8.dp)
                .clickable(actionStartActivity(android.content.Intent(context, MainActivity::class.java).setAction("ren.hieu.sensenapp.COUNTDOWNS"))), horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically) {
                repeat(count) { i ->
                    val event = events.getOrNull(i)
                    Text(event?.name ?: "重要日倒计时", style = TextStyle(fontSize = (font*.7f).sp,
                        color = colors.textPrimary), maxLines = 1)
                    Text(event?.remaining(today) ?: "请在设置中添加", style = TextStyle(
                        fontSize = (if (event == null) font*.72f else font).sp,
                        color = colors.accent, fontWeight = FontWeight.Bold), maxLines = 1)
                }
            }
        }
    }
}
