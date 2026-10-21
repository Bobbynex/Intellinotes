package com.example.intellinotes.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log

class SpeechToTextManager(private val context: Context) {

    private var speechRecognizer: SpeechRecognizer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var currentSessionId = 0
    private var isActive = false

    // Must be called on the main thread (from MainActivity.onCreate)
    fun initialize() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { initialize() }
            return
        }
        if (speechRecognizer != null) return

        logAvailableEngines()

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            Log.e("STT", "isRecognitionAvailable() returned false — using default recognizer anyway")
        }

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
        Log.d("STT", "SpeechRecognizer initialized: ${speechRecognizer != null}")
    }

    private fun logAvailableEngines() {
        try {
            val pm = context.packageManager
            val intent = Intent("android.speech.RecognitionService")
            val services = pm.queryIntentServices(intent, 0)
            Log.d("STT", "=== Available speech engines on this device ===")
            if (services.isEmpty()) Log.d("STT", "  None found via standard query")
            services.forEach {
                Log.d("STT", "  → ${it.serviceInfo.packageName} / ${it.serviceInfo.name}")
            }
            Log.d("STT", "==============================================")
        } catch (e: Exception) {
            Log.e("STT", "Error querying engines: ${e.message}")
        }
    }

    fun startListening(
        languageTag: String,
        onPartialResult: (String) -> Unit,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        mainHandler.post {
            var recognizer = speechRecognizer
            if (recognizer == null) {
                Log.e("STT", "Recognizer is null — reinitializing")
                recognizer = SpeechRecognizer.createSpeechRecognizer(context)
                speechRecognizer = recognizer
            }

            // Only stop if a session is already active — avoids busy error on first call
            if (isActive) {
                Log.d("STT", "Stopping previous active session before restart")
                runCatching { recognizer.stopListening() }
            }

            val delayMs = if (isActive) 150L else 0L
            isActive = false

            mainHandler.postDelayed({
                val sessionId = ++currentSessionId
                Log.d("STT", "Starting session $sessionId for language: $languageTag")

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        isActive = true
                        Log.d("STT", "[$sessionId] onReadyForSpeech")
                    }
                    override fun onBeginningOfSpeech() {
                        Log.d("STT", "[$sessionId] onBeginningOfSpeech")
                    }
                    override fun onRmsChanged(rmsdB: Float) = Unit
                    override fun onBufferReceived(buffer: ByteArray?) = Unit
                    override fun onEndOfSpeech() {
                        Log.d("STT", "[$sessionId] onEndOfSpeech")
                    }
                    override fun onEvent(eventType: Int, params: Bundle?) = Unit

                    override fun onPartialResults(partialResults: Bundle?) {
                        if (sessionId != currentSessionId) return
                        val text = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull().orEmpty()
                        Log.d("STT", "[$sessionId] onPartialResults: '$text'")
                        if (text.isNotBlank()) onPartialResult(text)
                    }

                    override fun onResults(results: Bundle?) {
                        if (sessionId != currentSessionId) {
                            Log.w("STT", "[$sessionId] Stale onResults dropped (current=$currentSessionId)")
                            return
                        }
                        isActive = false
                        val text = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull().orEmpty()
                        Log.d("STT", "[$sessionId] onResults: '$text'")
                        if (text.isBlank()) {
                            onError("No speech recognized.")
                        } else {
                            onFinalResult(text)
                        }
                    }

                    override fun onError(error: Int) {
                        if (sessionId != currentSessionId) {
                            Log.w("STT", "[$sessionId] Stale onError dropped: $error")
                            return
                        }
                        isActive = false
                        Log.e("STT", "[$sessionId] onError: $error — ${errorMessage(error)}")

                        when (error) {
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                                mainHandler.postDelayed({
                                    if (sessionId == currentSessionId) {
                                        onError(errorMessage(error))
                                    }
                                }, 500)
                            }
                            else -> onError(errorMessage(error))
                        }
                    }
                })

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                }

                recognizer.startListening(intent)
                Log.d("STT", "[$sessionId] startListening dispatched")

            }, delayMs)
        }
    }

    fun stopListening() {
        mainHandler.post {
            Log.d("STT", "stopListening called")
            isActive = false
            currentSessionId++ // invalidate pending callbacks
            runCatching { speechRecognizer?.stopListening() }
        }
    }

    fun destroy() {
        mainHandler.post {
            Log.d("STT", "destroy called")
            isActive = false
            currentSessionId++
            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = null
        }
    }

    private fun errorMessage(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
        SpeechRecognizer.ERROR_CLIENT -> "Speech recognition client error."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
        SpeechRecognizer.ERROR_NETWORK -> "Network error. Please check your connection."
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout."
        SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy."
        SpeechRecognizer.ERROR_SERVER -> "Server error."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected."
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED -> "Language not supported."
        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "Language pack not installed."
        else -> "Speech recognition failed. Error $error"
    }
}