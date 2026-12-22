package com.thesystem.aris.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import com.thesystem.aris.core.StateManager
import java.util.Locale

/**
 * Manages A.R.I.S. speech output.
 */
object VoiceManager : TextToSpeech.OnInitListener {

    private var textToSpeech: TextToSpeech? = null
    private var initialized = false

    fun initialize(context: Context) {
        if (textToSpeech != null) return

        textToSpeech = TextToSpeech(
            context.applicationContext,
            this
        )
    }

    override fun onInit(status: Int) {
        initialized = status == TextToSpeech.SUCCESS

        if (initialized) {
            textToSpeech?.language = Locale.getDefault()
            StateManager.setState(StateManager.SystemState.IDLE)
        } else {
            StateManager.setState(StateManager.SystemState.ERROR)
        }
    }

    fun speak(message: String) {
        if (!initialized || message.isBlank()) return

        StateManager.setState(StateManager.SystemState.SPEAKING)

        textToSpeech?.speak(
            message,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "ARIS_SPEECH"
        )
    }

    fun stop() {
        textToSpeech?.stop()
        StateManager.setState(StateManager.SystemState.IDLE)
    }

    fun shutdown() {
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
        initialized = false
        StateManager.setState(StateManager.SystemState.IDLE)
    }

    fun isReady(): Boolean {
        return initialized
    }
}