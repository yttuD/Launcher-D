package dev.launcherd

import android.app.Application
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import dev.launcherd.core.persistence.AtomicStateStore
import dev.launcherd.core.widgets.WidgetHostBridge
import dev.launcherd.core.widgets.WidgetProviderMeta
import dev.launcherd.core.widgets.WidgetTransactionCoordinator
import java.util.concurrent.Executors

const val WIDGET_HOST_ID = 0xD03A

class LauncherApp : Application() {
    lateinit var stateStore: AtomicStateStore
        private set
    lateinit var widgetManager: AppWidgetManager
        private set
    lateinit var widgetHost: AppWidgetHost
        private set
    lateinit var widgetCoordinator: WidgetTransactionCoordinator
        private set
    val coordinatorExecutor = Executors.newSingleThreadExecutor()

    override fun onCreate() {
        super.onCreate()
        stateStore = AtomicStateStore(filesDir)
        widgetManager = AppWidgetManager.getInstance(this)
        widgetHost = AppWidgetHost(this, WIDGET_HOST_ID)
        widgetCoordinator = WidgetTransactionCoordinator(
            stateStore = stateStore,
            host = object : WidgetHostBridge {
                override fun allocateAppWidgetId(): Int = widgetHost.allocateAppWidgetId()
                override fun deleteAppWidgetId(appWidgetId: Int) = widgetHost.deleteAppWidgetId(appWidgetId)
                override fun getAppWidgetIds(): IntArray = widgetHost.appWidgetIds
                override fun bindAppWidgetIdIfAllowed(appWidgetId: Int, providerShortName: String): Boolean {
                    val cn = ComponentName.unflattenFromString(providerShortName) ?: return false
                    return widgetManager.bindAppWidgetIdIfAllowed(appWidgetId, cn)
                }
                override fun getProviderMeta(appWidgetId: Int): WidgetProviderMeta? {
                    val info = widgetManager.getAppWidgetInfo(appWidgetId) ?: return null
                    return WidgetProviderMeta(
                        providerShortName = info.provider.flattenToShortString(),
                        configureComponent = info.configure?.flattenToShortString()
                    )
                }
                override fun updateAppWidgetOptions(appWidgetId: Int, widthDp: Int, heightDp: Int) {
                    val opts = Bundle().apply {
                        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
                        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
                        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
                        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
                    }
                    widgetManager.updateAppWidgetOptions(appWidgetId, opts)
                }
            }
        )
    }
}
