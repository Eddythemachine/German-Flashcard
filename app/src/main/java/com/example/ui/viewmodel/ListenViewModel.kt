package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.model.FlashcardEntity
import com.example.data.repository.FlashcardRepository
import com.example.data.repository.StreakDataStoreManager
import com.example.utils.TtsManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class SpeakPhase {
    QUESTION,
    PAUSE_GAP,
    ANSWER,
    PAUSED,
    IDLE
}

data class ListenUiState(
    val currentDeckId: Long = -1L,
    val deckName: String = "",
    val allCards: List<FlashcardEntity> = emptyList(),
    val selectedCardIds: Set<Long> = emptySet(),
    val cards: List<FlashcardEntity> = emptyList(),
    val currentIndex: Int = 0,
    val isPlaying: Boolean = false,
    val speed: Float = 1.0f,
    val pauseDelaySeconds: Int = 3,
    val isTextVisible: Boolean = true,
    val autoShowEnglish: Boolean = false,
    val repeatCount: Int = 1,
    val autoAdvance: Boolean = true,
    val backgroundPlay: Boolean = true,
    val speakPhase: SpeakPhase = SpeakPhase.IDLE,
    val isFinished: Boolean = false
)

class ListenViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("listen_mode_prefs", Context.MODE_PRIVATE)
    private val db = AppDatabase.getDatabase(application)
    val repository = FlashcardRepository(db.deckDao(), db.flashcardDao(), db.reviewLogDao())
    val ttsManager = TtsManager(application)
    val streakManager = StreakDataStoreManager(application)

    private val _uiState = MutableStateFlow(ListenUiState())
    val uiState: StateFlow<ListenUiState> = _uiState.asStateFlow()

    private var autoPlayJob: Job? = null

    fun loadChapterForListen(deckId: Long, chapterIndex: Int, customChapterTitle: String? = null) {
        pause()
        viewModelScope.launch {
            val deck = db.deckDao().getDeckById(deckId)
            val deckName = deck?.name ?: "Listen Mode"
            if (deckId > 0) {
                repository.markDeckOpened(deckId)
            }
            val allCards = repository.getCardsForDeckOnce(deckId)
            val chapterCards = allCards.filter { it.chapterIndex == chapterIndex }
            val cTitle = customChapterTitle ?: chapterCards.firstOrNull()?.chapterName ?: "Chapter ${chapterIndex + 1}"
            val selectedIds = chapterCards.map { it.id }.toSet()

            _uiState.value = ListenUiState(
                currentDeckId = deckId,
                deckName = "$deckName — $cTitle",
                allCards = chapterCards,
                selectedCardIds = selectedIds,
                cards = chapterCards,
                currentIndex = 0,
                isPlaying = false
            )
        }
    }

    fun loadDeckForListen(deckId: Long, customTitle: String? = null) {
        // If already playing this deck, don't interrupt
        if (_uiState.value.isPlaying && _uiState.value.currentDeckId == deckId && _uiState.value.cards.isNotEmpty()) {
            return
        }

        viewModelScope.launch {
            val deck = db.deckDao().getDeckById(deckId)
            val deckName = customTitle ?: deck?.name ?: "Listen Mode"
            if (deckId > 0) {
                repository.markDeckOpened(deckId)
            }
            val allCards = repository.getCardsForDeckOnce(deckId)
            val selectedIds = allCards.map { it.id }.toSet()
            val savedIdx = (deck?.lastListenIndex ?: prefs.getInt("saved_index_deck_$deckId", 0)).coerceIn(0, (allCards.size - 1).coerceAtLeast(0))

            _uiState.value = ListenUiState(
                currentDeckId = deckId,
                deckName = deckName,
                allCards = allCards,
                selectedCardIds = selectedIds,
                cards = allCards,
                currentIndex = savedIdx,
                isPlaying = false
            )
        }
    }

    fun loadAllForListen() {
        // If already playing all cards, don't interrupt
        if (_uiState.value.isPlaying && _uiState.value.currentDeckId == -1L && _uiState.value.cards.isNotEmpty()) {
            return
        }

        viewModelScope.launch {
            val allCards = repository.getCardsForDeckOnce(0L).ifEmpty { repository.getDueCardsAllDecks().first() }
            val selectedIds = allCards.map { it.id }.toSet()
            val savedIdx = prefs.getInt("saved_index_deck_-1", 0).coerceIn(0, (allCards.size - 1).coerceAtLeast(0))

            _uiState.value = ListenUiState(
                currentDeckId = -1L,
                deckName = "All Cards Listen Mode",
                allCards = allCards,
                selectedCardIds = selectedIds,
                cards = allCards,
                currentIndex = savedIdx,
                isPlaying = false
            )
        }
    }

    fun toggleCardSelection(cardId: Long) {
        val currentSelected = _uiState.value.selectedCardIds.toMutableSet()
        if (currentSelected.contains(cardId)) {
            currentSelected.remove(cardId)
        } else {
            currentSelected.add(cardId)
        }
        updateSelectedCards(currentSelected)
    }

    fun selectAllCards() {
        val allIds = _uiState.value.allCards.map { it.id }.toSet()
        updateSelectedCards(allIds)
    }

    fun deselectAllCards() {
        updateSelectedCards(emptySet())
    }

    private fun updateSelectedCards(newSelectedIds: Set<Long>) {
        val currentPlayingCardId = currentCard()?.id
        val filteredCards = _uiState.value.allCards.filter { newSelectedIds.contains(it.id) }

        val newIdx = if (currentPlayingCardId != null) {
            filteredCards.indexOfFirst { it.id == currentPlayingCardId }.let { if (it != -1) it else 0 }
        } else 0

        _uiState.value = _uiState.value.copy(
            selectedCardIds = newSelectedIds,
            cards = filteredCards,
            currentIndex = newIdx.coerceIn(0, (filteredCards.size - 1).coerceAtLeast(0)),
            isFinished = filteredCards.isEmpty()
        )
    }

    fun jumpToCard(cardId: Long) {
        val idx = _uiState.value.cards.indexOfFirst { it.id == cardId }
        if (idx != -1) {
            _uiState.value = _uiState.value.copy(
                currentIndex = idx,
                isFinished = false
            )
            if (_uiState.value.isPlaying) {
                startAutoPlayLoop()
            }
        }
    }

    private fun saveCurrentIndex(index: Int) {
        val deckId = _uiState.value.currentDeckId
        prefs.edit().putInt("saved_index_deck_$deckId", index).apply()
        if (deckId > 0) {
            viewModelScope.launch {
                repository.saveListenIndex(deckId, index)
            }
        }
    }

    fun togglePlayPause() {
        if (_uiState.value.isPlaying) {
            pause()
        } else {
            play()
        }
    }

    fun play() {
        if (_uiState.value.cards.isEmpty()) return
        viewModelScope.launch { streakManager.recordStudyActivity() }
        _uiState.value = _uiState.value.copy(isPlaying = true, isFinished = false)
        startAutoPlayLoop()
    }

    fun pause() {
        autoPlayJob?.cancel()
        ttsManager.stop()
        _uiState.value = _uiState.value.copy(isPlaying = false, speakPhase = SpeakPhase.PAUSED)
    }

    fun nextCard() {
        autoPlayJob?.cancel()
        ttsManager.stop()
        val nextIdx = _uiState.value.currentIndex + 1
        if (nextIdx < _uiState.value.cards.size) {
            _uiState.value = _uiState.value.copy(currentIndex = nextIdx)
            saveCurrentIndex(nextIdx)
            if (_uiState.value.isPlaying) {
                startAutoPlayLoop()
            }
        } else {
            _uiState.value = _uiState.value.copy(isFinished = true, isPlaying = false, speakPhase = SpeakPhase.IDLE)
            saveCurrentIndex(0)
        }
    }

    fun previousCard() {
        autoPlayJob?.cancel()
        ttsManager.stop()
        val prevIdx = (_uiState.value.currentIndex - 1).coerceAtLeast(0)
        _uiState.value = _uiState.value.copy(currentIndex = prevIdx, isFinished = false)
        saveCurrentIndex(prevIdx)
        if (_uiState.value.isPlaying) {
            startAutoPlayLoop()
        }
    }

    fun repeatCurrent() {
        autoPlayJob?.cancel()
        ttsManager.stop()
        if (_uiState.value.isPlaying) {
            startAutoPlayLoop()
        } else {
            speakCurrentQuestionThenAnswer()
        }
    }

    fun setSpeed(speed: Float) {
        prefs.edit().putFloat("listen_speed", speed).apply()
        _uiState.value = _uiState.value.copy(speed = speed)
        ttsManager.setSpeechRate(speed)
    }

    fun setPauseDelay(seconds: Int) {
        prefs.edit().putInt("listen_pause_delay", seconds).apply()
        _uiState.value = _uiState.value.copy(pauseDelaySeconds = seconds)
    }

    fun toggleTextVisibility() {
        _uiState.value = _uiState.value.copy(isTextVisible = !_uiState.value.isTextVisible)
    }

    fun setAutoShowEnglish(enabled: Boolean) {
        prefs.edit().putBoolean("listen_auto_show_english", enabled).apply()
        _uiState.value = _uiState.value.copy(autoShowEnglish = enabled)
    }

    fun setRepeatCount(count: Int) {
        prefs.edit().putInt("listen_repeat_count", count).apply()
        _uiState.value = _uiState.value.copy(repeatCount = count)
    }

    fun setAutoAdvance(enabled: Boolean) {
        prefs.edit().putBoolean("listen_auto_advance", enabled).apply()
        _uiState.value = _uiState.value.copy(autoAdvance = enabled)
    }

    fun setBackgroundPlay(enabled: Boolean) {
        prefs.edit().putBoolean("listen_background_play", enabled).apply()
        _uiState.value = _uiState.value.copy(backgroundPlay = enabled)
    }

    private fun startAutoPlayLoop() {
        autoPlayJob?.cancel()
        autoPlayJob = viewModelScope.launch {
            val card = currentCard() ?: return@launch
            val repeats = _uiState.value.repeatCount.coerceAtLeast(1)

            for (r in 1..repeats) {
                if (!_uiState.value.isPlaying) break

                // STEP 1 & 2: Visual settle delay (300ms)
                delay(300L)
                if (!_uiState.value.isPlaying) break

                // STEP 3: Speak German Question via TTS (WAIT for TTS `onend` event)
                _uiState.value = _uiState.value.copy(speakPhase = SpeakPhase.QUESTION)
                ttsManager.speakGermanAwait(card.germanQuestion)

                if (!_uiState.value.isPlaying) break

                // STEP 4: Gap Between Cards
                val gapMs = _uiState.value.pauseDelaySeconds * 1000L
                if (gapMs > 0) {
                    _uiState.value = _uiState.value.copy(speakPhase = SpeakPhase.PAUSE_GAP)
                    delay(gapMs)
                }

                if (!_uiState.value.isPlaying) break

                // STEP 5: Speak German Answer via TTS (WAIT for TTS `onend` event)
                _uiState.value = _uiState.value.copy(speakPhase = SpeakPhase.ANSWER)
                ttsManager.speakGermanAwait(card.germanAnswer)

                if (!_uiState.value.isPlaying) break

                // STEP 6: Gap Between Cards
                if (gapMs > 0) {
                    _uiState.value = _uiState.value.copy(speakPhase = SpeakPhase.PAUSE_GAP)
                    delay(gapMs)
                }

                if (!_uiState.value.isPlaying) break
            }

            if (!_uiState.value.isPlaying) return@launch

            if (_uiState.value.autoAdvance) {
                nextCard()
            } else {
                _uiState.value = _uiState.value.copy(speakPhase = SpeakPhase.PAUSED, isPlaying = false)
            }
        }
    }

    private fun speakCurrentQuestionThenAnswer() {
        val card = currentCard() ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(speakPhase = SpeakPhase.QUESTION)
            ttsManager.speakGermanAwait(card.germanQuestion)
            val gapMs = _uiState.value.pauseDelaySeconds * 1000L
            if (gapMs > 0) {
                _uiState.value = _uiState.value.copy(speakPhase = SpeakPhase.PAUSE_GAP)
                delay(gapMs)
            }
            _uiState.value = _uiState.value.copy(speakPhase = SpeakPhase.ANSWER)
            ttsManager.speakGermanAwait(card.germanAnswer)
            _uiState.value = _uiState.value.copy(speakPhase = SpeakPhase.IDLE)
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
        autoPlayJob?.cancel()
        ttsManager.shutdown()
    }
}
