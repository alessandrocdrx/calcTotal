package io.github.alessandrocdrx.calctotal.data

import android.content.Context
import io.github.alessandrocdrx.calctotal.domain.Fact
import io.github.alessandrocdrx.calctotal.domain.InputMethod
import io.github.alessandrocdrx.calctotal.domain.Mode
import io.github.alessandrocdrx.calctotal.domain.ThemeMode
import io.github.alessandrocdrx.calctotal.domain.TrainingConfig

/** Guarda a última configuração de treino e as preferências do usuário. */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var config: TrainingConfig
        get() {
            val d = TrainingConfig()
            return TrainingConfig(
                mode = runCatching { Mode.valueOf(prefs.getString("mode", d.mode.name)!!) }.getOrDefault(d.mode),
                tables = prefs.getString("tables", null)?.split(",")?.mapNotNull { it.toIntOrNull() }?.toSet()
                    ?: d.tables,
                minMultiplier = prefs.getInt("minMult", d.minMultiplier),
                maxMultiplier = prefs.getInt("maxMult", d.maxMultiplier),
                questionCount = prefs.getInt("count", d.questionCount),
                inputMethod = runCatching { InputMethod.valueOf(prefs.getString("input", d.inputMethod.name)!!) }
                    .getOrDefault(d.inputMethod),
                readAloud = prefs.getBoolean("readAloud", d.readAloud),
                timeLimitSeconds = prefs.getInt("timeLimit", d.timeLimitSeconds),
                repeatMistakes = prefs.getBoolean("repeat", d.repeatMistakes),
                sprintSeconds = prefs.getInt("sprint", d.sprintSeconds),
                customFacts = prefs.getString("custom", "")!!.split(";").mapNotNull { pair ->
                    val p = pair.split("x").mapNotNull { it.toIntOrNull() }
                    if (p.size == 2) Fact(p[0], p[1]) else null
                },
            )
        }
        set(c) {
            prefs.edit()
                .putString("mode", c.mode.name)
                .putString("tables", c.tables.sorted().joinToString(","))
                .putInt("minMult", c.minMultiplier)
                .putInt("maxMult", c.maxMultiplier)
                .putInt("count", c.questionCount)
                .putString("input", c.inputMethod.name)
                .putBoolean("readAloud", c.readAloud)
                .putInt("timeLimit", c.timeLimitSeconds)
                .putBoolean("repeat", c.repeatMistakes)
                .putInt("sprint", c.sprintSeconds)
                .putString("custom", c.customFacts.joinToString(";") { "${it.a}x${it.b}" })
                .apply()
        }

    /** Já escolheu algum treino antes (mostra o "Jogar de novo" no Início). */
    val hasLastConfig: Boolean get() = prefs.contains("mode")

    var theme: ThemeMode
        get() = runCatching { ThemeMode.valueOf(prefs.getString("theme", ThemeMode.AUTO.name)!!) }.getOrDefault(ThemeMode.AUTO)
        set(v) = prefs.edit().putString("theme", v.name).apply()

    /** Já viu as boas-vindas da primeira vez. */
    var welcomeSeen: Boolean
        get() = prefs.getBoolean("welcomeSeen", false)
        set(v) = prefs.edit().putBoolean("welcomeSeen", v).apply()

    var dailyGoal: Int
        get() = prefs.getInt("dailyGoal", 100)
        set(v) = prefs.edit().putInt("dailyGoal", v).apply()

    var sounds: Boolean
        get() = prefs.getBoolean("sounds", true)
        set(v) = prefs.edit().putBoolean("sounds", v).apply()

    var errorSound: Boolean
        get() = prefs.getBoolean("errorSound", true)
        set(v) = prefs.edit().putBoolean("errorSound", v).apply()

    var vibration: Boolean
        get() = prefs.getBoolean("vibration", true)
        set(v) = prefs.edit().putBoolean("vibration", v).apply()

    /** Lembrete diário das revisões. */
    var reminderOn: Boolean
        get() = prefs.getBoolean("reminderOn", true)
        set(v) = prefs.edit().putBoolean("reminderOn", v).apply()

    var reminderHour: Int
        get() = prefs.getInt("reminderHour", 19)
        set(v) = prefs.edit().putInt("reminderHour", v).apply()

    var reminderInviteDismissed: Boolean
        get() = prefs.getBoolean("reminderInviteDismissed", false)
        set(v) = prefs.edit().putBoolean("reminderInviteDismissed", v).apply()
}
