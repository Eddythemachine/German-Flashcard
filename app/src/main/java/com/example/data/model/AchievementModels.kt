package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class AchievementRarity(
    val displayName: String,
    val colorHex: Long,
    val globalPercentage: String
) {
    COMMON("Common", 0xFF9CA3AF, "78.5%"),
    UNCOMMON("Uncommon", 0xFF3B82F6, "42.1%"),
    RARE("Rare", 0xFF8B5CF6, "18.3%"),
    EPIC("Epic", 0xFFEC4899, "6.2%"),
    LEGENDARY("Legendary", 0xFFF59E0B, "1.9%"),
    MYTHIC("Mythic", 0xFF10B981, "0.3%");

    val color: Color
        get() = Color(colorHex)
}

enum class AchievementCategory(
    val id: String,
    val displayName: String,
    val icon: String
) {
    ALL("all", "All Badges", "✨"),
    STREAKS("streaks", "Streaks", "🔥"),
    VOLUME("volume", "Review Volume", "⚡"),
    MASTERY("mastery", "Cards Learned", "🧠"),
    VOCAB("vocab", "Topic Mastery", "📚"),
    SKILLS("skills", "Audio & Speech", "🗣️"),
    SPEED("speed", "Speed & Precision", "🎯"),
    SECRET("secret", "Secret & Special", "🕵️")
}

enum class AchievementStatusFilter(val displayName: String) {
    ALL("All"),
    UNLOCKED("Unlocked"),
    IN_PROGRESS("In Progress"),
    LOCKED("Locked")
}

data class Achievement(
    val id: String,
    val icon: String,
    val name: String,
    val category: AchievementCategory,
    val tierLevel: Int = 1,
    val condition: String,
    val isUnlocked: Boolean = false,
    val unlockedDate: String? = null,
    val currentProgress: Int = 0,
    val targetProgress: Int = 1,
    val xpReward: Int = 50,
    val rarity: AchievementRarity = AchievementRarity.COMMON,
    val isSecret: Boolean = false
) {
    val progressFraction: Float
        get() = if (targetProgress > 0) {
            (currentProgress.toFloat() / targetProgress.toFloat()).coerceIn(0f, 1f)
        } else if (isUnlocked) {
            1f
        } else {
            0f
        }
}

/**
 * Programmatic Matrix Generator capable of mapping indices 0..5999 to 6,000 distinct achievements.
 * Keeps memory footprint O(1) and enables lazy evaluation across thousands of items.
 */
object MatrixAchievementGenerator {

    const val TOTAL_MATRIX_COUNT = 6000

    private val TOPICS = arrayOf(
        "German Basics A1", "Elementary A2", "Intermediate B1", "Upper Intermediate B2",
        "Advanced C1", "Mastery C2", "Essential Verbs", "Common Nouns", "Travel & Transport",
        "Business German", "Grammar Essentials", "German Slang", "Food & Dining", "Tech & Innovation",
        "Science & Nature", "Medical & Health", "Culture & History", "Idioms & Proverbs", "Daily Phrases", "Expressive Vocabulary"
    )

    private val TOPIC_EMOJIS = arrayOf(
        "🇩🇪", "📗", "📘", "📙", "📕", "👑", "🏃", "🏷️", "✈️", "💼",
        "📐", "💬", "🥨", "💻", "🔬", "🏥", "🎭", "💡", "🗣️", "🌟"
    )

