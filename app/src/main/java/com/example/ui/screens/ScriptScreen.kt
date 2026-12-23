package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ArtStyle
import com.example.data.model.ContentMode
import com.example.data.model.DialogueLanguage
import com.example.ui.StudioUiState
import com.example.ui.components.ContentModeToggle
import com.example.ui.components.PasteScriptDialog
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldBright
import com.example.ui.theme.AmberGoldContainer
import com.example.ui.theme.CrimsonAdult
import com.example.ui.theme.CrimsonAdultContainer
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.CyanPulseContainer
import com.example.ui.theme.InkBorder
import com.example.ui.theme.InkObsidian
import com.example.ui.theme.InkSurface
import com.example.ui.theme.InkSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ScriptScreen(
    state: StudioUiState,
    onModeChange: (ContentMode) -> Unit,
    onTitleChange: (String) -> Unit,
    onStoryIdeaChange: (String) -> Unit,
    onCharacterDnaChange: (String) -> Unit,
    onArtStyleChange: (ArtStyle) -> Unit,
    onLanguageChange: (DialogueLanguage) -> Unit,
    onPanelCountChange: (Int) -> Unit,
    onSyncDnaClick: () -> Unit,
    onGenerateScript: () -> Unit,
    onCancelScript: () -> Unit,
    onImportScript: (String) -> Boolean,
    onLoadStarter: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showPasteDialog by remember { mutableStateOf(false) }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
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
            .padding(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Atmospheric Hero Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(InkSurfaceElevated)
        ) {
            Image(
                painter = painterResource(id = R.drawable.studio_hero_banner_1797994187070),
                contentDescription = "Comic studio drafting desk backdrop",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to InkObsidian.copy(alpha = 0.94f),
                                0.58f to InkObsidian.copy(alpha = 0.72f),
                                1.0f to Color.Transparent
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CyanPulseContainer,
                    border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = state.settings.scriptEngine.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CyanPulse,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Write. Render. Export.",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Direct AI Horde studio for consistent\nmulti-panel comic strips.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    lineHeight = 16.sp
                )
            }
        }

        // Content Mode Toggle
        ContentModeToggle(
            selectedMode = state.contentMode,
            onModeChange = onModeChange
        )

        // Story Setup Card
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
                Text(
                    text = "Story & Character Setup",
                    style = MaterialTheme.typography.titleMedium,
                    color = AmberGoldBright
                )

                OutlinedTextField(
                    value = state.projectTitle,
                    onValueChange = onTitleChange,
                    label = { Text("Comic Title") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("project_title_input")
                )

                OutlinedTextField(
                    value = state.storyIdea,
                    onValueChange = onStoryIdeaChange,
                    label = { Text("Story Idea / Plot") },
                    placeholder = { Text("Describe the story arc, conflict, and twist...") },
                    minLines = 3,
                    maxLines = 6,
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("story_idea_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = state.characterDna,
                        onValueChange = onCharacterDnaChange,
                        label = { Text("Character Consistency / DNA") },
                        placeholder = { Text("e.g. tall woman with silver hair, black jacket; young man...") },
                        minLines = 2,
                        maxLines = 4,
                        colors = textFieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("character_dna_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Auto-injected into every panel prompt",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onSyncDnaClick)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("sync_dna_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Sync,
                                contentDescription = null,
                                tint = CyanPulse,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Sync DNA",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyanPulse
                            )
                        }
                    }
                }
            }
        }

        // Style, Language & Panel Count Card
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
                Text(
                    text = "Art Style",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ArtStyle.entries.forEach { style ->
                        val selected = state.artStyle == style
                        FilterChip(
                            selected = selected,
                            onClick = { onArtStyleChange(style) },
                            label = {
                                Text(
                                    text = style.label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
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
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("style_chip_${style.name.lowercase()}")
                        )
                    }
                }

                Text(
                    text = "Dialogue Language",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DialogueLanguage.entries.forEach { lang ->
                        val selected = state.dialogueLanguage == lang
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onLanguageChange(lang) }
                                .testTag("lang_chip_${lang.name.lowercase()}"),
                            color = if (selected) CyanPulseContainer else InkSurface,
                            border = BorderStroke(1.dp, if (selected) CyanPulse else InkBorder),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = lang.label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                    color = if (selected) CyanPulse else TextSecondary
                                )
                            }
                        }
                    }
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Number of Panels",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextSecondary
                        )
                        Surface(
                            color = AmberGoldContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${state.panelCount} Panels",
                                style = MaterialTheme.typography.labelLarge,
                                color = AmberGoldBright,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Slider(
                        value = state.panelCount.toFloat(),
                        onValueChange = { onPanelCountChange(it.toInt()) },
                        valueRange = 4f..10f,
                        steps = 5,
                        colors = SliderDefaults.colors(
                            thumbColor = AmberGold,
                            activeTrackColor = AmberGold,
                            inactiveTrackColor = InkBorder
                        ),
                        modifier = Modifier.testTag("panel_count_slider")
                    )
                }
            }
        }

        // Script Status / Error Banner
        AnimatedVisibility(visible = state.scriptStatusMessage != null || state.scriptError != null) {
            val isError = state.scriptError != null
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = if (isError) CrimsonAdultContainer else CyanPulseContainer,
                border = BorderStroke(1.dp, if (isError) CrimsonAdult else CyanPulse)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.isGeneratingScript && !isError) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = CyanPulse,
                            strokeWidth = 2.dp
                        )
                    }
                    Text(
                        text = state.scriptError ?: state.scriptStatusMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) CrimsonAdult else TextPrimary
                    )
                }
            }
        }

        // Primary Generate CTA
        if (state.isGeneratingScript) {
            Button(
                onClick = onCancelScript,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CrimsonAdult,
                    contentColor = TextPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 15.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("cancel_script_button")
            ) {
                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Cancel Script Generation",
                    style = MaterialTheme.typography.titleSmall
                )
            }
        } else {
            Button(
                onClick = onGenerateScript,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberGold,
                    contentColor = InkObsidian
                ),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 15.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("generate_script_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Generate ${state.panelCount}-Panel Script",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }

        // Secondary Actions Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { showPasteDialog = true },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, InkBorder),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("paste_script_button")
            ) {
                Icon(
                    Icons.Outlined.ContentPaste,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Paste Script", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
            }

            OutlinedButton(
                onClick = onLoadStarter,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, InkBorder),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("load_starter_button")
            ) {
                Icon(
                    Icons.Outlined.RestartAlt,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Starter Plot", color = TextSecondary, style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (showPasteDialog) {
        PasteScriptDialog(
            onDismiss = { showPasteDialog = false },
            onImport = onImportScript
        )
    }
}
