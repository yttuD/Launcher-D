package dev.launcherd

import android.app.Activity
import android.app.role.RoleManager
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
import dev.launcherd.core.persistence.LauncherState
import dev.launcherd.core.theme.OrcaPresets
import dev.launcherd.core.widgets.WidgetUiCommand
import dev.launcherd.ui.LauncherRoot
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val KEY_PENDING_TX_TOKEN = "pending_widget_tx_token"

class MainActivity : ComponentActivity() {
    private val app: LauncherApp
        get() = application as LauncherApp

    private lateinit var appIndex: AppIndexRepository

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
    private var launchedTxToken: Long = 0L

    private val timeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            timeTextState.value = formatTime()
            dateTextState.value = formatDate()
        }
    }

    private val bindLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val token = launchedTxToken
        val returnedId = res.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, LauncherState.INVALID_WIDGET_ID)
            ?: LauncherState.INVALID_WIDGET_ID
        val ok = res.resultCode == Activity.RESULT_OK
        val width = measuredWidgetWidthDp
        app.coordinatorExecutor.execute {
            app.widgetCoordinator.onBindResultSync(token, ok, returnedId, width)
        }
    }

    private val configLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val token = launchedTxToken
        val returnedId = res.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, LauncherState.INVALID_WIDGET_ID)
            ?: LauncherState.INVALID_WIDGET_ID
        val ok = res.resultCode == Activity.RESULT_OK
        val width = measuredWidgetWidthDp
        app.coordinatorExecutor.execute {
            app.widgetCoordinator.onConfigResultSync(token, ok, returnedId, width)
        }
    }

    private val roleLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        statusState.value = if (res.resultCode == Activity.RESULT_OK) "Rol HOME concedido" else "Rol HOME no concedido"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        launchedTxToken = savedInstanceState?.getLong(KEY_PENDING_TX_TOKEN, 0L) ?: 0L

        app.widgetCoordinator.attach { snap, cmd ->
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                launcherState.value = snap.state
                storeReadyState.value = snap.storeReady
                statusState.value = snap.statusMessage
                if (cmd != null) handleWidgetCommand(cmd)
            }
        }

        if (!app.widgetCoordinator.currentSnapshot().storeReady) {
            app.coordinatorExecutor.execute {
                app.widgetCoordinator.loadAndReconcileSync()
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
                        app.stateStore.mutateAsync(
                            transform = { it.copy(favorites = newFavs, extraDesktopPages = newExtraPages) }
                        ) { res ->
                            runOnUiThread {
                                if (isDestroyed) return@runOnUiThread
                                res.onSuccess { saved ->
                                    launcherState.value = saved
                                    statusState.value = "Escritorio guardado"
                                }.onFailure {
                                    statusState.value = "Error al guardar escritorio"
                                }
                            }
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

    private fun handleWidgetCommand(cmd: WidgetUiCommand) {
        when (cmd) {
            is WidgetUiCommand.LaunchBind -> {
                launchedTxToken = cmd.txToken
                val provider = ComponentName.unflattenFromString(cmd.providerShortName) ?: return
                val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, cmd.widgetId)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
                }
                bindLauncher.launch(intent)
            }
            is WidgetUiCommand.LaunchConfig -> {
                launchedTxToken = cmd.txToken
                val cfg = ComponentName.unflattenFromString(cmd.configureComponent) ?: return
                val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = cfg
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, cmd.widgetId)
                }
                configLauncher.launch(intent)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(KEY_PENDING_TX_TOKEN, launchedTxToken)
    }

    override fun onStart() {
        super.onStart()
        app.widgetHost.startListening()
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
        app.widgetCoordinator.detach()
        appIndex.stop()
        super.onDestroy()
    }

    private fun requestHomeRole() {
        val rm = getSystemService(RoleManager::class.java)
        if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) {
            roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME))
        } else {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        }
    }

    private fun formatTime(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    private fun formatDate(): String = SimpleDateFormat("EEE, d MMM", Locale("es")).format(Date())
}
