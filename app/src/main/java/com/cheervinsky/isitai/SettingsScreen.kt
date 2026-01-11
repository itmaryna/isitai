package com.cheervinsky.isitai

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cheervinsky.isitai.R

@Composable
fun SettingsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val currentLanguage = remember { LanguageManager.getSavedLanguage(context) }
    var selectedLanguage by remember { mutableStateOf(currentLanguage) }
    
    // Always use Roboto Slab for body text in both languages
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
            // Header with back button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Text(
                    text = "Settings",
                    fontFamily = robotoSlabFont,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            
            // Language selection
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                Text(
                    text = "Language",
                    fontFamily = robotoSlabFont,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                
                LanguageManager.getAvailableLanguages().forEach { (code, name) ->
                    LanguageOption(
                        languageName = name,
                        isSelected = selectedLanguage == code,
                        onClick = {
                            selectedLanguage = code
                            LanguageManager.saveLanguage(context, code)
                            // Restart activity to apply language change
                            (context as? android.app.Activity)?.recreate()
                        },
                        fontFamily = robotoSlabFont
                    )
                }
            }
            
            // Terms and Privacy Policy section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                Text(
                    text = stringResource(R.string.terms_and_privacy_policy),
                    fontFamily = robotoSlabFont,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                
                LanguageOption(
                    languageName = stringResource(R.string.view_terms_and_privacy_policy),
                    isSelected = false,
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://itmaryna.github.io/isitaipolicyterms.html"))
                        context.startActivity(intent)
                    },
                    fontFamily = robotoSlabFont
                )
            }
        }
    }
}

@Composable
fun LanguageOption(
    languageName: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    fontFamily: FontFamily
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .background(
                color = if (isSelected) Color(0xFF463775) else Color(0xFF1D1630),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Text(
            text = languageName,
            fontFamily = fontFamily,
            fontSize = 18.sp,
            color = Color.White,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

