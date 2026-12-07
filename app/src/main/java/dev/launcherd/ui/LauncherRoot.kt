package dev.launcherd.ui

import android.appwidget.AppWidgetHostView
import android.graphics.Bitmap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
import dev.launcherd.core.organizer.AppOrganizerEngine
import dev.launcherd.core.persistence.AppCategory
import dev.launcherd.core.persistence.DesktopPage
import dev.launcherd.core.persistence.GestureAction
import dev.launcherd.core.persistence.GestureConfig
import dev.launcherd.core.persistence.LauncherState
import dev.launcherd.core.search.SearchEngine
import dev.launcherd.core.search.SearchResultItem
import dev.launcherd.core.theme.ThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun parseColorHex(hex: String, fallback: Color): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)

private fun categoryGlyph(iconKey: String): String = when (iconKey) {
    "work" -> "◆"
    "chat" -> "●"
    "media" -> "▶"
    "game" -> "★"
    "tools" -> "⚙"
    "folder" -> "▤"
    else -> "■"
}

@Composable
private fun OrcaButton(
    label: String,
    tokens: ThemeTokens,
    primary: Boolean = false,
    danger: Boolean = false,
    enabled: Boolean = true,
    isSelected: Boolean = false,
    a11yLabel: String = label,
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
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .semantics {
                contentDescription = a11yLabel
                selected = isSelected
            }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            text = label,
            style = TextStyle(color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun AppIconTile(
    entry: AppEntry?,
    fallbackLabel: String,
    tokens: ThemeTokens,
    densityDpi: Int,
    appsVersion: Int,
    onLoadIcon: (AppEntry, Int, (Bitmap?) -> Unit) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val expectedKey = entry?.stableKey
    var bitmap by remember(expectedKey, densityDpi, appsVersion) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(expectedKey, densityDpi, appsVersion) {
        if (entry != null) {
            onLoadIcon(entry, densityDpi) { loaded ->
                if (entry.stableKey == expectedKey) {
                    bitmap = loaded
                }
            }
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
                contentScale = ContentScale.Fit,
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
    appsVersion: Int,
    favoriteKeys: List<String>,
    dockConfigured: Boolean,
    desktopPages: List<DesktopPage>,
    categories: List<AppCategory>,
    categoriesInitialized: Boolean,
    appCategoryOverrides: Map<String, String>,
    gestures: GestureConfig,
    hostedWidgetId: Int,
    widgetHeightDp: Int,
    statusMessage: String,
    statusIsError: Boolean,
    storeReady: Boolean,
    isSaving: Boolean,
    reduceMotion: Boolean,
    showDrawer: Boolean,
    showSearch: Boolean,
    editMode: Boolean,
    showExperimentalControls: Boolean,
    backHomeSignal: Int,
    onPageChanged: (Int) -> Unit,
    onToggleDrawer: (Boolean) -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onSaveOrganizer: (List<AppCategory>, Map<String, String>, Boolean) -> Unit,
    onAssignAppCategory: (String, String?) -> Unit,
    onUpdateGesture: ((GestureConfig) -> GestureConfig) -> Unit,
    onOpenSystemSetting: (String) -> Unit,
    onOpenWebSearch: (String) -> Unit,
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
    val drawerDragThresholdPx = with(density) { 48.dp.toPx() }

    // Preserve Edit Mode draft across rotation via rememberSaveable (only re-seeded when entering edit mode)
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

    fun navigateToPage(target: Int) {
        if (isSaving) return
        scope.launch {
            if (reduceMotion) pagerState.scrollToPage(target) else pagerState.animateScrollToPage(target)
        }
    }

    val effectiveCats = remember(categories, categoriesInitialized) {
        AppOrganizerEngine.effectiveCategories(categories, categoriesInitialized)
    }
    var selectedCategoryId by rememberSaveable { mutableStateOf(AppOrganizerEngine.CATEGORY_ALL) }
    var showCategoryEditor by rememberSaveable { mutableStateOf(false) }
    var editingCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var newCategoryName by rememberSaveable { mutableStateOf("") }
    var newCategoryColor by rememberSaveable { mutableStateOf("#66FF00") }
    var newCategoryIcon by rememberSaveable { mutableStateOf("folder") }
    var pendingDeleteCatId by rememberSaveable { mutableStateOf<String?>(null) }
    var movingAppKey by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    // Off-main preindexing and cancelable latest-query-wins search (R2-C)
    var preindexedApps by remember { mutableStateOf<List<SearchEngine.PreindexedApp>>(emptyList()) }
    LaunchedEffect(apps) {
        preindexedApps = withContext(Dispatchers.Default) { SearchEngine.preindexApps(apps) }
    }
    var searchResults by remember { mutableStateOf<List<SearchResultItem>>(emptyList()) }
    LaunchedEffect(searchQuery, preindexedApps, effectiveCats) {
        searchResults = if (searchQuery.isBlank()) {
            emptyList()
        } else {
            withContext(Dispatchers.Default) {
                SearchEngine.searchPreindexed(searchQuery, preindexedApps, effectiveCats)
            }
        }
    }

    fun executeGestureAction(action: GestureAction) {
        when (action) {
            GestureAction.NONE -> Unit
            GestureAction.OPEN_DRAWER -> onToggleDrawer(true)
            GestureAction.OPEN_SEARCH -> onToggleSearch(true)
            GestureAction.GO_HOME -> navigateToPage(1)
            GestureAction.GO_FEED -> navigateToPage(0)
            GestureAction.GO_CONTROL -> navigateToPage(controlPageIndex)
        }
    }

    LaunchedEffect(pagerState.currentPage) { onPageChanged(pagerState.currentPage) }
    LaunchedEffect(backHomeSignal) {
        if (backHomeSignal > 0 && pagerState.currentPage != 1) {
            pagerState.scrollToPage(1)
        }
    }

    val titleStyle = TextStyle(color = tokens.accentPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    val bodyStyle = TextStyle(color = tokens.textPrimary, fontSize = 14.sp)
    val mutedStyle = TextStyle(color = tokens.textSecondary, fontSize = 12.sp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bgPrimary)
            .safeDrawingPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Visible status/error banner in ordinary UI (including Stable)
            if (statusIsError || statusMessage.startsWith("Escritorio") || statusMessage.startsWith("Guardando") || statusMessage.startsWith("Estado recuperado")) {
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

            val customHorizontalOnHome = pagerState.currentPage == 1 &&
                (gestures.swipeLeftHome != GestureAction.GO_CONTROL || gestures.swipeRightHome != GestureAction.GO_FEED)
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isSaving && !customHorizontalOnHome,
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
                            BasicText("Módulos D·Feed y D·Search planificados para L04–L06.", style = mutedStyle)
                            BasicText("Lienzo activo: Orca Obsidian (local).", style = mutedStyle)
                        }
                    }

                    page == 1 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(editMode, isSaving, gestures) {
                                    if (!editMode && !isSaving) {
                                        var accumulatedDrag = 0f
                                        var triggered = false
                                        detectVerticalDragGestures(
                                            onDragStart = { accumulatedDrag = 0f; triggered = false },
                                            onDragEnd = { accumulatedDrag = 0f; triggered = false },
                                            onDragCancel = { accumulatedDrag = 0f; triggered = false }
                                        ) { _, dragAmount ->
                                            if (!triggered) {
                                                accumulatedDrag += dragAmount
                                                if (accumulatedDrag <= -drawerDragThresholdPx) {
                                                    triggered = true
                                                    executeGestureAction(gestures.swipeUpHome)
                                                }
                                            }
                                        }
                                    }
                                }
                                .pointerInput(editMode, isSaving, gestures, customHorizontalOnHome) {
                                    if (!editMode && !isSaving && customHorizontalOnHome) {
                                        var accX = 0f
                                        var firedX = false
                                        detectHorizontalDragGestures(
                                            onDragStart = { accX = 0f; firedX = false },
                                            onDragEnd = { accX = 0f; firedX = false },
                                            onDragCancel = { accX = 0f; firedX = false }
                                        ) { _, dragAmount ->
                                            if (!firedX) {
                                                accX += dragAmount
                                                if (accX <= -drawerDragThresholdPx) {
                                                    firedX = true
                                                    executeGestureAction(gestures.swipeLeftHome)
                                                } else if (accX >= drawerDragThresholdPx) {
                                                    firedX = true
                                                    executeGestureAction(gestures.swipeRightHome)
                                                }
                                            }
                                        }
                                    }
                                }
                                .combinedClickable(
                                    onClick = {},
                                    onLongClick = { if (!editMode && storeReady && !isSaving) onToggleEditMode(true) }
                                )
                                .padding(horizontal = 18.dp, vertical = 14.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Adaptive Top Bar (FlowRow prevents truncation at 100% and 200% font scale!)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column {
                                    BasicText("ORCA · D·Home", style = titleStyle)
                                    BasicText(dateText, style = mutedStyle)
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (editMode) {
                                        OrcaButton("Cancelar", tokens, enabled = !isSaving) { onToggleEditMode(false) }
                                        OrcaButton("Guardar", tokens, primary = true, enabled = !isSaving) {
                                            onSaveLayout(draftFavorites, draftPages) { ok ->
                                                if (ok) onToggleEditMode(false)
                                            }
                                        }
                                    } else {
                                        OrcaButton("Editar", tokens, enabled = storeReady && !isSaving) { onToggleEditMode(true) }
                                    }
                                }
                            }

                            // Hero Clock card (clean, no diagnostic counters)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(tokens.surfaceElevated)
                                    .border(1.dp, tokens.borderSubtle, RoundedCornerShape(18.dp))
                                    .padding(horizontal = 18.dp, vertical = 14.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    BasicText(
                                        text = timeText,
                                        style = TextStyle(
                                            color = tokens.textPrimary,
                                            fontSize = 44.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    BasicText(text = dateText, style = mutedStyle)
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

                                    // 1. Desktop Pages management
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        BasicText(
                                            "Páginas extra (${draftPages.size}/${LauncherState.MAX_EXTRA_PAGES})",
                                            style = bodyStyle
                                        )
                                        if (draftPages.size < LauncherState.MAX_EXTRA_PAGES) {
                                            OrcaButton("+ Página", tokens, primary = true, enabled = !isSaving) {
                                                val nextNum = (1..9).first { n -> draftPages.none { it.id == "p$n" } }
                                                val updated = draftPages + DesktopPage("p$nextNum", "Página $nextNum")
                                                draftPagesRaw = encodeDraftPages(updated)
                                            }
                                        }
                                    }

                                    for ((idx, pg) in draftPages.withIndex()) {
                                        FlowRow(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(tokens.bgPrimary)
                                                .border(1.dp, tokens.borderSubtle, RoundedCornerShape(10.dp))
                                                .padding(8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Column {
                                                BasicText(pg.title, style = bodyStyle)
                                                BasicText("${pg.apps.size} accesos directos", style = mutedStyle)
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                if (idx > 0) {
                                                    OrcaButton("↑", tokens, enabled = !isSaving, a11yLabel = "Subir ${pg.title}") {
                                                        val m = draftPages.toMutableList()
                                                        val item = m.removeAt(idx)
                                                        m.add(idx - 1, item)
                                                        draftPagesRaw = encodeDraftPages(m)
                                                    }
                                                }
                                                if (idx < draftPages.lastIndex) {
                                                    OrcaButton("↓", tokens, enabled = !isSaving, a11yLabel = "Bajar ${pg.title}") {
                                                        val m = draftPages.toMutableList()
                                                        val item = m.removeAt(idx)
                                                        m.add(idx + 1, item)
                                                        draftPagesRaw = encodeDraftPages(m)
                                                    }
                                                }
                                                OrcaButton("✕", tokens, danger = true, enabled = !isSaving, a11yLabel = "Quitar ${pg.title}") {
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
                                            FlowRow(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color(0xFF3B1515))
                                                    .border(1.dp, Color(0xFFFF5A5A), RoundedCornerShape(10.dp))
                                                    .padding(10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                BasicText(
                                                    "¿Eliminar ${targetPg.title} con ${targetPg.apps.size} apps?",
                                                    style = TextStyle(color = Color(0xFFFFD6D6), fontSize = 12.sp)
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    OrcaButton("No", tokens, enabled = !isSaving) { pendingDeletePageId = null }
                                                    OrcaButton("Sí", tokens, danger = true, enabled = !isSaving) {
                                                        draftPagesRaw = encodeDraftPages(draftPages.filterNot { it.id == confirmId })
                                                        pendingDeletePageId = null
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // 2. Favorite Dock Reordering + Removing Unavailable Apps
                                    BasicText("Favoritos en Dock (${draftFavorites.size}/${LauncherState.MAX_FAVORITES})", style = bodyStyle)
                                    for ((idx, key) in draftFavorites.withIndex()) {
                                        val entry = appsByKey[key]
                                        val label = entry?.label ?: if (!appsLoaded) "Cargando..." else "No disponible"
                                        FlowRow(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(tokens.bgPrimary)
                                                .padding(8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            BasicText(label, style = bodyStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                if (idx > 0) {
                                                    OrcaButton("↑", tokens, enabled = !isSaving, a11yLabel = "Subir $label") {
                                                        val m = draftFavorites.toMutableList()
                                                        val it = m.removeAt(idx)
                                                        m.add(idx - 1, it)
                                                        draftFavoritesCsv = m.joinToString(",")
                                                    }
                                                }
                                                if (idx < draftFavorites.lastIndex) {
                                                    OrcaButton("↓", tokens, enabled = !isSaving, a11yLabel = "Bajar $label") {
                                                        val m = draftFavorites.toMutableList()
                                                        val it = m.removeAt(idx)
                                                        m.add(idx + 1, it)
                                                        draftFavoritesCsv = m.joinToString(",")
                                                    }
                                                }
                                                OrcaButton("✕", tokens, danger = true, enabled = !isSaving, a11yLabel = "Quitar $label") {
                                                    draftFavoritesCsv = draftFavorites.filterNot { it == key }.joinToString(",")
                                                }
                                            }
                                        }
                                    }

                                    // 3. Full Lazy App Picker (NO apps.take(12) cap!)
                                    BasicText("Elegir apps para el Dock (${apps.size} disponibles):", style = mutedStyle)
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 200.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        items(apps, key = { "dock_pick_${it.stableKey}" }) { app ->
                                            val isFav = app.stableKey in draftFavorites
                                            OrcaButton(
                                                label = if (isFav) "✓ ${app.label}" else "+ ${app.label}",
                                                tokens = tokens,
                                                primary = isFav,
                                                enabled = !isSaving,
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

                            // Favorites Dock: distinguish initial suggestions vs explicitly empty dock!
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                val showingSuggestions = !dockConfigured && favoriteKeys.isEmpty()
                                val displayKeys = if (showingSuggestions) apps.take(4).map { it.stableKey } else favoriteKeys
                                BasicText(
                                    text = if (showingSuggestions) "Sugerencias iniciales" else "Dock de favoritos",
                                    style = mutedStyle
                                )
                                if (displayKeys.isEmpty()) {
                                    BasicText(
                                        if (!appsLoaded) "Cargando aplicaciones..."
                                        else "Dock vacío. Tocá 'Editar' para fijar tus apps favoritas.",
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
                                                appsVersion = appsVersion,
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

                            // L04-D: Configurable Gestures (ALL 3 directions + Reset Defaults)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tokens.surfaceElevated)
                                    .border(1.dp, tokens.borderSubtle, RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BasicText("Gestos en D·Home", style = titleStyle)
                                    OrcaButton("Restablecer", tokens) {
                                        onUpdateGesture { GestureConfig() }
                                    }
                                }
                                BasicText("Arriba: ${gestures.swipeUpHome.name}", style = mutedStyle)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        GestureAction.OPEN_DRAWER to "Cajón",
                                        GestureAction.OPEN_SEARCH to "Buscar",
                                        GestureAction.NONE to "Desactivar"
                                    ).forEach { (act, lbl) ->
                                        OrcaButton(lbl, tokens, primary = gestures.swipeUpHome == act, isSelected = gestures.swipeUpHome == act, a11yLabel = "Gesto arriba $lbl") {
                                            onUpdateGesture { it.copy(swipeUpHome = act) }
                                        }
                                    }
                                }
                                BasicText("Derecha: ${gestures.swipeRightHome.name}", style = mutedStyle)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        GestureAction.GO_FEED to "Feed",
                                        GestureAction.OPEN_SEARCH to "Buscar",
                                        GestureAction.NONE to "Desactivar"
                                    ).forEach { (act, lbl) ->
                                        OrcaButton(lbl, tokens, primary = gestures.swipeRightHome == act, isSelected = gestures.swipeRightHome == act, a11yLabel = "Gesto derecha $lbl") {
                                            onUpdateGesture { it.copy(swipeRightHome = act) }
                                        }
                                    }
                                }
                                BasicText("Izquierda: ${gestures.swipeLeftHome.name}", style = mutedStyle)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        GestureAction.GO_CONTROL to "Control",
                                        GestureAction.OPEN_SEARCH to "Buscar",
                                        GestureAction.NONE to "Desactivar"
                                    ).forEach { (act, lbl) ->
                                        OrcaButton(lbl, tokens, primary = gestures.swipeLeftHome == act, isSelected = gestures.swipeLeftHome == act, a11yLabel = "Gesto izquierda $lbl") {
                                            onUpdateGesture { it.copy(swipeLeftHome = act) }
                                        }
                                    }
                                }
                            }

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
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OrcaButton("Redimensionar", tokens) { onResizeWidget() }
                                            OrcaButton("Quitar Widget", tokens) { onRemoveWidget() }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // Extra Desktop Page (index 2..(1+desktopPages.size))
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
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BasicText(currentPageObj?.title ?: "Página ${extraIdx + 1}", style = titleStyle)
                                if (editMode) {
                                    OrcaButton("Guardar", tokens, primary = true, enabled = !isSaving) {
                                        onSaveLayout(draftFavorites, draftPages) { ok ->
                                            if (ok) onToggleEditMode(false)
                                        }
                                    }
                                } else {
                                    OrcaButton("Editar", tokens, enabled = storeReady && !isSaving) { onToggleEditMode(true) }
                                }
                            }

                            val placedKeys = if (editMode && draftPageObj != null) draftPageObj.apps else currentPageObj?.apps.orEmpty()
                            if (placedKeys.isEmpty()) {
                                BasicText(
                                    "Página vacía. Tocá 'Editar' para colocar accesos directos en esta página.",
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
                                            appsVersion = appsVersion,
                                            onLoadIcon = onLoadAppIcon,
                                            onClick = {
                                                if (editMode && draftPageObj != null && !isSaving) {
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
                                BasicText("Colocar apps en ${draftPageObj.title} (${apps.size} disponibles):", style = bodyStyle)
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 220.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(apps, key = { "page_pick_${draftPageObj.id}_${it.stableKey}" }) { app ->
                                        val placed = app.stableKey in draftPageObj.apps
                                        OrcaButton(
                                            label = if (placed) "✓ ${app.label}" else "+ ${app.label}",
                                            tokens = tokens,
                                            primary = placed,
                                            enabled = !isSaving,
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

            // Adaptive Bottom Navigation Bar (FlowRow prevents "..." truncation at 200% font scale!)
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.surfaceElevated)
                    .border(1.dp, tokens.borderSubtle)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OrcaButton("Feed", tokens, primary = pagerState.currentPage == 0, enabled = !isSaving, isSelected = pagerState.currentPage == 0) {
                    navigateToPage(0)
                }
                OrcaButton("Inicio", tokens, primary = pagerState.currentPage == 1, enabled = !isSaving, isSelected = pagerState.currentPage == 1) {
                    navigateToPage(1)
                }
                OrcaButton("Cajón", tokens, primary = showDrawer, enabled = !isSaving, isSelected = showDrawer) {
                    onToggleDrawer(!showDrawer)
                }
                OrcaButton("Buscar", tokens, primary = showSearch, enabled = !isSaving, isSelected = showSearch) {
                    onToggleSearch(!showSearch)
                }
                OrcaButton(
                    "Control",
                    tokens,
                    primary = pagerState.currentPage == controlPageIndex,
                    enabled = !isSaving,
                    isSelected = pagerState.currentPage == controlPageIndex
                ) {
                    navigateToPage(controlPageIndex)
                }
            }
        }

        // L04-B: D·Organizer (App Drawer Overlay with Categories & REAL APP ICONS)
        if (showDrawer) {
            val filteredApps = remember(apps, selectedCategoryId, effectiveCats, appCategoryOverrides) {
                AppOrganizerEngine.filterApps(apps, selectedCategoryId, effectiveCats, appCategoryOverrides)
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tokens.bgPrimary)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BasicText("D·Organizer (${filteredApps.size})", style = titleStyle)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OrcaButton(if (showCategoryEditor) "Listo" else "Categorías", tokens) {
                            showCategoryEditor = !showCategoryEditor
                        }
                        OrcaButton("Buscar", tokens) {
                            onToggleDrawer(false)
                            onToggleSearch(true)
                        }
                        OrcaButton("Cerrar", tokens, primary = true) { onToggleDrawer(false) }
                    }
                }
                // R1-B: Real Category Editor (Create with name/color/icon, Reorder, Delete with confirm, Reset defaults)
                if (showCategoryEditor) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.surfaceElevated)
                            .border(1.dp, tokens.accentPrimary, RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BasicText("Editor de categorías", style = titleStyle)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicTextField(
                                value = newCategoryName,
                                onValueChange = { if (it.length <= 24) newCategoryName = it },
                                singleLine = true,
                                textStyle = TextStyle(color = tokens.textPrimary, fontSize = 14.sp),
                                cursorBrush = SolidColor(tokens.accentPrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(tokens.bgPrimary)
                                    .border(1.dp, tokens.borderSubtle, RoundedCornerShape(8.dp))
                                    .padding(10.dp)
                                    .semantics { contentDescription = "Nombre de categoría" },
                                decorationBox = { inner ->
                                    if (newCategoryName.isEmpty()) BasicText("Nueva categoría...", style = mutedStyle)
                                    inner()
                                }
                            )
                            OrcaButton(if (editingCategoryId != null) "Guardar" else "Crear", tokens, primary = true) {
                                val clean = newCategoryName.trim()
                                val editId = editingCategoryId
                                if (editId != null && clean.isNotEmpty()) {
                                    val next = effectiveCats.map { c ->
                                        if (c.id == editId) c.copy(name = clean, colorHex = newCategoryColor, iconKey = newCategoryIcon) else c
                                    }
                                    onSaveOrganizer(next, appCategoryOverrides, true)
                                    editingCategoryId = null
                                    newCategoryName = ""
                                } else if (clean.isNotEmpty() && effectiveCats.size < LauncherState.MAX_CATEGORIES &&
                                    effectiveCats.none { it.name.equals(clean, ignoreCase = true) }
                                ) {
                                    val newId = "cat_${effectiveCats.size + 1}_${clean.hashCode().and(0xFFF)}"
                                    val next = effectiveCats + AppCategory(newId, clean, newCategoryColor, newCategoryIcon)
                                    onSaveOrganizer(next, appCategoryOverrides, true)
                                    newCategoryName = ""
                                }
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("#66FF00" to "Lima", "#38BDF8" to "Cian", "#F472B6" to "Rosa", "#FACC15" to "Ámbar").forEach { (hex, lbl) ->
                                OrcaButton(lbl, tokens, primary = newCategoryColor == hex) { newCategoryColor = hex }
                            }
                            OrcaButton("Restablecer", tokens) {
                                onSaveOrganizer(AppOrganizerEngine.DEFAULT_CATEGORIES, appCategoryOverrides, true)
                            }
                        }
                        for ((idx, cat) in effectiveCats.withIndex()) {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(tokens.bgPrimary)
                                    .padding(6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(parseColorHex(cat.colorHex, tokens.accentPrimary))
                                    )
                                    BasicText("${categoryGlyph(cat.iconKey)} ${cat.name}", style = bodyStyle)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OrcaButton("Ren.", tokens, a11yLabel = "Renombrar ${cat.name}") {
                                        editingCategoryId = cat.id
                                        newCategoryName = cat.name
                                        newCategoryColor = cat.colorHex
                                        newCategoryIcon = cat.iconKey
                                    }
                                    if (idx > 0) {
                                        OrcaButton("↑", tokens, a11yLabel = "Subir ${cat.name}") {
                                            val m = effectiveCats.toMutableList()
                                            val item = m.removeAt(idx); m.add(idx - 1, item)
                                            onSaveOrganizer(m, appCategoryOverrides, true)
                                        }
                                    }
                                    OrcaButton("✕", tokens, danger = true, a11yLabel = "Eliminar ${cat.name}") {
                                        val count = AppOrganizerEngine.filterApps(apps, cat.id, effectiveCats, appCategoryOverrides).size
                                        if (count > 0) pendingDeleteCatId = cat.id
                                        else {
                                            val (nc, no) = AppOrganizerEngine.deleteCategory(cat.id, effectiveCats, appCategoryOverrides)
                                            onSaveOrganizer(nc, no, true)
                                            if (selectedCategoryId == cat.id) selectedCategoryId = AppOrganizerEngine.CATEGORY_ALL
                                        }
                                    }
                                }
                            }
                        }
                        val delId = pendingDeleteCatId
                        if (delId != null) {
                            val target = effectiveCats.firstOrNull { it.id == delId }
                            if (target != null) {
                                FlowRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF3B1515))
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    BasicText("¿Eliminar ${target.name}? Apps pasan a Sin clasificar.", style = TextStyle(color = Color(0xFFFFD6D6), fontSize = 12.sp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        OrcaButton("No", tokens) { pendingDeleteCatId = null }
                                        OrcaButton("Sí", tokens, danger = true) {
                                            val (nc, no) = AppOrganizerEngine.deleteCategory(delId, effectiveCats, appCategoryOverrides)
                                            onSaveOrganizer(nc, no, true)
                                            if (selectedCategoryId == delId) selectedCategoryId = AppOrganizerEngine.CATEGORY_ALL
                                            pendingDeleteCatId = null
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                // Explicit destination picker for moving an app (no blind cycling!)
                val targetMoveKey = movingAppKey
                if (targetMoveKey != null) {
                    val moveApp = appsByKey[targetMoveKey]
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.surfaceElevated)
                            .border(1.dp, tokens.accentPrimary, RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BasicText("Mover ${moveApp?.label ?: "app"} a:", style = bodyStyle)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OrcaButton("Automático", tokens) {
                                onAssignAppCategory(targetMoveKey, null)
                                movingAppKey = null
                            }
                            OrcaButton("Sin clasificar", tokens) {
                                onAssignAppCategory(targetMoveKey, AppOrganizerEngine.CATEGORY_UNCATEGORIZED)
                                movingAppKey = null
                            }
                            for (cat in effectiveCats) {
                                OrcaButton(cat.name, tokens, primary = appCategoryOverrides[targetMoveKey] == cat.id) {
                                    onAssignAppCategory(targetMoveKey, cat.id)
                                    movingAppKey = null
                                }
                            }
                            OrcaButton("Cancelar", tokens) { movingAppKey = null }
                        }
                    }
                }
                // Category filter chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OrcaButton(
                        "Todas",
                        tokens,
                        primary = selectedCategoryId == AppOrganizerEngine.CATEGORY_ALL,
                        isSelected = selectedCategoryId == AppOrganizerEngine.CATEGORY_ALL
                    ) { selectedCategoryId = AppOrganizerEngine.CATEGORY_ALL }
                    OrcaButton(
                        "Sin clasificar",
                        tokens,
                        primary = selectedCategoryId == AppOrganizerEngine.CATEGORY_UNCATEGORIZED,
                        isSelected = selectedCategoryId == AppOrganizerEngine.CATEGORY_UNCATEGORIZED
                    ) { selectedCategoryId = AppOrganizerEngine.CATEGORY_UNCATEGORIZED }
                    for (cat in effectiveCats) {
                        OrcaButton(
                            "${categoryGlyph(cat.iconKey)} ${cat.name}",
                            tokens,
                            primary = selectedCategoryId == cat.id,
                            isSelected = selectedCategoryId == cat.id,
                            a11yLabel = "Categoría ${cat.name}"
                        ) { selectedCategoryId = cat.id }
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredApps, key = { it.stableKey }) { entry ->
                        val expectedKey = entry.stableKey
                        var bmp by remember(expectedKey, densityDpi, appsVersion) { mutableStateOf<Bitmap?>(null) }
                        LaunchedEffect(expectedKey, densityDpi, appsVersion) {
                            onLoadAppIcon(entry, densityDpi) { loaded ->
                                if (entry.stableKey == expectedKey) bmp = loaded
                            }
                        }
                        val currentCatId = AppOrganizerEngine.resolveCategoryId(entry, effectiveCats, appCategoryOverrides)
                        val currentCatName = effectiveCats.firstOrNull { it.id == currentCatId }?.name ?: "Sin clasificar"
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val icon = bmp
                            if (icon != null) {
                                Image(
                                    bitmap = icon.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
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
                                BasicText(currentCatName, style = mutedStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OrcaButton("Mover", tokens, a11yLabel = "Mover ${entry.label} de categoría") {
                                movingAppKey = entry.stableKey
                            }
                        }
                    }
                }
            }
        }

        // L04-C: D·Search Overlay (Off-main preindexed search + SafeCalculator + explicit Google action)
        if (showSearch) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tokens.bgPrimary)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BasicText("D·Search", style = titleStyle)
                    OrcaButton("Cerrar", tokens, primary = true) { onToggleSearch(false) }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.surfaceElevated)
                        .border(1.dp, tokens.accentPrimary, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { if (it.length <= 64) searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = tokens.textPrimary, fontSize = 15.sp),
                        cursorBrush = SolidColor(tokens.accentPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .semantics { contentDescription = "Campo de búsqueda" },
                        decorationBox = { inner ->
                            if (searchQuery.isEmpty()) {
                                BasicText("Buscar apps, categorías o calcular (ej. 12*4)...", style = mutedStyle)
                            }
                            inner()
                        }
                    )
                    if (searchQuery.isNotEmpty()) {
                        OrcaButton("Limpiar", tokens) { searchQuery = "" }
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(searchResults, key = { it.id }) { item ->
                        when (item) {
                            is SearchResultItem.CalculatorResult -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tokens.surfaceElevated)
                                        .border(1.dp, tokens.accentPrimary, RoundedCornerShape(12.dp))
                                        .padding(12.dp)
                                ) {
                                    BasicText("= ${item.formatted} (${item.expression})", style = titleStyle)
                                }
                            }
                            is SearchResultItem.AppResult -> {
                                OrcaButton(item.entry.label, tokens) {
                                    onToggleSearch(false)
                                    onLaunchApp(item.entry)
                                }
                            }
                            is SearchResultItem.CategoryResult -> {
                                OrcaButton("Categoría: ${item.category.name}", tokens) {
                                    selectedCategoryId = item.category.id
                                    onToggleSearch(false)
                                    onToggleDrawer(true)
                                }
                            }
                            is SearchResultItem.ActionResult -> {
                                OrcaButton("Acción: ${item.label}", tokens) {
                                    onToggleSearch(false)
                                    onToggleDrawer(false)
                                    when (item.actionId) {
                                        "edit_home" -> { navigateToPage(1); onToggleEditMode(true) }
                                        "open_gestures" -> navigateToPage(controlPageIndex)
                                        "open_drawer" -> onToggleDrawer(true)
                                        "open_home_settings" -> onOpenHomeSettings()
                                        "open_wifi_settings" -> onOpenSystemSetting(android.provider.Settings.ACTION_WIFI_SETTINGS)
                                        "open_display_settings" -> onOpenSystemSetting(android.provider.Settings.ACTION_DISPLAY_SETTINGS)
                                    }
                                }
                            }
                            is SearchResultItem.WebSearchAction -> {
                                OrcaButton("Buscar en Google: \"${item.query}\"", tokens, primary = true) {
                                    onOpenWebSearch(item.query)
                                }
                            }
                            is SearchResultItem.AssistPendingAction -> {
                                BasicText("D·Assist (Pendiente L06) — sin envío automático", style = mutedStyle)
                            }
                        }
                    }
                }
            }
        }
    }
}
