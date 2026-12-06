package dev.launcherd.l01.views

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
import android.view.View
import android.widget.*
import java.util.concurrent.Executors

private const val HOST_ID = 0xD012
private const val PREFS = "l01_views_prefs"
private const val KEY_WIDGET_ID = "widget_id"
private const val KEY_WIDGET_H = "widget_h"
private const val KEY_PENDING_ID = "pending_widget_id"
private const val REQ_BIND = 101
private const val REQ_CONFIG = 102
private const val REQ_ROLE = 103

data class AppEntry(val label: String, val pkg: String, val cls: String)

class MainActivity : Activity() {
    private lateinit var widgetManager: AppWidgetManager
    private lateinit var widgetHost: AppWidgetHost
    private lateinit var launcherApps: LauncherApps
    private val bgExecutor = Executors.newSingleThreadExecutor()

    private var pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var hostedWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var widgetHeightDp = 120
    private var apps: List<AppEntry> = emptyList()

    private lateinit var statusView: TextView
    private lateinit var pageLabel: TextView
    private lateinit var widgetContainer: FrameLayout
    private lateinit var drawerContainer: LinearLayout
    private lateinit var homeContainer: LinearLayout
    private lateinit var appListView: ListView

    private val appsCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = loadAppsAsync()
        override fun onPackageAdded(packageName: String, user: UserHandle) = loadAppsAsync()
        override fun onPackageChanged(packageName: String, user: UserHandle) = loadAppsAsync()
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = loadAppsAsync()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = loadAppsAsync()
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
        widgetHeightDp = prefs.getInt(KEY_WIDGET_H, 120)
        if (savedId != AppWidgetManager.INVALID_APPWIDGET_ID && widgetManager.getAppWidgetInfo(savedId) != null) {
            hostedWidgetId = savedId
        } else if (savedId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            widgetHost.deleteAppWidgetId(savedId)
            prefs.edit().remove(KEY_WIDGET_ID).apply()
        }

        buildUi()
        renderWidget()
        loadAppsAsync()
    }

    private fun buildUi() {
        val root = FrameLayout(this).apply { setBackgroundColor(0xFF0A0F0A.toInt()) }

        homeContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 96, 32, 32)
        }
        pageLabel = TextView(this).apply {
            text = "L01 Views Shell — Page 1: D·Home"
            setTextColor(0xFF66FF00.toInt())
            textSize = 18f
        }
        statusView = TextView(this).apply {
            text = "Ready (L01 Views Shell)"
            setTextColor(0xFFE6FFE6.toInt())
            textSize = 14f
        }

        val navRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        navRow.addView(makeBtn("Feed") { pageLabel.text = "Page 0: D·Feed Placeholder" })
        navRow.addView(makeBtn("Home") { pageLabel.text = "Page 1: D·Home" })
        navRow.addView(makeBtn("Control") { pageLabel.text = "Page 2: D·Control Placeholder" })
        navRow.addView(makeBtn("Drawer") {
            homeContainer.visibility = View.GONE
            drawerContainer.visibility = View.VISIBLE
        })

        val actionRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actionRow.addView(makeBtn("Set HOME") { requestHomeRole() })
        actionRow.addView(makeBtn("Bind") { bindSyntheticWidget() })
        actionRow.addView(makeBtn("Resize") { resizeHostedWidget() })
        actionRow.addView(makeBtn("Remove") { removeHostedWidget() })

        widgetContainer = FrameLayout(this).apply {
            setBackgroundColor(0xFF1A1F1A.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (widgetHeightDp * resources.displayMetrics.density).toInt()
            )
        }

        homeContainer.addView(pageLabel)
        homeContainer.addView(statusView)
        homeContainer.addView(navRow)
        homeContainer.addView(actionRow)
        homeContainer.addView(widgetContainer)

        drawerContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 96, 32, 32)
            visibility = View.GONE
        }
        drawerContainer.addView(makeBtn("Close Drawer") {
            drawerContainer.visibility = View.GONE
            homeContainer.visibility = View.VISIBLE
        })
        appListView = ListView(this).apply {
            setOnItemClickListener { _, _, pos, _ ->
                apps.getOrNull(pos)?.let { launchSafe(it) }
            }
        }
        drawerContainer.addView(appListView)

        root.addView(homeContainer)
        root.addView(drawerContainer)
        setContentView(root)
    }

    private fun makeBtn(label: String, onClick: () -> Unit): Button = Button(this).apply {
        text = label
        setOnClickListener { onClick() }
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
            runOnUiThread {
                apps = list
                appListView.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, list.map { it.label })
            }
        }
    }

    private fun launchSafe(entry: AppEntry) {
        try {
            launcherApps.startMainActivity(ComponentName(entry.pkg, entry.cls), Process.myUserHandle(), null, null)
        } catch (e: Exception) {
            statusView.text = "Launch error: ${entry.label}"
        }
    }

    private fun requestHomeRole() {
        val rm = getSystemService(RoleManager::class.java)
        if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) {
            startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME), REQ_ROLE)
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
            startActivityForResult(intent, REQ_BIND)
        }
    }

    private fun completeBind(id: Int) {
        val info = widgetManager.getAppWidgetInfo(id)
        if (info?.configure != null) {
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                component = info.configure
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            }
            startActivityForResult(intent, REQ_CONFIG)
        } else {
            persistWidget(id)
        }
    }

    @Deprecated("Spike activity result")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            REQ_BIND -> if (resultCode == RESULT_OK && pendingWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                completeBind(pendingWidgetId)
            } else cleanupPending("Bind denied/cancelled")
            REQ_CONFIG -> if (resultCode == RESULT_OK && pendingWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                persistWidget(pendingWidgetId)
            } else cleanupPending("Config cancelled")
            REQ_ROLE -> statusView.text = "HOME role returned"
        }
    }

    private fun persistWidget(id: Int) {
        hostedWidgetId = id
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        val opts = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 200)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 320)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, widgetHeightDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, widgetHeightDp)
        }
        widgetManager.updateAppWidgetOptions(id, opts)
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_WIDGET_ID, id).apply()
        statusView.text = "Widget #$id bound & configured"
        renderWidget()
    }

    private fun resizeHostedWidget() {
        if (hostedWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        widgetHeightDp = if (widgetHeightDp <= 120) 200 else 120
        val opts = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 200)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 320)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, widgetHeightDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, widgetHeightDp)
        }
        widgetManager.updateAppWidgetOptions(hostedWidgetId, opts)
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_WIDGET_H, widgetHeightDp).apply()
        widgetContainer.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            (widgetHeightDp * resources.displayMetrics.density).toInt()
        )
        statusView.text = "Widget #$hostedWidgetId resized to ${widgetHeightDp}dp"
    }

    private fun removeHostedWidget() {
        if (hostedWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            widgetHost.deleteAppWidgetId(hostedWidgetId)
            val old = hostedWidgetId
            hostedWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_WIDGET_ID).apply()
            statusView.text = "Widget #$old removed"
            renderWidget()
        }
    }

    private fun cleanupPending(msg: String) {
        if (pendingWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            widgetHost.deleteAppWidgetId(pendingWidgetId)
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        }
        statusView.text = msg
    }

    private fun renderWidget() {
        widgetContainer.removeAllViews()
        if (hostedWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val info = widgetManager.getAppWidgetInfo(hostedWidgetId)
            val hostView = widgetHost.createView(this, hostedWidgetId, info)
            hostView.setAppWidget(hostedWidgetId, info)
            widgetContainer.addView(hostView)
        }
    }
}
