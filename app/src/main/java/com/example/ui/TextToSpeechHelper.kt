package com.example.ui

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class TextToSpeechHelper(context: Context, private val onInitSuccess: () -> Unit = {}) {

    private var tts: TextToSpeech? = null
    private var isInitialized = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isInitialized = true
                tts?.language = Locale.ENGLISH
                onInitSuccess()
            }
        }
    }

    fun speak(text: String, languageCode: String = "en") {
        if (!isInitialized) return

        val locale = when (languageCode) {
            "hi" -> Locale("hi", "IN")
            "ur" -> Locale("ur", "PK")
            else -> Locale.ENGLISH
        }

        // Clean up text of markdown tags, emoji icons and special characters for smoother TTS output
        val cleanText = sanitizeTextForSpeech(text)

        tts?.apply {
            language = locale
            // Set speed rate
            setSpeechRate(1.0f)
            // Speak
            speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "IbrarSpeechId")
        }
    }

    fun stop() {
        if (isInitialized) {
            tts?.stop()
        }
    }

    fun shutdown() {
        tts?.apply {
            stop()
            shutdown()
        }
        tts = null
        isInitialized = false
    }

    private fun sanitizeTextForSpeech(input: String): String {
        // Strip out common markdown symbols so TTS reads only natural speech words
        return input
            .replace(Regex("`{3}[\\s\\S]*?`{3}"), "") // Remove code blocks entirely
            .replace(Regex("`"), "")
            .replace(Regex("\\*\\*"), "")
            .replace(Regex("\\*"), "")
            .replace(Regex("(?m)^[#\\-\\+\\*]\\s+"), "") // Lists and headers
            .replace("😎 Ibrar ki Public Kya Boltey?", "Ibrar ki Public Kya Boltey?") // Accent friendly read
    }
}
