package com.cheervinsky.isitai

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.Bundle
import android.net.Uri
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
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.border
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.cheervinsky.isitai.R
import com.cheervinsky.isitai.ui.theme.IsitaiTheme
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import com.google.android.gms.ads.MobileAds
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import android.view.ViewGroup
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.util.DebugLogger
import okhttp3.CertificatePinner
import okhttp3.OkHttpClient
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import java.security.SecureRandom

class MainActivity : ComponentActivity() {
    // Custom ImageLoader for Coil with relaxed SSL validation
    // This is needed to handle SSL certificate issues (e.g., system clock being off)
    val imageLoader by lazy {
        val trustAllCerts = arrayOf<TrustManager>(object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
        })
        
        val sslContext = SSLContext.getInstance("SSL")
        sslContext.init(null, trustAllCerts, SecureRandom())
        val sslSocketFactory = sslContext.socketFactory
        
        val okHttpClient = OkHttpClient.Builder()
            .sslSocketFactory(sslSocketFactory, trustAllCerts[0] as X509TrustManager)
            .hostnameVerifier { _, _ -> true }
            .build()
        
        ImageLoader.Builder(this)
            .okHttpClient(okHttpClient)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizePercent(0.02)
                    .build()
            }
            .build()
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Set language based on saved preference or device language
        val language = LanguageManager.getSavedLanguage(this)
        LanguageManager.updateLocale(this, language)

        // Initialize AdMob
        MobileAds.initialize(this) {}

        enableEdgeToEdge()
        setContent {
            IsitaiTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) {
                    AppContent()
                }
            }
        }
    }

    override fun attachBaseContext(newBase: Context?) {
        super.attachBaseContext(
            newBase?.let {
                val language = LanguageManager.getSavedLanguage(it)
                LanguageManager.updateLocale(it, language)
            } ?: newBase
        )
    }
}

/**
 * Helper function to get the appropriate font for body text
 * Always returns Roboto Slab for both English and Ukrainian
 */
@Composable
fun getTextFont(): FontFamily {
    // Always use Roboto Slab for body text in both languages
    return FontFamily(
        Font(R.font.roboto_slab, FontWeight.Normal)
    )
}

/**
 * Helper function to get the appropriate font for game titles based on current language
 * Returns DelaGothicOne for Ukrainian, Ultra for English
 */
