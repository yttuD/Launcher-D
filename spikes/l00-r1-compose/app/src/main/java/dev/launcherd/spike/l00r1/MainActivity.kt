package dev.launcherd.spike.l00r1

import android.app.Activity
import android.app.role.RoleManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.os.Bundle
import android.os.Process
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

private const val HOST_ID = 0xD001
private const val PREFS_NAME = "spike_l00_r1_prefs"
private const val KEY_WIDGET_ID = "hosted_widget_id"
private const val KEY_WIDGET_HEIGHT_DP = "hosted_widget_height_dp"

class MainActivity : ComponentActivity() {

    private lateinit var appWidgetManager: AppWidgetManager
    private lateinit var appWidgetHost: AppWidgetHost
    private lateinit var launcherApps: LauncherApps

    private var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private val hostedWidgetIdState = mutableStateOf(AppWidgetManager.INVALID_APPWIDGET_ID)
    private val widgetHeightDpState = mutableStateOf(120)
    private val statusMessageState = mutableStateOf("Ready (Spike L00-R1)")

    private val bindWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && pendingWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            completeWidgetBind(pendingWidgetId)
        } else {
            if (pendingWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                appWidgetHost.deleteAppWidgetId(pendingWidgetId)
                pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            }
            statusMessageState.value = "Widget bind cancelled"
        }
    }

    private val configureWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && pendingWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            persistWidget(pendingWidgetId)
        } else {
            if (pendingWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                appWidgetHost.deleteAppWidgetId(pendingWidgetId)
                pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            }
            statusMessageState.value = "Widget config cancelled"
        }
    }

    private val roleRequestLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        statusMessageState.value = "HOME role flow returned"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appWidgetManager = AppWidgetManager.getInstance(this)
        appWidgetHost = AppWidgetHost(this, HOST_ID)
        launcherApps = getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps

        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedId = prefs.getInt(KEY_WIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        widgetHeightDpState.value = prefs.getInt(KEY_WIDGET_HEIGHT_DP, 120)
        if (savedId != AppWidgetManager.INVALID_APPWIDGET_ID && appWidgetManager.getAppWidgetInfo(savedId) != null) {
            hostedWidgetIdState.value = savedId
        } else if (savedId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            // Safe recovery if provider was removed
            appWidgetHost.deleteAppWidgetId(savedId)
            prefs.edit().remove(KEY_WIDGET_ID).apply()
        }

        val installedApps = launcherApps.getActivityList(null, Process.myUserHandle())
            .sortedBy { it.label.toString().lowercase() }

        setContent {
            SpikeRoot(
                apps = installedApps,
                hostedWidgetId = hostedWidgetIdState.value,
                widgetHeightDp = widgetHeightDpState.value,
                statusMessage = statusMessageState.value,
                onLaunchApp = { info ->
                    launcherApps.startMainActivity(info.componentName, info.user, null, null)
                },
                onRequestHomeRole = { requestHomeRole() },
                onOpenHomeSettings = { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) },
                onBindSyntheticWidget = { bindSyntheticWidget() },
                onToggleWidgetSize = { toggleWidgetSize() },
                onRemoveWidget = { removeHostedWidget() },
                createHostView = { id ->
                    val info = appWidgetManager.getAppWidgetInfo(id)
                    appWidgetHost.createView(this, id, info).apply {
                        setAppWidget(id, info)
                    }
                }
            )
        }
    }

    override fun onStart() {
        super.onStart()
        appWidgetHost.startListening()
    }

    override fun onStop() {
        super.onStop()
        appWidgetHost.stopListening()
    }

    private fun requestHomeRole() {
        val roleManager = getSystemService(RoleManager::class.java)
        if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
            roleRequestLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
        } else {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        }
    }

    private fun bindSyntheticWidget() {
        removeHostedWidget()
        val id = appWidgetHost.allocateAppWidgetId()
        pendingWidgetId = id
        val provider = ComponentName(this, SpikeTestWidgetProvider::class.java)
        val allowed = appWidgetManager.bindAppWidgetIdIfAllowed(id, provider)
        if (allowed) {
            completeWidgetBind(id)
        } else {
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
            }
            bindWidgetLauncher.launch(intent)
        }
    }

    private fun completeWidgetBind(id: Int) {
        val info = appWidgetManager.getAppWidgetInfo(id)
        if (info?.configure != null) {
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                component = info.configure
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            }
            configureWidgetLauncher.launch(intent)
        } else {
            persistWidget(id)
        }
    }

    private fun persistWidget(id: Int) {
        hostedWidgetIdState.value = id
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_WIDGET_ID, id)
            .apply()
        statusMessageState.value = "Widget #$id bound & persisted"
    }

    private fun toggleWidgetSize() {
        val next = if (widgetHeightDpState.value <= 120) 200 else 120
        widgetHeightDpState.value = next
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_WIDGET_HEIGHT_DP, next)
            .apply()
        statusMessageState.value = "Widget resized to ${next}dp"
    }

    private fun removeHostedWidget() {
        val current = hostedWidgetIdState.value
        if (current != AppWidgetManager.INVALID_APPWIDGET_ID) {
            appWidgetHost.deleteAppWidgetId(current)
            hostedWidgetIdState.value = AppWidgetManager.INVALID_APPWIDGET_ID
            getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_WIDGET_ID)
                .apply()
            statusMessageState.value = "Widget #$current removed"
        }
    }
}

