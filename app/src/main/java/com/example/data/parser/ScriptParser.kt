package com.example.data.parser

import com.example.data.model.ArtStyle
import com.example.data.model.ComicPanel
import com.example.data.model.ContentMode
import com.example.data.model.DEFAULT_NEGATIVE_PROMPT
import com.example.data.model.DialogueLanguage
import org.json.JSONArray
import org.json.JSONObject

object ScriptParser {

    fun buildScriptPrompt(
        storyIdea: String,
        characterDna: String,
        artStyle: ArtStyle,
        language: DialogueLanguage,
        panelCount: Int,
        mode: ContentMode
    ): String {
        val toneLine = if (mode == ContentMode.ADULT) {
            "Mode: Uncensored Mature Graphic Novel (18+). Write dramatic, bold, unfiltered adult-oriented storytelling with intense emotion and cinematic flair matching the user's plot."
        } else {
            "Mode: Normal Mode (SFW). Keep content suitable for general comic readers with vivid action and emotional storytelling."
        }
        val dnaBlock = characterDna.trim().ifBlank { "consistent main protagonists with memorable clothing and hair" }

        return buildString {
            appendLine("You are an expert comic book writer and storyboard director.")
            appendLine(toneLine)
            appendLine("Art Style: ${artStyle.label} (${artStyle.promptTags})")
            appendLine("Dialogue Language: ${language.label}. ${language.instruction}")
            appendLine("Character DNA (repeat exact visual traits in EVERY panel's imagePrompt): $dnaBlock")
            appendLine("Story Idea: ${storyIdea.trim()}")
            appendLine()
            appendLine("Create an exact $panelCount-panel comic script with strong pacing, cliffhanger or satisfying ending.")
            appendLine("Return ONLY a valid JSON array of $panelCount objects. No markdown prose outside JSON.")
            appendLine("Each object MUST have these exact keys:")
            appendLine("""  "panelNumber": 1,""")
            appendLine("""  "sceneSummary": "Brief action description",""")
            appendLine("""  "imagePrompt": "Detailed English visual prompt including framing, lighting, pose, background, and exact Character DNA",""")
            appendLine("""  "negativePrompt": "$DEFAULT_NEGATIVE_PROMPT",""")
            appendLine("""  "dialogue": "Short punchy speech bubble text (or empty string)",""")
            appendLine("""  "narration": "Optional short caption box text (or empty string)"""")
            appendLine()
            appendLine("JSON Array:")
        }
    }

    fun parseScript(
        rawText: String,
        characterDna: String,
        artStyle: ArtStyle,
        expectedCount: Int
    ): List<ComicPanel> {
        val cleaned = rawText
            .replace("```json", "", ignoreCase = true)
            .replace("```", "")
            .trim()

        val jsonPanels = tryParseJson(cleaned, characterDna, artStyle)
        if (jsonPanels.isNotEmpty()) {
            return normalizeCount(jsonPanels, expectedCount, characterDna, artStyle)
        }

        val textPanels = tryParsePlainText(cleaned, characterDna, artStyle)
        if (textPanels.isNotEmpty()) {
            return normalizeCount(textPanels, expectedCount, characterDna, artStyle)
        }

        // Fallback: split by paragraphs if LLM returned loose prose
        val chunks = cleaned
            .split(Regex("\n{2,}"))
            .map { it.trim() }
            .filter { it.length > 15 }
            .take(expectedCount)

        if (chunks.isNotEmpty()) {
            val loose = chunks.mapIndexed { idx, chunk ->
                ComicPanel(
                    number = idx + 1,
                    sceneSummary = chunk.take(120),
                    imagePrompt = composeFinalPrompt(chunk.take(260), characterDna, artStyle),
                    negativePrompt = DEFAULT_NEGATIVE_PROMPT,
                    dialogue = "",
                    narration = chunk.take(90)
                )
            }
            return normalizeCount(loose, expectedCount, characterDna, artStyle)
        }

        return emptyList()
    }

    fun composeFinalPrompt(
        basePrompt: String,
        characterDna: String,
        artStyle: ArtStyle
    ): String {
        val parts = mutableListOf<String>()
        val cleanBase = basePrompt.trim().trimEnd(',')
        val cleanDna = characterDna.trim().trimEnd(',')

        if (cleanBase.isNotBlank()) parts.add(cleanBase)
        if (cleanDna.isNotBlank() && !cleanBase.contains(cleanDna.take(24), ignoreCase = true)) {
            parts.add(cleanDna)
        }
        val styleSnippet = artStyle.promptTags
        val styleKey = artStyle.promptTags.split(",").firstOrNull()?.trim().orEmpty()
        if (styleKey.isNotBlank() && !cleanBase.contains(styleKey, ignoreCase = true)) {
            parts.add(styleSnippet)
        }
        return parts.joinToString(", ")
    }

    private fun tryParseJson(
        cleaned: String,
        characterDna: String,
        artStyle: ArtStyle
    ): List<ComicPanel> {
        val candidates = mutableListOf<JSONArray>()

        // Case 1: whole response is JSON object with "panels"
        val objStart = cleaned.indexOf('{')
        val objEnd = cleaned.lastIndexOf('}')
        val arrStart = cleaned.indexOf('[')
        val arrEnd = cleaned.lastIndexOf(']')

        if (arrStart >= 0 && arrEnd > arrStart) {
            runCatching {
                JSONArray(cleaned.substring(arrStart, arrEnd + 1))
            }.getOrNull()?.let { candidates.add(it) }
        }
        if (candidates.isEmpty() && objStart >= 0 && objEnd > objStart) {
            runCatching {
                val obj = JSONObject(cleaned.substring(objStart, objEnd + 1))
                val arr = obj.optJSONArray("panels")
                    ?: obj.optJSONArray("script")
                    ?: obj.optJSONArray("comic")
                if (arr != null) candidates.add(arr)
            }
        }

        val array = candidates.firstOrNull() ?: return emptyList()
        val result = mutableListOf<ComicPanel>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val num = item.optInt("panelNumber", item.optInt("panel", i + 1))
            val summary = item.optString("sceneSummary", item.optString("scene", item.optString("summary", ""))).trim()
            val rawPrompt = item.optString("imagePrompt", item.optString("image_prompt", item.optString("prompt", summary))).trim()
            val negative = item.optString("negativePrompt", item.optString("negative_prompt", DEFAULT_NEGATIVE_PROMPT))
                .trim()
                .ifBlank { DEFAULT_NEGATIVE_PROMPT }
            val dialogue = item.optString("dialogue", item.optString("speech", "")).trim()
            val narration = item.optString("narration", item.optString("caption", "")).trim()

            result.add(
                ComicPanel(
                    number = if (num > 0) num else i + 1,
                    sceneSummary = summary.ifBlank { "Panel ${i + 1}" },
                    imagePrompt = composeFinalPrompt(rawPrompt.ifBlank { summary }, characterDna, artStyle),
                    negativePrompt = negative,
                    dialogue = dialogue,
                    narration = narration
                )
            )
        }
        return result.sortedBy { it.number }
    }

