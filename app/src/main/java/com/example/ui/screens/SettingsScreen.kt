package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.ANONYMOUS_HORDE_KEY
import com.example.data.model.AppSettings
import com.example.data.model.AspectRatioOption
import com.example.data.model.SamplerOption
import com.example.data.model.ScriptEngine
import com.example.ui.StudioUiState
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
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: StudioUiState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onCheckKey: (String) -> Unit,
    onSaveProject: () -> Unit,
    onOpenProjects: () -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = state.settings
    var apiKeyDraft by remember(settings.hordeApiKey) { mutableStateOf(settings.hordeApiKey) }
    var customUrlDraft by remember(settings.customBaseUrl) { mutableStateOf(settings.customBaseUrl) }
    var customKeyDraft by remember(settings.customApiKey) { mutableStateOf(settings.customApiKey) }
    var customModelDraft by remember(settings.customModel) { mutableStateOf(settings.customModel) }
    var revealKey by remember { mutableStateOf(false) }

    LaunchedEffect(settings.hordeApiKey) {
        apiKeyDraft = settings.hordeApiKey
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // AI Horde API Key Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = InkSurfaceElevated,
            border = BorderStroke(1.dp, InkBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Key, contentDescription = null, tint = AmberGold)
                    Text("AI Horde API Key", style = MaterialTheme.typography.titleMedium, color = AmberGoldBright)
                }

                OutlinedTextField(
                    value = apiKeyDraft,
                    onValueChange = {
                        apiKeyDraft = it
                        onUpdateSettings { s -> s.copy(hordeApiKey = it.trim().ifBlank { ANONYMOUS_HORDE_KEY }) }
                    },
                    label = { Text("API Key (default: 0000000000)") },
                    singleLine = true,
                    visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { revealKey = !revealKey }) {
                            Icon(
                                if (revealKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (revealKey) "Hide API key" else "Show API key",
                                tint = TextSecondary
                            )
                        }
                    },
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_horde_key_input")
                )

                Text(
                    text = "Pre-filled with 0000000000 for free instant access. Register a free personal key at aihorde.net for faster queue priority and kudos tracking.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onUpdateSettings { s -> s.copy(hordeApiKey = apiKeyDraft.trim().ifBlank { ANONYMOUS_HORDE_KEY }) }
                            onCheckKey(apiKeyDraft.trim())
                        },
                        enabled = !state.isCheckingKey,
                        colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = InkObsidian),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("verify_horde_key_button")
                    ) {
                        if (state.isCheckingKey) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = InkObsidian, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.VerifiedUser, null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("Check Key & Kudos")
                    }
                    OutlinedButton(
                        onClick = {
                            apiKeyDraft = ANONYMOUS_HORDE_KEY
                            onUpdateSettings { s -> s.copy(hordeApiKey = ANONYMOUS_HORDE_KEY) }
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, InkBorder),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Use Free", color = TextSecondary)
                    }
                }

                AnimatedVisibility(visible = state.userInfo != null || state.keyCheckError != null) {
                    val info = state.userInfo
                    if (info != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldSafeContainer,
                            border = BorderStroke(1.dp, EmeraldSafe)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldSafe, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "${info.username} • ${info.kudos.roundToInt()} kudos" +
                                        if (info.trusted) " • Trusted" else if (info.isAnonymous) " • Anonymous" else "",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary
                                )
                            }
                        }
                    } else if (state.keyCheckError != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = CrimsonAdultContainer,
                            border = BorderStroke(1.dp, CrimsonAdult)
                        ) {
                            Text(
                                text = state.keyCheckError,
                                style = MaterialTheme.typography.bodySmall,
                                color = CrimsonAdult,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        // Script Engine Selector Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = InkSurfaceElevated,
            border = BorderStroke(1.dp, InkBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Script Engine", style = MaterialTheme.typography.titleMedium, color = AmberGoldBright)

                ScriptEngine.entries.forEach { engine ->
                    val selected = settings.scriptEngine == engine
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onUpdateSettings { s -> s.copy(scriptEngine = engine) } }
                            .testTag("engine_option_${engine.name.lowercase()}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) CyanPulseContainer else InkSurface,
                        border = BorderStroke(1.dp, if (selected) CyanPulse else InkBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                if (selected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (selected) CyanPulse else TextMuted
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = engine.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) CyanPulse else TextPrimary
                                )
                                Text(
                                    text = engine.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = settings.scriptEngine == ScriptEngine.CUSTOM_OPENAI) {
                    Column(
                        modifier = Modifier.padding(top = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = customUrlDraft,
                            onValueChange = {
                                customUrlDraft = it
                                onUpdateSettings { s -> s.copy(customBaseUrl = it) }
                            },
                            label = { Text("Base URL (HTTPS)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = customKeyDraft,
                            onValueChange = {
                                customKeyDraft = it
                                onUpdateSettings { s -> s.copy(customApiKey = it) }
                            },
                            label = { Text("API Key (optional)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = customModelDraft,
                            onValueChange = {
                                customModelDraft = it
                                onUpdateSettings { s -> s.copy(customModel = it) }
                            },
                            label = { Text("Model Name") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Image Generation Defaults Card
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
                Text("Image Generation Defaults", style = MaterialTheme.typography.titleMedium, color = AmberGoldBright)

                Text("Default Resolution", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AspectRatioOption.entries.forEach { ratio ->
                        val selected = settings.defaultAspectRatio == ratio
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onUpdateSettings { s -> s.copy(defaultAspectRatio = ratio) } },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) AmberGoldContainer else InkSurface,
                            border = BorderStroke(1.dp, if (selected) AmberGold else InkBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                Text(
                                    text = "${ratio.width}×${ratio.height}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) AmberGoldBright else TextSecondary
                                )
                            }
                        }
                    }
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Default Steps", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("${settings.steps}", style = MaterialTheme.typography.labelMedium, color = AmberGoldBright)
                    }
                    Slider(
                        value = settings.steps.toFloat(),
                        onValueChange = { v -> onUpdateSettings { s -> s.copy(steps = v.toInt()) } },
                        valueRange = 10f..35f,
                        colors = SliderDefaults.colors(thumbColor = AmberGold, activeTrackColor = AmberGold, inactiveTrackColor = InkBorder)
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("CFG Scale", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("%.1f".format(settings.cfgScale), style = MaterialTheme.typography.labelMedium, color = AmberGoldBright)
                    }
                    Slider(
                        value = settings.cfgScale,
                        onValueChange = { v -> onUpdateSettings { s -> s.copy(cfgScale = (v * 2).roundToInt() / 2f) } },
                        valueRange = 1f..15f,
                        colors = SliderDefaults.colors(thumbColor = AmberGold, activeTrackColor = AmberGold, inactiveTrackColor = InkBorder)
                    )
                }

                Text("Sampler", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SamplerOption.entries.forEach { sampler ->
                        val selected = settings.sampler == sampler
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateSettings { s -> s.copy(sampler = sampler) } },
                            label = { Text(sampler.label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberGoldContainer,
                                selectedLabelColor = AmberGoldBright,
                                containerColor = InkSurface,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = InkBorder,
                                selectedBorderColor = AmberGold
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Text("Batch Concurrency (Free Key Safe: 1–3)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1, 2, 3).forEach { level ->
                        val selected = settings.batchConcurrency == level
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onUpdateSettings { s -> s.copy(batchConcurrency = level) } }
                                .testTag("concurrency_$level"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) CyanPulseContainer else InkSurface,
                            border = BorderStroke(1.dp, if (selected) CyanPulse else InkBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$level× Parallel",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) CyanPulse else TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Projects & Storage Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = InkSurfaceElevated,
            border = BorderStroke(1.dp, InkBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Projects & Local Storage", style = MaterialTheme.typography.titleMedium, color = AmberGoldBright)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onSaveProject,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.Save, null, tint = AmberGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Project", color = AmberGold)
                    }
                    OutlinedButton(
                        onClick = onOpenProjects,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, InkBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.FolderOpen, null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Load (${state.savedProjects.size})", color = TextPrimary)
                    }
                }
                OutlinedButton(
                    onClick = onClearCache,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CrimsonAdult.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("clear_cache_button")
                ) {
                    Icon(Icons.Outlined.DeleteSweep, null, tint = CrimsonAdult, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Clear Cached Panel Images", color = CrimsonAdult)
                }
            }
        }

        // Info Footer
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = InkSurface,
            border = BorderStroke(1.dp, InkBorder)
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Outlined.Info, null, tint = CyanPulse, modifier = Modifier.size(18.dp))
                Text(
                    text = "Direct AI Horde Architecture: All script and image requests go straight from this device to aihorde.net (no Gemini API, no intermediary server). Prompts, images, and saved projects stay local on your phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}
