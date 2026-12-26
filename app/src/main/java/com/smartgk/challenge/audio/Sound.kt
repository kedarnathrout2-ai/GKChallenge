package com.smartgk.challenge.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import com.smartgk.challenge.logic.Tones
import java.util.Locale
import java.util.concurrent.Executors

/** Short synthesised tones, played from the samples in logic/Tones.kt. Off when the Settings switch is off. */
object Sound {
    private val worker = Executors.newSingleThreadExecutor()
    private val cache = HashMap<String, ShortArray>()

    private fun samples(name: String): ShortArray = synchronized(cache) {
        cache.getOrPut(name) {
            when (name) {
                "win" -> Tones.win()
                "lose" -> Tones.lose()
                else -> Tones.tap()
            }
        }
    }

    fun win(enabled: Boolean) = play(enabled, "win")

    fun lose(enabled: Boolean) = play(enabled, "lose")

    fun tap(enabled: Boolean) = play(enabled, "tap")

    private fun play(enabled: Boolean, name: String) {
        if (!enabled) return
        worker.execute {
            try {
                val data = samples(name)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(Tones.RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(data.size * 2)
                    .build()
                track.write(data, 0, data.size)
                track.play()
                Thread.sleep(Tones.durationMillis(data) + 60)
                track.release()
            } catch (e: Exception) {
                // Some phones refuse audio. The quiz still works without sound.
            }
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