@Composable
fun getTitleFont(): FontFamily {
    val context = LocalContext.current
    val currentLanguage = LanguageManager.getSavedLanguage(context)

    return if (currentLanguage == "uk") {
        // Ukrainian - use DelaGothicOne
        FontFamily(
            Font(R.font.dela_gothic_one_regular, FontWeight.Normal)
        )
    } else {
        // English - use Ultra
        FontFamily(
            Font(R.font.ultra_regular, FontWeight.Normal)
        )
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    var showOnboarding by remember { mutableStateOf(!OnboardingManager.isOnboardingShown(context)) }
    
    if (showOnboarding) {
        OnboardingScreen(
            onComplete = { showOnboarding = false }
        )
        return
    }
    
    MainScreen()
}

// Sound effect helper function
// Global state for sound effects mute - use mutableStateOf so Compose can track changes
var isSoundEffectsEnabledState = mutableStateOf(true)
var isSoundEffectsEnabled: Boolean
    get() = isSoundEffectsEnabledState.value
    set(value) { isSoundEffectsEnabledState.value = value }

fun playSoundEffect(context: Context, soundResId: Int) {
    if (!isSoundEffectsEnabled) return // Don't play if sound effects are muted
    try {
        val player = MediaPlayer.create(context, soundResId)
        player?.setOnCompletionListener { it.release() }
        player?.start()
    } catch (e: Exception) {
        android.util.Log.e("SoundEffect", "Error playing sound: ${e.message}", e)
    }
}

@Composable
fun MainScreen() {
    val context = LocalContext.current

    // Navigation state
    var showGame by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    // Sound button and player - defined BEFORE early returns to persist across navigation
    // Use a stable key to persist state across navigation
    var isSoundEnabled by remember(Unit) { mutableStateOf(false) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var wasPlayingBeforePause by remember { mutableStateOf(false) }
    var isAppInBackground by remember { mutableStateOf(false) }
    
    // List of MP3 resource IDs (from raw folder, hyphens converted to underscores)
    val soundResources = remember {
        listOf(
            R.raw.no_copyright_music_201745,
            R.raw.no_copyright_music_417477,
            R.raw.no_copyright_music_401732,
            R.raw.no_copyright_music_400925,
            R.raw.no_copyright_music_pop_423560,
            R.raw.no_copyright_music_349745,
            R.raw.no_copyright_music_fashion_life_240993,
            R.raw.main_events_no_copyright_music_449047,
            R.raw.pop_no_copyright_music_459778,
            R.raw.no_copyright_motivation_462233
        )
    }
    
    // Handle lifecycle events for background/foreground
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    // App going to background - stop ALL music and sounds completely
                    isAppInBackground = true
                    wasPlayingBeforePause = isSoundEnabled
                    try {
                        if (mediaPlayer != null) {
                            if (mediaPlayer?.isPlaying == true) {
                                mediaPlayer?.stop()
                            }
                            mediaPlayer?.release()
                            mediaPlayer = null
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("MainScreen", "Error stopping music: ${e.message}", e)
                        mediaPlayer = null
                    }
                    // Don't change isSoundEnabled state - keep the button state as is
                }
                Lifecycle.Event.ON_RESUME, Lifecycle.Event.ON_START -> {
                    // App coming to foreground - don't auto-resume, let user control it
                    // The music will resume automatically if isSoundEnabled is still true
                    // because LaunchedEffect(isSoundEnabled) will restart the music loop
                    isAppInBackground = false
                    wasPlayingBeforePause = false
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    
    // Cleanup MediaPlayer when composable is disposed
    DisposableEffect(Unit) {
        onDispose {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        }
    }
    
    // Play random sounds in a loop when enabled
    LaunchedEffect(isSoundEnabled, isAppInBackground) {
        if (!isSoundEnabled || isAppInBackground) {
            // Stop music if disabled or app is in background
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
            wasPlayingBeforePause = false
            if (isAppInBackground) {
                // Don't return, just wait until app comes back to foreground
                return@LaunchedEffect
            }
            return@LaunchedEffect
        }
        
        // Loop to play random sounds continuously
        while (isSoundEnabled && !isAppInBackground) {
            try {
                // Get random sound resource ID
                val randomSoundId = soundResources.random()
                
                // Release previous player
                mediaPlayer?.release()
                
                // Create and play new MediaPlayer
                val player = MediaPlayer.create(context, randomSoundId)
                if (player != null) {
                    mediaPlayer = player
                    player.start()
                    
                    // Wait for sound to finish (but check if app went to background)
                    while (player.isPlaying && isSoundEnabled && !isAppInBackground) {
                        delay(100)
                    }
                    
                    // If app went to background, stop and exit
                    if (isAppInBackground) {
                        player.stop()
                        player.release()
                        mediaPlayer = null
                        break
                    }
                    
                    // Small delay before next sound
                    if (isSoundEnabled && !isAppInBackground) {
                        delay(500)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("SoundButton", "Error playing sound: ${e.message}", e)
                if (!isAppInBackground) {
                    delay(1000) // Wait before retrying
                }
            }
        }
    }

    // State to hold the sphere divisions (1000 divisions: 25 rows × 40 columns)
    // CRITICAL: Load saved state synchronously - this MUST happen first and ONLY here
    var divisions by remember {
        // Load saved state synchronously - this is the ONLY place we load it
        val savedDivisions = PlanetPersistenceManager.loadDivisions(context)
        if (savedDivisions != null && savedDivisions.size == 1000) {
            // FIX: treat "colored" as ANY non-white division (not only exact pink/green matches)
            val hasColoredDivisions = savedDivisions.any {
                it.color.value != PlanetState.WHITE_COLOR.value
            }

            if (hasColoredDivisions) {
                // ALWAYS use saved state if it has colored divisions - never overwrite it
                // This preserves the exact percentage across app restarts
                mutableStateOf(savedDivisions)
            } else {
                // Saved state exists but is all white (corrupted) - re-initialize
                val initialized = PlanetState.initializePlanet(createDefaultDivisions())
                PlanetPersistenceManager.saveDivisions(context, initialized)
                mutableStateOf(initialized)
            }
        } else {
            // Only initialize if NO saved state exists or it's invalid
            val initialized = PlanetState.initializePlanet(createDefaultDivisions())
            // Save immediately so it persists
            PlanetPersistenceManager.saveDivisions(context, initialized)
            mutableStateOf(initialized)
        }
    }

    // Track previous divisions to detect changes - initialize with current divisions
    var previousDivisions by remember { mutableStateOf(divisions) }

    // Save divisions whenever they change - save immediately
    LaunchedEffect(divisions) {
        if (divisions != previousDivisions && divisions.size == 1000) {
            // Save immediately on every change - this is critical for persistence
            // Use commit() to ensure synchronous write
            PlanetPersistenceManager.saveDivisions(context, divisions)
            previousDivisions = divisions
        }
    }

    // Continuously save the state (every 100ms) to ensure it's always persisted
    // This is critical - saves happen very frequently to prevent data loss
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(100) // Save every 100ms for maximum persistence
            if (divisions.size == 1000) {
                // Save current state periodically - this ensures state survives app kills
                // This is the safety net that ensures state is always saved
                PlanetPersistenceManager.saveDivisions(context, divisions)
            }
        }
    }

    if (showSettings) {
        SettingsScreen(
            onBack = { showSettings = false }
        )
        return
    }

    // Check for victory/defeat conditions
    val pinkPercentage = PlanetState.getPinkPercentage(divisions)
    val greenPercentage = PlanetState.getGreenPercentage(divisions)
    var showVictoryDefeatScreen by remember { mutableStateOf(false) }
    var isVictory by remember { mutableStateOf(false) } // true = user won, false = AI won
    
    // Check if planet reached 100% pink or 100% green
    LaunchedEffect(pinkPercentage, greenPercentage) {
        if (pinkPercentage >= 100 && !showVictoryDefeatScreen) {
            // AI won - show defeat screen
            showVictoryDefeatScreen = true
            isVictory = false
        } else if (greenPercentage >= 100 && !showVictoryDefeatScreen) {
            // User won - show victory screen
            showVictoryDefeatScreen = true
            isVictory = true
        }
    }
    
    // Show victory/defeat screen if condition is met
    if (showVictoryDefeatScreen) {
        VictoryDefeatScreen(
            isVictory = isVictory,
            onDismiss = {
                // Reset planet to initial state (25% green, 25% pink)
                val resetDivisions = PlanetState.initializePlanet(createDefaultDivisions())
                divisions = resetDivisions
                previousDivisions = resetDivisions
                PlanetPersistenceManager.saveDivisions(context, resetDivisions)
                showVictoryDefeatScreen = false
            }
        )
        return
    }

    if (showGame) {
        GameScreen(
            onBack = { showGame = false },
            onAnswerResult = { isCorrect ->
                // Update planet based on answer result - use current divisions value
                val color = if (isCorrect) {
                    PlanetState.GREEN_COLOR
                } else {
                    PlanetState.PINK_COLOR
                }
                // Color 3 squares for correct answers, 1 square for wrong answers
                val squaresToColor = if (isCorrect) 3 else 1
                val (updated, _) = PlanetState.colorMultipleDivisions(divisions, color, count = squaresToColor)
                // CRITICAL: Save FIRST before updating state to ensure latest state is always saved
                // This prevents race conditions where periodic save might overwrite with older state
                if (updated.size == 1000) {
                    PlanetPersistenceManager.saveDivisions(context, updated)
                }
                // Then update state - this triggers LaunchedEffect which will also save
                divisions = updated
                previousDivisions = updated
            },
            planetPinkPercentage = pinkPercentage,
            planetGreenPercentage = greenPercentage,
            isMusicEnabled = isSoundEnabled,
            onMusicToggle = { isSoundEnabled = !isSoundEnabled },
            isSoundEffectsEnabled = isSoundEffectsEnabledState.value,
            onSoundEffectsToggle = { isSoundEffectsEnabled = !isSoundEffectsEnabled },
            onPauseMusic = { 
                // Turn off music button when audio game starts playing (if it was on)
                // This will stop the music through the normal music toggle mechanism
                if (isSoundEnabled) {
                    isSoundEnabled = false
                }
            },
            onResumeMusic = { wasMusicEnabled ->
                // Turn music back on when audio game stops playing (if it was on before)
                // This will resume the music through the normal music toggle mechanism
                if (wasMusicEnabled && !isSoundEnabled) {
                    isSoundEnabled = true
                }
            }
        )
        return
    }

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
            // Top AdMob banner - centered, positioned below status bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 2.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                AdMobBanner(
                    adUnitId = "ca-app-pub-9720598880619526/9033370494", // Top banner unit ID
                    modifier = Modifier
                        .width(320.dp)
                        .height(50.dp)
                )
            }
            
            // Sound effects state - read directly from global state
            // The global state is now a mutableStateOf, so Compose will track changes
            val isSoundEffectsEnabled = com.cheervinsky.isitai.isSoundEffectsEnabledState
            
            // Top header section - fixed height, no spacing
            TopHeader(
                onSettingsClick = { showSettings = true },
                isSoundEnabled = isSoundEnabled,
                onSoundToggle = { isSoundEnabled = !isSoundEnabled },
                isSoundEffectsEnabled = isSoundEffectsEnabled.value,
                onSoundEffectsToggle = { 
                    // Toggle global state directly
                    com.cheervinsky.isitai.isSoundEffectsEnabled = !com.cheervinsky.isitai.isSoundEffectsEnabled
                }
            )

            // Sphere view - positioned right under the logo with no spacing
            // Using fillMaxWidth and fillMaxHeight to take remaining space
            var showPhrasePopup by remember { mutableStateOf(false) }
            var phrasePopupText by remember { mutableStateOf("") }
            var phrasePopupPosition by remember { mutableStateOf<Offset?>(null) }
            var sphereBoxSize by remember { mutableStateOf(IntSize.Zero) }
            
            Box(
                modifier = Modifier
                    .weight(1f)
                    .onSizeChanged { size ->
                        sphereBoxSize = size
                    }
            ) {
                SphereView(
                    modifier = Modifier.fillMaxSize(),
                    divisions = divisions,
                    onDivisionClick = { row, col ->
                        // Play click sound
                        playSoundEffect(context, R.raw.keyboard_click_327728)
                        // Get random phrase based on language
                        val language = LanguageManager.getSavedLanguage(context)
                        val phrase = PlanetPhrases.getRandomPhrase(language)
                        phrasePopupText = phrase
                        showPhrasePopup = true
                        // Calculate approximate position near the tapped division
                        // Position it near the center of the sphere area
                        phrasePopupPosition = Offset(
                            sphereBoxSize.width / 2f,
                            sphereBoxSize.height * 0.3f // Position in upper part of sphere area
                        )
                    }
                )
                
                // Show phrase popup
                if (showPhrasePopup && phrasePopupPosition != null) {
                    PlanetPhrasePopup(
                        text = phrasePopupText,
                        position = phrasePopupPosition!!,
                        onDismiss = { showPhrasePopup = false }
                    )
                }
            }

            // Pink percentage text with share button - exactly right below the planet
            val textFont = getTextFont()
            val pinkPercentage = PlanetState.getPinkPercentage(divisions)
            val greenPercentage = PlanetState.getGreenPercentage(divisions)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .offset(y = (-16).dp)
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Share button on the left
                IconButton(
                    onClick = {
                        // Play click sound
                        playSoundEffect(context, R.raw.keyboard_click_327728)
                        // Get localized share message with percentages and app name
                        val shareText = context.getString(
                            R.string.share_message,
                            pinkPercentage,
                            greenPercentage,
                            "Is it AI?"
                        )
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.share_via)))
                    },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = stringResource(R.string.share),
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                
                // Percentage text
                Text(
                    text = stringResource(R.string.planet_conquered, pinkPercentage),
                    color = Color.White,
                    fontSize = 16.sp,
                    fontFamily = textFont,
                    textAlign = TextAlign.Center
                )
            }

            // Save the planet button - positioned above the banner
            SavePlanetButton(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 48.dp)
                    .padding(bottom = 16.dp),
                onStartGame = { showGame = true }
            )

            // AdMob banner at the bottom - above navigation bar
            AdMobBanner(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
            )
        }
    }
}

