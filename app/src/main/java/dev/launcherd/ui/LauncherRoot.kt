package dev.launcherd.ui

import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import dev.launcherd.core.apps.AppEntry
import dev.launcherd.core.persistence.LauncherState
import dev.launcherd.core.theme.ThemeTokens
import kotlinx.coroutines.launch

@Composable
private fun OrcaButton(
    label: String,
    tokens: ThemeTokens,
    primary: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit
) {
    val bg = if (primary) tokens.accentPrimary else tokens.surfaceElevated
    val fg = if (primary) tokens.onAccent else tokens.textPrimary
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, if (primary) tokens.accentPrimary else tokens.borderSubtle, RoundedCornerShape(12.dp))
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
            style = TextStyle(color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun LauncherRoot(
    tokens: ThemeTokens,
    timeText: String,
    dateText: String,
    apps: List<AppEntry>,
    favoriteKeys: List<String>,
    extraDesktopPages: Int,
    hostedWidgetId: Int,
    widgetHeightDp: Int,
    statusMessage: String,
    showDrawer: Boolean,
    showExperimentalControls: Boolean,
    backHomeSignal: Int,
    onPageChanged: (Int) -> Unit,
    onToggleDrawer: (Boolean) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onSaveLayout: (List<String>, Int) -> Unit,
    onRequestHomeRole: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onBindSyntheticWidget: () -> Unit,
    onResizeWidget: () -> Unit,
    onRemoveWidget: () -> Unit,
    onWidgetContainerWidthMeasured: (Int) -> Unit,
    createHostView: (Int) -> AppWidgetHostView
) {
    // Pages: 0 = Feed, 1..(1+extraDesktopPages) = Home pages, last = Control
    val totalPages = 3 + extraDesktopPages.coerceIn(0, LauncherState.MAX_EXTRA_PAGES)
    val controlPageIndex = totalPages - 1
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { totalPages })
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var editMode by remember { mutableStateOf(false) }
    var draftFavorites by remember(favoriteKeys, editMode) { mutableStateOf(favoriteKeys) }
    var draftExtraPages by remember(extraDesktopPages, editMode) { mutableIntStateOf(extraDesktopPages) }
    var showLabPanel by remember { mutableStateOf(false) }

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bgPrimary)
            .safeDrawingPadding()
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (editMode) {
                // Atomic Edit Mode for Favorites & Extra Desktop Pages
                Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        BasicText("Editar D·Home (${draftFavorites.size}/${LauncherState.MAX_FAVORITES})", style = titleStyle)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OrcaButton("Cancelar", tokens) { editMode = false }
                            OrcaButton("Guardar", tokens, primary = true) {
                                onSaveLayout(draftFavorites, draftExtraPages)
                                editMode = false
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        BasicText("Páginas extra: $draftExtraPages/${LauncherState.MAX_EXTRA_PAGES}", style = bodyStyle)
                        OrcaButton("-", tokens) { if (draftExtraPages > 0) draftExtraPages-- }
                        OrcaButton("+", tokens) { if (draftExtraPages < LauncherState.MAX_EXTRA_PAGES) draftExtraPages++ }
                    }
                    BasicText("Tocá una app para agregar o quitar del dock de favoritos:", style = mutedStyle)
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(apps, key = { it.stableKey }) { app ->
                            val isFav = app.stableKey in draftFavorites
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable {
                                        draftFavorites = if (isFav) {
                                            draftFavorites - app.stableKey
                                        } else if (draftFavorites.size < LauncherState.MAX_FAVORITES) {
                                            draftFavorites + app.stableKey
                                        } else draftFavorites
                                    }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BasicText(app.label, style = bodyStyle)
                                BasicText(
                                    if (isFav) "★ Favorito" else "Agregar",
                                    style = TextStyle(color = if (isFav) tokens.accentPrimary else tokens.textSecondary, fontSize = 12.sp)
                                )
                            }
                        }
                    }
                }
            } else if (showDrawer) {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText("Cajón de apps (${apps.size})", style = titleStyle)
                        OrcaButton("Cerrar", tokens) { onToggleDrawer(false) }
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(apps, key = { it.stableKey }) { app ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable { onLaunchApp(app) }
                                    .semantics { contentDescription = "Abrir ${app.label}" }
                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                BasicText(app.label, style = bodyStyle)
                            }
                        }
                    }
                }
            } else {
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                    when (page) {
                        0 -> Column(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BasicText("D·Feed (Marcador L06)", style = titleStyle)
                            BasicText("Lector RSS público y acceso opcional a Discover en L06. Sin red en núcleo.", style = mutedStyle)
                        }
                        1 -> {
                            val homeScroll = rememberScrollState()
                            var dragAccum = 0f
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(homeScroll)
                                    .pointerInput(Unit) {
                                        detectVerticalDragGestures(
                                            onDragStart = { dragAccum = 0f },
                                            onDragCancel = { dragAccum = 0f },
                                            onDragEnd = {
                                                if (dragAccum < -90f && homeScroll.value == 0) onToggleDrawer(true)
                                                dragAccum = 0f
                                            },
                                            onVerticalDrag = { _, dragAmount -> dragAccum += dragAmount }
                                        )
                                    }
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Clean Orca Hero Clock & Date
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column {
                                        BasicText(
                                            timeText,
                                            style = TextStyle(color = tokens.textPrimary, fontSize = 48.sp, fontWeight = FontWeight.Bold)
                                        )
                                        BasicText("$dateText · Orca", style = mutedStyle)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OrcaButton("Editar", tokens) { editMode = true }
                                        if (showExperimentalControls) {
                                            OrcaButton("Lab", tokens, primary = showLabPanel) { showLabPanel = !showLabPanel }
                                        }
                                    }
                                }

                                // Explicit L04 D·Search placeholder pill
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(tokens.surface)
                                        .border(1.dp, tokens.borderSubtle, RoundedCornerShape(24.dp))
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    BasicText("D·Search · búsqueda local (pendiente L04)", style = mutedStyle)
                                }

                                // Optional Experimental Lab Diagnostics (hidden in ordinary UI and absent in Stable)
                                if (showExperimentalControls && showLabPanel) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(tokens.surface)
                                            .border(1.dp, tokens.borderSubtle, RoundedCornerShape(14.dp))
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        BasicText("Diagnóstico Experimental: $statusMessage", style = mutedStyle)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OrcaButton("Rol HOME", tokens, primary = true, onClick = onRequestHomeRole)
                                            OrcaButton("Ajustes HOME", tokens, onClick = onOpenHomeSettings)
                                            OrcaButton("Widget", tokens, onClick = onBindSyntheticWidget)
                                            OrcaButton("Tamaño", tokens, onClick = onResizeWidget)
                                            OrcaButton("Quitar", tokens, onClick = onRemoveWidget)
                                        }
                                    }
                                }

                                // Modular Widget Slot (shown when a widget is bound or Lab panel is open)
                                if (hostedWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID || showLabPanel) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(widgetHeightDp.dp)
                                            .onSizeChanged { size ->
                                                val wDp = with(density) { size.width.toDp().value.toInt() }
                                                if (wDp > 0) onWidgetContainerWidthMeasured(wDp)
                                            }
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(tokens.surface)
                                            .border(1.dp, tokens.borderSubtle, RoundedCornerShape(16.dp)),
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
                                            BasicText("Sin widget vinculado", style = mutedStyle)
                                        }
                                    }
                                }

                                Spacer(Modifier.weight(1f, fill = true))

                                // Real Orca Favorites Dock (long-press or Editar to customize)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(onClick = {}, onLongClick = { editMode = true }),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (favoriteKeys.isEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 56.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(tokens.surface)
                                                .border(1.dp, tokens.borderSubtle, RoundedCornerShape(14.dp))
                                                .clickable { editMode = true }
                                                .padding(12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BasicText("Tocá Editar para agregar tus apps favoritas al dock", style = mutedStyle)
                                        }
                                    } else {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            for (favKey in favoriteKeys) {
                                                val entry = appsByKey[favKey]
                                                if (entry != null) {
                                                    OrcaButton(entry.label, tokens) { onLaunchApp(entry) }
                                                } else {
                                                    OrcaButton("No disponible", tokens) { editMode = true }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        controlPageIndex -> Column(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BasicText("D·Control (Marcador L06)", style = titleStyle)
                            BasicText("Estado del dispositivo y atajos en L06. Sin polling persistente.", style = mutedStyle)
                        }
                        else -> Column(
                            modifier = Modifier.fillMaxSize().padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BasicText("Escritorio · Página $page", style = titleStyle)
                            BasicText("Página modular adicional. Administrable desde Editar.", style = mutedStyle)
                        }
                    }
                }
            }
        }

        // Accessible bottom navigation bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(tokens.surface)
                .border(1.dp, tokens.borderSubtle)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            val isFeed = !showDrawer && !editMode && pagerState.currentPage == 0
            val isHome = !showDrawer && !editMode && pagerState.currentPage in 1 until controlPageIndex
            val isControl = !showDrawer && !editMode && pagerState.currentPage == controlPageIndex
            OrcaButton("Feed", tokens, primary = isFeed, isSelected = isFeed) {
                editMode = false; onToggleDrawer(false); scope.launch { pagerState.scrollToPage(0) }
            }
            OrcaButton("Home", tokens, primary = isHome, isSelected = isHome) {
                editMode = false; onToggleDrawer(false); scope.launch { pagerState.scrollToPage(1) }
            }
            OrcaButton("Cajón", tokens, primary = showDrawer, isSelected = showDrawer) {
                editMode = false; onToggleDrawer(!showDrawer)
            }
            OrcaButton("Control", tokens, primary = isControl, isSelected = isControl) {
                editMode = false; onToggleDrawer(false); scope.launch { pagerState.scrollToPage(controlPageIndex) }
            }
        }
    }
}
