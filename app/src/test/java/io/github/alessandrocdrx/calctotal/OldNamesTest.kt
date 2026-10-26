package io.github.alessandrocdrx.calctotal

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alessandrocdrx.calctotal.data.DB_NAME
import io.github.alessandrocdrx.calctotal.data.OldNames
import io.github.alessandrocdrx.calctotal.data.PREFS_NAME
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Quem já tinha a versão de teste com o nome antigo não pode perder o histórico nem os ajustes. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class OldNamesTest {
    private val ctx = ApplicationProvider.getApplicationContext<Context>()

    @Test fun passa_banco_e_ajustes_para_os_nomes_novos() {
        ctx.deleteDatabase(DB_NAME)
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        val old = ctx.getDatabasePath("tabuada.db").apply { parentFile?.mkdirs(); writeText("historico") }
        ctx.getDatabasePath("tabuada.db-wal").writeText("ultimas")
        ctx.getSharedPreferences("tabuada", Context.MODE_PRIVATE).edit()
            .putInt("dailyGoal", 150).putString("mode", "CRESCENTE").putBoolean("sounds", false).commit()

        OldNames.migrate(ctx)

        assertFalse(old.exists())
        assertEquals("historico", ctx.getDatabasePath(DB_NAME).readText())
        assertEquals("ultimas", ctx.getDatabasePath("$DB_NAME-wal").readText())
        val p = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        assertEquals(150, p.getInt("dailyGoal", 0))
        assertEquals("CRESCENTE", p.getString("mode", null))
        assertFalse(p.getBoolean("sounds", true))
        assertTrue(ctx.getSharedPreferences("tabuada", Context.MODE_PRIVATE).all.isEmpty())
    }

    @Test fun nao_mexe_quando_ja_esta_no_nome_novo() {
        ctx.getDatabasePath(DB_NAME).apply { parentFile?.mkdirs(); writeText("novo") }
        ctx.getDatabasePath("tabuada.db").writeText("velho")
        OldNames.migrate(ctx)
        assertEquals("novo", ctx.getDatabasePath(DB_NAME).readText())
    }
}