@Composable
fun TopHeader(
    onSettingsClick: () -> Unit = {},
    isSoundEnabled: Boolean = false,
    onSoundToggle: () -> Unit = {},
    isSoundEffectsEnabled: Boolean = true,
    onSoundEffectsToggle: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 0.dp)
    ) {
        // Centered logo - 30% bigger again
        Image(
            painter = painterResource(id = R.drawable.isitai_icon_logo),
            contentDescription = "Is it AI Logo",
            modifier = Modifier
                .size(203.dp)
                .align(Alignment.Center)
        )

        // Sound buttons on the left side - stacked vertically
        val context = LocalContext.current
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Music button
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clickable(onClick = {
                        playSoundEffect(context, R.raw.keyboard_click_327728)
                        onSoundToggle()
                    }),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isSoundEnabled) "🔊" else "🔇",
                    fontSize = 24.sp
                )
            }
            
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
                    fontSize = 24.sp
                )
            }
        }

        // Settings icon on the right - using Box instead of IconButton to avoid default padding
        val contextForSettings = LocalContext.current
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(40.dp)
                .clickable(onClick = {
                    playSoundEffect(contextForSettings, R.raw.keyboard_click_327728)
                    onSettingsClick()
                }),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.settings_button),
                contentDescription = "Settings",
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun PlanetPhrasePopup(
    text: String,
    position: Offset,
    onDismiss: () -> Unit
) {
    val robotoSlabFont = FontFamily(
        Font(R.font.roboto_slab, FontWeight.Normal)
    )
    
    // Animation states for beautiful entrance
    var isVisible by remember { mutableStateOf(false) }
    
    // Trigger animation when popup appears
    LaunchedEffect(Unit) {
        isVisible = true
    }
    
    // Auto-dismiss after 4 seconds
    LaunchedEffect(text) {
        kotlinx.coroutines.delay(4000)
        isVisible = false
        kotlinx.coroutines.delay(300) // Wait for fade out animation
        onDismiss()
    }
    
    val coroutineScope = rememberCoroutineScope()
    
    // Popup scale animation (starts small, bounces to full size)
    val popupScale by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0.7f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "popup_scale"
    )
    
    // Popup alpha animation
    val popupAlpha by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = tween(
            durationMillis = 250,
            easing = FastOutSlowInEasing
        ),
        label = "popup_alpha"
    )
    
    // Subtle rotation animation for playful effect
    val popupRotation by animateFloatAsState(
        targetValue = if (isVisible) 0f else -5f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "popup_rotation"
    )
    
    // Center the popup on the screen with beautiful animations (no overlay)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = {
                isVisible = false
                coroutineScope.launch {
                    delay(300)
                    onDismiss()
                }
            }),
        contentAlignment = Alignment.Center
    ) {
        // Popup with beautiful animations - 100% opacity
        Box(
            modifier = Modifier
                .scale(popupScale)
                .alpha(popupAlpha)
                .rotate(popupRotation)
                .background(
                    color = Color(0xFF1A1A1A), // 100% opacity - no transparency
                    shape = RoundedCornerShape(16.dp)
                )
                .border(
                    width = 2.dp,
                    color = Color(0xFF463775),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(16.dp)
                .clickable(onClick = {
                    isVisible = false
                    coroutineScope.launch {
                        delay(300)
                        onDismiss()
                    }
                }),
        ) {
    Text(
                text = text,
                fontFamily = robotoSlabFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = Color.White,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp,
                modifier = Modifier.widthIn(max = 280.dp)
            )
        }
    }
}

