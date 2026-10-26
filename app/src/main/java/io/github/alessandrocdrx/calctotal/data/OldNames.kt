package io.github.alessandrocdrx.calctotal.data

import android.content.Context

/** Nome do banco do histórico e do arquivo de ajustes. */
const val DB_NAME = "calctotal.db"
const val PREFS_NAME = "calctotal"

/**
 * Até a versão de teste anterior, o banco e os ajustes tinham o nome antigo do app. Na primeira
 * abertura, passa tudo para os nomes novos, sem perder nada. Depois disso não faz mais nada.
 */
object OldNames {
    private const val OLD_DB = "tabuada.db"
    private const val OLD_PREFS = "tabuada"

    fun migrate(context: Context) {
        val oldDb = context.getDatabasePath(OLD_DB)
        val newDb = context.getDatabasePath(DB_NAME)
        if (oldDb.exists() && !newDb.exists()) {
            // o Room guarda as últimas gravações nos arquivos -wal/-shm ao lado do banco
            listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
                val f = context.getDatabasePath(OLD_DB + suffix)
                if (f.exists()) f.renameTo(context.getDatabasePath(DB_NAME + suffix))
            }
        }
        val old = context.getSharedPreferences(OLD_PREFS, Context.MODE_PRIVATE)
        val new = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (old.all.isNotEmpty() && new.all.isEmpty()) {
            val e = new.edit()
            old.all.forEach { (k, v) ->
                when (v) {
                    is Boolean -> e.putBoolean(k, v)
                    is Int -> e.putInt(k, v)
                    is Long -> e.putLong(k, v)
                    is Float -> e.putFloat(k, v)
                    is String -> e.putString(k, v)
                    is Set<*> -> e.putStringSet(k, v.filterIsInstance<String>().toSet())
                }
            }
            e.commit()
            old.edit().clear().commit()
            context.deleteSharedPreferences(OLD_PREFS)
        }
    }
}
