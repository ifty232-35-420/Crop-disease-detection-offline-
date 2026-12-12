package com.bdcropdoctor.ml

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/**
 * Small TextToSpeech wrapper. Speaks the active language (Bangla when requested,
 * English otherwise). If no Bangla voice is installed it reports a friendly
 * fallback message instead of failing silently.
 */
class SpeechController(context: Context) {

    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: Pair<String, Boolean>? = null
    private var listener: ((SpeechState) -> Unit)? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            pending?.let { (text, bengali) ->
                pending = null
                speak(text, bengali)
            }
        }.also { engine ->
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) {
                    listener?.invoke(SpeechState.Idle)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    listener?.invoke(SpeechState.Unavailable)
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    listener?.invoke(SpeechState.Unavailable)
                }
            })
        }
    }

    fun setListener(callback: (SpeechState) -> Unit) {
        listener = callback
    }

    fun speak(text: String, bengali: Boolean) {
        val engine = tts
        if (!ready || engine == null) {
            pending = text to bengali
            return
        }
        val locale = if (bengali) Locale("bn", "BD") else Locale.ENGLISH
        val result = engine.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            if (bengali) {
                // Try Bengali (India) before giving up.
                val fallback = engine.setLanguage(Locale("bn", "IN"))
                if (fallback == TextToSpeech.LANG_MISSING_DATA ||
                    fallback == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    listener?.invoke(SpeechState.BanglaVoiceMissing)
                    return
                }
            } else {
                listener?.invoke(SpeechState.Unavailable)
                return
            }
        }
        listener?.invoke(SpeechState.Speaking)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "cropdoctor_${System.currentTimeMillis()}")
    }

    fun stop() {
        tts?.stop()
        listener?.invoke(SpeechState.Idle)
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
    }
}

enum class SpeechState {
    Idle,
    Speaking,
    Unavailable,
    BanglaVoiceMissing
}