    /**
     * Lazy Generator function that constructs an achievement on demand by index.
     */
    fun getAchievementByIndex(
        index: Int,
        unlockedSet: Set<String>,
        unlockedDateMap: Map<String, String>,
        userStats: AchievementUserStats
    ): Achievement {
        val safeIndex = index.coerceIn(0, TOTAL_MATRIX_COUNT - 1)

        return when {
            // 0..15: Legacy Curated Classic Badges
            safeIndex in 0..15 -> getClassicBadge(safeIndex, unlockedSet, unlockedDateMap, userStats)

            // 16..115: 100 Streak Tiers
            safeIndex in 16..115 -> getStreakBadge(safeIndex - 16, unlockedSet, unlockedDateMap, userStats)

            // 116..615: 500 Review Volume Tiers
            safeIndex in 116..615 -> getVolumeBadge(safeIndex - 116, unlockedSet, unlockedDateMap, userStats)

            // 616..1115: 500 Cards Learned Tiers
            safeIndex in 616..1115 -> getLearnedBadge(safeIndex - 616, unlockedSet, unlockedDateMap, userStats)

            // 1116..3115: 2,000 Topic Mastery Tiers (20 Topics x 100 Tiers)
            safeIndex in 1116..3115 -> getTopicMasteryBadge(safeIndex - 1116, unlockedSet, unlockedDateMap, userStats)

            // 3116..3415: 300 Skill Tiers (Pronunciation, Dictation, Audio)
            safeIndex in 3116..3415 -> getSkillBadge(safeIndex - 3116, unlockedSet, unlockedDateMap, userStats)

            // 3416..3915: 500 Speed & Accuracy Tiers
            safeIndex in 3416..3915 -> getSpeedBadge(safeIndex - 3416, unlockedSet, unlockedDateMap, userStats)

            // 3916..5999: 2,084 Secret & Special Matrix Badges
            else -> getSecretMatrixBadge(safeIndex - 3916, unlockedSet, unlockedDateMap, userStats)
        }
    }

    private fun getClassicBadge(
        idx: Int,
        unlockedSet: Set<String>,
        unlockedDateMap: Map<String, String>,
        userStats: AchievementUserStats
    ): Achievement {
        val (id, icon, name, cond, target, cat, rarity, xp) = when (idx) {
            0 -> Tuple8("FIRST_STEPS", "🌱", "First Steps", "Review your first card", 1, AchievementCategory.VOLUME, AchievementRarity.COMMON, 50)
            1 -> Tuple8("ON_FIRE", "🔥", "On Fire", "Reach a 7-day study streak", 7, AchievementCategory.STREAKS, AchievementRarity.UNCOMMON, 100)
            2 -> Tuple8("DIAMOND_STREAK", "💎", "Diamond Streak", "Reach a 30-day study streak", 30, AchievementCategory.STREAKS, AchievementRarity.RARE, 250)
            3 -> Tuple8("BOOKWORM", "📚", "Bookworm", "Complete your first deck", 1, AchievementCategory.MASTERY, AchievementRarity.UNCOMMON, 100)
            4 -> Tuple8("SPEED_DEMON", "⚡", "Speed Demon", "Review 50 cards in one session", 50, AchievementCategory.SPEED, AchievementRarity.RARE, 150)
            5 -> Tuple8("SHARPSHOOTER", "🎯", "Sharpshooter", "Get 10 consecutive Easy ratings", 10, AchievementCategory.SPEED, AchievementRarity.EPIC, 200)
            6 -> Tuple8("NIGHT_OWL", "🌙", "Night Owl", "Study after midnight (00:00 - 05:00)", 1, AchievementCategory.SECRET, AchievementRarity.UNCOMMON, 100)
            7 -> Tuple8("EARLY_BIRD", "☀️", "Early Bird", "Study early morning (05:00 - 07:00)", 1, AchievementCategory.SECRET, AchievementRarity.UNCOMMON, 100)
            8 -> Tuple8("PERSISTENT", "💪", "Persistent", "Rate a card Again 5 times then get Easy", 5, AchievementCategory.SPEED, AchievementRarity.RARE, 150)
            9 -> Tuple8("MEMORY_PALACE", "🧠", "Memory Palace", "Have 500 cards in Learned status", 500, AchievementCategory.MASTERY, AchievementRarity.EPIC, 300)
            10 -> Tuple8("SPEAK_UP", "🗣️", "Speak Up", "Use pronunciation mode 10 times", 10, AchievementCategory.SKILLS, AchievementRarity.UNCOMMON, 100)
            11 -> Tuple8("TYPIST", "✍️", "Typist", "Complete 20 typed answer sessions", 20, AchievementCategory.SKILLS, AchievementRarity.RARE, 150)
            12 -> Tuple8("SHARP_EARS", "👂", "Sharp Ears", "Complete 10 dictation exercises", 10, AchievementCategory.SKILLS, AchievementRarity.UNCOMMON, 100)
            13 -> Tuple8("CENTURION", "🏆", "Centurion", "Review 100 cards in a single day", 100, AchievementCategory.VOLUME, AchievementRarity.EPIC, 250)
            14 -> Tuple8("GRADUATE", "🎓", "Graduate", "Reach B1 level (CEFR)", 1, AchievementCategory.VOCAB, AchievementRarity.EPIC, 400)
            else -> Tuple8("MEISTER", "👑", "Meister", "Reach C2 level (CEFR)", 1, AchievementCategory.VOCAB, AchievementRarity.LEGENDARY, 1000)
        }

        val curProgress = when (id) {
            "FIRST_STEPS", "CENTURION" -> userStats.dailyReviewsCount.coerceAtMost(target)
            "ON_FIRE", "DIAMOND_STREAK" -> userStats.streakDays
            "MEMORY_PALACE" -> userStats.learnedCardsCount
            "SPEAK_UP" -> userStats.pronunciationCount
            "TYPIST" -> userStats.typistCount
            "SHARP_EARS" -> userStats.dictationCount
            else -> if (unlockedSet.contains(id)) target else 0
        }

        val isUnlocked = unlockedSet.contains(id) || curProgress >= target
        val unlockedDate = unlockedDateMap[id]

        return Achievement(
            id = id,
            icon = icon,
            name = name,
            category = cat,
            tierLevel = 1,
            condition = cond,
            isUnlocked = isUnlocked,
            unlockedDate = unlockedDate,
            currentProgress = curProgress,
            targetProgress = target,
            xpReward = xp,
            rarity = rarity,
            isSecret = cat == AchievementCategory.SECRET
        )
    }

