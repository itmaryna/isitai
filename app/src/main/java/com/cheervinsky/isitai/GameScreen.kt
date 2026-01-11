package com.cheervinsky.isitai

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.cheervinsky.isitai.R
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import android.content.Context
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import android.view.ViewGroup
import okhttp3.OkHttpClient
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import java.security.SecureRandom
import kotlin.math.abs
import kotlin.math.roundToInt
import android.media.MediaPlayer
import android.net.Uri
import android.os.Handler
import android.os.Looper

data class ImagePair(
    val aiImageUrl: String,
    val realImageUrl: String,
    val name: String
)

// Helper function to check if an image URL is AI (starts with "ai_")
// Checks both the filename and the full URL path
fun isAiImage(imageUrl: String): Boolean {
    // Remove query parameters if any
    val urlWithoutParams = imageUrl.substringBefore("?")
    // Get filename (after last "/")
    val fileName = urlWithoutParams.substringAfterLast("/")
    // Check if filename starts with "ai_" or if "ai_" appears in the URL path
    return fileName.startsWith("ai_", ignoreCase = true) ||
            urlWithoutParams.contains("/ai_", ignoreCase = true)
}

// Helper function to check if an image URL is Real (starts with "real_")
// Checks both the filename and the full URL path
fun isRealImage(imageUrl: String): Boolean {
    // Remove query parameters if any
    val urlWithoutParams = imageUrl.substringBefore("?")
    // Get filename (after last "/")
    val fileName = urlWithoutParams.substringAfterLast("/")
    // Check if filename starts with "real_" or if "real_" appears in the URL path
    return fileName.startsWith("real_", ignoreCase = true) ||
            urlWithoutParams.contains("/real_", ignoreCase = true)
}

// Helper function to check if a video URL is AI (starts with "ai_")
fun isAiVideo(videoUrl: String): Boolean {
    val urlWithoutParams = videoUrl.substringBefore("?")
    val fileName = urlWithoutParams.substringAfterLast("/")
    return fileName.startsWith("ai_", ignoreCase = true) ||
            urlWithoutParams.contains("/ai_", ignoreCase = true)
}

// Helper function to check if a video URL is Real (starts with "real_")
fun isRealVideo(videoUrl: String): Boolean {
    val urlWithoutParams = videoUrl.substringBefore("?")
    val fileName = urlWithoutParams.substringAfterLast("/")
    return fileName.startsWith("real_", ignoreCase = true) ||
            urlWithoutParams.contains("/real_", ignoreCase = true)
}

// Helper function to check if an audio URL is AI (starts with "ai_")
fun isAiAudio(audioUrl: String): Boolean {
    val urlWithoutParams = audioUrl.substringBefore("?")
    val fileName = urlWithoutParams.substringAfterLast("/")
    return fileName.startsWith("ai_", ignoreCase = true) ||
            urlWithoutParams.contains("/ai_", ignoreCase = true)
}

// Helper function to check if an audio URL is Real (starts with "real_")
fun isRealAudio(audioUrl: String): Boolean {
    val urlWithoutParams = audioUrl.substringBefore("?")
    val fileName = urlWithoutParams.substringAfterLast("/")
    return fileName.startsWith("real_", ignoreCase = true) ||
            urlWithoutParams.contains("/real_", ignoreCase = true)
}

