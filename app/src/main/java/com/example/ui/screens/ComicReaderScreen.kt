package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ViewStream
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SubtitlesOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.AspectRatioOption
import com.example.data.model.ComicPanel
import com.example.data.model.ComicReaderLayout
import com.example.data.model.NarrationStyle
import com.example.ui.StudioUiState
import com.example.ui.components.ComicNarrationBox
import com.example.ui.components.ComicSpeechBubble
import com.example.ui.components.PanelBadgeChip
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldBright
import com.example.ui.theme.AmberGoldContainer
import com.example.ui.theme.BubbleInk
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.CyanPulseContainer
import com.example.ui.theme.InkBorder
import com.example.ui.theme.InkObsidian
import com.example.ui.theme.InkSurface
import com.example.ui.theme.InkSurfaceElevated
import com.example.ui.theme.NarrationYellow
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File

@Composable
fun ComicReaderScreen(
    state: StudioUiState,
    onLayoutChange: (ComicReaderLayout) -> Unit,
    onToggleOverlays: () -> Unit,
    onNarrationStyleChange: (NarrationStyle) -> Unit,
    onExportFullStrip: (includeOverlays: Boolean, shareAfter: Boolean) -> Unit,
    onExportSinglePanel: (panel: ComicPanel, includeOverlays: Boolean, shareAfter: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPanelForExport by remember { mutableStateOf<ComicPanel?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Export & Reader Toolbar Card
        item(key = "reader_controls") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = InkSurfaceElevated,
                border = BorderStroke(1.dp, InkBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Layout & Overlay toggles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isWebtoon = state.readerLayout == ComicReaderLayout.WEBTOON
                        ReaderTogglePill(
                            label = "Webtoon",
                            icon = Icons.Outlined.ViewStream,
                            selected = isWebtoon,
                            onClick = { onLayoutChange(ComicReaderLayout.WEBTOON) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reader_layout_webtoon")
                        )
                        ReaderTogglePill(
                            label = "2-Col Grid",
                            icon = Icons.Outlined.GridView,
                            selected = !isWebtoon,
                            onClick = { onLayoutChange(ComicReaderLayout.GRID) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reader_layout_grid")
                        )
                        ReaderTogglePill(
                            label = if (state.showOverlays) "Text ON" else "Text OFF",
                            icon = if (state.showOverlays) Icons.Rounded.Subtitles else Icons.Rounded.SubtitlesOff,
                            selected = state.showOverlays,
                            onClick = onToggleOverlays,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reader_overlay_toggle")
                        )
                    }

                    // Narration Box Theme Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Caption Box Style",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NarrationStyle.entries.forEach { style ->
                                val selected = state.narrationStyle == style
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onNarrationStyleChange(style) },
                                    color = if (style == NarrationStyle.YELLOW && selected) NarrationYellow
                                    else if (selected) AmberGoldContainer else InkSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) AmberGold else InkBorder
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (style == NarrationStyle.YELLOW) "Yellow" else "Noir",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (style == NarrationStyle.YELLOW && selected) BubbleInk
                                        else if (selected) AmberGoldBright else TextSecondary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Export Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onExportFullStrip(state.showOverlays, false) },
                            enabled = state.readyPanelCount > 0 && !state.isExporting,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberGold,
                                contentColor = InkObsidian
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("export_strip_button")
                        ) {
                            if (state.isExporting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = InkObsidian,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Outlined.Download, null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Export Strip PNG",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        OutlinedButton(
                            onClick = { onExportFullStrip(state.showOverlays, true) },
                            enabled = state.readyPanelCount > 0 && !state.isExporting,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("share_strip_button")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share comic strip", tint = CyanPulse, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share", color = CyanPulse, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Comic Title Header in Reader
        item(key = "reader_title") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = state.projectTitle.ifBlank { "UNTITLED COMIC" }.uppercase(),
                    style = MaterialTheme.typography.displaySmall,
                    color = AmberGold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${state.readyPanelCount} / ${state.panels.size} panels rendered • Tap any panel to save",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        if (state.readerLayout == ComicReaderLayout.WEBTOON) {
            items(state.panels, key = { it.id }) { panel ->
                ComicReaderPanelView(
                    panel = panel,
                    aspectRatio = state.selectedAspectRatio,
                    showOverlays = state.showOverlays,
                    narrationStyle = state.narrationStyle,
                    compact = false,
                    onClick = { selectedPanelForExport = panel }
                )
            }
        } else {
            val rows = state.panels.chunked(2)
            items(rows, key = { row -> row.joinToString("-") { it.id } }) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { panel ->
                        ComicReaderPanelView(
                            panel = panel,
                            aspectRatio = state.selectedAspectRatio,
                            showOverlays = state.showOverlays,
                            narrationStyle = state.narrationStyle,
                            compact = true,
                            onClick = { selectedPanelForExport = panel },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    selectedPanelForExport?.let { panel ->
        AlertDialog(
            onDismissRequest = { selectedPanelForExport = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Export Panel #${panel.number}") },
            text = {
                Text(
                    text = if (!panel.localImagePath.isNullOrBlank()) {
                        "Download this panel to your Gallery with or without speech bubbles burned in."
                    } else {
                        "This panel hasn't been rendered yet. Generate it in the Panels tab first."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                if (!panel.localImagePath.isNullOrBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = {
                                onExportSinglePanel(panel, false, false)
                                selectedPanelForExport = null
                            }
                        ) {
                            Text("Clean PNG", color = CyanPulse)
                        }
                        Button(
                            onClick = {
                                onExportSinglePanel(panel, true, false)
                                selectedPanelForExport = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = InkObsidian)
                        ) {
                            Text("With Bubbles")
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedPanelForExport = null }) {
                    Text("Close", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ReaderTogglePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) CyanPulseContainer else InkSurface,
        border = BorderStroke(1.dp, if (selected) CyanPulse else InkBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) CyanPulse else TextSecondary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) CyanPulse else TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ComicReaderPanelView(
    panel: ComicPanel,
    aspectRatio: AspectRatioOption,
    showOverlays: Boolean,
    narrationStyle: NarrationStyle,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ratioFloat = aspectRatio.width.toFloat() / aspectRatio.height.toFloat()
    val hasImage = !panel.localImagePath.isNullOrBlank() && File(panel.localImagePath).exists()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(ratioFloat.coerceIn(0.66f, 1.5f))
            .clip(RoundedCornerShape(10.dp))
            .background(InkSurface)
            .border(3.dp, BubbleInk, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("reader_panel_${panel.number}")
    ) {
        if (hasImage) {
            AsyncImage(
                model = File(panel.localImagePath!!),
                contentDescription = "Comic panel ${panel.number}: ${panel.sceneSummary}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.Image,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(if (compact) 28.dp else 44.dp)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = panel.sceneSummary.ifBlank { "Panel ${panel.number}" },
                    style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 3
                )
            }
        }

        // Top row: Panel badge + optional Narration Box
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopStart)
                .padding(if (compact) 6.dp else 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            PanelBadgeChip(number = panel.number)
            if (showOverlays && panel.narration.isNotBlank() && !compact) {
                ComicNarrationBox(
                    text = panel.narration,
                    style = narrationStyle,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }

        // Bottom Speech Bubble overlay
        if (showOverlays && panel.dialogue.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = if (compact) 6.dp else 14.dp, vertical = if (compact) 6.dp else 10.dp),
                contentAlignment = Alignment.Center
            ) {
                ComicSpeechBubble(text = panel.dialogue)
            }
        }
    }
}
