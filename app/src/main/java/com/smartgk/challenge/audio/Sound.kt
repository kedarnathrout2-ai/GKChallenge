package com.smartgk.challenge.audio

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Short synthesised tones. No sound files are needed. */
object Sound {
    private val handler = Handler(Looper.getMainLooper())

    fun play(enabled: Boolean, win: Boolean) {
        if (!enabled) return
        try {
            val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 60)
            tone.startTone(if (win) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_NACK, 250)
            handler.postDelayed({ tone.release() }, 500)
        } catch (e: Exception) {
            // Some phones refuse tones. The quiz still works without sound.
        }
    }
}

/** Reads text aloud. [speak] returns a code so the screen can say what is missing. */
class Speaker(context: Context) {
    companion object {
        const val OK = 0
        const val NOT_READY = 1
        const val MISSING = 2
    }

    @Volatile
    private var ready = false

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        ready = status == TextToSpeech.SUCCESS
    }

    fun speak(text: String, locale: Locale): Int {
        if (!ready) return NOT_READY
        val result = tts.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            return MISSING
        }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "question")
        return OK
    }

    fun shutdown() {
        try {
            tts.stop()
            tts.shutdown()
        } catch (e: Exception) {
        }
    }
}
