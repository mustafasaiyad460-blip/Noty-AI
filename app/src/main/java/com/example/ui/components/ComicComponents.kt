package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ContentMode
import com.example.data.model.NarrationStyle
import com.example.data.model.SavedProjectSummary
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BangersFamily
import com.example.ui.theme.BubbleFill
import com.example.ui.theme.BubbleInk
import com.example.ui.theme.ComicNeueFamily
import com.example.ui.theme.CrimsonAdult
import com.example.ui.theme.CrimsonAdultContainer
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.EmeraldSafeContainer
import com.example.ui.theme.InkBorder
import com.example.ui.theme.InkObsidian
import com.example.ui.theme.InkSurfaceElevated
import com.example.ui.theme.NarrationDark
import com.example.ui.theme.NarrationYellow
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StudioHeaderBar(
    contentMode: ContentMode,
    projectTitle: String,
    savedCount: Int,
    onSaveClick: () -> Unit,
    onOpenProjectsClick: () -> Unit,
    onToggleMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeBg by animateColorAsState(
        targetValue = if (contentMode == ContentMode.ADULT) CrimsonAdultContainer else EmeraldSafeContainer,
        animationSpec = spring(),
        label = "badgeBg"
    )
    val badgeFg by animateColorAsState(
        targetValue = if (contentMode == ContentMode.ADULT) CrimsonAdult else EmeraldSafe,
        animationSpec = spring(),
        label = "badgeFg"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = InkObsidian,
        border = BorderStroke(1.dp, InkBorder.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "COMIC STUDIO",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 24.sp,
                            letterSpacing = 1.4.sp
                        ),
                        color = AmberGold
                    )
                    Surface(
                        color = badgeBg,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, badgeFg.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .clickable(onClick = onToggleMode)
                            .testTag("header_mode_badge")
                    ) {
                        Text(
                            text = contentMode.badge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = projectTitle.ifBlank { "Untitled Comic" },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onSaveClick,
                modifier = Modifier.testTag("header_save_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Save,
                    contentDescription = "Save current comic project",
                    tint = TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Box {
                IconButton(
                    onClick = onOpenProjectsClick,
                    modifier = Modifier.testTag("header_projects_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FolderOpen,
                        contentDescription = "Open saved projects",
                        tint = AmberGold,
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (savedCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 6.dp)
                            .size(16.dp)
                            .background(AmberGold, RoundedCornerShape(50)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (savedCount > 9) "9+" else savedCount.toString(),
                            color = InkObsidian,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ContentModeToggle(
    selectedMode: ContentMode,
    onModeChange: (ContentMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(InkSurfaceElevated)
            .border(1.dp, InkBorder, RoundedCornerShape(14.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val isSfw = selectedMode == ContentMode.SFW
        ModePill(
            label = "Normal (SFW)",
            selected = isSfw,
            activeBg = EmeraldSafeContainer,
            activeBorder = EmeraldSafe,
            activeText = EmeraldSafe,
            icon = Icons.Rounded.Shield,
            onClick = { onModeChange(ContentMode.SFW) },
            modifier = Modifier
                .weight(1f)
                .testTag("mode_sfw_button")
        )
        ModePill(
            label = "18+ Uncensored",
            selected = !isSfw,
            activeBg = CrimsonAdultContainer,
            activeBorder = CrimsonAdult,
            activeText = CrimsonAdult,
            icon = Icons.Rounded.LocalFireDepartment,
            onClick = { onModeChange(ContentMode.ADULT) },
            modifier = Modifier
                .weight(1f)
                .testTag("mode_adult_button")
        )
    }
}

@Composable
private fun ModePill(
    label: String,
    selected: Boolean,
    activeBg: Color,
    activeBorder: Color,
    activeText: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (selected) activeBg else Color.Transparent,
        animationSpec = spring(),
        label = "pillBg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) activeBorder.copy(alpha = 0.8f) else Color.Transparent,
        animationSpec = spring(),
        label = "pillBorder"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) activeText else TextSecondary,
        animationSpec = spring(),
        label = "pillFg"
    )

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ComicNarrationBox(
    text: String,
    style: NarrationStyle,
    modifier: Modifier = Modifier
) {
    val isYellow = style == NarrationStyle.YELLOW
    Surface(
        modifier = modifier.shadow(4.dp, RoundedCornerShape(6.dp)),
        shape = RoundedCornerShape(6.dp),
        color = if (isYellow) NarrationYellow else NarrationDark,
        border = BorderStroke(
            width = 2.dp,
            color = if (isYellow) BubbleInk else AmberGold
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = ComicNeueFamily,
                fontWeight = FontWeight.Bold,
                lineHeight = 16.sp,
                fontSize = 12.sp
            ),
            color = if (isYellow) BubbleInk else TextPrimary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun ComicSpeechBubble(
    text: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.shadow(6.dp, RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
            color = BubbleFill,
            border = BorderStroke(2.2.dp, BubbleInk)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = ComicNeueFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    lineHeight = 17.sp
                ),
                color = BubbleInk,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
        Canvas(
            modifier = Modifier
                .width(22.dp)
                .height(10.dp)
        ) {
            val fillPath = Path().apply {
                moveTo(2f, -2f)
                lineTo(size.width * 0.35f, size.height)
                lineTo(size.width - 2f, -2f)
                close()
            }
            drawPath(path = fillPath, color = BubbleFill)
            val strokePath = Path().apply {
                moveTo(2f, -1f)
                lineTo(size.width * 0.35f, size.height)
                lineTo(size.width - 2f, -1f)
            }
            drawPath(
                path = strokePath,
                color = BubbleInk,
                style = Stroke(width = 4.5f)
            )
        }
    }
}

@Composable
fun PanelBadgeChip(
    number: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = AmberGold,
        border = BorderStroke(1.5.dp, BubbleInk)
    ) {
        Text(
            text = "#$number",
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = BangersFamily,
                fontSize = 16.sp,
                letterSpacing = 0.8.sp
            ),
            color = BubbleInk,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedProjectsSheet(
    projects: List<SavedProjectSummary>,
    activeProjectId: Long?,
    onDismiss: () -> Unit,
    onSaveCurrent: () -> Unit,
    onLoadProject: (Long) -> Unit,
    onDeleteProject: (Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dateFormat = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Saved Projects",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Button(
                    onClick = onSaveCurrent,
                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = InkObsidian),
                    modifier = Modifier.testTag("sheet_save_current_button")
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Current")
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            if (projects.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = InkSurfaceElevated,
                    border = BorderStroke(1.dp, InkBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "No saved comics yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Tap Save Current to store your script, prompts, and rendered images locally.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(projects, key = { it.id }) { proj ->
                        val isActive = proj.id == activeProjectId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onLoadProject(proj.id)
                                    onDismiss()
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = InkSurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (isActive) AmberGold else InkBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = proj.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (isActive) AmberGold else TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Surface(
                                            color = if (proj.contentMode == ContentMode.ADULT) CrimsonAdultContainer else EmeraldSafeContainer,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = proj.contentMode.badge,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (proj.contentMode == ContentMode.ADULT) CrimsonAdult else EmeraldSafe,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = "${proj.readyCount}/${proj.panelCount} images • ${proj.artStyle.label} • ${dateFormat.format(Date(proj.updatedAt))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteProject(proj.id) },
                                    modifier = Modifier.testTag("delete_project_${proj.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete project",
                                        tint = CrimsonAdult,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PasteScriptDialog(
    onDismiss: () -> Unit,
    onImport: (String) -> Boolean
) {
    var pasted by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Paste Comic Script", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Paste either a JSON array of panels OR numbered text like:\nPanel 1:\nImage Prompt: ...\nDialogue: ...\nNarration: ...",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = pasted,
                    onValueChange = { pasted = it },
                    placeholder = { Text("Paste your 4–10 panel script here...") },
                    minLines = 7,
                    maxLines = 12,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("paste_script_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (onImport(pasted)) onDismiss()
                },
                enabled = pasted.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = InkObsidian),
                modifier = Modifier.testTag("confirm_import_script_button")
            ) {
                Text("Parse & Load")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
