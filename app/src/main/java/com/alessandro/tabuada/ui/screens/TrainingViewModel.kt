package com.alessandro.tabuada.ui.screens

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.alessandro.tabuada.TabuadaApp
import com.alessandro.tabuada.data.AnswerEntity
import com.alessandro.tabuada.data.SessionEntity
import com.alessandro.tabuada.domain.Fact
import com.alessandro.tabuada.domain.InputMethod
import com.alessandro.tabuada.domain.Mode
import com.alessandro.tabuada.domain.NumberParser
import com.alessandro.tabuada.domain.QuestionGenerator
import com.alessandro.tabuada.domain.StatsCalculator
import com.alessandro.tabuada.domain.TrainingConfig
import com.alessandro.tabuada.domain.averageOrZero
import com.alessandro.tabuada.voice.Feedback
import com.alessandro.tabuada.voice.Speaker
import com.alessandro.tabuada.voice.VoiceInput
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class Phase { LOADING, EMPTY, QUESTION, FEEDBACK, PAUSED, FINISHED }

data class AnswerFeedback(
    val correct: Boolean,
    val fact: Fact,
    val given: Int?,
    val timeMs: Long,
    val transcript: String?,
    val timedOut: Boolean,
    val skipped: Boolean,
    val byVoice: Boolean,
)

data class VoiceUi(
    val enabled: Boolean = false,
    val listening: Boolean = false,
    val speaking: Boolean = false,
    val level: Float = 0f,
    val partial: String = "",
    /** Número entendido até agora, mostrado grande para conferir o que foi ouvido. */
    val heard: Int? = null,
    val message: String = "",
    val needsTap: Boolean = false,
)

data class TrainingUiState(
    val phase: Phase = Phase.LOADING,
    val mode: Mode = Mode.CRESCENTE,
    val fact: Fact? = null,
    val index: Int = 0,
    val total: Int = 0,
    val isRetry: Boolean = false,
    val typed: String = "",
    val elapsedMs: Long = 0,
    val questionLimitMs: Long = 0,
    val sprintRemainingMs: Long = 0,
    val sprintTotalMs: Long = 0,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val feedback: AnswerFeedback? = null,
    val voice: VoiceUi = VoiceUi(),
    val sessionId: Long = 0,
    val emptyMessage: String = "",
)

class TrainingViewModel(app: Application) : AndroidViewModel(app), VoiceInput.Listener {

    private val tabuada = app as TabuadaApp
    private val repo = tabuada.repository
    private val settings = tabuada.settings
    private val config: TrainingConfig = settings.config

    private val _state = MutableStateFlow(TrainingUiState(mode = config.mode))
    val state: StateFlow<TrainingUiState> = _state

    /** id da sessão para abrir o resultado; -1 = sair sem resultado. */
    private val _finished = MutableStateFlow<Long?>(null)
    val finished: StateFlow<Long?> = _finished

    private val voice = VoiceInput(app)
    private val speaker: Speaker? = if (config.readAloud) Speaker(app) else null
    private val feedback = Feedback(app)

    private val queue = ArrayDeque<Pair<Fact, Boolean>>() // (conta, é repetição)
    private val retries = mutableMapOf<Fact, Int>()
    private val sessionAnswers = mutableListOf<AnswerEntity>()
    private var session: SessionEntity? = null

    // Cronometragem
    private var questionStart = 0L
    private var timerRunning = false
    private var pausedAt = 0L
    private var sessionActiveMs = 0L
    private var activeSince = 0L
    private var sprintEndsAt = 0L

    // Dados coletados por pergunta
    private var speechStart: Long? = null
    private var voiceAttempts = 0
    private var silentRestarts = 0
    private var corrections = 0
    private var lastAnswerId = 0L
    private var lastAnswerFact: Fact? = null

    private var advanceJob: Job? = null
    private var tickerJob: Job? = null

    private val useVoice = config.inputMethod == InputMethod.VOZ && voice.isAvailable

    init {
        voice.listener = this
        viewModelScope.launch { setup() }
    }

