/*
 * Emerald Launcher, nieoficjalna modyfikacja Zalith Launcher 2 (GPL-3.0)
 */
package com.movtery.zalithlauncher.emerald

import android.app.ActivityManager
import android.content.Context
import androidx.core.content.edit
import com.movtery.zalithlauncher.game.renderer.renderers.MobileGluesRenderer
import com.movtery.zalithlauncher.game.renderer.renderers.NGGL4ESRenderer
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.utils.logging.Logger
import java.io.File

private const val TAG = "EmeraldMigrations"
private const val PREFS = "emerald"

/** Mody usunięte z paczki, które trzeba też usunąć z już zainstalowanej gry. */
private val REMOVED_MOD_PREFIXES = listOf(
    // grupuje rysowanie HUD; na części mobilnych sterowników znikał pasek, ręka i ekwipunek
    "immediatelyfast"
)

object EmeraldMigrations {

    /**
     * Domyślny renderer: MobileGlues (pełniejsze OpenGL dla 1.21.6+, gdzie zmieniło się rysowanie interfejsu).
     * Krypton Wrapper zostaje tylko na telefonach bez OpenGL ES 3.2, których MobileGlues nie obsłuży.
     * Nie rusza renderera, który użytkownik wybrał sam (inny niż pusty / Krypton z poprzednich wersji).
     */
    fun applyRendererDefault(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean("renderer_default_v1", false)) return

        val current = RendererSettings.renderer.getValue()
        if (current.isEmpty() || current == NGGL4ESRenderer.getUniqueIdentifier()) {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val gles = am.deviceConfigurationInfo.reqGlEsVersion
            if (gles >= 0x30002) {
                RendererSettings.renderer.save(MobileGluesRenderer.getUniqueIdentifier())
                Logger.info(TAG, "Default renderer set to MobileGlues (GLES 0x${Integer.toHexString(gles)})")
            } else {
                Logger.info(TAG, "GLES 0x${Integer.toHexString(gles)} < 3.2, keeping Krypton Wrapper")
            }
        }
        prefs.edit { putBoolean("renderer_default_v1", true) }
    }

    /**
     * Przed startem wersji Emerald usuwa z jej folderu modów pliki modów wyciętych z paczki.
     */
    fun cleanRemovedMods(version: Version) {
        if (version.getVersionName() != EmeraldDefaultPack.VERSION_NAME) return
        val mods = File(version.getGameDir(), "mods")
        mods.listFiles()?.forEach { file ->
            val name = file.name.lowercase()
            if (REMOVED_MOD_PREFIXES.any { name.startsWith(it) } && name.contains(".jar")) {
                if (file.delete()) Logger.info(TAG, "Removed mod dropped from the Emerald pack: ${file.name}")
            }
        }
    }
}
