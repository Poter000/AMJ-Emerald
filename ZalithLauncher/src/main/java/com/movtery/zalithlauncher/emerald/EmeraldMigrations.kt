/*
 * Emerald Launcher, nieoficjalna modyfikacja Zalith Launcher 2 (GPL-3.0)
 */
package com.movtery.zalithlauncher.emerald

import android.app.ActivityManager
import android.content.Context
import androidx.core.content.edit
import com.movtery.zalithlauncher.game.renderer.renderers.GL4ESRenderer
import com.movtery.zalithlauncher.game.renderer.renderers.MobileGluesRenderer
import com.movtery.zalithlauncher.game.renderer.renderers.NGGL4ESRenderer
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.utils.logging.Logger
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.ZipInputStream

private const val TAG = "EmeraldMigrations"
private const val PREFS = "emerald"

/** Mody usunięte z paczki, które trzeba też usunąć z już zainstalowanej gry. */
private val REMOVED_MOD_PREFIXES = listOf(
    // grupuje rysowanie HUD; na części mobilnych sterowników znikał pasek, ręka i ekwipunek
    "immediatelyfast",
    // obrys zaklętych przedmiotów; usunięty z paczki w 0.4.1
    "custom-glow-enchantment-outline",
    // animacje uderzenia; usunięty z paczki w 0.4.2
    "punchy"
)

/**
 * WalksyLib (wymagana przez Shield Statuses i Crosshair Addons) rysuje własny interfejs
 * i na Krypton Wrapper/GL4ES wywraca grę (natywny błąd w libng_gl4es przy GuiRenderer).
 */
private val GL4ES_UNSAFE_MOD_PREFIXES = listOf("walksylib", "shieldstatus", "crosshairaddons")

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

    /**
     * Paczka instaluje się tylko raz, więc mody dodane do niej w nowszych wersjach launchera
     * dopobieramy przed startem gry. Każdy plik z paczki jest sprawdzany tylko raz: mod, który
     * gracz sam usunie, nie wróci. Bez internetu gra startuje bez nowych modów, próba będzie ponowiona.
     */
    fun syncPackMods(context: Context, version: Version) {
        if (version.getVersionName() != EmeraldDefaultPack.VERSION_NAME) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val handled = prefs.getStringSet("pack_mods_handled", emptySet())!!.toMutableSet()

        val index = runCatching { readPackIndex(context) }.getOrElse {
            Logger.warning(TAG, "Cannot read bundled pack index", it)
            return
        }
        val files = index.getJSONArray("files")
        val modsDir = File(version.getGameDir(), "mods").apply { mkdirs() }

        for (i in 0 until files.length()) {
            val entry = files.getJSONObject(i)
            val path = entry.getString("path")
            if (!path.startsWith("mods/") || path in handled) continue
            val target = File(version.getGameDir(), path)
            val present = target.exists() || File(target.path + ".disabled").exists()
            if (!present) {
                val ok = runCatching {
                    download(
                        url = entry.getJSONArray("downloads").getString(0),
                        sha1 = entry.getJSONObject("hashes").getString("sha1"),
                        target = target
                    )
                }.onFailure { Logger.warning(TAG, "Pack mod download failed: $path", it) }.isSuccess
                if (!ok) continue
                Logger.info(TAG, "Added mod from the Emerald pack: $path")
            }
            handled += path
        }
        prefs.edit { putStringSet("pack_mods_handled", handled) }
        Logger.info(TAG, "Pack mods in ${modsDir.path}: ${modsDir.list()?.size ?: 0} files")
    }

    /**
     * Paczka 0.1.0/0.2.0 miała zmianę widoku pod klawiszem ` (z ustawień PC), a przycisk „Widok”
     * wysyła F5, więc nic nie robił. Poprawiane raz; późniejsza zmiana gracza zostaje.
     */
    fun fixPerspectiveKey(context: Context, version: Version) {
        if (version.getVersionName() != EmeraldDefaultPack.VERSION_NAME) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean("perspective_key_fixed_v1", false)) return
        val options = File(version.getGameDir(), "options.txt")
        if (options.exists()) {
            val old = "key_key.togglePerspective:key.keyboard.grave.accent"
            val text = options.readText()
            if (old in text) {
                options.writeText(text.replace(old, "key_key.togglePerspective:key.keyboard.f5"))
                Logger.info(TAG, "Perspective key moved from ` to F5")
            }
        }
        prefs.edit { putBoolean("perspective_key_fixed_v1", true) }
    }

    /**
     * Na rendererach z rodziny gl4es wyłącza mody z [GL4ES_UNSAFE_MOD_PREFIXES], a po zmianie
     * renderera włącza je z powrotem. Rusza tylko pliki, które sam wyłączył.
     */
    fun toggleRendererSensitiveMods(context: Context, version: Version) {
        if (version.getVersionName() != EmeraldDefaultPack.VERSION_NAME) return
        val rendererId = version.getRenderer()
        val unsafe = rendererId.isEmpty() ||
                rendererId == NGGL4ESRenderer.getUniqueIdentifier() ||
                rendererId == GL4ESRenderer.getUniqueIdentifier()
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val autoDisabled = prefs.getStringSet("auto_disabled_mods", emptySet())!!.toMutableSet()
        val mods = File(version.getGameDir(), "mods")

        if (unsafe) {
            mods.listFiles()?.forEach { file ->
                val name = file.name.lowercase()
                if (name.endsWith(".jar") && GL4ES_UNSAFE_MOD_PREFIXES.any { name.startsWith(it) }) {
                    if (file.renameTo(File(file.path + ".disabled"))) {
                        autoDisabled += file.name
                        Logger.info(TAG, "Disabled ${file.name}: not supported on renderer $rendererId")
                    }
                }
            }
        } else {
            autoDisabled.toList().forEach { jar ->
                val disabled = File(mods, "$jar.disabled")
                if (!disabled.exists() || disabled.renameTo(File(mods, jar))) {
                    autoDisabled -= jar
                    if (File(mods, jar).exists()) Logger.info(TAG, "Re-enabled $jar")
                }
            }
        }
        prefs.edit { putStringSet("auto_disabled_mods", autoDisabled) }
    }

    private fun readPackIndex(context: Context): JSONObject {
        context.assets.open(EmeraldDefaultPack.ASSET).use { raw ->
            ZipInputStream(raw).use { zip ->
                while (true) {
                    val e = zip.nextEntry ?: break
                    if (e.name == "modrinth.index.json") {
                        return JSONObject(zip.readBytes().toString(Charsets.UTF_8))
                    }
                }
            }
        }
        error("modrinth.index.json not found")
    }

    private fun download(url: String, sha1: String, target: File) {
        val part = File(target.path + ".part")
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
        }
        val digest = MessageDigest.getInstance("SHA-1")
        conn.inputStream.use { input ->
            part.outputStream().use { out ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    digest.update(buf, 0, n)
                    out.write(buf, 0, n)
                }
            }
        }
        val got = digest.digest().joinToString("") { "%02x".format(it) }
        if (!got.equals(sha1, ignoreCase = true)) {
            part.delete()
            error("SHA-1 mismatch for ${target.name}")
        }
        if (!part.renameTo(target)) error("Cannot move ${part.name}")
    }
}
