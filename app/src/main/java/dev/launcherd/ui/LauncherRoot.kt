package dev.launcherd.ui

import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import dev.launcherd.core.apps.AppEntry
import dev.launcherd.core.theme.ThemeTokens
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
private fun OrcaButton(
    label: String,
    tokens: ThemeTokens,
    primary: Boolean = false,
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
            .semantics { contentDescription = label }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            text = label,
            style = TextStyle(color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        )
    }
}

@Composable
fun LauncherRoot(
    tokens: ThemeTokens,
    apps: List<AppEntry>,
    hostedWidgetId: Int,
    widgetHeightDp: Int,
    statusMessage: String,
    showDrawer: Boolean,
    onToggleDrawer: (Boolean) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onRequestHomeRole: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onBindSyntheticWidget: () -> Unit,
    onResizeWidget: () -> Unit,
    onRemoveWidget: () -> Unit,
    createHostView: (Int) -> AppWidgetHostView
) {
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val timeText = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val dateText = remember { SimpleDateFormat("EEE, d MMM", Locale("es")).format(Date()) }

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
                            modifier = Modifier.fillMaxSize().padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BasicText("D·Feed (Marcador L03-A)", style = titleStyle)
                            BasicText(
                                "Espacio reservado para lector RSS público en L06. Sin red en núcleo.",
                                style = mutedStyle
                            )
                        }
                        1 -> Column(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BasicText(
                                timeText,
                                style = TextStyle(color = tokens.textPrimary, fontSize = 44.sp, fontWeight = FontWeight.Bold)
                            )
                            BasicText("$dateText · Orca · $statusMessage", style = mutedStyle)

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OrcaButton("Rol HOME", tokens, primary = true, onClick = onRequestHomeRole)
                                OrcaButton("Ajustes HOME", tokens, onClick = onOpenHomeSettings)
                                OrcaButton("Cajón", tokens) { onToggleDrawer(true) }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OrcaButton("Widget", tokens, onClick = onBindSyntheticWidget)
                                OrcaButton("Tamaño", tokens, onClick = onResizeWidget)
                                OrcaButton("Quitar", tokens, onClick = onRemoveWidget)
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(widgetHeightDp.dp)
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
                        2 -> Column(
                            modifier = Modifier.fillMaxSize().padding(20.dp),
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

        // Accessible bottom navigation alternative to gestures
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(tokens.surface)
                .border(1.dp, tokens.borderSubtle)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            OrcaButton("Feed", tokens, primary = !showDrawer && pagerState.currentPage == 0) {
                onToggleDrawer(false); scope.launch { pagerState.scrollToPage(0) }
            }
            OrcaButton("Home", tokens, primary = !showDrawer && pagerState.currentPage == 1) {
                onToggleDrawer(false); scope.launch { pagerState.scrollToPage(1) }
            }
            OrcaButton("Cajón", tokens, primary = showDrawer) {
                onToggleDrawer(!showDrawer)
            }
            OrcaButton("Control", tokens, primary = !showDrawer && pagerState.currentPage == 2) {
                onToggleDrawer(false); scope.launch { pagerState.scrollToPage(2) }
            }
        }
    }
}
