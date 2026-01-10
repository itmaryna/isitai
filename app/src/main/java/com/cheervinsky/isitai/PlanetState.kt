package com.cheervinsky.isitai

import androidx.compose.ui.graphics.Color

object PlanetState {
    val GREEN_COLOR = Color(0xFF2DE7A7)
    val PINK_COLOR = Color(0xFFFFA9F3)
    val WHITE_COLOR = Color.White

    /**
     * Initialize planet with 1/4 green and 1/4 pink
     */
    fun initializePlanet(divisions: List<SphereDivision>): List<SphereDivision> {
        val totalDivisions = divisions.size
        val quarter = totalDivisions / 4

        // Get all indices and shuffle
        val indices = divisions.indices.shuffled()

        // Color 1/4 with green
        val greenIndices = indices.take(quarter).toSet()
        // Color next 1/4 with pink
        val pinkIndices = indices.drop(quarter).take(quarter).toSet()

        return divisions.mapIndexed { index, division ->
            when {
                greenIndices.contains(index) -> division.copy(color = GREEN_COLOR)
                pinkIndices.contains(index) -> division.copy(color = PINK_COLOR)
                else -> division.copy(color = WHITE_COLOR)
            }
        }
    }

    /**
     * Color one uncolored division with the specified color
     * Returns updated divisions and whether a division was colored
     */
    fun colorOneDivision(
        divisions: List<SphereDivision>,
        color: Color
    ): Pair<List<SphereDivision>, Boolean> {
        val (updated, count) = colorMultipleDivisions(divisions, color, count = 1)
        return Pair(updated, count > 0)
    }
    
    /**
     * Color multiple uncolored divisions with the specified color
     * Returns updated divisions and the number of divisions that were colored
     */
    fun colorMultipleDivisions(
        divisions: List<SphereDivision>,
        color: Color,
        count: Int
    ): Pair<List<SphereDivision>, Int> {
        // Find uncolored divisions (white) - compare by value
        val uncoloredIndices = divisions.mapIndexedNotNull { index, division ->
            if (division.color.value == WHITE_COLOR.value) index else null
        }.shuffled()

        var updated = divisions
        var coloredCount = 0

        if (uncoloredIndices.isEmpty()) {
            // All divisions are colored, find divisions with opposite color to replace
            val targetColor = if (color.value == GREEN_COLOR.value) PINK_COLOR else GREEN_COLOR
            val oppositeColorIndices = divisions.mapIndexedNotNull { index, division ->
                if (division.color.value == targetColor.value) index else null
            }.shuffled()

            if (oppositeColorIndices.isNotEmpty()) {
                // Replace up to 'count' divisions with opposite color
                val indicesToReplace = oppositeColorIndices.take(count)
                updated = divisions.mapIndexed { idx, division ->
                    if (indicesToReplace.contains(idx)) {
                        coloredCount++
                        division.copy(color = color)
                    } else {
                        division
                    }
                }
                return Pair(updated, coloredCount)
            }
            // If no opposite color found, just return as is
            return Pair(divisions, 0)
        }

        // Color up to 'count' random uncolored divisions
        val indicesToColor = uncoloredIndices.take(count)
        updated = divisions.mapIndexed { index, division ->
            if (indicesToColor.contains(index)) {
                coloredCount++
                division.copy(color = color)
            } else {
                division
            }
        }

        return Pair(updated, coloredCount)
    }

    /**
     * Check if all divisions are colored
     */
    fun isPlanetFullyColored(divisions: List<SphereDivision>): Boolean {
        return divisions.all { it.color.value != WHITE_COLOR.value }
    }

    /**
     * Calculate the percentage of pink divisions
     */
    fun getPinkPercentage(divisions: List<SphereDivision>): Int {
        if (divisions.isEmpty()) return 0
        val pinkCount = divisions.count { it.color.value == PINK_COLOR.value }
        return ((pinkCount.toFloat() / divisions.size) * 100).toInt()
    }
    
    /**
     * Calculate the percentage of green divisions
     */
    fun getGreenPercentage(divisions: List<SphereDivision>): Int {
        if (divisions.isEmpty()) return 0
        val greenCount = divisions.count { it.color.value == GREEN_COLOR.value }
        return ((greenCount.toFloat() / divisions.size) * 100).toInt()
    }
}
