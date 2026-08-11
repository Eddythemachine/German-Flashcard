package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class GameType(
    val id: String,
    val title: String,
    val description: String,
    val colorHex: Long,
    val difficulty: GameDifficulty,
    val iconEmoji: String,
    val minCardsRequired: Int = 10,
    val xpDivisor: Int = 10
) {
    SPEED_BLITZ(
        id = "speed_blitz",
        title = "Speed Blitz",
        description = "Rapid-fire multiple choice. Answer fast before the countdown timer runs out!",
        colorHex = 0xFF7C3AED,
        difficulty = GameDifficulty.MEDIUM,
        iconEmoji = "⚡",
        minCardsRequired = 10,
        xpDivisor = 10
    ),
    CARD_MATCH(
        id = "card_match",
        title = "Card Match",
        description = "Flip face-down cards to find matching German and English vocabulary pairs.",
        colorHex = 0xFF0D9488,
        difficulty = GameDifficulty.EASY,
        iconEmoji = "🧩",
        minCardsRequired = 10,
        xpDivisor = 8
    ),
    WORD_SCRAMBLE(
        id = "word_scramble",
        title = "Word Scramble",
        description = "Unscramble letter tiles to spell the German word in the correct order.",
        colorHex = 0xFF4F46E5,
        difficulty = GameDifficulty.HARD,
        iconEmoji = "🌪️",
        minCardsRequired = 10,
        xpDivisor = 5
    ),
    FALLING_WORDS(
        id = "falling_words",
        title = "Falling Words",
        description = "Words drop from the top. Type or select the correct translation before they hit bottom!",
        colorHex = 0xFFF59E0B,
        difficulty = GameDifficulty.HARD,
        iconEmoji = "💣",
        minCardsRequired = 15,
        xpDivisor = 6
    ),
    BOSS_BATTLE(
        id = "boss_battle",
        title = "Boss Battle",
        description = "RPG-style battle! Answer correctly to slash the monster HP before it attacks you.",
        colorHex = 0xFFF43F5E,
        difficulty = GameDifficulty.MEDIUM,
        iconEmoji = "👾",
        minCardsRequired = 10,
        xpDivisor = 4
    ),
    TRANSLATION_CHALLENGE(
        id = "translation_challenge",
        title = "Translation Challenge",
        description = "Translate between German and English — the classic way",
        colorHex = 0xFFF59E0B,
        difficulty = GameDifficulty.MEDIUM,
        iconEmoji = "🌍",
        minCardsRequired = 10,
        xpDivisor = 5
    )
}

enum class GameDifficulty(val label: String, val emoji: String, val colorHex: Long) {
    EASY("Easy", "🟢", 0xFF10B981),
    MEDIUM("Medium", "🟡", 0xFFF59E0B),
    HARD("Hard", "🔴", 0xFFEF4444)
}

sealed class CardSourceFilter {
    object TranslationDeck : CardSourceFilter() { override fun label() = "🌍 Translation Deck" }
    object All : CardSourceFilter() { override fun label() = "All Cards" }
    data class Deck(val deckId: Long, val deckName: String) : CardSourceFilter() {
        override fun label() = if (deckName.length > 12) deckName.take(12) + "…" else deckName
    }
    data class Chapter(val deckId: Long, val chapterIndex: Int, val chapterName: String) : CardSourceFilter() {
        override fun label() = if (chapterName.length > 12) chapterName.take(12) + "…" else chapterName
    }
    object DueToday : CardSourceFilter() { override fun label() = "Due Today" }
    object WeakCards : CardSourceFilter() { override fun label() = "Weak Cards" }
    object Favourites : CardSourceFilter() { override fun label() = "Favourites" }
    object LearnedCards : CardSourceFilter() { override fun label() = "🎓 Learned Cards" }
    data class CustomSelection(
        val selectedDeckIds: Set<Long> = emptySet(),
        val selectedCardIds: Set<Long> = emptySet(),
        val customLabel: String = ""
    ) : CardSourceFilter() {
        override fun label(): String {
            if (customLabel.isNotBlank()) return customLabel
            return if (selectedCardIds.isNotEmpty()) {
                "🎯 ${selectedCardIds.size} Cards"
            } else if (selectedDeckIds.isNotEmpty()) {
                "🎯 ${selectedDeckIds.size} Decks"
            } else {
                "🎯 Custom Selection"
            }
        }
    }

    abstract fun label(): String
}

data class GameScoreRecord(
    val gameId: String = "",
    val highScore: Int = 0,
    val lastScore: Int = 0,
    val gamesPlayed: Int = 0,
    val bestStreak: Int = 0,
    val bestAccuracyPct: Int = 0,
    val scoreHistory: List<Int> = emptyList(), // last 5 scores for line graph
    val dateOfHighScore: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class GameSessionResult(
    val gameType: GameType,
    val finalScore: Int,
    val totalQuestions: Int,
    val correctCount: Int,
    val longestCombo: Int = 0,
    val fastestAnswerMs: Long = 0L,
    val survivalTimeSeconds: Int = 0,
    val xpEarned: Int,
    val starsEarned: Int,
    val maxLevel: Int = 1,
    val damageDealt: Int = 0,
    val damageTaken: Int = 0,
    val missedWords: List<Pair<String, String>> = emptyList() // German to English pairs missed
)
