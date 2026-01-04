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
        // Find uncolored divisions (white)
        val uncoloredIndices = divisions.mapIndexedNotNull { index, division ->
            if (division.color == WHITE_COLOR) index else null
        }
        
        if (uncoloredIndices.isEmpty()) {
            // All divisions are colored, find a division with opposite color to replace
            val targetColor = if (color == GREEN_COLOR) PINK_COLOR else GREEN_COLOR
            val oppositeColorIndices = divisions.mapIndexedNotNull { index, division ->
                if (division.color == targetColor) index else null
            }
            
            if (oppositeColorIndices.isNotEmpty()) {
                // Replace a random division with opposite color
                val indexToReplace = oppositeColorIndices.random()
                val updated = divisions.mapIndexed { idx, division ->
                    if (idx == indexToReplace) {
                        division.copy(color = color)
                    } else {
                        division
                    }
                }
                return Pair(updated, true)
            }
            // If no opposite color found, just return as is
            return Pair(divisions, false)
        }
        
        // Color a random uncolored division
        val indexToColor = uncoloredIndices.random()
        val updated = divisions.mapIndexed { index, division ->
            if (index == indexToColor) {
                division.copy(color = color)
            } else {
                division
            }
        }
        
        return Pair(updated, true)
    }
    
    /**
     * Check if all divisions are colored
     */
    fun isPlanetFullyColored(divisions: List<SphereDivision>): Boolean {
        return divisions.all { it.color != WHITE_COLOR }
    }
    
    /**
     * Calculate the percentage of pink divisions
     */
    fun getPinkPercentage(divisions: List<SphereDivision>): Int {
        if (divisions.isEmpty()) return 0
        val pinkCount = divisions.count { it.color == PINK_COLOR }
        return ((pinkCount.toFloat() / divisions.size) * 100).toInt()
    }
}

