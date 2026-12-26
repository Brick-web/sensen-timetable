package ren.hieu.sensenapp

import android.app.Application
import android.content.res.Configuration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import ren.hieu.sensenapp.data.AppContainer
import ren.hieu.sensenapp.notification.SenSenNotifications
import ren.hieu.sensenapp.remote.RemoteConfigWorker

class SenSenApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val widgetConfig = Configuration()

    // 桌面拖动由 Glance 的 SizeMode.Exact 处理。系统调整字号、显示密度或
    // 明暗模式时，应用进程也需要重新生成 RemoteViews。
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val changed = widgetConfig.fontScale != newConfig.fontScale ||
            widgetConfig.densityDpi != newConfig.densityDpi ||
            widgetConfig.uiMode != newConfig.uiMode
        widgetConfig.setTo(newConfig)
        if (changed) appScope.launch { container.scheduleRepository.refreshWidgetAppearance() }
    }

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        widgetConfig.setTo(resources.configuration)
        SenSenNotifications.ensureChannels(this)
        RemoteConfigWorker.schedule(this)
        ren.hieu.sensenapp.widget.WidgetRefreshScheduler.schedulePeriodic(this)
        ren.hieu.sensenapp.widget.WidgetRefreshWorker.enqueue(this)
        appScope.launch {
            container.remoteConfigRepository.sync(force = false)
        }
    }
}
