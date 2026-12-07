package dev.launcherd.core.widgets

import dev.launcherd.core.persistence.AtomicStateStore
import dev.launcherd.core.persistence.LauncherState
import dev.launcherd.core.persistence.LoadOutcome
import dev.launcherd.core.persistence.PendingWidgetPhase

data class WidgetProviderMeta(
    val providerShortName: String,
    val configureComponent: String?
)

interface WidgetHostBridge {
    fun allocateAppWidgetId(): Int
    fun deleteAppWidgetId(appWidgetId: Int)
    fun getAppWidgetIds(): IntArray
    fun bindAppWidgetIdIfAllowed(appWidgetId: Int, providerShortName: String): Boolean
    fun getProviderMeta(appWidgetId: Int): WidgetProviderMeta?
    fun updateAppWidgetOptions(appWidgetId: Int, widthDp: Int, heightDp: Int)
}

sealed class WidgetUiCommand {
    data class LaunchBind(val txToken: Long, val widgetId: Int, val providerShortName: String) : WidgetUiCommand()
    data class LaunchConfig(val txToken: Long, val widgetId: Int, val configureComponent: String) : WidgetUiCommand()
}

data class CoordinatorSnapshot(
    val revision: Long = 0L,
    val state: LauncherState = LauncherState(),
    val storeReady: Boolean = false,
    val isSaving: Boolean = false,
    val statusIsError: Boolean = false,
    val statusMessage: String = "Inicializando...",
    val activeTxId: Int = LauncherState.INVALID_WIDGET_ID,
    val activeTxToken: Long = 0L
)

/**
 * Process-owned single source of truth for ALL launcher state mutations and widget transactions.
 * Serializes layout saves, startup reconciliation, and bind/config/commit/cancel/resize/remove
 * against CURRENT durable state with monotonic revision and listener identity.
 */
