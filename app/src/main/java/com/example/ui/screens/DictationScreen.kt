package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FlashcardEntity
import com.example.ui.components.GermanCharacterBar
import com.example.ui.components.GrammarFeedbackPanel
import com.example.utils.GrammarMatch
import com.example.utils.LanguageToolService
import com.example.utils.TtsManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DictationScreen(
    deckName: String,
    cards: List<FlashcardEntity>,
    ttsManager: TtsManager,
    onNavigateBack: () -> Unit,
    onFinishedSession: (score: Int, total: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var currentIndex by remember { mutableIntStateOf(0) }
    var userTyped by remember { mutableStateOf("") }
    var replaysLeft by remember { mutableIntStateOf(2) }
    var isChecked by remember { mutableStateOf(false) }
    var showEnglishHint by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }

    var isGrammarLoading by remember { mutableStateOf(false) }
    var grammarMatches by remember { mutableStateOf<List<GrammarMatch>>(emptyList()) }

    val currentCard = cards.getOrNull(currentIndex)
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()

    // Auto-play audio on new card
    LaunchedEffect(currentIndex) {
        currentCard?.let {
            userTyped = ""
            replaysLeft = 2
            isChecked = false
            showEnglishHint = false
            grammarMatches = emptyList()
            ttsManager.speakGerman(it.germanAnswer)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("👂 Dictation Mode", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            text = if (cards.isNotEmpty()) "Item ${currentIndex + 1} of ${cards.size} • $deckName" else deckName,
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
        bottomBar = {
            GermanCharacterBar(
                isVisible = !isChecked,
                onInsertChar = { char -> userTyped += char }
            )
        },
        containerColor = Color(0xFF0F0F2D),
        modifier = modifier
    ) { innerPadding ->
        if (currentCard == null || cards.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("No dictation items available.", color = Color.White)
            }
            return@Scaffold
        }

        val targetText = currentCard.germanAnswer

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Audio Player Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E42))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        onClick = {
                            if (replaysLeft > 0) {
                                replaysLeft--
                                ttsManager.speakGerman(targetText)
                            }
                        },
                        shape = CircleShape,
                        color = Color(0xFFA855F7),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.VolumeUp,
                                contentDescription = "Play Audio",
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = if (replaysLeft > 0) "🔊 Tap to replay ($replaysLeft left)" else "🚫 No replays remaining",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.7f),
                        fontWeight = FontWeight.Medium
                    )

                    if (!isChecked && currentCard.englishAnswer.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = { showEnglishHint = !showEnglishHint }) {
                            Icon(Icons.Default.Help, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (showEnglishHint) "Hint: ${currentCard.englishAnswer}" else "Show English Hint",
                                color = Color(0xFF38BDF8),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Input Field
            if (!isChecked) {
                OutlinedTextField(
                    value = userTyped,
                    onValueChange = { userTyped = it },
                    placeholder = { Text("Type what you hear in German...", color = Color.White.copy(alpha = 0.4f)) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF1E1E42),
                        unfocusedContainerColor = Color(0xFF1E1E42),
                        focusedBorderColor = Color(0xFFA855F7),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        keyboardController?.hide()
                    })
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        keyboardController?.hide()
                        isChecked = true
                        val isMatch = userTyped.trim().equals(targetText.trim(), ignoreCase = true)
                        if (isMatch) score++

                        // Grammar check on typed answer
                        if (userTyped.isNotBlank()) {
                            isGrammarLoading = true
                            scope.launch {
                                grammarMatches = LanguageToolService.checkGerman(userTyped)
                                isGrammarLoading = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = userTyped.isNotBlank(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA855F7))
                ) {
                    Text("Check Answer", fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(vertical = 4.dp))
                }
            } else {
                // Answer Reveal & Feedback Card
                val isExact = userTyped.trim().equals(targetText.trim(), ignoreCase = true)

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isExact) Color(0xFF0F291E) else Color(0xFF2C1919)
                    )
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = if (isExact) "🟢 Perfect Match!" else "🔴 Correct Answer:",
                            fontWeight = FontWeight.Bold,
                            color = if (isExact) Color(0xFF34D399) else Color(0xFFF87171),
                            fontSize = 14.sp
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = targetText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        Text(
                            text = currentCard.englishAnswer,
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.padding(top = 2.dp)
                        )

                        if (!isExact) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "You typed: \"$userTyped\"",
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.6f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                GrammarFeedbackPanel(
                    isLoading = isGrammarLoading,
                    matches = grammarMatches
                )

                Spacer(modifier = Modifier.height(16.dp))

                val context = androidx.compose.ui.platform.LocalContext.current
                Button(
                    onClick = {
                        if (currentIndex + 1 < cards.size) {
                            currentIndex++
                        } else {
                            com.example.data.repository.AchievementManager(context)
                                .incrementCounter("DICTATION_COUNT", 10, "SHARP_EARS")
                            onFinishedSession(score, cards.size)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA855F7))
                ) {
                    Text(
                        text = if (currentIndex + 1 < cards.size) "Next Item →" else "Finish Dictation 🎉",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}
