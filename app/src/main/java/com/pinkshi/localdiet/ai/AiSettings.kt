package com.pinkshi.localdiet.ai

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

data class AiSettings(
    val baseUrl: String,
    val apiKey: String,
    val model: String
)

class AiSettingsStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences = runCatching {
        EncryptedSharedPreferences.create(
            appContext,
            "pink_diet_ai_settings",
            MasterKey.Builder(appContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build(),
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }.getOrElse {
        appContext.getSharedPreferences("pink_diet_ai_settings_plain", Context.MODE_PRIVATE)
    }

    fun load(): AiSettings = AiSettings(
        baseUrl = prefs.getString(KEY_BASE_URL, "https://api.openai.com/v1").orEmpty(),
        apiKey = prefs.getString(KEY_API_KEY, "").orEmpty(),
        model = prefs.getString(KEY_MODEL, "gpt-4o-mini").orEmpty()
    )

    fun save(settings: AiSettings) {
        prefs.edit()
            .putString(KEY_BASE_URL, settings.baseUrl.trim())
            .putString(KEY_API_KEY, settings.apiKey.trim())
            .putString(KEY_MODEL, settings.model.trim())
            .apply()
    }

    private companion object {
        const val KEY_BASE_URL = "base_url"
        const val KEY_API_KEY = "api_key"
        const val KEY_MODEL = "model"
    }
}
