package com.thesystem.aris.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.thesystem.aris.core.StateManager
import java.util.Locale

object SpeechManager {

    private var speechRecognizer: SpeechRecognizer? = null
    private var listening = false
    private var resultCallback: (String) -> Unit = {}
    private var errorCallback: (String) -> Unit = {}

    fun initialize(
        context: Context,
        onResult: (String) -> Unit,
        onError: (String) -> Unit = {}
    ): Boolean {

        shutdown()

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Speech recognition is unavailable.")
            return false
        }

        resultCallback = onResult
        errorCallback = onError

        speechRecognizer =
            SpeechRecognizer.createSpeechRecognizer(context)

        speechRecognizer?.setRecognitionListener(
            object : RecognitionListener {

                override fun onReadyForSpeech(params: Bundle?) {
                    listening = true
                    StateManager.setState(
                        StateManager.SystemState.LISTENING
                    )
                }

                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    listening = false
                    StateManager.setState(
                        StateManager.SystemState.THINKING
                    )
                }

                override fun onError(error: Int) {
                    listening = false
                    StateManager.setState(
                        StateManager.SystemState.IDLE
                    )
                    errorCallback("Speech recognition error: $error")
                }

                override fun onResults(results: Bundle?) {
                    listening = false

                    val matches = results?.getStringArrayList(
                        SpeechRecognizer.RESULTS_RECOGNITION
                    )

                    val spokenText = matches?.firstOrNull().orEmpty()

                    StateManager.setState(
                        StateManager.SystemState.THINKING
                    )

                    if (spokenText.isNotBlank()) {
                        resultCallback(spokenText)
                    } else {
                        errorCallback("I didn't catch that. Please try again.")
                    }
                }

                override fun onPartialResults(
                    partialResults: Bundle?
                ) = Unit

                override fun onEvent(
                    eventType: Int,
                    params: Bundle?
                ) = Unit
            }
        )

        return true
    }

    fun startListening(context: Context): Boolean {
        val recognizer = speechRecognizer ?: return false

        if (listening) return true

        val intent = Intent(
            RecognizerIntent.ACTION_RECOGNIZE_SPEECH
        ).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,
                Locale.getDefault()
            )
            putExtra(
                RecognizerIntent.EXTRA_PARTIAL_RESULTS,
                true
            )
        }

        return try {
            recognizer.startListening(intent)
            true
        } catch (exception: Exception) {
            errorCallback("Unable to start speech recognition.")
            false
        }
    }

    fun stopListening() {
        listening = false
        speechRecognizer?.cancel()
        StateManager.setState(StateManager.SystemState.IDLE)
    }

    fun shutdown() {
        listening = false
        speechRecognizer?.cancel()
        speechRecognizer?.destroy()
        speechRecognizer = null

        resultCallback = {}
        errorCallback = {}

        StateManager.setState(StateManager.SystemState.IDLE)
    }

    fun isListening(): Boolean {
        return listening
    }
}