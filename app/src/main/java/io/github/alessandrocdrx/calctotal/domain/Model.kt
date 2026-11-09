package io.github.alessandrocdrx.calctotal.domain

/** Um fato da tabuada: [a] é a tabuada (ex.: do 7) e [b] o multiplicador. */
data class Fact(val a: Int, val b: Int) {
    val answer: Int get() = a * b
    val label: String get() = "$a × $b"

    companion object {
        val ALL: List<Fact> = (1..10).flatMap { a -> (1..10).map { b -> Fact(a, b) } }
    }
}

enum class InputMethod(val label: String) {
    TECLADO("Teclado"),
    VOZ("Voz");
}

enum class Mode(
    val level: Int?,
    val title: String,
    val description: String,
    /** Modos em que faz sentido limitar a quantidade de perguntas. */
    val usesQuestionCount: Boolean,
    /** Modos que dependem do histórico de respostas. */
    val needsHistory: Boolean = false,
    /** Falso nos modos que montam as contas sozinhos (pulam o passo "Tabuadas"). */
    val usesTables: Boolean = true,
) {
    TREINO_DO_DIA(
        null, "Treino do dia",
        "O caminho para dominar tudo: revisões no momento certo, poucas contas novas por vez com dicas, e tudo misturado.", false, usesTables = false,
    ),
    DIAGNOSTICO(
        null, "Diagnóstico",
        "As 55 contas diferentes, uma vez cada, para descobrir o que você já sabe de cor (3 a 5 min).", false, usesTables = false,
    ),
    CRESCENTE(
        1, "Em ordem: 1 → 10",
        "Tabuada por tabuada, do 1 ao 10, multiplicando de 1 a 10.", false,
    ),
    DECRESCENTE(
        2, "Em ordem: 10 → 1",
        "Tabuada por tabuada, do 10 ao 1, multiplicando de 10 a 1.", false,
    ),
    CADA_TABUADA_ALEATORIA(
        3, "Uma tabuada de cada vez",
        "Termina uma tabuada antes de passar para a próxima. Dentro de cada uma, as perguntas vêm embaralhadas.", false,
    ),
    TODAS_ALEATORIAS(
        4, "Tabuadas misturadas",
        "As tabuadas escolhidas misturadas entre si: 6 × 4, depois 9 × 7, depois 7 × 2…", true,
    ),
    SO_ERROS_EM_ORDEM(
        5, "Só os que errei, em ordem",
        "Contas que você já errou e ainda não acertou 3 vezes seguidas, começando pela tabuada do 1.", false, true,
    ),
    MAIS_ERRADOS_ALEATORIO(
        6, "Os que mais errei, aleatório",
        "As contas com mais erros no seu histórico, embaralhadas.", true, true,
    ),
    MAIS_LENTOS(
        null, "Os mais lentos",
        "As contas em que você mais demora para responder certo.", true, true,
    ),
    TREINO_INTELIGENTE(
        null, "Treino inteligente",
        "Sorteio com peso: contas fracas, lentas, nunca treinadas ou há muito tempo sem treino aparecem mais.", true,
    ),
    CONTRA_O_RELOGIO(
        null, "Contra o relógio",
        "Responda o máximo que conseguir dentro do tempo.", false,
    ),
    PERSONALIZADO(
        null, "Revisar erros da sessão",
        "Refazer as contas erradas da última sessão.", false,
    );

    val isLevel: Boolean get() = level != null

    companion object {
        val selectable: List<Mode> = entries.filter { it != PERSONALIZADO }
    }
}

data class TrainingConfig(
    val mode: Mode = Mode.CRESCENTE,
    val tables: Set<Int> = (1..10).toSet(),
    val minMultiplier: Int = 1,
    val maxMultiplier: Int = 10,
    /** 0 = todas as possíveis. */
    val questionCount: Int = 20,
    val inputMethod: InputMethod = InputMethod.TECLADO,
    val readAloud: Boolean = false,
    /** 0 = sem limite. */
    val timeLimitSeconds: Int = 0,
    val repeatMistakes: Boolean = true,
    val sprintSeconds: Int = 60,
    val customFacts: List<Fact> = emptyList(),
) {
    fun selectedFacts(): List<Fact> =
        tables.sorted().flatMap { a -> (minMultiplier..maxMultiplier).map { b -> Fact(a, b) } }
}

/** Os jogos que aparecem no Início. Cada um abre a escolha do treino com o modo já escolhido. */
enum class Game(val icon: String, val title: String, val description: String, val mode: Mode) {
    MISTURADO("🎲", "Misturado", "As tabuadas escolhidas, embaralhadas", Mode.TODAS_ALEATORIAS),
    EM_ORDEM("🔢", "Em ordem", "Uma tabuada de cada vez", Mode.CRESCENTE),
    PONTOS_FRACOS("🎯", "Pontos fracos", "O que você mais erra ou demora", Mode.MAIS_ERRADOS_ALEATORIO),
    RELOGIO("⏱️", "Contra o relógio", "Quantas você acerta no tempo", Mode.CONTRA_O_RELOGIO);

    companion object {
        /**
         * O jogo a que um modo pertence. Modos que só mudam um detalhe (a direção, misturar ou não,
         * quais pontos fracos) são variações do mesmo jogo, escolhidas em "Mais opções".
         */
        fun of(mode: Mode): Game? = when (mode) {
            Mode.CRESCENTE, Mode.DECRESCENTE -> EM_ORDEM
            Mode.TODAS_ALEATORIAS, Mode.CADA_TABUADA_ALEATORIA -> MISTURADO
            Mode.MAIS_ERRADOS_ALEATORIO, Mode.MAIS_LENTOS, Mode.SO_ERROS_EM_ORDEM, Mode.TREINO_INTELIGENTE -> PONTOS_FRACOS
            Mode.CONTRA_O_RELOGIO -> RELOGIO
            Mode.TREINO_DO_DIA, Mode.DIAGNOSTICO, Mode.PERSONALIZADO -> null
        }
    }
}

/** Aparência do app: seguir o celular, sempre claro ou sempre escuro. */
enum class ThemeMode(val label: String) { AUTO("Auto"), CLARO("Claro"), ESCURO("Escuro") }
