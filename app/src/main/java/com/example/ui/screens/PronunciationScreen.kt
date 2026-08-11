package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FlashcardEntity
import com.example.data.model.ReviewRating
import com.example.utils.TtsManager
import java.util.Locale
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PronunciationScreen(
    deckName: String,
    cards: List<FlashcardEntity>,
    ttsManager: TtsManager,
    onRateCard: (FlashcardEntity, ReviewRating) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var currentIndex by remember { mutableIntStateOf(0) }
    var isListening by remember { mutableStateOf(false) }
    var spokenText by remember { mutableStateOf("") }
    var similarityScore by remember { mutableStateOf<Int?>(null) }
    var hasMicPermission by remember { mutableStateOf(false) }

    val currentCard = cards.getOrNull(currentIndex)

    // Permission launcher
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
    }

    LaunchedEffect(Unit) {
        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    // Speech Recognizer setup
    val speechRecognizer = remember { SpeechRecognizer.createSpeechRecognizer(context) }

    DisposableEffect(speechRecognizer) {
        onDispose {
            speechRecognizer.destroy()
        }
    }

    fun startListening() {
        if (!hasMicPermission) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        spokenText = ""
        similarityScore = null
        isListening = true

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "de-DE")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }

        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                isListening = false
            }

            override fun onError(error: Int) {
                isListening = false
            }

            override fun onResults(results: Bundle?) {
                isListening = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val recognized = matches?.firstOrNull() ?: ""
                spokenText = recognized
                currentCard?.let { card ->
                    similarityScore = calculateSimilarity(recognized, card.germanAnswer)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                spokenText = matches?.firstOrNull() ?: ""
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        speechRecognizer.startListening(intent)
    }

    fun stopListening() {
        speechRecognizer.stopListening()
        isListening = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("🗣️ Pronunciation Trainer", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            text = if (cards.isNotEmpty()) "Card ${currentIndex + 1} of ${cards.size} • $deckName" else deckName,
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0F0F2D),
                    titleContentColor = Color.White
                )
            )
        },
        containerColor = Color(0xFF0F0F2D),
        modifier = modifier
    ) { innerPadding ->
        if (currentCard == null || cards.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("No practice cards available.", color = Color.White)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Card Target Display
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E42))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "German Phrase to Speak:",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.6f)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = currentCard.germanAnswer,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        IconButton(onClick = { ttsManager.speakGerman(currentCard.germanAnswer) }) {
                            Icon(Icons.Default.VolumeUp, contentDescription = "Listen", tint = Color(0xFFA855F7))
                        }
                    }

                    Text(
                        text = currentCard.englishAnswer,
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Mic Button
            Surface(
                onClick = {
                    if (isListening) stopListening() else startListening()
                },
                shape = CircleShape,
                color = if (isListening) Color(0xFFEF4444) else Color(0xFFA855F7),
                modifier = Modifier.size(90.dp),
                shadowElevation = 12.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = "Mic",
                        tint = Color.White,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = if (isListening) "🎙️ Listening... Speak now!" else "Tap mic to record",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (isListening) Color(0xFFF87171) else Color.White.copy(alpha = 0.7f)
            )

            if (spokenText.isNotBlank()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "You said: \"$spokenText\"",
                    fontSize = 14.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Score Banner
            similarityScore?.let { score ->
                val (color, bannerText) = when {
                    score >= 90 -> Pair(Color(0xFF10B981), "🟢 Ausgezeichnet! (Excellent!)")
                    score >= 70 -> Pair(Color(0xFFF59E0B), "🟡 Gut gemacht! (Good job!)")
                    score >= 50 -> Pair(Color(0xFFFB923C), "🟠 Fast richtig! (Almost right!)")
                    else -> Pair(Color(0xFFEF4444), "🔴 Versuch es nochmal! (Try again!)")
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "$score% Match",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = color
                        )
                        Text(
                            text = bannerText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Anki Rating buttons
                val context = androidx.compose.ui.platform.LocalContext.current
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RatingButton("Again", Color(0xFFEF4444), Modifier.weight(1f)) {
                        com.example.data.repository.AchievementManager(context).incrementCounter("SPEAK_UP_COUNT", 10, "SPEAK_UP")
                        onRateCard(currentCard, ReviewRating.AGAIN)
                        if (currentIndex + 1 < cards.size) currentIndex++ else onNavigateBack()
                    }
                    RatingButton("Hard", Color(0xFFF97316), Modifier.weight(1f)) {
                        com.example.data.repository.AchievementManager(context).incrementCounter("SPEAK_UP_COUNT", 10, "SPEAK_UP")
                        onRateCard(currentCard, ReviewRating.HARD)
                        if (currentIndex + 1 < cards.size) currentIndex++ else onNavigateBack()
                    }
                    RatingButton("Good", Color(0xFF10B981), Modifier.weight(1f)) {
                        com.example.data.repository.AchievementManager(context).incrementCounter("SPEAK_UP_COUNT", 10, "SPEAK_UP")
                        onRateCard(currentCard, ReviewRating.GOOD)
                        if (currentIndex + 1 < cards.size) currentIndex++ else onNavigateBack()
                    }
                    RatingButton("Easy", Color(0xFF3B82F6), Modifier.weight(1f)) {
                        com.example.data.repository.AchievementManager(context).incrementCounter("SPEAK_UP_COUNT", 10, "SPEAK_UP")
                        onRateCard(currentCard, ReviewRating.EASY)
                        if (currentIndex + 1 < cards.size) currentIndex++ else onNavigateBack()
                    }
                }
            }
        }
    }
}

@Composable
private fun RatingButton(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color)
    ) {
        Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

private fun calculateSimilarity(spoken: String, target: String): Int {
    val s = spoken.lowercase(Locale.GERMAN).trim().replace(Regex("[^a-zäöüß0-9 ]"), "")
    val t = target.lowercase(Locale.GERMAN).trim().replace(Regex("[^a-zäöüß0-9 ]"), "")

    if (s == t) return 100
    if (s.isEmpty() || t.isEmpty()) return 0

    val maxLen = max(s.length, t.length)
    val distance = levenshteinDistance(s, t)
    val similarity = (1.0 - distance.toDouble() / maxLen) * 100
    return similarity.toInt().coerceIn(0, 100)
}

private fun levenshteinDistance(lhs: CharSequence, rhs: CharSequence): Int {
    val lhsLength = lhs.length
    val rhsLength = rhs.length

    var cost = IntArray(lhsLength + 1) { it }
    var newCost = IntArray(lhsLength + 1) { 0 }

    for (i in 1..rhsLength) {
        newCost[0] = i
        for (j in 1..lhsLength) {
            val match = if (lhs[j - 1] == rhs[i - 1]) 0 else 1
            val costReplace = cost[j - 1] + match
            val costInsert = cost[j] + 1
            val costDelete = newCost[j - 1] + 1
            newCost[j] = minOf(costReplace, costInsert, costDelete)
        }
        val swap = cost
        cost = newCost
        newCost = swap
    }
    return cost[lhsLength]
}
