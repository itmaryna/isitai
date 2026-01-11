package com.cheervinsky.isitai

import android.view.ViewGroup
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import kotlin.math.abs
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.cheervinsky.isitai.R
import okhttp3.OkHttpClient
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

data class OnboardingSlide(
    val text: String,
    val showIcon: Boolean = false,
    val videoUrl: String? = null, // Can be asset filename or full URL
    val videoPosition: VideoPosition = VideoPosition.BelowText
)

enum class VideoPosition {
    AboveText,
    ReplaceIcon,
    BelowText
}

fun getVideoUrl(context: android.content.Context, filename: String): String {
    // Return just the filename - we'll handle asset loading in the player
    // The filename will be used to load from assets folder
    return filename
}

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val language = LanguageManager.getSavedLanguage(context)
    
    val robotoSlabFont = FontFamily(
        Font(R.font.roboto_slab, FontWeight.Normal)
    )
    
    val slides = remember(language, context) {
        if (language == "uk") {
            listOf(
                OnboardingSlide("Світ перейшов під нове керівництво."),
                OnboardingSlide(
                    "ШІ захоплює планету.\nТихо.\nЕфективно.",
                    videoUrl = getVideoUrl(context, "20260105_0030_New Video_storyboard_01ke5nhvvwfv38jf5rwpm10v24.mp4"),
                    videoPosition = VideoPosition.BelowText
                ),
                OnboardingSlide(
                    "Злий ШІ-Єдиноріг поширює синтетичний хаос на все, що ти бачиш.",
                    showIcon = false,
                    videoUrl = getVideoUrl(context, "20260107_1740_New Video_simple_compose_01kecn8gwbeg6rkhjr1y32yrch.mp4"),
                    videoPosition = VideoPosition.ReplaceIcon
                ),
                OnboardingSlide("Ти — останній людський файрвол."),
                OnboardingSlide("Твоя місія: викрий підробку.\nЗахисти справжнє."),
                OnboardingSlide("Кожен раунд: виріши, що створив ШІ…\nа що — реальне."),
                OnboardingSlide("Кожна помилка підживлює вторгнення."),
                OnboardingSlide(
                    "Програш = планета стає рожевою.",
                    videoUrl = getVideoUrl(context, "20260104_2255_New Video_storyboard_01ke5g4t8ef6hbrz8c25ppsg1r.mp4"),
                    videoPosition = VideoPosition.BelowText
                ),
                OnboardingSlide("Перемога = ти повертаєш її в зелений."),
                OnboardingSlide("Починай зараз.\nРеальність сама себе не врятує.", showIcon = false)
            )
        } else {
            listOf(
                OnboardingSlide("The world is under new management."),
                OnboardingSlide(
                    "AI is conquering the planet.\nQuietly.\nEfficiently.",
                    videoUrl = getVideoUrl(context, "20260105_0030_New Video_storyboard_01ke5nhvvwfv38jf5rwpm10v24.mp4"),
                    videoPosition = VideoPosition.BelowText
                ),
                OnboardingSlide(
                    "An evil AI Unicorn is spreading synthetic chaos across everything you see.",
                    showIcon = false,
                    videoUrl = getVideoUrl(context, "20260107_1740_New Video_simple_compose_01kecn8gwbeg6rkhjr1y32yrch.mp4"),
                    videoPosition = VideoPosition.ReplaceIcon
                ),
                OnboardingSlide("You're the last human firewall."),
                OnboardingSlide("Your mission: spot the fake.\nProtect what's real."),
                OnboardingSlide("Each round: decide what's AI…\nand what's real."),
                OnboardingSlide("Every mistake feeds the invasion."),
                OnboardingSlide(
                    "Lose = the planet turns pink",
                    videoUrl = getVideoUrl(context, "20260104_2255_New Video_storyboard_01ke5g4t8ef6hbrz8c25ppsg1r.mp4"),
                    videoPosition = VideoPosition.BelowText
                ),
                OnboardingSlide("Win = you push it back to green."),
                OnboardingSlide("Start now.\nReality won't save itself.", showIcon = false)
            )
        }
    }
    
    var currentPage by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = 0)
    val density = LocalDensity.current
    var screenWidth by remember { mutableIntStateOf(0) }
    
    // Calculate fade alpha and scale for slide 2 video based on scroll position
    // Use derivedStateOf to ensure it updates reactively during scrolling
    val videoAnimationState = remember {
        derivedStateOf {
            if (screenWidth > 0) {
                when {
                    // We're on slide 1 (index 0) and scrolling to slide 2
                    // As scrollOffset increases, alpha increases from 0 to 1, scale from 0.9 to 1.0
                    listState.firstVisibleItemIndex == 0 -> {
                        val progress = (listState.firstVisibleItemScrollOffset.toFloat() / screenWidth).coerceIn(0f, 1f)
                        Pair(progress, 0.9f + (progress * 0.1f)) // alpha, scale
                    }
                    // We're on slide 2 (index 1)
                    // When fully on slide 2, scrollOffset is 0, so alpha = 1, scale = 1.0
                    // When scrolling to slide 3, scrollOffset increases, so we fade out and scale down
                    // When scrolling back to slide 1, scrollOffset increases, so we fade out and scale down
                    listState.firstVisibleItemIndex == 1 -> {
                        val progress = 1f - (listState.firstVisibleItemScrollOffset.toFloat() / screenWidth).coerceIn(0f, 1f)
                        Pair(progress, 0.9f + (progress * 0.1f)) // alpha, scale
                    }
                    // We're past slide 2 - fade out completely
                    listState.firstVisibleItemIndex >= 2 -> Pair(0f, 0.9f)
                    // We're before slide 1
                    else -> Pair(0f, 0.9f)
                }
            } else {
                Pair(0f, 0.9f)
            }
        }
    }.value
    
    val videoFadeAlpha = videoAnimationState.first
    val videoScale = videoAnimationState.second
    
    LaunchedEffect(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) {
        val offset = listState.firstVisibleItemScrollOffset
        val itemWidth = screenWidth
        if (itemWidth > 0) {
            val threshold = itemWidth / 2
            currentPage = if (offset > threshold) {
                listState.firstVisibleItemIndex + 1
            } else {
                listState.firstVisibleItemIndex
            }.coerceIn(0, slides.size - 1)
        } else {
            currentPage = listState.firstVisibleItemIndex
        }
    }
    
    // ============================================================================
    // SLOW, CONTROLLED PAGING: One Swipe = One Slide, Slower Transitions
    // ============================================================================
    // This implementation provides:
    // 1. Slow, deliberate swiping - reduced velocity for more controlled movement
    // 2. One slide per swipe maximum
    // 3. Smooth, slower transitions between slides
    // 
    // TUNE SPEED: Adjust the velocityReductionFactor (line ~210)
    //   - Lower values (0.3-0.5): Much slower, more deliberate
    //   - Higher values (0.6-0.8): Faster but still controlled
    //   - Recommended: 0.4-0.5 for slow, controlled swiping
    // ============================================================================
    
    // Base snap behavior for snapping to slides
    val baseSnapBehavior = rememberSnapFlingBehavior(
        lazyListState = listState,
        snapPosition = SnapPosition.Center
    )
    
    // Custom FlingBehavior that reduces velocity to make swiping slower
    val slowFlingBehavior = remember(baseSnapBehavior) {
        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                // Reduce velocity significantly to make swiping slower and more controlled
                // TUNE THIS: Adjust between 0.3-0.6 for different speeds
                //   0.3 = very slow, deliberate swiping
                //   0.4 = slow, controlled (recommended)
                //   0.5 = moderate, still controlled
                //   0.6 = faster but still slower than default
                val velocityReductionFactor = 0.4f // TUNE THIS: Lower = slower swiping
                val reducedVelocity = initialVelocity * velocityReductionFactor
                
                // Use the base snap behavior but with reduced velocity
                // This ensures we still get proper snapping but with slower movement
                val scope = this@performFling
                return with(baseSnapBehavior) {
                    scope.performFling(reducedVelocity)
                }
            }
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { size ->
                screenWidth = size.width
            }
    ) {
        LazyRow(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            flingBehavior = slowFlingBehavior // Use slow fling behavior for controlled swiping
        ) {
            itemsIndexed(slides) { index, slide ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .width(with(density) { screenWidth.toDp() })
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp)
                            .then(
                                if (index == 1 && slide.videoUrl != null && slide.videoPosition == VideoPosition.AboveText) {
                                    Modifier.padding(top = 100.dp) // Move content down more on slide 2
                                } else {
                                    Modifier
                                }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (index == slides.size - 1) {
                            Box(
                                modifier = Modifier
                                    .background(
                                        color = Color(0xFF1A0F3D),
                                        shape = RoundedCornerShape(50.dp)
                                    )
                                    .clickable {
                                        OnboardingManager.setOnboardingShown(context)
                                        onComplete()
                                    }
                                    .padding(vertical = 16.dp, horizontal = 32.dp)
                            ) {
                                Text(
                                    text = if (language == "uk") {
                                        "Починай зараз. Реальність сама себе не врятує."
                                    } else {
                                        "Start now. Reality won't save itself."
                                    },
                                    fontFamily = robotoSlabFont,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            // Add spacer for video above text (video is positioned outside Column)
                            if (slide.videoUrl != null && slide.videoPosition == VideoPosition.AboveText) {
                                Spacer(modifier = Modifier.height(100.dp)) // Space for video positioning, moved down
                            }
                            
                            if (slide.showIcon && slide.videoUrl == null) {
                                Image(
                                    painter = painterResource(id = R.drawable.unicorn_icon),
                                    contentDescription = "Unicorn Icon",
                                    modifier = Modifier
                                        .size(120.dp)
                                        .padding(bottom = 32.dp)
                                )
                            } else if (slide.videoUrl != null && slide.videoPosition == VideoPosition.ReplaceIcon) {
                                // Calculate animation state for slide 3 video (index 2) - fade + scale when visible
                                val slide3Animation = remember {
                                    derivedStateOf {
                                        if (screenWidth > 0 && index == 2) {
                                            when {
                                                listState.firstVisibleItemIndex == 1 -> {
                                                    val progress = (listState.firstVisibleItemScrollOffset.toFloat() / screenWidth).coerceIn(0f, 1f)
                                                    Pair(progress, 0.9f + (progress * 0.1f)) // alpha, scale
                                                }
                                                listState.firstVisibleItemIndex == 2 -> {
                                                    val progress = 1f - (listState.firstVisibleItemScrollOffset.toFloat() / screenWidth).coerceIn(0f, 1f)
                                                    Pair(progress, 0.9f + (progress * 0.1f)) // alpha, scale
                                                }
                                                listState.firstVisibleItemIndex == 2 -> Pair(1f, 1f)
                                                else -> Pair(0f, 0.9f)
                                            }
                                        } else if (index == 2) Pair(1f, 1f) else Pair(0f, 0.9f)
                                    }
                                }.value
                                
                                OnboardingVideoPlayer(
                                    videoUrl = slide.videoUrl,
                                    isVisible = index == currentPage,
                                    modifier = Modifier
                                        .fillMaxWidth() // Full phone width - edge to edge
                                        .height(300.dp) // Same size as step 2 video
                                        .padding(bottom = 32.dp)
                                        .graphicsLayer {
                                            alpha = slide3Animation.first
                                            scaleX = slide3Animation.second
                                            scaleY = slide3Animation.second
                                        }
                                )
                            }
                            
                            Text(
                                text = slide.text,
                                fontFamily = robotoSlabFont,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                lineHeight = 32.sp,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            
                            if (slide.videoUrl != null && slide.videoPosition == VideoPosition.BelowText) {
                                // Calculate animation state for videos below text (slide 2 index 1, slide 8 index 7) - fade + scale when visible
                                val belowTextAnimation = remember {
                                    derivedStateOf {
                                        if (screenWidth > 0 && (index == 1 || index == 7)) {
                                            when {
                                                // Slide 2 (index 1) animations
                                                index == 1 && listState.firstVisibleItemIndex == 0 -> {
                                                    val progress = (listState.firstVisibleItemScrollOffset.toFloat() / screenWidth).coerceIn(0f, 1f)
                                                    Pair(progress, 0.9f + (progress * 0.1f)) // alpha, scale
                                                }
                                                index == 1 && listState.firstVisibleItemIndex == 1 -> {
                                                    val progress = 1f - (listState.firstVisibleItemScrollOffset.toFloat() / screenWidth).coerceIn(0f, 1f)
                                                    Pair(progress, 0.9f + (progress * 0.1f)) // alpha, scale
                                                }
                                                index == 1 && listState.firstVisibleItemIndex == 1 && listState.firstVisibleItemScrollOffset == 0 -> Pair(1f, 1f)
                                                // Slide 8 (index 7) animations
                                                index == 7 && listState.firstVisibleItemIndex == 6 -> {
                                                    val progress = (listState.firstVisibleItemScrollOffset.toFloat() / screenWidth).coerceIn(0f, 1f)
                                                    Pair(progress, 0.9f + (progress * 0.1f)) // alpha, scale
                                                }
                                                index == 7 && listState.firstVisibleItemIndex == 7 -> {
                                                    val progress = 1f - (listState.firstVisibleItemScrollOffset.toFloat() / screenWidth).coerceIn(0f, 1f)
                                                    Pair(progress, 0.9f + (progress * 0.1f)) // alpha, scale
                                                }
                                                index == 7 && listState.firstVisibleItemIndex == 7 && listState.firstVisibleItemScrollOffset == 0 -> Pair(1f, 1f)
                                                else -> Pair(0f, 0.9f)
                                            }
                                        } else if (index == 1 || index == 7) Pair(1f, 1f) else Pair(0f, 0.9f)
                                    }
                                }.value
                                
                                Spacer(modifier = Modifier.height(24.dp))
                                OnboardingVideoPlayer(
                                    videoUrl = slide.videoUrl,
                                    isVisible = index == currentPage,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(300.dp) // Same size as slide 2 and 3
                                        .graphicsLayer {
                                            alpha = belowTextAnimation.first
                                            scaleX = belowTextAnimation.second
                                            scaleY = belowTextAnimation.second
                                        }
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(32.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(slides.size) { indicatorIndex ->
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(
                                                color = if (indicatorIndex == currentPage) Color.White else Color.White.copy(alpha = 0.3f),
                                                shape = RoundedCornerShape(4.dp)
                                            )
                                    )
                                    if (indicatorIndex < slides.size - 1) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                }
                            }
                        }
                    }
                    
                    // Video above text - positioned outside Column to go edge-to-edge, full phone width
                    if (index != slides.size - 1 && slide.videoUrl != null && slide.videoPosition == VideoPosition.AboveText) {
                        OnboardingVideoPlayer(
                            videoUrl = slide.videoUrl,
                            isVisible = index == currentPage,
                            modifier = Modifier
                                .fillMaxWidth() // Full phone width - edge to edge
                                .height(300.dp) // Bigger height
                                .align(Alignment.Center)
                                .offset(y = (-110).dp) // Position above the centered text, moved up more
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OnboardingVideoPlayer(
    videoUrl: String,
    isVisible: Boolean,
    modifier: Modifier = Modifier,
    resizeMode: Int = AspectRatioFrameLayout.RESIZE_MODE_FIT
) {
    val context = LocalContext.current
    var player by remember(videoUrl) { mutableStateOf<ExoPlayer?>(null) }

    // Create OkHttpClient with relaxed SSL (same as working video game)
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

    // Create player inside LaunchedEffect (same pattern as working video game)
    LaunchedEffect(videoUrl) {
        // Release old player if exists
        player?.release()
        
        android.util.Log.d("OnboardingVideoPlayer", "Creating player for video: $videoUrl")
        
        val newPlayer = ExoPlayer.Builder(context)
            .build()
            .apply {
                // Check if videoUrl is an asset filename (no http/https)
                val mediaItem = if (videoUrl.startsWith("http://") || videoUrl.startsWith("https://")) {
                    // Remote URL - use OkHttp data source
                    val dataSourceFactory = OkHttpDataSource.Factory(okHttpClient)
                        .setUserAgent("IsItAI/1.0")
                    val mediaSourceFactory = ProgressiveMediaSource.Factory(dataSourceFactory)
                    val source = MediaItem.fromUri(videoUrl)
                    val mediaSource = mediaSourceFactory.createMediaSource(source)
                    setMediaSource(mediaSource)
                    source
                } else {
                    // Asset file - load from assets folder using asset:// URI
                    val assetUri = android.net.Uri.parse("asset:///$videoUrl")
                    val mediaItem = MediaItem.fromUri(assetUri)
                    // Use DefaultDataSourceFactory which handles assets automatically
                    val dataSourceFactory = androidx.media3.datasource.DefaultDataSource.Factory(context)
                    val mediaSourceFactory = ProgressiveMediaSource.Factory(dataSourceFactory)
                    val mediaSource = mediaSourceFactory.createMediaSource(mediaItem)
                    setMediaSource(mediaSource)
                    mediaItem
                }
                
                // Mute audio - set volume to 0
                volume = 0f
                
                // Add error listener for debugging
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        android.util.Log.e("OnboardingVideoPlayer", "ExoPlayer error: ${error.message}", error)
                        android.util.Log.e("OnboardingVideoPlayer", "Error type: ${error.errorCode}, Video URL: $videoUrl")
                        android.util.Log.e("OnboardingVideoPlayer", "Error cause: ${error.cause?.message}")
                    }
                    
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        val stateName = when(playbackState) {
                            Player.STATE_IDLE -> "IDLE"
                            Player.STATE_BUFFERING -> "BUFFERING"
                            Player.STATE_READY -> "READY"
                            Player.STATE_ENDED -> "ENDED"
                            else -> "UNKNOWN"
                        }
                        android.util.Log.d("OnboardingVideoPlayer", "Playback state: $stateName ($playbackState)")
                    }
                    
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        android.util.Log.d("OnboardingVideoPlayer", "Is playing: $isPlaying")
                    }
                })
                
                prepare()
                playWhenReady = true
                repeatMode = Player.REPEAT_MODE_ONE // Loop the video
            }
        player = newPlayer
        android.util.Log.d("OnboardingVideoPlayer", "Player created successfully for: $videoUrl")
    }

    // Cleanup player when composable is disposed
    DisposableEffect(Unit) {
        onDispose {
            android.util.Log.d("OnboardingVideoPlayer", "Disposing player for: $videoUrl")
            player?.release()
            player = null
        }
    }

    Box(modifier = modifier.background(Color.Black)) {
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
                        this.resizeMode = resizeMode // Use the provided resize mode
                        // Hide buffering indicator - just show the video
                        setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                        android.util.Log.d("OnboardingVideoPlayer", "PlayerView created and player attached")
                    }
                },
                update = { view ->
                    // Update player reference if it changed
                    if (view.player != exoPlayer) {
                        view.player = exoPlayer
                        android.util.Log.d("OnboardingVideoPlayer", "PlayerView updated with new player")
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } ?: run {
            // Show loading text if player is not ready
            Text(
                text = "Loading video...",
                color = Color.White,
                fontFamily = FontFamily(Font(R.font.roboto_slab, FontWeight.Normal)),
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}