@Composable
private fun SpikeRoot(
    apps: List<LauncherActivityInfo>,
    hostedWidgetId: Int,
    widgetHeightDp: Int,
    statusMessage: String,
    onLaunchApp: (LauncherActivityInfo) -> Unit,
    onRequestHomeRole: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onBindSyntheticWidget: () -> Unit,
    onToggleWidgetSize: () -> Unit,
    onRemoveWidget: () -> Unit,
    createHostView: (Int) -> android.appwidget.AppWidgetHostView
) {
    val bg = Color(0xFF0A0F0A)
    val surface = Color(0xFF1A1F1A)
    val primary = Color(0xFF66FF00)
    val textLight = Color(0xFFE6FFE6)

    val pagerState = rememberPagerState(initialPage = 1, pageCount = { 3 })
    var showDrawer by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .safeDrawingPadding()
    ) {
        if (showDrawer) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("App Drawer (${apps.size})", color = primary)
                    Button(onClick = { showDrawer = false }) { Text("Close") }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(apps, key = { it.componentName.flattenToShortString() }) { app ->
                        Text(
                            text = app.label.toString(),
                            color = textLight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onLaunchApp(app) }
                                .padding(vertical = 12.dp, horizontal = 8.dp)
                        )
                    }
                }
            }
        } else {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (page) {
                    0 -> Column(
                        modifier = Modifier.fillMaxSize().padding(20.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("Page 0: D·Feed Placeholder (Spike)", color = primary)
                        Text("Swipe right to return to Home.", color = textLight)
                    }
                    1 -> Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Launcher-D Disposable Spike (L00-R1)", color = primary)
                        Text(statusMessage, color = textLight)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onRequestHomeRole) { Text("Set HOME") }
                            Button(onClick = onOpenHomeSettings) { Text("HOME Settings") }
                            Button(onClick = { showDrawer = true }) { Text("Drawer") }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onBindSyntheticWidget) { Text("Bind Widget") }
                            Button(onClick = onToggleWidgetSize, enabled = hostedWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                                Text("Resize")
                            }
                            Button(onClick = onRemoveWidget, enabled = hostedWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                                Text("Remove")
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(widgetHeightDp.dp)
                                .background(surface),
                            contentAlignment = Alignment.Center
                        ) {
                            if (hostedWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                                key(hostedWidgetId) {
                                    AndroidView(
                                        factory = { createHostView(hostedWidgetId) },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            } else {
                                Text("No widget bound", color = textLight)
                            }
                        }
                    }
                    2 -> Column(
                        modifier = Modifier.fillMaxSize().padding(20.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("Page 2: D·Control Placeholder (Spike)", color = primary)
                        Text("Swipe left to return to Home.", color = textLight)
                    }
                }
            }
        }
    }
}
