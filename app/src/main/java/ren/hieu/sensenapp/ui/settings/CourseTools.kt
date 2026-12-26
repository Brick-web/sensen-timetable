package ren.hieu.sensenapp.ui.settings

import android.app.DatePickerDialog
import android.app.NotificationManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.launch
import ren.hieu.sensenapp.SenSenApplication
import ren.hieu.sensenapp.data.prefs.SettingsStore
import ren.hieu.sensenapp.domain.*
import ren.hieu.sensenapp.notification.*
import ren.hieu.sensenapp.widget.*
import ren.hieu.sensenapp.ui.theme.LocalAppearanceColors
import java.time.*
import java.time.format.DateTimeFormatter

private fun Context.openSystem(intent: Intent) {
    if (runCatching { startActivity(intent) }.isFailure)
        Toast.makeText(this, "请从系统设置手动打开此权限", Toast.LENGTH_LONG).show()
}

private fun Context.notifications(channel: String) {
    openSystem(when {
        Build.VERSION.SDK_INT < 26 -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        SenSenNotifications.canPost(this) -> Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName).putExtra(Settings.EXTRA_CHANNEL_ID, channel)
        else -> Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    })
}

internal enum class Tool(val label: String) {
    Reminders("提醒与课堂勿扰"), Dates("考试与重要日倒计时"), Health("功能检测")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CourseTools(tool: Tool, close: () -> Unit) {
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }
    val colors = LocalAppearanceColors.current
    var revision by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { if (tool != Tool.Dates) revision++ }
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(true),
        containerColor = colors.surface, contentColor = colors.primary) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding()
            .imePadding().padding(horizontal = 22.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tool.label, Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 20.sp)
                TextButton(close) { Text("完成") }
            }
            key(revision) {
                when (tool) {
                    Tool.Reminders -> Reminders(store) { revision++ }
                    Tool.Dates -> Dates(store)
                    Tool.Health -> Health(store) { revision++ }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun Reminders(store: SettingsStore, reload: () -> Unit) {
    val context = LocalContext.current
    val nm = context.getSystemService(NotificationManager::class.java)
    val minutes = store.classReminderMinutesBefore
    fun update() {
        WidgetRefreshWorker.settingsChanged(context)
        reload()
    }
    Text("提前 $minutes 分钟提醒", fontWeight = FontWeight.SemiBold)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (n in listOf(5,10,15,20,30)) FilterChip(n == minutes, {
            store.classReminderMinutesBefore = n
            update()
        }, { Text("$n") })
    }
    Text(if (store.classReminderEnabled) "修改后会重新安排未来 7 天的课前提醒。" else "请在上一级设置开启课前提醒。")
    HorizontalDivider()
    ToggleLine("上课期间显示通知", store.courseStatus) {
        store.courseStatus = it
        update()
        if (it && !SenSenNotifications.canPost(context)) context.notifications("in_class")
    }
    Text("静默显示课程、上课时间、教室和教师，下课后自动移除。", fontSize = 14.sp)
    HorizontalDivider()
    ToggleLine("上课期间自动勿扰", store.quietClasses) {
        if (it && !nm.isNotificationPolicyAccessGranted) {
            context.openSystem(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        } else {
            store.quietClasses = it
            update()
        }
    }
    Text("按系统优先通知规则静音。下课后退出课堂勿扰，保留原有勿扰。首次授权后请返回这里打开开关。", fontSize = 14.sp)
    if (!nm.isNotificationPolicyAccessGranted) OutlinedButton({
        context.openSystem(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
    }) { Text("授权勿扰访问") }
    if (!ClassReminderScheduler.canScheduleExact(context)) Text("精确闹钟未授权，上下课切换可能延迟。请在功能检测中处理。")
}

@Composable
private fun Dates(store: SettingsStore) {
    val context = LocalContext.current
    val today = LocalDate.now(TodayCourseGrouper.zone)
    var list by remember { mutableStateOf(store.countdowns) }
    var title by rememberSaveable { mutableStateOf("考试") }
    var epoch by rememberSaveable { mutableLongStateOf(today.plusDays(1).toEpochDay()) }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    val date = LocalDate.ofEpochDay(epoch)
    fun save(next: List<Countdown>) {
        store.countdowns = next
        list = store.countdowns
        WidgetRefreshWorker.settingsChanged(context)
        editing = null
        title = ""
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf("考试","放假","毕业").forEach { name ->
            FilterChip(title == name, { title = name }, { Text(name) })
        }
    }
    OutlinedTextField(title, { title = it.take(32) }, Modifier.fillMaxWidth(), singleLine = true,
        label = { Text("名称") }, placeholder = { Text("例如 高数期末考试") })
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton({
            DatePickerDialog(context, { _, y, m, d -> epoch = LocalDate.of(y,m+1,d).toEpochDay() },
                date.year,date.monthValue-1,date.dayOfMonth).show()
        }) { Text(date.toString()) }
        Spacer(Modifier.weight(1f))
        Button({
            save(list.filterNot { it.encode() == editing } + Countdown(title.trim(),date))
        }, enabled = title.isNotBlank() && date >= today) { Text(if (editing == null) "添加" else "保存修改") }
    }
    if (editing != null) TextButton({ editing = null; title = "" }) { Text("取消修改") }
    if (date < today) Text("请选择今天或之后的日期")
    HorizontalDivider()
    Text("桌面按日期显示最近 1 至 3 项，拉高组件可查看更多。", fontSize = 14.sp)
    OutlinedButton({ WidgetPinHelper.requestPin(context, ScheduleWidgetKind.COUNTDOWN) }) { Text("添加倒计时到桌面") }
    list.sortedBy { it.date < today }.forEach { item ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(item.name, fontWeight = FontWeight.SemiBold)
                Text("${item.date} · ${item.remaining(today)}", fontSize = 13.sp)
            }
            TextButton({ title = item.name; epoch = item.date.toEpochDay(); editing = item.encode() }) { Text("编辑") }
            TextButton({ save(list - item) }) { Text("删除") }
        }
    }
}

