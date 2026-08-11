package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.model.CardSourceFilter
import com.example.data.model.DeckEntity
import com.example.data.model.FlashcardEntity
import com.example.data.model.GameScoreRecord
import com.example.data.model.GameSessionResult
import com.example.data.model.GameType
import com.example.data.repository.FlashcardRepository
import com.example.data.repository.GameScoreRepository
import com.example.data.repository.UserStatsRepository
import com.example.utils.GameSoundManager
import com.example.utils.HapticHelper
import com.example.utils.TtsManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    val flashcardRepository = FlashcardRepository(db.deckDao(), db.flashcardDao(), db.reviewLogDao())
    val gameScoreRepository = GameScoreRepository(application)
    val userStatsRepository = UserStatsRepository(application)
    val soundManager = GameSoundManager(application)
    val ttsManager = TtsManager(application)
    val hapticHelper = HapticHelper(application)

    private val _selectedSourceFilter = MutableStateFlow<CardSourceFilter>(CardSourceFilter.All)
    val selectedSourceFilter: StateFlow<CardSourceFilter> = _selectedSourceFilter.asStateFlow()

    private val _userDecks = MutableStateFlow<List<DeckEntity>>(emptyList())
    val userDecks: StateFlow<List<DeckEntity>> = _userDecks.asStateFlow()

    private val _activeCards = MutableStateFlow<List<FlashcardEntity>>(emptyList())
    val activeCards: StateFlow<List<FlashcardEntity>> = _activeCards.asStateFlow()

    val gameScores: StateFlow<Map<String, GameScoreRecord>> = gameScoreRepository.scores

    private val _allCardsForPicker = MutableStateFlow<List<FlashcardEntity>>(emptyList())
    val allCardsForPicker: StateFlow<List<FlashcardEntity>> = _allCardsForPicker.asStateFlow()

    init {
        viewModelScope.launch {
            flashcardRepository.allUserDecks.collect { decks ->
                _userDecks.value = decks
            }
        }
        viewModelScope.launch {
            _allCardsForPicker.value = flashcardRepository.getAllCardsOnce()
        }
        loadCardsForCurrentSource()
    }

    fun refreshPickerCards() {
        viewModelScope.launch {
            _allCardsForPicker.value = flashcardRepository.getAllCardsOnce()
        }
    }

    fun setSourceFilter(source: CardSourceFilter) {
        _selectedSourceFilter.value = source
        loadCardsForCurrentSource()
    }

    fun loadCardsForCurrentSource() {
        viewModelScope.launch {
            val source = _selectedSourceFilter.value
            val cards = when (source) {
                is CardSourceFilter.TranslationDeck -> flashcardRepository.getSeenOrLearnedCardsOnce()
                is CardSourceFilter.All -> flashcardRepository.getAllCardsOnce()
                is CardSourceFilter.Deck -> flashcardRepository.getCardsForDeckOnce(source.deckId)
                is CardSourceFilter.Chapter -> {
                    flashcardRepository.getCardsForDeckOnce(source.deckId)
                        .filter { it.chapterIndex == source.chapterIndex }
                }
                is CardSourceFilter.DueToday -> {
                    flashcardRepository.getDueCardsAllDecks().first()
                }
                is CardSourceFilter.WeakCards -> flashcardRepository.getWeakCardsOnce()
                is CardSourceFilter.Favourites -> flashcardRepository.favoriteCards.first()
                is CardSourceFilter.LearnedCards -> flashcardRepository.completedCards.first()
                is CardSourceFilter.CustomSelection -> {
                    val allCards = flashcardRepository.getAllCardsOnce()
                    if (source.selectedCardIds.isNotEmpty()) {
                        allCards.filter { it.id in source.selectedCardIds }
                    } else if (source.selectedDeckIds.isNotEmpty()) {
                        allCards.filter { it.deckId in source.selectedDeckIds }
                    } else {
                        allCards
                    }
                }
            }
            _activeCards.value = cards
        }
    }

    fun saveGameResult(result: GameSessionResult) {
        viewModelScope.launch {
            // Cap XP per session to 150
            val cappedXp = minOf(150, result.xpEarned)
            if (cappedXp > 0) {
                userStatsRepository.addXp(cappedXp, sessionIncrement = 1)
            }

            val accuracyPct = if (result.totalQuestions > 0) {
                ((result.correctCount.toFloat() / result.totalQuestions.toFloat()) * 100).toInt()
            } else 0

            gameScoreRepository.saveGameScore(
                gameType = result.gameType,
                score = result.finalScore,
                accuracyPct = accuracyPct,
                streak = result.longestCombo
            )
        }
    }

    fun playTts(text: String) {
        ttsManager.speakGerman(text)
    }
}
