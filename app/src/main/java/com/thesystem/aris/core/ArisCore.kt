
package com.thesystem.aris.core

import android.content.Context
import com.thesystem.aris.voice.SpeechManager
import com.thesystem.aris.voice.VoiceManager

/**
 * Central controller for A.R.I.S.
 * Connects voice, speech recognition and system state.
 */
object ArisCore {

    private var appContext: Context? = null
    private var initialized = false

    private var speechResultCallback: (String) -> Unit = {}
    private var speechErrorCallback: (String) -> Unit = {}

    private val voiceFeature = object : ArisFeature {
        override val id = "voice"
        override val displayName = "Voice Assistant"

        override fun initialize() {
            appContext?.let { VoiceManager.initialize(it) }
        }

        override fun shutdown() {
            VoiceManager.shutdown()
        }
    }

    private val speechFeature = object : ArisFeature {
        override val id = "speech"
        override val displayName = "Speech Recognition"

        override fun initialize() {
            appContext?.let { context ->
                SpeechManager.initialize(
                    context,
                    onResult = { speechResultCallback(it) },
                    onError = { speechErrorCallback(it) }
                )
            }
        }

        override fun shutdown() {
            SpeechManager.shutdown()
        }
    }

    fun initialize(
        context: Context,
        onSpeechResult: (String) -> Unit = {},
        onSpeechError: (String) -> Unit = {}
    ) {
        if (initialized) return

        appContext = context.applicationContext
        speechResultCallback = onSpeechResult
        speechErrorCallback = onSpeechError

        ArisFeatureManager.register(voiceFeature)
        ArisFeatureManager.register(speechFeature)

        SystemManager.initialize()

        initialized = true
        StateManager.setState(StateManager.SystemState.IDLE)
    }

    fun startListening(): Boolean {
        val context = appContext ?: return false

        if (!initialized) return false

        return SpeechManager.startListening(context)
    }

    fun stopListening() {
        SpeechManager.stopListening()
    }

    fun speak(message: String) {
        if (!initialized) return

        VoiceManager.speak(message)
    }

    fun getCurrentState(): StateManager.SystemState {
        return StateManager.getState()
    }

    fun isInitialized(): Boolean {
        return initialized
    }

    fun shutdown() {
        if (!initialized) return

        SystemManager.shutdown()

        appContext = null
        initialized = false

        StateManager.setState(StateManager.SystemState.IDLE)
    }
}
