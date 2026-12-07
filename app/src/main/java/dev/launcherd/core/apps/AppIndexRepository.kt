package dev.launcherd.core.apps

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

data class AppEntry(
    val label: String,
    val packageName: String,
    val className: String,
    val userSerial: Long
) {
    val stableKey: String get() = "$userSerial:$packageName/$className"
}

class AppIndexRepository(
    context: Context,
    private val onUpdated: (List<AppEntry>) -> Unit
) {
    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
    private val executor = Executors.newSingleThreadExecutor()
    private val refreshQueued = AtomicBoolean(false)
    @Volatile private var active = true

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = requestRefresh()
        override fun onPackageAdded(packageName: String, user: UserHandle) = requestRefresh()
        override fun onPackageChanged(packageName: String, user: UserHandle) = requestRefresh()
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = requestRefresh()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = requestRefresh()
    }

    fun start() {
        launcherApps.registerCallback(callback)
        requestRefresh()
    }

    fun stop() {
        active = false
        try { launcherApps.unregisterCallback(callback) } catch (_: Exception) {}
        executor.shutdownNow()
    }

    fun requestRefresh() {
        if (!active || !refreshQueued.compareAndSet(false, true)) return
        try {
            executor.execute {
                refreshQueued.set(false)
                if (!active) return@execute
                val result = mutableListOf<AppEntry>()
                val profiles = try { userManager.userProfiles } catch (_: Exception) { listOf(Process.myUserHandle()) }
                for (profile in profiles) {
                    val serial = userManager.getSerialNumberForUser(profile)
                    val list = try { launcherApps.getActivityList(null, profile) } catch (_: Exception) { emptyList() }
                    for (info in list) {
                        result.add(
                            AppEntry(
                                label = info.label?.toString() ?: info.componentName.packageName,
                                packageName = info.componentName.packageName,
                                className = info.componentName.className,
                                userSerial = serial
                            )
                        )
                    }
                }
                result.sortBy { it.label.lowercase() }
                if (active) onUpdated(result)
            }
        } catch (_: Exception) {
            refreshQueued.set(false)
        }
    }

    /**
     * Fails closed if the target profile serial is unavailable (never silently launches in current profile).
     */
    fun launch(entry: AppEntry): Result<Unit> = runCatching {
        val profile = userManager.getUserForSerialNumber(entry.userSerial)
            ?: throw IllegalStateException("Perfil de usuario no disponible (${entry.userSerial})")
        launcherApps.startMainActivity(
            ComponentName(entry.packageName, entry.className),
            profile,
            null,
            null
        )
    }
}