private fun stamp(value: Long?) = if (value == null || value <= 0L) "暂无记录" else
    Instant.ofEpochMilli(value).atZone(TodayCourseGrouper.zone).format(DateTimeFormatter.ofPattern("MM-dd HH:mm:ss"))

@Composable
private fun Health(store: SettingsStore, reload: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as SenSenApplication
    val scope = rememberCoroutineScope()
    val nm = context.getSystemService(NotificationManager::class.java)
    val metrics = context.getSharedPreferences("health", Context.MODE_PRIVATE)
    val alarm = ClassReminderScheduler.canScheduleExact(context)
    val channels = SenSenNotifications.canPostClassReminder(context)
    val ongoing = SenSenNotifications.canPost(context) && (Build.VERSION.SDK_INT < 26 ||
        nm.getNotificationChannel("in_class")?.importance != NotificationManager.IMPORTANCE_NONE)
    val next = ClassReminderScheduler.nextScheduled(context)
    val widget = AppWidgetManager.getInstance(context)
    val widgetCounts = listOf("时段" to PeriodScheduleGlanceReceiver::class.java,
        "全天" to FullDayScheduleGlanceReceiver::class.java, "周课表" to WeekScheduleGlanceReceiver::class.java,
        "倒计时" to CountdownGlanceReceiver::class.java).map { (name, type) ->
        name to widget.getAppWidgetIds(ComponentName(context, type)).size
    }
    val widgets = widgetCounts.sumOf { it.second }
    val last = metrics.getLong("widgets",0)
    val nextWidget = metrics.getLong("nextWidget",0)
    val pm = context.getSystemService(PowerManager::class.java)
    var working by remember { mutableStateOf(false) }
    fun message(text: String) = Toast.makeText(context,text,Toast.LENGTH_LONG).show()
    Text("课前提醒", fontWeight = FontWeight.Bold)
    CheckLine("提醒开关", if (store.classReminderEnabled) "提前 ${store.classReminderMinutesBefore} 分钟" else "已关闭")
    CheckLine("通知与提醒频道", if (channels) "可用" else "未开启", !channels)
    CheckLine("课中通知频道", if (ongoing) "可用" else "未开启", !ongoing && store.courseStatus)
    CheckLine("精确闹钟", if (alarm) "可用" else "可能延迟", !alarm)
    CheckLine("下一次排期", next?.let(::stamp) ?: "暂无待发提醒")
    CheckLine("最近收到提醒广播", stamp(metrics.getLong("received",0)))
    if (metrics.contains("delivery")) CheckLine("上次提醒", metrics.getString("delivery", null).orEmpty())
    val expected = remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(store.classReminderEnabled) {
        if (store.classReminderEnabled) app.container.scheduleRepository.getExportForWidget()?.let { (export, holiday) ->
            expected.value = ClassReminderPlanner.upcoming(export, holiday, store.classReminderMinutesBefore,
                applyHolidayAdjustments = store.holidayAdjustmentsEnabled).firstOrNull()?.fireAt
                ?.atZone(TodayCourseGrouper.zone)?.toInstant()?.toEpochMilli()
        }
    }
    if (store.classReminderEnabled && expected.value != null && expected.value != next)
        Text("排期与课表不一致，请点下方重排并刷新。", color = LocalAppearanceColors.current.error)
    if (!channels) TextButton({ context.notifications(SenSenNotifications.CHANNEL_CLASS) }) { Text("打开课前通知设置") }
    if (!ongoing) TextButton({ context.notifications("in_class") }) { Text("打开课中通知设置") }
    if (!alarm) TextButton({
        context.openSystem(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
    }) { Text("授权闹钟和提醒") }
    OutlinedButton({
        val sent = SenSenNotifications.showClassReminder(context, 8765, "测试", "", "", 1, true)
        message(if (sent) "已提交到课前提醒频道，请查看通知栏" else "请先开启通知与课前提醒频道")
    }) { Text("发送测试通知") }
    HorizontalDivider()
    Text("桌面小组件 · $widgets 个", fontWeight = FontWeight.Bold)
    Text(widgetCounts.joinToString("  ") { "${it.first} ${it.second}" },fontSize = 14.sp)
    val failed = metrics.getLong("widgetFailure",0) > last
    CheckLine("最近刷新请求", if (failed) "失败，建议重试" else stamp(last), failed)
    CheckLine("下一次计划刷新", stamp(nextWidget), widgets > 0 && nextWidget < System.currentTimeMillis())
    CheckLine("电池优化", if (pm.isIgnoringBatteryOptimizations(context.packageName)) "已豁免" else "受系统管理")
    CheckLine("课中通知", if (store.courseStatus) "已开启" else "已关闭")
    CheckLine("勿扰联动", if (store.quietClasses) "已开启" else "已关闭")
    CheckLine("勿扰权限", if (nm.isNotificationPolicyAccessGranted) "已授权" else "未授权")
    metrics.getString("quietError",null)?.let { Text(it, color = LocalAppearanceColors.current.error) }
    TextButton({ context.openSystem(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:${context.packageName}"))) }) { Text("查看应用与电池设置") }
    Text("排期和刷新记录来自本机。若通知或桌面仍未变化，请检查省电限制、自启动和桌面权限。",fontSize = 13.sp)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(reload, enabled = !working) { Text("重新检测") }
        Button({
            working = true
            scope.launch {
                val repo = app.container.scheduleRepository
                val results = listOf(runCatching { repo.syncClassReminders() },
                    runCatching { ClassSession.refresh(context) }, runCatching { repo.refreshAllWidgets() })
                WidgetRefreshScheduler.schedulePeriodic(context)
                message(if (results.all { it.isSuccess }) "已重排提醒并请求刷新" else "部分操作失败，请稍后重试")
                working = false
                reload()
            }
        }, enabled = !working) { Text(if (working) "处理中…" else "重排并刷新") }
    }
}

@Composable
private fun CheckLine(name: String, value: String, warning: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(name, Modifier.weight(1f), fontSize = 15.sp)
        Text(value, color = if (warning) LocalAppearanceColors.current.error else LocalAppearanceColors.current.secondary,
            fontSize = 14.sp)
    }
}
