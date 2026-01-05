package com.cheervinsky.isitai

import android.content.Context
import androidx.compose.ui.graphics.Color

object PlanetPersistenceManager {
    private const val PREFS_NAME = "planet_state_prefs"
    private const val KEY_DIVISIONS = "saved_divisions"

    /**
     * Save divisions to SharedPreferences
     * Format: "row:col:colorHex|row:col:colorHex|..."
     *
     * IMPORTANT:
     * Compose Color stores packed ARGB as ULong.
     * Persist/restore as ULong to avoid sign/bit loss.
     */
    fun saveDivisions(context: Context, divisions: List<SphereDivision>) {
        if (divisions.size != 1000) return

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val serialized = divisions.joinToString(separator = "|") { division ->
            // Store ULong as 16-char hex (no 0x), stable round-trip
            val colorHex = division.color.value
                .toString(16)
                .uppercase()
                .padStart(16, '0')

            "${division.row}:${division.col}:$colorHex"
        }

        // commit() = synchronous write
        val success = prefs.edit().putString(KEY_DIVISIONS, serialized).commit()
        if (!success) {
            prefs.edit().putString(KEY_DIVISIONS, serialized).commit()
        }
    }

    /**
     * Load divisions from SharedPreferences
     * Returns null if no saved state exists or parsing fails.
     *
     * Backward compatible:
     * Older builds may have stored signed Long hex; we support that too.
     */
    fun loadDivisions(context: Context): List<SphereDivision>? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val serialized = prefs.getString(KEY_DIVISIONS, null) ?: return null
        if (serialized.isBlank()) return null

        return try {
            val parts = serialized.split("|")
            if (parts.isEmpty()) return null

            val loaded = parts.mapNotNull { part ->
                if (part.isBlank()) return@mapNotNull null
                val components = part.split(":")
                if (components.size != 3) return@mapNotNull null

                val row = components[0].toIntOrNull() ?: return@mapNotNull null
                val col = components[1].toIntOrNull() ?: return@mapNotNull null

                val raw = components[2].trim()

                val colorULong: ULong? =
                    if (raw.startsWith("-")) {
                        // legacy signed Long hex (can be negative)
                        raw.toLongOrNull(16)?.toULong()
                    } else {
                        raw.toULongOrNull(16)
                    }

                val packed = colorULong ?: return@mapNotNull null

                SphereDivision(
                    row = row,
                    col = col,
                    color = Color(packed)
                )
            }

            if (loaded.size != 1000) null else loaded
        } catch (_: Exception) {
            null
        }
    }

    fun clearSavedState(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_DIVISIONS).apply()
    }
}