@Composable
fun SavePlanetButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onStartGame: () -> Unit = {}
) {
    val titleFont = getTitleFont()
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "button_scale"
    )
    val backgroundColor by animateFloatAsState(
        targetValue = if (isPressed) 0.85f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "button_alpha"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .background(
                color = Color(0xFF1A0F3D).copy(alpha = backgroundColor), // Dark purple button color with animation
                shape = RoundedCornerShape(50.dp) // More rounded, oval-like shape
            )
            .clickable(
                onClick = {
                    isPressed = true
                    playSoundEffect(context, R.raw.keyboard_click_327728)
                    onStartGame()
                    // Reset after animation
                    coroutineScope.launch {
                        delay(200)
                        isPressed = false
                    }
                }
            )
            .padding(vertical = 16.dp, horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.save_the_planet),
            fontFamily = titleFont,
            fontSize = 22.sp,
            fontWeight = FontWeight.Normal,
            color = Color.White,
            textAlign = TextAlign.Center,
            lineHeight = 26.sp
        )
    }
}

@Composable
fun VictoryDefeatScreen(
    isVictory: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val language = LanguageManager.getSavedLanguage(context)
    val robotoSlabFont = FontFamily(
        Font(R.font.roboto_slab, FontWeight.Normal)
    )
    val titleFont = getTitleFont()
    
    // Video filename based on victory/defeat
    val videoFilename = if (isVictory) {
        "unicorn_lost.mp4" // User won, unicorn lost
    } else {
        "unicorn_won.mp4" // AI won, unicorn won
    }
    
    // Text based on victory/defeat and language
    val messageText = if (isVictory) {
        if (language == "uk") {
            "Ви перемогли і захистили планету!\nАле ШІ ніколи не зупиняється,\nі вам потрібно знову почати захищати гру!"
        } else {
            "You won and protected the planet!\nBut AI never stops,\nand you need to start protecting the game again!"
        }
    } else {
        if (language == "uk") {
            "На жаль, ШІ виграв гру\nі захопив планету.\nВи повинні спробувати ще раз,\nщоб захистити її."
        } else {
            "Unfortunately, AI won the game\nand conquered the planet.\nYou should take another chance\nto protect it."
        }
    }
    
    // ExoPlayer state
    var player by remember { mutableStateOf<ExoPlayer?>(null) }
    
    // Create player inside LaunchedEffect
    LaunchedEffect(videoFilename) {
        // Release old player if exists
        player?.release()
        
        android.util.Log.d("VictoryDefeatScreen", "Creating player for video: $videoFilename")
        
        val newPlayer = ExoPlayer.Builder(context)
            .build()
            .apply {
                // Asset file - load from assets folder using asset:// URI
                val assetUri = android.net.Uri.parse("asset:///$videoFilename")
                val mediaItem = MediaItem.fromUri(assetUri)
                // Use DefaultDataSourceFactory which handles assets automatically
                val dataSourceFactory = androidx.media3.datasource.DefaultDataSource.Factory(context)
                val mediaSourceFactory = ProgressiveMediaSource.Factory(dataSourceFactory)
                val mediaSource = mediaSourceFactory.createMediaSource(mediaItem)
                setMediaSource(mediaSource)
                
                // Mute audio - set volume to 0
                volume = 0f
                
                // Add error listener for debugging
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        android.util.Log.e("VictoryDefeatScreen", "ExoPlayer error: ${error.message}", error)
                    }
                    
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        val stateName = when(playbackState) {
                            Player.STATE_IDLE -> "IDLE"
                            Player.STATE_BUFFERING -> "BUFFERING"
                            Player.STATE_READY -> "READY"
                            Player.STATE_ENDED -> "ENDED"
                            else -> "UNKNOWN"
                        }
                        android.util.Log.d("VictoryDefeatScreen", "Playback state: $stateName ($playbackState)")
                        // Ensure video starts playing immediately when ready
                        if (playbackState == Player.STATE_READY && !isPlaying) {
                            play()
                        }
                    }
                    
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        android.util.Log.d("VictoryDefeatScreen", "Is playing: $isPlaying")
                    }
                })
                
                prepare()
                playWhenReady = true
                repeatMode = Player.REPEAT_MODE_ONE // Loop the video
            }
        player = newPlayer
        android.util.Log.d("VictoryDefeatScreen", "Player created successfully for: $videoFilename")
    }
    
    // Cleanup player when composable is disposed
    DisposableEffect(Unit) {
        onDispose {
            android.util.Log.d("VictoryDefeatScreen", "Disposing player for: $videoFilename")
            player?.release()
            player = null
        }
    }
    
    // Black screen with video positioned like in onboarding
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Video player - positioned like in onboarding (full width, centered, proper height)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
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
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                            }
                        },
                        update = { view ->
                            if (view.player != exoPlayer) {
                                view.player = exoPlayer
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } ?: run {
                    // Show loading text if player is not ready
                    Text(
                        text = "Loading video...",
                        color = Color.White,
                        fontFamily = robotoSlabFont,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
            
            // Text right under the video
            Text(
                text = messageText,
                fontFamily = robotoSlabFont,
                fontSize = 18.sp,
                fontWeight = FontWeight.Normal,
                color = Color.White,
                textAlign = TextAlign.Center,
                lineHeight = 26.sp,
                modifier = Modifier
                    .padding(top = 24.dp)
                    .fillMaxWidth()
            )
            
            // "Keep protecting the world" button
            val coroutineScope = rememberCoroutineScope()
            var isPressed by remember { mutableStateOf(false) }
            val scale by animateFloatAsState(
                targetValue = if (isPressed) 0.92f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "button_scale"
            )
            val backgroundColor by animateFloatAsState(
                targetValue = if (isPressed) 0.85f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "button_alpha"
            )
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 32.dp)
                    .padding(horizontal = 48.dp)
                    .scale(scale)
                    .background(
                        color = Color(0xFF1A0F3D).copy(alpha = backgroundColor),
                        shape = RoundedCornerShape(50.dp)
                    )
                    .clickable(
                        onClick = {
                            isPressed = true
                            playSoundEffect(context, R.raw.keyboard_click_327728)
                            onDismiss()
                            coroutineScope.launch {
                                delay(200)
                                isPressed = false
                            }
                        }
                    )
                    .padding(vertical = 16.dp, horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.keep_protecting_world),
                    fontFamily = titleFont,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    lineHeight = 24.sp
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    IsitaiTheme {
        MainScreen()
    }
}
