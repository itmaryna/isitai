package com.cheervinsky.isitai

enum class GameType {
    WHICH_ONE_IS_AI,      // Type 1: Current game - 2 images, pick AI
    FIND_ONE_AI,          // Type 2: 9 images (8 real, 1 AI), find AI
    FIND_ONE_REAL,        // Type 3: 9 images (8 AI, 1 real), find real
    SWIPE_GAME            // Type 4: Swipe right for AI, left for real
}

