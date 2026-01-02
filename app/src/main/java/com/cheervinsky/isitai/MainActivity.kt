package com.cheervinsky.isitai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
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
        SphereView(
            modifier = Modifier.fillMaxSize(),
            divisions = divisions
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