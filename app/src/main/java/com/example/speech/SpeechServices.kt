package com.example.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

class AndroidTextToSpeechManager(private val context: Context) {
    private var tts: TextToSpeech? = null
    private var isReady = false
    private var currentRate = 0.85f

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val result = tts?.setLanguage(Locale.US)
                    if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                        Log.e("TTS", "Language US English not supported!")
                    } else {
                        isReady = true
                        // Adjust pronunciation speed a pinch slower for language learners to comprehend easily
                        tts?.setSpeechRate(currentRate)
                    }
                } else {
                    Log.e("TTS", "TTS Initialization failed!")
                }
            }
        } catch (t: Throwable) {
            Log.e("TTS", "TTS initialization failed", t)
        }
    }

    fun setRate(rate: Float) {
        currentRate = rate
        if (isReady) {
            try {
                tts?.setSpeechRate(rate)
            } catch (t: Throwable) {
                Log.e("TTS", "setSpeechRate failed", t)
            }
        }
    }

    fun speak(text: String) {
        if (isReady) {
            try {
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "LingoAITTS")
            } catch (t: Throwable) {
                Log.e("TTS", "speak failed", t)
            }
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (t: Throwable) {
            Log.e("TTS", "stop failed", t)
        }
    }

    fun destroy() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (t: Throwable) {
            Log.e("TTS", "destroy failed", t)
        }
    }
}

class AndroidSpeechToTextManager(
    private val context: Context,
    private val onResult: (String) -> Unit,
    private val onPartial: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val onStateChange: (SpeechState) -> Unit
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private val speechIntent: Intent
    private val mainHandler = Handler(Looper.getMainLooper())
    private var isDestroyed = false

    enum class SpeechState {
        IDLE, LISTENING, PROCESSING, ERROR
    }

    companion object {
        private var activeRecognizerRef: java.lang.ref.WeakReference<SpeechRecognizer>? = null

        @Synchronized
        private fun releaseActiveRecognizer() {
            try {
                activeRecognizerRef?.get()?.let { recognizer ->
                    Log.d("STT", "Releasing previously active SpeechRecognizer")
                    try { recognizer.cancel() } catch (e: Throwable) { /* ignore */ }
                    try { recognizer.destroy() } catch (e: Throwable) { /* ignore */ }
                }
            } catch (t: Throwable) {
                Log.e("STT", "Error during releaseActiveRecognizer", t)
            } finally {
                activeRecognizerRef = null
            }
        }
    }

    init {
        speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toString())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        val initBlock = {
            if (!isDestroyed) {
                try {
                    // Release any previously active recognizer to avoid binder or resource collisions
                    releaseActiveRecognizer()

                    val appContext = context.applicationContext
                    if (SpeechRecognizer.isRecognitionAvailable(appContext)) {
                        val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
                        speechRecognizer = recognizer
                        activeRecognizerRef = java.lang.ref.WeakReference(recognizer)

                        recognizer.apply {
                            setRecognitionListener(object : RecognitionListener {
                                override fun onReadyForSpeech(params: Bundle?) {
                                    if (isDestroyed) return
                                    dispatchOnMain { onStateChange(SpeechState.LISTENING) }
                                }

                                override fun onBeginningOfSpeech() {}

                                override fun onRmsChanged(rmsdB: Float) {}

                                override fun onBufferReceived(buffer: ByteArray?) {}

                                override fun onEndOfSpeech() {
                                    if (isDestroyed) return
                                    dispatchOnMain { onStateChange(SpeechState.PROCESSING) }
                                }

                                override fun onError(error: Int) {
                                    if (isDestroyed) return
                                    val msg = when (error) {
                                        SpeechRecognizer.ERROR_AUDIO -> "Erro de gravação de áudio."
                                        SpeechRecognizer.ERROR_CLIENT -> "Erro no cliente de fala."
                                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permissão de gravação de áudio ausente!"
                                        SpeechRecognizer.ERROR_NETWORK -> "Erro de rede no reconhecimento."
                                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Tempo de resposta de rede esgotado."
                                        SpeechRecognizer.ERROR_NO_MATCH -> "Não entendi nada do áudio. Tente novamente."
                                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Serviço de fala ocupado."
                                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Silêncio detectado. Fale novamente."
                                        else -> "Falha na decodificação do áudio."
                                    }
                                    Log.e("STT", "Speech recognition error: $error -> $msg")
                                    dispatchOnMain {
                                        onError(msg)
                                        onStateChange(SpeechState.ERROR)
                                    }
                                }

                                override fun onResults(results: Bundle?) {
                                    if (isDestroyed) return
                                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                    val word = matches?.firstOrNull() ?: ""
                                    dispatchOnMain {
                                        onResult(word)
                                        onStateChange(SpeechState.IDLE)
                                    }
                                }

                                override fun onPartialResults(partialResults: Bundle?) {
                                    if (isDestroyed) return
                                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                    val word = matches?.firstOrNull() ?: ""
                                    dispatchOnMain { onPartial(word) }
                                }

                                override fun onEvent(eventType: Int, params: Bundle?) {}
                            })
                        }
                    } else {
                        Log.e("STT", "Speech recognition NOT available on this system configuration")
                    }
                } catch (t: Throwable) {
                    Log.e("STT", "Failed to create SpeechRecognizer", t)
                }
            }
        }

        if (Looper.myLooper() == Looper.getMainLooper()) {
            initBlock()
        } else {
            mainHandler.post(initBlock)
        }
    }

    private fun dispatchOnMain(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            try { action() } catch (t: Throwable) { Log.e("STT", "Action execution failed", t) }
        } else {
            mainHandler.post {
                try { action() } catch (t: Throwable) { Log.e("STT", "Action async execution failed", t) }
            }
        }
    }

    fun startListening() {
        val action = {
            if (!isDestroyed) {
                val recognizer = speechRecognizer
                if (recognizer != null) {
                    try {
                        recognizer.startListening(speechIntent)
                    } catch (t: Throwable) {
                        Log.e("STT", "Listening launch error", t)
                        onError("Erro ao iniciar microfone: ${t.localizedMessage}")
                        onStateChange(SpeechState.ERROR)
                    }
                } else {
                    onError("Reconhecimento de voz não disponível neste aparelho. Por favor utilize a digitação.")
                }
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post(action)
        }
    }

    fun stopListening() {
        val action = {
            if (!isDestroyed) {
                try {
                    speechRecognizer?.stopListening()
                } catch (t: Throwable) {
                    Log.e("STT", "stopListening error", t)
                }
                onStateChange(SpeechState.IDLE)
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post(action)
        }
    }

    fun cancel() {
        val action = {
            if (!isDestroyed) {
                try {
                    speechRecognizer?.cancel()
                } catch (t: Throwable) {
                    Log.e("STT", "cancel error", t)
                }
                onStateChange(SpeechState.IDLE)
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post(action)
        }
    }

    fun destroy() {
        isDestroyed = true
        val action = {
            try {
                speechRecognizer?.cancel()
            } catch (t: Throwable) {
                Log.e("STT", "cancel in destroy error", t)
            }
            try {
                speechRecognizer?.destroy()
            } catch (t: Throwable) {
                Log.e("STT", "destroy error", t)
            }
            speechRecognizer = null
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post(action)
        }
    }
}
