package com.example.utils

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import java.util.Locale

class TtsManager(private val context: Context) : TextToSpeech.OnInitListener {
    private val prefs = context.getSharedPreferences("tts_settings_prefs", Context.MODE_PRIVATE)
    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isTtsInitialized = false
    private var mediaPlayer: MediaPlayer? = null

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null

    var germanSpeechRate: Float
        get() = prefs.getFloat("german_speech_rate", 1.0f)
        set(value) {
            prefs.edit().putFloat("german_speech_rate", value).apply()
        }

    var englishSpeechRate: Float
        get() = prefs.getFloat("english_speech_rate", 1.0f)
        set(value) {
            prefs.edit().putFloat("english_speech_rate", value).apply()
        }

    var voiceQualityMode: String // "AUTO", "GOOGLE", "DEVICE"
        get() = prefs.getString("voice_quality_mode", "AUTO") ?: "AUTO"
        set(value) {
            prefs.edit().putString("voice_quality_mode", value).apply()
        }

    var preCacheEnabled: Boolean
        get() = prefs.getBoolean("pre_cache_enabled", true)
        set(value) {
            prefs.edit().putBoolean("pre_cache_enabled", value).apply()
        }

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private var onSpeechDoneListener: (() -> Unit)? = null
    private val scope = CoroutineScope(Dispatchers.Main)

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isTtsInitialized = true
            selectBestVoices()
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                    onSpeechDoneListener?.invoke()
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                    onSpeechDoneListener?.invoke()
                }
            })
        } else {
            Log.e("TtsManager", "TextToSpeech init failed with status $status")
        }
    }

    private fun selectBestVoices() {
        val ttsEngine = tts ?: return
        try {
            val voices = ttsEngine.voices
            if (!voices.isNullOrEmpty()) {
                // Find best German voice (prefer Google German or natural voice)
                val germanVoice = voices.find { voice ->
                    voice.locale.language == "de" && voice.name.contains("google", ignoreCase = true)
                } ?: voices.find { voice ->
                    voice.locale.language == "de"
                }

                if (germanVoice != null) {
                    ttsEngine.voice = germanVoice
                } else {
                    ttsEngine.language = Locale.GERMANY
                }
            } else {
                ttsEngine.language = Locale.GERMANY
            }
        } catch (e: Exception) {
            Log.w("TtsManager", "Error picking best voice, falling back to Locale.GERMANY", e)
            ttsEngine.language = Locale.GERMANY
        }
    }

    private fun requestAudioFocus(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener { focusChange ->
                    if (focusChange == AudioManager.AUDIOFOCUS_LOSS) {
                        stop()
                    }
                }
                .build()
            audioFocusRequest = focusRequest
            return audioManager?.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            return audioManager?.requestAudioFocus(
                { focusChange -> if (focusChange == AudioManager.AUDIOFOCUS_LOSS) stop() },
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    fun speakGerman(text: String, utteranceId: String = "de_speech", onDone: (() -> Unit)? = null) {
        speak(text = text, langCode = "de", rate = germanSpeechRate, utteranceId = utteranceId, onDone = onDone)
    }

    suspend fun speakGermanAwait(text: String): Unit = kotlinx.coroutines.suspendCancellableCoroutine { continuation ->
        if (text.isBlank()) {
            if (continuation.isActive) continuation.resume(Unit) {}
            return@suspendCancellableCoroutine
        }
        continuation.invokeOnCancellation {
            stop()
        }
        speakGerman(text) {
            if (continuation.isActive) {
                continuation.resume(Unit) {}
            }
        }
    }

    fun speakEnglish(text: String, utteranceId: String = "en_speech", onDone: (() -> Unit)? = null) {
        speak(text = text, langCode = "en", rate = englishSpeechRate, utteranceId = utteranceId, onDone = onDone)
    }

    fun speak(
        text: String,
        langCode: String,
        rate: Float = 1.0f,
        utteranceId: String = "speech",
        onDone: (() -> Unit)? = null
    ) {
        stop()
        this.onSpeechDoneListener = onDone
        requestAudioFocus()

        if (text.isBlank()) {
            onDone?.invoke()
            return
        }

        val mode = voiceQualityMode
        if (mode == "DEVICE" || !isTtsInitialized) {
            speakDeviceTts(text, langCode, rate, utteranceId)
        } else if (mode == "GOOGLE") {
            speakGoogleOnlineTts(text, langCode, rate, utteranceId) {
                speakDeviceTts(text, langCode, rate, utteranceId)
            }
        } else {
            // AUTO: Try Google Online TTS stream first, fallback to Device TTS
            speakGoogleOnlineTts(text, langCode, rate, utteranceId) {
                speakDeviceTts(text, langCode, rate, utteranceId)
            }
        }
    }

    private fun speakGoogleOnlineTts(
        text: String,
        langCode: String,
        rate: Float,
        utteranceId: String,
        onFallback: () -> Unit
    ) {
        scope.launch {
            try {
                val encodedText = withContext(Dispatchers.IO) {
                    URLEncoder.encode(text, "UTF-8")
                }
                val url = "https://translate.google.com/translate_tts?ie=UTF-8&q=$encodedText&tl=$langCode&client=tw-ob"

                mediaPlayer?.release()
                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    setDataSource(url)
                    setOnPreparedListener { mp ->
                        _isSpeaking.value = true
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            try {
                                mp.playbackParams = mp.playbackParams.setSpeed(rate)
                            } catch (e: Exception) {
                                Log.w("TtsManager", "Setting playback speed failed", e)
                            }
                        }
                        mp.start()
                    }
                    setOnCompletionListener {
                        _isSpeaking.value = false
                        onSpeechDoneListener?.invoke()
                    }
                    setOnErrorListener { _, _, _ ->
                        _isSpeaking.value = false
                        onFallback()
                        true
                    }
                    prepareAsync()
                }
            } catch (e: Exception) {
                Log.w("TtsManager", "Google Online TTS failed, using fallback", e)
                _isSpeaking.value = false
                onFallback()
            }
        }
    }

    private fun speakDeviceTts(
        text: String,
        langCode: String,
        rate: Float,
        utteranceId: String
    ) {
        if (!isTtsInitialized) {
            onSpeechDoneListener?.invoke()
            return
        }
        val ttsEngine = tts ?: run {
            onSpeechDoneListener?.invoke()
            return
        }

        _isSpeaking.value = true
        if (langCode == "de") {
            ttsEngine.setLanguage(Locale.GERMANY)
        } else {
            ttsEngine.setLanguage(Locale.ENGLISH)
        }
        ttsEngine.setSpeechRate(rate)

        val params = android.os.Bundle()
        params.putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        ttsEngine.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
    }

    fun testGermanVoice(onDone: (() -> Unit)? = null) {
        speakGerman("Guten Morgen! Wie geht es Ihnen heute?", utteranceId = "test_de", onDone = onDone)
    }

    fun testEnglishVoice(onDone: (() -> Unit)? = null) {
        speakEnglish("Good morning! How are you today?", utteranceId = "test_en", onDone = onDone)
    }

    fun setSpeechRate(rate: Float) {
        germanSpeechRate = rate
        englishSpeechRate = rate
        tts?.setSpeechRate(rate)
    }

    fun stop() {
        _isSpeaking.value = false
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (e: Exception) {
            Log.w("TtsManager", "Error stopping MediaPlayer", e)
        }
        try {
            tts?.stop()
        } catch (e: Exception) {
            Log.w("TtsManager", "Error stopping TextToSpeech", e)
        }
    }

    fun shutdown() {
        stop()
        try {
            tts?.shutdown()
            tts = null
        } catch (e: Exception) {
            Log.w("TtsManager", "Error shutting down TextToSpeech", e)
        }
    }
}
