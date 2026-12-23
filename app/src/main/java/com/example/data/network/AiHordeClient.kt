package com.example.data.network

import android.util.Base64
import com.example.data.model.ANONYMOUS_HORDE_KEY
import com.example.data.model.AUTO_BEST_MODEL_ID
import com.example.data.model.AspectRatioOption
import com.example.data.model.ContentMode
import com.example.data.model.HordeModel
import com.example.data.model.HordeUserInfo
import com.example.data.model.SamplerOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

data class ImageCheckResult(
    val finished: Int,
    val processing: Int,
    val waiting: Int,
    val queuePosition: Int,
    val waitTime: Int,
    val done: Boolean,
    val faulted: Boolean,
    val isPossible: Boolean
)

data class HordeTextProgress(
    val message: String,
    val queuePosition: Int = 0,
    val waitTime: Int = 0
)

class AiHordeClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val baseUrl = "https://aihorde.net/api/v2"
    private val clientAgent = "UncensoredComicStudio:1.0:android"

    private val recommendedKeywords = listOf(
        "anime", "anything", "counterfeit", "meina", "abyss", "dreamshaper",
        "rev", "pony", "illustrious", "comic", "manga", "manhwa", "flux",
        "deliberate", "realistic", "epic", "hassaku", "dark sushi", "cyber"
    )

    suspend fun fetchImageModels(): List<HordeModel> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("$baseUrl/status/models?type=image")
            .header("Client-Agent", clientAgent)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("Failed to fetch models (HTTP ${response.code})")
            }
            val array = JSONArray(body)
            val list = mutableListOf<HordeModel>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim()
                if (name.isBlank()) continue
                val count = obj.optInt("count", 0)
                val queued = obj.optInt("queued", 0)
                val eta = obj.optInt("eta", 0)
                val lower = name.lowercase()
                val recommended = recommendedKeywords.any { lower.contains(it) }
                val tag = when {
                    lower.contains("anime") || lower.contains("anything") || lower.contains("hassaku") || lower.contains("counterfeit") || lower.contains("meina") -> "ANIME"
                    lower.contains("comic") || lower.contains("manga") || lower.contains("manhwa") -> "COMIC"
                    lower.contains("pony") || lower.contains("illustrious") -> "POPULAR"
                    lower.contains("flux") -> "FLUX"
                    lower.contains("realistic") || lower.contains("cyber") || lower.contains("epic") -> "REAL"
                    else -> null
                }
                list.add(
                    HordeModel(
                        name = name,
                        count = count,
                        queued = queued,
                        eta = eta,
                        isRecommended = recommended,
                        tag = tag
                    )
                )
            }
            list.sortedWith(
                compareByDescending<HordeModel> { it.count }
                    .thenByDescending { it.isRecommended }
                    .thenBy { it.eta }
            )
        }
    }

    suspend fun fetchUserInfo(apiKey: String): HordeUserInfo = withContext(Dispatchers.IO) {
        val key = apiKey.trim().ifBlank { ANONYMOUS_HORDE_KEY }
        val request = Request.Builder()
            .url("$baseUrl/find_user")
            .header("apikey", key)
            .header("Client-Agent", clientAgent)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException(extractErrorMessage(body, "Invalid API key or Horde unreachable (HTTP ${response.code})"))
            }
            val obj = JSONObject(body)
            HordeUserInfo(
                username = obj.optString("username", "Anonymous"),
                kudos = obj.optDouble("kudos", 0.0),
                isAnonymous = key == ANONYMOUS_HORDE_KEY,
                trusted = obj.optBoolean("trusted", false)
            )
        }
    }

    suspend fun generateScriptWithAiHorde(
        apiKey: String,
        prompt: String,
        onProgress: (HordeTextProgress) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val key = apiKey.trim().ifBlank { ANONYMOUS_HORDE_KEY }
        onProgress(HordeTextProgress("Submitting script request to AI Horde..."))

        val payload = JSONObject().apply {
            put("prompt", prompt)
            put("params", JSONObject().apply {
                put("max_context_length", 4096)
                put("max_length", 2048)
                put("temperature", 0.72)
                put("top_p", 0.92)
                put("rep_pen", 1.08)
                put("n", 1)
            })
            put("trusted_workers", false)
            put("slow_workers", true)
        }

        val submitRequest = Request.Builder()
            .url("$baseUrl/generate/text/async")
            .header("Content-Type", "application/json")
            .header("apikey", key)
            .header("Client-Agent", clientAgent)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        val jobId = client.newCall(submitRequest).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException(extractErrorMessage(body, "AI Horde Text failed (HTTP ${response.code})"))
            }
            val obj = JSONObject(body)
            obj.optString("id", "").ifBlank {
                throw IOException("AI Horde did not return a text job ID")
            }
        }

        var attempts = 0
        val maxAttempts = 90 // ~6 minutes max
        while (attempts < maxAttempts) {
            attempts++
            delay(4000)

            val pollRequest = Request.Builder()
                .url("$baseUrl/generate/text/status/$jobId")
                .header("Client-Agent", clientAgent)
                .get()
                .build()

            val result = client.newCall(pollRequest).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IOException(extractErrorMessage(body, "Text polling error (HTTP ${response.code})"))
                }
                JSONObject(body)
            }

            if (result.optBoolean("faulted", false)) {
                throw IOException("AI Horde text worker faulted. Please retry.")
            }

            val done = result.optBoolean("done", false)
            if (done) {
                val gens = result.optJSONArray("generations")
                val text = gens?.optJSONObject(0)?.optString("text", "").orEmpty().trim()
                if (text.isBlank()) {
                    throw IOException("AI Horde returned an empty script. Please retry.")
                }
                return@withContext text
            }

            val queuePos = result.optInt("queue_position", 0)
            val waitTime = result.optInt("wait_time", 0)
            val processing = result.optInt("processing", 0)
            val statusMsg = when {
                processing > 0 -> "Writing comic script..."
                queuePos > 0 -> "AI Horde queue #$queuePos (~${waitTime}s)"
                else -> "Waiting for Horde text worker (~${waitTime}s)"
            }
            onProgress(HordeTextProgress(statusMsg, queuePos, waitTime))
        }

        throw IOException("AI Horde text generation timed out. Try again or switch to Pollinations in Settings.")
    }

    suspend fun generateScriptWithPollinations(prompt: String): String = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("model", "openai")
            put("messages", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "system")
                    put("content", "You are an expert comic writer. Return ONLY valid JSON arrays with no extra commentary.")
                })
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", prompt)
                })
            })
            put("temperature", 0.75)
        }

        val request = Request.Builder()
            .url("https://text.pollinations.ai/openai")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("Pollinations Text error (HTTP ${response.code})")
            }
            val obj = JSONObject(body)
            val text = obj.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content", "")
                .orEmpty()
                .trim()
            if (text.isBlank()) throw IOException("Pollinations returned an empty response.")
            text
        }
    }

    suspend fun generateScriptWithCustomOpenAi(
        baseUrlInput: String,
        apiKey: String,
        modelName: String,
        prompt: String
    ): String = withContext(Dispatchers.IO) {
        val cleanBase = baseUrlInput.trim().trimEnd('/')
        if (cleanBase.isBlank() || !cleanBase.startsWith("https://")) {
            throw IOException("Custom Base URL must start with https://")
        }
        val endpoint = if (cleanBase.endsWith("/chat/completions")) cleanBase else "$cleanBase/chat/completions"

        val payload = JSONObject().apply {
            put("model", modelName.trim().ifBlank { "mistralai/mistral-7b-instruct" })
            put("messages", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "system")
                    put("content", "You are a comic book script writer. Output ONLY a valid JSON array.")
                })
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", prompt)
                })
            })
            put("temperature", 0.75)
        }

        val builder = Request.Builder()
            .url(endpoint)
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))

        if (apiKey.isNotBlank()) {
            builder.header("Authorization", "Bearer ${apiKey.trim()}")
        }

        client.newCall(builder.build()).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException(extractErrorMessage(body, "Custom API error (HTTP ${response.code})"))
            }
            val obj = JSONObject(body)
            val text = obj.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content", "")
                .orEmpty()
                .trim()
            if (text.isBlank()) throw IOException("Custom API returned an empty response.")
            text
        }
    }

    suspend fun submitImageJob(
        apiKey: String,
        prompt: String,
        negativePrompt: String,
        aspectRatio: AspectRatioOption,
        steps: Int,
        cfgScale: Float,
        sampler: SamplerOption,
        mode: ContentMode,
        selectedModel: String
    ): String = withContext(Dispatchers.IO) {
        val key = apiKey.trim().ifBlank { ANONYMOUS_HORDE_KEY }
        val combinedPrompt = if (negativePrompt.isNotBlank()) {
            "${prompt.trim()} ### ${negativePrompt.trim()}"
        } else {
            prompt.trim()
        }

        val payload = JSONObject().apply {
            put("prompt", combinedPrompt)
            put("params", JSONObject().apply {
                put("sampler_name", sampler.id)
                put("cfg_scale", cfgScale.toDouble())
                put("width", aspectRatio.width)
                put("height", aspectRatio.height)
                put("steps", steps.coerceIn(10, 35))
                put("n", 1)
            })
            put("nsfw", mode.nsfw)
            put("censor_nsfw", mode.censorNsfw)
            put("trusted_workers", false)
            put("slow_workers", true)
            put("r2", true)
            if (selectedModel.isNotBlank() && selectedModel != AUTO_BEST_MODEL_ID) {
                put("models", JSONArray().put(selectedModel))
            }
        }

        val request = Request.Builder()
            .url("$baseUrl/generate/async")
            .header("Content-Type", "application/json")
            .header("apikey", key)
            .header("Client-Agent", clientAgent)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException(extractErrorMessage(body, "Image submit failed (HTTP ${response.code})"))
            }
            val obj = JSONObject(body)
            obj.optString("id", "").ifBlank {
                throw IOException("AI Horde returned no image job ID")
            }
        }
    }

    suspend fun checkImageJob(jobId: String): ImageCheckResult = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("$baseUrl/generate/check/$jobId")
            .header("Client-Agent", clientAgent)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException(extractErrorMessage(body, "Status check failed (HTTP ${response.code})"))
            }
            val obj = JSONObject(body)
            ImageCheckResult(
                finished = obj.optInt("finished", 0),
                processing = obj.optInt("processing", 0),
                waiting = obj.optInt("waiting", 0),
                queuePosition = obj.optInt("queue_position", 0),
                waitTime = obj.optInt("wait_time", 0),
                done = obj.optBoolean("done", false),
                faulted = obj.optBoolean("faulted", false),
                isPossible = obj.optBoolean("is_possible", true)
            )
        }
    }

    suspend fun fetchImageResult(jobId: String): Pair<String, String?> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("$baseUrl/generate/status/$jobId")
            .header("Client-Agent", clientAgent)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException(extractErrorMessage(body, "Failed to retrieve generated image (HTTP ${response.code})"))
            }
            val obj = JSONObject(body)
            val gens = obj.optJSONArray("generations")
            val first = gens?.optJSONObject(0)
                ?: throw IOException("No image returned from AI Horde worker")
            val img = first.optString("img", "")
            val model = first.optString("model", "").ifBlank { null }
            if (img.isBlank()) {
                throw IOException("Image payload was empty")
            }
            img to model
        }
    }

    suspend fun downloadImageToFile(imgValue: String, targetFile: File): File = withContext(Dispatchers.IO) {
        targetFile.parentFile?.mkdirs()
        if (imgValue.startsWith("http://") || imgValue.startsWith("https://")) {
            val request = Request.Builder().url(imgValue).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Failed to download image from R2 (HTTP ${response.code})")
                }
                val bytes = response.body?.bytes()
                    ?: throw IOException("Downloaded image was empty")
                targetFile.writeBytes(bytes)
            }
        } else {
            val base64Part = imgValue.substringAfter("base64,", imgValue)
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            targetFile.writeBytes(bytes)
        }
        targetFile
    }

    private fun extractErrorMessage(body: String, fallback: String): String {
        return runCatching {
            val obj = JSONObject(body)
            obj.optString("message", "").ifBlank { fallback }
        }.getOrDefault(fallback)
    }
}
