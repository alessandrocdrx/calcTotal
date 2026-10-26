package io.github.alessandrocdrx.calctotal

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** O que a política de privacidade e a ficha da Play Store prometem precisa continuar verdade. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ManifestTest {
    private val ctx = ApplicationProvider.getApplicationContext<Context>()

    @Test fun so_pede_as_permissoes_declaradas_na_politica() {
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, PackageManager.GET_PERMISSIONS)
        val perms = info.requestedPermissions.orEmpty().toSet()
        assertFalse("o app não pode acessar a internet", "android.permission.INTERNET" in perms)
        assertEquals(
            setOf(
                "android.permission.RECORD_AUDIO", "android.permission.VIBRATE",
                "android.permission.POST_NOTIFICATIONS", "android.permission.RECEIVE_BOOT_COMPLETED",
            ),
            perms.filter { it.startsWith("android.permission.") }.toSet(),
        )
    }

    @Test fun alvo_exigido_pela_play_store() {
        // desde 31/08/2026 a Play Store só aceita app novo ou atualização com alvo Android 16 (API 36)
        assertTrue(ctx.applicationInfo.targetSdkVersion >= 36)
    }

    @Test fun identificador_da_play_store() {
        assertEquals("io.github.alessandrocdrx.calctotal", ctx.packageName)
    }

    @Test fun backup_leva_o_progresso() {
        val app = ctx.packageManager.getApplicationInfo(ctx.packageName, 0)
        assertTrue(app.flags and android.content.pm.ApplicationInfo.FLAG_ALLOW_BACKUP != 0)
    }
}
