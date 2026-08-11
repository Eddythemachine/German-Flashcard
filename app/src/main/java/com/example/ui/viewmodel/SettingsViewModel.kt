package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.repository.FirebaseAuthManager
import com.example.data.repository.FlashcardRepository
import com.example.data.repository.FirestoreSyncManager
import com.example.data.repository.SyncState
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class SettingsUiState(
    val isDarkTheme: Boolean = true,
    val dailyGoalCards: Int = 20,
    val ttsSpeed: Float = 1.0f,
    val germanTtsSpeed: Float = 1.0f,
    val englishTtsSpeed: Float = 1.0f,
    val voiceQualityMode: String = "AUTO",
    val preCacheEnabled: Boolean = true,
    val listenDelaySeconds: Int = 3,
    val hapticFeedbackEnabled: Boolean = true,
    val cardsPerChapter: Int = 20,
    val accordionModeSingle: Boolean = true,
    val autoAdvanceChapter: Boolean = false,
    val gameSoundEnabled: Boolean = true,
    val gameHapticsEnabled: Boolean = true,
    val gameAutoReadEnabled: Boolean = true
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("app_settings_prefs", Context.MODE_PRIVATE)
    private val db = AppDatabase.getDatabase(application)
    val repository = FlashcardRepository(db.deckDao(), db.flashcardDao(), db.reviewLogDao())

    val authManager = FirebaseAuthManager(application)
    val syncManager = FirestoreSyncManager(application, db.deckDao(), db.flashcardDao(), authManager)

    val currentUser: StateFlow<FirebaseUser?> = authManager.currentUser
    val syncState: StateFlow<SyncState> = syncManager.syncState

    val ttsManager = com.example.utils.TtsManager(application)

    private val _uiState = MutableStateFlow(
        SettingsUiState(
            isDarkTheme = prefs.getString("deutschcards_theme", "dark") != "light",
            dailyGoalCards = prefs.getInt("dailyGoalCards", 20),
            ttsSpeed = prefs.getFloat("ttsSpeed", 1.0f),
            germanTtsSpeed = ttsManager.germanSpeechRate,
            englishTtsSpeed = ttsManager.englishSpeechRate,
            voiceQualityMode = ttsManager.voiceQualityMode,
            preCacheEnabled = ttsManager.preCacheEnabled,
            listenDelaySeconds = prefs.getInt("listenDelaySeconds", 3),
            hapticFeedbackEnabled = prefs.getBoolean("hapticFeedbackEnabled", true),
            cardsPerChapter = prefs.getInt("cardsPerChapter", 20),
            accordionModeSingle = prefs.getBoolean("accordionModeSingle", true),
            autoAdvanceChapter = prefs.getBoolean("autoAdvanceChapter", false),
            gameSoundEnabled = prefs.getBoolean("gameSoundEnabled", true),
            gameHapticsEnabled = prefs.getBoolean("gameHapticsEnabled", true),
            gameAutoReadEnabled = prefs.getBoolean("gameAutoReadEnabled", true)
        )
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun toggleTheme() {
        val newIsDark = !_uiState.value.isDarkTheme
        val modeStr = if (newIsDark) "dark" else "light"
        prefs.edit().putString("deutschcards_theme", modeStr).apply()
        _uiState.value = _uiState.value.copy(isDarkTheme = newIsDark)

        val uid = authManager.currentUser.value?.uid
        if (!uid.isNullOrEmpty()) {
            viewModelScope.launch {
                try {
                    val firestore = com.example.data.repository.FirebaseConfig.db ?: return@launch
                    val prefsMap = mapOf("theme" to modeStr)
                    firestore.collection("users").document(uid)
                        .collection("settings").document("preferences")
                        .set(prefsMap, com.google.firebase.firestore.SetOptions.merge())
                } catch (e: Exception) {
                    // Ignore offline or firestore write errors
                }
            }
        }
    }

    init {
        viewModelScope.launch {
            val user = authManager.ensureAuthenticated()
            user?.uid?.let { uid ->
                loadAndApplyPreferencesFromFirestore(uid)
            }
        }
    }

    suspend fun loadAndApplyPreferencesFromFirestore(uid: String) {
        if (uid.isEmpty() || uid == "not_signed_in") return
        try {
            val firestore = com.example.data.repository.FirebaseConfig.db ?: return
            val prefDoc = firestore.collection("users").document(uid)
                .collection("settings").document("preferences")
                .get().await()

            if (prefDoc.exists()) {
                val theme = prefDoc.getString("theme")
                if (!theme.isNullOrEmpty()) {
                    val isDark = theme == "dark"
                    prefs.edit().putString("deutschcards_theme", theme).apply()
                    _uiState.value = _uiState.value.copy(isDarkTheme = isDark)
                }
            }
        } catch (e: Exception) {
            // Ignore offline or fetch errors
        }
    }

    fun syncToCloud() {
        viewModelScope.launch {
            syncManager.syncLocalToCloud()
        }
    }

    fun syncFromCloud() {
        viewModelScope.launch {
            syncManager.syncCloudToLocal()
        }
    }

    fun signInWithCredential(credential: AuthCredential, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val user = authManager.signInWithCredential(credential)
            if (user != null) {
                syncToCloud()
                onComplete(true)
            } else {
                onComplete(false)
            }
        }
    }

    fun signOut() {
        authManager.signOut()
    }

    fun updateDailyGoal(goal: Int) {
        prefs.edit().putInt("dailyGoalCards", goal).apply()
        _uiState.value = _uiState.value.copy(dailyGoalCards = goal)
    }

    fun updateTtsSpeed(speed: Float) {
        prefs.edit().putFloat("ttsSpeed", speed).apply()
        ttsManager.setSpeechRate(speed)
        _uiState.value = _uiState.value.copy(
            ttsSpeed = speed,
            germanTtsSpeed = speed,
            englishTtsSpeed = speed
        )
    }

    fun updateGermanTtsSpeed(speed: Float) {
        ttsManager.germanSpeechRate = speed
        _uiState.value = _uiState.value.copy(germanTtsSpeed = speed)
    }

    fun updateEnglishTtsSpeed(speed: Float) {
        ttsManager.englishSpeechRate = speed
        _uiState.value = _uiState.value.copy(englishTtsSpeed = speed)
    }

    fun updateVoiceQualityMode(mode: String) {
        ttsManager.voiceQualityMode = mode
        _uiState.value = _uiState.value.copy(voiceQualityMode = mode)
    }

    fun togglePreCache(enabled: Boolean) {
        ttsManager.preCacheEnabled = enabled
        _uiState.value = _uiState.value.copy(preCacheEnabled = enabled)
    }

    fun testGermanVoice() {
        ttsManager.testGermanVoice()
    }

    fun testEnglishVoice() {
        ttsManager.testEnglishVoice()
    }

    fun updateListenDelay(seconds: Int) {
        prefs.edit().putInt("listenDelaySeconds", seconds).apply()
        _uiState.value = _uiState.value.copy(listenDelaySeconds = seconds)
    }

    fun toggleHaptics(enabled: Boolean) {
        prefs.edit().putBoolean("hapticFeedbackEnabled", enabled).apply()
        _uiState.value = _uiState.value.copy(hapticFeedbackEnabled = enabled)
    }

    fun updateCardsPerChapter(newSize: Int, onComplete: () -> Unit = {}) {
        val clamped = newSize.coerceIn(5, 50)
        prefs.edit().putInt("cardsPerChapter", clamped).apply()
        _uiState.value = _uiState.value.copy(cardsPerChapter = clamped)
        viewModelScope.launch {
            repository.rechunkAllDecks(clamped)
            onComplete()
        }
    }

    fun toggleAccordionMode(single: Boolean) {
        prefs.edit().putBoolean("accordionModeSingle", single).apply()
        _uiState.value = _uiState.value.copy(accordionModeSingle = single)
    }

    fun toggleAutoAdvanceChapter(enabled: Boolean) {
        prefs.edit().putBoolean("autoAdvanceChapter", enabled).apply()
        _uiState.value = _uiState.value.copy(autoAdvanceChapter = enabled)
    }

    fun toggleGameSound(enabled: Boolean) {
        prefs.edit().putBoolean("gameSoundEnabled", enabled).apply()
        _uiState.value = _uiState.value.copy(gameSoundEnabled = enabled)
    }

    fun toggleGameHaptics(enabled: Boolean) {
        prefs.edit().putBoolean("gameHapticsEnabled", enabled).apply()
        _uiState.value = _uiState.value.copy(gameHapticsEnabled = enabled)
    }

    fun toggleGameAutoRead(enabled: Boolean) {
        prefs.edit().putBoolean("gameAutoReadEnabled", enabled).apply()
        _uiState.value = _uiState.value.copy(gameAutoReadEnabled = enabled)
    }

    fun clearAllData(onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.clearAllData()
            onComplete()
        }
    }
}
