package ren.hieu.sensenapp.notification

import android.app.*
import android.content.*
import android.net.Uri
import android.os.Build
import android.service.notification.Condition
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ren.hieu.sensenapp.*
import ren.hieu.sensenapp.data.prefs.SettingsStore
import ren.hieu.sensenapp.domain.*
import java.time.*

/** 重新查询当前时段，避免沿用已经被调休、改课或重启作废的开始/结束广播。 */
object ClassSession {
    private const val ID = 8920
    private val lock = Mutex()

    suspend fun refresh(context: Context) = withContext(Dispatchers.IO) {
        lock.withLock {
            val app = context.applicationContext as SenSenApplication
            val settings = SettingsStore(app)
            val health = app.getSharedPreferences("health", Context.MODE_PRIVATE)
            val now = LocalDateTime.now(TodayCourseGrouper.zone)
            val courses = if (settings.quietClasses || settings.courseStatus) {
                runCatching { app.container.scheduleRepository.getExportForWidget() }.getOrNull()?.let { (export, holidays) ->
                    ScheduleCalculator.coursesOnDate(export, holidays, now.toLocalDate(),
                        settings.holidayAdjustmentsEnabled)
                }.orEmpty()
            } else emptyList()
            val active = courses.filter { TodayCourseGrouper.timeState(it, now) == CourseTimeState.CURRENT }
            val manager = app.getSystemService(NotificationManager::class.java)
            runCatching {
                quiet(app, manager, settings.quietClasses, active.isNotEmpty())
            }.onSuccess { health.edit().remove("quietError").apply() }
                .onFailure { health.edit().putString("quietError", it.message ?: "规则不可用").apply() }
            if (!settings.courseStatus || active.isEmpty() || !SenSenNotifications.canPost(app)) {
                manager.cancel(ID)
                return@withLock
            }
            val end = active.maxOf { LocalTime.parse(it.sectionEnd) }
            val details = active.joinToString("\n") {
                listOf("${it.sectionStart}–${it.sectionEnd}", it.event.location, it.event.teacher)
                    .filter(String::isNotBlank).joinToString(" · ")
            }
            val open = PendingIntent.getActivity(app, ID, Intent(app, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val notification = NotificationCompat.Builder(app, "in_class")
                .setSmallIcon(R.drawable.ic_stat_schedule)
                .setContentTitle("上课中 · " + active.joinToString("、") { it.event.name })
                .setContentText(details).setStyle(NotificationCompat.BigTextStyle().bigText(details))
                .setContentIntent(open).setSilent(true).setOnlyAlertOnce(true).setOngoing(true)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setTimeoutAfter(Duration.between(now.toLocalTime(), end).toMillis().coerceAtLeast(1))
                .build()
            try { manager.notify(ID, notification) } catch (_: SecurityException) { manager.cancel(ID) }
        }
    }

    @Suppress("DEPRECATION")
    private fun quiet(app: Context, nm: NotificationManager, enabled: Boolean, active: Boolean) {
        val prefs = app.getSharedPreferences("class_quiet", Context.MODE_PRIVATE)
        val id = prefs.getString("rule", null)
        val owned = prefs.getBoolean("owned", false)
        if (!enabled && id == null && !owned && !prefs.getBoolean("started", false)) return
        check(nm.isNotificationPolicyAccessGranted) { "请授权勿扰访问" }
        val priority = NotificationManager.INTERRUPTION_FILTER_PRIORITY
        if (Build.VERSION.SDK_INT >= 29) {
            val uri = Uri.parse("condition://${app.packageName}/during_class")
            if (!enabled) {
                if (id != null && nm.getAutomaticZenRule(id)?.conditionId == uri) {
                    check(nm.removeAutomaticZenRule(id)) { "请在系统设置中关闭课堂规则" }
                }
                prefs.edit().remove("rule").apply()
                return
            }
            val ruleId = if (id == null) {
                val rule = AutomaticZenRule("森森课表 · 上课期间", null, ComponentName(app, MainActivity::class.java),
                    uri, null, priority, true)
                val created = requireNotNull(nm.addAutomaticZenRule(rule))
                prefs.edit().putString("rule", created).apply()
                created
            } else {
                val rule = nm.getAutomaticZenRule(id)
                check(rule?.conditionId == uri && rule.isEnabled) { "课堂规则已关闭或删除，请重新开启联动" }
                id
            }
            nm.setAutomaticZenRuleState(ruleId, Condition(uri, "上课期间",
                if (active) Condition.STATE_TRUE else Condition.STATE_FALSE))
        } else {
            // 旧系统只接管原本未开启的勿扰。用户中途改为其他模式时不要覆盖。
            val filter = nm.currentInterruptionFilter
            if (!enabled || !active) {
                if (owned && filter == priority) nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
                prefs.edit().remove("owned").remove("started").apply()
            } else if (!prefs.getBoolean("started", false)) {
                if (filter == NotificationManager.INTERRUPTION_FILTER_ALL) {
                    nm.setInterruptionFilter(priority)
                    prefs.edit().putBoolean("owned", true).apply()
                }
                prefs.edit().putBoolean("started", true).apply()
            }
        }
    }
}
