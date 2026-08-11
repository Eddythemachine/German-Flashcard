package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FlashcardEntity
import com.example.data.model.GameSessionResult
import com.example.data.model.GameType
import com.example.ui.components.FloatingScoreText
import com.example.ui.components.ParticleBurstEffect
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

val BOSS_NAMES = listOf(
    "Der Vokabelmonster 🐉",
    "Der Grammatikdrache 🐲",
    "Das Wortgespenst 👻",
    "Der Phrasenkönig 👑",
    "Die Zeitformhexe 🧙‍♀️"
)

@Composable
fun BossBattleScreen(
    gameViewModel: GameViewModel,
    settingsViewModel: SettingsViewModel? = null,
    onBackToGames: () -> Unit
) {
    val activeCards by gameViewModel.activeCards.collectAsState()
    val settingsState by settingsViewModel?.uiState?.collectAsState() ?: remember { mutableStateOf(null) }

    val coroutineScope = rememberCoroutineScope()

    var gameState by remember { mutableStateOf("PRE_GAME") } // PRE_GAME, PLAYING, VICTORY, DEFEAT
    var difficultyOption by remember { mutableStateOf("Fortgeschritten") } // Anfänger, Fortgeschritten, Meister
    var timerOptionSeconds by remember { mutableIntStateOf(20) }

    var bossName by remember { mutableStateOf("Der Grammatikdrache 🐲") }
    var maxBossHp by remember { mutableIntStateOf(300) }
    var bossHp by remember { mutableIntStateOf(300) }

    var maxPlayerHp by remember { mutableIntStateOf(100) }
    var playerHp by remember { mutableIntStateOf(100) }

    var gameCards by remember { mutableStateOf<List<FlashcardEntity>>(emptyList()) }
    var currentCardIndex by remember { mutableIntStateOf(0) }

    var score by remember { mutableIntStateOf(0) }
    var questionsAnswered by remember { mutableIntStateOf(0) }
    var correctAnswersCount by remember { mutableIntStateOf(0) }
    var totalDamageDealt by remember { mutableIntStateOf(0) }
    var totalDamageTaken by remember { mutableIntStateOf(0) }

    var isPowerSurgeActive by remember { mutableStateOf(false) }
    var isBossCharging by remember { mutableStateOf(false) }
    var showHint by remember { mutableStateOf(false) }

    var options by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedOptionIndex by remember { mutableStateOf<Int?>(null) }
    var isAnswerCorrect by remember { mutableStateOf<Boolean?>(null) }

    var cardStartTime by remember { mutableLongStateOf(0L) }
    var timeRemainingFraction by remember { mutableFloatStateOf(1f) }
    var isTimerRunning by remember { mutableStateOf(false) }

    var knightOffsetAnim by remember { mutableStateOf(0f) }
    var bossOffsetAnim by remember { mutableStateOf(0f) }
    var floatingDamageText by remember { mutableStateOf<String?>(null) }
    var floatingDamageIsPlayer by remember { mutableStateOf(true) }
    var damageTrigger by remember { mutableLongStateOf(0L) }
    var showExitDialog by remember { mutableStateOf(false) }

    val roseColor = Color(0xFFF43F5E)
    val dungeonBg = Color(0xFF111827)

    // Pre-game Setup Screen
    if (gameState == "PRE_GAME") {
        Scaffold { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    IconButton(onClick = onBackToGames) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        shape = CircleShape,
                        color = roseColor.copy(alpha = 0.15f),
                        modifier = Modifier.size(90.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = "👾", fontSize = 50.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Boss Battle",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Defeat the German Vocab Monster in an RPG battle",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Text("Boss Difficulty", fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "Anfänger" to "Easy",
                            "Fortgeschritten" to "Medium",
                            "Meister" to "Hard"
                        ).forEach { (diffKey, label) ->
                            val isSel = difficultyOption == diffKey
                            Button(
                                onClick = { difficultyOption = diffKey },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = if (isSel) roseColor else MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(diffKey, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface)
                                    Text(label, fontSize = 10.sp, color = if (isSel) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text("Turn Timer", fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            12 to "12s ⚡",
                            20 to "20s 🛡️",
                            30 to "30s ☕"
                        ).forEach { (secs, label) ->
                            val isSel = timerOptionSeconds == secs
                            Button(
                                onClick = { timerOptionSeconds = secs },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = if (isSel) roseColor else MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Preview Boss
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("TARGET BOSS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = bossName, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("HP: ${when (difficultyOption) { "Anfänger" -> 180 "Meister" -> 450 else -> 300 }}", fontSize = 13.sp, color = roseColor, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Button(
                    onClick = {
                        val sample = activeCards.shuffled()
                        if (sample.isNotEmpty()) {
                            gameCards = sample
                            bossName = BOSS_NAMES.random()
                            maxBossHp = when (difficultyOption) {
                                "Anfänger" -> 180
                                "Meister" -> 450
                                else -> 300
                            }
                            bossHp = maxBossHp
                            maxPlayerHp = 100
                            playerHp = 100
                            currentCardIndex = 0
                            score = 0
                            questionsAnswered = 0
                            correctAnswersCount = 0
                            totalDamageDealt = 0
                            totalDamageTaken = 0
                            gameState = "PLAYING"
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = roseColor),
                    shape = RoundedCornerShape(16.dp),
                    enabled = activeCards.isNotEmpty()
                ) {
                    Text("Start Battle ⚔️", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
        return
    }

    // Helper to set options for current card
    fun setupBossCard(card: FlashcardEntity) {
        val correctAnswer = card.germanAnswer
        val sameChapter = activeCards.filter { it.id != card.id && it.deckId == card.deckId && it.chapterIndex == card.chapterIndex && it.germanAnswer != correctAnswer }
        val sameDeck = activeCards.filter { it.id != card.id && it.deckId == card.deckId && it.germanAnswer != correctAnswer }
        val allOther = activeCards.filter { it.id != card.id && it.germanAnswer != correctAnswer }

        val pool = (sameChapter.shuffled() + sameDeck.shuffled() + allOther.shuffled()).distinctBy { it.germanAnswer }
        val wrongAnswers = pool.take(3).map { it.germanAnswer }
        val fallbacks = listOf("Andere Option", "Falsch", "Nicht zutreffend")
        val fullWrong = (wrongAnswers + fallbacks).distinct().filter { it != correctAnswer }.take(3)

        options = (listOf(correctAnswer) + fullWrong).shuffled()

        selectedOptionIndex = null
        isAnswerCorrect = null
        showHint = false
        cardStartTime = System.currentTimeMillis()
        timeRemainingFraction = 1f

        // Check for charging boss or power surge
        isBossCharging = (questionsAnswered > 0 && questionsAnswered % 5 == 0)
        isPowerSurgeActive = (correctAnswersCount > 0 && correctAnswersCount % 10 == 0)

        isTimerRunning = true

        if (settingsState?.gameAutoReadEnabled != false) {
            gameViewModel.playTts(card.germanQuestion)
        }
    }

    LaunchedEffect(gameState, currentCardIndex) {
        if (gameState == "PLAYING" && gameCards.isNotEmpty() && currentCardIndex in gameCards.indices) {
            setupBossCard(gameCards[currentCardIndex])
        }
    }

    // Timer Loop
    LaunchedEffect(gameState, currentCardIndex, isTimerRunning) {
        if (gameState == "PLAYING" && isTimerRunning) {
            val baseMs = timerOptionSeconds * 1000L
            val durationMs = if (isBossCharging) (baseMs * 0.65f).toLong() else baseMs
            while (isTimerRunning) {
                val elapsed = System.currentTimeMillis() - cardStartTime
                val remaining = durationMs - elapsed
                if (remaining <= 0) {
                    timeRemainingFraction = 0f
                    isTimerRunning = false

                    // Timeout -> Boss hits player
                    val bossDamage = if (isBossCharging) 40 else 25
                    playerHp = (playerHp - bossDamage).coerceAtLeast(0)
                    totalDamageTaken += bossDamage

                    floatingDamageText = "-$bossDamage"
                    floatingDamageIsPlayer = true
                    damageTrigger = System.currentTimeMillis()

                    if (settingsState?.gameSoundEnabled != false) gameViewModel.soundManager.playBossAttackSound()
                    if (settingsState?.gameHapticsEnabled != false) gameViewModel.hapticHelper.vibrateError()

                    delay(800)
                    if (playerHp <= 0) {
                        gameState = "DEFEAT"
                    } else if (currentCardIndex + 1 < gameCards.size) {
                        currentCardIndex++
                    } else {
                        currentCardIndex = 0
                    }
                    break
                } else {
                    timeRemainingFraction = remaining.toFloat() / durationMs.toFloat()
                }
                delay(50)
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Flee Battle?") },
            text = { Text("Fleeing the boss battle will forfeit all accumulated loot and score.") },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    onBackToGames()
                }) {
                    Text("Flee", color = Color.Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("Stay & Fight")
                }
            }
        )
    }

    // Gameplay Screen
    if (gameState == "PLAYING") {
        val currentCard = gameCards.getOrNull(currentCardIndex) ?: return
        val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()

        Scaffold(containerColor = dungeonBg) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { showExitDialog = true }) {
                            Icon(Icons.Default.Close, contentDescription = "Exit", tint = Color.White)
                        }

                        if (isBossCharging) {
                            Text("⚠️ BOSS CHARGING ATTACK!", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        } else if (isPowerSurgeActive) {
                            Text("💥 POWER SURGE ACTIVE! (2x DMG)", color = Color(0xFFF59E0B), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        } else {
                            Text("Round ${questionsAnswered + 1}", color = Color.White, fontSize = 14.sp)
                        }

                        Text("Score: $score", color = roseColor, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    }

                    // Top Arena View
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2937))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Boss HP Bar
                            Column {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(bossName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("💀 $bossHp / $maxBossHp", color = roseColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(modifier = Modifier.fillMaxWidth().height(8.dp).background(Color.DarkGray, CircleShape)) {
                                    Box(modifier = Modifier.fillMaxWidth((bossHp.toFloat() / maxBossHp.toFloat()).coerceIn(0f, 1f)).height(8.dp).background(roseColor, CircleShape))
                                }
                            }

                            // Characters Arena
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Player Knight
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("🗡️", fontSize = 48.sp)
                                    Text("Knight", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                Text("VS", color = Color.Gray, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)

                                // Boss Monster
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("👾", fontSize = 56.sp)
                                    Text("Boss", color = roseColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // Player HP Bar
                            Column {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Player HP", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("❤️ $playerHp / $maxPlayerHp", color = Color(0xFF10B981), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(modifier = Modifier.fillMaxWidth().height(8.dp).background(Color.DarkGray, CircleShape)) {
                                    Box(modifier = Modifier.fillMaxWidth((playerHp.toFloat() / maxPlayerHp.toFloat()).coerceIn(0f, 1f)).height(8.dp).background(Color(0xFF10B981), CircleShape))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Question & Card Control Section
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF374151))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = currentCard.germanQuestion,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )

                                if (showHint) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Hint: ${currentCard.englishAnswer.take(3)}…",
                                        fontSize = 12.sp,
                                        color = Color(0xFFF59E0B)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "💡 Hint (costs 10 HP)",
                                        fontSize = 11.sp,
                                        color = Color.LightGray,
                                        modifier = Modifier.clickable {
                                            if (playerHp > 10) {
                                                playerHp -= 10
                                                showHint = true
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        // 2x2 Answer Grid
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(bottom = 20.dp)
                        ) {
                            for (row in 0 until 2) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    for (col in 0 until 2) {
                                        val optIndex = row * 2 + col
                                        if (optIndex in options.indices) {
                                            val optionText = options[optIndex]
                                            val isSel = selectedOptionIndex == optIndex

                                            val btnBg = when {
                                                isSel && isAnswerCorrect == true -> Color(0xFF10B981)
                                                isSel && isAnswerCorrect == false -> Color(0xFFEF4444)
                                                else -> Color(0xFF4B5563)
                                            }

                                            Button(
                                                onClick = {
                                                    selectedOptionIndex = optIndex
                                                    isTimerRunning = false
                                                    questionsAnswered++

                                                    if (optionText == currentCard.englishAnswer) {
                                                        // Correct Attack!
                                                        isAnswerCorrect = true
                                                        correctAnswersCount++

                                                        var damage = if (timeRemainingFraction > 0.5f) Random.nextInt(35, 50) else Random.nextInt(20, 30)
                                                        val isCritical = Random.nextFloat() < 0.2f
                                                        if (isCritical) damage *= 2
                                                        if (isPowerSurgeActive) damage *= 2

                                                        bossHp = (bossHp - damage).coerceAtLeast(0)
                                                        totalDamageDealt += damage

                                                        score += damage * 5
                                                        floatingDamageText = if (isCritical) "-$damage CRIT! ⚡" else "-$damage"
                                                        floatingDamageIsPlayer = false
                                                        damageTrigger = System.currentTimeMillis()

                                                        if (settingsState?.gameSoundEnabled != false) gameViewModel.soundManager.playBossHitSound()
                                                        if (settingsState?.gameHapticsEnabled != false) gameViewModel.hapticHelper.vibrateSuccess()

                                                        coroutineScope.launch {
                                                            delay(800)
                                                            if (bossHp <= 0) {
                                                                gameState = "VICTORY"
                                                            } else if (currentCardIndex + 1 < gameCards.size) {
                                                                currentCardIndex++
                                                            } else {
                                                                currentCardIndex = 0
                                                            }
                                                        }
                                                    } else {
                                                        // Wrong Answer -> Boss hits
                                                        isAnswerCorrect = false
                                                        val bossDamage = Random.nextInt(20, 30)
                                                        playerHp = (playerHp - bossDamage).coerceAtLeast(0)
                                                        totalDamageTaken += bossDamage

                                                        floatingDamageText = "-$bossDamage"
                                                        floatingDamageIsPlayer = true
                                                        damageTrigger = System.currentTimeMillis()

                                                        if (settingsState?.gameSoundEnabled != false) gameViewModel.soundManager.playBossAttackSound()
                                                        if (settingsState?.gameHapticsEnabled != false) gameViewModel.hapticHelper.vibrateError()

                                                        coroutineScope.launch {
                                                            delay(800)
                                                            if (playerHp <= 0) {
                                                                gameState = "DEFEAT"
                                                            } else if (currentCardIndex + 1 < gameCards.size) {
                                                                currentCardIndex++
                                                            } else {
                                                                currentCardIndex = 0
                                                            }
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(60.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = btnBg),
                                                shape = RoundedCornerShape(14.dp),
                                                enabled = selectedOptionIndex == null
                                            ) {
                                                Text(optionText, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (damageTrigger > 0L && floatingDamageText != null) {
                    FloatingScoreText(
                        scoreText = floatingDamageText!!,
                        isPositive = !floatingDamageIsPlayer,
                        trigger = damageTrigger,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }
        return
    }

    // Victory Screen
    if (gameState == "VICTORY") {
        val xpEarned = (score / GameType.BOSS_BATTLE.xpDivisor).coerceAtMost(150)

        LaunchedEffect(Unit) {
            gameViewModel.saveGameResult(
                GameSessionResult(
                    gameType = GameType.BOSS_BATTLE,
                    finalScore = score,
                    totalQuestions = questionsAnswered,
                    correctCount = correctAnswersCount,
                    damageDealt = totalDamageDealt,
                    damageTaken = totalDamageTaken,
                    xpEarned = xpEarned,
                    starsEarned = 3
                )
            )
            if (settingsState?.gameSoundEnabled != false) gameViewModel.soundManager.playVictoryFanfare()
        }

        Scaffold { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(modifier = Modifier.height(20.dp))

                    Text("VICTORY! 🏆", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                    Text("Defeated $bossName", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Spacer(modifier = Modifier.height(20.dp))

                    Text("$score", fontSize = 60.sp, fontWeight = FontWeight.ExtraBold, color = roseColor)
                    Text("FINAL SCORE", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Spacer(modifier = Modifier.height(24.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatRow("Total Damage Dealt", "⚔️ $totalDamageDealt HP")
                            StatRow("Loot Drop", "🏅 Rare Drop: Battle Badge")
                            StatRow("XP Bonus", "+$xpEarned XP")
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { gameState = "PRE_GAME" },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = roseColor),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Next Battle ⚔️", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onBackToGames,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Back to Games")
                    }
                }
            }
        }
        return
    }

    // Defeat Screen
    if (gameState == "DEFEAT") {
        Scaffold { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(modifier = Modifier.height(30.dp))

                    Text("DEFEATED! 💀", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.Red)
                    Text("You were vanquished by $bossName", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Spacer(modifier = Modifier.height(30.dp))

                    Text("Nicht aufgeben! (Don't give up!)", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Review your weak cards and try again.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { gameState = "PRE_GAME" },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = roseColor),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Try Again ⚔️", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onBackToGames,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Back to Games")
                    }
                }
            }
        }
    }
}
