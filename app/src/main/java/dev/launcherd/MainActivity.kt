package dev.launcherd

import android.app.Activity
import android.app.role.RoleManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import dev.launcherd.core.apps.AppEntry
import dev.launcherd.core.apps.AppIndexRepository
import dev.launcherd.core.persistence.AtomicStateStore
import dev.launcherd.core.persistence.LauncherState
import dev.launcherd.core.persistence.LoadOutcome
import dev.launcherd.core.persistence.PendingWidgetPhase
import dev.launcherd.core.theme.OrcaPresets
import dev.launcherd.core.widgets.WidgetReconciler
import dev.launcherd.ui.LauncherRoot
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val WIDGET_HOST_ID = 0xD03A
private const val KEY_ACTIVE_WIDGET_TX = "active_widget_tx"

class MainActivity : ComponentActivity() {
    private lateinit var stateStore: AtomicStateStore
    private lateinit var appIndex: AppIndexRepository
    private lateinit var widgetManager: AppWidgetManager
    private lateinit var widgetHost: AppWidgetHost

    private val launcherState = mutableStateOf(LauncherState())
    private val appsState = mutableStateOf<List<AppEntry>>(emptyList())
    private val statusState = mutableStateOf("Listo (L03-A-R1)")
    private val showDrawerState = mutableStateOf(false)
    private val currentPageState = mutableIntStateOf(1)
    private val backHomeSignalState = mutableIntStateOf(0)
    private val timeTextState = mutableStateOf(formatTime())
    private val dateTextState = mutableStateOf(formatDate())
    private var measuredWidgetWidthDp: Int = 280
    private var activeWidgetTx: Boolean = false

