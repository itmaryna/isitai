package com.cheervinsky.isitai

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cheervinsky.isitai.R

data class OnboardingSlide(
    val text: String,
    val showIcon: Boolean = false
)

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val language = LanguageManager.getSavedLanguage(context)
    
    val robotoSlabFont = FontFamily(
        Font(R.font.roboto_slab, FontWeight.Normal)
    )
    
    // Define slides based on language
    val slides = remember(language) {
        if (language == "uk") {
            listOf(
                OnboardingSlide("Світ перейшов під нове керівництво."),
                OnboardingSlide("ШІ захоплює планету.\nТихо.\nЕфективно."),
                OnboardingSlide("Злий ШІ-Єдиноріг поширює синтетичний хаос на все, що ти бачиш.", showIcon = true),
                OnboardingSlide("Ти — останній людський файрвол."),
                OnboardingSlide("Твоя місія: викрий підробку.\nЗахисти справжнє."),
                OnboardingSlide("Кожен раунд: виріши, що створив ШІ…\nа що — реальне."),
                OnboardingSlide("Кожна помилка підживлює вторгнення."),
                OnboardingSlide("Програш = планета стає рожевою."),
                OnboardingSlide("Перемога = ти повертаєш її в зелений."),
                OnboardingSlide("Починай зараз.\nРеальність сама себе не врятує.", showIcon = false)
            )
        } else {
            listOf(
                OnboardingSlide("The world is under new management."),
                OnboardingSlide("AI is conquering the planet.\nQuietly.\nEfficiently."),
                OnboardingSlide("An evil AI Unicorn is spreading synthetic chaos across everything you see.", showIcon = true),
                OnboardingSlide("You're the last human firewall."),
                OnboardingSlide("Your mission: spot the fake.\nProtect what's real."),
                OnboardingSlide("Each round: decide what's AI…\nand what's real."),
                OnboardingSlide("Every mistake feeds the invasion."),
                OnboardingSlide("Lose = the planet turns pink"),
                OnboardingSlide("Win = you push it back to green."),
                OnboardingSlide("Start now.\nReality won't save itself.", showIcon = false)
            )
        }
    }
    
    var currentPage by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = 0)
    val density = LocalDensity.current
    var screenWidth by remember { mutableIntStateOf(0) }
    
    // Update current page when scroll position changes
    LaunchedEffect(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) {
        val offset = listState.firstVisibleItemScrollOffset
        val itemWidth = screenWidth
        if (itemWidth > 0) {
            // If scrolled more than 50% of the item width, consider it the next page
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
    
    // Add snap behavior for page-by-page swiping
    val snapBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    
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
            flingBehavior = snapBehavior
        ) {
            itemsIndexed(slides) { index, slide ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .width(with(density) { screenWidth.toDp() })
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Show icon on slide 3 (index 2)
                    if (slide.showIcon) {
                        Image(
                            painter = painterResource(id = R.drawable.unicorn_icon),
                            contentDescription = "Unicorn Icon",
                            modifier = Modifier
                                .size(120.dp)
                                .padding(bottom = 32.dp)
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
                    
                    // Page indicators under the text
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
                    
                    // Show button on last slide
                    if (index == slides.size - 1) {
                        Spacer(modifier = Modifier.height(32.dp))
                        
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
                    }
                }
            }
        }
    }
}