class WidgetTransactionCoordinator(
    private val stateStore: AtomicStateStore,
    private val host: WidgetHostBridge
) {
    private val lock = Any()
    private var snapshot = CoordinatorSnapshot()
    private var nextToken = 1L
    private var nextListenerId = 1L
    private var activeListenerId = 0L
    private var pendingCommand: WidgetUiCommand? = null
    private var listener: ((CoordinatorSnapshot, WidgetUiCommand?) -> Unit)? = null

    fun attach(onUpdate: (CoordinatorSnapshot, WidgetUiCommand?) -> Unit): Long {
        val id: Long
        val snap: CoordinatorSnapshot
        val cmd: WidgetUiCommand?
        synchronized(lock) {
            id = nextListenerId++
            activeListenerId = id
            listener = onUpdate
            snap = snapshot
            cmd = pendingCommand
        }
        onUpdate(snap, cmd)
        return id
    }

    fun detach(listenerId: Long) {
        synchronized(lock) {
            // Only detach if this is still the active listener (never wipe a newer Activity's listener!)
            if (activeListenerId == listenerId) {
                listener = null
            }
        }
    }

    fun ackCommand(txToken: Long) {
        synchronized(lock) {
            val cur = pendingCommand
            val match = when (cur) {
                is WidgetUiCommand.LaunchBind -> cur.txToken == txToken
                is WidgetUiCommand.LaunchConfig -> cur.txToken == txToken
                null -> false
            }
            if (match) pendingCommand = null
        }
    }

    fun onLaunchFailedSync(txToken: Long, reason: String): CoordinatorSnapshot {
        ackCommand(txToken)
        return cancelPendingSync(txToken, "No se pudo abrir diálogo de widget: $reason")
    }

    fun currentSnapshot(): CoordinatorSnapshot = synchronized(lock) { snapshot }

    private fun publish(next: CoordinatorSnapshot, command: WidgetUiCommand? = null) {
        val target: ((CoordinatorSnapshot, WidgetUiCommand?) -> Unit)?
        val stamped: CoordinatorSnapshot
        synchronized(lock) {
            stamped = next.copy(revision = snapshot.revision + 1L)
            snapshot = stamped
            if (command != null) {
                pendingCommand = command
            }
            target = listener
        }
        target?.invoke(stamped, command)
    }

    /**
     * Single-source-of-truth durable layout save (favorites, dockConfigured, desktopPages).
     * Never writes from a separate queue; updates canonical snapshot.state so Activity recreation
     * always observes the saved layout.
     */
    fun saveLayoutSync(
        favorites: List<String>,
        desktopPages: List<dev.launcherd.core.persistence.DesktopPage>,
        dockConfigured: Boolean = true
    ): Result<LauncherState> {
        synchronized(lock) {
            if (!snapshot.storeReady) {
                val err = snapshot.copy(
                    statusIsError = true,
                    statusMessage = "Almacenamiento aún no listo; reintentá en un segundo"
                )
                publish(err)
                return Result.failure(IllegalStateException("Store not ready"))
            }
            if (snapshot.isSaving) {
                return Result.failure(IllegalStateException("Save already in progress"))
            }
            publish(snapshot.copy(isSaving = true, statusIsError = false, statusMessage = "Guardando escritorio..."))
        }
        val res = stateStore.mutateSync { cur ->
            cur.copy(
                favorites = favorites,
                dockConfigured = dockConfigured,
                desktopPages = desktopPages
            )
        }
        res.fold(
            onSuccess = { saved ->
                publish(
                    snapshot.copy(
                        state = saved,
                        isSaving = false,
                        statusIsError = false,
                        statusMessage = "Escritorio guardado"
                    )
                )
            },
            onFailure = { err ->
                publish(
                    snapshot.copy(
                        isSaving = false,
                        statusIsError = true,
                        statusMessage = "Error al guardar: ${err.message ?: "fallo de almacenamiento"}"
                    )
                )
            }
        )
        return res
    }

    fun loadAndReconcileSync(): CoordinatorSnapshot {
        val outcome = stateStore.loadSync()
        return when (outcome) {
            is LoadOutcome.UnsupportedFutureSchema -> {
                val next = snapshot.copy(
                    storeReady = false,
                    statusMessage = "Esquema v${outcome.foundVersion} no soportado (solo lectura)"
                )
                publish(next)
                next
            }
            is LoadOutcome.IoError -> {
                val next = snapshot.copy(
                    storeReady = false,
                    statusMessage = "Error de lectura: ${outcome.message}"
                )
                publish(next)
                next
            }
            is LoadOutcome.Loaded -> {
                val hasActiveTx = synchronized(lock) {
                    snapshot.activeTxId != LauncherState.INVALID_WIDGET_ID &&
                        snapshot.activeTxId == outcome.state.pendingWidgetId
                }
                val hostIds = host.getAppWidgetIds()
                var orphansToDelete: List<Int> = emptyList()
                val res = stateStore.mutateSync { cur ->
                    val rec = WidgetReconciler.reconcile(
                        state = cur,
                        hostAllocatedIds = hostIds,
                        hasActiveInFlightTx = hasActiveTx,
                        hasValidProvider = { id -> host.getProviderMeta(id) != null }
                    )
                    orphansToDelete = rec.ownedOrphanIdsToDelete
                    rec.nextState
                }
                res.fold(
                    onSuccess = { saved ->
                        // Delete owned orphans ONLY AFTER durable commit succeeded
                        for (orphanId in orphansToDelete) {
                            runCatching { host.deleteAppWidgetId(orphanId) }
                        }
                        val msg = if (outcome.recoveredFromBackup) "Estado recuperado desde respaldo" else "Listo"
                        val next = snapshot.copy(state = saved, storeReady = true, statusMessage = msg)
                        publish(next)
                        next
                    },
                    onFailure = {
                        val next = snapshot.copy(
                            state = outcome.state,
                            storeReady = false,
                            statusMessage = "Error al reconciliar estado"
                        )
                        publish(next)
                        next
                    }
                )
            }
        }
    }

    fun startBindSync(providerShortName: String, widthDp: Int): CoordinatorSnapshot {
        val token: Long
        val newId: Int
        synchronized(lock) {
            if (!snapshot.storeReady) return snapshot
            if (snapshot.activeTxId != LauncherState.INVALID_WIDGET_ID ||
                snapshot.state.pendingWidgetId != LauncherState.INVALID_WIDGET_ID
            ) {
                val busy = snapshot.copy(statusMessage = "Operación de widget en curso")
                publish(busy)
                return busy
            }
            newId = host.allocateAppWidgetId()
            token = nextToken++
            snapshot = snapshot.copy(activeTxId = newId, activeTxToken = token)
        }

        val res = stateStore.mutateSync { cur ->
            require(cur.pendingWidgetId == LauncherState.INVALID_WIDGET_ID) { "Widget tx already pending" }
            cur.copy(
                pendingWidgetId = newId,
                pendingPhase = PendingWidgetPhase.BINDING,
                pendingProvider = providerShortName
            )
        }
        return res.fold(
            onSuccess = { saved ->
                if (host.bindAppWidgetIdIfAllowed(newId, providerShortName)) {
                    publish(snapshot.copy(state = saved))
                    completeBindSync(token, newId, providerShortName, widthDp)
                } else {
                    val next = snapshot.copy(state = saved, statusMessage = "Solicitando permiso de widget...")
                    publish(next, WidgetUiCommand.LaunchBind(token, newId, providerShortName))
                    next
                }
            },
            onFailure = {
                synchronized(lock) {
                    if (snapshot.activeTxToken == token) {
                        snapshot = snapshot.copy(activeTxId = LauncherState.INVALID_WIDGET_ID)
                    }
                }
                runCatching { host.deleteAppWidgetId(newId) }
                val err = snapshot.copy(statusMessage = "Error al iniciar vinculación de widget")
                publish(err)
                err
            }
        )
    }

    fun onBindResultSync(txToken: Long, resultOk: Boolean, returnedId: Int, widthDp: Int): CoordinatorSnapshot {
        val cur = synchronized(lock) {
            // Stale or wrong-phase callback guard: NEVER cancel a newer tx or an already-CONFIGURING tx!
            if (txToken != snapshot.activeTxToken ||
                snapshot.activeTxId == LauncherState.INVALID_WIDGET_ID ||
                snapshot.state.pendingPhase != PendingWidgetPhase.BINDING
            ) {
                return snapshot
            }
            snapshot
        }
        val pending = cur.state.pendingWidgetId
        val idMatches = returnedId == pending || (returnedId == LauncherState.INVALID_WIDGET_ID && resultOk)
        return if (resultOk &&
            cur.state.pendingPhase == PendingWidgetPhase.BINDING &&
            pending != LauncherState.INVALID_WIDGET_ID &&
            idMatches &&
            pending in host.getAppWidgetIds()
        ) {
            completeBindSync(txToken, pending, cur.state.pendingProvider, widthDp)
        } else {
            cancelPendingSync(txToken, "Vinculación de widget cancelada")
        }
    }

    private fun completeBindSync(txToken: Long, id: Int, expectedProvider: String, widthDp: Int): CoordinatorSnapshot {
        val meta = host.getProviderMeta(id)
        if (meta == null || meta.providerShortName != expectedProvider) {
            return cancelPendingSync(txToken, "Proveedor de widget no coincide o no disponible")
        }
        val configure = meta.configureComponent
        if (configure != null) {
            val res = stateStore.mutateSync { cur ->
                require(cur.pendingWidgetId == id && cur.pendingPhase == PendingWidgetPhase.BINDING) {
                    "Unexpected pending state for configure"
                }
                cur.copy(pendingPhase = PendingWidgetPhase.CONFIGURING)
            }
            return res.fold(
                onSuccess = { saved ->
                    val next = snapshot.copy(state = saved, statusMessage = "Configurando widget...")
                    publish(next, WidgetUiCommand.LaunchConfig(txToken, id, configure))
                    next
                },
                onFailure = {
                    cancelPendingSync(txToken, "Error al iniciar configuración de widget")
                }
            )
        } else {
            return commitWidgetSync(txToken, id, expectedProvider, widthDp)
        }
    }

    fun onConfigResultSync(txToken: Long, resultOk: Boolean, returnedId: Int, widthDp: Int): CoordinatorSnapshot {
        val cur = synchronized(lock) {
            if (txToken != snapshot.activeTxToken ||
                snapshot.activeTxId == LauncherState.INVALID_WIDGET_ID ||
                snapshot.state.pendingPhase != PendingWidgetPhase.CONFIGURING
            ) {
                return snapshot
            }
            snapshot
        }
        val pending = cur.state.pendingWidgetId
        // Strictly require returnedId == pending
        return if (resultOk &&
            cur.state.pendingPhase == PendingWidgetPhase.CONFIGURING &&
            pending != LauncherState.INVALID_WIDGET_ID &&
            returnedId == pending &&
            pending in host.getAppWidgetIds()
        ) {
            commitWidgetSync(txToken, pending, cur.state.pendingProvider, widthDp)
        } else {
            cancelPendingSync(txToken, "Configuración de widget cancelada")
        }
    }

    private fun commitWidgetSync(txToken: Long, newId: Int, expectedProvider: String, widthDp: Int): CoordinatorSnapshot {
        val meta = host.getProviderMeta(newId)
        if (meta == null || meta.providerShortName != expectedProvider || newId !in host.getAppWidgetIds()) {
            return cancelPendingSync(txToken, "Widget inválido tras configuración")
        }
        var oldToDelete: Int? = null
        val res = stateStore.mutateSync { cur ->
            require(cur.pendingWidgetId == newId) { "Pending widget mismatch on commit" }
            val (next, old) = WidgetReconciler.prepareReplacementCommit(cur, newId)
            oldToDelete = old
            next
        }
        return res.fold(
            onSuccess = { saved ->
                synchronized(lock) {
                    if (snapshot.activeTxToken == txToken) {
                        snapshot = snapshot.copy(activeTxId = LauncherState.INVALID_WIDGET_ID)
                    }
                }
                // Delete previous widget ONLY AFTER durable commit succeeded
                oldToDelete?.let { oldId ->
                    if (oldId in host.getAppWidgetIds()) runCatching { host.deleteAppWidgetId(oldId) }
                }
                runCatching { host.updateAppWidgetOptions(newId, widthDp.coerceAtLeast(180), saved.widgetHeightDp) }
                val next = snapshot.copy(state = saved, statusMessage = "Widget #$newId activo")
                publish(next)
                next
            },
            onFailure = {
                // Do NOT delete newId before durable cleanup! Attempt explicit durable rollback first.
                val rollback = stateStore.mutateSync { cur ->
                    if (cur.pendingWidgetId == newId) {
                        cur.copy(
                            pendingWidgetId = LauncherState.INVALID_WIDGET_ID,
                            pendingPhase = PendingWidgetPhase.NONE,
                            pendingProvider = ""
                        )
                    } else cur
                }
                synchronized(lock) {
                    if (snapshot.activeTxToken == txToken) {
                        snapshot = snapshot.copy(activeTxId = LauncherState.INVALID_WIDGET_ID)
                    }
                }
                val next = rollback.fold(
                    onSuccess = { cleaned ->
                        if (newId in host.getAppWidgetIds()) runCatching { host.deleteAppWidgetId(newId) }
                        snapshot.copy(state = cleaned, statusMessage = "Error al guardar widget (reversión limpia)")
                    },
                    onFailure = {
                        // Leave newId for startup reconciliation; never delete before durable cleanup
                        snapshot.copy(statusMessage = "Error al guardar widget (pendiente de reconciliación)")
                    }
                )
                publish(next)
                next
            }
        )
    }

    private fun cancelPendingSync(txToken: Long, msg: String): CoordinatorSnapshot {
        val pending = synchronized(lock) {
            if (txToken != snapshot.activeTxToken) return snapshot
            val id = snapshot.state.pendingWidgetId
            snapshot = snapshot.copy(activeTxId = LauncherState.INVALID_WIDGET_ID)
            id
        }
        if (pending == LauncherState.INVALID_WIDGET_ID) {
            val next = snapshot.copy(statusMessage = msg)
            publish(next)
            return next
        }
        val res = stateStore.mutateSync { cur ->
            if (cur.pendingWidgetId == pending) {
                cur.copy(
                    pendingWidgetId = LauncherState.INVALID_WIDGET_ID,
                    pendingPhase = PendingWidgetPhase.NONE,
                    pendingProvider = ""
                )
            } else cur
        }
        return res.fold(
            onSuccess = { saved ->
                if (pending in host.getAppWidgetIds()) runCatching { host.deleteAppWidgetId(pending) }
                val next = snapshot.copy(state = saved, statusMessage = msg)
                publish(next)
                next
            },
            onFailure = {
                val next = snapshot.copy(statusMessage = "Error al cancelar widget (pendiente de reconciliación)")
                publish(next)
                next
            }
        )
    }

    fun retryReconcileSync(): CoordinatorSnapshot = loadAndReconcileSync()

    fun assignAppCategorySync(appStableKey: String, targetCategoryId: String?): Result<LauncherState> {
        synchronized(lock) {
            if (!snapshot.storeReady) return Result.failure(IllegalStateException("Store not ready"))
        }
        val res = stateStore.mutateSync { cur ->
            val nextOverrides = cur.appCategoryOverrides.toMutableMap()
            if (targetCategoryId == null) nextOverrides.remove(appStableKey)
            else nextOverrides[appStableKey] = targetCategoryId
            cur.copy(appCategoryOverrides = nextOverrides)
        }
        res.fold(
            onSuccess = { saved ->
                publish(snapshot.copy(state = saved, statusIsError = false, statusMessage = "Categoría actualizada"))
            },
            onFailure = { err ->
                publish(snapshot.copy(statusIsError = true, statusMessage = "Error al mover app: ${err.message}"))
            }
        )
        return res
    }

    fun saveOrganizerSync(
        categories: List<dev.launcherd.core.persistence.AppCategory>,
        overrides: Map<String, String>,
        categoriesInitialized: Boolean = true
    ): Result<LauncherState> {
        synchronized(lock) {
            if (!snapshot.storeReady) return Result.failure(IllegalStateException("Store not ready"))
        }
        val res = stateStore.mutateSync { cur ->
            cur.copy(
                categories = categories,
                categoriesInitialized = categoriesInitialized,
                appCategoryOverrides = overrides
            )
        }
        res.fold(
            onSuccess = { saved ->
                publish(snapshot.copy(state = saved, statusIsError = false, statusMessage = "Organizador guardado"))
            },
            onFailure = { err ->
                publish(snapshot.copy(statusIsError = true, statusMessage = "Error al guardar organizador: ${err.message}"))
            }
        )
        return res
    }

    fun updateGestureSync(
        transform: (dev.launcherd.core.persistence.GestureConfig) -> dev.launcherd.core.persistence.GestureConfig
    ): Result<LauncherState> {
        synchronized(lock) {
            if (!snapshot.storeReady) return Result.failure(IllegalStateException("Store not ready"))
        }
        val res = stateStore.mutateSync { cur -> cur.copy(gestures = transform(cur.gestures)) }
        res.fold(
            onSuccess = { saved ->
                publish(snapshot.copy(state = saved, statusIsError = false, statusMessage = "Gestos guardados"))
            },
            onFailure = { err ->
                publish(snapshot.copy(statusIsError = true, statusMessage = "Error al guardar gestos: ${err.message}"))
            }
        )
        return res
    }

    fun resizeHostedSync(widthDp: Int): CoordinatorSnapshot {
        synchronized(lock) {
            if (!snapshot.storeReady) return snapshot
            if (snapshot.activeTxId != LauncherState.INVALID_WIDGET_ID ||
                snapshot.state.pendingWidgetId != LauncherState.INVALID_WIDGET_ID
            ) {
                val busy = snapshot.copy(statusMessage = "Operación de widget en curso")
                publish(busy)
                return busy
            }
        }
        val res = stateStore.mutateSync { cur ->
            require(cur.pendingWidgetId == LauncherState.INVALID_WIDGET_ID) { "Widget tx in progress" }
            require(cur.hostedWidgetId != LauncherState.INVALID_WIDGET_ID) { "No hosted widget" }
            val nextH = if (cur.widgetHeightDp <= 120) 200 else 120
            cur.copy(widgetHeightDp = nextH)
        }
        return res.fold(
            onSuccess = { saved ->
                runCatching { host.updateAppWidgetOptions(saved.hostedWidgetId, widthDp.coerceAtLeast(180), saved.widgetHeightDp) }
                val next = snapshot.copy(
                    state = saved,
                    statusMessage = "Widget #${saved.hostedWidgetId} ajustado a ${saved.widgetHeightDp}dp"
                )
                publish(next)
                next
            },
            onFailure = {
                val next = snapshot.copy(statusMessage = "Error al redimensionar widget")
                publish(next)
                next
            }
        )
    }

    fun removeHostedSync(): CoordinatorSnapshot {
        synchronized(lock) {
            if (!snapshot.storeReady) return snapshot
            if (snapshot.activeTxId != LauncherState.INVALID_WIDGET_ID ||
                snapshot.state.pendingWidgetId != LauncherState.INVALID_WIDGET_ID
            ) {
                val busy = snapshot.copy(statusMessage = "Operación de widget en curso")
                publish(busy)
                return busy
            }
        }
        var removedId = LauncherState.INVALID_WIDGET_ID
        val res = stateStore.mutateSync { cur ->
            require(cur.pendingWidgetId == LauncherState.INVALID_WIDGET_ID) { "Widget tx in progress" }
            require(cur.hostedWidgetId != LauncherState.INVALID_WIDGET_ID) { "No hosted widget" }
            removedId = cur.hostedWidgetId
            cur.copy(hostedWidgetId = LauncherState.INVALID_WIDGET_ID)
        }
        return res.fold(
            onSuccess = { saved ->
                if (removedId != LauncherState.INVALID_WIDGET_ID && removedId in host.getAppWidgetIds()) {
                    runCatching { host.deleteAppWidgetId(removedId) }
                }
                val next = snapshot.copy(state = saved, statusMessage = "Widget #$removedId eliminado")
                publish(next)
                next
            },
            onFailure = {
                val next = snapshot.copy(statusMessage = "Error al eliminar widget")
                publish(next)
                next
            }
        )
    }
}
