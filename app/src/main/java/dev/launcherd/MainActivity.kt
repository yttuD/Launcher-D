package dev.launcherd

import android.app.Activity
import android.app.role.RoleManager
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.Lifecycle
import dev.launcherd.core.apps.AppEntry
import dev.launcherd.core.apps.AppIndexRepository
import dev.launcherd.core.persistence.LauncherState
import dev.launcherd.core.theme.OrcaPresets
import dev.launcherd.core.widgets.WidgetUiCommand
import dev.launcherd.ui.LauncherRoot
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val KEY_BIND_TX_TOKEN = "bind_widget_tx_token"
private const val KEY_CONFIG_TX_TOKEN = "config_widget_tx_token"
private const val KEY_EDIT_MODE = "launcher_edit_mode"

class MainActivity : ComponentActivity() {
    private val app: LauncherApp
        get() = application as LauncherApp

    private lateinit var appIndex: AppIndexRepository

    private val launcherState = mutableStateOf(LauncherState())
    private val appsState = mutableStateOf<List<AppEntry>>(emptyList())
    private val appsLoadedState = mutableStateOf(false)
    private val appsVersionState = mutableIntStateOf(0)
    private val statusState = mutableStateOf("Inicializando...")
    private val statusIsErrorState = mutableStateOf(false)
    private val storeReadyState = mutableStateOf(false)
    private val isSavingState = mutableStateOf(false)
    private val showDrawerState = mutableStateOf(false)
    private val showSearchState = mutableStateOf(false)
    private val editModeState = mutableStateOf(false)
    private val currentPageState = mutableIntStateOf(1)
    private val backHomeSignalState = mutableIntStateOf(0)
    private val timeTextState = mutableStateOf(formatTime())
    private val dateTextState = mutableStateOf(formatDate())
    private var measuredWidgetWidthDp: Int = 280
    private var launchedBindToken: Long = 0L
    private var launchedConfigToken: Long = 0L
    private var coordinatorListenerId: Long = 0L
    private var deferredCommand: WidgetUiCommand? = null

