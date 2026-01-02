package com.cheervinsky.isitai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cheervinsky.isitai.R
import com.cheervinsky.isitai.ui.theme.IsitaiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            IsitaiTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) {
                    MainScreen()
                }
            }
        }
    }
}

@Composable
fun MainScreen() {
    // State to hold the sphere divisions (1000 divisions: 25 rows × 40 columns)
    var divisions by remember {
        mutableStateOf(
            createDefaultDivisions().colorPercentage(0.3f, Color(0xFF2DE7A7))
        )
    }
    
    // Example: To change a division's color, use:
    // divisions = divisions.updateDivisionColor(row = 5, col = 3, color = Color.Red)
    // This will update the division at row 5, column 3 to red color
    // 
    // To color a percentage of divisions:
    // divisions = divisions.colorPercentage(0.3f, Color(0xFF2DE7A7)) // 30% with color #2DE7A7
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF000000), // Black at top
                        Color(0xFF463775)  // Dark purple at bottom
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Top header section
            TopHeader()
            
            // Sphere view - positioned right under the logo with no spacing
            SphereView(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                divisions = divisions
            )
            
            // Save the planet button
            SavePlanetButton(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 48.dp, vertical = 16.dp)
                    .padding(bottom = 24.dp) // Space for bottom navigation bar
            )
        }
    }
}

@Composable
fun TopHeader() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Centered logo
        Image(
            painter = painterResource(id = R.drawable.isitai_icon_logo),
            contentDescription = "Is it AI Logo",
            modifier = Modifier
                .size(200.dp)
                .align(Alignment.Center)
        )
        
        // Settings icon on the right
        IconButton(
            onClick = { /* TODO: Open settings */ },
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Image(
                painter = painterResource(id = R.drawable.settings_button),
                contentDescription = "Settings",
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
fun SavePlanetButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val ultraFont = FontFamily(
        Font(R.font.ultra_regular, FontWeight.Normal)
    )
    
    Box(
        modifier = modifier
            .background(
                color = Color(0xFF1A0F3D), // Dark purple button color
                shape = RoundedCornerShape(50.dp) // More rounded, oval-like shape
            )
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp, horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Save the\nplanet",
            fontFamily = ultraFont,
            fontSize = 22.sp,
            fontWeight = FontWeight.Normal,
            color = Color.White,
            textAlign = TextAlign.Center,
            lineHeight = 26.sp
        )
    }
}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    IsitaiTheme {
        MainScreen()
    }
}