@Composable
fun GameScreen(
    onBack: () -> Unit,
    onAnswerResult: (Boolean) -> Unit = {},
    planetPinkPercentage: Int = 0, // Percentage of planet conquered by AI Unicorn
    planetGreenPercentage: Int = 0, // Percentage of planet conquered by winners
    isMusicEnabled: Boolean = true,
    onMusicToggle: () -> Unit = {},
    isSoundEffectsEnabled: Boolean = true,
    onSoundEffectsToggle: () -> Unit = {},
    onPauseMusic: () -> Unit = {},
    onResumeMusic: (wasMusicEnabled: Boolean) -> Unit = {}
) {
    var imagePairs by remember { mutableStateOf<List<ImagePair>>(emptyList()) }
    var videoPairs by remember { mutableStateOf<List<ImagePair>>(emptyList()) }
    var audioPairs by remember { mutableStateOf<List<ImagePair>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var currentGameTypeIndex by remember { mutableStateOf(0) } // Track current game type index for cycling
    var availableGameTypes by remember { mutableStateOf<List<GameType>>(GameType.values().toList()) } // List of available game types (start with all)
    var currentGameType by remember { mutableStateOf<GameType>(GameType.WHICH_ONE_IS_AI) } // Start with first game type
    var showQuickToast by remember { mutableStateOf(false) }
    var quickToastMessage by remember { mutableStateOf("") }
    var isQuickToastCorrect by remember { mutableStateOf(false) }
    var showFinalResultDialog by remember { mutableStateOf(false) }
    var finalScore by remember { mutableStateOf(0) }
    var isCorrect by remember { mutableStateOf(false) }
    var isSwipeGame by remember { mutableStateOf(false) }
    var swipeImageIsAi by remember { mutableStateOf(false) }
    var currentGameTypeForToast by remember { mutableStateOf<GameType?>(null) }
    var questionIndex by remember { mutableStateOf(0) } // Track current question
    var progressResults by remember { mutableStateOf<List<Boolean?>>(listOf(null, null, null, null, null)) } // Track results
    var gameResetKey by remember { mutableStateOf(0) } // Key to force image regeneration only on game reset
    var showRoundStartDialog by remember { mutableStateOf(false) } // Show round start popup
    var hasShownInitialDialog by remember { mutableStateOf(false) } // Track if we've shown dialog for initial game type
    
    // Calculate number of progress boxes based on game type
    val progressBoxCount = remember(currentGameType) {
        when (currentGameType) {
            GameType.FIND_ONE_AI_4, GameType.FIND_ONE_REAL_4 -> 4
            else -> 5
        }
    }
    
    // Update currentGameType when availableGameTypes or index changes
    LaunchedEffect(availableGameTypes, currentGameTypeIndex) {
        if (availableGameTypes.isNotEmpty() && currentGameTypeIndex < availableGameTypes.size) {
            currentGameType = availableGameTypes[currentGameTypeIndex]
        }
    }
    
    // Reset progressResults when game type changes
    LaunchedEffect(currentGameType) {
        questionIndex = 0
        val count = when (currentGameType) {
            GameType.FIND_ONE_AI_4, GameType.FIND_ONE_REAL_4 -> 4
            else -> 5
        }
        progressResults = List(count) { null }
    }
    
    // Update available game types whenever videoPairs changes
    LaunchedEffect(videoPairs) {
        // Build list of available game types (exclude VIDEO_SWIPE_GAME if no videos)
        val gameTypes = if (videoPairs.isEmpty()) {
            GameType.values().filter { it != GameType.VIDEO_SWIPE_GAME }
        } else {
            GameType.values().toList()
        }
        availableGameTypes = gameTypes
        
        // Ensure current index is valid
        if (currentGameTypeIndex >= gameTypes.size) {
            currentGameTypeIndex = 0
        }
        if (gameTypes.isNotEmpty()) {
            currentGameType = gameTypes[currentGameTypeIndex]
        }
        android.util.Log.d("GameScreen", "Updated available game types: ${gameTypes.size} types, videos: ${videoPairs.size}, current: ${currentGameType}")
    }

    // Reset progress and fetch art list when screen opens
    LaunchedEffect(Unit) {
        // Reset progress
        questionIndex = 0
        progressResults = listOf(null, null, null, null, null)
        currentGameTypeIndex = 0

        // Fetch art list, video list, and audio list separately
        val artResult = ArtRepository.fetchArtList()
        val videoResult = ArtRepository.fetchVideoList()
        val audioResult = ArtRepository.fetchAudioList()
        
        artResult.onSuccess { artList ->
            val pairs = ArtRepository.convertToImagePairs(artList)
            imagePairs = pairs
            android.util.Log.d("GameScreen", "Loaded ${pairs.size} image pairs")
        }.onFailure { error ->
            android.util.Log.e("GameScreen", "Failed to fetch art list: ${error.message}", error)
        }
        
        videoResult.onSuccess { videoList ->
            val videos = ArtRepository.convertToVideoPairs(videoList)
            videoPairs = videos
            android.util.Log.d("GameScreen", "Loaded ${videos.size} video pairs")
        }.onFailure { error ->
            android.util.Log.e("GameScreen", "Failed to fetch video list: ${error.message}", error)
            // Set empty list if fetch fails
            videoPairs = emptyList()
        }
        
        audioResult.onSuccess { audioList ->
            val audios = ArtRepository.convertToAudioPairs(audioList)
            audioPairs = audios
            android.util.Log.d("GameScreen", "Loaded ${audios.size} audio pairs")
        }.onFailure { error ->
            android.util.Log.e("GameScreen", "Failed to fetch audio list: ${error.message}", error)
            // Set empty list if fetch fails
            audioPairs = emptyList()
        }
        
        // Mark loading as complete after all fetches (success or failure)
        isLoading = false
    }

    // Check if we have content for the current game type
    val hasContent = when (currentGameType) {
        GameType.VIDEO_SWIPE_GAME -> videoPairs.isNotEmpty()
        GameType.AUDIO_WHICH_ONE_IS_AI, GameType.AUDIO_SWIPE_GAME -> audioPairs.isNotEmpty()
        else -> imagePairs.isNotEmpty()
    }
    
    // Show round start dialog when game type changes or round resets
    var lastDialogGameType by remember { mutableStateOf<GameType?>(null) }
    var lastDialogResetKey by remember { mutableStateOf(-1) }
    
    LaunchedEffect(currentGameType, gameResetKey, hasContent, isLoading) {
        // Only show dialog when content is loaded and not loading
        if (!isLoading && hasContent) {
            // Show dialog when game type changes or when round resets (gameResetKey changes)
            val gameTypeChanged = lastDialogGameType != currentGameType
            val resetKeyChanged = lastDialogResetKey != gameResetKey
            
            if (gameTypeChanged || resetKeyChanged) {
                showRoundStartDialog = true
                lastDialogGameType = currentGameType
                lastDialogResetKey = gameResetKey
            }
        }
    }
    
    if (isLoading || !hasContent) {
        // Show loading or empty state
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF000000),
                            Color(0xFF463775)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isLoading) stringResource(R.string.loading) else stringResource(R.string.no_images_available),
                color = Color.White,
                fontSize = 18.sp
            )
        }
        return
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val currentLanguage = remember { LanguageManager.getSavedLanguage(context) }

    // Always use Roboto Slab for body text in both languages
    val robotoSlabFont = FontFamily(
        Font(R.font.roboto_slab, FontWeight.Normal)
    )

    // Use DelaGothicOne for Ukrainian titles, Ultra for English titles
    val ultraFont = if (currentLanguage == "uk") {
        FontFamily(
            Font(R.font.dela_gothic_one_regular, FontWeight.Normal)
        )
    } else {
        FontFamily(
            Font(R.font.ultra_regular, FontWeight.Normal)
        )
    }

    // Get string resources for toast messages
    val thatsRightText = stringResource(R.string.thats_right)
    val thatsWrongText = stringResource(R.string.thats_wrong)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF000000),
                        Color(0xFF463775)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Top AdMob banner - centered, positioned below status bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 4.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                AdMobBanner(
                    adUnitId = "ca-app-pub-9720598880619526/9033370494", // Top banner unit ID
                    modifier = Modifier
                        .width(320.dp)
                        .height(50.dp)
                )
            }
            
            // Header with title and X button (close button) - minimal padding, right under ad banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                // Title on the left/center
                val titleText = when (currentGameType) {
                    GameType.WHICH_ONE_IS_AI -> stringResource(R.string.which_one_is_ai)
                    GameType.FIND_ONE_AI -> stringResource(R.string.find_1_ai)
                    GameType.FIND_ONE_REAL -> stringResource(R.string.find_1_real)
                    GameType.FIND_ONE_AI_4 -> stringResource(R.string.find_1_ai)
                    GameType.FIND_ONE_REAL_4 -> stringResource(R.string.find_1_real)
                    GameType.SWIPE_GAME -> stringResource(R.string.swipe_right_if_ai)
                    GameType.VIDEO_SWIPE_GAME -> stringResource(R.string.swipe_right_if_ai)
                    GameType.AUDIO_WHICH_ONE_IS_AI -> stringResource(R.string.listen_and_select_ai)
                    GameType.AUDIO_SWIPE_GAME -> stringResource(R.string.listen_and_swipe)
                }
                
                Text(
                    text = titleText,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = robotoSlabFont,
                    textAlign = TextAlign.Start,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(end = 120.dp) // Add padding to avoid overlap with buttons
                        .fillMaxWidth(0.6f) // Limit width to prevent overflow
                )
                
                // Music and sound buttons, then X button on the right
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterEnd),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Sound effects button
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clickable(onClick = {
                                playSoundEffect(context, R.raw.keyboard_click_327728)
                                onSoundEffectsToggle()
                            }),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isSoundEffectsEnabled) "🔔" else "🔕",
                            fontSize = 20.sp
                        )
                    }
                    
                    // Music button
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clickable(onClick = {
                                playSoundEffect(context, R.raw.keyboard_click_327728)
                                onMusicToggle()
                            }),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isMusicEnabled) "🔊" else "🔇",
                            fontSize = 20.sp
                        )
                    }
                    
                    // X button
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(onClick = {
                                playSoundEffect(context, R.raw.keyboard_click_327728)
                                onBack()
                            }),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            // Render game based on current game type
            Box(modifier = Modifier.weight(1f)) {
                when (currentGameType) {
                    GameType.WHICH_ONE_IS_AI -> {
                        WhichOneIsAiGame(
                            imagePairs = imagePairs,
                            onAnswer = { correct ->
                                isCorrect = correct
                                isQuickToastCorrect = correct
                                showQuickToast = true
                                quickToastMessage = if (correct) thatsRightText else thatsWrongText
                            },
                            robotoSlabFont = robotoSlabFont,
                            questionIndex = questionIndex,
                            ultraFont = ultraFont
                        )
                    }
                    GameType.FIND_ONE_AI -> {
                        FindOneAiGame(
                            imagePairs = imagePairs,
                            onAnswer = { correct ->
                                isCorrect = correct
                                isQuickToastCorrect = correct
                                showQuickToast = true
                                quickToastMessage = if (correct) thatsRightText else thatsWrongText
                            },
                            robotoSlabFont = robotoSlabFont,
                            resetKey = gameResetKey,
                            gridSize = 3,
                            ultraFont = ultraFont
                        )
                    }
                    GameType.FIND_ONE_REAL -> {
                        FindOneRealGame(
                            imagePairs = imagePairs,
                            onAnswer = { correct ->
                                isCorrect = correct
                                isQuickToastCorrect = correct
                                showQuickToast = true
                                quickToastMessage = if (correct) thatsRightText else thatsWrongText
                            },
                            robotoSlabFont = robotoSlabFont,
                            resetKey = gameResetKey,
                            gridSize = 3,
                            ultraFont = ultraFont
                        )
                    }
                    GameType.FIND_ONE_AI_4 -> {
                        FindOneAiGame(
                            imagePairs = imagePairs,
                            onAnswer = { correct ->
                                isCorrect = correct
                                isQuickToastCorrect = correct
                                showQuickToast = true
                                quickToastMessage = if (correct) thatsRightText else thatsWrongText
                            },
                            robotoSlabFont = robotoSlabFont,
                            resetKey = gameResetKey,
                            gridSize = 2,
                            ultraFont = ultraFont
                        )
                    }
                    GameType.FIND_ONE_REAL_4 -> {
                        FindOneRealGame(
                            imagePairs = imagePairs,
                            onAnswer = { correct ->
                                isCorrect = correct
                                isQuickToastCorrect = correct
                                showQuickToast = true
                                quickToastMessage = if (correct) thatsRightText else thatsWrongText
                            },
                            robotoSlabFont = robotoSlabFont,
                            resetKey = gameResetKey,
                            gridSize = 2,
                            ultraFont = ultraFont
                        )
                    }
                    GameType.SWIPE_GAME -> {
                        SwipeGame(
                            imagePairs = imagePairs,
                            onAnswer = { correct, imageIsAi ->
                                isCorrect = correct
                                isQuickToastCorrect = correct
                                showQuickToast = true
                                quickToastMessage = if (correct) thatsRightText else thatsWrongText
                            },
                            robotoSlabFont = robotoSlabFont,
                            ultraFont = ultraFont,
                            resetKey = gameResetKey
                        )
                    }
                    GameType.VIDEO_SWIPE_GAME -> {
                        VideoSwipeGame(
                            videoPairs = videoPairs,
                            onAnswer = { correct, videoIsAi ->
                                isCorrect = correct
                                isQuickToastCorrect = correct
                                showQuickToast = true
                                quickToastMessage = if (correct) thatsRightText else thatsWrongText
                            },
                            robotoSlabFont = robotoSlabFont,
                            resetKey = gameResetKey
                        )
                    }
                    GameType.AUDIO_WHICH_ONE_IS_AI -> {
                        AudioWhichOneIsAiGame(
                            audioPairs = audioPairs,
                            onAnswer = { correct ->
                                isCorrect = correct
                                isQuickToastCorrect = correct
                                showQuickToast = true
                                quickToastMessage = if (correct) thatsRightText else thatsWrongText
                            },
                            robotoSlabFont = robotoSlabFont,
                            questionIndex = questionIndex,
                            isMusicEnabled = isMusicEnabled,
                            onPauseMusic = onPauseMusic,
                            onResumeMusic = onResumeMusic
                        )
                    }
                    GameType.AUDIO_SWIPE_GAME -> {
                        AudioSwipeGame(
                            audioPairs = audioPairs,
                            onAnswer = { correct, audioIsAi ->
                                isCorrect = correct
                                isQuickToastCorrect = correct
                                showQuickToast = true
                                quickToastMessage = if (correct) thatsRightText else thatsWrongText
                            },
                            robotoSlabFont = robotoSlabFont,
                            resetKey = gameResetKey,
                            isMusicEnabled = isMusicEnabled,
                            onPauseMusic = onPauseMusic,
                            onResumeMusic = onResumeMusic
                        )
                    }
                }
            }

            // Progress indicator - 4 boxes for 4-image games, 5 for others
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                ProgressIndicator(
                    results = progressResults,
                    count = progressBoxCount
                )
            }
            
            // Progress bar - shows overall planet progress with colors (below checkboxes)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GameProgressBar(
                    planetPinkPercentage = planetPinkPercentage,
                    planetGreenPercentage = planetGreenPercentage
                )
                
                // Text showing percentage conquered by AI Unicorn
                val robotoSlabFont = FontFamily(
                    Font(R.font.roboto_slab, FontWeight.Normal)
                )
                Text(
                    text = stringResource(R.string.percent_conquered, planetPinkPercentage),
                    fontFamily = robotoSlabFont,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }

            // AdMob banner at the bottom - above navigation bar
            AdMobBanner(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.navigationBars)
            )
        }

        // Quick toast for individual answers
        if (showQuickToast) {
            // Play success or wrong sound based on result
            LaunchedEffect(showQuickToast, isQuickToastCorrect) {
                if (isQuickToastCorrect) {
                    playSoundEffect(context, R.raw.short_success_sound_glockenspiel_treasure_video_game_6346)
                } else {
                    playSoundEffect(context, R.raw.wrong_100536)
                }
            }
            
            LaunchedEffect(showQuickToast) {
                kotlinx.coroutines.delay(500) // Show for 500ms then dismiss
                showQuickToast = false

                // Process the answer after quick toast is dismissed
                // For grid games (Find 1 AI, Find 1 Real, Find 1 AI 4, Find 1 Real 4): special logic
                val isGridGame = currentGameType == GameType.FIND_ONE_AI ||
                        currentGameType == GameType.FIND_ONE_REAL ||
                        currentGameType == GameType.FIND_ONE_AI_4 ||
                        currentGameType == GameType.FIND_ONE_REAL_4

                if (isGridGame) {
                    if (isCorrect) {
                        // Correct answer: mark current checkbox as good, update planet
                        val updatedResults = progressResults.toMutableList()
                        updatedResults[questionIndex] = true
                        progressResults = updatedResults
                        onAnswerResult(true)

                        // Always show final result popup when correct answer is found (before resetting game)
                        val score = progressResults.count { it == true }
                        finalScore = score
                        showFinalResultDialog = true
                    } else {
                        // Wrong answer: mark current checkbox as failed, update planet, move to next checkbox, keep same images
                        val updatedResults = progressResults.toMutableList()
                        updatedResults[questionIndex] = false
                        progressResults = updatedResults
                        onAnswerResult(false)

                        // Move to next checkbox
                        val maxIndex = progressBoxCount - 1
                        if (questionIndex < maxIndex) {
                            questionIndex++
                        } else {
                            // All checkboxes are filled, show final result
                            val score = progressResults.count { it == true }
                            finalScore = score
                            showFinalResultDialog = true
                        }
                        // Stay on same images - don't regenerate
                    }
                } else {
                    // For other games (2-image, swipe): normal progression
                    val updatedResults = progressResults.toMutableList()
                    updatedResults[questionIndex] = isCorrect
                    progressResults = updatedResults
                    onAnswerResult(isCorrect)

                    // Move to next question or show final result
                    val maxIndex = progressBoxCount - 1
                    if (questionIndex < maxIndex) {
                        questionIndex++
                    } else {
                        // All questions completed, show final result
                        val score = progressResults.count { it == true }
                        finalScore = score
                        showFinalResultDialog = true
                    }
                }
            }

            QuickToast(message = quickToastMessage, isCorrect = isQuickToastCorrect)
        }

        // Round start dialog
        if (showRoundStartDialog) {
            RoundStartDialog(
                gameType = currentGameType,
                onStart = {
                    showRoundStartDialog = false
                }
            )
        }

        // Final result dialog
        if (showFinalResultDialog) {
            FinalResultDialog(
                score = finalScore,
                total = progressBoxCount,
                onDismiss = {
                    // Increment continue count and check if we should show interstitial ad
                    val shouldShowAd = InterstitialAdManager.incrementContinueCount(context)
                    
                    if (shouldShowAd) {
                        // Show interstitial ad, then proceed with game reset
                        InterstitialAdManager.showInterstitialAd(context) {
                            // This callback is called when ad is dismissed
                            showFinalResultDialog = false
                            // Reset and move to next game type in sequence
                            questionIndex = 0
                            
                            // Cycle to next game type
                            if (availableGameTypes.isNotEmpty()) {
                                currentGameTypeIndex = (currentGameTypeIndex + 1) % availableGameTypes.size
                                currentGameType = availableGameTypes[currentGameTypeIndex]
                                android.util.Log.d("GameScreen", "Moving to next game type: ${currentGameType} (index: $currentGameTypeIndex)")
                            }
                            
                            // progressResults will be reset by LaunchedEffect(currentGameType)
                            gameResetKey++ // Force image regeneration
                        }
                    } else {
                        // No ad to show, proceed directly
                        showFinalResultDialog = false
                        // Reset and move to next game type in sequence
                        questionIndex = 0
                        
                        // Cycle to next game type
                        if (availableGameTypes.isNotEmpty()) {
                            currentGameTypeIndex = (currentGameTypeIndex + 1) % availableGameTypes.size
                            currentGameType = availableGameTypes[currentGameTypeIndex]
                            android.util.Log.d("GameScreen", "Moving to next game type: ${currentGameType} (index: $currentGameTypeIndex)")
                        }
                        
                        // progressResults will be reset by LaunchedEffect(currentGameType)
                        gameResetKey++ // Force image regeneration
                    }
                }
            )
        }
    }
}

