package io.github.alessandrocdrx.calctotal.voice

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.UUID

/** Lê a pergunta em voz alta (opcional). Chama [speak]'s onDone na thread principal. */
class Speaker(context: Context) {
    private val main = Handler(Looper.getMainLooper())
    private var ready = false
    private val callbacks = mutableMapOf<String, () -> Unit>()
    /** Pergunta pedida antes do TTS terminar de iniciar (sempre acontecia na 1ª conta). */
    private var pending: Pair<String, () -> Unit>? = null
    private var failed = false

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
            ready = true
            tts.language = Locale("pt", "BR")
            tts.setSpeechRate(1.15f)
        } else failed = true
        main.post {
            pending?.let { (text, done) -> pending = null; if (ready) speak(text, done) else done() }
        }
    }.also {
        it.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) = finish(utteranceId)
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) = finish(utteranceId)
        })
    }

    private fun finish(id: String?) {
        val cb = synchronized(callbacks) { callbacks.remove(id) } ?: return
        main.post(cb)
    }

    /** Fala o texto; se o TTS não estiver pronto, chama [onDone] imediatamente. */
    fun speak(text: String, onDone: () -> Unit) {
        if (!ready) {
            if (failed) { onDone(); return }
            pending = text to onDone
            // Se o TTS demorar demais para iniciar, segue sem ler para não travar a pergunta.
            main.postDelayed({ pending?.takeIf { it.first == text }?.let { pending = null; it.second() } }, 3000)
            return
        }
        val id = UUID.randomUUID().toString()
        synchronized(callbacks) { callbacks[id] = onDone }
        if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) finish(id)
    }

    fun stop() {
        pending = null
        synchronized(callbacks) { callbacks.clear() }
        tts.stop()
    }

    fun shutdown() {
        stop()
        tts.shutdown()
    }
}