    private val timeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            timeTextState.value = formatTime()
            dateTextState.value = formatDate()
        }
    }

    private val bindLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val token = launchedBindToken
        launchedBindToken = 0L
        val returnedId = res.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, LauncherState.INVALID_WIDGET_ID)
            ?: LauncherState.INVALID_WIDGET_ID
        val ok = res.resultCode == Activity.RESULT_OK
        val width = measuredWidgetWidthDp
        app.coordinatorExecutor.execute {
            app.widgetCoordinator.onBindResultSync(token, ok, returnedId, width)
        }
    }

    private val configLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val token = launchedConfigToken
        launchedConfigToken = 0L
        val returnedId = res.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, LauncherState.INVALID_WIDGET_ID)
            ?: LauncherState.INVALID_WIDGET_ID
        val ok = res.resultCode == Activity.RESULT_OK
        val width = measuredWidgetWidthDp
        app.coordinatorExecutor.execute {
            app.widgetCoordinator.onConfigResultSync(token, ok, returnedId, width)
        }
    }

    private val roleLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        statusIsErrorState.value = res.resultCode != Activity.RESULT_OK
        statusState.value = if (res.resultCode == Activity.RESULT_OK) "Rol HOME concedido" else "Rol HOME no concedido"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        launchedBindToken = savedInstanceState?.getLong(KEY_BIND_TX_TOKEN, 0L) ?: 0L
        launchedConfigToken = savedInstanceState?.getLong(KEY_CONFIG_TX_TOKEN, 0L) ?: 0L
        editModeState.value = savedInstanceState?.getBoolean(KEY_EDIT_MODE, false) ?: false

        coordinatorListenerId = app.widgetCoordinator.attach { snap, cmd ->
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                launcherState.value = snap.state
                storeReadyState.value = snap.storeReady
                isSavingState.value = snap.isSaving
                statusIsErrorState.value = snap.statusIsError
                statusState.value = snap.statusMessage
                if (cmd != null) dispatchOrDeferWidgetCommand(cmd)
            }
        }

        if (!app.widgetCoordinator.currentSnapshot().storeReady) {
            app.coordinatorExecutor.execute {
                app.widgetCoordinator.loadAndReconcileSync()
            }
        }

        appIndex = AppIndexRepository(this) { list ->
            runOnUiThread {
                if (!isDestroyed) {
                    appsState.value = list
                    appsLoadedState.value = true
                    appsVersionState.intValue += 1
                }
            }
        }
        appIndex.start()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    showSearchState.value -> showSearchState.value = false
                    editModeState.value -> if (!isSavingState.value) editModeState.value = false
                    showDrawerState.value -> showDrawerState.value = false
                    currentPageState.intValue != 1 -> backHomeSignalState.intValue += 1
                }
            }
        })

        setContent {
            val st = launcherState.value
            val reduceMotion = isReducedMotionEnabled()
            LauncherRoot(
                tokens = OrcaPresets.byId(st.themeId),
                timeText = timeTextState.value,
                dateText = dateTextState.value,
                apps = appsState.value,
                appsLoaded = appsLoadedState.value,
                appsVersion = appsVersionState.intValue,
                favoriteKeys = st.favorites,
                dockConfigured = st.dockConfigured,
                desktopPages = st.desktopPages,
                categories = st.categories,
                categoriesInitialized = st.categoriesInitialized,
                appCategoryOverrides = st.appCategoryOverrides,
                gestures = st.gestures,
                hostedWidgetId = st.hostedWidgetId,
                widgetHeightDp = st.widgetHeightDp,
                statusMessage = statusState.value,
                statusIsError = statusIsErrorState.value,
                storeReady = storeReadyState.value,
                isSaving = isSavingState.value,
                reduceMotion = reduceMotion,
                showDrawer = showDrawerState.value,
                showSearch = showSearchState.value,
                editMode = editModeState.value,
                showExperimentalControls = BuildConfig.IS_EXPERIMENTAL,
                backHomeSignal = backHomeSignalState.intValue,
                onPageChanged = { currentPageState.intValue = it },
                onToggleDrawer = { showDrawerState.value = it },
                onToggleSearch = { showSearchState.value = it },
                onSaveOrganizer = { cats, overrides, initialized ->
                    app.coordinatorExecutor.execute {
                        app.widgetCoordinator.saveOrganizerSync(cats, overrides, initialized)
                    }
                },
                onAssignAppCategory = { appKey, catIdOrNull ->
                    app.coordinatorExecutor.execute {
                        app.widgetCoordinator.assignAppCategorySync(appKey, catIdOrNull)
                    }
                },
                onUpdateGesture = { transform ->
                    app.coordinatorExecutor.execute {
                        app.widgetCoordinator.updateGestureSync(transform)
                    }
                },
                onOpenSystemSetting = { action ->
                    runCatching { startActivity(Intent(action)) }.onFailure {
                        statusIsErrorState.value = true
                        statusState.value = "Ajuste no disponible en este dispositivo"
                    }
                },
                onOpenWebSearch = { query ->
                    val encoded = Uri.encode(query)
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded"))
                    runCatching { startActivity(intent) }.onFailure {
                        statusIsErrorState.value = true
                        statusState.value = "No hay navegador disponible para búsqueda web"
                    }
                },
                onToggleEditMode = { enable ->
                    if (!enable) {
                        if (!isSavingState.value) editModeState.value = false
                    } else if (storeReadyState.value && !isSavingState.value) {
                        editModeState.value = true
                    } else {
                        statusIsErrorState.value = true
                        statusState.value = "Almacenamiento aún no listo"
                    }
                },
                onLoadAppIcon = { entry, dpi, cb ->
                    appIndex.loadIconAsync(entry, dpi) { bmp ->
                        runOnUiThread { if (!isDestroyed) cb(bmp) }
                    }
                },
                onLaunchApp = { entry ->
                    appIndex.launch(entry).onFailure {
                        statusIsErrorState.value = true
                        statusState.value = "App no disponible: ${entry.label}"
                        appIndex.requestRefresh()
                    }
                },
                onSaveLayout = { newFavs, newPages, onDone ->
                    app.coordinatorExecutor.execute {
                        val res = app.widgetCoordinator.saveLayoutSync(
                            favorites = newFavs,
                            desktopPages = newPages,
                            dockConfigured = true
                        )
                        runOnUiThread {
                            if (!isDestroyed) onDone(res.isSuccess)
                        }
                    }
                },
                onRequestHomeRole = { requestHomeRole() },
                onOpenHomeSettings = { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) },
                onBindSyntheticWidget = {
                    if (BuildConfig.IS_EXPERIMENTAL) {
                        val provider = ComponentName(packageName, "dev.launcherd.experimental.SyntheticTestWidgetProvider")
                            .flattenToShortString()
                        val width = measuredWidgetWidthDp
                        app.coordinatorExecutor.execute {
                            app.widgetCoordinator.startBindSync(provider, width)
                        }
                    }
                },
                onResizeWidget = {
                    val width = measuredWidgetWidthDp
                    app.coordinatorExecutor.execute {
                        app.widgetCoordinator.resizeHostedSync(width)
                    }
                },
                onRemoveWidget = {
                    app.coordinatorExecutor.execute {
                        app.widgetCoordinator.removeHostedSync()
                    }
                },
                onWidgetContainerWidthMeasured = { measuredWidgetWidthDp = it },
                createHostView = { id ->
                    val info = app.widgetManager.getAppWidgetInfo(id)
                    app.widgetHost.createView(this, id, info).apply { setAppWidget(id, info) }
                }
            )
        }
    }

    private fun dispatchOrDeferWidgetCommand(cmd: WidgetUiCommand) {
        if (!lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            deferredCommand = cmd
            return
        }
        deferredCommand = null
        when (cmd) {
            is WidgetUiCommand.LaunchBind -> {
                val provider = ComponentName.unflattenFromString(cmd.providerShortName) ?: return
                val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, cmd.widgetId)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
                }
                runCatching {
                    launchedBindToken = cmd.txToken
                    app.widgetCoordinator.ackCommand(cmd.txToken)
                    bindLauncher.launch(intent)
                }.onFailure { err ->
                    launchedBindToken = 0L
                    app.coordinatorExecutor.execute {
                        app.widgetCoordinator.onLaunchFailedSync(cmd.txToken, err.message ?: "error")
                    }
                }
            }
            is WidgetUiCommand.LaunchConfig -> {
                val cfg = ComponentName.unflattenFromString(cmd.configureComponent) ?: return
                val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = cfg
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, cmd.widgetId)
                }
                runCatching {
                    launchedConfigToken = cmd.txToken
                    app.widgetCoordinator.ackCommand(cmd.txToken)
                    configLauncher.launch(intent)
                }.onFailure { err ->
                    launchedConfigToken = 0L
                    app.coordinatorExecutor.execute {
                        app.widgetCoordinator.onLaunchFailedSync(cmd.txToken, err.message ?: "error")
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (!isSavingState.value) {
            showSearchState.value = false
            editModeState.value = false
            showDrawerState.value = false
            backHomeSignalState.intValue += 1
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(KEY_BIND_TX_TOKEN, launchedBindToken)
        outState.putLong(KEY_CONFIG_TX_TOKEN, launchedConfigToken)
        outState.putBoolean(KEY_EDIT_MODE, editModeState.value)
    }

    override fun onStart() {
        super.onStart()
        app.widgetHost.startListening()
        deferredCommand?.let { dispatchOrDeferWidgetCommand(it) }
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
        app.widgetHost.stopListening()
        super.onStop()
    }

    override fun onDestroy() {
        app.widgetCoordinator.detach(coordinatorListenerId)
        appIndex.stop()
        super.onDestroy()
    }

    private fun isReducedMotionEnabled(): Boolean {
        val scale = runCatching {
            Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        return scale == 0f
    }

    private fun requestHomeRole() {
        val rm = getSystemService(RoleManager::class.java)
        if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) {
            runCatching { roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME)) }
                .onFailure { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
        } else {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        }
    }

    private fun formatTime(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    private fun formatDate(): String = SimpleDateFormat("EEE, d MMM", Locale("es")).format(Date())
}
