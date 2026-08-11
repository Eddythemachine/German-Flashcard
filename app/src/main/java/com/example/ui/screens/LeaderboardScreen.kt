package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GameScoreRecord
import com.example.data.model.GameType
import com.example.ui.viewmodel.GameViewModel
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardScreen(
    gameViewModel: GameViewModel,
    onBack: () -> Unit
) {
    val scores by gameViewModel.gameScores.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Game Records & Stats", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("My Records", fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("All Games Summary", fontWeight = FontWeight.Bold) }
                )
            }

            if (selectedTab == 0) {
                MyRecordsTab(scores = scores)
            } else {
                AllGamesSummaryTab(scores = scores)
            }
        }
    }
}

@Composable
fun MyRecordsTab(scores: Map<String, GameScoreRecord>) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(GameType.entries.size) { index ->
            val gameType = GameType.entries[index]
            val record = scores[gameType.id] ?: GameScoreRecord(gameId = gameType.id)

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = Color(gameType.colorHex).copy(alpha = 0.15f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(text = gameType.iconEmoji, fontSize = 20.sp)
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = gameType.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = "${record.gamesPlayed} games played",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF59E0B).copy(alpha = 0.15f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = Color(0xFFD97706),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${record.highScore} pts",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = Color(0xFFB45309)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        StatBadge(label = "Last Score", value = "${record.lastScore}")
                        StatBadge(label = "Best Streak", value = "🔥 ${record.bestStreak}")
                        StatBadge(label = "Best Accuracy", value = "${record.bestAccuracyPct}%")
                    }

                    if (record.scoreHistory.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Recent Performance (Last 5 Games)",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ScoreLineChart(
                            history = record.scoreHistory,
                            color = Color(gameType.colorHex)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatBadge(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ScoreLineChart(history: List<Int>, color: Color) {
    if (history.isEmpty()) return
    val maxVal = history.maxOrNull()?.coerceAtLeast(1) ?: 1

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .padding(horizontal = 8.dp)
    ) {
        val width = size.width
        val height = size.height
        val points = mutableListOf<Offset>()

        val stepX = if (history.size > 1) width / (history.size - 1) else width / 2

        history.forEachIndexed { i, score ->
            val x = if (history.size == 1) width / 2 else i * stepX
            val y = height - (score.toFloat() / maxVal.toFloat() * (height - 10f))
            points.add(Offset(x, y))
        }

        // Draw dotted baseline
        drawLine(
            color = Color.Gray.copy(alpha = 0.2f),
            start = Offset(0f, height),
            end = Offset(width, height),
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
        )

        // Draw connecting path
        if (points.size > 1) {
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 1 until points.size) {
                    lineTo(points[i].x, points[i].y)
                }
            }
            drawPath(path = path, color = color, style = Stroke(width = 4f))
        }

        // Draw points
        points.forEach { pt ->
            drawCircle(color = color, radius = 6f, center = pt)
            drawCircle(color = Color.White, radius = 3f, center = pt)
        }
    }
}

@Composable
fun AllGamesSummaryTab(scores: Map<String, GameScoreRecord>) {
    val totalGames = scores.values.sumOf { it.gamesPlayed }
    val totalXpEstimated = scores.entries.sumOf { (id, record) ->
        val gameType = GameType.entries.find { it.id == id } ?: GameType.SPEED_BLITZ
        (record.highScore / gameType.xpDivisor).coerceAtMost(150)
    }
    val favGame = GameType.entries.maxByOrNull { scores[it.id]?.gamesPlayed ?: 0 }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "🎮 $totalGames", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text(text = "Games Played", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "⚡ $totalXpEstimated", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text(text = "Est. Game XP", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = favGame?.iconEmoji ?: "🎮", fontSize = 20.sp)
                        Text(text = "Fav: ${favGame?.title ?: "None"}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Skill Distribution Radar",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "Relative mastery across all 5 mini-games",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    RadarChart(scores = scores)
                }
            }
        }
    }
}

@Composable
fun RadarChart(scores: Map<String, GameScoreRecord>) {
    Canvas(
        modifier = Modifier
            .size(240.dp)
            .padding(10.dp)
    ) {
        val center = Offset(size.width / 2, size.height / 2)
        val radius = size.width / 2.6f
        val numSides = GameType.entries.size

        // Benchmarks for max scores per game
        val maxBenchmarks = mapOf(
            "speed_blitz" to 1500f,
            "card_match" to 1000f,
            "word_scramble" to 1500f,
            "falling_words" to 1200f,
            "boss_battle" to 2000f
        )

        // Draw background radar webs (3 concentric 5-polygons)
        for (step in 1..3) {
            val r = radius * (step / 3f)
            val path = Path()
            for (i in 0 until numSides) {
                val angle = (i * (360f / numSides) - 90f) * (Math.PI / 180f)
                val x = center.x + (r * cos(angle)).toFloat()
                val y = center.y + (r * sin(angle)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path = path, color = Color.Gray.copy(alpha = 0.2f), style = Stroke(width = 2f))
        }

        // Draw axis spokes
        val scorePoints = mutableListOf<Offset>()
        for (i in 0 until numSides) {
            val game = GameType.entries[i]
            val angle = (i * (360f / numSides) - 90f) * (Math.PI / 180f)
            val outerX = center.x + (radius * cos(angle)).toFloat()
            val outerY = center.y + (radius * sin(angle)).toFloat()

            drawLine(
                color = Color.Gray.copy(alpha = 0.25f),
                start = center,
                end = Offset(outerX, outerY),
                strokeWidth = 2f
            )

            // Score point
            val highScore = (scores[game.id]?.highScore ?: 0).toFloat()
            val benchmark = maxBenchmarks[game.id] ?: 1000f
            val ratio = (highScore / benchmark).coerceIn(0.1f, 1f)
            val ptX = center.x + (radius * ratio * cos(angle)).toFloat()
            val ptY = center.y + (radius * ratio * sin(angle)).toFloat()
            scorePoints.add(Offset(ptX, ptY))
        }

        // Draw performance polygon
        if (scorePoints.size == numSides) {
            val polyPath = Path().apply {
                moveTo(scorePoints.first().x, scorePoints.first().y)
                for (i in 1 until scorePoints.size) {
                    lineTo(scorePoints[i].x, scorePoints[i].y)
                }
                close()
            }
            drawPath(
                path = polyPath,
                color = Color(0xFF7C3AED).copy(alpha = 0.35f)
            )
            drawPath(
                path = polyPath,
                color = Color(0xFF7C3AED),
                style = Stroke(width = 4f)
            )

            scorePoints.forEach { pt ->
                drawCircle(color = Color(0xFF7C3AED), radius = 6f, center = pt)
                drawCircle(color = Color.White, radius = 3f, center = pt)
            }
        }
    }
}
