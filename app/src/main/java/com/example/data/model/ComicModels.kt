package com.example.data.model

import java.util.UUID

const val DEFAULT_NEGATIVE_PROMPT =
    "lowres, bad anatomy, bad hands, text, watermark, blurry, deformed"
const val ANONYMOUS_HORDE_KEY = "0000000000"
const val AUTO_BEST_MODEL_ID = "__AUTO__"

enum class ContentMode(val label: String, val badge: String, val nsfw: Boolean, val censorNsfw: Boolean) {
    SFW("Normal Mode (SFW)", "SFW", false, true),
    ADULT("Adult / Uncensored (18+)", "18+", true, false)
}

enum class ArtStyle(val label: String, val promptTags: String) {
    ANIME(
        "Anime",
        "masterpiece, best quality, anime illustration, crisp cel shading, vibrant lighting, detailed eyes, expressive composition"
    ),
    MANGA(
        "Manga (B&W)",
        "black and white manga panel, high contrast ink lineart, screentone shading, dramatic speedlines, crisp Japanese comic style"
    ),
    MANHWA(
        "Manhwa / Webtoon",
        "modern Korean manhwa webtoon art style, sleek digital painting, cinematic rim lighting, polished character design, sharp lineart"
    ),
    WESTERN_COMIC(
        "Western Comic",
        "modern Western comic book art, bold dynamic ink outlines, dramatic shadows, rich halftone coloring, heroic framing"
    ),
    SEMI_REALISTIC(
        "Semi-Realistic",
        "semi-realistic digital concept art, painterly brushstrokes, cinematic volumetric lighting, detailed textures, dramatic atmosphere"
    ),
    PHOTOREALISTIC(
        "Photorealistic",
        "cinematic film still, photorealistic photography, 35mm lens, shallow depth of field, moody natural lighting, ultra detailed"
    )
}

enum class DialogueLanguage(val label: String, val instruction: String) {
    ENGLISH("English", "Write all dialogue and narration in crisp, natural English."),
    HINDI("Hindi", "Write all dialogue and narration in natural Hindi (Devanagari script). Keep imagePrompt strictly in English."),
    HINGLISH("Hinglish", "Write all dialogue and narration in expressive Hinglish (Hindi written in Roman/Latin alphabet mixed with casual English). Keep imagePrompt strictly in English.")
}

enum class ScriptEngine(val label: String, val subtitle: String) {
    AI_HORDE("AI Horde Text", "Default • Free & uncensored using your Horde API key"),
    POLLINATIONS("Pollinations Text", "Optional • Fast free OpenAI-compatible fallback"),
    CUSTOM_OPENAI("Custom OpenAI API", "Optional • Your own Base URL, key & model (e.g. OpenRouter)")
}

enum class AspectRatioOption(val label: String, val shortLabel: String, val width: Int, val height: Int) {
    SQUARE("Square (512×512)", "1:1", 512, 512),
    PORTRAIT("Portrait / Webtoon (512×768)", "2:3", 512, 768),
    LANDSCAPE("Landscape (768×512)", "3:2", 768, 512)
}

enum class SamplerOption(val id: String, val label: String) {
    K_EULER_A("k_euler_a", "Euler a"),
    K_EULER("k_euler", "Euler"),
    K_DPM_2_A("k_dpm_2_a", "DPM 2 a"),
    K_LMS("k_lms", "LMS"),
    K_HEUN("k_heun", "Heun"),
    DDIM("DDIM", "DDIM")
}

enum class ComicReaderLayout(val label: String) {
    WEBTOON("Webtoon Strip"),
    GRID("2-Col Grid")
}

enum class NarrationStyle(val label: String) {
    YELLOW("Classic Yellow"),
    DARK("Noir Dark")
}

enum class PanelStatus {
    IDLE,
    SUBMITTING,
    QUEUED,
    PROCESSING,
    DOWNLOADING,
    DONE,
    ERROR
}

data class ComicPanel(
    val id: String = UUID.randomUUID().toString(),
    val number: Int,
    val sceneSummary: String = "",
    val imagePrompt: String = "",
    val negativePrompt: String = DEFAULT_NEGATIVE_PROMPT,
    val dialogue: String = "",
    val narration: String = "",
    val localImagePath: String? = null,
    val remoteImageUrl: String? = null,
    val status: PanelStatus = PanelStatus.IDLE,
    val queuePosition: Int = 0,
    val waitTimeSeconds: Int = 0,
    val jobId: String? = null,
    val modelUsed: String? = null,
    val errorMessage: String? = null
)

data class HordeModel(
    val name: String,
    val count: Int,
    val queued: Int,
    val eta: Int,
    val isRecommended: Boolean = false,
    val tag: String? = null
)

data class HordeUserInfo(
    val username: String,
    val kudos: Double,
    val isAnonymous: Boolean,
    val trusted: Boolean
)

data class AppSettings(
    val hordeApiKey: String = ANONYMOUS_HORDE_KEY,
    val scriptEngine: ScriptEngine = ScriptEngine.AI_HORDE,
    val customBaseUrl: String = "https://openrouter.ai/api/v1",
    val customApiKey: String = "",
    val customModel: String = "mistralai/mistral-7b-instruct",
    val defaultAspectRatio: AspectRatioOption = AspectRatioOption.PORTRAIT,
    val steps: Int = 25,
    val cfgScale: Float = 7.0f,
    val sampler: SamplerOption = SamplerOption.K_EULER_A,
    val batchConcurrency: Int = 2
)

data class SavedProjectSummary(
    val id: Long,
    val title: String,
    val panelCount: Int,
    val readyCount: Int,
    val artStyle: ArtStyle,
    val contentMode: ContentMode,
    val updatedAt: Long
)
