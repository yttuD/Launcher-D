package dev.launcherd

import android.app.Activity
import android.app.role.RoleManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import dev.launcherd.core.apps.AppEntry
import dev.launcherd.core.apps.AppIndexRepository
import dev.launcherd.core.persistence.AtomicStateStore
import dev.launcherd.core.persistence.LauncherState
import dev.launcherd.core.theme.OrcaPresets
import dev.launcherd.core.widgets.WidgetReconciler
import dev.launcherd.ui.LauncherRoot

private const val WIDGET_HOST_ID = 0xD03A

class MainActivity : ComponentActivity() {
    private lateinit var stateStore: AtomicStateStore
    private lateinit var appIndex: AppIndexRepository
    private lateinit var widgetManager: AppWidgetManager
    private lateinit var widgetHost: AppWidgetHost

    private val launcherState = mutableStateOf(LauncherState())
    private val appsState = mutableStateOf<List<AppEntry>>(emptyList())
    private val statusState = mutableStateOf("Listo (L03-A)")
    private val showDrawerState = mutableStateOf(false)

    private val bindLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val pending = launcherState.value.pendingWidgetId
        if (res.resultCode == Activity.RESULT_OK && pending != LauncherState.INVALID_WIDGET_ID) {
            completeBind(pending)
        } else {
            cancelPending("Vinculación de widget cancelada")
        }
    }

    private val configLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val pending = launcherState.value.pendingWidgetId
        if (res.resultCode == Activity.RESULT_OK && pending != LauncherState.INVALID_WIDGET_ID) {
            commitWidget(pending)
        } else {
            cancelPending("Configuración de widget cancelada")
        }
    }

    private val roleLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        statusState.value = if (res.resultCode == Activity.RESULT_OK) "Rol HOME concedido" else "Rol HOME no concedido"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        stateStore = AtomicStateStore(filesDir)
        widgetManager = AppWidgetManager.getInstance(this)
        widgetHost = AppWidgetHost(this, WIDGET_HOST_ID)

        // Startup orphan reconciliation
        val loaded = stateStore.load()
        val reconciled = WidgetReconciler.reconcile(
            state = loaded,
            hostAllocatedIds = widgetHost.appWidgetIds,
            hasValidProvider = { id -> widgetManager.getAppWidgetInfo(id) != null }
        )
        for (orphanId in reconciled.orphanIdsToDelete) {
            widgetHost.deleteAppWidgetId(orphanId)
        }
        if (reconciled.nextState != loaded) {
            stateStore.save(reconciled.nextState)
        }
        launcherState.value = reconciled.nextState

        appIndex = AppIndexRepository(this) { list ->
            runOnUiThread { appsState.value = list }
        }
        appIndex.start()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (showDrawerState.value) showDrawerState.value = false
            }
        })

        setContent {
            val st = launcherState.value
            LauncherRoot(
                tokens = OrcaPresets.byId(st.themeId),
                apps = appsState.value,
                hostedWidgetId = st.hostedWidgetId,
                widgetHeightDp = st.widgetHeightDp,
                statusMessage = statusState.value,
                showDrawer = showDrawerState.value,
                onToggleDrawer = { showDrawerState.value = it },
                onLaunchApp = { entry ->
                    appIndex.launch(entry).onFailure {
                        statusState.value = "App no disponible: ${entry.label}"
                        appIndex.requestRefresh()
                    }
                },
                onRequestHomeRole = { requestHomeRole() },
                onOpenHomeSettings = { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) },
                onBindSyntheticWidget = { startSyntheticWidgetBind() },
                onResizeWidget = { resizeHostedWidget() },
                onRemoveWidget = { removeHostedWidget() },
                createHostView = { id ->
                    val info = widgetManager.getAppWidgetInfo(id)
                    widgetHost.createView(this, id, info).apply { setAppWidget(id, info) }
                }
            )
        }
    }

    override fun onStart() {
        super.onStart()
        widgetHost.startListening()
    }

    override fun onStop() {
        super.onStop()
        widgetHost.stopListening()
    }

    override fun onDestroy() {
        appIndex.stop()
        super.onDestroy()
    }

    private fun updateState(next: LauncherState) {
        launcherState.value = next
        stateStore.save(next)
    }

    private fun requestHomeRole() {
        val rm = getSystemService(RoleManager::class.java)
        if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) {
            roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME))
        } else {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        }
    }

    private fun startSyntheticWidgetBind() {
        val provider = ComponentName(packageName, "dev.launcherd.experimental.SyntheticTestWidgetProvider")
        val id = widgetHost.allocateAppWidgetId()
        // Persist pendingWidgetId durably BEFORE launching system bind dialog (never delete previous widget yet!)
        updateState(launcherState.value.copy(pendingWidgetId = id))
        if (widgetManager.bindAppWidgetIdIfAllowed(id, provider)) {
            completeBind(id)
        } else {
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
            }
            bindLauncher.launch(intent)
        }
    }

    private fun completeBind(id: Int) {
        val info = widgetManager.getAppWidgetInfo(id)
        if (info?.configure != null) {
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                component = info.configure
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            }
            configLauncher.launch(intent)
        } else {
            commitWidget(id)
        }
    }

    private fun commitWidget(newId: Int) {
        val (next, oldToDelete) = WidgetReconciler.commitReplacement(launcherState.value, newId)
        updateState(next)
        if (oldToDelete != null) widgetHost.deleteAppWidgetId(oldToDelete)
        applyWidgetOptions(newId, next.widgetHeightDp)
        statusState.value = "Widget #$newId activo"
    }

    private fun cancelPending(msg: String) {
        val pending = launcherState.value.pendingWidgetId
        if (pending != LauncherState.INVALID_WIDGET_ID) {
            widgetHost.deleteAppWidgetId(pending)
            updateState(launcherState.value.copy(pendingWidgetId = LauncherState.INVALID_WIDGET_ID))
        }
        statusState.value = msg
    }

    private fun resizeHostedWidget() {
        val id = launcherState.value.hostedWidgetId
        if (id == LauncherState.INVALID_WIDGET_ID) return
        val nextH = if (launcherState.value.widgetHeightDp <= 120) 200 else 120
        updateState(launcherState.value.copy(widgetHeightDp = nextH))
        applyWidgetOptions(id, nextH)
        statusState.value = "Widget #$id ajustado a ${nextH}dp"
    }

    private fun applyWidgetOptions(id: Int, heightDp: Int) {
        val widthDp = (resources.displayMetrics.widthPixels / resources.displayMetrics.density).toInt() - 32
        val opts = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp.coerceAtLeast(180))
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp.coerceAtLeast(180))
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
        }
        widgetManager.updateAppWidgetOptions(id, opts)
    }

    private fun removeHostedWidget() {
        val id = launcherState.value.hostedWidgetId
        if (id != LauncherState.INVALID_WIDGET_ID) {
            widgetHost.deleteAppWidgetId(id)
            updateState(launcherState.value.copy(hostedWidgetId = LauncherState.INVALID_WIDGET_ID))
            statusState.value = "Widget #$id eliminado"
        }
    }
}
