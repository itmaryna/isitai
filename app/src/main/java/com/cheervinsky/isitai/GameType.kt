package com.cheervinsky.isitai

enum class GameType {
    WHICH_ONE_IS_AI,      // Type 1: Current game - 2 images, pick AI
    FIND_ONE_AI,          // Type 2: 9 images (8 real, 1 AI), find AI
    FIND_ONE_REAL,        // Type 3: 9 images (8 AI, 1 real), find real
    FIND_ONE_AI_4,        // Type 4: 4 images (3 real, 1 AI), find AI
    FIND_ONE_REAL_4,      // Type 5: 4 images (3 AI, 1 real), find real
    SWIPE_GAME,           // Type 6: Swipe right for AI, left for real (images)
    VIDEO_SWIPE_GAME,     // Type 7: Swipe right for AI, left for real (videos)
    AUDIO_WHICH_ONE_IS_AI, // Type 8: 2 audio files, pick AI
    AUDIO_SWIPE_GAME      // Type 9: Swipe right for AI, left for real (audio)
}

