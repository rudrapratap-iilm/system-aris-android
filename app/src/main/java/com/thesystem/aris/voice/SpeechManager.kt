package com.thesystem.aris.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.thesystem.aris.core.StateManager
import java.util.Locale

/**
 * Manages speech recognition for A.R.I.S.
 */
object SpeechManager {

    private var speechRecognizer: SpeechRecognizer? = null
    private var listening = false

    fun initialize(
        context: Context,
        onResult: (String) -> Unit,
        onError: (String) -> Unit = {}
    ): Boolean {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Speech recognition is unavailable.")
            return false
        }

        stop()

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
                    onError("Speech recognition error: $error")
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
                        onResult(spokenText)
                    } else {
                        onError("I didn't catch that. Please try again.")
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

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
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

        listening = true
        recognizer.startListening(intent)
        return true
    }

    fun stop() {
        listening = false
        speechRecognizer?.cancel()
        speechRecognizer?.destroy()
        speechRecognizer = null

        StateManager.setState(
            StateManager.SystemState.IDLE
        )
    }

    fun isListening(): Boolean {
        return listening
    }
}