@Composable
fun GameImage(
    imageUrl: String,
    isAi: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    roundedCorners: Boolean = true
) {
    val coroutineScope = rememberCoroutineScope()
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 1.1f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "image_scale"
    )
    val context = LocalContext.current
    val imageLoader = (context as? MainActivity)?.imageLoader
    
    Box(
        modifier = modifier
            .scale(scale)
            .then(if (roundedCorners) Modifier.clip(RoundedCornerShape(16.dp)) else Modifier)
            .background(Color.Black) // Black background for free space
            .clickable(
                onClick = {
                    isPressed = true
                    // Play click sound
                    playSoundEffect(context, R.raw.keyboard_click_327728)
                    onClick()
                    // Reset after animation
                    coroutineScope.launch {
                        delay(200)
                        isPressed = false
                    }
                }
            )
    ) {
        AsyncImage(
            model = imageUrl,
            contentDescription = if (isAi) "AI Image" else "Real Image",
            contentScale = ContentScale.Crop, // Crop to fill the space
            modifier = Modifier.fillMaxSize(),
            imageLoader = imageLoader ?: coil.ImageLoader(context), // Use custom ImageLoader if available, otherwise default
            onError = { error ->
                android.util.Log.e("GameImage", "Failed to load image: $imageUrl", error.result.throwable)
            },
            onSuccess = {
                android.util.Log.d("GameImage", "Successfully loaded image: $imageUrl")
            }
        )
    }
}

@Composable
fun GameHeader(
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // X button on the right
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(48.dp)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close",
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
fun GameProgressBar(
    planetPinkPercentage: Int,
    planetGreenPercentage: Int,
    modifier: Modifier = Modifier
) {
    // Calculate percentages: pink (Unicorn), green (winners), and empty
    val pinkPercent = (planetPinkPercentage / 100f).coerceIn(0f, 1f)
    val greenPercent = (planetGreenPercentage / 100f).coerceIn(0f, 1f)
    val emptyPercent = (1f - pinkPercent - greenPercent).coerceIn(0f, 1f)
    
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color.White.copy(alpha = 0.3f)) // Empty/unanswered part
    ) {
        Row(
            modifier = Modifier.fillMaxSize()
        ) {
            // Pink part - Unicorn/AI conquered
            if (pinkPercent > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(pinkPercent)
                        .background(PlanetState.PINK_COLOR)
                )
            }
            
            // Green part - winners
            if (greenPercent > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(greenPercent)
                        .background(PlanetState.GREEN_COLOR)
                )
            }
        }
    }
}