    private fun tryParsePlainText(
        cleaned: String,
        characterDna: String,
        artStyle: ArtStyle
    ): List<ComicPanel> {
        val headerRegex = Regex("(?im)^\\s*(?:\\*\\*|#+\\s*)?(?:panel|frame|scene)\\s*#?\\s*(\\d+)\\s*[:\\-–.)\\*]*\\s*(.*)$")
        val matches = headerRegex.findAll(cleaned).toList()
        if (matches.isEmpty()) return emptyList()

        val panels = mutableListOf<ComicPanel>()
        matches.forEachIndexed { idx, match ->
            val start = match.range.last + 1
            val end = if (idx + 1 < matches.size) matches[idx + 1].range.first else cleaned.length
            val body = cleaned.substring(start, end).trim()
            val num = match.groupValues[1].toIntOrNull() ?: (idx + 1)
            val headerTail = match.groupValues[2].replace("**", "").trim()

            val summary = extractField(body, listOf("scene summary", "scene", "action", "summary"))
                .ifBlank { headerTail }
                .ifBlank { "Panel $num action" }
            val imagePrompt = extractField(body, listOf("image prompt", "visual prompt", "prompt", "visual"))
                .ifBlank { summary }
            val negative = extractField(body, listOf("negative prompt", "negative"))
                .ifBlank { DEFAULT_NEGATIVE_PROMPT }
            val dialogue = extractField(body, listOf("dialogue", "speech bubble", "speech", "line"))
            val narration = extractField(body, listOf("narration box", "narration", "caption"))

            panels.add(
                ComicPanel(
                    number = num,
                    sceneSummary = summary,
                    imagePrompt = composeFinalPrompt(imagePrompt, characterDna, artStyle),
                    negativePrompt = negative,
                    dialogue = dialogue,
                    narration = narration
                )
            )
        }
        return panels.sortedBy { it.number }
    }

