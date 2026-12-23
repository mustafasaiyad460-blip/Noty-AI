package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ContentMode
import com.example.ui.StudioTab
import com.example.ui.StudioViewModel
import com.example.ui.components.SavedProjectsSheet
import com.example.ui.components.StudioHeaderBar
import com.example.ui.screens.ComicReaderScreen
import com.example.ui.screens.PanelsScreen
import com.example.ui.screens.ScriptScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldContainer
import com.example.ui.theme.ComicStudioTheme
import com.example.ui.theme.InkObsidian
import com.example.ui.theme.InkSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

class MainActivity : ComponentActivity() {
    private val viewModel: StudioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            ComicStudioTheme {
                ComicStudioApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun ComicStudioApp(viewModel: StudioViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showSavedProjectsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Back handler returns secondary tabs to Script home tab
    BackHandler(enabled = state.currentTab != StudioTab.SCRIPT) {
        viewModel.selectTab(StudioTab.SCRIPT)
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(InkObsidian),
        containerColor = InkObsidian,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            StudioHeaderBar(
                contentMode = state.contentMode,
                projectTitle = state.projectTitle,
                savedCount = state.savedProjects.size,
                onSaveClick = viewModel::saveCurrentProject,
                onOpenProjectsClick = { showSavedProjectsSheet = true },
                onToggleMode = {
                    val next = if (state.contentMode == ContentMode.SFW) ContentMode.ADULT else ContentMode.SFW
                    viewModel.setContentMode(next)
                },
                modifier = Modifier.statusBarsPadding()
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = InkSurface,
                tonalElevation = 0.dp,
                windowInsets = WindowInsets.navigationBars
            ) {
                StudioTab.entries.forEach { tab ->
                    val selected = state.currentTab == tab
                    val label = when (tab) {
                        StudioTab.PANELS -> "Panels (${state.panels.size})"
                        else -> tab.label
                    }
                    val icon = when (tab) {
                        StudioTab.SCRIPT -> if (selected) Icons.Rounded.EditNote else Icons.Outlined.EditNote
                        StudioTab.PANELS -> if (selected) Icons.Rounded.GridView else Icons.Outlined.GridView
                        StudioTab.COMIC -> if (selected) Icons.Rounded.AutoStories else Icons.Outlined.AutoStories
                        StudioTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
                    }

                    NavigationBarItem(
                        selected = selected,
                        onClick = { viewModel.selectTab(tab) },
                        icon = {
                            if (tab == StudioTab.PANELS && state.readyPanelCount > 0) {
                                BadgedBox(
                                    badge = {
                                        Badge(containerColor = AmberGold, contentColor = InkObsidian) {
                                            Text(state.readyPanelCount.toString())
                                        }
                                    }
                                ) {
                                    Icon(icon, contentDescription = label)
                                }
                            } else {
                                Icon(icon, contentDescription = label)
                            }
                        },
                        label = { Text(label, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AmberGold,
                            selectedTextColor = AmberGold,
                            indicatorColor = AmberGoldContainer,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted
                        ),
                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
            ) {
                Crossfade(
                    targetState = state.currentTab,
                    label = "studio_tab_crossfade"
                ) { tab ->
                    when (tab) {
                        StudioTab.SCRIPT -> ScriptScreen(
                            state = state,
                            onModeChange = viewModel::setContentMode,
                            onTitleChange = viewModel::updateProjectTitle,
                            onStoryIdeaChange = viewModel::updateStoryIdea,
                            onCharacterDnaChange = viewModel::updateCharacterDna,
                            onArtStyleChange = viewModel::setArtStyle,
                            onLanguageChange = viewModel::setDialogueLanguage,
                            onPanelCountChange = viewModel::setPanelCount,
                            onSyncDnaClick = viewModel::syncDnaAndStyleToAllPanels,
                            onGenerateScript = viewModel::generateScript,
                            onCancelScript = viewModel::cancelScriptGeneration,
                            onImportScript = viewModel::importManualScript,
                            onLoadStarter = viewModel::loadStarterTemplate
                        )

                        StudioTab.PANELS -> PanelsScreen(
                            state = state,
                            onRefreshModels = viewModel::refreshModels,
                            onSelectModel = viewModel::selectModel,
                            onSelectAspectRatio = viewModel::selectAspectRatio,
                            onStepsChange = viewModel::setSteps,
                            onGenerateAll = viewModel::generateAllPanels,
                            onStopQueue = viewModel::stopQueue,
                            onRegeneratePanel = viewModel::regenerateSinglePanel,
                            onUpdatePanel = viewModel::updatePanel,
                            onExportPanel = { panel, withOverlays ->
                                viewModel.exportSinglePanel(panel, withOverlays, false)
                            }
                        )

                        StudioTab.COMIC -> ComicReaderScreen(
                            state = state,
                            onLayoutChange = viewModel::setReaderLayout,
                            onToggleOverlays = viewModel::toggleOverlays,
                            onNarrationStyleChange = viewModel::setNarrationStyle,
                            onExportFullStrip = viewModel::exportFullStrip,
                            onExportSinglePanel = viewModel::exportSinglePanel
                        )

                        StudioTab.SETTINGS -> SettingsScreen(
                            state = state,
                            onUpdateSettings = viewModel::updateSettings,
                            onCheckKey = viewModel::checkHordeKey,
                            onSaveProject = viewModel::saveCurrentProject,
                            onOpenProjects = { showSavedProjectsSheet = true },
                            onClearCache = viewModel::clearImageCache
                        )
                    }
                }
            }
        }
    }

    if (showSavedProjectsSheet) {
        SavedProjectsSheet(
            projects = state.savedProjects,
            activeProjectId = state.activeProjectId,
            onDismiss = { showSavedProjectsSheet = false },
            onSaveCurrent = viewModel::saveCurrentProject,
            onLoadProject = viewModel::loadProject,
            onDeleteProject = viewModel::deleteProject
        )
    }
}