@Composable
fun ProgressIndicator(
    results: List<Boolean?>,
    count: Int = 5,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { index ->
            ProgressBox(
                isCorrect = results.getOrNull(index),
                modifier = if (index < count - 1) Modifier.padding(end = 8.dp) else Modifier
            )
        }
    }
}

@Composable
fun ProgressBox(
    isCorrect: Boolean?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(45.dp) // Enforce exact same size for all boxes
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(12.dp),
                spotColor = Color(0xFFD09ED4),
                ambientColor = Color(0xFFD09ED4)
            )
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1D1630))
            .border(
                width = 2.dp,
                color = if (isCorrect != null) {
                    Color(0xFF463775).copy(alpha = 0.6f)
                } else {
                    Color(0xFF463775).copy(alpha = 0.3f)
                },
                shape = RoundedCornerShape(12.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        when (isCorrect) {
            true -> {
                // Green checkmark - more vibrant
                Canvas(
                    modifier = Modifier.fillMaxSize(0.7f)
                ) {
                    val path = Path().apply {
                        moveTo(size.width * 0.15f, size.height * 0.5f)
                        lineTo(size.width * 0.4f, size.height * 0.75f)
                        lineTo(size.width * 0.85f, size.height * 0.25f)
                    }
                    drawPath(
                        path = path,
                        color = Color(0xFF00FF00), // Vibrant green
                        style = Stroke(width = 7f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
                    )
                }
            }
            false -> {
                // Red X - more prominent
                Canvas(
                    modifier = Modifier.fillMaxSize(0.7f)
                ) {
                    val path = Path().apply {
                        moveTo(size.width * 0.15f, size.height * 0.15f)
                        lineTo(size.width * 0.85f, size.height * 0.85f)
                        moveTo(size.width * 0.85f, size.height * 0.15f)
                        lineTo(size.width * 0.15f, size.height * 0.85f)
                    }
                    drawPath(
                        path = path,
                        color = Color(0xFFFF0000), // Bright red
                        style = Stroke(width = 7f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
                    )
                }
            }
            null -> {
                // Empty box - no icon, darker
            }
        }
    }
}

@Composable
fun QuickToast(message: String, isCorrect: Boolean) {
    // Always use Roboto Slab for body text in both languages
    val robotoSlabFont = FontFamily(
        Font(R.font.roboto_slab, FontWeight.Normal)
    )
    val borderColor = if (isCorrect) Color(0xFF2AE289) else Color(0xFFFB5A73)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            fontFamily = robotoSlabFont,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .background(
                    color = Color(0xFF1A1A1A).copy(alpha = 0.9f),
                    shape = RoundedCornerShape(12.dp)
                )
                .border(
                    width = 3.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 24.dp, vertical = 16.dp)
        )
    }
}

@Composable
fun RoundStartDialog(
    gameType: GameType,
    onStart: () -> Unit
) {
    val context = LocalContext.current
    val robotoSlabFont = FontFamily(
        Font(R.font.roboto_slab, FontWeight.Normal)
    )
    
    // Get game title text
    val titleText = when (gameType) {
        GameType.WHICH_ONE_IS_AI -> stringResource(R.string.which_one_is_ai)
        GameType.FIND_ONE_AI -> stringResource(R.string.find_1_ai)
        GameType.FIND_ONE_REAL -> stringResource(R.string.find_1_real)
        GameType.FIND_ONE_AI_4 -> stringResource(R.string.find_1_ai)
        GameType.FIND_ONE_REAL_4 -> stringResource(R.string.find_1_real)
        GameType.SWIPE_GAME -> stringResource(R.string.swipe_right_if_ai)
        GameType.VIDEO_SWIPE_GAME -> stringResource(R.string.swipe_right_if_ai)
        GameType.AUDIO_WHICH_ONE_IS_AI -> stringResource(R.string.listen_and_select_ai)
        GameType.AUDIO_SWIPE_GAME -> stringResource(R.string.listen_and_swipe)
    }
    
    val coroutineScope = rememberCoroutineScope()
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "button_scale"
    )
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f))
            .clickable { /* Prevent clicks outside */ },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(24.dp),
                    spotColor = Color(0xFF000000).copy(alpha = 0.5f),
                    ambientColor = Color(0xFF000000).copy(alpha = 0.3f)
                )
                .background(
                    color = Color(0xFF1A0F3D), // Dark purple background
                    shape = RoundedCornerShape(24.dp)
                )
                .border(
                    width = 3.dp,
                    color = Color.White, // White border
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Title text at the top
            Text(
                text = titleText,
                fontFamily = robotoSlabFont,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                lineHeight = 28.sp
            )
            
            // Unicorn icon in the middle
            Image(
                painter = painterResource(id = R.drawable.unicorn_icon),
                contentDescription = "Unicorn",
                modifier = Modifier
                    .size(120.dp)
                    .padding(vertical = 16.dp)
            )
            
            // Start button at the bottom
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(scale)
                    .background(
                        color = Color(0xFF463775), // Lighter purple for button
                        shape = RoundedCornerShape(50.dp)
                    )
                    .clickable(
                        onClick = {
                            isPressed = true
                            playSoundEffect(context, R.raw.keyboard_click_327728)
                            coroutineScope.launch {
                                delay(200)
                                isPressed = false
                                onStart()
                            }
                        }
                    )
                    .padding(vertical = 16.dp, horizontal = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.start),
                    fontFamily = robotoSlabFont,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun FinalResultDialog(
    score: Int,
    total: Int,
    onDismiss: () -> Unit
) {
    // Always use Roboto Slab for body text in both languages
    val robotoSlabFont = FontFamily(
        Font(R.font.roboto_slab, FontWeight.Normal)
    )

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(20.dp),
                    spotColor = Color(0xFF000000).copy(alpha = 0.5f),
                    ambientColor = Color(0xFF000000).copy(alpha = 0.3f)
                )
                .background(
                    color = Color(0xFF1A1A1A), // Dark background
                    shape = RoundedCornerShape(20.dp)
                )
                .border(
                    width = 4.dp,
                    color = Color(0xFF463775), // Purple border
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.round_complete),
                fontFamily = robotoSlabFont,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            // Show icon based on score
            // Score 3, 4, or 5 (good) → crying icon (AI Unicorn is sad)
            // Score 0, 1, or 2 (bad) → happy icon (AI Unicorn is happy)
            val iconRes = if (score >= 3) {
                R.drawable.crying_icon
            } else {
                R.drawable.happy_icon
            }

            Image(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                modifier = Modifier.size(96.dp)
            )

            Text(
                text = stringResource(R.string.you_scored, score, total),
                fontFamily = robotoSlabFont,
                fontSize = 20.sp,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            val contextForButton = LocalContext.current
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .background(
                        color = Color(0xFF463775),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable(onClick = {
                        playSoundEffect(contextForButton, R.raw.keyboard_click_327728)
                        onDismiss()
                    })
                    .padding(vertical = 16.dp, horizontal = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.continue_text),
                    color = Color.White,
                    fontFamily = robotoSlabFont,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// Game Type 1: Which one is AI? (Current game)
@Composable
fun WhichOneIsAiGame(
    imagePairs: List<ImagePair>,
    onAnswer: (Boolean) -> Unit,
    robotoSlabFont: FontFamily,
    questionIndex: Int, // Add questionIndex to regenerate images for each question
    ultraFont: FontFamily
) {
    var currentPair by remember { mutableStateOf<ImagePair?>(null) }

    // Regenerate images when questionIndex changes (new images for each question)
    LaunchedEffect(imagePairs, questionIndex) {
        if (imagePairs.isNotEmpty()) {
            currentPair = imagePairs.random()
        }
    }

    if (currentPair == null) return

    val pair = currentPair!!
    val isAiOnLeft = remember(pair, questionIndex) { kotlin.random.Random.nextBoolean() }

    Box(
        modifier = Modifier
            .fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GameImage(
                imageUrl = if (isAiOnLeft) pair.aiImageUrl else pair.realImageUrl,
                isAi = isAiOnLeft,
                onClick = {
                    // Check if clicked image URL starts with "ai_"
                    val clickedImageUrl = if (isAiOnLeft) pair.aiImageUrl else pair.realImageUrl
                    onAnswer(isAiImage(clickedImageUrl))
                },
                modifier = Modifier
                    .weight(1f)
                    .height(300.dp)
            )

            GameImage(
                imageUrl = if (isAiOnLeft) pair.realImageUrl else pair.aiImageUrl,
                isAi = !isAiOnLeft,
                onClick = {
                    // Check if clicked image URL starts with "ai_"
                    val clickedImageUrl = if (isAiOnLeft) pair.realImageUrl else pair.aiImageUrl
                    onAnswer(isAiImage(clickedImageUrl))
                },
                modifier = Modifier
                    .weight(1f)
                    .height(300.dp)
            )
        }
    }
}

// Game Type 2: Find 1 AI (grid images: gridSize*gridSize-1 real, 1 AI)
@Composable
fun FindOneAiGame(
    imagePairs: List<ImagePair>,
    onAnswer: (Boolean) -> Unit,
    robotoSlabFont: FontFamily,
    resetKey: Int, // Regenerate images only when this key changes (game reset)
    gridSize: Int = 3, // Default to 3x3 (9 images)
    ultraFont: FontFamily
) {
    var currentImages by remember { mutableStateOf<List<String>?>(null) }
    var aiIndex by remember { mutableStateOf(-1) }
    val totalImages = gridSize * gridSize

    // Only regenerate images when resetKey changes (game reset)
    LaunchedEffect(imagePairs, resetKey) {
        if (imagePairs.size >= totalImages) {
            // Select random pairs
            val selectedPairs = imagePairs.shuffled().take(totalImages)
            // Pick one to be AI, rest are real
            aiIndex = kotlin.random.Random.nextInt(totalImages)
            currentImages = selectedPairs.mapIndexed { index, pair ->
                if (index == aiIndex) {
                    pair.aiImageUrl
                } else {
                    pair.realImageUrl
                }
            }.shuffled()
        }
    }

    if (currentImages == null) return

    val shuffledImages = currentImages!!
    val actualAiIndex = shuffledImages.indexOfFirst { isAiImage(it) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            repeat(gridSize) { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    repeat(gridSize) { col ->
                        val index = row * gridSize + col
                        if (index < shuffledImages.size) {
                            val imageUrl = shuffledImages[index]
                            val isAi = isAiImage(imageUrl)
                            GameImage(
                                imageUrl = imageUrl,
                                isAi = isAi,
                                onClick = {
                                    // Check if clicked image URL starts with "ai_"
                                    onAnswer(isAiImage(imageUrl))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f),
                                roundedCorners = false
                            )
                        }
                    }
                }
            }
        }
    }
}

