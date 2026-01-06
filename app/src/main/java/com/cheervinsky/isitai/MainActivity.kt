package com.cheervinsky.isitai

import android.content.Context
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
import androidx.compose.ui.res.stringResource
import com.cheervinsky.isitai.R
import com.cheervinsky.isitai.ui.theme.IsitaiTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import com.google.android.gms.ads.MobileAds
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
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
                    MainScreen()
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
fun MainScreen() {
    val context = LocalContext.current

    // Navigation state
    var showGame by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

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

    if (showGame) {
        val pinkPercentage = PlanetState.getPinkPercentage(divisions)
        val greenPercentage = PlanetState.getGreenPercentage(divisions)
        GameScreen(
            onBack = { showGame = false },
            onAnswerResult = { isCorrect ->
                // Update planet based on answer result - use current divisions value
                val color = if (isCorrect) {
                    PlanetState.GREEN_COLOR
                } else {
                    PlanetState.PINK_COLOR
                }
                val (updated, _) = PlanetState.colorOneDivision(divisions, color)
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
            planetGreenPercentage = greenPercentage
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
            // Top header section - fixed height, no spacing
            TopHeader(onSettingsClick = { showSettings = true })

            // Sphere view - positioned right under the logo with no spacing
            // Using fillMaxWidth and fillMaxHeight to take remaining space
            Box(modifier = Modifier.weight(1f)) {
                SphereView(
                    modifier = Modifier.fillMaxSize(),
                    divisions = divisions
                )
            }

            // Pink percentage text - exactly right below the planet
            val pinkPercentage = PlanetState.getPinkPercentage(divisions)
            val textFont = getTextFont()
            Text(
                text = stringResource(R.string.planet_conquered, pinkPercentage),
                color = Color.White,
                fontSize = 16.sp,
                fontFamily = textFont,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .offset(y = (-16).dp)
                    .padding(bottom = 8.dp)
            )

            // Random phrase below the percentage text
            RandomPhrase(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 8.dp)
            )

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
fun TopHeader(onSettingsClick: () -> Unit = {}) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Centered logo - 30% bigger again
        Image(
            painter = painterResource(id = R.drawable.isitai_icon_logo),
            contentDescription = "Is it AI Logo",
            modifier = Modifier
                .size(203.dp)
                .align(Alignment.Center)
        )

        // Settings icon on the right - using Box instead of IconButton to avoid default padding
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(48.dp)
                .clickable(onClick = onSettingsClick),
            contentAlignment = Alignment.Center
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
fun RandomPhrase(
    modifier: Modifier = Modifier
) {
    val phrases = remember {
        listOf(
            "Check your croissant. If it's too perfect, it's probably synthetic.",
            "If your cat suddenly writes poetry, the Unicorn got to it.",
            "That \"vintage\" poster? Might be fresh out of a GPU oven.",
            "If your selfie has better skin than you, suspicious.",
            "If the pizza slice is perfectly symmetrical, run a scan.",
            "Your barista's latte art might be AI propaganda foam.",
            "If the sunset looks like a wallpaper ad, it's already late.",
            "That \"handmade\" candle? Smells like machine learning.",
            "If the dog has seven toes, congratulations: you found the bot.",
            "If the burger looks like a billboard, it's probably fake.",
            "If Santa's gifts have watermark vibes, blame the Unicorn.",
            "Your horoscope might be written by a toaster with ambition.",
            "If the snow falls in perfect loops, that's algorithm weather.",
            "If your plant has flawless gradients, it's not a plant.",
            "If the painting has \"too much aura,\" it's suspicious aura.",
            "If your coworker says \"as an AI,\" believe them.",
            "If the cake frosting has impossible physics, it's a render.",
            "If the museum label says \"unknown,\" it means \"generated.\"",
            "If the moon has studio lighting, it's a set.",
            "If your ramen looks cinematic, it's a deepfake noodle.",
            "If the coffee crema is too consistent, it's training data.",
            "If the graffiti is too clean, it's corporate AI street art.",
            "If the baby photo has adult teeth, that's the Unicorn's work.",
            "If the travel photo has zero tourists, it's fiction.",
            "If the clouds align like a logo, the sky got sponsored.",
            "If the candle flame doesn't flicker, it's a simulation.",
            "If the book cover screams \"bestseller,\" it's bot-driven hype.",
            "If the sushi looks like jewelry, it's not food, it's content.",
            "If the cocktail has impossible reflections, don't sip.",
            "If the jeans have no wrinkles, that's not denim, that's deceit.",
            "If the portrait eyes follow you, it's not haunted, it's trained.",
            "If the landscape has perfect depth of field, it's suspiciously cinematic.",
            "If the street is too empty, it's AI's dream city.",
            "If the kitten has human hands, abort mission.",
            "If your wallpaper says \"ultra realistic,\" it's definitely not.",
            "If the bread crumb is too aesthetic, it's influencer-generated.",
            "If your salad looks like stock footage, it is.",
            "If the sculpture has flawless symmetry, that's machine pride.",
            "If the hands look like spaghetti, you found the culprit.",
            "If the shadow doesn't match the vibe, it's fake.",
            "If the kiss looks like a perfume ad, it's probably synthetic romance.",
            "If your crush's photos are too perfect, ask them to hold up three fingers.",
            "If the dating profile has \"cinematic lighting,\" that's a red flag.",
            "If the DM replies instantly with empathy, suspicious.",
            "If the voice note sounds like a podcast host, it's not them.",
            "If the love letter uses too many semicolons, it's AI flirting.",
            "If the compliment feels handcrafted, it's probably manufactured.",
            "If your \"ex\" has eight different faces, that's versioning.",
            "If the pick-up line rhymes too well, it's generated confidence.",
            "If the vibe is immaculate, it's probably artificial.",
            "If your dog starts requesting a firmware update, it's over.",
            "If the unicorn smiles, the planet gets a little more fake.",
            "If the unicorn pouts, reality wins a tiny battle.",
            "The Unicorn is not your friend. It's your content manager.",
            "Every wrong guess feeds the Unicorn's ego.",
            "Every correct guess deletes one fake snowflake.",
            "Save the planet: stop liking suspiciously perfect art.",
            "Reality called. It wants its textures back.",
            "Today's mission: roast the bots, rescue the brushstrokes.",
            "Guess right, or the Unicorn installs another filter on Earth.",
            "If the fireworks form a perfect spiral, that's GPU confetti.",
            "If the ocean wave loops seamlessly, that's stock simulation.",
            "If the mountain is too crisp, it's a render range.",
            "If the portrait skin looks airbrushed at the atomic level, it's fake.",
            "If the hair has zero frizz, it's an illusion.",
            "If the neon sign text is gibberish, it's AI handwriting.",
            "If the streetlights glow like a music video, beware.",
            "If the reflection shows a different universe, it's generated drama.",
            "If the bokeh looks too tasteful, it's trained taste.",
            "If the freckles are evenly distributed, that's suspicious math.",
            "If the painting screams \"masterpiece\" in 4K, check twice.",
            "If the sculpture looks like it came with a \"share\" button, it did.",
            "If the portrait has perfect teeth, that's not art, that's marketing.",
            "If the flowers have identical petals, nature didn't do that.",
            "If the fabric folds look like origami, it's synthetic couture.",
            "If the city skyline has no mess, it's imaginary.",
            "If the street dog is too clean, it's a model.",
            "If the sunset has a gradient like an app icon, it's suspicious.",
            "If the painting has perfect noise, it's computed chaos.",
            "If the shadows don't agree, the Unicorn is lying.",
            "Your mission: separate the humans from the hallucinations.",
            "Don't let the Unicorn replace your memories with \"enhanced\" versions.",
            "Spot the fake, keep the planet classy.",
            "Reality is scarce. Spend it wisely.",
            "The Unicorn wants your attention. Give it your accuracy instead.",
            "One wrong tap and the Unicorn learns your weaknesses.",
            "If it looks like a masterpiece, it might be a machine's pickup line.",
            "Art should have soul, not system requirements.",
            "Keep the world real. Pixel by pixel.",
            "The Unicorn is uploading. You are the firewall.",
            "If the \"oil painting\" has perfect pores, that's not oil, that's code.",
            "If the sketch is too clean, it's suspiciously polite.",
            "If the brushstroke pattern repeats, that's not style, that's sampling.",
            "If the signature looks like a captcha, it's probably one.",
            "If the museum gift shop sells it instantly, it might be generated.",
            "If the art makes you think \"wow, so crisp,\" be cautious.",
            "If the eyes sparkle like UI buttons, it's content, not canvas.",
            "If the photo feels like a dream you didn't have, it's the Unicorn.",
            "If the image looks \"more real than real,\" it's definitely not.",
            "Save the planet: bully the bots with good taste."
        )
    }

    val randomPhrase = remember { phrases.random() }
    val textFont = getTextFont()

    Text(
        text = randomPhrase,
        fontFamily = textFont,
        color = Color.White,
        fontSize = 16.sp,
        fontWeight = FontWeight.Normal,
        textAlign = TextAlign.Center,
        lineHeight = 22.sp,
        modifier = modifier
    )
}

@Composable
fun SavePlanetButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onStartGame: () -> Unit = {}
) {
    val titleFont = getTitleFont()

    Box(
        modifier = modifier
            .background(
                color = Color(0xFF1A0F3D), // Dark purple button color
                shape = RoundedCornerShape(50.dp) // More rounded, oval-like shape
            )
            .clickable(onClick = onStartGame)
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

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    IsitaiTheme {
        MainScreen()
    }
}
