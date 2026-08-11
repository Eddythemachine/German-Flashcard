package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.example.data.model.ReviewRating
import com.example.ui.theme.AmberBookmark
import com.example.ui.theme.IndigoRemember
import com.example.ui.theme.RatingAgain
import com.example.ui.theme.RatingEasy
import com.example.ui.theme.RatingGood
import com.example.ui.theme.RatingHard
import com.example.ui.theme.RoseFavorite
import com.example.ui.theme.TealRecallDaily
import com.example.ui.viewmodel.PracticeViewModel

@Composable
fun PracticeScreen(
    viewModel: PracticeViewModel,
    onBackClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val defaultBg = MaterialTheme.colorScheme.background
    val targetBgColor = if (state.flashColor != Color.Unspecified) {
        state.flashColor
    } else {
        defaultBg
    }
    val animatedBgColor by animateColorAsState(
        targetValue = targetBgColor,
        animationSpec = tween(durationMillis = 300),
        label = "flashBg"
    )

    val currentCard = viewModel.currentCard()
    val coroutineScope = rememberCoroutineScope()
    val swipeOffset = remember { Animatable(0f) }
    val density = LocalDensity.current.density

    val rotationY by animateFloatAsState(
        targetValue = if (state.isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "cardFlip"
    )

    // Reset swipe offset when active card changes
    LaunchedEffect(currentCard?.id, state.currentIndex) {
        swipeOffset.snapTo(0f)
    }

    fun rateCardAnimated(rating: ReviewRating) {
        coroutineScope.launch {
            val targetX = if (rating == ReviewRating.AGAIN || rating == ReviewRating.HARD) -900f else 900f
            swipeOffset.animateTo(targetX, tween(180))
            viewModel.rateCard(rating)
            swipeOffset.snapTo(0f)
        }
    }

    // Auto Play TTS whenever card or revealed side changes
    LaunchedEffect(state.currentIndex, state.isFlipped, currentCard?.id, state.autoReadAloud) {
        if (state.autoReadAloud && !state.isAutoPlay && currentCard != null && !state.isSessionFinished) {
            if (!state.isFlipped) {
                viewModel.speakGermanQuestion()
            } else {
                viewModel.speakGermanAnswer()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(animatedBgColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header Bar Container with guaranteed contrast and no squishing
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackClicked,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = state.deckName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        if (state.cards.isNotEmpty()) {
                            Text(
                                text = "Card ${state.currentIndex + 1} of ${state.cards.size}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Auto Audio (Auto-TTS) Toggle Chip
                        Surface(
                            onClick = { viewModel.toggleAutoReadAloud() },
                            shape = RoundedCornerShape(16.dp),
                            color = if (state.autoReadAloud) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VolumeUp,
                                    contentDescription = "Auto TTS",
                                    tint = if (state.autoReadAloud) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = if (state.autoReadAloud) "TTS On" else "TTS Off",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    color = if (state.autoReadAloud) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Auto Play Loop Toggle Chip
                        Surface(
                            onClick = { viewModel.toggleAutoPlay() },
                            shape = RoundedCornerShape(16.dp),
                            color = if (state.isAutoPlay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (state.isAutoPlay) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Autoplay",
                                    tint = if (state.isAutoPlay) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = if (state.isAutoPlay) "Auto On" else "Auto",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    color = if (state.isAutoPlay) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (state.isAutoPlay) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Auto Play Active • Playing audio & advancing automatically",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Main Flashcard View
            if (state.isSessionFinished || currentCard == null) {
                // Session Finished View
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 24.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Finished",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (state.currentChapterIndex != null) "🎉 ${state.chapterName ?: "Chapter"} Complete!" else if (state.reviewedCountInSession > 0) "Session Completed! 🎉" else "All Caught Up! 🎉",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (state.currentChapterIndex != null) {
                                if (state.hasNextChapter) "Great job! Ready for Chapter ${(state.currentChapterIndex ?: 0) + 2}?" else "Congratulations! You have completed all chapters in this deck!"
                            } else if (state.reviewedCountInSession > 0) {
                                "You reviewed ${state.reviewedCountInSession} cards in this practice set."
                            } else {
                                "No cards due for review right now based on SRS schedule."
                            },
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
                        )

                        if (state.currentChapterIndex != null && state.hasNextChapter) {
                            Button(
                                onClick = { viewModel.startNextChapter() },
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth(0.85f)
                                    .padding(bottom = 12.dp)
                            ) {
                                Text("Start Next Chapter")
                            }
                        }

                        OutlinedButton(
                            onClick = onBackClicked,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth(0.85f)
                        ) {
                            Text("Back to Deck")
                        }

                        if (state.cards.isEmpty() && state.currentDeckId != 0L) {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = { viewModel.loadDeckForPractice(state.currentDeckId, forceAll = true) },
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.fillMaxWidth(0.85f)
                            ) {
                                Text("Practice All Cards Anyway")
                            }
                        }
                    }
                }
            } else {
                // Active Card View
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 12.dp)
                        .graphicsLayer {
                            this.rotationY = rotationY
                            this.cameraDistance = 14f * density
                            this.translationX = swipeOffset.value
                            this.rotationZ = (swipeOffset.value / 25f).coerceIn(-15f, 15f)
                        }
                        .pointerInput(currentCard.id, state.isFlipped) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    coroutineScope.launch {
                                        val threshold = 200f
                                        if (swipeOffset.value > threshold) {
                                            // Swiped Right
                                            swipeOffset.animateTo(800f, tween(180))
                                            if (state.isFlipped) {
                                                viewModel.rateCard(ReviewRating.GOOD)
                                            } else {
                                                viewModel.flipCard()
                                            }
                                            swipeOffset.snapTo(0f)
                                        } else if (swipeOffset.value < -threshold) {
                                            // Swiped Left
                                            swipeOffset.animateTo(-800f, tween(180))
                                            if (state.isFlipped) {
                                                viewModel.rateCard(ReviewRating.AGAIN)
                                            } else {
                                                viewModel.flipCard()
                                            }
                                            swipeOffset.snapTo(0f)
                                        } else {
                                            swipeOffset.animateTo(
                                                0f,
                                                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
                                            )
                                        }
                                    }
                                },
                                onDragCancel = {
                                    coroutineScope.launch { swipeOffset.animateTo(0f) }
                                },
                                onHorizontalDrag = { _, dragAmount ->
                                    coroutineScope.launch {
                                        swipeOffset.snapTo(swipeOffset.value + dragAmount)
                                    }
                                }
                            )
                        }
                        .clickable { viewModel.flipCard() },
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp)
                    ) {
                        // Swipe Overlay Indicators
                        val absOffset = kotlin.math.abs(swipeOffset.value)
                        val swipeProgress = (absOffset / 200f).coerceIn(0f, 1f)

                        if (swipeProgress > 0.15f) {
                            if (swipeOffset.value > 0) {
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .graphicsLayer { alpha = swipeProgress },
                                    shape = RoundedCornerShape(12.dp),
                                    color = RatingGood
                                ) {
                                    Text(
                                        text = if (state.isFlipped) "✓ GOOD" else "↩ FLIP",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            } else {
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .graphicsLayer { alpha = swipeProgress },
                                    shape = RoundedCornerShape(12.dp),
                                    color = RatingAgain
                                ) {
                                    Text(
                                        text = if (state.isFlipped) "✕ AGAIN" else "↩ FLIP",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        // FRONT or BACK content based on 3D rotation angle
                        if (rotationY <= 90f) {
                            // FRONT SIDE (Question View)
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Top row badge + TTS
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "GERMAN QUESTION",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }

                                    IconButton(onClick = { viewModel.speakGermanQuestion() }) {
                                        Icon(
                                            Icons.Default.VolumeUp,
                                            contentDescription = "Read Aloud",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                // Center German Question text
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = currentCard.germanQuestion,
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        lineHeight = 34.sp
                                    )

                                    if (state.showEnglishQuestion) {
                                        Text(
                                            text = currentCard.englishQuestion,
                                            fontSize = 16.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(top = 16.dp)
                                        )
                                    }
                                }

                                // Bottom toggle English + Show Answer hint
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    OutlinedButton(
                                        onClick = { viewModel.toggleEnglishQuestion() },
                                        shape = RoundedCornerShape(20.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Visibility,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (state.showEnglishQuestion) "Hide English" else "Show English")
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = { viewModel.flipCard() },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(20.dp)
                                    ) {
                                        Text("Show Answer")
                                    }
                                }
                            }
                        } else {
                            // BACK SIDE (Answer View, inverted rotationY to prevent text mirroring)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { this.rotationY = 180f }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    // Top row badge + TTS
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = RatingGood.copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = "GERMAN ANSWER",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = RatingGood,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }

                                        IconButton(onClick = { viewModel.speakGermanAnswer() }) {
                                            Icon(
                                                Icons.Default.VolumeUp,
                                                contentDescription = "Read Aloud Answer",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }

                                    // Center German Answer text
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = currentCard.germanAnswer,
                                            fontSize = 26.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            lineHeight = 34.sp
                                        )

                                        if (state.showEnglishAnswer) {
                                            Text(
                                                text = currentCard.englishAnswer,
                                                fontSize = 16.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(top = 16.dp)
                                            )
                                        }
                                    }

                                    // Toggle English & Special Pills
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        OutlinedButton(
                                            onClick = { viewModel.toggleEnglishAnswer() },
                                            shape = RoundedCornerShape(20.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Visibility,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (state.showEnglishAnswer) "Hide English" else "Show English")
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                        // Special Deck Pills Icon Row
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceEvenly
                                        ) {
                                            ActionPill(
                                                icon = Icons.Default.Bookmark,
                                                isActive = currentCard.isBookmarked,
                                                color = AmberBookmark,
                                                onClick = { viewModel.toggleBookmark() }
                                            )
                                            ActionPill(
                                                icon = Icons.Default.Psychology,
                                                isActive = currentCard.isRemember,
                                                color = IndigoRemember,
                                                onClick = { viewModel.toggleRemember() }
                                            )
                                            ActionPill(
                                                icon = Icons.Default.Schedule,
                                                isActive = currentCard.isRecallDaily,
                                                color = TealRecallDaily,
                                                onClick = { viewModel.toggleRecallDaily() }
                                            )
                                            ActionPill(
                                                icon = Icons.Default.Favorite,
                                                isActive = currentCard.isFavorite,
                                                color = RoseFavorite,
                                                onClick = { viewModel.toggleFavorite() }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Anki Review Interval Rating Buttons (Only shown if card is flipped to back)
                if (state.isFlipped && currentCard != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AnkiRatingButton(
                            title = "Again",
                            subtext = "< 1m",
                            color = RatingAgain,
                            onClick = { rateCardAnimated(ReviewRating.AGAIN) },
                            modifier = Modifier.weight(1f)
                        )
                        AnkiRatingButton(
                            title = "Hard",
                            subtext = "6m",
                            color = RatingHard,
                            onClick = { rateCardAnimated(ReviewRating.HARD) },
                            modifier = Modifier.weight(1f)
                        )
                        AnkiRatingButton(
                            title = "Good",
                            subtext = "1d",
                            color = RatingGood,
                            onClick = { rateCardAnimated(ReviewRating.GOOD) },
                            modifier = Modifier.weight(1f)
                        )
                        AnkiRatingButton(
                            title = "Easy",
                            subtext = "4d",
                            color = RatingEasy,
                            onClick = { rateCardAnimated(ReviewRating.EASY) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AnkiRatingButton(
    title: String,
    subtext: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = Color.White,
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtext,
                fontSize = 9.5.sp,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun ActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isActive: Boolean,
    color: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (isActive) color else color.copy(alpha = 0.15f),
        modifier = Modifier.size(40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isActive) Color.White else color,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
