package dev.launcherd.ui

import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LauncherRoot(
    tokens: ThemeTokens,
    timeText: String,
    dateText: String,
    apps: List<AppEntry>,
    hostedWidgetId: Int,
    widgetHeightDp: Int,
    statusMessage: String,
    showDrawer: Boolean,
    showExperimentalControls: Boolean,
    backHomeSignal: Int,
    onPageChanged: (Int) -> Unit,
    onToggleDrawer: (Boolean) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onRequestHomeRole: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onBindSyntheticWidget: () -> Unit,
    onResizeWidget: () -> Unit,
    onRemoveWidget: () -> Unit,
    onWidgetContainerWidthMeasured: (Int) -> Unit,
    createHostView: (Int) -> AppWidgetHostView
) {
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    LaunchedEffect(pagerState.currentPage) {
        onPageChanged(pagerState.currentPage)
    }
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
            if (showDrawer) {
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
                            BasicText("D·Feed (Marcador L03-A)", style = titleStyle)
                            BasicText(
                                "Espacio reservado para lector RSS público en L06. Sin red en núcleo.",
                                style = mutedStyle
                            )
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
                                                if (dragAccum < -90f && homeScroll.value == 0) {
                                                    onToggleDrawer(true)
                                                }
                                                dragAccum = 0f
                                            },
                                            onVerticalDrag = { _, dragAmount ->
                                                dragAccum += dragAmount
                                            }
                                        )
                                    }
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                BasicText(
                                    timeText,
                                    style = TextStyle(color = tokens.textPrimary, fontSize = 44.sp, fontWeight = FontWeight.Bold)
                                )
                                BasicText("$dateText · Orca · $statusMessage", style = mutedStyle)

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OrcaButton("Rol HOME", tokens, primary = true, onClick = onRequestHomeRole)
                                    OrcaButton("Ajustes HOME", tokens, onClick = onOpenHomeSettings)
                                    OrcaButton("Cajón", tokens) { onToggleDrawer(true) }
                                }

                                if (showExperimentalControls) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OrcaButton("Widget", tokens, onClick = onBindSyntheticWidget)
                                        OrcaButton("Tamaño", tokens, onClick = onResizeWidget)
                                        OrcaButton("Quitar", tokens, onClick = onRemoveWidget)
                                    }
                                }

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
                                        BasicText("Sin widget vinculado (host mínimo L03-A)", style = mutedStyle)
                                    }
                                }
                            }
                        }
                        2 -> Column(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BasicText("D·Control (Marcador L03-A)", style = titleStyle)
                            BasicText(
                                "Espacio reservado para estado del dispositivo en L06. Sin polling persistente.",
                                style = mutedStyle
                            )
                        }
                    }
                }
            }
        }

        // Accessible bottom navigation bar (FlowRow-safe at 200% scale)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(tokens.surface)
                .border(1.dp, tokens.borderSubtle)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            val isFeed = !showDrawer && pagerState.currentPage == 0
            val isHome = !showDrawer && pagerState.currentPage == 1
            val isControl = !showDrawer && pagerState.currentPage == 2
            OrcaButton("Feed", tokens, primary = isFeed, isSelected = isFeed) {
                onToggleDrawer(false); scope.launch { pagerState.scrollToPage(0) }
            }
            OrcaButton("Home", tokens, primary = isHome, isSelected = isHome) {
                onToggleDrawer(false); scope.launch { pagerState.scrollToPage(1) }
            }
            OrcaButton("Cajón", tokens, primary = showDrawer, isSelected = showDrawer) {
                onToggleDrawer(!showDrawer)
            }
            OrcaButton("Control", tokens, primary = isControl, isSelected = isControl) {
                onToggleDrawer(false); scope.launch { pagerState.scrollToPage(2) }
            }
        }
    }
}
