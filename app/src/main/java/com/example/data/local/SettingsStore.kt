package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.data.model.ANONYMOUS_HORDE_KEY
import com.example.data.model.AppSettings
import com.example.data.model.AspectRatioOption
import com.example.data.model.SamplerOption
import com.example.data.model.ScriptEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "comic_studio_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val HORDE_API_KEY = stringPreferencesKey("horde_api_key")
        val SCRIPT_ENGINE = stringPreferencesKey("script_engine")
        val CUSTOM_BASE_URL = stringPreferencesKey("custom_base_url")
        val CUSTOM_API_KEY = stringPreferencesKey("custom_api_key")
        val CUSTOM_MODEL = stringPreferencesKey("custom_model")
        val ASPECT_RATIO = stringPreferencesKey("default_aspect_ratio")
        val STEPS = intPreferencesKey("steps")
        val CFG_SCALE = floatPreferencesKey("cfg_scale")
        val SAMPLER = stringPreferencesKey("sampler")
        val CONCURRENCY = intPreferencesKey("batch_concurrency")
    }

    private val defaultKey: String = runCatching {
        BuildConfig.AI_HORDE_API_KEY.trim().ifBlank { ANONYMOUS_HORDE_KEY }
    }.getOrDefault(ANONYMOUS_HORDE_KEY)

    val settingsFlow: Flow<AppSettings> = context.studioDataStore.data.map { prefs ->
        AppSettings(
            hordeApiKey = prefs[Keys.HORDE_API_KEY]?.ifBlank { defaultKey } ?: defaultKey,
            scriptEngine = runCatching {
                ScriptEngine.valueOf(prefs[Keys.SCRIPT_ENGINE] ?: ScriptEngine.AI_HORDE.name)
            }.getOrDefault(ScriptEngine.AI_HORDE),
            customBaseUrl = prefs[Keys.CUSTOM_BASE_URL] ?: "https://openrouter.ai/api/v1",
            customApiKey = prefs[Keys.CUSTOM_API_KEY] ?: "",
            customModel = prefs[Keys.CUSTOM_MODEL] ?: "mistralai/mistral-7b-instruct",
            defaultAspectRatio = runCatching {
                AspectRatioOption.valueOf(prefs[Keys.ASPECT_RATIO] ?: AspectRatioOption.PORTRAIT.name)
            }.getOrDefault(AspectRatioOption.PORTRAIT),
            steps = (prefs[Keys.STEPS] ?: 25).coerceIn(10, 35),
            cfgScale = (prefs[Keys.CFG_SCALE] ?: 7.0f).coerceIn(1.0f, 15.0f),
            sampler = runCatching {
                SamplerOption.valueOf(prefs[Keys.SAMPLER] ?: SamplerOption.K_EULER_A.name)
            }.getOrDefault(SamplerOption.K_EULER_A),
            batchConcurrency = (prefs[Keys.CONCURRENCY] ?: 2).coerceIn(1, 3)
        )
    }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.studioDataStore.edit { prefs ->
            val current = AppSettings(
                hordeApiKey = prefs[Keys.HORDE_API_KEY]?.ifBlank { defaultKey } ?: defaultKey,
                scriptEngine = runCatching {
                    ScriptEngine.valueOf(prefs[Keys.SCRIPT_ENGINE] ?: ScriptEngine.AI_HORDE.name)
                }.getOrDefault(ScriptEngine.AI_HORDE),
                customBaseUrl = prefs[Keys.CUSTOM_BASE_URL] ?: "https://openrouter.ai/api/v1",
                customApiKey = prefs[Keys.CUSTOM_API_KEY] ?: "",
                customModel = prefs[Keys.CUSTOM_MODEL] ?: "mistralai/mistral-7b-instruct",
                defaultAspectRatio = runCatching {
                    AspectRatioOption.valueOf(prefs[Keys.ASPECT_RATIO] ?: AspectRatioOption.PORTRAIT.name)
                }.getOrDefault(AspectRatioOption.PORTRAIT),
                steps = (prefs[Keys.STEPS] ?: 25).coerceIn(10, 35),
                cfgScale = (prefs[Keys.CFG_SCALE] ?: 7.0f).coerceIn(1.0f, 15.0f),
                sampler = runCatching {
                    SamplerOption.valueOf(prefs[Keys.SAMPLER] ?: SamplerOption.K_EULER_A.name)
                }.getOrDefault(SamplerOption.K_EULER_A),
                batchConcurrency = (prefs[Keys.CONCURRENCY] ?: 2).coerceIn(1, 3)
            )
            val updated = transform(current)
            prefs[Keys.HORDE_API_KEY] = updated.hordeApiKey.trim().ifBlank { ANONYMOUS_HORDE_KEY }
            prefs[Keys.SCRIPT_ENGINE] = updated.scriptEngine.name
            prefs[Keys.CUSTOM_BASE_URL] = updated.customBaseUrl.trim()
            prefs[Keys.CUSTOM_API_KEY] = updated.customApiKey.trim()
            prefs[Keys.CUSTOM_MODEL] = updated.customModel.trim()
            prefs[Keys.ASPECT_RATIO] = updated.defaultAspectRatio.name
            prefs[Keys.STEPS] = updated.steps.coerceIn(10, 35)
            prefs[Keys.CFG_SCALE] = updated.cfgScale.coerceIn(1.0f, 15.0f)
            prefs[Keys.SAMPLER] = updated.sampler.name
            prefs[Keys.CONCURRENCY] = updated.batchConcurrency.coerceIn(1, 3)
        }
    }
}