    private fun getStreakBadge(
        tierOffset: Int,
        unlockedSet: Set<String>,
        unlockedDateMap: Map<String, String>,
        userStats: AchievementUserStats
    ): Achievement {
        val tier = tierOffset + 1
        val id = "STREAK_TIER_$tier"
        val targetDays = when {
            tier <= 10 -> tier * 2
            tier <= 30 -> 20 + (tier - 10) * 5
            tier <= 70 -> 120 + (tier - 30) * 10
            else -> 520 + (tier - 70) * 15
        }
        val rarity = when {
            tier <= 10 -> AchievementRarity.COMMON
            tier <= 30 -> AchievementRarity.UNCOMMON
            tier <= 60 -> AchievementRarity.RARE
            tier <= 85 -> AchievementRarity.EPIC
            else -> AchievementRarity.LEGENDARY
        }
        val isUnlocked = unlockedSet.contains(id) || userStats.streakDays >= targetDays

        return Achievement(
            id = id,
            icon = if (tier > 80) "🔥👑" else "🔥",
            name = "Streak Titan: Tier $tier",
            category = AchievementCategory.STREAKS,
            tierLevel = tier,
            condition = "Maintain a continuous study streak of $targetDays days",
            isUnlocked = isUnlocked,
            unlockedDate = unlockedDateMap[id],
            currentProgress = userStats.streakDays,
            targetProgress = targetDays,
            xpReward = 50 + tier * 15,
            rarity = rarity
        )
    }

    private fun getVolumeBadge(
        tierOffset: Int,
        unlockedSet: Set<String>,
        unlockedDateMap: Map<String, String>,
        userStats: AchievementUserStats
    ): Achievement {
        val tier = tierOffset + 1
        val id = "VOLUME_TIER_$tier"
        val targetReviews = when {
            tier <= 50 -> tier * 25
            tier <= 200 -> 1250 + (tier - 50) * 100
            else -> 16250 + (tier - 200) * 250
        }
        val rarity = when {
            tier <= 50 -> AchievementRarity.COMMON
            tier <= 150 -> AchievementRarity.UNCOMMON
            tier <= 300 -> AchievementRarity.RARE
            tier <= 450 -> AchievementRarity.EPIC
            else -> AchievementRarity.LEGENDARY
        }
        val isUnlocked = unlockedSet.contains(id) || userStats.totalReviewsCount >= targetReviews

        return Achievement(
            id = id,
            icon = "⚡",
            name = "Review Marathoner: Tier $tier",
            category = AchievementCategory.VOLUME,
            tierLevel = tier,
            condition = "Review $targetReviews flashcards in total across all decks",
            isUnlocked = isUnlocked,
            unlockedDate = unlockedDateMap[id],
            currentProgress = userStats.totalReviewsCount,
            targetProgress = targetReviews,
            xpReward = 40 + tier * 10,
            rarity = rarity
        )
    }

