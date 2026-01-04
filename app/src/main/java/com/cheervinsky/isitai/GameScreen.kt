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

data class ImagePair(
    val aiImageUrl: String,
    val realImageUrl: String,
    val name: String
)

@Composable
fun GameScreen(
    onBack: () -> Unit
) {
    var imagePairs by remember { mutableStateOf<List<ImagePair>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var currentPair by remember { mutableStateOf<ImagePair?>(null) }
    var showResultDialog by remember { mutableStateOf(false) }
    var isCorrect by remember { mutableStateOf(false) }
    var questionIndex by remember { mutableStateOf(0) } // Track current question (0-4)
    var progressResults by remember { mutableStateOf<List<Boolean?>>(listOf(null, null, null, null, null)) } // Track results for 5 questions
    
    // Reset progress and fetch art list when screen opens
    LaunchedEffect(Unit) {
        // Reset progress
        questionIndex = 0
        progressResults = listOf(null, null, null, null, null)
        
        // Fetch art list
        val result = ArtRepository.fetchArtList()
        result.onSuccess { artList ->
            val pairs = ArtRepository.convertToImagePairs(artList)
            imagePairs = pairs
            // Select a random pair to start
            if (pairs.isNotEmpty()) {
                currentPair = pairs.random()
            }
            isLoading = false
        }.onFailure { error ->
            // Log error for debugging
            android.util.Log.e("GameScreen", "Failed to fetch art list: ${error.message}", error)
            isLoading = false
            // Keep empty list to show "No images available"
        }
    }
    
    if (isLoading || imagePairs.isEmpty() || currentPair == null) {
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
    
    // We know currentPair is not null here due to early return above
    val pair = currentPair!!
    
    // Randomly decide which image is on left/right
    val isAiOnLeft = remember(pair) { kotlin.random.Random.nextBoolean() }
    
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
            
            // Question text - right under the icon, same position as globe
            val robotoSlabFont = FontFamily(
                Font(R.font.roboto_slab, FontWeight.Normal)
            )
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
            
            // Two images side by side - centered on screen
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                // Left image
                GameImage(
                    imageUrl = if (isAiOnLeft) pair.aiImageUrl else pair.realImageUrl,
                    isAi = isAiOnLeft,
                    onClick = {
                        isCorrect = isAiOnLeft
                        showResultDialog = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(300.dp) // Fixed shorter height
                )
                
                // Right image
                GameImage(
                    imageUrl = if (isAiOnLeft) pair.realImageUrl else pair.aiImageUrl,
                    isAi = !isAiOnLeft,
                    onClick = {
                        isCorrect = !isAiOnLeft
                        showResultDialog = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(300.dp) // Fixed shorter height
                )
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
        
        // Result dialog
        if (showResultDialog) {
            ResultDialog(
                isCorrect = isCorrect,
                onDismiss = {
                    showResultDialog = false
                    // Update progress with current result
                    val updatedResults = progressResults.toMutableList()
                    updatedResults[questionIndex] = isCorrect
                    progressResults = updatedResults
                    
                    // Move to next question or finish game
                    if (questionIndex < 4) {
                        questionIndex++
                        // Select a new random pair
                        if (imagePairs.isNotEmpty()) {
                            currentPair = imagePairs.random()
                        }
                    } else {
                        // Game finished (5 questions completed), go back to main screen
                        onBack()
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
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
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
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (isCorrect != null) {
                    Modifier.background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF463775).copy(alpha = 0.3f),
                                Color(0xFF1A1A1A)
                            ),
                            radius = 200f
                        )
                    )
                } else {
                    Modifier.background(Color(0xFF1A1A1A)) // Solid color for empty boxes
                }
            )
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
fun ResultDialog(
    isCorrect: Boolean,
    onDismiss: () -> Unit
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (isCorrect) {
                    "Well done!"
                } else {
                    "Thats Real image!"
                },
                fontFamily = robotoSlabFont,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            
            Text(
                text = if (isCorrect) {
                    "AI Unicorn is crying"
                } else {
                    "Looser!"
                },
                fontFamily = robotoSlabFont,
                fontSize = 20.sp,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Continue",
                    color = Color.White,
                    fontFamily = robotoSlabFont,
                    fontSize = 16.sp
                )
            }
        }
    }
}