    private val timeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            timeTextState.value = formatTime()
            dateTextState.value = formatDate()
        }
    }

    private val bindLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val st = launcherState.value
        val pending = st.pendingWidgetId
        if (res.resultCode == Activity.RESULT_OK && pending != LauncherState.INVALID_WIDGET_ID) {
            completeBind(pending)
        } else {
            cancelPending("Vinculación de widget cancelada")
        }
    }

    private val configLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val st = launcherState.value
        val pending = st.pendingWidgetId
        val returnedId = res.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pending) ?: pending
        if (res.resultCode == Activity.RESULT_OK && pending != LauncherState.INVALID_WIDGET_ID && returnedId == pending) {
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
        activeWidgetTx = savedInstanceState?.getBoolean(KEY_ACTIVE_WIDGET_TX, false) ?: false

        when (val outcome = stateStore.load()) {
            is LoadOutcome.UnsupportedFutureSchema -> {
                statusState.value = "Esquema v${outcome.foundVersion} no soportado (solo lectura)"
            }
            is LoadOutcome.Loaded -> {
                if (outcome.recoveredFromBackup) statusState.value = "Estado recuperado desde respaldo"
                val reconciled = WidgetReconciler.reconcile(
                    state = outcome.state,
                    hostAllocatedIds = widgetHost.appWidgetIds,
                    hasActiveInFlightTx = activeWidgetTx,
                    hasValidProvider = { id -> widgetManager.getAppWidgetInfo(id) != null }
                )
                for (orphanId in reconciled.ownedOrphanIdsToDelete) {
                    runCatching { widgetHost.deleteAppWidgetId(orphanId) }
                }
                launcherState.value = reconciled.nextState
                if (reconciled.nextState != outcome.state) {
                    stateStore.saveAsync(reconciled.nextState) {}
                }
            }
        }

        appIndex = AppIndexRepository(this) { list ->
            runOnUiThread { appsState.value = list }
        }
        appIndex.start()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    showDrawerState.value -> showDrawerState.value = false
                    currentPageState.intValue != 1 -> backHomeSignalState.intValue += 1
                }
            }
        })

        setContent {
            val st = launcherState.value
            LauncherRoot(
                tokens = OrcaPresets.byId(st.themeId),
                timeText = timeTextState.value,
                dateText = dateTextState.value,
                apps = appsState.value,
                hostedWidgetId = st.hostedWidgetId,
                widgetHeightDp = st.widgetHeightDp,
                statusMessage = statusState.value,
                showDrawer = showDrawerState.value,
                showExperimentalControls = BuildConfig.IS_EXPERIMENTAL,
                backHomeSignal = backHomeSignalState.intValue,
                onPageChanged = { currentPageState.intValue = it },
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
                onWidgetContainerWidthMeasured = { measuredWidgetWidthDp = it },
                createHostView = { id ->
                    val info = widgetManager.getAppWidgetInfo(id)
                    widgetHost.createView(this, id, info).apply { setAppWidget(id, info) }
                }
            )
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_ACTIVE_WIDGET_TX, activeWidgetTx)
    }

    override fun onStart() {
        super.onStart()
        widgetHost.startListening()
        timeTextState.value = formatTime()
        dateTextState.value = formatDate()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        registerReceiver(timeReceiver, filter)
    }

    override fun onStop() {
        runCatching { unregisterReceiver(timeReceiver) }
        widgetHost.stopListening()
        super.onStop()
    }

    override fun onDestroy() {
        appIndex.stop()
        stateStore.shutdown()
        super.onDestroy()
    }

    private fun persistAndPublish(next: LauncherState, onCommitted: () -> Unit = {}) {
        stateStore.saveAsync(next) { result ->
            runOnUiThread {
                result.onSuccess {
                    launcherState.value = next
                    onCommitted()
                }.onFailure {
                    statusState.value = "Error al guardar estado (se conserva estado previo)"
                }
            }
        }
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
        if (!BuildConfig.IS_EXPERIMENTAL) return
        if (activeWidgetTx || launcherState.value.pendingWidgetId != LauncherState.INVALID_WIDGET_ID) {
            statusState.value = "Operación de widget en curso"
            return
        }
        val provider = ComponentName(packageName, "dev.launcherd.experimental.SyntheticTestWidgetProvider")
        val id = widgetHost.allocateAppWidgetId()
        activeWidgetTx = true
        val pendingState = launcherState.value.copy(
            pendingWidgetId = id,
            pendingPhase = PendingWidgetPhase.BINDING,
            pendingProvider = provider.flattenToShortString()
        )
        persistAndPublish(pendingState) {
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
    }

    private fun completeBind(id: Int) {
        val info = widgetManager.getAppWidgetInfo(id)
        if (info == null) {
            cancelPending("Proveedor de widget no disponible")
            return
        }
        if (info.configure != null) {
            val next = launcherState.value.copy(pendingPhase = PendingWidgetPhase.CONFIGURING)
            persistAndPublish(next) {
                val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = info.configure
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                }
                configLauncher.launch(intent)
            }
        } else {
            commitWidget(id)
        }
    }

    private fun commitWidget(newId: Int) {
        if (widgetManager.getAppWidgetInfo(newId) == null) {
            cancelPending("Widget inválido tras configuración")
            return
        }
        val (next, oldToDelete) = WidgetReconciler.prepareReplacementCommit(launcherState.value, newId)
        persistAndPublish(next) {
            activeWidgetTx = false
            // Delete previous widget ONLY AFTER durable save succeeded
            if (oldToDelete != null) runCatching { widgetHost.deleteAppWidgetId(oldToDelete) }
            applyWidgetOptions(newId, next.widgetHeightDp)
            statusState.value = "Widget #$newId activo"
        }
    }

    private fun cancelPending(msg: String) {
        activeWidgetTx = false
        val pending = launcherState.value.pendingWidgetId
        if (pending != LauncherState.INVALID_WIDGET_ID) {
            runCatching { widgetHost.deleteAppWidgetId(pending) }
            val next = launcherState.value.copy(
                pendingWidgetId = LauncherState.INVALID_WIDGET_ID,
                pendingPhase = PendingWidgetPhase.NONE,
                pendingProvider = ""
            )
            persistAndPublish(next) { statusState.value = msg }
        } else {
            statusState.value = msg
        }
    }

    private fun resizeHostedWidget() {
        val id = launcherState.value.hostedWidgetId
        if (id == LauncherState.INVALID_WIDGET_ID) return
        val nextH = if (launcherState.value.widgetHeightDp <= 120) 200 else 120
        val next = launcherState.value.copy(widgetHeightDp = nextH)
        persistAndPublish(next) {
            applyWidgetOptions(id, nextH)
            statusState.value = "Widget #$id ajustado a ${nextH}dp"
        }
    }

    private fun applyWidgetOptions(id: Int, heightDp: Int) {
        val w = measuredWidgetWidthDp.coerceAtLeast(180)
        val opts = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, w)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, w)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
        }
        widgetManager.updateAppWidgetOptions(id, opts)
    }

    private fun removeHostedWidget() {
        val id = launcherState.value.hostedWidgetId
        if (id == LauncherState.INVALID_WIDGET_ID) return
        val next = launcherState.value.copy(hostedWidgetId = LauncherState.INVALID_WIDGET_ID)
        persistAndPublish(next) {
            runCatching { widgetHost.deleteAppWidgetId(id) }
            statusState.value = "Widget #$id eliminado"
        }
    }

    private fun formatTime(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    private fun formatDate(): String = SimpleDateFormat("EEE, d MMM", Locale("es")).format(Date())
}