    private fun getLearnedBadge(
        tierOffset: Int,
        unlockedSet: Set<String>,
        unlockedDateMap: Map<String, String>,
        userStats: AchievementUserStats
    ): Achievement {
        val tier = tierOffset + 1
        val id = "MASTERY_TIER_$tier"
        val targetLearned = when {
            tier <= 50 -> tier * 10
            tier <= 200 -> 500 + (tier - 50) * 50
            else -> 8000 + (tier - 200) * 100
        }
        val rarity = when {
            tier <= 40 -> AchievementRarity.COMMON
            tier <= 120 -> AchievementRarity.UNCOMMON
            tier <= 250 -> AchievementRarity.RARE
            tier <= 400 -> AchievementRarity.EPIC
            else -> AchievementRarity.LEGENDARY
        }
        val isUnlocked = unlockedSet.contains(id) || userStats.learnedCardsCount >= targetLearned

        return Achievement(
            id = id,
            icon = "🧠",
            name = "Memory Architect: Tier $tier",
            category = AchievementCategory.MASTERY,
            tierLevel = tier,
            condition = "Achieve Learned status on $targetLearned cards",
            isUnlocked = isUnlocked,
            unlockedDate = unlockedDateMap[id],
            currentProgress = userStats.learnedCardsCount,
            targetProgress = targetLearned,
            xpReward = 60 + tier * 12,
            rarity = rarity
        )
    }

    private fun getTopicMasteryBadge(
        offset: Int,
        unlockedSet: Set<String>,
        unlockedDateMap: Map<String, String>,
        userStats: AchievementUserStats
    ): Achievement {
        val topicIdx = (offset / 100) % TOPICS.size
        val tier = (offset % 100) + 1
        val topicName = TOPICS[topicIdx]
        val emoji = TOPIC_EMOJIS[topicIdx]
        val id = "TOPIC_${topicIdx}_TIER_$tier"

        val targetCards = tier * 15
        val rarity = when {
            tier <= 20 -> AchievementRarity.COMMON
            tier <= 50 -> AchievementRarity.UNCOMMON
            tier <= 75 -> AchievementRarity.RARE
            tier <= 95 -> AchievementRarity.EPIC
            else -> AchievementRarity.MYTHIC
        }
        val isUnlocked = unlockedSet.contains(id) || userStats.learnedCardsCount >= targetCards

        return Achievement(
            id = id,
            icon = emoji,
            name = "$topicName Master: Tier $tier",
            category = AchievementCategory.VOCAB,
            tierLevel = tier,
            condition = "Master $targetCards vocabulary cards in $topicName",
            isUnlocked = isUnlocked,
            unlockedDate = unlockedDateMap[id],
            currentProgress = userStats.learnedCardsCount,
            targetProgress = targetCards,
            xpReward = 50 + tier * 15,
            rarity = rarity
        )
    }

    private fun getSkillBadge(
        offset: Int,
        unlockedSet: Set<String>,
        unlockedDateMap: Map<String, String>,
        userStats: AchievementUserStats
    ): Achievement {
        val skillType = offset / 100 // 0=Pronunciation, 1=Dictation, 2=Audio
        val tier = (offset % 100) + 1
        val (skillName, emoji, counterVal) = when (skillType) {
            0 -> Triple("Pronunciation Ace", "🗣️", userStats.pronunciationCount)
            1 -> Triple("Dictation Master", "✍️", userStats.dictationCount)
            else -> Triple("Audio Specialist", "🎧", userStats.audioCount)
        }
        val id = "SKILL_${skillType}_TIER_$tier"
        val targetCount = tier * 10

        val rarity = when {
            tier <= 20 -> AchievementRarity.COMMON
            tier <= 50 -> AchievementRarity.UNCOMMON
            tier <= 75 -> AchievementRarity.RARE
            tier <= 90 -> AchievementRarity.EPIC
            else -> AchievementRarity.LEGENDARY
        }
        val isUnlocked = unlockedSet.contains(id) || counterVal >= targetCount

        return Achievement(
            id = id,
            icon = emoji,
            name = "$skillName: Tier $tier",
            category = AchievementCategory.SKILLS,
            tierLevel = tier,
            condition = "Complete $targetCount $skillName practice sessions",
            isUnlocked = isUnlocked,
            unlockedDate = unlockedDateMap[id],
            currentProgress = counterVal,
            targetProgress = targetCount,
            xpReward = 45 + tier * 10,
            rarity = rarity
        )
    }

