package ren.hieu.sensenapp.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.*

/** 持久任务负责磁盘读取和渲染，避免广播结束后协程被系统回收。 */
class WidgetAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        WidgetRefreshWorker.enqueue(context)
        val settings = ren.hieu.sensenapp.data.prefs.SettingsStore(context)
        if (settings.courseStatus || settings.quietClasses) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try { ren.hieu.sensenapp.notification.ClassSession.refresh(context) }
                catch (e: Exception) { android.util.Log.w("ClassSession", "Retrying in worker", e) }
                finally { pending.finish() }
            }
        }
    }
}
