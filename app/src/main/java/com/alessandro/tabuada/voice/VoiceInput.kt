package com.alessandro.tabuada.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * Envolve o [SpeechRecognizer] do Android. Deve ser usado na thread principal.
 * O microfone é aberto a cada pergunta e reaberto automaticamente quando o reconhecedor
 * desiste por silêncio — quem controla isso é o ViewModel.
 */
class VoiceInput(private val context: Context) {

    interface Listener {
        fun onReady()
        fun onSpeechBegin()
        fun onLevel(rmsDb: Float)
        fun onPartial(alternatives: List<String>)
        fun onFinal(alternatives: List<String>)
        /** [retryable] = silêncio/não entendeu; o resto são erros de permissão/serviço. */
        fun onError(code: Int, retryable: Boolean)
    }

    private var recognizer: SpeechRecognizer? = null
    var listener: Listener? = null
    var isListening = false
        private set

    val isAvailable: Boolean get() = SpeechRecognizer.isRecognitionAvailable(context)

    private fun ensureRecognizer(): SpeechRecognizer {
        recognizer?.let { return it }
        return SpeechRecognizer.createSpeechRecognizer(context).also { r ->
            r.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { listener?.onReady() }
                override fun onBeginningOfSpeech() { listener?.onSpeechBegin() }
                override fun onRmsChanged(rmsdB: Float) { listener?.onLevel(rmsdB) }
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) {
                    isListening = false
                    val retryable = error == SpeechRecognizer.ERROR_NO_MATCH ||
                        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                        error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ||
                        error == SpeechRecognizer.ERROR_CLIENT
                    listener?.onError(error, retryable)
                }
                override fun onResults(results: Bundle?) {
                    isListening = false
                    val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                    listener?.onFinal(list)
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val list = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                    val texts = list.filter { it.isNotBlank() }
                    if (texts.isNotEmpty()) listener?.onPartial(texts)
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            recognizer = r
        }
    }

    fun start() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "pt-BR")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            // O modelo online do Google erra bem menos números curtos que o offline.
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
            // 600 ms cortava a fala no meio ("cinquenta e…"); a resposta certa já é aceita no parcial.
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }
        runCatching {
            val r = ensureRecognizer()
            if (isListening) r.cancel()
            r.startListening(intent)
            isListening = true
        }.onFailure { listener?.onError(-1, false) }
    }

    fun cancel() {
        isListening = false
        runCatching { recognizer?.cancel() }
    }

    fun destroy() {
        cancel()
        runCatching { recognizer?.destroy() }
        recognizer = null
    }
}
