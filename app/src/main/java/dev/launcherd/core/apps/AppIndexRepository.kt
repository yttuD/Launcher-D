package dev.launcherd.core.apps

import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.util.LruCache
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionHandler
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

data class AppEntry(
    val label: String,
    val packageName: String,
    val className: String,
    val userSerial: Long,
    val appCategory: Int = ApplicationInfo.CATEGORY_UNDEFINED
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
    private val inFlightLock = Any()
    private val inFlightCallbacks = HashMap<String, MutableList<(Bitmap?) -> Unit>>()
    private val refreshQueued = AtomicBoolean(false)
    private val iconGeneration = AtomicInteger(0)
    @Volatile private var active = true

    private class KeyedIconTask(val workKey: String, private val block: () -> Unit) : Runnable {
        override fun run() = block()
    }

    private fun completeWorkKey(workKey: String, bmp: Bitmap?) {
        val consumers = synchronized(inFlightLock) { inFlightCallbacks.remove(workKey) }
        consumers?.forEach { it(bmp) }
    }

    // Bounded & coalesced icon decode executor (queue <= 32) with atomic generation-scoped cleanup
    private val iconExecutor = ThreadPoolExecutor(
        1,
        2,
        15L,
        TimeUnit.SECONDS,
        ArrayBlockingQueue(32),
        RejectedExecutionHandler { r, exec ->
            if (!exec.isShutdown) {
                val dropped = exec.queue.poll() as? KeyedIconTask
                if (dropped != null) completeWorkKey(dropped.workKey, null)
                if (!exec.queue.offer(r) && r is KeyedIconTask) {
                    completeWorkKey(r.workKey, null)
                }
            } else if (r is KeyedIconTask) {
                completeWorkKey(r.workKey, null)
            }
        }
    )

    // Bounded <= 8 MiB icon bitmap cache keyed by stableKey + densityDpi
    private val iconCache = object : LruCache<String, Bitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount.coerceAtLeast(1)
    }

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = invalidateAndRefresh(packageName)
        override fun onPackageAdded(packageName: String, user: UserHandle) = invalidateAndRefresh(packageName)
        override fun onPackageChanged(packageName: String, user: UserHandle) = invalidateAndRefresh(packageName)
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
            iconGeneration.incrementAndGet()
            iconCache.evictAll()
            requestRefresh()
        }
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
            iconGeneration.incrementAndGet()
            iconCache.evictAll()
            requestRefresh()
        }
    }

    private fun invalidateAndRefresh(packageName: String) {
        iconGeneration.incrementAndGet()
        val snapshot = iconCache.snapshot()
        for (key in snapshot.keys) {
            if (key.contains(":$packageName/")) iconCache.remove(key)
        }
        requestRefresh()
    }

    fun start() {
        launcherApps.registerCallback(callback)
        requestRefresh()
    }

    fun stop() {
        active = false
        iconGeneration.incrementAndGet()
        try { launcherApps.unregisterCallback(callback) } catch (_: Exception) {}
        val pending = synchronized(inFlightLock) {
            val all = inFlightCallbacks.values.flatten()
            inFlightCallbacks.clear()
            all
        }
        pending.forEach { it(null) }
        iconCache.evictAll()
        executor.shutdownNow()
        iconExecutor.shutdownNow()
    }

    fun getCachedIcon(entry: AppEntry, densityDpi: Int): Bitmap? =
        iconCache.get("${entry.stableKey}@$densityDpi")

    fun loadIconAsync(entry: AppEntry, densityDpi: Int, onLoaded: (Bitmap?) -> Unit) {
        val cacheKey = "${entry.stableKey}@$densityDpi"
        iconCache.get(cacheKey)?.let {
            onLoaded(it)
            return
        }
        if (!active) {
            onLoaded(null)
            return
        }
        val capturedGen = iconGeneration.get()
        val workKey = "$capturedGen:$cacheKey"
        val shouldSubmit: Boolean
        synchronized(inFlightLock) {
            val existing = inFlightCallbacks[workKey]
            if (existing != null) {
                if (existing.size < 8) existing.add(onLoaded) else onLoaded(null)
                shouldSubmit = false
            } else {
                inFlightCallbacks[workKey] = mutableListOf(onLoaded)
                shouldSubmit = true
            }
        }
        if (!shouldSubmit) return
        try {
            iconExecutor.execute(KeyedIconTask(workKey) {
                var resultBmp: Bitmap? = null
                try {
                    if (active && iconGeneration.get() == capturedGen) {
                        resultBmp = runCatching {
                            val profile = userManager.getUserForSerialNumber(entry.userSerial) ?: return@runCatching null
                            val activities = launcherApps.getActivityList(entry.packageName, profile)
                            val info = activities.firstOrNull { it.componentName.className == entry.className }
                                ?: return@runCatching null
                            val drawable = info.getBadgedIcon(densityDpi)
                            drawableToBoundedBitmap(drawable, maxPx = 96)
                        }.getOrNull()
                        if (resultBmp != null && iconGeneration.get() == capturedGen) {
                            iconCache.put(cacheKey, resultBmp)
                        }
                    }
                } finally {
                    val deliver = if (active && iconGeneration.get() == capturedGen) resultBmp else null
                    completeWorkKey(workKey, deliver)
                }
            })
        } catch (_: Exception) {
            completeWorkKey(workKey, null)
        }
    }

    private fun drawableToBoundedBitmap(drawable: Drawable, maxPx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            if (src.width <= maxPx && src.height <= maxPx) return src
            return Bitmap.createScaledBitmap(src, maxPx, maxPx, true)
        }
        val w = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(maxPx) ?: maxPx
        val h = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(maxPx) ?: maxPx
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bmp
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
                                userSerial = serial,
                                appCategory = info.applicationInfo.category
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
