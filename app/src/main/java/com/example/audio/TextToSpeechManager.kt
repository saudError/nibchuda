package com.example.audio

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "TextToSpeechMgr"

data class SpeechSegment(
    val text: String,
    val bcp47Locale: String,
    val rate: Float = 0.96f
)

class TextToSpeechManager(context: Context) {

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private val pendingQueue = mutableListOf<SpeechSegment>()
    private var lastUtteranceId: String? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isInitialized = true
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        if (utteranceId == lastUtteranceId) {
                            _isSpeaking.value = false
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (utteranceId == lastUtteranceId) {
                            _isSpeaking.value = false
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        Log.w(TAG, "TTS utterance error code=$errorCode")
                        if (utteranceId == lastUtteranceId) {
                            _isSpeaking.value = false
                        }
                    }
                })
                if (pendingQueue.isNotEmpty()) {
                    val queued = pendingQueue.toList()
                    pendingQueue.clear()
                    speakSequence(queued)
                }
            } else {
                Log.w(TAG, "TextToSpeech initialization failed with status=$status")
            }
        }
    }

    fun speakSequence(segments: List<SpeechSegment>) {
        val cleanSegments = segments.filter { it.text.isNotBlank() }
        if (cleanSegments.isEmpty()) return

        val engine = tts ?: return
        if (!isInitialized) {
            pendingQueue.clear()
            pendingQueue.addAll(cleanSegments)
            return
        }

        engine.stop()
        _isSpeaking.value = true

        cleanSegments.forEachIndexed { index, segment ->
            val locale = Locale.forLanguageTag(segment.bcp47Locale)
            val availability = engine.isLanguageAvailable(locale)
            if (availability >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = locale
            } else {
                engine.language = Locale.getDefault()
            }
            engine.setSpeechRate(segment.rate)
            engine.setPitch(1.06f)

            val utteranceId = UUID.randomUUID().toString()
            if (index == cleanSegments.lastIndex) {
                lastUtteranceId = utteranceId
            }
            val queueMode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            engine.speak(segment.text, queueMode, Bundle(), utteranceId)
        }
    }

    fun stop() {
        pendingQueue.clear()
        lastUtteranceId = null
        tts?.stop()
        _isSpeaking.value = false
    }

    fun shutdown() {
        stop()
        tts?.shutdown()
        tts = null
    }
}
