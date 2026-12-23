package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.AUTO_BEST_MODEL_ID
import com.example.data.model.AspectRatioOption
import com.example.data.model.ComicPanel
import com.example.data.model.HordeModel
import com.example.data.model.PanelStatus
import com.example.ui.StudioUiState
import com.example.ui.components.PanelBadgeChip
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldBright
import com.example.ui.theme.AmberGoldContainer
import com.example.ui.theme.CrimsonAdult
import com.example.ui.theme.CrimsonAdultContainer
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.CyanPulseContainer
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.EmeraldSafeContainer
import com.example.ui.theme.InkBorder
import com.example.ui.theme.InkObsidian
import com.example.ui.theme.InkSurface
import com.example.ui.theme.InkSurfaceElevated
import com.example.ui.theme.InkSurfaceHighest
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File

@Composable
fun PanelsScreen(
    state: StudioUiState,
    onRefreshModels: () -> Unit,
    onSelectModel: (String) -> Unit,
    onSelectAspectRatio: (AspectRatioOption) -> Unit,
    onStepsChange: (Int) -> Unit,
    onGenerateAll: () -> Unit,
    onStopQueue: () -> Unit,
    onRegeneratePanel: (String) -> Unit,
    onUpdatePanel: (panelId: String, scene: String?, prompt: String?, negative: String?, dialogue: String?, narration: String?) -> Unit,
    onExportPanel: (ComicPanel, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val expandedPanels = remember { mutableStateMapOf<String, Boolean>() }
    var zoomedPanel by remember { mutableStateOf<ComicPanel?>(null) }
    var modelDropdownOpen by remember { mutableStateOf(false) }

    val readyCount = state.readyPanelCount
    val totalCount = state.panels.size.coerceAtLeast(1)
    val progress = readyCount.toFloat() / totalCount.toFloat()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Batch Controls & Progress Card
        item(key = "batch_header") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = InkSurfaceElevated,
                border = BorderStroke(1.dp, InkBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "$readyCount / ${state.panels.size} Panels Ready",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = if (state.isBatchRunning) {
                                    "Smart queue active • ${state.settings.batchConcurrency} concurrent workers"
                                } else {
                                    "Mode: ${state.contentMode.label} • ${state.selectedAspectRatio.width}×${state.selectedAspectRatio.height}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (state.isBatchRunning) CyanPulse else TextSecondary
                            )
                        }
                        Surface(
                            color = AmberGoldContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = AmberGoldBright,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (readyCount == state.panels.size && state.panels.isNotEmpty()) EmeraldSafe else AmberGold,
                        trackColor = InkBorder
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (state.isBatchRunning) {
                            Button(
                                onClick = onStopQueue,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CrimsonAdult,
                                    contentColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("stop_queue_button")
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Stop Queue", style = MaterialTheme.typography.titleSmall)
                            }
                        } else {
                            Button(
                                onClick = onGenerateAll,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AmberGold,
                                    contentColor = InkObsidian
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("generate_all_images_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (readyCount == 0) {
                                        "Generate All ${state.panels.size} Images"
                                    } else if (readyCount < state.panels.size) {
                                        "Generate Remaining (${state.panels.size - readyCount})"
                                    } else {
                                        "Regenerate All ${state.panels.size} Images"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Model Picker & Aspect Ratio Controls
        item(key = "model_controls") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = InkSurfaceElevated,
                border = BorderStroke(1.dp, InkBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "AI Horde Image Model",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextSecondary
                        )
                        IconButton(
                            onClick = onRefreshModels,
                            enabled = !state.isLoadingModels,
                            modifier = Modifier.testTag("refresh_models_button")
                        ) {
                            if (state.isLoadingModels) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = CyanPulse,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    Icons.Outlined.Refresh,
                                    contentDescription = "Refresh online models",
                                    tint = CyanPulse,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        val selectedLabel = if (state.selectedModel == AUTO_BEST_MODEL_ID) {
                            "Auto Best Model (Fastest Worker)"
                        } else {
                            val m = state.availableModels.find { it.name == state.selectedModel }
                            if (m != null) "${m.name} (${m.count} workers)" else state.selectedModel
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .clickable { modelDropdownOpen = true }
                                .testTag("model_dropdown_trigger"),
                            shape = RoundedCornerShape(12.dp),
                            color = InkSurface,
                            border = BorderStroke(1.dp, InkBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = AmberGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = selectedLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = TextSecondary
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = modelDropdownOpen,
                            onDismissRequest = { modelDropdownOpen = false },
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .background(InkSurfaceHighest)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = "Auto Best Model",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = AmberGold
                                        )
                                        Text(
                                            text = "Let any active worker pick up fastest",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                },
                                onClick = {
                                    onSelectModel(AUTO_BEST_MODEL_ID)
                                    modelDropdownOpen = false
                                }
                            )
                            state.availableModels.take(40).forEach { model: HordeModel ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = model.name,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = TextPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (model.tag != null) {
                                                        Surface(
                                                            color = CyanPulseContainer,
                                                            shape = RoundedCornerShape(4.dp)
                                                        ) {
                                                            Text(
                                                                text = model.tag,
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = CyanPulse,
                                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = "${model.count} workers • queue ${model.queued} • ~${model.eta}s",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextMuted
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        onSelectModel(model.name)
                                        modelDropdownOpen = false
                                    }
                                )
                            }
                        }
                    }

                    if (state.modelsError != null) {
                        Text(
                            text = "${state.modelsError} — Auto Best Model still works.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonAdult
                        )
                    } else if (state.availableModels.isNotEmpty()) {
                        Text(
                            text = "${state.availableModels.size} online models loaded (sorted by workers)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }

                    // Aspect Ratio Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AspectRatioOption.entries.forEach { ratio ->
                            val selected = state.selectedAspectRatio == ratio
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectAspectRatio(ratio) }
                                    .testTag("aspect_ratio_${ratio.name.lowercase()}"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) AmberGoldContainer else InkSurface,
                                border = BorderStroke(1.dp, if (selected) AmberGold else InkBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = ratio.shortLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) AmberGoldBright else TextPrimary
                                    )
                                    Text(
                                        text = "${ratio.width}×${ratio.height}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) AmberGold else TextMuted
                                    )
                                }
                            }
                        }
                    }

                    // Steps Slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Inference Steps (Free Safe ≤25 • Max 35)",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Text(
                                text = "${state.steps} steps",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberGoldBright
                            )
                        }
                        Slider(
                            value = state.steps.toFloat(),
                            onValueChange = { onStepsChange(it.toInt()) },
                            valueRange = 10f..35f,
                            colors = SliderDefaults.colors(
                                thumbColor = AmberGold,
                                activeTrackColor = AmberGold,
                                inactiveTrackColor = InkBorder
                            ),
                            modifier = Modifier.testTag("panels_steps_slider")
                        )
                    }
                }
            }
        }

        // Individual Panel Editor Cards
        items(state.panels, key = { it.id }) { panel ->
            val isExpanded = expandedPanels[panel.id] ?: false
            PanelEditorCard(
                panel = panel,
                aspectRatio = state.selectedAspectRatio,
                isExpanded = isExpanded,
                onToggleExpand = { expandedPanels[panel.id] = !isExpanded },
                onZoomImage = { zoomedPanel = panel },
                onRegenerate = { onRegeneratePanel(panel.id) },
                onExport = { onExportPanel(panel, true) },
                onUpdate = { s, p, n, d, nar -> onUpdatePanel(panel.id, s, p, n, d, nar) }
            )
        }
    }

    zoomedPanel?.let { panel ->
        if (!panel.localImagePath.isNullOrBlank()) {
            Dialog(
                onDismissRequest = { zoomedPanel = null },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(InkObsidian.copy(alpha = 0.96f))
                        .clickable { zoomedPanel = null },
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = File(panel.localImagePath),
                        contentDescription = "Full preview of panel ${panel.number}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    )
                    IconButton(
                        onClick = { zoomedPanel = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(20.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close preview", tint = TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelEditorCard(
    panel: ComicPanel,
    aspectRatio: AspectRatioOption,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onZoomImage: () -> Unit,
    onRegenerate: () -> Unit,
    onExport: () -> Unit,
    onUpdate: (scene: String?, prompt: String?, negative: String?, dialogue: String?, narration: String?) -> Unit
) {
    val isBusy = panel.status == PanelStatus.SUBMITTING ||
        panel.status == PanelStatus.QUEUED ||
        panel.status == PanelStatus.PROCESSING ||
        panel.status == PanelStatus.DOWNLOADING

    val statusColor = when (panel.status) {
        PanelStatus.DONE -> EmeraldSafe
        PanelStatus.ERROR -> CrimsonAdult
        PanelStatus.PROCESSING, PanelStatus.DOWNLOADING -> AmberGoldBright
        PanelStatus.QUEUED, PanelStatus.SUBMITTING -> CyanPulse
        PanelStatus.IDLE -> TextMuted
    }
    val statusBg = when (panel.status) {
        PanelStatus.DONE -> EmeraldSafeContainer
        PanelStatus.ERROR -> CrimsonAdultContainer
        PanelStatus.PROCESSING, PanelStatus.DOWNLOADING -> AmberGoldContainer
        PanelStatus.QUEUED, PanelStatus.SUBMITTING -> CyanPulseContainer
        PanelStatus.IDLE -> InkSurface
    }
    val statusText = when (panel.status) {
        PanelStatus.IDLE -> "Pending"
        PanelStatus.SUBMITTING -> "Submitting..."
        PanelStatus.QUEUED -> if (panel.queuePosition > 0) "Queue #${panel.queuePosition} • ~${panel.waitTimeSeconds}s" else "Queued • ~${panel.waitTimeSeconds}s"
        PanelStatus.PROCESSING -> if (panel.waitTimeSeconds > 0) "Rendering • ~${panel.waitTimeSeconds}s" else "Rendering..."
        PanelStatus.DOWNLOADING -> "Downloading..."
        PanelStatus.DONE -> "Ready"
        PanelStatus.ERROR -> "Failed"
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = InkSurface,
        unfocusedContainerColor = InkSurface,
        focusedBorderColor = AmberGold,
        unfocusedBorderColor = InkBorder,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        cursorColor = AmberGold,
        focusedLabelColor = AmberGold,
        unfocusedLabelColor = TextSecondary
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("panel_card_${panel.number}"),
        shape = RoundedCornerShape(16.dp),
        color = InkSurfaceElevated,
        border = BorderStroke(1.dp, if (panel.status == PanelStatus.DONE) InkBorder else InkBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    PanelBadgeChip(number = panel.number)
                    Text(
                        text = panel.sceneSummary.ifBlank { "Panel ${panel.number}" },
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(6.dp))
                Surface(
                    color = statusBg,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        when (panel.status) {
                            PanelStatus.DONE -> Icon(Icons.Rounded.CheckCircle, null, tint = statusColor, modifier = Modifier.size(12.dp))
                            PanelStatus.ERROR -> Icon(Icons.Rounded.ErrorOutline, null, tint = statusColor, modifier = Modifier.size(12.dp))
                            PanelStatus.IDLE -> {}
                            else -> CircularProgressIndicator(modifier = Modifier.size(11.dp), color = statusColor, strokeWidth = 1.6.dp)
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusColor
                        )
                    }
                }
            }

            // Image Preview Row (compact thumbnail + dialogue preview OR full preview when ready)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                val ratioFloat = aspectRatio.width.toFloat() / aspectRatio.height.toFloat()
                Box(
                    modifier = Modifier
                        .width(126.dp)
                        .aspectRatio(ratioFloat.coerceIn(0.62f, 1.5f))
                        .clip(RoundedCornerShape(10.dp))
                        .background(InkSurface)
                        .border(1.5.dp, InkBorder, RoundedCornerShape(10.dp))
                        .clickable(enabled = !panel.localImagePath.isNullOrBlank(), onClick = onZoomImage),
                    contentAlignment = Alignment.Center
                ) {
                    if (!panel.localImagePath.isNullOrBlank() && File(panel.localImagePath).exists()) {
                        AsyncImage(
                            model = File(panel.localImagePath),
                            contentDescription = "Generated artwork for Panel ${panel.number}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isBusy) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.55f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = AmberGold, modifier = Modifier.size(28.dp))
                            }
                        }
                    } else if (isBusy) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(8.dp)
                        ) {
                            CircularProgressIndicator(
                                color = if (panel.status == PanelStatus.PROCESSING) AmberGold else CyanPulse,
                                modifier = Modifier.size(26.dp),
                                strokeWidth = 2.5.dp
                            )
                            Text(
                                text = if (panel.queuePosition > 0) "#${panel.queuePosition}" else "Working",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Image,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = "Not rendered",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (panel.narration.isNotBlank()) {
                        Text(
                            text = "CAPTION: ${panel.narration}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = AmberGoldBright,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (panel.dialogue.isNotBlank()) {
                        Text(
                            text = "\"${panel.dialogue}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = panel.imagePrompt,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (panel.errorMessage != null) {
                        Text(
                            text = panel.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonAdult
                        )
                    }
                    if (panel.modelUsed != null) {
                        Text(
                            text = "Model: ${panel.modelUsed}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanPulse,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Card Actions Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onRegenerate,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("regenerate_panel_${panel.number}")
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (panel.localImagePath == null) "Render" else "Retry",
                        style = MaterialTheme.typography.labelLarge,
                        color = AmberGold
                    )
                }

                OutlinedButton(
                    onClick = onToggleExpand,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, InkBorder),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("edit_panel_${panel.number}")
                ) {
                    Icon(
                        if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (isExpanded) "Hide" else "Edit",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }

                if (!panel.localImagePath.isNullOrBlank()) {
                    IconButton(
                        onClick = onExport,
                        modifier = Modifier.testTag("download_panel_${panel.number}")
                    ) {
                        Icon(
                            Icons.Outlined.Download,
                            contentDescription = "Save panel ${panel.number} PNG",
                            tint = CyanPulse,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Expandable Inline Editor
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = panel.sceneSummary,
                        onValueChange = { onUpdate(it, null, null, null, null) },
                        label = { Text("Scene Summary") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = panel.imagePrompt,
                        onValueChange = { onUpdate(null, it, null, null, null) },
                        label = { Text("Image Prompt (English)") },
                        minLines = 3,
                        maxLines = 6,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("panel_prompt_input_${panel.number}")
                    )
                    OutlinedTextField(
                        value = panel.negativePrompt,
                        onValueChange = { onUpdate(null, null, it, null, null) },
                        label = { Text("Negative Prompt") },
                        minLines = 2,
                        maxLines = 3,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = panel.dialogue,
                        onValueChange = { onUpdate(null, null, null, it, null) },
                        label = { Text("Speech Bubble Dialogue") },
                        minLines = 1,
                        maxLines = 3,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = panel.narration,
                        onValueChange = { onUpdate(null, null, null, null, it) },
                        label = { Text("Narration Box (Optional)") },
                        minLines = 1,
                        maxLines = 2,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
