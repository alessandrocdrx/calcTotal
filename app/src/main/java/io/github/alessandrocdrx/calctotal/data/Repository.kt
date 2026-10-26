package io.github.alessandrocdrx.calctotal.data

import android.content.Context
import io.github.alessandrocdrx.calctotal.domain.AllStats
import io.github.alessandrocdrx.calctotal.domain.StatsCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class Repository(private val dao: CalcDao) {

    val stats: Flow<AllStats> = combine(dao.answersFlow(), dao.sessionsFlow()) { a, s ->
        StatsCalculator.compute(a, s)
    }.flowOn(Dispatchers.Default)

    val sessions: Flow<List<SessionEntity>> = dao.sessionsFlow()

    suspend fun answers() = dao.answers()
    suspend fun startSession(s: SessionEntity) = dao.insertSession(s)
    suspend fun updateSession(s: SessionEntity) = dao.updateSession(s)
    suspend fun session(id: Long) = dao.session(id)
    suspend fun sessions() = dao.sessions()
    suspend fun saveAnswer(a: AnswerEntity) = dao.insertAnswer(a)
    suspend fun markRecognitionIssue(id: Long) = dao.markRecognitionIssue(id)
    suspend fun answersForSession(id: Long) = dao.answersForSession(id)
    suspend fun cleanup() = dao.deleteEmptySessions()

    suspend fun clearAll() {
        dao.clearAnswers()
        dao.clearSessions()
    }

    /** Gera um CSV com todas as respostas, para análise em planilha. */
    suspend fun exportCsv(context: Context): File = withContext(Dispatchers.IO) {
        val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault())
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "calctotal-respostas.csv")
        val sessions = dao.sessions().associateBy { it.id }
        file.bufferedWriter().use { w ->
            w.appendLine(
                "id;sessao;data_hora;tabuada;multiplicador;resposta_certa;resposta_dada;acertou;" +
                    "tempo_ms;inicio_fala_ms;entrada;modo;posicao;refeita;tempo_esgotado;pulou;" +
                    "transcricao;tentativas_voz;correcoes_teclado;erro_reconhecimento;sessao_completa"
            )
            for (a in dao.answers()) {
                w.appendLine(
                    listOf(
                        a.id, a.sessionId, fmt.format(Instant.ofEpochMilli(a.timestamp)), a.a, a.b, a.expected,
                        a.given ?: "", if (a.correct) 1 else 0, a.timeMs, a.speechStartMs ?: "", a.inputMethod,
                        a.mode, a.questionIndex + 1, b(a.isRetry), b(a.timedOut), b(a.skipped),
                        (a.transcript ?: "").replace(";", ","), a.voiceAttempts, a.corrections,
                        b(a.recognitionIssue), b(sessions[a.sessionId]?.completed == true),
                    ).joinToString(";")
                )
            }
        }
        file
    }

    private fun b(v: Boolean) = if (v) 1 else 0
}