    private suspend fun setup() {
        val stats = StatsCalculator.factStats(repo.answers())
        val facts = QuestionGenerator.generate(config, stats)
        if (facts.isEmpty()) {
            _state.update {
                it.copy(
                    phase = Phase.EMPTY,
                    emptyMessage = when {
                        config.tables.isEmpty() -> "Escolha pelo menos uma tabuada."
                        config.mode.needsHistory -> "Você ainda não tem contas nessa categoria nas tabuadas escolhidas. Treine outros níveis primeiro!"
                        else -> "Nenhuma pergunta para essa configuração."
                    },
                )
            }
            return
        }
        facts.forEach { queue.addLast(it to false) }
        val s = SessionEntity(
            startedAt = System.currentTimeMillis(),
            mode = config.mode.name,
            tables = config.tables.sorted().joinToString(","),
            inputMethod = config.inputMethod.name,
            plannedQuestions = if (config.mode == Mode.CONTRA_O_RELOGIO) 0 else facts.size,
        )
        session = s.copy(id = repo.startSession(s))
        activeSince = SystemClock.elapsedRealtime()
        if (config.mode == Mode.CONTRA_O_RELOGIO) sprintEndsAt = activeSince + config.sprintSeconds * 1000L
        _state.update {
            it.copy(
                sessionId = session!!.id,
                total = if (config.mode == Mode.CONTRA_O_RELOGIO) 0 else facts.size,
                questionLimitMs = config.timeLimitSeconds * 1000L,
                sprintRemainingMs = config.sprintSeconds * 1000L,
                sprintTotalMs = config.sprintSeconds * 1000L,
                voice = VoiceUi(enabled = useVoice, message = if (config.inputMethod == InputMethod.VOZ && !useVoice)
                    "Reconhecimento de voz indisponível neste aparelho. Use o teclado." else ""),
            )
        }
        startTicker()
        nextQuestion(first = true)
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (isActive) {
                delay(100)
                val st = _state.value
                if (st.phase == Phase.PAUSED || st.phase == Phase.FINISHED) continue
                val now = SystemClock.elapsedRealtime()
                if (config.mode == Mode.CONTRA_O_RELOGIO) {
                    val remaining = (sprintEndsAt - now).coerceAtLeast(0)
                    _state.update { it.copy(sprintRemainingMs = remaining) }
                    if (remaining == 0L) { finish(completed = true); continue }
                }
                if (st.phase == Phase.QUESTION && timerRunning) {
                    val elapsed = now - questionStart
                    _state.update { it.copy(elapsedMs = elapsed) }
                    if (config.timeLimitSeconds > 0 && elapsed >= config.timeLimitSeconds * 1000L) {
                        submit(null, config.inputMethod, timedOut = true)
                    }
                }
            }
        }
    }

    private fun nextQuestion(first: Boolean = false) {
        advanceJob?.cancel()
        val next = queue.removeFirstOrNull()
        if (next == null) { finish(completed = true); return }
        speechStart = null; voiceAttempts = 0; silentRestarts = 0; corrections = 0
        timerRunning = false
        _state.update {
            it.copy(
                phase = Phase.QUESTION,
                fact = next.first,
                isRetry = next.second,
                index = if (first) 0 else it.index + 1,
                total = if (config.mode == Mode.CONTRA_O_RELOGIO) 0 else maxOf(it.total, (if (first) 0 else it.index + 1) + 1 + queue.size),
                typed = "",
                elapsedMs = 0,
                feedback = null,
                voice = it.voice.copy(partial = "", heard = null, needsTap = false, message = if (it.voice.enabled) "" else it.voice.message),
            )
        }
        val f = next.first
        if (speaker != null) {
            _state.update { it.copy(voice = it.voice.copy(speaking = true)) }
            speaker.speak("${f.a} vezes ${f.b}") {
                _state.update { it.copy(voice = it.voice.copy(speaking = false)) }
                if (_state.value.phase == Phase.QUESTION && _state.value.fact == f && !timerRunning) beginTiming()
            }
        } else {
            beginTiming()
        }
    }

    private fun beginTiming() {
        questionStart = SystemClock.elapsedRealtime()
        timerRunning = true
        if (useVoice) listen()
    }

    private fun listen() {
        if (!useVoice) return
        voice.start()
        _state.update { it.copy(voice = it.voice.copy(listening = true, needsTap = false)) }
    }

    // ---------- Teclado ----------

    fun onDigit(d: Int) {
        val st = _state.value
        if (st.phase != Phase.QUESTION || st.typed.length >= 3) return
        if (!timerRunning) beginTiming() // usuário respondeu antes da leitura terminar
        if (st.typed.isEmpty() && useVoice) voice.cancel() // começou a digitar: o teclado assume
        val typed = st.typed + d
        _state.update { it.copy(typed = typed) }
        val expected = st.fact?.answer ?: return
        if (config.autoConfirm && typed.length >= expected.toString().length) submitTyped()
    }

    fun onBackspace() {
        if (_state.value.phase != Phase.QUESTION || _state.value.typed.isEmpty()) return
        corrections++
        _state.update { it.copy(typed = it.typed.dropLast(1)) }
    }

    fun submitTyped() {
        val typed = _state.value.typed.toIntOrNull() ?: return
        submit(typed, InputMethod.TECLADO)
    }

    fun skip() {
        if (_state.value.phase == Phase.QUESTION) submit(null, InputMethod.TECLADO, skipped = true)
    }

    // ---------- Voz ----------

    override fun onReady() {
        _state.update { it.copy(voice = it.voice.copy(listening = true)) }
    }

    override fun onSpeechBegin() {
        if (speechStart == null && timerRunning) speechStart = SystemClock.elapsedRealtime() - questionStart
    }

    override fun onLevel(rmsDb: Float) {
        _state.update { it.copy(voice = it.voice.copy(level = ((rmsDb + 2f) / 12f).coerceIn(0f, 1f))) }
    }

    override fun onPartial(alternatives: List<String>) {
        if (_state.value.phase != Phase.QUESTION || _state.value.typed.isNotEmpty()) return
        val fact = _state.value.fact ?: return
        val expected = fact.answer
        val numbers = alternatives.map { it to NumberParser.parse(it) }
        // Resposta certa em qualquer alternativa do parcial: aceita na hora (mais justo com o tempo).
        alternatives.firstOrNull { NumberParser.matches(it, expected, fact.a, fact.b) }?.let { text ->
            voice.cancel()
            submit(expected, InputMethod.VOZ, transcript = text)
            return
        }
        val heard = numbers.firstNotNullOfOrNull { (_, r) -> (r as? NumberParser.Result.Number)?.value }
        _state.update { it.copy(voice = it.voice.copy(partial = alternatives.first(), heard = heard)) }
    }

    override fun onFinal(alternatives: List<String>) {
        if (_state.value.phase != Phase.QUESTION) return
        if (_state.value.typed.isNotEmpty()) return
        _state.update { it.copy(voice = it.voice.copy(listening = false)) }
        // Se alguma alternativa for a resposta certa, fica com ela (o reconhecedor às vezes põe a certa em 2º).
        val fact = _state.value.fact ?: return
        alternatives.firstOrNull { NumberParser.matches(it, fact.answer, fact.a, fact.b) }?.let {
            submit(fact.answer, InputMethod.VOZ, transcript = it); return
        }
        for (alt in alternatives) {
            when (val r = NumberParser.parse(alt)) {
                is NumberParser.Result.Number -> { submit(r.value, InputMethod.VOZ, transcript = alt); return }
                NumberParser.Result.Skip -> { submit(null, InputMethod.VOZ, skipped = true, transcript = alt); return }
                NumberParser.Result.Nothing -> Unit
            }
        }
        if (submitHeard()) return
        val heard = alternatives.firstOrNull().orEmpty()
        _state.update {
            it.copy(voice = it.voice.copy(message = if (heard.isBlank()) "Não entendi, fale de novo" else "Ouvi \"$heard\" — fale só o número"))
        }
        relisten()
    }

    override fun onError(code: Int, retryable: Boolean) {
        if (_state.value.phase != Phase.QUESTION) return
        _state.update { it.copy(voice = it.voice.copy(listening = false, level = 0f)) }
        if (!retryable) {
            _state.update { it.copy(voice = it.voice.copy(needsTap = true, message = "Microfone indisponível (erro $code). Toque no microfone ou use o teclado.")) }
            return
        }
        if (submitHeard()) return
        relisten()
    }

    /**
     * O número já apareceu na tela (parcial), mas o reconhecedor terminou sem resultado final:
     * vale o que foi mostrado, em vez de pedir para falar de novo.
     */
    private fun submitHeard(): Boolean {
        val v = _state.value.voice
        val heard = v.heard ?: return false
        submit(heard, InputMethod.VOZ, transcript = v.partial)
        return true
    }

    private fun relisten() {
        _state.update { it.copy(voice = it.voice.copy(heard = null)) }
        voiceAttempts++
        silentRestarts++
        if (silentRestarts > 6) {
            _state.update { it.copy(voice = it.voice.copy(needsTap = true, listening = false, message = "Microfone em pausa. Toque para falar.")) }
            return
        }
        viewModelScope.launch {
            delay(150)
            if (_state.value.phase == Phase.QUESTION) listen()
        }
    }

    fun onMicTap() {
        if (_state.value.phase != Phase.QUESTION || !useVoice) return
        silentRestarts = 0
        if (!timerRunning) beginTiming() else listen()
        _state.update { it.copy(voice = it.voice.copy(message = "")) }
    }

    // ---------- Resposta ----------

    private fun submit(
        given: Int?,
        method: InputMethod,
        timedOut: Boolean = false,
        skipped: Boolean = false,
        transcript: String? = null,
    ) {
        val st = _state.value
        if (st.phase != Phase.QUESTION) return
        val fact = st.fact ?: return
        val timeMs = if (timerRunning) SystemClock.elapsedRealtime() - questionStart else 0L
        timerRunning = false
        voice.cancel()
        speaker?.stop()
        val correct = given == fact.answer
        val sess = session ?: return

        val answer = AnswerEntity(
            sessionId = sess.id,
            timestamp = System.currentTimeMillis(),
            a = fact.a,
            b = fact.b,
            expected = fact.answer,
            given = given,
            correct = correct,
            timeMs = timeMs,
            speechStartMs = if (method == InputMethod.VOZ) speechStart else null,
            inputMethod = method.name,
            mode = config.mode.name,
            questionIndex = st.index,
            isRetry = st.isRetry,
            timedOut = timedOut,
            skipped = skipped,
            transcript = transcript,
            voiceAttempts = voiceAttempts,
            corrections = corrections,
        )
        lastAnswerFact = fact
        viewModelScope.launch {
            val id = repo.saveAnswer(answer)
            lastAnswerId = id
            sessionAnswers.add(answer.copy(id = id))
        }

        if (!correct && config.repeatMistakes && config.mode != Mode.CONTRA_O_RELOGIO) {
            val n = retries.getOrDefault(fact, 0)
            if (n < 2) { retries[fact] = n + 1; queue.addLast(fact to true) }
        }

        if (correct) feedback.correct(settings.sounds) else feedback.wrong(settings.errorSound, settings.vibration)

        _state.update {
            val streak = if (correct) it.streak + 1 else 0
            it.copy(
                phase = Phase.FEEDBACK,
                correctCount = it.correctCount + if (correct) 1 else 0,
                wrongCount = it.wrongCount + if (correct) 0 else 1,
                streak = streak,
                bestStreak = maxOf(it.bestStreak, streak),
                elapsedMs = timeMs,
                feedback = AnswerFeedback(correct, fact, given, timeMs, transcript, timedOut, skipped, method == InputMethod.VOZ),
                voice = it.voice.copy(listening = false, level = 0f),
            )
        }
        val wait = when {
            correct -> 900L
            config.mode == Mode.CONTRA_O_RELOGIO -> 1200L
            else -> 2200L
        }
        advanceJob?.cancel()
        advanceJob = viewModelScope.launch {
            delay(wait)
            if (_state.value.phase == Phase.FEEDBACK) nextQuestion()
        }
    }

    fun continueNow() {
        if (_state.value.phase == Phase.FEEDBACK) nextQuestion()
    }

    /** "O app entendeu errado": descarta a resposta das estatísticas e repete a pergunta. */
    fun reportRecognitionIssue() {
        val st = _state.value
        val fb = st.feedback ?: return
        if (st.phase != Phase.FEEDBACK || fb.correct) return
        advanceJob?.cancel()
        viewModelScope.launch {
            // garante que o insert terminou
            var tries = 0
            while (sessionAnswers.lastOrNull()?.let { Fact(it.a, it.b) } != fb.fact && tries++ < 20) delay(50)
            val last = sessionAnswers.lastOrNull()
            if (last != null) {
                repo.markRecognitionIssue(last.id)
                sessionAnswers[sessionAnswers.lastIndex] = last.copy(recognitionIssue = true)
            }
        }
        // desfaz a repetição que seria agendada e o placar
        retries[fb.fact]?.let { n ->
            queue.lastOrNull()?.takeIf { it.first == fb.fact && it.second }?.let { queue.removeLast() }
            if (n <= 1) retries.remove(fb.fact) else retries[fb.fact] = n - 1
        }
        // Volta para o fim da fila: é revista no final, sem contar como erro.
        queue.addLast(fb.fact to st.isRetry)
        _state.update {
            it.copy(
                wrongCount = it.wrongCount - 1,
                voice = it.voice.copy(message = "Ok, ${fb.fact.label} volta no final."),
            )
        }
        nextQuestion()
    }

    // ---------- Pausa / fim ----------

    fun pause() {
        val st = _state.value
        if (st.phase != Phase.QUESTION && st.phase != Phase.FEEDBACK) return
        advanceJob?.cancel()
        voice.cancel()
        speaker?.stop()
        pausedAt = SystemClock.elapsedRealtime()
        sessionActiveMs += pausedAt - activeSince
        _state.update { it.copy(phase = Phase.PAUSED, voice = it.voice.copy(listening = false)) }
    }

    fun resume() {
        if (_state.value.phase != Phase.PAUSED) return
        val now = SystemClock.elapsedRealtime()
        val pausedFor = now - pausedAt
        activeSince = now
        sprintEndsAt += pausedFor
        val st = _state.value
        if (st.feedback != null) {
            // estava no feedback: segue para a próxima
            _state.update { it.copy(phase = Phase.FEEDBACK) }
            nextQuestion()
        } else {
            // reapresenta a mesma pergunta com o tempo zerado (a pausa deixou ver a conta)
            st.fact?.let { queue.addFirst(it to st.isRetry) }
            _state.update { it.copy(index = it.index - 1) }
            nextQuestion(first = st.index == 0 && st.correctCount + st.wrongCount == 0)
        }
    }

    fun quit() = finish(completed = false)

    private fun finish(completed: Boolean) {
        if (_state.value.phase == Phase.FINISHED) return
        advanceJob?.cancel()
        tickerJob?.cancel()
        voice.cancel()
        speaker?.stop()
        if (_state.value.phase != Phase.PAUSED) sessionActiveMs += SystemClock.elapsedRealtime() - activeSince
        val st = _state.value
        val sess = session
        _state.update { it.copy(phase = Phase.FINISHED) }
        if (sess == null) return
        viewModelScope.launch {
            delay(150) // deixa o último insert terminar
            val valid = sessionAnswers.filter { !it.recognitionIssue }
            repo.updateSession(
                sess.copy(
                    endedAt = System.currentTimeMillis(),
                    answered = valid.size,
                    correctCount = valid.count { it.correct },
                    wrongCount = valid.count { !it.correct },
                    avgTimeMs = valid.filter { it.correct }.map { it.timeMs }.averageOrZero(),
                    bestStreak = st.bestStreak,
                    activeMs = sessionActiveMs,
                    completed = completed,
                )
            )
            repo.cleanup()
            _finished.value = if (valid.isEmpty()) -1 else sess.id
        }
    }

    override fun onCleared() {
        voice.destroy()
        speaker?.shutdown()
        feedback.release()
    }
}