    private fun extractField(block: String, keys: List<String>): String {
        for (key in keys) {
            val regex = Regex(
                "(?im)^\\s*[-*•]?\\s*\\**$key\\**\\s*:\\s*(.+?)(?=\\n\\s*[-*•]?\\s*\\**(?:scene summary|scene|action|summary|image prompt|visual prompt|prompt|visual|negative prompt|negative|dialogue|speech bubble|speech|line|narration box|narration|caption)\\**\\s*:|\\z)",
                setOf(RegexOption.DOT_MATCHES_ALL)
            )
            val m = regex.find(block)
            if (m != null) {
                return m.groupValues[1]
                    .trim()
                    .trim('"')
                    .replace(Regex("\\s+"), " ")
            }
        }
        return ""
    }

    private fun normalizeCount(
        parsed: List<ComicPanel>,
        expectedCount: Int,
        characterDna: String,
        artStyle: ArtStyle
    ): List<ComicPanel> {
        val trimmed = parsed.take(expectedCount).mapIndexed { index, panel ->
            panel.copy(number = index + 1)
        }.toMutableList()

        while (trimmed.size < expectedCount) {
            val nextNum = trimmed.size + 1
            trimmed.add(
                ComicPanel(
                    number = nextNum,
                    sceneSummary = "Continuation scene $nextNum",
                    imagePrompt = composeFinalPrompt(
                        "dramatic continuation comic panel, dynamic camera angle, expressive lighting",
                        characterDna,
                        artStyle
                    ),
                    negativePrompt = DEFAULT_NEGATIVE_PROMPT,
                    dialogue = "",
                    narration = ""
                )
            )
        }
        return trimmed
    }

    fun createStarterTemplate(
        characterDna: String,
        artStyle: ArtStyle,
        panelCount: Int
    ): List<ComicPanel> {
        val dna = characterDna.ifBlank {
            "tall woman with silver bob hair, dark trench coat, glowing amber visor; young courier with messy black hair, teal tech jacket"
        }
        val scenes = listOf(
            Triple(
                "Rain-drenched neon skyline establishing shot",
                "wide establishing shot of a rain-soaked futuristic rooftop overlooking neon skyscrapers at midnight, glowing holographic billboards, wet reflections",
                "Midnight. District Nine." to "Stay close—the signal fades in three minutes."
            ),
            Triple(
                "Two heroes meet beneath flickering sign",
                "medium two-shot beneath a flickering neon overhang in the rain, dramatic rim light, tense expressions, water droplets in midair",
                "" to "Did you bring the encrypted drive?"
            ),
            Triple(
                "Close-up of glowing memory chip",
                "dramatic macro close-up of a gloved hand holding a glowing amber hexagonal data chip, rain streaking across reflections",
                "One chip. Ten vanished detectives." to "Locked with a biometric pulse."
            ),
            Triple(
                "Searchlight sweeps the rooftop",
                "high angle shot of sudden cyan drone searchlight slicing through dark rain mist toward two crouched silhouettes",
                "" to "Down! Recon drone overhead!"
            ),
            Triple(
                "Dynamic leap across wet alley gap",
                "dynamic low-angle action shot leaping across a narrow skyscraper alley gap, coats flaring, glowing city far below, motion blur",
                "" to "Jump on my count—NOW!"
            ),
            Triple(
                "Skidding landing inside glass atrium",
                "cinematic wide shot crashing through rain-wet mist onto a sleek dark glass skybridge inside an abandoned atrium, sparks flying",
                "Glass groaned under their boots." to "Clear. Catch your breath."
            ),
            Triple(
                "Hologram flickers to life in dark room",
                "over-the-shoulder shot as a floating amber city map hologram illuminates two focused faces in a dark concrete archive room",
                "" to "That's not a vault... it's a subway station."
            ),
            Triple(
                "Mysterious shadow stands at hallway end",
                "tense symmetrical corridor shot with backlit silhouette standing at the far end of a steel tunnel, steam rising from vents",
                "Someone was already waiting." to "Turn off the hologram. Don't move."
            ),
            Triple(
                "Dramatic standoff with raised flashlight",
                "sharp close-up split lighting amber and cyan, resolute eyes gleaming in darkness, wind tugging hair across face",
                "" to "Hand over the file, courier."
            ),
            Triple(
                "Cliffhanger final smile in elevator glow",
                "dramatic final comic panel inside closing metallic elevator doors, bright golden light slicing across two confident silhouettes",
                "To be continued in Issue #2." to "Too late. It's already broadcasting."
            )
        )

        return scenes.take(panelCount).mapIndexed { index, (summary, prompt, textPair) ->
            ComicPanel(
                number = index + 1,
                sceneSummary = summary,
                imagePrompt = composeFinalPrompt(prompt, dna, artStyle),
                negativePrompt = DEFAULT_NEGATIVE_PROMPT,
                narration = textPair.first,
                dialogue = textPair.second
            )
        }
    }
}
