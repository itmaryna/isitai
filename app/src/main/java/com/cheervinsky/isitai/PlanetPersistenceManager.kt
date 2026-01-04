package com.cheervinsky.isitai

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color

object PlanetPersistenceManager {
    private const val PREFS_NAME = "planet_state_prefs"
    private const val KEY_DIVISIONS = "saved_divisions"
    
    /**
     * Save divisions to SharedPreferences
     * Format: "row:col:colorHex|row:col:colorHex|..."
     */
    fun saveDivisions(context: Context, divisions: List<SphereDivision>) {
        // Validate before saving
        if (divisions.size != 1000) {
            return // Don't save invalid state
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val serialized = divisions.joinToString(separator = "|") { division ->
            "${division.row}:${division.col}:${division.color.value.toLong().toString(16).uppercase()}"
        }
        prefs.edit().putString(KEY_DIVISIONS, serialized).apply()
    }
    
    /**
     * Load divisions from SharedPreferences
     * Returns null if no saved state exists
     */
    fun loadDivisions(context: Context): List<SphereDivision>? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val serialized = prefs.getString(KEY_DIVISIONS, null) ?: return null
        
        try {
            val loaded = serialized.split("|").mapNotNull { part ->
                val components = part.split(":")
                if (components.size == 3) {
                    val row = components[0].toIntOrNull() ?: return@mapNotNull null
                    val col = components[1].toIntOrNull() ?: return@mapNotNull null
                    val colorHex = components[2].toLongOrNull(16) ?: return@mapNotNull null
                    SphereDivision(
                        row = row,
                        col = col,
                        color = Color(colorHex)
                    )
                } else {
                    null
                }
            }
            // Validate that we loaded exactly 1000 divisions
            if (loaded.size != 1000) {
                return null
            }
            return loaded
        } catch (e: Exception) {
            // If parsing fails, return null to initialize fresh
            return null
        }
    }
    
    /**
     * Clear saved planet state (useful for testing or reset)
     */
    fun clearSavedState(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_DIVISIONS).apply()
    }
}