// Game Type 3: Find 1 Real (grid images: gridSize*gridSize-1 AI, 1 real)
@Composable
fun FindOneRealGame(
    imagePairs: List<ImagePair>,
    onAnswer: (Boolean) -> Unit,
    robotoSlabFont: FontFamily,
    resetKey: Int, // Regenerate images only when this key changes (game reset)
    gridSize: Int = 3, // Default to 3x3 (9 images)
    ultraFont: FontFamily
) {
    var currentImages by remember { mutableStateOf<List<String>?>(null) }
    var realIndex by remember { mutableStateOf(-1) }
    val totalImages = gridSize * gridSize

    // Only regenerate images when resetKey changes (game reset)
    LaunchedEffect(imagePairs, resetKey) {
        if (imagePairs.size >= totalImages) {
            // Select random pairs
            val selectedPairs = imagePairs.shuffled().take(totalImages)
            // Pick one to be real, rest are AI
            realIndex = kotlin.random.Random.nextInt(totalImages)
            currentImages = selectedPairs.mapIndexed { index, pair ->
                if (index == realIndex) {
                    pair.realImageUrl
                } else {
                    pair.aiImageUrl
                }
            }.shuffled()
        }
    }

    if (currentImages == null) return

    val shuffledImages = currentImages!!
    val actualRealIndex = shuffledImages.indexOfFirst { isRealImage(it) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            repeat(gridSize) { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    repeat(gridSize) { col ->
                        val index = row * gridSize + col
                        if (index < shuffledImages.size) {
                            val imageUrl = shuffledImages[index]
                            val isAi = isAiImage(imageUrl)
                            GameImage(
                                imageUrl = imageUrl,
                                isAi = isAi,
                                onClick = {
                                    // Check if clicked image URL starts with "real_"
                                    onAnswer(isRealImage(imageUrl))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f),
                                roundedCorners = false
                            )
                        }
                    }
                }
            }
        }
    }
}

