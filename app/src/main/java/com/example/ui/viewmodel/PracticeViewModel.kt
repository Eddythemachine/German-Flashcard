package com.example.ui.viewmodel

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.model.FlashcardEntity
import com.example.data.model.ReviewRating
import com.example.data.repository.FlashcardRepository
import com.example.data.repository.StreakDataStoreManager
import com.example.ui.theme.FlashBlueBG
import com.example.ui.theme.FlashGreenBG
import com.example.ui.theme.FlashOrangeBG
import com.example.ui.theme.FlashRedBG
import com.example.ui.theme.SurfaceBackground
import com.example.utils.HapticHelper
import com.example.utils.TtsManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class PracticeUiState(
    val currentDeckId: Long = 0L,
    val deckName: String = "",
    val cards: List<FlashcardEntity> = emptyList(),
    val currentIndex: Int = 0,
    val isFlipped: Boolean = false,
    val showEnglishQuestion: Boolean = false,
    val showEnglishAnswer: Boolean = false,
    val flashColor: Color = Color.Unspecified,
    val isSessionFinished: Boolean = false,
    val reviewedCountInSession: Int = 0,
    val correctCountInSession: Int = 0,
    val isAutoPlay: Boolean = false,
    val autoReadAloud: Boolean = true,
    val currentChapterIndex: Int? = null,
    val chapterName: String? = null,
    val hasNextChapter: Boolean = false
)

class PracticeViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    val repository = FlashcardRepository(db.deckDao(), db.flashcardDao(), db.reviewLogDao())

    val ttsManager = TtsManager(application)
    val hapticHelper = HapticHelper(application)
    val streakManager = StreakDataStoreManager(application)
    val xpManager = com.example.data.repository.XpAndCefrManager(application)
    val achievementManager = com.example.data.repository.AchievementManager(application)

    private val _uiState = MutableStateFlow(PracticeUiState())
    val uiState: StateFlow<PracticeUiState> = _uiState.asStateFlow()

    private var cardStartTimeMs: Long = System.currentTimeMillis()
    private var isRatingInProgress: Boolean = false
    private var autoPlayJob: Job? = null

    fun stopAutoPlay() {
        autoPlayJob?.cancel()
        autoPlayJob = null
        _uiState.value = _uiState.value.copy(isAutoPlay = false)
    }

    fun toggleAutoPlay() {
        if (_uiState.value.isAutoPlay) {
            stopAutoPlay()
        } else {
            _uiState.value = _uiState.value.copy(isAutoPlay = true)
            autoPlayJob?.cancel()
            autoPlayJob = viewModelScope.launch {
                try {
                    while (_uiState.value.isAutoPlay && !_uiState.value.isSessionFinished) {
                        val card = currentCard() ?: break
                        
                        // Speak German question if on front
                        if (!_uiState.value.isFlipped) {
                            ttsManager.speakGerman(card.germanQuestion)
                            delay(3000)
                            if (!_uiState.value.isAutoPlay || _uiState.value.isSessionFinished) break
                            _uiState.value = _uiState.value.copy(isFlipped = true)
                        }

                        // Speak German answer on back
                        val currentFlippedCard = currentCard() ?: break
                        ttsManager.speakGerman(currentFlippedCard.germanAnswer)
                        delay(3500)
                        if (!_uiState.value.isAutoPlay || _uiState.value.isSessionFinished) break

                        // Auto-advance by rating GOOD
                        rateCard(ReviewRating.GOOD)
                        delay(1000)
                    }
                } finally {
                    _uiState.value = _uiState.value.copy(isAutoPlay = false)
                }
            }
        }
    }

    fun toggleAutoReadAloud() {
        _uiState.value = _uiState.value.copy(autoReadAloud = !_uiState.value.autoReadAloud)
    }

    fun loadChapterForPractice(
        deckId: Long,
        chapterIndex: Int,
        customChapterTitle: String? = null
    ) {
        stopAutoPlay()
        viewModelScope.launch {
            val deck = db.deckDao().getDeckById(deckId)
            val deckName = deck?.name ?: "Practice Set"
            val allCards = repository.getCardsForDeckOnce(deckId)
            val chapterCards = allCards.filter { it.chapterIndex == chapterIndex }
            
            val maxChapter = allCards.maxOfOrNull { it.chapterIndex } ?: 0
            val cTitle = customChapterTitle ?: chapterCards.firstOrNull()?.chapterName ?: "Chapter ${chapterIndex + 1}"

            _uiState.value = PracticeUiState(
                currentDeckId = deckId,
                deckName = "$deckName — $cTitle",
                cards = chapterCards,
                currentIndex = 0,
                isFlipped = false,
                showEnglishQuestion = false,
                showEnglishAnswer = false,
                isSessionFinished = chapterCards.isEmpty(),
                currentChapterIndex = chapterIndex,
                chapterName = cTitle,
                hasNextChapter = chapterIndex < maxChapter
            )
            cardStartTimeMs = System.currentTimeMillis()
            isRatingInProgress = false
        }
    }

    fun startNextChapter() {
        val state = _uiState.value
        val deckId = state.currentDeckId
        val nextIdx = (state.currentChapterIndex ?: 0) + 1
        if (deckId > 0) {
            loadChapterForPractice(deckId, nextIdx)
        }
    }

    fun loadDeckForPractice(deckId: Long, customTitle: String? = null, forceAll: Boolean = false) {
        stopAutoPlay()
        viewModelScope.launch {
            val deck = db.deckDao().getDeckById(deckId)
            val deckName = customTitle ?: deck?.name ?: "Practice Set"
            repository.markDeckOpened(deckId)

            val dueCards = repository.getDueCardsForDeck(deckId).first()
            val cards = if (forceAll) {
                repository.getCardsForDeckOnce(deckId)
            } else {
                dueCards.ifEmpty { repository.getCardsForDeckOnce(deckId) }
            }

            val savedIndex = deck?.lastPracticeIndex ?: 0
            val initialIndex = if (cards.isNotEmpty() && savedIndex in cards.indices) savedIndex else 0

            _uiState.value = PracticeUiState(
                currentDeckId = deckId,
                deckName = deckName,
                cards = cards,
                currentIndex = initialIndex,
                isFlipped = false,
                showEnglishQuestion = false,
                showEnglishAnswer = false,
                isSessionFinished = cards.isEmpty()
            )
            cardStartTimeMs = System.currentTimeMillis()
            isRatingInProgress = false
        }
    }

    fun loadSpecialDeckForPractice(type: String, title: String) {
        stopAutoPlay()
        viewModelScope.launch {
            val cards = when (type) {
                "FAVORITES" -> repository.favoriteCards.first()
                "BOOKMARKS" -> repository.bookmarkedCards.first()
                "REMEMBER" -> repository.rememberCards.first()
                "RECALL_DAILY" -> repository.recallDailyCards.first()
                "COMPLETED" -> repository.completedCards.first()
                "WEAK_CARDS" -> repository.getWeakCardsOnce()
                else -> repository.getDueCardsAllDecks().first()
            }
            _uiState.value = PracticeUiState(
                deckName = title,
                cards = cards,
                currentIndex = 0,
                isFlipped = false,
                showEnglishQuestion = false,
                showEnglishAnswer = false,
                isSessionFinished = cards.isEmpty()
            )
            cardStartTimeMs = System.currentTimeMillis()
            isRatingInProgress = false
        }
    }

    fun flipCard() {
        _uiState.value = _uiState.value.copy(isFlipped = !_uiState.value.isFlipped)
    }

    fun toggleEnglishQuestion() {
        _uiState.value = _uiState.value.copy(showEnglishQuestion = !_uiState.value.showEnglishQuestion)
    }

    fun toggleEnglishAnswer() {
        _uiState.value = _uiState.value.copy(showEnglishAnswer = !_uiState.value.showEnglishAnswer)
    }

    fun speakGermanQuestion() {
        val currentCard = currentCard() ?: return
        ttsManager.speakGerman(currentCard.germanQuestion)
    }

    fun speakGermanAnswer() {
        val currentCard = currentCard() ?: return
        ttsManager.speakGerman(currentCard.germanAnswer)
    }

    fun speakEnglishAnswer() {
        val currentCard = currentCard() ?: return
        ttsManager.speakEnglish(currentCard.englishAnswer)
    }

    fun toggleFavorite() {
        val currentCard = currentCard() ?: return
        viewModelScope.launch {
            repository.toggleFavorite(currentCard.id)
            val updatedCards = _uiState.value.cards.map {
                if (it.id == currentCard.id) it.copy(isFavorite = !it.isFavorite) else it
            }
            _uiState.value = _uiState.value.copy(cards = updatedCards)
        }
    }

    fun toggleBookmark() {
        val currentCard = currentCard() ?: return
        viewModelScope.launch {
            repository.toggleBookmark(currentCard.id)
            val updatedCards = _uiState.value.cards.map {
                if (it.id == currentCard.id) it.copy(isBookmarked = !it.isBookmarked) else it
            }
            _uiState.value = _uiState.value.copy(cards = updatedCards)
        }
    }

    fun toggleRemember() {
        val currentCard = currentCard() ?: return
        viewModelScope.launch {
            repository.toggleRemember(currentCard.id)
            val updatedCards = _uiState.value.cards.map {
                if (it.id == currentCard.id) it.copy(isRemember = !it.isRemember) else it
            }
            _uiState.value = _uiState.value.copy(cards = updatedCards)
        }
    }

    fun toggleRecallDaily() {
        val currentCard = currentCard() ?: return
        viewModelScope.launch {
            repository.toggleRecallDaily(currentCard.id)
            val updatedCards = _uiState.value.cards.map {
                if (it.id == currentCard.id) it.copy(isRecallDaily = !it.isRecallDaily) else it
            }
            _uiState.value = _uiState.value.copy(cards = updatedCards)
        }
    }

    fun rateCard(rating: ReviewRating) {
        if (isRatingInProgress) return
        val currentCard = currentCard() ?: return
        val duration = System.currentTimeMillis() - cardStartTimeMs
        isRatingInProgress = true

        // Trigger haptics
        hapticHelper.triggerFeedback(rating)

        // Set background flash color
        val flashBg = when (rating) {
            ReviewRating.AGAIN -> FlashRedBG
            ReviewRating.HARD -> FlashOrangeBG
            ReviewRating.GOOD -> FlashGreenBG
            ReviewRating.EASY -> FlashBlueBG
        }

        viewModelScope.launch {
            try {
                streakManager.recordStudyActivity()

                // Award XP based on card performance
                xpManager.awardFlashcardXp(rating)

                // Track achievement counters
                achievementManager.unlockAchievement("FIRST_STEPS")
                achievementManager.checkTimeBasedAchievements()
                achievementManager.checkStreakAchievements(achievementManager.getUserStats().streakDays)
                achievementManager.checkCefrAchievements(xpManager.getLevel())

                if (rating == ReviewRating.EASY) {
                    achievementManager.incrementCounter("CONSECUTIVE_EASY", 10, "SHARPSHOOTER")
                }

                val totalReviewedInSession = _uiState.value.reviewedCountInSession + 1
                val isCorrect = (rating == ReviewRating.GOOD || rating == ReviewRating.EASY)
                val newCorrectCount = _uiState.value.correctCountInSession + (if (isCorrect) 1 else 0)

                if (totalReviewedInSession >= 50) {
                    achievementManager.unlockAchievement("SPEED_DEMON")
                }

                _uiState.value = _uiState.value.copy(flashColor = flashBg)
                repository.processCardReview(currentCard.id, rating, duration)

                delay(300) // 300ms flash feedback animation
                _uiState.value = _uiState.value.copy(flashColor = Color.Unspecified)

                val sessionCards = _uiState.value.cards.toMutableList()
                if (rating == ReviewRating.AGAIN) {
                    sessionCards.add(currentCard)
                }

                val nextIdx = _uiState.value.currentIndex + 1
                repository.savePracticeIndex(_uiState.value.currentDeckId, if (nextIdx >= sessionCards.size) 0 else nextIdx)

                if (nextIdx >= sessionCards.size) {
                    // Award bonus XP on session completion and update Firestore
                    xpManager.awardSessionCompletionXp(
                        cardsReviewed = totalReviewedInSession,
                        correctCount = newCorrectCount
                    )

                    _uiState.value = _uiState.value.copy(
                        cards = sessionCards,
                        isSessionFinished = true,
                        reviewedCountInSession = totalReviewedInSession,
                        correctCountInSession = newCorrectCount
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        cards = sessionCards,
                        currentIndex = nextIdx,
                        isFlipped = false,
                        showEnglishQuestion = false,
                        showEnglishAnswer = false,
                        reviewedCountInSession = totalReviewedInSession,
                        correctCountInSession = newCorrectCount
                    )
                    cardStartTimeMs = System.currentTimeMillis()
                }
            } finally {
                isRatingInProgress = false
            }
        }
    }

    fun currentCard(): FlashcardEntity? {
        val state = _uiState.value
        return if (state.cards.isNotEmpty() && state.currentIndex < state.cards.size) {
            state.cards[state.currentIndex]
        } else null
    }

    override fun onCleared() {
        super.onCleared()
        stopAutoPlay()
        ttsManager.shutdown()
    }
}
