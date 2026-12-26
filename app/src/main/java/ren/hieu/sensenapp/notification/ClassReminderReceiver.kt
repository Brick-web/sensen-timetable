package ren.hieu.sensenapp.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ren.hieu.sensenapp.data.prefs.SettingsStore

class ClassReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_CLASS_REMINDER) return
        // 系统延迟到上课后才投递的旧提醒不再显示。
        val startEpoch = intent.getLongExtra(EXTRA_START_EPOCH, Long.MAX_VALUE)
        val health = context.getSharedPreferences("health", Context.MODE_PRIVATE)
        if (System.currentTimeMillis() >= startEpoch) {
            health.edit().putLong("received", System.currentTimeMillis()).putString("delivery", "延迟到上课后，已跳过").apply()
            ren.hieu.sensenapp.widget.WidgetRefreshWorker.enqueue(context)
            return
        }
        val settings = SettingsStore(context)
        if (!settings.classReminderEnabled) return
        val name = intent.getStringExtra(EXTRA_COURSE_NAME) ?: return
        val location = intent.getStringExtra(EXTRA_LOCATION) ?: ""
        val start = intent.getStringExtra(EXTRA_START) ?: ""
        val minutes = intent.getIntExtra(EXTRA_MINUTES_BEFORE, settings.classReminderMinutesBefore)
        if (minutes != settings.classReminderMinutesBefore) return
        val sent = SenSenNotifications.showClassReminder(
            context = context,
            requestCode = intent.getIntExtra(EXTRA_REQUEST_CODE, 0),
            courseName = name,
            location = location,
            startLabel = start,
            minutesBefore = ((startEpoch - System.currentTimeMillis() + 59999L) / 60000L).coerceIn(1L, minutes.toLong()).toInt(),
        )
        health.edit().putString("delivery", if (sent) "已提交通知" else "通知被拦截")
            .putLong("received", System.currentTimeMillis()).apply()
        ren.hieu.sensenapp.widget.WidgetRefreshWorker.enqueue(context)
    }

    companion object {
        const val ACTION_CLASS_REMINDER = "ren.hieu.sensenapp.CLASS_REMINDER"
        const val EXTRA_COURSE_NAME = "course_name"
        const val EXTRA_LOCATION = "location"
        const val EXTRA_START_EPOCH = "start_epoch"
        const val EXTRA_START = "start"
        const val EXTRA_MINUTES_BEFORE = "minutes_before"
        const val EXTRA_REQUEST_CODE = "request_code"
    }
}
