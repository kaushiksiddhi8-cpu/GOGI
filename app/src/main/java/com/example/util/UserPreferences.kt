package com.example.util

import android.content.Context
import android.content.SharedPreferences
import com.example.model.AiSource

object UserPreferences {
    private const val PREFS_NAME = "explainit_user_prefs"
    private const val KEY_CUSTOM_API_KEY = "custom_gemini_api_key"
    private const val KEY_SELECTED_AI_SOURCE = "selected_ai_source"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun getCustomApiKey(context: Context): String {
        return getPrefs(context).getString(KEY_CUSTOM_API_KEY, "") ?: ""
    }

    fun setCustomApiKey(context: Context, apiKey: String) {
        getPrefs(context).edit().putString(KEY_CUSTOM_API_KEY, apiKey.trim()).apply()
    }

    fun getSelectedAiSource(context: Context): AiSource {
        val id = getPrefs(context).getString(KEY_SELECTED_AI_SOURCE, AiSource.GEMINI_FLASH.id)
        return AiSource.fromId(id ?: AiSource.GEMINI_FLASH.id)
    }

    fun setSelectedAiSource(context: Context, source: AiSource) {
        getPrefs(context).edit().putString(KEY_SELECTED_AI_SOURCE, source.id).apply()
    }
}
