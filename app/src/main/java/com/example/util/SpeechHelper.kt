package com.example.util

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

class SpeechHelper(context: Context) {

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var onSpeakingStateListener: ((Boolean) -> Unit)? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.let { engine ->
                    val result = engine.setLanguage(Locale.US)
                    if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                        Log.w("SpeechHelper", "US English not supported, falling back to default locale")
                        engine.setLanguage(Locale.getDefault())
                    }
                    engine.setSpeechRate(1.0f)
                    engine.setPitch(1.0f)
                    isInitialized = true
                }
            } else {
                Log.e("SpeechHelper", "TTS Initialization failed with status: $status")
            }
        }

        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                onSpeakingStateListener?.invoke(true)
            }

            override fun onDone(utteranceId: String?) {
                onSpeakingStateListener?.invoke(false)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                onSpeakingStateListener?.invoke(false)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                onSpeakingStateListener?.invoke(false)
            }
        })
    }

    fun setSpeechRate(rate: Float) {
        tts?.setSpeechRate(rate.coerceIn(0.5f, 2.0f))
    }

    fun speak(text: String, onStateChange: (Boolean) -> Unit) {
        if (!isInitialized || tts == null) {
            onStateChange(false)
            return
        }

        this.onSpeakingStateListener = onStateChange
        tts?.stop()

        val utteranceId = "EXPLAINIT_TTS_${System.currentTimeMillis()}"
        onStateChange(true)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stop() {
        tts?.stop()
        onSpeakingStateListener?.invoke(false)
    }

    fun isSpeaking(): Boolean {
        return tts?.isSpeaking == true
    }

    fun destroy() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
    }
}
