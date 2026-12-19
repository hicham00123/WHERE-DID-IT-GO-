package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

data class SpeechHypothesis(val text: String, val confidence: Float?)

data class InlineRecognitionResult(
    val hypotheses: List<SpeechHypothesis>,
    val detectedLanguage: String?
)

class InlineVoiceRecognizer(context: Context) {
    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null

    fun start(
        languageTag: String,
        languageCandidates: List<String>,
        onListening: (Boolean) -> Unit,
        onPartialResult: (String) -> Unit,
        onResult: (InlineRecognitionResult) -> Unit,
        onError: (String) -> Unit
    ): Boolean {
        stop()
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            onListening(false)
            onError("Speech recognition is unavailable on this device.")
            return false
        }

        val activeRecognizer = runCatching { SpeechRecognizer.createSpeechRecognizer(appContext) }.getOrNull()
        if (activeRecognizer == null) {
            onListening(false)
            onError("Could not start speech recognition.")
            return false
        }
        recognizer = activeRecognizer
        var detectedLanguage: String? = null
        activeRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (recognizer === activeRecognizer) onListening(true)
            }
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit

            override fun onPartialResults(partialResults: Bundle?) {
                if (recognizer !== activeRecognizer) return
                partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.takeIf(String::isNotBlank)?.let(onPartialResult)
            }

            override fun onLanguageDetection(results: Bundle) {
                if (Build.VERSION.SDK_INT >= 34 && recognizer === activeRecognizer) {
                    detectedLanguage = results.getString(SpeechRecognizer.DETECTED_LANGUAGE)
                }
            }

            override fun onResults(results: Bundle?) {
                if (recognizer !== activeRecognizer) return
                val texts = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val confidenceScores = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)
                val hypotheses = texts.mapIndexedNotNull { index, text ->
                    text.trim().takeIf(String::isNotEmpty)?.let { recognized ->
                        val score = confidenceScores?.getOrNull(index)?.takeIf { it in 0f..1f }
                        SpeechHypothesis(recognized, score)
                    }
                }
                stopActive(activeRecognizer)
                onListening(false)
                if (hypotheses.isNotEmpty()) onResult(InlineRecognitionResult(hypotheses, detectedLanguage))
                else onError("I didn't catch that. Tap Poppy and try again, or tap the status to edit.")
            }

            override fun onError(error: Int) {
                if (recognizer !== activeRecognizer) return
                stopActive(activeRecognizer)
                onListening(false)
                onError(when (error) {
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Allow microphone access to use voice commands."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech recognition needs a network connection."
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "I didn't catch that. Tap Poppy and try again."
                    else -> "Speech recognition stopped. Tap Poppy to try again."
                })
            }
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)

        if (Build.VERSION.SDK_INT >= 34) {
            val allowedLanguages = (languageCandidates + languageTag).filter(String::isNotBlank).distinct()
            intent.putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_DETECTION, true)
                .putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_SWITCH, RecognizerIntent.LANGUAGE_SWITCH_BALANCED)
                .putStringArrayListExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_DETECTION_ALLOWED_LANGUAGES,
                    ArrayList(allowedLanguages)
                )
        }

        return runCatching {
            onListening(true)
            activeRecognizer.startListening(intent)
            true
        }.getOrElse {
            stopActive(activeRecognizer)
            onListening(false)
            onError("Could not start speech recognition. Tap Poppy to try again.")
            false
        }
    }

    fun stop() {
        recognizer?.let(::stopActive)
    }

    private fun stopActive(active: SpeechRecognizer) {
        if (recognizer === active) recognizer = null
        runCatching { active.cancel() }
        runCatching { active.destroy() }
    }
}