    private fun getSpeedBadge(
        offset: Int,
        unlockedSet: Set<String>,
        unlockedDateMap: Map<String, String>,
        userStats: AchievementUserStats
    ): Achievement {
        val speedType = offset / 100 // 0..4
        val tier = (offset % 100) + 1
        val (name, emoji, target) = when (speedType) {
            0 -> Triple("Rapid Reviewer", "⚡", tier * 20)
            1 -> Triple("Sharpshooter Precision", "🎯", tier * 5)
            2 -> Triple("Perfect Recall", "🌟", tier * 10)
            3 -> Triple("Lightning Answers", "🚀", tier * 15)
            else -> Triple("Focus Champion", "🏆", tier * 25)
        }
        val id = "SPEED_${speedType}_TIER_$tier"
        val curVal = userStats.totalReviewsCount

        val rarity = when {
            tier <= 20 -> AchievementRarity.COMMON
            tier <= 50 -> AchievementRarity.UNCOMMON
            tier <= 75 -> AchievementRarity.RARE
            tier <= 90 -> AchievementRarity.EPIC
            else -> AchievementRarity.MYTHIC
        }
        val isUnlocked = unlockedSet.contains(id) || curVal >= target

        return Achievement(
            id = id,
            icon = emoji,
            name = "$name: Tier $tier",
            category = AchievementCategory.SPEED,
            tierLevel = tier,
            condition = "Achieve $target speed milestone reviews with high accuracy",
            isUnlocked = isUnlocked,
            unlockedDate = unlockedDateMap[id],
            currentProgress = curVal,
            targetProgress = target,
            xpReward = 50 + tier * 12,
            rarity = rarity
        )
    }

    private fun getSecretMatrixBadge(
        offset: Int,
        unlockedSet: Set<String>,
        unlockedDateMap: Map<String, String>,
        userStats: AchievementUserStats
    ): Achievement {
        val secretNum = offset + 1
        val id = "SECRET_BADGE_$secretNum"

        val emojis = arrayOf("🕵️", "🔮", "🌌", "🏛️", "🔑", "📜", "🛡️", "⚔️", "🌠", "💎")
        val emoji = emojis[secretNum % emojis.size]

        val target = 5 + (secretNum % 50) * 10
        val isUnlocked = unlockedSet.contains(id)

        val rarity = when {
            secretNum % 10 == 0 -> AchievementRarity.MYTHIC
            secretNum % 5 == 0 -> AchievementRarity.LEGENDARY
            secretNum % 3 == 0 -> AchievementRarity.EPIC
            secretNum % 2 == 0 -> AchievementRarity.RARE
            else -> AchievementRarity.UNCOMMON
        }

        return Achievement(
            id = id,
            icon = emoji,
            name = "Secret Mystery Badge #$secretNum",
            category = AchievementCategory.SECRET,
            tierLevel = (secretNum / 50) + 1,
            condition = "Hidden criteria: Discover special milestone #$secretNum through dedicated study habits",
            isUnlocked = isUnlocked,
            unlockedDate = unlockedDateMap[id],
            currentProgress = if (isUnlocked) target else (userStats.totalReviewsCount % target),
            targetProgress = target,
            xpReward = 100 + (secretNum % 20) * 25,
            rarity = rarity,
            isSecret = true
        )
    }
}

data class AchievementUserStats(
    val streakDays: Int = 1,
    val totalReviewsCount: Int = 0,
    val dailyReviewsCount: Int = 0,
    val learnedCardsCount: Int = 0,
    val pronunciationCount: Int = 0,
    val dictationCount: Int = 0,
    val typistCount: Int = 0,
    val audioCount: Int = 0
)

private data class Tuple8<A, B, C, D, E, F, G, H>(
    val a: A, val b: B, val c: C, val d: D, val e: E, val f: F, val g: G, val h: H
)
