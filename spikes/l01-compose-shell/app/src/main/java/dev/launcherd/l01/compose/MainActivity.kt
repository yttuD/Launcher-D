package dev.launcherd.l01.compose

import android.app.Activity
import android.app.role.RoleManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.os.Bundle
import android.os.Process
import android.os.UserHandle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import java.util.concurrent.Executors

private const val HOST_ID = 0xD011
private const val PREFS = "l01_compose_prefs"
private const val KEY_WIDGET_ID = "widget_id"
private const val KEY_WIDGET_H = "widget_h"
private const val KEY_PENDING_ID = "pending_widget_id"

data class AppEntry(val label: String, val pkg: String, val cls: String)

class MainActivity : ComponentActivity() {
    private lateinit var widgetManager: AppWidgetManager
    private lateinit var widgetHost: AppWidgetHost
    private lateinit var launcherApps: LauncherApps
    private val bgExecutor = Executors.newSingleThreadExecutor()

    private var pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private val appsState = mutableStateOf<List<AppEntry>>(emptyList())
    private val hostedWidgetIdState = mutableStateOf(AppWidgetManager.INVALID_APPWIDGET_ID)
    private val widgetHeightDpState = mutableStateOf(120)
    private val statusState = mutableStateOf("Ready (L01 Compose Shell)")

    private val appsCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = loadAppsAsync()
        override fun onPackageAdded(packageName: String, user: UserHandle) = loadAppsAsync()
        override fun onPackageChanged(packageName: String, user: UserHandle) = loadAppsAsync()
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = loadAppsAsync()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = loadAppsAsync()
    }

    private val bindLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK && pendingWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            completeBind(pendingWidgetId)
        } else {
            cleanupPending("Bind denied/cancelled")
        }
    }

    private val configLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK && pendingWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            persistWidget(pendingWidgetId)
        } else {
            cleanupPending("Config cancelled")
        }
    }

    private val roleLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        statusState.value = "HOME role returned"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgetManager = AppWidgetManager.getInstance(this)
        widgetHost = AppWidgetHost(this, HOST_ID)
        launcherApps = getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        launcherApps.registerCallback(appsCallback)

        pendingWidgetId = savedInstanceState?.getInt(KEY_PENDING_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID

        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val savedId = prefs.getInt(KEY_WIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        widgetHeightDpState.value = prefs.getInt(KEY_WIDGET_H, 120)
        if (savedId != AppWidgetManager.INVALID_APPWIDGET_ID && widgetManager.getAppWidgetInfo(savedId) != null) {
            hostedWidgetIdState.value = savedId
        } else if (savedId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            widgetHost.deleteAppWidgetId(savedId)
            prefs.edit().remove(KEY_WIDGET_ID).apply()
        }

        loadAppsAsync()

        setContent {
            ComposeShellRoot(
                apps = appsState.value,
                hostedWidgetId = hostedWidgetIdState.value,
                widgetHeightDp = widgetHeightDpState.value,
                status = statusState.value,
                onLaunchApp = { entry -> launchSafe(entry) },
                onHomeRole = { requestHomeRole() },
                onHomeSettings = { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) },
                onBindWidget = { bindSyntheticWidget() },
                onResizeWidget = { resizeHostedWidget() },
                onRemoveWidget = { removeHostedWidget() },
                createHostView = { id ->
                    val info = widgetManager.getAppWidgetInfo(id)
                    widgetHost.createView(this, id, info).apply { setAppWidget(id, info) }
                }
            )
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_PENDING_ID, pendingWidgetId)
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
        launcherApps.unregisterCallback(appsCallback)
        bgExecutor.shutdownNow()
        super.onDestroy()
    }

    private fun loadAppsAsync() {
        bgExecutor.execute {
            val list = launcherApps.getActivityList(null, Process.myUserHandle())
                .map { AppEntry(it.label.toString(), it.componentName.packageName, it.componentName.className) }
                .sortedBy { it.label.lowercase() }
            runOnUiThread { appsState.value = list }
        }
    }

    private fun launchSafe(entry: AppEntry) {
        try {
            launcherApps.startMainActivity(ComponentName(entry.pkg, entry.cls), Process.myUserHandle(), null, null)
        } catch (e: Exception) {
            statusState.value = "Launch error: ${entry.label}"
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

    private fun bindSyntheticWidget() {
        removeHostedWidget()
        val id = widgetHost.allocateAppWidgetId()
        pendingWidgetId = id
        val provider = ComponentName(this, L01TestWidgetProvider::class.java)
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
            persistWidget(id)
        }
    }

    private fun persistWidget(id: Int) {
        hostedWidgetIdState.value = id
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        val h = widgetHeightDpState.value
        val opts = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 200)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 320)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, h)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, h)
        }
        widgetManager.updateAppWidgetOptions(id, opts)
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_WIDGET_ID, id).apply()
        statusState.value = "Widget #$id bound & configured"
    }

    private fun resizeHostedWidget() {
        val id = hostedWidgetIdState.value
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val next = if (widgetHeightDpState.value <= 120) 200 else 120
        widgetHeightDpState.value = next
        val opts = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 200)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 320)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, next)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, next)
        }
        widgetManager.updateAppWidgetOptions(id, opts)
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_WIDGET_H, next).apply()
        statusState.value = "Widget #$id resized to ${next}dp"
    }

    private fun removeHostedWidget() {
        val id = hostedWidgetIdState.value
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            widgetHost.deleteAppWidgetId(id)
            hostedWidgetIdState.value = AppWidgetManager.INVALID_APPWIDGET_ID
            getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_WIDGET_ID).apply()
            statusState.value = "Widget #$id removed"
        }
    }

    private fun cleanupPending(msg: String) {
        if (pendingWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            widgetHost.deleteAppWidgetId(pendingWidgetId)
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        }
        statusState.value = msg
    }
}