// Game Type 4: Swipe Game (swipe right for AI, left for real)
@Composable
fun SwipeGame(
    imagePairs: List<ImagePair>,
    onAnswer: (Boolean, Boolean) -> Unit, // (isCorrect, imageIsAiShown)
    robotoSlabFont: FontFamily,
    ultraFont: FontFamily,
    resetKey: Int // Regenerate random sequence when game resets
) {
    var currentImageIndex by remember { mutableStateOf(0) }
    var currentImageUrl by remember { mutableStateOf<String?>(null) }
    var currentShownIsAi by remember { mutableStateOf(false) }
    var dragOffset by remember { mutableStateOf(0f) }

    // Reset image index when game resets
    LaunchedEffect(resetKey) {
        currentImageIndex = 0
        dragOffset = 0f
        currentImageUrl = null
        currentShownIsAi = false
    }

    // Round configuration: 5 questions per swipe round (matches 5 checkboxes)
    val roundSize = 5

    // One RNG per round reset (stable during the round, different across resets)
    val roundRandom = remember(resetKey) {
        kotlin.random.Random(System.currentTimeMillis() + resetKey * 31_337L)
    }

    // Shuffle pairs once per round so images themselves are randomized
    val shuffledPairs = remember(imagePairs, resetKey) {
        if (imagePairs.isEmpty()) emptyList() else imagePairs.shuffled(roundRandom)
    }

    // Generate exactly 5 booleans for the round (AI=true, Real=false) and GUARANTEE a mix.
    // We do NOT infer the type from the URL when scoring; we use this flag, so even if links are swapped,
    // the swipe correctness stays logically consistent.
    val imageTypeSequence = remember(resetKey, shuffledPairs) {
        if (shuffledPairs.isEmpty()) {
            emptyList<Boolean>()
        } else {
            val types = mutableListOf(true, false) + List(roundSize - 2) { roundRandom.nextBoolean() }
            types.shuffled(roundRandom) // guaranteed at least one true and one false
        }
    }

    LaunchedEffect(shuffledPairs, currentImageIndex) {
        if (shuffledPairs.isNotEmpty() && imageTypeSequence.isNotEmpty()) {
            val pair = shuffledPairs[currentImageIndex % shuffledPairs.size]
            val showAi = imageTypeSequence[currentImageIndex % roundSize]

            currentShownIsAi = showAi
            currentImageUrl = if (showAi) pair.aiImageUrl else pair.realImageUrl
            dragOffset = 0f
        }
    }

    val imageUrl = currentImageUrl ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .offset { IntOffset(dragOffset.roundToInt(), 0) }
                .pointerInput(resetKey, currentImageIndex) {
                    detectDragGestures(
                        onDragEnd = {
                            val threshold = size.width * 0.3f
                            if (abs(dragOffset) > threshold) {
                                val swipedRight = dragOffset > 0
                                val swipedLeft = dragOffset < 0

                                // Check actual filename to determine if it's AI or Real
                                val isAi = isAiImage(imageUrl)
                                
                                // Correctness rule:
                                // - If filename starts with "ai_": swipe LEFT = correct, swipe RIGHT = wrong
                                // - If filename starts with "real_": swipe RIGHT = correct, swipe LEFT = wrong
                                val correct = if (isAi) {
                                    swipedLeft // AI: swipe left = correct
                                } else {
                                    swipedRight // Real: swipe right = correct
                                }

                                onAnswer(correct, isAi)

                                currentImageIndex++
                                dragOffset = 0f
                            } else {
                                dragOffset = 0f
                            }
                        }
                    ) { _, dragAmount ->
                        dragOffset += dragAmount.x
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            GameImage(
                imageUrl = imageUrl,
                isAi = isAiImage(imageUrl),
                onClick = { },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

// Game Type 7: Video Swipe Game (swipe right for AI, left for real - videos)
@Composable
fun VideoSwipeGame(
    videoPairs: List<ImagePair>,
    onAnswer: (Boolean, Boolean) -> Unit, // (isCorrect, videoIsAiShown)
    robotoSlabFont: FontFamily,
    resetKey: Int // Regenerate random sequence when game resets
) {
    val context = LocalContext.current
    var currentVideoIndex by remember { mutableStateOf(0) }
    var currentVideoUrl by remember { mutableStateOf<String?>(null) }
    var currentShownIsAi by remember { mutableStateOf(false) }
    var dragOffset by remember { mutableStateOf(0f) }
    var player by remember { mutableStateOf<ExoPlayer?>(null) }
    
    // Create OkHttpClient with relaxed SSL (same as for images)
    val okHttpClient = remember {
        val trustAllCerts = arrayOf<TrustManager>(object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
        })
        
        val sslContext = SSLContext.getInstance("SSL")
        sslContext.init(null, trustAllCerts, SecureRandom())
        
        OkHttpClient.Builder()
            .sslSocketFactory(sslContext.socketFactory, trustAllCerts[0] as X509TrustManager)
            .hostnameVerifier { _, _ -> true }
            .build()
    }

    // Reset video index when game resets
    LaunchedEffect(resetKey) {
        currentVideoIndex = 0
        dragOffset = 0f
        currentVideoUrl = null
        currentShownIsAi = false
        player?.release()
        player = null
    }

    // Round configuration: 5 questions per video round (matches 5 checkboxes)
    val roundSize = 5

    // One RNG per round reset (stable during the round, different across resets)
    val roundRandom = remember(resetKey) {
        kotlin.random.Random(System.currentTimeMillis() + resetKey * 31_337L)
    }

    // Shuffle pairs once per round so videos themselves are randomized
    val shuffledPairs = remember(videoPairs, resetKey) {
        if (videoPairs.isEmpty()) emptyList() else videoPairs.shuffled(roundRandom)
    }

    // Generate exactly 5 booleans for the round (AI=true, Real=false) and GUARANTEE a mix.
    val videoTypeSequence = remember(resetKey, shuffledPairs) {
        if (shuffledPairs.isEmpty()) {
            emptyList<Boolean>()
        } else {
            val types = mutableListOf(true, false) + List(roundSize - 2) { roundRandom.nextBoolean() }
            types.shuffled(roundRandom) // guaranteed at least one true and one false
        }
    }

    LaunchedEffect(shuffledPairs, currentVideoIndex) {
        if (shuffledPairs.isNotEmpty() && videoTypeSequence.isNotEmpty()) {
            val pair = shuffledPairs[currentVideoIndex % shuffledPairs.size]
            val showAi = videoTypeSequence[currentVideoIndex % roundSize]

            currentShownIsAi = showAi
            currentVideoUrl = if (showAi) pair.aiImageUrl else pair.realImageUrl
            dragOffset = 0f
            
            // Release old player
            player?.release()
            
            // Create new player for the video with custom OkHttp data source
            val dataSourceFactory = OkHttpDataSource.Factory(okHttpClient)
                .setUserAgent("IsItAI/1.0")
            
            val mediaSourceFactory = ProgressiveMediaSource.Factory(dataSourceFactory)
            
            val newPlayer = ExoPlayer.Builder(context)
                .build()
                .apply {
                    val mediaItem = MediaItem.fromUri(currentVideoUrl!!)
                    val mediaSource = mediaSourceFactory.createMediaSource(mediaItem)
                    setMediaSource(mediaSource)
                    
                    // Mute audio - set volume to 0
                    volume = 0f
                    
                    // Add error listener for debugging
                    addListener(object : Player.Listener {
                        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                            android.util.Log.e("VideoSwipeGame", "ExoPlayer error: ${error.message}", error)
                            android.util.Log.e("VideoSwipeGame", "Error type: ${error.errorCode}, Video URL: $currentVideoUrl")
                            android.util.Log.e("VideoSwipeGame", "Error cause: ${error.cause?.message}")
                        }
                        
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            val stateName = when(playbackState) {
                                Player.STATE_IDLE -> "IDLE"
                                Player.STATE_BUFFERING -> "BUFFERING"
                                Player.STATE_READY -> "READY"
                                Player.STATE_ENDED -> "ENDED"
                                else -> "UNKNOWN"
                            }
                            android.util.Log.d("VideoSwipeGame", "Playback state: $stateName ($playbackState)")
                        }
                        
                        override fun onIsPlayingChanged(isPlaying: Boolean) {
                            android.util.Log.d("VideoSwipeGame", "Is playing: $isPlaying")
                        }
                        
                        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                            val uri = mediaItem?.localConfiguration?.uri ?: mediaItem?.mediaId
                            android.util.Log.d("VideoSwipeGame", "Media item transition: $uri")
                        }
                    })
                    
                    prepare()
                    playWhenReady = true
                    repeatMode = Player.REPEAT_MODE_ONE // Loop the video
                }
            player = newPlayer
            android.util.Log.d("VideoSwipeGame", "Created player for video: $currentVideoUrl")
        }
    }
    
    // Cleanup player only when composable is fully disposed (not when player changes)
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            android.util.Log.d("VideoSwipeGame", "Disposing player on composable disposal")
            player?.release()
            player = null
        }
    }

    val videoUrl = currentVideoUrl ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp)
    ) {
        // Video container - takes remaining space above checkboxes
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .offset { IntOffset(dragOffset.roundToInt(), 0) }
                .pointerInput(resetKey, currentVideoIndex) {
                    detectDragGestures(
                        onDragEnd = {
                            val threshold = size.width * 0.3f
                            if (abs(dragOffset) > threshold) {
                                val swipedRight = dragOffset > 0
                                val swipedLeft = dragOffset < 0

                                // Check actual filename to determine if it's AI or Real
                                val isAi = isAiVideo(videoUrl)
                                
                                // Correctness rule:
                                // - If filename starts with "ai_": swipe LEFT = correct, swipe RIGHT = wrong
                                // - If filename starts with "real_": swipe RIGHT = correct, swipe LEFT = wrong
                                val correct = if (isAi) {
                                    swipedLeft // AI: swipe left = correct
                                } else {
                                    swipedRight // Real: swipe right = correct
                                }

                                onAnswer(correct, isAi)

                                currentVideoIndex++
                                dragOffset = 0f
                            } else {
                                dragOffset = 0f
                            }
                        }
                    ) { _, dragAmount ->
                        dragOffset += dragAmount.x
                    }
                }
        ) {
            // Video player with black background - centered and fitted
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                player?.let { exoPlayer ->
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                this.player = exoPlayer
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                useController = false // Hide controls
                                // Use FIT to ensure video fits within container (good for vertical videos)
                                resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
                                android.util.Log.d("VideoSwipeGame", "PlayerView created and player attached")
                            }
                        },
                        update = { view ->
                            // Update player reference if it changed
                            if (view.player != exoPlayer) {
                                view.player = exoPlayer
                                android.util.Log.d("VideoSwipeGame", "PlayerView updated with new player")
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } ?: run {
                    // Show loading text if player is not ready
                    Text(
                        text = "Loading video...",
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }
    }
}



