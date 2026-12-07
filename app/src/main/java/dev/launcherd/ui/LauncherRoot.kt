package dev.launcherd.ui

import android.appwidget.AppWidgetHostView
import android.graphics.Bitmap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import dev.launcherd.core.apps.AppEntry
import dev.launcherd.core.persistence.DesktopPage
import dev.launcherd.core.persistence.LauncherState
import dev.launcherd.core.theme.ThemeTokens
import kotlinx.coroutines.launch

@Composable
private fun OrcaButton(
    label: String,
    tokens: ThemeTokens,
    primary: Boolean = false,
    danger: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit
) {
    val bg = when {
        danger -> Color(0xFF4A1818)
        primary -> tokens.accentPrimary
        else -> tokens.surfaceElevated
    }
    val fg = when {
        danger -> Color(0xFFFFD6D6)
        primary -> tokens.onAccent
        else -> tokens.textPrimary
    }
    val borderColor = when {
        danger -> Color(0xFFFF5A5A)
        primary -> tokens.accentPrimary
        else -> tokens.borderSubtle
    }
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = label
                selected = isSelected
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            text = label,
            style = TextStyle(color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AppIconTile(
    entry: AppEntry?,
    fallbackLabel: String,
    tokens: ThemeTokens,
    densityDpi: Int,
    onLoadIcon: (AppEntry, Int, (Bitmap?) -> Unit) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var bitmap by remember(entry?.stableKey, densityDpi) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(entry?.stableKey, densityDpi) {
        if (entry != null) {
            onLoadIcon(entry, densityDpi) { loaded -> bitmap = loaded }
        }
    }
    val label = entry?.label ?: fallbackLabel
    Column(
        modifier = modifier
            .defaultMinSize(minWidth = 64.dp, minHeight = 68.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.surfaceElevated)
            .border(
                1.dp,
                if (entry != null) tokens.borderSubtle else Color(0xFF664422),
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .semantics { contentDescription = label }
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (entry != null) tokens.accentPrimary.copy(alpha = 0.16f) else Color(0xFF3A2416))
                    .border(1.dp, if (entry != null) tokens.accentPrimary else Color(0xFFFF9944), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = label.take(2).uppercase(),
                    style = TextStyle(
                        color = if (entry != null) tokens.accentPrimary else Color(0xFFFFBB77),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
        BasicText(
            text = label,
            style = TextStyle(color = tokens.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun encodeDraftPages(pages: List<DesktopPage>): String =
    pages.joinToString(";") { "${it.id}~${it.title}~${it.apps.joinToString("|")}" }

private fun decodeDraftPages(raw: String): List<DesktopPage> {
    if (raw.isEmpty()) return emptyList()
    return raw.split(";").mapNotNull { chunk ->
        val p = chunk.split("~")
        if (p.size != 3) null
        else DesktopPage(p[0], p[1], if (p[2].isEmpty()) emptyList() else p[2].split("|"))
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun LauncherRoot(
    tokens: ThemeTokens,
    timeText: String,
    dateText: String,
    apps: List<AppEntry>,
    appsLoaded: Boolean,
    favoriteKeys: List<String>,
    desktopPages: List<DesktopPage>,
    hostedWidgetId: Int,
    widgetHeightDp: Int,
    statusMessage: String,
    statusIsError: Boolean,
    storeReady: Boolean,
    showDrawer: Boolean,
    editMode: Boolean,
    showExperimentalControls: Boolean,
    backHomeSignal: Int,
    onPageChanged: (Int) -> Unit,
    onToggleDrawer: (Boolean) -> Unit,
    onToggleEditMode: (Boolean) -> Unit,
    onLoadAppIcon: (AppEntry, Int, (Bitmap?) -> Unit) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onSaveLayout: (List<String>, List<DesktopPage>, (Boolean) -> Unit) -> Unit,
    onRequestHomeRole: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onBindSyntheticWidget: () -> Unit,
    onResizeWidget: () -> Unit,
    onRemoveWidget: () -> Unit,
    onWidgetContainerWidthMeasured: (Int) -> Unit,
    createHostView: (Int) -> AppWidgetHostView
) {
    // Pages: 0 = Feed, 1 = D·Home, 2..(1+desktopPages.size) = Extra Desktop Pages, last = D·Control
    val totalPages = 3 + desktopPages.size.coerceIn(0, LauncherState.MAX_EXTRA_PAGES)
    val controlPageIndex = totalPages - 1
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { totalPages })
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val densityDpi = (density.density * 160f).toInt().coerceAtLeast(160)

    // Preserve Edit Mode draft across rotation via rememberSaveable
    var draftFavoritesCsv by rememberSaveable(favoriteKeys, editMode) {
        mutableStateOf(favoriteKeys.joinToString(","))
    }
    var draftPagesRaw by rememberSaveable(desktopPages, editMode) {
        mutableStateOf(encodeDraftPages(desktopPages))
    }
    var pendingDeletePageId by rememberSaveable { mutableStateOf<String?>(null) }
    var showLabPanel by rememberSaveable { mutableStateOf(false) }

    val draftFavorites = remember(draftFavoritesCsv) {
        if (draftFavoritesCsv.isEmpty()) emptyList() else draftFavoritesCsv.split(",").filter { it.isNotBlank() }
    }
    val draftPages = remember(draftPagesRaw) { decodeDraftPages(draftPagesRaw) }
    val appsByKey = remember(apps) { apps.associateBy { it.stableKey } }

    LaunchedEffect(pagerState.currentPage) { onPageChanged(pagerState.currentPage) }
    LaunchedEffect(backHomeSignal) {
        if (backHomeSignal > 0 && pagerState.currentPage != 1) {
            pagerState.scrollToPage(1)
        }
    }

    val titleStyle = TextStyle(color = tokens.accentPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    val bodyStyle = TextStyle(color = tokens.textPrimary, fontSize = 14.sp)
    val mutedStyle = TextStyle(color = tokens.textSecondary, fontSize = 12.sp)

    // Explicit Orca Dark Obsidian canvas (zero extra wallpaper permissions required)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bgPrimary)
            .safeDrawingPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Visible status/error banner in ordinary UI (including Stable) whenever relevant
            if (statusIsError || statusMessage.startsWith("Escritorio") || statusMessage.startsWith("Estado recuperado")) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (statusIsError) Color(0xFF3B1515) else tokens.surfaceElevated)
                        .border(
                            1.dp,
                            if (statusIsError) Color(0xFFFF5A5A) else tokens.accentPrimary.copy(alpha = 0.5f),
                            RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    BasicText(
                        text = statusMessage,
                        style = TextStyle(
                            color = if (statusIsError) Color(0xFFFFD6D6) else tokens.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                when {
                    page == 0 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BasicText("D·Feed", style = titleStyle)
                            BasicText("Resumen privado, 100% local y sin telemetría.", style = bodyStyle)
                            BasicText("Aplicaciones indexadas: ${apps.size}", style = mutedStyle)
                            BasicText("Favoritos en Dock: ${favoriteKeys.size}/${LauncherState.MAX_FAVORITES}", style = mutedStyle)
                            BasicText("Páginas extra activas: ${desktopPages.size}/${LauncherState.MAX_EXTRA_PAGES}", style = mutedStyle)
                            BasicText("Lienzo activo: Orca Obsidian (local)", style = mutedStyle)
                        }
                    }

                    page == 1 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(editMode) {
                                    if (!editMode) {
                                        detectVerticalDragGestures { _, dragAmount ->
                                            if (dragAmount < -24f) onToggleDrawer(true)
                                        }
                                    }
                                }
                                .combinedClickable(
                                    onClick = {},
                                    onLongClick = { if (!editMode) onToggleEditMode(true) }
                                )
                                .padding(20.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Top bar: Orca identity + Edit Mode toggle
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    BasicText("ORCA · D·Home", style = titleStyle)
                                    BasicText(dateText, style = mutedStyle)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (editMode) {
                                        OrcaButton("Cancelar", tokens) { onToggleEditMode(false) }
                                        OrcaButton("Guardar", tokens, primary = true) {
                                            onSaveLayout(draftFavorites, draftPages) { ok ->
                                                if (ok) onToggleEditMode(false)
                                            }
                                        }
                                    } else {
                                        OrcaButton("Editar", tokens) { onToggleEditMode(true) }
                                    }
                                }
                            }

                            // Hero Clock card
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(tokens.surfaceElevated)
                                    .border(1.dp, tokens.borderSubtle, RoundedCornerShape(18.dp))
                                    .padding(horizontal = 18.dp, vertical = 14.dp)
                            ) {
                                Column {
                                    BasicText(
                                        text = timeText,
                                        style = TextStyle(
                                            color = tokens.textPrimary,
                                            fontSize = 46.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    BasicText(
                                        text = if (!appsLoaded) "Cargando índice de apps..." else "${apps.size} apps listas · ${desktopPages.size} páginas extra",
                                        style = mutedStyle
                                    )
                                }
                            }

                            // Edit Mode panel
                            if (editMode) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(tokens.surfaceElevated)
                                        .border(1.dp, tokens.accentPrimary, RoundedCornerShape(16.dp))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    BasicText("Modo edición de D·Home", style = titleStyle)
                                    if (!storeReady) {
                                        BasicText(
                                            "Almacenamiento no listo todavía.",
                                            style = TextStyle(color = Color(0xFFFFBB77), fontSize = 12.sp)
                                        )
                                    }

                                    // 1. Desktop Pages management (stable IDs, reorder, non-empty confirm)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BasicText(
                                            "Páginas extra (${draftPages.size}/${LauncherState.MAX_EXTRA_PAGES})",
                                            style = bodyStyle
                                        )
                                        if (draftPages.size < LauncherState.MAX_EXTRA_PAGES) {
                                            OrcaButton("+ Página", tokens, primary = true) {
                                                val nextNum = (1..9).first { n -> draftPages.none { it.id == "p$n" } }
                                                val updated = draftPages + DesktopPage("p$nextNum", "Página $nextNum")
                                                draftPagesRaw = encodeDraftPages(updated)
                                            }
                                        }
                                    }

                                    for ((idx, pg) in draftPages.withIndex()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(tokens.bgPrimary)
                                                .border(1.dp, tokens.borderSubtle, RoundedCornerShape(10.dp))
                                                .padding(8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                BasicText(pg.title, style = bodyStyle)
                                                BasicText("${pg.apps.size} apps · ID ${pg.id}", style = mutedStyle)
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                if (idx > 0) {
                                                    OrcaButton("↑", tokens) {
                                                        val m = draftPages.toMutableList()
                                                        val item = m.removeAt(idx)
                                                        m.add(idx - 1, item)
                                                        draftPagesRaw = encodeDraftPages(m)
                                                    }
                                                }
                                                if (idx < draftPages.lastIndex) {
                                                    OrcaButton("↓", tokens) {
                                                        val m = draftPages.toMutableList()
                                                        val item = m.removeAt(idx)
                                                        m.add(idx + 1, item)
                                                        draftPagesRaw = encodeDraftPages(m)
                                                    }
                                                }
                                                OrcaButton("✕", tokens, danger = true) {
                                                    if (pg.apps.isNotEmpty()) {
                                                        pendingDeletePageId = pg.id
                                                    } else {
                                                        draftPagesRaw = encodeDraftPages(draftPages.filterNot { it.id == pg.id })
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Non-empty page deletion confirmation
                                    val confirmId = pendingDeletePageId
                                    if (confirmId != null) {
                                        val targetPg = draftPages.firstOrNull { it.id == confirmId }
                                        if (targetPg != null) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color(0xFF3B1515))
                                                    .border(1.dp, Color(0xFFFF5A5A), RoundedCornerShape(10.dp))
                                                    .padding(10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                BasicText(
                                                    "¿Eliminar ${targetPg.title} con ${targetPg.apps.size} apps?",
                                                    style = TextStyle(color = Color(0xFFFFD6D6), fontSize = 12.sp),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    OrcaButton("No", tokens) { pendingDeletePageId = null }
                                                    OrcaButton("Sí", tokens, danger = true) {
                                                        draftPagesRaw = encodeDraftPages(draftPages.filterNot { it.id == confirmId })
                                                        pendingDeletePageId = null
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // 2. Favorite Dock Reordering + Removing Unavailable Apps
                                    BasicText("Orden del Dock (${draftFavorites.size}/${LauncherState.MAX_FAVORITES})", style = bodyStyle)
                                    for ((idx, key) in draftFavorites.withIndex()) {
                                        val entry = appsByKey[key]
                                        val label = entry?.label ?: if (!appsLoaded) "Cargando..." else "No disponible (${key.substringAfter(':').substringBefore('/')})"
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(tokens.bgPrimary)
                                                .padding(8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            BasicText(label, style = bodyStyle, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                if (idx > 0) {
                                                    OrcaButton("↑", tokens) {
                                                        val m = draftFavorites.toMutableList()
                                                        val it = m.removeAt(idx)
                                                        m.add(idx - 1, it)
                                                        draftFavoritesCsv = m.joinToString(",")
                                                    }
                                                }
                                                if (idx < draftFavorites.lastIndex) {
                                                    OrcaButton("↓", tokens) {
                                                        val m = draftFavorites.toMutableList()
                                                        val it = m.removeAt(idx)
                                                        m.add(idx + 1, it)
                                                        draftFavoritesCsv = m.joinToString(",")
                                                    }
                                                }
                                                OrcaButton("✕", tokens, danger = true) {
                                                    draftFavoritesCsv = draftFavorites.filterNot { it == key }.joinToString(",")
                                                }
                                            }
                                        }
                                    }

                                    // 3. Add apps to Dock
                                    BasicText("Agregar al Dock:", style = mutedStyle)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        for (app in apps.take(12)) {
                                            val isFav = app.stableKey in draftFavorites
                                            OrcaButton(
                                                label = if (isFav) "✓ ${app.label}" else "+ ${app.label}",
                                                tokens = tokens,
                                                primary = isFav,
                                                isSelected = isFav
                                            ) {
                                                val updated = if (isFav) {
                                                    draftFavorites - app.stableKey
                                                } else if (draftFavorites.size < LauncherState.MAX_FAVORITES) {
                                                    draftFavorites + app.stableKey
                                                } else draftFavorites
                                                draftFavoritesCsv = updated.joinToString(",")
                                            }
                                        }
                                    }
                                }
                            }

                            // Widget host surface (clean when no widget is active)
                            if (hostedWidgetId != LauncherState.INVALID_WIDGET_ID) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(widgetHeightDp.dp)
                                        .onSizeChanged { size ->
                                            val widthDp = (size.width / density.density).toInt()
                                            if (widthDp > 0) onWidgetContainerWidthMeasured(widthDp)
                                        }
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(tokens.surfaceElevated)
                                        .border(1.dp, tokens.accentPrimary, RoundedCornerShape(16.dp))
                                        .padding(6.dp)
                                ) {
                                    key(hostedWidgetId) {
                                        AndroidView(
                                            factory = { createHostView(hostedWidgetId) },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }

                            // Favorites Dock with REAL APP ICONS
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                BasicText("Dock de favoritos", style = mutedStyle)
                                val displayKeys = if (favoriteKeys.isNotEmpty()) favoriteKeys else apps.take(4).map { it.stableKey }
                                if (displayKeys.isEmpty()) {
                                    BasicText(
                                        if (!appsLoaded) "Cargando aplicaciones..." else "Tocá 'Editar' para fijar tus apps favoritas.",
                                        style = mutedStyle
                                    )
                                } else {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        for (key in displayKeys) {
                                            val entry = appsByKey[key]
                                            val fallback = if (!appsLoaded) "Cargando" else "No disp."
                                            AppIconTile(
                                                entry = entry,
                                                fallbackLabel = fallback,
                                                tokens = tokens,
                                                densityDpi = densityDpi,
                                                onLoadIcon = onLoadAppIcon,
                                                onClick = { if (entry != null) onLaunchApp(entry) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    page == controlPageIndex -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BasicText("D·Control", style = titleStyle)
                            BasicText("Ajustes esenciales de Launcher-D · Identidad Orca.", style = bodyStyle)
                            OrcaButton("Elegir como Launcher predeterminado", tokens, primary = true) { onRequestHomeRole() }
                            OrcaButton("Abrir ajustes de Inicio", tokens) { onOpenHomeSettings() }

                            if (showExperimentalControls) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OrcaButton(
                                    label = if (showLabPanel) "Ocultar Laboratorio Experimental" else "Laboratorio Experimental",
                                    tokens = tokens
                                ) { showLabPanel = !showLabPanel }
                                if (showLabPanel) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(tokens.surfaceElevated)
                                            .border(1.dp, tokens.borderSubtle, RoundedCornerShape(14.dp))
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        BasicText("Estado: $statusMessage", style = mutedStyle)
                                        BasicText(
                                            "Widget ID: ${if (hostedWidgetId == LauncherState.INVALID_WIDGET_ID) "ninguno" else "#$hostedWidgetId (${widgetHeightDp}dp)"}",
                                            style = mutedStyle
                                        )
                                        OrcaButton("Vincular Widget Sintético", tokens, primary = true) { onBindSyntheticWidget() }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OrcaButton("Redimensionar", tokens) { onResizeWidget() }
                                            OrcaButton("Quitar Widget", tokens) { onRemoveWidget() }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // Extra Desktop Page (index 2..(1+desktopPages.size)) with REAL app placement!
                        val extraIdx = page - 2
                        val currentPageObj = desktopPages.getOrNull(extraIdx)
                        val draftPageObj = draftPages.firstOrNull { it.id == currentPageObj?.id }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    BasicText(currentPageObj?.title ?: "Página ${extraIdx + 1}", style = titleStyle)
                                    BasicText("ID: ${currentPageObj?.id ?: "-"} · ${currentPageObj?.apps?.size ?: 0}/${LauncherState.MAX_APPS_PER_PAGE} apps", style = mutedStyle)
                                }
                                if (editMode) {
                                    OrcaButton("Guardar", tokens, primary = true) {
                                        onSaveLayout(draftFavorites, draftPages) { ok ->
                                            if (ok) onToggleEditMode(false)
                                        }
                                    }
                                } else {
                                    OrcaButton("Editar", tokens) { onToggleEditMode(true) }
                                }
                            }

                            val placedKeys = if (editMode && draftPageObj != null) draftPageObj.apps else currentPageObj?.apps.orEmpty()
                            if (placedKeys.isEmpty()) {
                                BasicText(
                                    "Página vacía. Tocá 'Editar' para colocar apps en esta página.",
                                    style = mutedStyle
                                )
                            } else {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    for (key in placedKeys) {
                                        val entry = appsByKey[key]
                                        AppIconTile(
                                            entry = entry,
                                            fallbackLabel = if (!appsLoaded) "Cargando" else "No disp.",
                                            tokens = tokens,
                                            densityDpi = densityDpi,
                                            onLoadIcon = onLoadAppIcon,
                                            onClick = {
                                                if (editMode && draftPageObj != null) {
                                                    val updated = draftPages.map { p ->
                                                        if (p.id == draftPageObj.id) p.copy(apps = p.apps - key) else p
                                                    }
                                                    draftPagesRaw = encodeDraftPages(updated)
                                                } else if (entry != null) {
                                                    onLaunchApp(entry)
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            if (editMode && draftPageObj != null) {
                                BasicText("Colocar apps en ${draftPageObj.title}:", style = bodyStyle)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    for (app in apps.take(12)) {
                                        val placed = app.stableKey in draftPageObj.apps
                                        OrcaButton(
                                            label = if (placed) "✓ ${app.label}" else "+ ${app.label}",
                                            tokens = tokens,
                                            primary = placed,
                                            isSelected = placed
                                        ) {
                                            val updated = draftPages.map { p ->
                                                if (p.id != draftPageObj.id) p
                                                else if (placed) p.copy(apps = p.apps - app.stableKey)
                                                else if (p.apps.size < LauncherState.MAX_APPS_PER_PAGE) p.copy(apps = p.apps + app.stableKey)
                                                else p
                                            }
                                            draftPagesRaw = encodeDraftPages(updated)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Navigation Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.surfaceElevated)
                    .border(1.dp, tokens.borderSubtle)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                OrcaButton("Feed", tokens, primary = pagerState.currentPage == 0, isSelected = pagerState.currentPage == 0) {
                    scope.launch { pagerState.animateScrollToPage(0) }
                }
                OrcaButton("Inicio", tokens, primary = pagerState.currentPage == 1, isSelected = pagerState.currentPage == 1) {
                    scope.launch { pagerState.animateScrollToPage(1) }
                }
                OrcaButton("Cajón", tokens, primary = showDrawer, isSelected = showDrawer) {
                    onToggleDrawer(!showDrawer)
                }
                OrcaButton(
                    "Control",
                    tokens,
                    primary = pagerState.currentPage == controlPageIndex,
                    isSelected = pagerState.currentPage == controlPageIndex
                ) {
                    scope.launch { pagerState.animateScrollToPage(controlPageIndex) }
                }
            }
        }

        // App Drawer Overlay with REAL APP ICONS
        if (showDrawer) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tokens.bgPrimary)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicText("Cajón de apps (${apps.size})", style = titleStyle)
                    OrcaButton("Cerrar", tokens, primary = true) { onToggleDrawer(false) }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(apps, key = { it.stableKey }) { entry ->
                        var bmp by remember(entry.stableKey, densityDpi) { mutableStateOf<Bitmap?>(null) }
                        LaunchedEffect(entry.stableKey, densityDpi) {
                            onLoadAppIcon(entry, densityDpi) { loaded -> bmp = loaded }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.surfaceElevated)
                                .border(1.dp, tokens.borderSubtle, RoundedCornerShape(12.dp))
                                .clickable {
                                    onToggleDrawer(false)
                                    onLaunchApp(entry)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val icon = bmp
                            if (icon != null) {
                                Image(
                                    bitmap = icon.asImageBitmap(),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(tokens.accentPrimary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    BasicText(
                                        entry.label.take(2).uppercase(),
                                        style = TextStyle(color = tokens.accentPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(entry.label, style = bodyStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                BasicText(entry.packageName, style = mutedStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}