@Composable
private fun ShellBtn(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(Color(0xFF1A1F1A))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        BasicText(label, style = TextStyle(color = Color(0xFF66FF00), fontSize = 13.sp))
    }
}

@Composable
private fun ComposeShellRoot(
    apps: List<AppEntry>,
    hostedWidgetId: Int,
    widgetHeightDp: Int,
    status: String,
    onLaunchApp: (AppEntry) -> Unit,
    onHomeRole: () -> Unit,
    onHomeSettings: () -> Unit,
    onBindWidget: () -> Unit,
    onResizeWidget: () -> Unit,
    onRemoveWidget: () -> Unit,
    createHostView: (Int) -> android.appwidget.AppWidgetHostView
) {
    val bg = Color(0xFF0A0F0A)
    val surface = Color(0xFF1A1F1A)
    val primaryStyle = TextStyle(color = Color(0xFF66FF00), fontSize = 16.sp)
    val bodyStyle = TextStyle(color = Color(0xFFE6FFE6), fontSize = 14.sp)
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { 3 })
    var showDrawer by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(bg).safeDrawingPadding()) {
        if (showDrawer) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicText("App Drawer (${apps.size})", style = primaryStyle)
                    ShellBtn("Close") { showDrawer = false }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(apps, key = { "${it.pkg}/${it.cls}" }) { app ->
                        BasicText(
                            text = app.label,
                            style = bodyStyle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onLaunchApp(app) }
                                .padding(vertical = 12.dp, horizontal = 8.dp)
                        )
                    }
                }
            }
        } else {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                when (page) {
                    0 -> Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.Center) {
                        BasicText("Page 0: D·Feed Placeholder", style = primaryStyle)
                        BasicText("Swipe right to return to Home.", style = bodyStyle)
                    }
                    1 -> Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        BasicText("L01 Compose Shell (No Material3)", style = primaryStyle)
                        BasicText(status, style = bodyStyle)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ShellBtn("Set HOME", onHomeRole)
                            ShellBtn("Settings", onHomeSettings)
                            ShellBtn("Drawer") { showDrawer = true }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ShellBtn("Bind Widget", onBindWidget)
                            ShellBtn("Resize", onResizeWidget)
                            ShellBtn("Remove", onRemoveWidget)
                        }
                        Box(
                            modifier = Modifier.fillMaxWidth().height(widgetHeightDp.dp).background(surface),
                            contentAlignment = Alignment.Center
                        ) {
                            if (hostedWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                                key(hostedWidgetId) {
                                    AndroidView(factory = { createHostView(hostedWidgetId) }, modifier = Modifier.fillMaxSize())
                                }
                            } else {
                                BasicText("No widget bound", style = bodyStyle)
                            }
                        }
                    }
                    2 -> Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.Center) {
                        BasicText("Page 2: D·Control Placeholder", style = primaryStyle)
                        BasicText("Swipe left to return to Home.", style = bodyStyle)
                    }
                }
            }
        }
    }
}
