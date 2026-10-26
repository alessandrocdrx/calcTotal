package io.github.alessandrocdrx.calctotal.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Cada resposta dada pelo usuário, com todos os detalhes possíveis para estatística. */
@Entity(tableName = "answers", indices = [Index("sessionId"), Index(value = ["a", "b"])])
data class AnswerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    /** Momento (epoch ms) em que a resposta foi registrada. */
    val timestamp: Long,
    val a: Int,
    val b: Int,
    val expected: Int,
    /** Número respondido; null quando pulou ou estourou o tempo. */
    val given: Int?,
    val correct: Boolean,
    /** Tempo oficial de resposta, em ms (da pergunta aparecer até a resposta). */
    val timeMs: Long,
    /** Só voz: tempo até começar a falar (reação), em ms. */
    val speechStartMs: Long? = null,
    /** TECLADO ou VOZ: como a resposta foi efetivamente dada. */
    val inputMethod: String,
    val mode: String,
    /** Posição da pergunta na sessão (0, 1, 2...). */
    val questionIndex: Int,
    /** Pergunta refeita no fim da sessão por ter sido errada. */
    val isRetry: Boolean = false,
    val timedOut: Boolean = false,
    val skipped: Boolean = false,
    /** Só voz: o que o reconhecedor entendeu. */
    val transcript: String? = null,
    /** Só voz: quantas vezes o microfone precisou ser reaberto. */
    val voiceAttempts: Int = 0,
    /** Só teclado: quantas vezes apagou um dígito (hesitação). */
    val corrections: Int = 0,
    /** Marcado pelo usuário como "o app entendeu errado"; fica fora das estatísticas. */
    val recognitionIssue: Boolean = false,
)

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Long,
    val endedAt: Long? = null,
    val mode: String,
    val tables: String,
    val inputMethod: String,
    val plannedQuestions: Int,
    val answered: Int = 0,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val avgTimeMs: Long = 0,
    val bestStreak: Int = 0,
    /** Tempo efetivo de treino, descontando pausas. */
    val activeMs: Long = 0,
    val completed: Boolean = false,
)
