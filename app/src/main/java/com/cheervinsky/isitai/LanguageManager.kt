package com.cheervinsky.isitai

import android.content.Context
import android.content.SharedPreferences
import java.util.Locale

object LanguageManager {
    private const val PREFS_NAME = "language_prefs"
    private const val KEY_LANGUAGE = "selected_language"
    
    private const val LANGUAGE_EN = "en"
    private const val LANGUAGE_UK = "uk"
    
    fun getSavedLanguage(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LANGUAGE, null) ?: getDeviceLanguage(context)
    }
    
    fun saveLanguage(context: Context, language: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LANGUAGE, language).apply()
    }
    
    fun getDeviceLanguage(context: Context): String {
        val locale = context.resources.configuration.locales[0]
        val language = locale.language
        
        // If device is Ukrainian or Russian, default to Ukrainian
        return when (language) {
            "uk", "ru" -> LANGUAGE_UK
            else -> LANGUAGE_EN
        }
    }
    
    fun updateLocale(context: Context, language: String): Context {
        val locale = when (language) {
            LANGUAGE_UK -> Locale("uk")
            else -> Locale("en")
        }
        
        val config = context.resources.configuration
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }
    
    fun getAvailableLanguages(): List<Pair<String, String>> {
        return listOf(
            LANGUAGE_EN to "English",
            LANGUAGE_UK to "Українська"
        )
    }
}

