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
private const val KEY_ACTIVE_WIDGET_TX_ID = "active_widget_tx_id"

class MainActivity : ComponentActivity() {
    private val stateStore: AtomicStateStore
        get() = (application as LauncherApp).stateStore

    private lateinit var appIndex: AppIndexRepository
    private lateinit var widgetManager: AppWidgetManager
    private lateinit var widgetHost: AppWidgetHost

    private val launcherState = mutableStateOf(LauncherState())
    private val appsState = mutableStateOf<List<AppEntry>>(emptyList())
    private val statusState = mutableStateOf("Inicializando...")
    private val storeReadyState = mutableStateOf(false)
    private val showDrawerState = mutableStateOf(false)
    private val currentPageState = mutableIntStateOf(1)
    private val backHomeSignalState = mutableIntStateOf(0)
    private val timeTextState = mutableStateOf(formatTime())
    private val dateTextState = mutableStateOf(formatDate())
    private var measuredWidgetWidthDp: Int = 280
    private var activeTxWidgetId: Int = LauncherState.INVALID_WIDGET_ID

    private val timeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            timeTextState.value = formatTime()
            dateTextState.value = formatDate()
        }
    }

    private val bindLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val st = launcherState.value
        val pending = st.pendingWidgetId
        val returnedId = res.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, LauncherState.INVALID_WIDGET_ID)
            ?: LauncherState.INVALID_WIDGET_ID
        val idMatches = returnedId == pending || (returnedId == LauncherState.INVALID_WIDGET_ID && res.resultCode == Activity.RESULT_OK)
        if (res.resultCode == Activity.RESULT_OK &&
            st.pendingPhase == PendingWidgetPhase.BINDING &&
            pending != LauncherState.INVALID_WIDGET_ID &&
            idMatches &&
            pending in widgetHost.appWidgetIds
        ) {
            completeBind(pending, st.pendingProvider)
        } else {
            cancelPending("Vinculación de widget cancelada")
        }
    }

    private val configLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val st = launcherState.value
        val pending = st.pendingWidgetId
        val returnedId = res.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, LauncherState.INVALID_WIDGET_ID)
            ?: LauncherState.INVALID_WIDGET_ID
        // Strictly require returned EXTRA_APPWIDGET_ID == pending (never default missing ID to pending!)
        if (res.resultCode == Activity.RESULT_OK &&
            st.pendingPhase == PendingWidgetPhase.CONFIGURING &&
            pending != LauncherState.INVALID_WIDGET_ID &&
            returnedId == pending &&
            pending in widgetHost.appWidgetIds
        ) {
            commitWidget(pending, st.pendingProvider)
        } else {
            cancelPending("Configuración de widget cancelada")
        }
    }

    private val roleLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        statusState.value = if (res.resultCode == Activity.RESULT_OK) "Rol HOME concedido" else "Rol HOME no concedido"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgetManager = AppWidgetManager.getInstance(this)
        widgetHost = AppWidgetHost(this, WIDGET_HOST_ID)
        activeTxWidgetId = savedInstanceState?.getInt(KEY_ACTIVE_WIDGET_TX_ID, LauncherState.INVALID_WIDGET_ID)
            ?: LauncherState.INVALID_WIDGET_ID

        // Off-main-thread initial load + startup orphan reconciliation (delete ONLY after durable commit)
        stateStore.loadAsync { outcome ->
            when (outcome) {
                is LoadOutcome.UnsupportedFutureSchema -> runOnUiThread {
                    if (!isDestroyed) statusState.value = "Esquema v${outcome.foundVersion} no soportado (solo lectura)"
                }
                is LoadOutcome.IoError -> runOnUiThread {
                    if (!isDestroyed) statusState.value = "Error de lectura: ${outcome.message}"
                }
                is LoadOutcome.Loaded -> {
                    val hasActiveTx = activeTxWidgetId != LauncherState.INVALID_WIDGET_ID &&
                        activeTxWidgetId == outcome.state.pendingWidgetId
                    val reconciled = WidgetReconciler.reconcile(
                        state = outcome.state,
                        hostAllocatedIds = widgetHost.appWidgetIds,
                        hasActiveInFlightTx = hasActiveTx,
                        hasValidProvider = { id -> widgetManager.getAppWidgetInfo(id) != null }
                    )
                    if (reconciled.nextState != outcome.state) {
                        stateStore.mutateAsync({ reconciled.nextState }) { res ->
                            runOnUiThread {
                                if (isDestroyed) return@runOnUiThread
                                res.onSuccess { saved ->
                                    launcherState.value = saved
                                    storeReadyState.value = true
                                    for (orphanId in reconciled.ownedOrphanIdsToDelete) {
                                        runCatching { widgetHost.deleteAppWidgetId(orphanId) }
                                    }
                                    statusState.value = if (outcome.recoveredFromBackup) "Estado recuperado desde respaldo" else "Listo (L03-A-R3)"
                                }.onFailure {
                                    launcherState.value = outcome.state
                                    statusState.value = "Error al reconciliar estado"
                                }
                            }
                        }
                    } else {
                        runOnUiThread {
                            if (isDestroyed) return@runOnUiThread
                            launcherState.value = reconciled.nextState
                            storeReadyState.value = true
                            for (orphanId in reconciled.ownedOrphanIdsToDelete) {
                                runCatching { widgetHost.deleteAppWidgetId(orphanId) }
                            }
                            statusState.value = if (outcome.recoveredFromBackup) "Estado recuperado desde respaldo" else "Listo (L03-A-R3)"
                        }
                    }
                }
            }
        }

        appIndex = AppIndexRepository(this) { list ->
            runOnUiThread { if (!isDestroyed) appsState.value = list }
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
                favoriteKeys = st.favorites,
                extraDesktopPages = st.extraDesktopPages,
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
                onSaveLayout = { newFavs, newExtraPages ->
                    if (storeReadyState.value) {
                        mutateDurable(transform = {
                            it.copy(favorites = newFavs, extraDesktopPages = newExtraPages)
                        }) { statusState.value = "Escritorio guardado" }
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
        outState.putInt(KEY_ACTIVE_WIDGET_TX_ID, activeTxWidgetId)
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
        super.onDestroy()
    }

    private fun mutateDurable(
        transform: (LauncherState) -> LauncherState,
        onError: () -> Unit = {},
        onCommitted: (LauncherState) -> Unit = {}
    ) {
        stateStore.mutateAsync(transform) { result ->
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                result.onSuccess { saved ->
                    launcherState.value = saved
                    onCommitted(saved)
                }.onFailure {
                    statusState.value = "Error al guardar estado (se conserva estado previo)"
                    onError()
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
        if (!BuildConfig.IS_EXPERIMENTAL || !storeReadyState.value) return
        if (activeTxWidgetId != LauncherState.INVALID_WIDGET_ID ||
            launcherState.value.pendingWidgetId != LauncherState.INVALID_WIDGET_ID
        ) {
            statusState.value = "Operación de widget en curso"
            return
        }
        val provider = ComponentName(packageName, "dev.launcherd.experimental.SyntheticTestWidgetProvider")
        val id = widgetHost.allocateAppWidgetId()
        activeTxWidgetId = id
        mutateDurable(
            transform = {
                it.copy(
                    pendingWidgetId = id,
                    pendingPhase = PendingWidgetPhase.BINDING,
                    pendingProvider = provider.flattenToShortString()
                )
            },
            onError = {
                activeTxWidgetId = LauncherState.INVALID_WIDGET_ID
                runCatching { widgetHost.deleteAppWidgetId(id) }
            }
        ) {
            if (widgetManager.bindAppWidgetIdIfAllowed(id, provider)) {
                completeBind(id, provider.flattenToShortString())
            } else {
                val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
                }
                bindLauncher.launch(intent)
            }
        }
    }

    private fun completeBind(id: Int, expectedProvider: String) {
        val info = widgetManager.getAppWidgetInfo(id)
        if (info == null || info.provider.flattenToShortString() != expectedProvider) {
            cancelPending("Proveedor de widget no coincide o no disponible")
            return
        }
        if (info.configure != null) {
            mutateDurable(
                transform = { it.copy(pendingPhase = PendingWidgetPhase.CONFIGURING) },
                onError = { cancelPending("Error al iniciar configuración de widget") }
            ) {
                val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = info.configure
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                }
                configLauncher.launch(intent)
            }
        } else {
            commitWidget(id, expectedProvider)
        }
    }

    private fun commitWidget(newId: Int, expectedProvider: String) {
        val info = widgetManager.getAppWidgetInfo(newId)
        if (info == null || info.provider.flattenToShortString() != expectedProvider || newId !in widgetHost.appWidgetIds) {
            cancelPending("Widget inválido tras configuración")
            return
        }
        var oldToDelete: Int? = null
        mutateDurable(
            transform = { cur ->
                val (next, old) = WidgetReconciler.prepareReplacementCommit(cur, newId)
                oldToDelete = old
                next
            },
            onError = {
                activeTxWidgetId = LauncherState.INVALID_WIDGET_ID
                runCatching { widgetHost.deleteAppWidgetId(newId) }
                // Clear pending state so subsequent binds are never blocked
                stateStore.mutateAsync({
                    it.copy(pendingWidgetId = LauncherState.INVALID_WIDGET_ID, pendingPhase = PendingWidgetPhase.NONE, pendingProvider = "")
                }) {}
            }
        ) { saved ->
            activeTxWidgetId = LauncherState.INVALID_WIDGET_ID
            // Delete previous widget ONLY AFTER durable commit succeeded
            oldToDelete?.let { oldId ->
                if (oldId in widgetHost.appWidgetIds) runCatching { widgetHost.deleteAppWidgetId(oldId) }
            }
            applyWidgetOptions(newId, saved.widgetHeightDp)
            statusState.value = "Widget #$newId activo"
        }
    }

    private fun cancelPending(msg: String) {
        val pending = launcherState.value.pendingWidgetId
        activeTxWidgetId = LauncherState.INVALID_WIDGET_ID
        if (pending != LauncherState.INVALID_WIDGET_ID) {
            mutateDurable(
                transform = {
                    it.copy(
                        pendingWidgetId = LauncherState.INVALID_WIDGET_ID,
                        pendingPhase = PendingWidgetPhase.NONE,
                        pendingProvider = ""
                    )
                }
            ) {
                if (pending in widgetHost.appWidgetIds) runCatching { widgetHost.deleteAppWidgetId(pending) }
                statusState.value = msg
            }
        } else {
            statusState.value = msg
        }
    }

    private fun resizeHostedWidget() {
        if (!storeReadyState.value || activeTxWidgetId != LauncherState.INVALID_WIDGET_ID) return
        val id = launcherState.value.hostedWidgetId
        if (id == LauncherState.INVALID_WIDGET_ID) return
        val nextH = if (launcherState.value.widgetHeightDp <= 120) 200 else 120
        mutateDurable(transform = { it.copy(widgetHeightDp = nextH) }) {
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
        if (!storeReadyState.value || activeTxWidgetId != LauncherState.INVALID_WIDGET_ID) return
        val id = launcherState.value.hostedWidgetId
        if (id == LauncherState.INVALID_WIDGET_ID) return
        mutateDurable(transform = { it.copy(hostedWidgetId = LauncherState.INVALID_WIDGET_ID) }) {
            if (id in widgetHost.appWidgetIds) runCatching { widgetHost.deleteAppWidgetId(id) }
            statusState.value = "Widget #$id eliminado"
        }
    }

    private fun formatTime(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    private fun formatDate(): String = SimpleDateFormat("EEE, d MMM", Locale("es")).format(Date())
}
