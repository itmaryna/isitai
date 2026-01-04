package com.cheervinsky.isitai

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
    var currentPairIndex by remember { mutableStateOf(0) }
    var showResultDialog by remember { mutableStateOf(false) }
    var isCorrect by remember { mutableStateOf(false) }
    
    // Fetch art list when screen opens
    LaunchedEffect(Unit) {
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
    
    val currentPair = imagePairs[currentPairIndex]
    // Randomly decide which image is on left/right
    val isAiOnLeft = remember(currentPairIndex) { kotlin.random.Random.nextBoolean() }
    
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
            // Header
            TopHeader()
            
            // Question text - right under the icon, same position as globe
            Text(
                text = "Which one is AI?",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 8.dp)
            )
            
            // Two images side by side - positioned right under question
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 0.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left image
                GameImage(
                    imageUrl = if (isAiOnLeft) currentPair.aiImageUrl else currentPair.realImageUrl,
                    isAi = isAiOnLeft,
                    onClick = {
                        isCorrect = isAiOnLeft
                        showResultDialog = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                
                // Right image
                GameImage(
                    imageUrl = if (isAiOnLeft) currentPair.realImageUrl else currentPair.aiImageUrl,
                    isAi = !isAiOnLeft,
                    onClick = {
                        isCorrect = !isAiOnLeft
                        showResultDialog = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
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
                    if (currentPairIndex < imagePairs.size - 1) {
                        currentPairIndex++
                    } else {
                        // Game finished, go back to main screen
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
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = imageUrl,
            contentDescription = if (isAi) "AI Image" else "Real Image",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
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

