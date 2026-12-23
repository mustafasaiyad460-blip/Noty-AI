package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.ComicRepository
import com.example.data.local.SettingsStore
import com.example.data.model.AUTO_BEST_MODEL_ID
import com.example.data.model.AppSettings
import com.example.data.model.ArtStyle
import com.example.data.model.AspectRatioOption
import com.example.data.model.ComicPanel
import com.example.data.model.ComicReaderLayout
import com.example.data.model.ContentMode
import com.example.data.model.DEFAULT_NEGATIVE_PROMPT
import com.example.data.model.DialogueLanguage
import com.example.data.model.HordeModel
import com.example.data.model.HordeUserInfo
import com.example.data.model.NarrationStyle
import com.example.data.model.PanelStatus
import com.example.data.model.SamplerOption
import com.example.data.model.SavedProjectSummary
import com.example.data.model.ScriptEngine
import com.example.data.network.AiHordeClient
import com.example.data.parser.ScriptParser
import com.example.export.ComicExporter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File

enum class StudioTab(val label: String) {
    SCRIPT("Script"),
    PANELS("Panels"),
    COMIC("Comic"),
    SETTINGS("Settings")
}

data class StudioUiState(
    val currentTab: StudioTab = StudioTab.SCRIPT,
    val activeProjectId: Long? = null,
    val projectTitle: String = "Neon Rain: Case 09",
    val contentMode: ContentMode = ContentMode.SFW,
    val storyIdea: String = "Two cyber-noir investigators race across rain-slicked rooftops in District Nine after intercepting a rogue memory chip before corporate drones lock down the city.",
    val characterDna: String = "tall woman with silver bob hair, dark trench coat, amber visor; young courier with messy black hair, teal tech jacket",
    val artStyle: ArtStyle = ArtStyle.MANHWA,
    val dialogueLanguage: DialogueLanguage = DialogueLanguage.ENGLISH,
    val panelCount: Int = 10,
    val panels: List<ComicPanel> = ScriptParser.createStarterTemplate(
        characterDna = "tall woman with silver bob hair, dark trench coat, amber visor; young courier with messy black hair, teal tech jacket",
        artStyle = ArtStyle.MANHWA,
        panelCount = 10
    ),
    // Script Generation
    val isGeneratingScript: Boolean = false,
    val scriptStatusMessage: String? = null,
    val scriptError: String? = null,
    // Models & Image Batch Queue
    val availableModels: List<HordeModel> = emptyList(),
    val isLoadingModels: Boolean = false,
    val modelsError: String? = null,
    val selectedModel: String = AUTO_BEST_MODEL_ID,
    val selectedAspectRatio: AspectRatioOption = AspectRatioOption.SQUARE,
    val steps: Int = 20,
    val isBatchRunning: Boolean = false,
    // Comic Reader
    val readerLayout: ComicReaderLayout = ComicReaderLayout.WEBTOON,
    val showOverlays: Boolean = true,
    val narrationStyle: NarrationStyle = NarrationStyle.YELLOW,
    val isExporting: Boolean = false,
    // Settings & Projects
    val settings: AppSettings = AppSettings(),
    val userInfo: HordeUserInfo? = null,
    val isCheckingKey: Boolean = false,
    val keyCheckError: String? = null,
    val savedProjects: List<SavedProjectSummary> = emptyList()
) {
    val readyPanelCount: Int
        get() = panels.count { !it.localImagePath.isNullOrBlank() && it.status == PanelStatus.DONE }

    val activeJobsCount: Int
        get() = panels.count {
            it.status == PanelStatus.SUBMITTING ||
                it.status == PanelStatus.QUEUED ||
                it.status == PanelStatus.PROCESSING ||
                it.status == PanelStatus.DOWNLOADING
        }
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val hordeClient = AiHordeClient()
    private val settingsStore = SettingsStore(application)
    private val repository = ComicRepository(AppDatabase.getInstance(application).comicProjectDao())
    private val imagesDir = File(application.filesDir, "panel_images").apply { mkdirs() }

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var scriptJob: Job? = null
    private var batchJob: Job? = null
    private val singlePanelJobs = mutableMapOf<String, Job>()

    init {
        viewModelScope.launch {
            settingsStore.settingsFlow.collect { loaded ->
                _uiState.update { state ->
                    state.copy(
                        settings = loaded,
                        selectedAspectRatio = if (!state.isBatchRunning) loaded.defaultAspectRatio else state.selectedAspectRatio,
                        steps = if (!state.isBatchRunning) loaded.steps else state.steps
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.savedProjects.collect { list ->
                _uiState.update { it.copy(savedProjects = list) }
            }
        }
        refreshModels()
    }

    fun selectTab(tab: StudioTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun setContentMode(mode: ContentMode) {
        _uiState.update { it.copy(contentMode = mode) }
    }

    fun updateProjectTitle(title: String) {
        _uiState.update { it.copy(projectTitle = title) }
    }

    fun updateStoryIdea(idea: String) {
        _uiState.update { it.copy(storyIdea = idea) }
    }

    fun updateCharacterDna(dna: String) {
        _uiState.update { it.copy(characterDna = dna) }
    }

    fun setArtStyle(style: ArtStyle) {
        _uiState.update { it.copy(artStyle = style) }
    }

    fun setDialogueLanguage(language: DialogueLanguage) {
        _uiState.update { it.copy(dialogueLanguage = language) }
    }

    fun setPanelCount(count: Int) {
        val clamped = count.coerceIn(4, 10)
        _uiState.update { state ->
            val current = state.panels.toMutableList()
            if (clamped < current.size) {
                state.copy(panelCount = clamped, panels = current.take(clamped))
            } else if (clamped > current.size) {
                while (current.size < clamped) {
                    val num = current.size + 1
                    current.add(
                        ComicPanel(
                            number = num,
                            sceneSummary = "Panel $num scene",
                            imagePrompt = ScriptParser.composeFinalPrompt(
                                "dramatic comic panel composition, dynamic lighting",
                                state.characterDna,
                                state.artStyle
                            ),
                            negativePrompt = DEFAULT_NEGATIVE_PROMPT
                        )
                    )
                }
                state.copy(panelCount = clamped, panels = current)
            } else {
                state.copy(panelCount = clamped)
            }
        }
    }

    fun syncDnaAndStyleToAllPanels() {
        _uiState.update { state ->
            val updated = state.panels.map { panel ->
                panel.copy(
                    imagePrompt = ScriptParser.composeFinalPrompt(
                        panel.imagePrompt,
                        state.characterDna,
                        state.artStyle
                    )
                )
            }
            state.copy(panels = updated)
        }
        emitToast("Character DNA & art style synced to all panels")
    }

    fun loadStarterTemplate() {
        val state = _uiState.value
        val template = ScriptParser.createStarterTemplate(
            characterDna = state.characterDna,
            artStyle = state.artStyle,
            panelCount = state.panelCount
        )
        _uiState.update {
            it.copy(
                activeProjectId = null,
                projectTitle = "Neon Rain: Case 09",
                panels = template,
                scriptError = null,
                scriptStatusMessage = null
            )
        }
        emitToast("Loaded ${template.size}-panel starter template")
    }

    fun generateScript() {
        val state = _uiState.value
        if (state.storyIdea.isBlank()) {
            _uiState.update { it.copy(scriptError = "Enter a story idea or plot before generating a script.") }
            return
        }
        scriptJob?.cancel()
        scriptJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGeneratingScript = true,
                    scriptError = null,
                    scriptStatusMessage = "Preparing ${state.panelCount}-panel prompt..."
                )
            }
            try {
                val prompt = ScriptParser.buildScriptPrompt(
                    storyIdea = state.storyIdea,
                    characterDna = state.characterDna,
                    artStyle = state.artStyle,
                    language = state.dialogueLanguage,
                    panelCount = state.panelCount,
                    mode = state.contentMode
                )

                val rawOutput = when (state.settings.scriptEngine) {
                    ScriptEngine.AI_HORDE -> {
                        hordeClient.generateScriptWithAiHorde(
                            apiKey = state.settings.hordeApiKey,
                            prompt = prompt,
                            onProgress = { progress ->
                                _uiState.update { s -> s.copy(scriptStatusMessage = progress.message) }
                            }
                        )
                    }
                    ScriptEngine.POLLINATIONS -> {
                        _uiState.update { it.copy(scriptStatusMessage = "Generating with Pollinations Text...") }
                        hordeClient.generateScriptWithPollinations(prompt)
                    }
                    ScriptEngine.CUSTOM_OPENAI -> {
                        _uiState.update { it.copy(scriptStatusMessage = "Generating with Custom OpenAI API...") }
                        hordeClient.generateScriptWithCustomOpenAi(
                            baseUrlInput = state.settings.customBaseUrl,
                            apiKey = state.settings.customApiKey,
                            modelName = state.settings.customModel,
                            prompt = prompt
                        )
                    }
                }

                val parsed = ScriptParser.parseScript(
                    rawText = rawOutput,
                    characterDna = state.characterDna,
                    artStyle = state.artStyle,
                    expectedCount = state.panelCount
                )

                if (parsed.isEmpty()) {
                    throw IllegalStateException("Could not parse script output. Try again or paste manually.")
                }

                _uiState.update {
                    it.copy(
                        isGeneratingScript = false,
                        scriptStatusMessage = "Generated ${parsed.size} panels!",
                        scriptError = null,
                        panels = parsed,
                        currentTab = StudioTab.PANELS
                    )
                }
                emitToast("${parsed.size}-panel script ready! Tap Generate All Images.")
            } catch (ce: CancellationException) {
                _uiState.update { it.copy(isGeneratingScript = false, scriptStatusMessage = "Cancelled") }
                throw ce
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isGeneratingScript = false,
                        scriptStatusMessage = null,
                        scriptError = e.message ?: "Script generation failed."
                    )
                }
            }
        }
    }

    fun cancelScriptGeneration() {
        scriptJob?.cancel()
        _uiState.update { it.copy(isGeneratingScript = false, scriptStatusMessage = null) }
    }

    fun importManualScript(rawText: String): Boolean {
        val state = _uiState.value
        val parsed = ScriptParser.parseScript(
            rawText = rawText,
            characterDna = state.characterDna,
            artStyle = state.artStyle,
            expectedCount = state.panelCount
        )
        if (parsed.isEmpty()) {
            emitToast("Could not detect any panels in pasted text.")
            return false
        }
        _uiState.update {
            it.copy(
                panels = parsed,
                currentTab = StudioTab.PANELS,
                scriptError = null
            )
        }
        emitToast("Imported ${parsed.size} panels!")
        return true
    }

    fun updatePanel(
        panelId: String,
        sceneSummary: String? = null,
        imagePrompt: String? = null,
        negativePrompt: String? = null,
        dialogue: String? = null,
        narration: String? = null
    ) {
        _uiState.update { state ->
            state.copy(
                panels = state.panels.map { panel ->
                    if (panel.id == panelId) {
                        panel.copy(
                            sceneSummary = sceneSummary ?: panel.sceneSummary,
                            imagePrompt = imagePrompt ?: panel.imagePrompt,
                            negativePrompt = negativePrompt ?: panel.negativePrompt,
                            dialogue = dialogue ?: panel.dialogue,
                            narration = narration ?: panel.narration
                        )
                    } else {
                        panel
                    }
                }
            )
        }
    }

    fun refreshModels() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingModels = true, modelsError = null) }
            try {
                val models = hordeClient.fetchImageModels()
                _uiState.update {
                    it.copy(
                        availableModels = models,
                        isLoadingModels = false,
                        modelsError = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingModels = false,
                        modelsError = e.message ?: "Unable to fetch AI Horde models"
                    )
                }
            }
        }
    }

    fun selectModel(modelName: String) {
        _uiState.update { it.copy(selectedModel = modelName) }
    }

    fun selectAspectRatio(option: AspectRatioOption) {
        _uiState.update { it.copy(selectedAspectRatio = option) }
    }

    fun setSteps(value: Int) {
        _uiState.update { it.copy(steps = value.coerceIn(10, 35)) }
    }

    fun generateAllPanels() {
        val state = _uiState.value
        if (state.isBatchRunning) return
        val targets = state.panels.filter { it.imagePrompt.isNotBlank() }
        if (targets.isEmpty()) {
            emitToast("Add or generate panel prompts first.")
            return
        }

        // Prioritize ungenerated or errored panels; if all done, regenerate all
        val pending = targets.filter { it.localImagePath.isNullOrBlank() || it.status != PanelStatus.DONE }
        val toRun = if (pending.isNotEmpty()) pending else targets

        batchJob?.cancel()
        val semaphore = Semaphore(state.settings.batchConcurrency.coerceIn(1, 3))

        batchJob = viewModelScope.launch {
            _uiState.update { it.copy(isBatchRunning = true) }
            try {
                val jobs = toRun.map { panel ->
                    launch {
                        semaphore.withPermit {
                            executePanelGeneration(panel.id)
                        }
                    }
                }
                jobs.joinAll()
                val ready = _uiState.value.readyPanelCount
                val total = _uiState.value.panels.size
                emitToast("Batch complete: $ready / $total panels ready")
            } catch (ce: CancellationException) {
                emitToast("Queue stopped")
                throw ce
            } finally {
                _uiState.update { it.copy(isBatchRunning = false) }
            }
        }
    }

    fun stopQueue() {
        batchJob?.cancel()
        batchJob = null
        singlePanelJobs.values.forEach { it.cancel() }
        singlePanelJobs.clear()

        _uiState.update { state ->
            state.copy(
                isBatchRunning = false,
                panels = state.panels.map { panel ->
                    if (panel.status == PanelStatus.SUBMITTING ||
                        panel.status == PanelStatus.QUEUED ||
                        panel.status == PanelStatus.PROCESSING ||
                        panel.status == PanelStatus.DOWNLOADING
                    ) {
                        panel.copy(
                            status = if (!panel.localImagePath.isNullOrBlank()) PanelStatus.DONE else PanelStatus.IDLE,
                            queuePosition = 0,
                            waitTimeSeconds = 0
                        )
                    } else panel
                }
            )
        }
        emitToast("Generation queue stopped")
    }

    fun regenerateSinglePanel(panelId: String) {
        singlePanelJobs[panelId]?.cancel()
        val job = viewModelScope.launch {
            executePanelGeneration(panelId)
        }
        singlePanelJobs[panelId] = job
        job.invokeOnCompletion { singlePanelJobs.remove(panelId) }
    }

    private suspend fun executePanelGeneration(panelId: String) {
        val snapshot = _uiState.value
        val panel = snapshot.panels.find { it.id == panelId } ?: return
        if (panel.imagePrompt.isBlank()) {
            patchPanel(panelId) {
                it.copy(status = PanelStatus.ERROR, errorMessage = "Image prompt is empty.")
            }
            return
        }

        patchPanel(panelId) {
            it.copy(
                status = PanelStatus.SUBMITTING,
                errorMessage = null,
                queuePosition = 0,
                waitTimeSeconds = 0
            )
        }

        try {
            val jobId = try {
                hordeClient.submitImageJob(
                    apiKey = snapshot.settings.hordeApiKey,
                    prompt = panel.imagePrompt,
                    negativePrompt = panel.negativePrompt,
                    aspectRatio = snapshot.selectedAspectRatio,
                    steps = snapshot.steps,
                    cfgScale = snapshot.settings.cfgScale,
                    sampler = snapshot.settings.sampler,
                    mode = snapshot.contentMode,
                    selectedModel = snapshot.selectedModel
                )
            } catch (e: Exception) {
                val msg = e.message.orEmpty().lowercase()
                val isKudosBudgetError = msg.contains("kudos") ||
                    msg.contains("heavy demand") ||
                    msg.contains("work budget") ||
                    msg.contains("576")
                val alreadySafe = snapshot.selectedAspectRatio == AspectRatioOption.SQUARE &&
                    snapshot.steps <= 20 &&
                    snapshot.settings.sampler == SamplerOption.K_EULER_A

                if (isKudosBudgetError && !alreadySafe) {
                    emitToast("Auto-adjusted Panel #${panel.number} to 512×512 • 20 steps for free kudos tier")
                    hordeClient.submitImageJob(
                        apiKey = snapshot.settings.hordeApiKey,
                        prompt = panel.imagePrompt,
                        negativePrompt = panel.negativePrompt,
                        aspectRatio = AspectRatioOption.SQUARE,
                        steps = 20,
                        cfgScale = snapshot.settings.cfgScale,
                        sampler = SamplerOption.K_EULER_A,
                        mode = snapshot.contentMode,
                        selectedModel = snapshot.selectedModel
                    )
                } else {
                    throw e
                }
            }

            patchPanel(panelId) {
                it.copy(status = PanelStatus.QUEUED, jobId = jobId)
            }

            var attempts = 0
            val maxAttempts = 120 // ~8 min max
            while (attempts < maxAttempts) {
                attempts++
                delay(4000)

                val check = hordeClient.checkImageJob(jobId)
                if (check.faulted) {
                    throw IllegalStateException("Worker faulted while rendering. Tap Retry.")
                }
                if (!check.isPossible) {
                    throw IllegalStateException("No online worker matches this model/settings. Try Auto Best Model.")
                }
                if (check.done) break

                val status = if (check.processing > 0) PanelStatus.PROCESSING else PanelStatus.QUEUED
                patchPanel(panelId) {
                    it.copy(
                        status = status,
                        queuePosition = check.queuePosition,
                        waitTimeSeconds = check.waitTime
                    )
                }
            }

            patchPanel(panelId) { it.copy(status = PanelStatus.DOWNLOADING) }
            val (imgValue, modelUsed) = hordeClient.fetchImageResult(jobId)
            val file = File(imagesDir, "panel_${panel.number}_${System.currentTimeMillis()}.png")
            hordeClient.downloadImageToFile(imgValue, file)

            patchPanel(panelId) {
                it.copy(
                    localImagePath = file.absolutePath,
                    remoteImageUrl = if (imgValue.startsWith("http")) imgValue else null,
                    modelUsed = modelUsed,
                    status = PanelStatus.DONE,
                    queuePosition = 0,
                    waitTimeSeconds = 0,
                    errorMessage = null
                )
            }
        } catch (ce: CancellationException) {
            patchPanel(panelId) {
                it.copy(
                    status = if (!it.localImagePath.isNullOrBlank()) PanelStatus.DONE else PanelStatus.IDLE,
                    queuePosition = 0,
                    waitTimeSeconds = 0
                )
            }
            throw ce
        } catch (e: Exception) {
            patchPanel(panelId) {
                it.copy(
                    status = PanelStatus.ERROR,
                    errorMessage = e.message ?: "Generation failed.",
                    queuePosition = 0,
                    waitTimeSeconds = 0
                )
            }
        }
    }

    private fun patchPanel(panelId: String, transform: (ComicPanel) -> ComicPanel) {
        _uiState.update { state ->
            state.copy(
                panels = state.panels.map { if (it.id == panelId) transform(it) else it }
            )
        }
    }

    // Reader controls
    fun setReaderLayout(layout: ComicReaderLayout) {
        _uiState.update { it.copy(readerLayout = layout) }
    }

    fun toggleOverlays() {
        _uiState.update { it.copy(showOverlays = !it.showOverlays) }
    }

    fun setNarrationStyle(style: NarrationStyle) {
        _uiState.update { it.copy(narrationStyle = style) }
    }

    // Export
    fun exportSinglePanel(panel: ComicPanel, includeOverlays: Boolean, shareAfter: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            try {
                val res = ComicExporter.exportSinglePanel(
                    context = getApplication(),
                    panel = panel,
                    includeOverlays = includeOverlays,
                    narrationStyle = _uiState.value.narrationStyle
                )
                val msg = if (res.savedToGallery) {
                    "Saved Panel #${panel.number} to Pictures/ComicStudio"
                } else {
                    "Panel #${panel.number} ready to share"
                }
                emitToast(msg)
                if (shareAfter) {
                    ComicExporter.launchShareIntent(getApplication(), res.shareUri, "Panel ${panel.number}")
                }
            } catch (e: Exception) {
                emitToast(e.message ?: "Export failed")
            } finally {
                _uiState.update { it.copy(isExporting = false) }
            }
        }
    }

    fun exportFullStrip(includeOverlays: Boolean, shareAfter: Boolean) {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            try {
                val res = ComicExporter.exportFullStrip(
                    context = getApplication(),
                    title = state.projectTitle,
                    panels = state.panels,
                    includeOverlays = includeOverlays,
                    narrationStyle = state.narrationStyle
                )
                val msg = if (res.savedToGallery) {
                    "Full comic strip saved to Pictures/ComicStudio!"
                } else {
                    "Full comic strip ready to share!"
                }
                emitToast(msg)
                if (shareAfter) {
                    ComicExporter.launchShareIntent(getApplication(), res.shareUri, state.projectTitle)
                }
            } catch (e: Exception) {
                emitToast(e.message ?: "Strip export failed")
            } finally {
                _uiState.update { it.copy(isExporting = false) }
            }
        }
    }

    // Save / Load Projects
    fun saveCurrentProject() {
        val state = _uiState.value
        viewModelScope.launch {
            val savedId = repository.saveProject(
                id = state.activeProjectId,
                title = state.projectTitle,
                storyIdea = state.storyIdea,
                characterDna = state.characterDna,
                artStyle = state.artStyle,
                language = state.dialogueLanguage,
                contentMode = state.contentMode,
                aspectRatio = state.selectedAspectRatio,
                panelCount = state.panelCount,
                panels = state.panels
            )
            _uiState.update { it.copy(activeProjectId = savedId) }
            emitToast("Saved \"${state.projectTitle.ifBlank { "Untitled Comic" }}\" locally")
        }
    }

    fun loadProject(projectId: Long) {
        viewModelScope.launch {
            stopQueue()
            val loaded = repository.loadProject(projectId)
            if (loaded == null) {
                emitToast("Project not found")
                return@launch
            }
            _uiState.update {
                it.copy(
                    activeProjectId = loaded.id,
                    projectTitle = loaded.title,
                    storyIdea = loaded.storyIdea,
                    characterDna = loaded.characterDna,
                    artStyle = loaded.artStyle,
                    dialogueLanguage = loaded.language,
                    contentMode = loaded.contentMode,
                    selectedAspectRatio = loaded.aspectRatio,
                    panelCount = loaded.panelCount,
                    panels = loaded.panels,
                    currentTab = StudioTab.PANELS
                )
            }
            emitToast("Loaded \"${loaded.title}\"")
        }
    }

    fun deleteProject(projectId: Long) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
            if (_uiState.value.activeProjectId == projectId) {
                _uiState.update { it.copy(activeProjectId = null) }
            }
            emitToast("Project deleted")
        }
    }

    // Settings
    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settingsStore.update(transform)
        }
    }

    fun checkHordeKey(keyOverride: String? = null) {
        val key = (keyOverride ?: _uiState.value.settings.hordeApiKey).trim()
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingKey = true, keyCheckError = null) }
            try {
                val info = hordeClient.fetchUserInfo(key)
                _uiState.update {
                    it.copy(
                        userInfo = info,
                        isCheckingKey = false,
                        keyCheckError = null
                    )
                }
                emitToast("Connected as ${info.username} (${info.kudos.toInt()} kudos)")
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        userInfo = null,
                        isCheckingKey = false,
                        keyCheckError = e.message ?: "Unable to verify key"
                    )
                }
            }
        }
    }

    fun clearImageCache() {
        viewModelScope.launch {
            imagesDir.listFiles()?.forEach { it.delete() }
            _uiState.update { state ->
                state.copy(
                    panels = state.panels.map {
                        it.copy(localImagePath = null, status = PanelStatus.IDLE, modelUsed = null)
                    }
                )
            }
            emitToast("Cached panel images cleared")
        }
    }

    private fun emitToast(message: String) {
        _events.tryEmit(message)
    }

    override fun onCleared() {
        scriptJob?.cancel()
        batchJob?.cancel()
        singlePanelJobs.values.forEach { it.cancel() }
        super.onCleared()
    }
}