// Game Type 8: Audio Which One is AI? (2 audio files, pick AI)
@Composable
fun AudioWhichOneIsAiGame(
    audioPairs: List<ImagePair>,
    onAnswer: (Boolean) -> Unit,
    robotoSlabFont: FontFamily,
    questionIndex: Int,
    isMusicEnabled: Boolean = true,
    onPauseMusic: () -> Unit = {},
    onResumeMusic: (wasMusicEnabled: Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var currentPair by remember { mutableStateOf<ImagePair?>(null) }
    var leftPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var rightPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isLeftPlaying by remember { mutableStateOf(false) }
    var isRightPlaying by remember { mutableStateOf(false) }
    var selectedLeft by remember { mutableStateOf(false) }
    var selectedRight by remember { mutableStateOf(false) }
    var isLoadingNewAudio by remember { mutableStateOf(false) }
    // Save music state when audio starts playing (to restore it later)
    var savedMusicEnabled by remember { mutableStateOf(false) }
    
    // Stop all audio when app goes to background
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, leftPlayer, rightPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    // Stop all audio players
                    try {
                        leftPlayer?.stop()
                        leftPlayer?.release()
                        leftPlayer = null
                        isLeftPlaying = false
                        rightPlayer?.stop()
                        rightPlayer?.release()
                        rightPlayer = null
                        isRightPlaying = false
                    } catch (e: Exception) {
                        android.util.Log.e("AudioWhichOneIsAiGame", "Error stopping audio: ${e.message}", e)
                    }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Regenerate audio pairs when questionIndex changes
    LaunchedEffect(audioPairs, questionIndex) {
        if (audioPairs.isNotEmpty()) {
            // Show loading state
            isLoadingNewAudio = true
            
            // Stop any playing audio when moving to next question
            leftPlayer?.pause()
            rightPlayer?.pause()
            leftPlayer?.release()
            rightPlayer?.release()
            leftPlayer = null
            rightPlayer = null
            isLeftPlaying = false
            isRightPlaying = false
            selectedLeft = false
            selectedRight = false
            
            // Simulate loading time for smooth transition
            delay(500)
            
            currentPair = audioPairs.random()
            
            // Hide loading after a short delay
            delay(300)
            isLoadingNewAudio = false
        }
    }

    // Cleanup players when composable is disposed
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            leftPlayer?.release()
            rightPlayer?.release()
            leftPlayer = null
            rightPlayer = null
        }
    }

    if (currentPair == null) {
        // Show loading or empty state
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (audioPairs.isEmpty()) {
                Text(
                    text = "Loading audio...",
                    color = Color.White,
                    fontFamily = robotoSlabFont,
                    fontSize = 18.sp
                )
            } else {
                Text(
                    text = "No audio available",
                    color = Color.White,
                    fontFamily = robotoSlabFont,
                    fontSize = 18.sp
                )
            }
        }
        return
    }

    val pair = currentPair!!
    val isAiOnLeft = remember(pair, questionIndex) { kotlin.random.Random.nextBoolean() }
    
    val leftAudioUrl = if (isAiOnLeft) pair.aiImageUrl else pair.realImageUrl
    val rightAudioUrl = if (isAiOnLeft) pair.realImageUrl else pair.aiImageUrl
    val leftIsAi = isAiOnLeft
    val rightIsAi = !isAiOnLeft
    
    // Reset selection when question changes
    LaunchedEffect(questionIndex) {
        selectedLeft = false
        selectedRight = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Left audio button with checkbox
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Checkbox
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            color = if (selectedLeft) Color(0xFF2DE7A7) else Color(0xFF1A0F3D),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .border(
                            width = 2.dp,
                            color = if (selectedLeft) Color(0xFF2DE7A7) else Color.White,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            playSoundEffect(context, R.raw.keyboard_click_327728)
                            if (selectedLeft) {
                                selectedLeft = false
                            } else {
                                selectedLeft = true
                                selectedRight = false // Only one can be selected
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (selectedLeft) {
                        Text(
                            text = "✓",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                
                // Audio button (play/pause only, no selection)
                AudioButtonPlayOnly(
                    audioUrl = leftAudioUrl,
                    isPlaying = isLeftPlaying,
                    isLoading = isLoadingNewAudio,
                    onPlayPauseClick = {
                        // Stop right player if playing
                        if (isRightPlaying) {
                            rightPlayer?.pause()
                            isRightPlaying = false
                        }
                        
                        if (isLeftPlaying) {
                            leftPlayer?.pause()
                            isLeftPlaying = false
                            // Restore music state if it was on before
                            if (savedMusicEnabled) {
                                onResumeMusic(savedMusicEnabled)
                            }
                        } else {
                            // Save current music state before starting audio
                            savedMusicEnabled = isMusicEnabled
                            
                            // If music is ON, turn it OFF to stop music
                            if (isMusicEnabled) {
                                onPauseMusic()
                            }
                            
                            coroutineScope.launch(Dispatchers.IO) {
                                try {
                                    leftPlayer?.release()
                                    val handler = Handler(Looper.getMainLooper())
                                    val player = MediaPlayer().apply {
                                        setDataSource(context, Uri.parse(leftAudioUrl))
                                        prepareAsync()
                                        setOnPreparedListener {
                                            handler.post {
                                                isLeftPlaying = true
                                            }
                                            start()
                                        }
                                        setOnCompletionListener {
                                            handler.post {
                                                isLeftPlaying = false
                                                // Restore music state if it was on before
                                                if (savedMusicEnabled) {
                                                    onResumeMusic(savedMusicEnabled)
                                                }
                                            }
                                        }
                                        setOnErrorListener { _, what, extra ->
                                            android.util.Log.e("AudioWhichOneIsAiGame", "MediaPlayer error: what=$what, extra=$extra")
                                            handler.post {
                                                isLeftPlaying = false
                                                // Restore music state if it was on before
                                                if (savedMusicEnabled) {
                                                    onResumeMusic(savedMusicEnabled)
                                                }
                                            }
                                            true
                                        }
                                    }
                                    leftPlayer = player
                                } catch (e: Exception) {
                                    android.util.Log.e("AudioWhichOneIsAiGame", "Error playing audio: ${e.message}", e)
                                    Handler(Looper.getMainLooper()).post {
                                        isLeftPlaying = false
                                    }
                                }
                            }
                        }
                    },
                    robotoSlabFont = robotoSlabFont,
                    modifier = Modifier.weight(1f),
                    isSelected = selectedLeft,
                    soundLabel = stringResource(R.string.sound_1)
                )
            }

            // Right audio button with checkbox
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Checkbox
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            color = if (selectedRight) Color(0xFF2DE7A7) else Color(0xFF1A0F3D),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .border(
                            width = 2.dp,
                            color = if (selectedRight) Color(0xFF2DE7A7) else Color.White,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            playSoundEffect(context, R.raw.keyboard_click_327728)
                            if (selectedRight) {
                                selectedRight = false
                            } else {
                                selectedRight = true
                                selectedLeft = false // Only one can be selected
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (selectedRight) {
                        Text(
                            text = "✓",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                
                // Audio button (play/pause only, no selection)
                AudioButtonPlayOnly(
                    audioUrl = rightAudioUrl,
                    isPlaying = isRightPlaying,
                    isLoading = isLoadingNewAudio,
                    onPlayPauseClick = {
                        // Stop left player if playing
                        if (isLeftPlaying) {
                            leftPlayer?.pause()
                            isLeftPlaying = false
                        }
                        
                        if (isRightPlaying) {
                            rightPlayer?.pause()
                            isRightPlaying = false
                            // Restore music state if it was on before
                            if (savedMusicEnabled) {
                                onResumeMusic(savedMusicEnabled)
                            }
                        } else {
                            // Save current music state before starting audio
                            savedMusicEnabled = isMusicEnabled
                            
                            // If music is ON, turn it OFF to stop music
                            if (isMusicEnabled) {
                                onPauseMusic()
                            }
                            
                            coroutineScope.launch(Dispatchers.IO) {
                                try {
                                    rightPlayer?.release()
                                    val handler = Handler(Looper.getMainLooper())
                                    val player = MediaPlayer().apply {
                                        setDataSource(context, Uri.parse(rightAudioUrl))
                                        prepareAsync()
                                        setOnPreparedListener {
                                            handler.post {
                                                isRightPlaying = true
                                            }
                                            start()
                                        }
                                        setOnCompletionListener {
                                            handler.post {
                                                isRightPlaying = false
                                                // Restore music state if it was on before
                                                if (savedMusicEnabled) {
                                                    onResumeMusic(savedMusicEnabled)
                                                }
                                            }
                                        }
                                        setOnErrorListener { _, what, extra ->
                                            android.util.Log.e("AudioWhichOneIsAiGame", "MediaPlayer error: what=$what, extra=$extra")
                                            handler.post {
                                                isRightPlaying = false
                                                // Restore music state if it was on before
                                                if (savedMusicEnabled) {
                                                    onResumeMusic(savedMusicEnabled)
                                                }
                                            }
                                            true
                                        }
                                    }
                                    rightPlayer = player
                                } catch (e: Exception) {
                                    android.util.Log.e("AudioWhichOneIsAiGame", "Error playing audio: ${e.message}", e)
                                    Handler(Looper.getMainLooper()).post {
                                        isRightPlaying = false
                                    }
                                }
                            }
                        }
                    },
                    robotoSlabFont = robotoSlabFont,
                    modifier = Modifier.weight(1f),
                    isSelected = selectedRight,
                    soundLabel = stringResource(R.string.sound_2)
                )
            }
            
            // Confirm button
            val coroutineScope = rememberCoroutineScope()
            var isConfirmPressed by remember { mutableStateOf(false) }
            val confirmScale by animateFloatAsState(
                targetValue = if (isConfirmPressed) 0.95f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "confirm_scale"
            )
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .scale(confirmScale)
                    .background(
                        color = Color(0xFF1A0F3D),
                        shape = RoundedCornerShape(50.dp)
                    )
                    .clickable(
                        enabled = selectedLeft || selectedRight,
                        onClick = {
                            if (selectedLeft || selectedRight) {
                                isConfirmPressed = true
                                playSoundEffect(context, R.raw.keyboard_click_327728)
                                
                                // Stop all audio playback
                                leftPlayer?.pause()
                                rightPlayer?.pause()
                                isLeftPlaying = false
                                isRightPlaying = false
                                
                                val clickedIsAi = if (selectedLeft) leftIsAi else rightIsAi
                                onAnswer(clickedIsAi)
                                
                                coroutineScope.launch {
                                    delay(200)
                                    isConfirmPressed = false
                                }
                            }
                        }
                    )
                    .padding(vertical = 16.dp, horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.confirm),
                    fontFamily = robotoSlabFont,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Normal,
                    color = if (selectedLeft || selectedRight) Color.White else Color.Gray,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// Audio Button Component (Play Only - no selection, with sound label)
@Composable
fun AudioButtonPlayOnly(
    audioUrl: String,
    isPlaying: Boolean,
    onPlayPauseClick: () -> Unit,
    robotoSlabFont: FontFamily,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    soundLabel: String,
    isLoading: Boolean = false
) {
    Box(
        modifier = modifier
            .background(
                color = Color.White,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onPlayPauseClick)
            .padding(vertical = 12.dp, horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            // Show loading animation
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = Color(0xFF2DE7A7),
                strokeWidth = 3.dp
            )
        } else {
            Row(
                modifier = Modifier,
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Play/pause icon
                Box(
                    modifier = Modifier
                        .size(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(
                            id = if (isPlaying) R.drawable.pause_button else R.drawable.play_button
                        ),
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        modifier = Modifier.size(20.dp)
                    )
                }
                
                // Sound label
                Spacer(modifier = Modifier.width(10.dp))
                
                Text(
                    text = soundLabel,
                    color = Color.Black,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = robotoSlabFont
                )
            }
        }
    }
}

// Audio Button Component
@Composable
fun AudioButton(
    audioUrl: String,
    audioName: String,
    isPlaying: Boolean,
    onPlayPauseClick: () -> Unit,
    onClick: () -> Unit,
    robotoSlabFont: FontFamily,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "button_scale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .background(
                color = Color.Black,
                shape = RoundedCornerShape(16.dp)
            )
            .border(
                width = 2.dp,
                color = Color.White,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = {
                isPressed = true
                onClick()
                coroutineScope.launch {
                    delay(200)
                    isPressed = false
                }
            })
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Play/Pause button - using text instead of icon
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable(onClick = onPlayPauseClick),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isPlaying) "⏸" else "▶",
                    color = Color(0xFF2DE7A7), // Green color
                    fontSize = 24.sp,
                    fontFamily = robotoSlabFont
                )
            }
            
            // Audio name
            Text(
                text = audioName,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = robotoSlabFont,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
            
            // Spacer to balance layout
            Spacer(modifier = Modifier.size(48.dp))
        }
    }
}

// Game Type 9: Audio Swipe Game
@Composable
fun AudioSwipeGame(
    audioPairs: List<ImagePair>,
    onAnswer: (Boolean, Boolean) -> Unit, // (isCorrect, audioIsAiShown)
    robotoSlabFont: FontFamily,
    resetKey: Int,
    isMusicEnabled: Boolean = true,
    onPauseMusic: () -> Unit = {},
    onResumeMusic: (wasMusicEnabled: Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var currentAudioIndex by remember { mutableStateOf(0) }
    var currentAudioUrl by remember { mutableStateOf<String?>(null) }
    var currentShownIsAi by remember { mutableStateOf(false) }
    var dragOffset by remember { mutableStateOf(0f) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var isLoadingNewAudio by remember { mutableStateOf(false) }
    // Save music state when audio starts playing (to restore it later)
    var savedMusicEnabled by remember { mutableStateOf(false) }
    
    // Stop audio when app goes to background
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    // Stop audio player
                    try {
                        player?.stop()
                        player?.release()
                        player = null
                        isPlaying = false
                    } catch (e: Exception) {
                        android.util.Log.e("AudioSwipeGame", "Error stopping audio: ${e.message}", e)
                    }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Reset audio index when game resets
    LaunchedEffect(resetKey) {
        currentAudioIndex = 0
        dragOffset = 0f
        currentAudioUrl = null
        currentShownIsAi = false
        player?.release()
        player = null
        isPlaying = false
    }

    // Round configuration: 5 questions per swipe round
    val roundSize = 5
    val roundRandom = remember(resetKey) {
        kotlin.random.Random(System.currentTimeMillis() + resetKey * 31_337L)
    }

    val shuffledPairs = remember(audioPairs, resetKey) {
        if (audioPairs.isEmpty()) emptyList() else audioPairs.shuffled(roundRandom)
    }

    val audioTypeSequence = remember(resetKey, shuffledPairs) {
        if (shuffledPairs.isEmpty()) {
            emptyList<Boolean>()
        } else {
            val types = mutableListOf(true, false) + List(roundSize - 2) { roundRandom.nextBoolean() }
            types.shuffled(roundRandom)
        }
    }

    LaunchedEffect(shuffledPairs, currentAudioIndex) {
        if (shuffledPairs.isNotEmpty() && audioTypeSequence.isNotEmpty()) {
            // Show loading state
            isLoadingNewAudio = true
            
            // Stop and release previous player
            player?.release()
            player = null
            isPlaying = false
            
            // Simulate loading time for smooth transition
            delay(500)
            
            val pair = shuffledPairs[currentAudioIndex % shuffledPairs.size]
            val showAi = audioTypeSequence[currentAudioIndex % roundSize]
            
            currentShownIsAi = showAi
            currentAudioUrl = if (showAi) pair.aiImageUrl else pair.realImageUrl
            dragOffset = 0f
            
            // Hide loading after a short delay
            delay(300)
            isLoadingNewAudio = false
        }
    }

    // Cleanup player when composable is disposed
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            player?.release()
            player = null
        }
    }

    val audioUrl = currentAudioUrl
    
    if (audioUrl == null) {
        // Show loading or empty state
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (audioPairs.isEmpty()) {
                Text(
                    text = "Loading audio...",
                    color = Color.White,
                    fontFamily = robotoSlabFont,
                    fontSize = 18.sp
                )
            } else {
                Text(
                    text = "No audio available",
                    color = Color.White,
                    fontFamily = robotoSlabFont,
                    fontSize = 18.sp
                )
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp)
    ) {
        // Audio button - centered
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .offset { IntOffset(dragOffset.roundToInt(), 0) }
                .pointerInput(resetKey, currentAudioIndex) {
                    detectDragGestures(
                        onDragEnd = {
                            val threshold = size.width * 0.3f
                            if (abs(dragOffset) > threshold) {
                                val swipedRight = dragOffset > 0
                                val swipedLeft = dragOffset < 0
                                
                                // Check actual filename to determine if it's AI or Real
                                val isAi = isAiAudio(audioUrl)
                                
                                // Correctness rule:
                                // - If filename starts with "ai_": swipe LEFT = correct, swipe RIGHT = wrong
                                // - If filename starts with "real_": swipe RIGHT = correct, swipe LEFT = wrong
                                val correct = if (isAi) {
                                    swipedLeft // AI: swipe left = correct
                                } else {
                                    swipedRight // Real: swipe right = correct
                                }
                                
                                onAnswer(correct, isAi)
                                
                                // Move to next audio
                                currentAudioIndex++
                                dragOffset = 0f
                            } else {
                                // Snap back
                                dragOffset = 0f
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dragOffset = (dragOffset + dragAmount.x).coerceIn(-size.width.toFloat(), size.width.toFloat())
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            AudioButtonPlayOnly(
                audioUrl = audioUrl,
                isPlaying = isPlaying,
                onPlayPauseClick = {
                    if (isPlaying) {
                        player?.pause()
                        isPlaying = false
                        // Restore music state if it was on before
                        if (savedMusicEnabled) {
                            onResumeMusic(savedMusicEnabled)
                        }
                    } else {
                        // Save current music state before starting audio
                        savedMusicEnabled = isMusicEnabled
                        
                        // If music is ON, turn it OFF to stop music
                        if (isMusicEnabled) {
                            onPauseMusic()
                        }
                        
                        coroutineScope.launch(Dispatchers.IO) {
                            try {
                                player?.release()
                                val handler = Handler(Looper.getMainLooper())
                                val newPlayer = MediaPlayer().apply {
                                    setDataSource(context, Uri.parse(audioUrl))
                                    prepareAsync()
                                    setOnPreparedListener {
                                        handler.post {
                                            isPlaying = true
                                        }
                                        start()
                                    }
                                    setOnCompletionListener {
                                        handler.post {
                                            isPlaying = false
                                            // Restore music state if it was on before
                                            if (savedMusicEnabled) {
                                                onResumeMusic(savedMusicEnabled)
                                            }
                                        }
                                    }
                                    setOnErrorListener { _, what, extra ->
                                        android.util.Log.e("AudioSwipeGame", "MediaPlayer error: what=$what, extra=$extra")
                                        handler.post {
                                            isPlaying = false
                                            // Restore music state if it was on before
                                            if (savedMusicEnabled) {
                                                onResumeMusic(savedMusicEnabled)
                                            }
                                        }
                                        true
                                    }
                                }
                                player = newPlayer
                            } catch (e: Exception) {
                                android.util.Log.e("AudioSwipeGame", "Error playing audio: ${e.message}", e)
                                Handler(Looper.getMainLooper()).post {
                                    isPlaying = false
                                }
                            }
                        }
                    }
                },
                robotoSlabFont = robotoSlabFont,
                modifier = Modifier.fillMaxWidth(),
                isSelected = false,
                soundLabel = stringResource(R.string.check_this_sound),
                isLoading = isLoadingNewAudio
            )
        }
    }
}
