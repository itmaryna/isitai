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
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.cheervinsky.isitai.R
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.draw.shadow
import kotlin.math.abs
import kotlin.math.roundToInt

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

@Composable
fun GameScreen(
    onBack: () -> Unit,
    onAnswerResult: (Boolean) -> Unit = {}
) {
    var imagePairs by remember { mutableStateOf<List<ImagePair>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var currentGameType by remember { mutableStateOf<GameType>(GameType.values().random()) }
    var showResultDialog by remember { mutableStateOf(false) }
    var isCorrect by remember { mutableStateOf(false) }
    var isSwipeGame by remember { mutableStateOf(false) }
    var swipeImageIsAi by remember { mutableStateOf(false) }
    var currentGameTypeForToast by remember { mutableStateOf<GameType?>(null) }
    var questionIndex by remember { mutableStateOf(0) } // Track current question (0-4)
    var progressResults by remember { mutableStateOf<List<Boolean?>>(listOf(null, null, null, null, null)) } // Track results for 5 questions
    var gameResetKey by remember { mutableStateOf(0) } // Key to force image regeneration only on game reset
    
    // Reset progress and fetch art list when screen opens
    LaunchedEffect(Unit) {
        // Reset progress
        questionIndex = 0
        progressResults = listOf(null, null, null, null, null)
        currentGameType = GameType.values().random()
        
        // Fetch art list
        val result = ArtRepository.fetchArtList()
        result.onSuccess { artList ->
            val pairs = ArtRepository.convertToImagePairs(artList)
            imagePairs = pairs
            isLoading = false
        }.onFailure { error ->
            // Log error for debugging
            android.util.Log.e("GameScreen", "Failed to fetch art list: ${error.message}", error)
            isLoading = false
            // Keep empty list to show "No images available"
        }
    }
    
    if (isLoading || imagePairs.isEmpty()) {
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
                text = if (isLoading) "Loading..." else "No images available",
                color = Color.White,
                fontSize = 18.sp
            )
        }
        return
    }
    
    val robotoSlabFont = FontFamily(
        Font(R.font.roboto_slab, FontWeight.Normal)
    )
    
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
            // Header with X button
            GameHeader(onClose = onBack)
            
            // Render game based on current game type
            Box(modifier = Modifier.weight(1f)) {
                when (currentGameType) {
                GameType.WHICH_ONE_IS_AI -> {
                    WhichOneIsAiGame(
                        imagePairs = imagePairs,
                        onAnswer = { correct ->
                            isCorrect = correct
                            currentGameTypeForToast = GameType.WHICH_ONE_IS_AI
                            showResultDialog = true
                        },
                        robotoSlabFont = robotoSlabFont,
                        questionIndex = questionIndex
                    )
                }
                GameType.FIND_ONE_AI -> {
                    FindOneAiGame(
                        imagePairs = imagePairs,
                        onAnswer = { correct ->
                            isCorrect = correct
                            currentGameTypeForToast = GameType.FIND_ONE_AI
                            showResultDialog = true
                        },
                        robotoSlabFont = robotoSlabFont,
                        resetKey = gameResetKey
                    )
                }
                GameType.FIND_ONE_REAL -> {
                    FindOneRealGame(
                        imagePairs = imagePairs,
                        onAnswer = { correct ->
                            isCorrect = correct
                            currentGameTypeForToast = GameType.FIND_ONE_REAL
                            showResultDialog = true
                        },
                        robotoSlabFont = robotoSlabFont,
                        resetKey = gameResetKey
                    )
                }
                GameType.SWIPE_GAME -> {
                    SwipeGame(
                        imagePairs = imagePairs,
                        onAnswer = { correct, imageIsAi ->
                            isCorrect = correct
                            isSwipeGame = true
                            swipeImageIsAi = imageIsAi
                            currentGameTypeForToast = GameType.SWIPE_GAME
                            showResultDialog = true
                        },
                        robotoSlabFont = robotoSlabFont
                    )
                }
                }
            }
            
            // Progress indicator with 5 checkboxes
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                ProgressIndicator(
                    results = progressResults
                )
            }
            
            // AdMob banner at the bottom - above navigation bar
            AdMobBanner(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.navigationBars)
            )
        }
        
        // Toast message
        if (showResultDialog) {
            LaunchedEffect(showResultDialog) {
                kotlinx.coroutines.delay(2000) // Auto-dismiss after 2 seconds
                showResultDialog = false
                isSwipeGame = false
                
                // Process the answer after toast is dismissed
                // For 9-image games (Find 1 AI, Find 1 Real): special logic
                val isNineImageGame = currentGameType == GameType.FIND_ONE_AI || currentGameType == GameType.FIND_ONE_REAL
                
                if (isNineImageGame) {
                    if (isCorrect) {
                        // Correct answer: mark current checkbox as good, update planet, then reset everything and start new game
                        val updatedResults = progressResults.toMutableList()
                        updatedResults[questionIndex] = true
                        progressResults = updatedResults
                        onAnswerResult(true)
                        
                        // Reset all checkboxes and start new game
                        questionIndex = 0
                        progressResults = listOf(null, null, null, null, null)
                        currentGameType = GameType.values().random()
                        gameResetKey++ // Force image regeneration
                    } else {
                        // Wrong answer: mark current checkbox as failed, update planet, move to next checkbox, keep same images
                        val updatedResults = progressResults.toMutableList()
                        updatedResults[questionIndex] = false
                        progressResults = updatedResults
                        onAnswerResult(false)
                        
                        // Move to next checkbox
                        if (questionIndex < 4) {
                            questionIndex++
                        } else {
                            // All 5 checkboxes are marked as failed, reset and start new game
                            questionIndex = 0
                            progressResults = listOf(null, null, null, null, null)
                            currentGameType = GameType.values().random()
                            gameResetKey++ // Force image regeneration
                        }
                        // Stay on same images - don't regenerate
                    }
                } else {
                    // For other games (2-image, swipe): normal progression
                    val updatedResults = progressResults.toMutableList()
                    updatedResults[questionIndex] = isCorrect
                    progressResults = updatedResults
                    onAnswerResult(isCorrect)
                    
                    // Move to next question or switch game type
                    if (questionIndex < 4) {
                        questionIndex++
                    } else {
                        // 5 questions completed, randomly select new game type
                        questionIndex = 0
                        progressResults = listOf(null, null, null, null, null)
                        currentGameType = GameType.values().random()
                    }
                }
            }
            
            ToastMessage(
                isCorrect = isCorrect,
                isSwipeGame = isSwipeGame,
                swipeImageIsAi = swipeImageIsAi,
                gameType = currentGameTypeForToast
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
    Box(
        modifier = modifier
            .then(if (roundedCorners) Modifier.clip(RoundedCornerShape(16.dp)) else Modifier)
            .background(Color.Black) // Black background for free space
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = imageUrl,
            contentDescription = if (isAi) "AI Image" else "Real Image",
            contentScale = ContentScale.Fit, // Fit image inside, don't crop
            modifier = Modifier.fillMaxSize()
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
fun ProgressIndicator(
    results: List<Boolean?>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(5) { index ->
            ProgressBox(
                isCorrect = results.getOrNull(index),
                modifier = if (index < 4) Modifier.padding(end = 8.dp) else Modifier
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
fun ToastMessage(
    isCorrect: Boolean,
    isSwipeGame: Boolean = false,
    swipeImageIsAi: Boolean = false,
    gameType: GameType? = null
) {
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
                .background(
                    color = Color(0xFF1A1A1A), // Dark background
                    shape = RoundedCornerShape(20.dp)
                )
                .border(
                    width = 4.dp,
                    color = if (isCorrect) Color(0xFF00FF00) else Color(0xFFFF69B4), // Green or Pink
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = when {
                    isSwipeGame -> {
                        if (isCorrect) {
                            "Well done!"
                        } else {
                            if (swipeImageIsAi) {
                                "That's AI image!"
                            } else {
                                "That's Real image!"
                            }
                        }
                    }
                    gameType == GameType.FIND_ONE_REAL -> {
                        if (isCorrect) {
                            "Well done!"
                        } else {
                            "That's AI image!"
                        }
                    }
                    gameType == GameType.FIND_ONE_AI -> {
                        if (isCorrect) {
                            "Well done!"
                        } else {
                            "That's Real image!"
                        }
                    }
                    else -> {
                        if (isCorrect) {
                            "Well done!"
                        } else {
                            "Thats Real image!"
                        }
                    }
                },
                fontFamily = robotoSlabFont,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            
            Text(
                text = when {
                    isSwipeGame -> {
                        if (isCorrect) {
                            "AI Unicorn is crying"
                        } else {
                            "You swiped wrong!"
                        }
                    }
                    gameType == GameType.FIND_ONE_REAL -> {
                        if (isCorrect) {
                            "AI Unicorn is crying"
                        } else {
                            "Wrong! Try again!"
                        }
                    }
                    gameType == GameType.FIND_ONE_AI -> {
                        if (isCorrect) {
                            "AI Unicorn is crying"
                        } else {
                            "Wrong! Try again!"
                        }
                    }
                    else -> {
                        if (isCorrect) {
                            "AI Unicorn is crying"
                        } else {
                            "Looser!"
                        }
                    }
                },
                fontFamily = robotoSlabFont,
                fontSize = 20.sp,
                color = Color.White,
                textAlign = TextAlign.Center
            )
        }
    }
}

// Game Type 1: Which one is AI? (Current game)
@Composable
fun WhichOneIsAiGame(
    imagePairs: List<ImagePair>,
    onAnswer: (Boolean) -> Unit,
    robotoSlabFont: FontFamily,
    questionIndex: Int // Add questionIndex to regenerate images for each question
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
    
    Text(
        text = "Which one is AI?",
        color = Color.White,
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = robotoSlabFont,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 16.dp)
    )
    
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

// Game Type 2: Find 1 AI (9 images: 8 real, 1 AI)
@Composable
fun FindOneAiGame(
    imagePairs: List<ImagePair>,
    onAnswer: (Boolean) -> Unit,
    robotoSlabFont: FontFamily,
    resetKey: Int // Regenerate images only when this key changes (game reset)
) {
    var currentImages by remember { mutableStateOf<List<String>?>(null) }
    var aiIndex by remember { mutableStateOf(-1) }
    
    // Only regenerate images when resetKey changes (game reset)
    LaunchedEffect(imagePairs, resetKey) {
        if (imagePairs.size >= 9) {
            // Select 9 random pairs
            val selectedPairs = imagePairs.shuffled().take(9)
            // Pick one to be AI, rest are real
            aiIndex = kotlin.random.Random.nextInt(9)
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
    
    Text(
        text = "Find 1 AI",
        color = Color.White,
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = robotoSlabFont,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 16.dp)
    )
    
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
            repeat(3) { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    repeat(3) { col ->
                        val index = row * 3 + col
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

// Game Type 3: Find 1 Real (9 images: 8 AI, 1 real)
@Composable
fun FindOneRealGame(
    imagePairs: List<ImagePair>,
    onAnswer: (Boolean) -> Unit,
    robotoSlabFont: FontFamily,
    resetKey: Int // Regenerate images only when this key changes (game reset)
) {
    var currentImages by remember { mutableStateOf<List<String>?>(null) }
    var realIndex by remember { mutableStateOf(-1) }
    
    // Only regenerate images when resetKey changes (game reset)
    LaunchedEffect(imagePairs, resetKey) {
        if (imagePairs.size >= 9) {
            // Select 9 random pairs
            val selectedPairs = imagePairs.shuffled().take(9)
            // Pick one to be real, rest are AI
            realIndex = kotlin.random.Random.nextInt(9)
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
    
    Text(
        text = "Find 1 Real",
        color = Color.White,
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = robotoSlabFont,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 16.dp)
    )
    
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
            repeat(3) { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    repeat(3) { col ->
                        val index = row * 3 + col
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
    onAnswer: (Boolean, Boolean) -> Unit, // (isCorrect, imageIsAi)
    robotoSlabFont: FontFamily
) {
    var currentImageIndex by remember { mutableStateOf(0) }
    var currentImageUrl by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(0f) }
    
    LaunchedEffect(imagePairs, currentImageIndex) {
        if (imagePairs.isNotEmpty() && currentImageIndex < imagePairs.size) {
            val pair = imagePairs[currentImageIndex % imagePairs.size]
            val isAi = kotlin.random.Random.nextBoolean()
            currentImageUrl = if (isAi) {
                pair.aiImageUrl
            } else {
                pair.realImageUrl
            }
            dragOffset = 0f
        }
    }
    
    if (currentImageUrl == null) return
    
    val imageUrl = currentImageUrl!!
    val isAi = isAiImage(imageUrl)
    
    Text(
        text = "Swipe right if AI, left if Real",
        color = Color.White,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = robotoSlabFont,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 16.dp)
    )
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(400.dp)
                .offset { IntOffset(dragOffset.roundToInt(), 0) }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = {
                            val threshold = size.width * 0.3f
                            if (abs(dragOffset) > threshold) {
                                // Swipe detected
                                val swipedRight = dragOffset > 0
                                // Check URL to determine if image is AI or Real
                                val imageIsAi = isAiImage(imageUrl)
                                // Logic: swipe right + ai_ = correct, swipe left + real_ = correct
                                val correct = (swipedRight && imageIsAi) || (!swipedRight && !imageIsAi)
                                onAnswer(correct, imageIsAi) // Pass both correct status and image type
                                // Move to next image
                                currentImageIndex++
                                dragOffset = 0f
                            } else {
                                // Reset position with animation
                                dragOffset = 0f
                            }
                        }
                    ) { change, dragAmount ->
                        dragOffset += dragAmount.x
                    }
                }
        ) {
            GameImage(
                imageUrl = imageUrl,
                isAi = isAi,
                onClick = { },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

