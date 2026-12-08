/*
 * Emerald Launcher, nieoficjalna modyfikacja Zalith Launcher 2 (GPL-3.0)
 */
package com.movtery.zalithlauncher.emerald

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movtery.zalithlauncher.BuildConfig
import com.movtery.zalithlauncher.ui.components.SimpleAlertDialog
import com.movtery.zalithlauncher.utils.logging.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private const val TAG = "EmeraldUpdater"
private const val DOWNLOAD_ATTEMPTS = 4
private const val LATEST_RELEASE_API = "https://api.github.com/repos/Poter000/AMJ-Emerald/releases/latest"

data class EmeraldRelease(
    val version: String,
    val notes: String,
    val apkUrl: String,
    val apkName: String,
    val apkSize: Long
)

sealed interface EmeraldUpdateState {
    data object Idle : EmeraldUpdateState
    /** Sieć komórkowa: pytamy przed pobraniem kilkuset MB */
    data class Available(val release: EmeraldRelease) : EmeraldUpdateState
    data class Downloading(val release: EmeraldRelease, val progress: Float?, val visible: Boolean) : EmeraldUpdateState
    data class Ready(val release: EmeraldRelease, val apk: File) : EmeraldUpdateState
    data class Failed(val release: EmeraldRelease, val message: String) : EmeraldUpdateState
}

/**
 * Aktualizacje z GitHub Releases. Przy starcie sprawdza najnowsze wydanie; na Wi-Fi od razu pobiera
 * APK w tle, a gotowe podaje do instalatora Androida (bez roota instalacja zawsze wymaga jednego stuknięcia).
 */
class EmeraldUpdaterViewModel : ViewModel() {
    var state by mutableStateOf<EmeraldUpdateState>(EmeraldUpdateState.Idle)
        private set

    private var job: Job? = null

    fun checkOnAppStart(context: Context) {
        //wersje testowe mają inny pakiet i podpis, nie da się ich zaktualizować wydaniem
        if (BuildConfig.DEBUG || job != null) return
        val appContext = context.applicationContext
        job = viewModelScope.launch {
            val release = runCatching { fetchLatest() }.getOrElse { e ->
                if (e is CancellationException) throw e
                Logger.warning(TAG, "Update check failed", e)
                null
            } ?: return@launch

            if (!isNewer(release.version, BuildConfig.VERSION_NAME)) {
                Logger.info(TAG, "Up to date (${BuildConfig.VERSION_NAME}, latest ${release.version})")
                return@launch
            }
            Logger.info(TAG, "Update available: ${BuildConfig.VERSION_NAME} -> ${release.version}")

            val cached = apkFile(appContext, release)
            if (cached.exists() && cached.length() == release.apkSize) {
                state = EmeraldUpdateState.Ready(release, cached)
            } else if (isMetered(appContext)) {
                state = EmeraldUpdateState.Available(release)
            } else {
                download(appContext, release, visible = false)
            }
        }
    }

    fun startDownload(context: Context, release: EmeraldRelease) {
        viewModelScope.launch { download(context.applicationContext, release, visible = true) }
    }

    fun dismiss() {
        state = when (val s = state) {
            //pobieranie w tle trwa dalej, tylko chowamy okno
            is EmeraldUpdateState.Downloading -> s.copy(visible = false)
            else -> EmeraldUpdateState.Idle
        }
    }

    fun install(context: Context, apk: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            //Android wymaga jednorazowej zgody na instalowanie aplikacji z Emerald
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", apk)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    private suspend fun download(context: Context, release: EmeraldRelease, visible: Boolean) {
        val target = apkFile(context, release)
        val part = File(target.path + ".part")
        state = EmeraldUpdateState.Downloading(release, null, visible)
        var lastError: Exception? = null
        //kilka prób; każda wznawia od miejsca przerwania (Range), więc zerwane połączenie nie zaczyna od zera
        for (attempt in 1..DOWNLOAD_ATTEMPTS) {
            try {
                withContext(Dispatchers.IO) {
                    //stare paczki innych wersji; częściowy plik tej wersji zostaje do wznowienia
                    target.parentFile?.mkdirs()
                    target.parentFile?.listFiles()?.forEach { if (it != part) it.delete() }
                    downloadOnce(release, part)
                    if (release.apkSize > 0 && part.length() != release.apkSize) {
                        error("niepełny plik (${part.length()} z ${release.apkSize} B)")
                    }
                    if (!part.renameTo(target)) error("nie można zapisać pliku aktualizacji")
                }
                state = EmeraldUpdateState.Ready(release, target)
                return
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                lastError = e
                Logger.warning(TAG, "Update download attempt $attempt failed", e)
                if (attempt < DOWNLOAD_ATTEMPTS) delay(attempt * 5_000L)
            }
        }
        val cur = state
        val shown = cur is EmeraldUpdateState.Downloading && cur.visible
        state = if (shown) {
            EmeraldUpdateState.Failed(release, friendlyError(lastError))
        } else {
            //pobieranie w tle: bez okna błędu, kolejna próba (od miejsca przerwania) przy następnym starcie
            EmeraldUpdateState.Idle
        }
    }

    private fun CoroutineScope.downloadOnce(release: EmeraldRelease, part: File) {
        val have = if (part.exists()) part.length() else 0L
        if (release.apkSize > 0 && have == release.apkSize) return
        if (release.apkSize in 1 until have) part.delete()
        val from = if (part.exists()) part.length() else 0L
        val conn = (URL(release.apkUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 60_000
            instanceFollowRedirects = true
            if (from > 0) setRequestProperty("Range", "bytes=$from-")
        }
        try {
            val code = conn.responseCode
            val append = when (code) {
                HttpURLConnection.HTTP_PARTIAL -> true
                HttpURLConnection.HTTP_OK -> false
                else -> error("HTTP $code")
            }
            conn.inputStream.use { input ->
                java.io.FileOutputStream(part, append).use { output ->
                    val buf = ByteArray(64 * 1024)
                    var done = if (append) from else 0L
                    var lastShown = -1
                    while (true) {
                        ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        output.write(buf, 0, n)
                        done += n
                        val pct = if (release.apkSize > 0) (done * 100 / release.apkSize).toInt() else -1
                        if (pct != lastShown) {
                            lastShown = pct
                            val cur = state
                            val show = cur is EmeraldUpdateState.Downloading && cur.visible
                            state = EmeraldUpdateState.Downloading(release, if (pct >= 0) pct / 100f else null, show)
                        }
                    }
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun friendlyError(e: Exception?): String = when (e) {
        is java.net.UnknownHostException -> "Brak połączenia z internetem."
        is java.net.SocketTimeoutException, is java.net.SocketException, is java.io.EOFException ->
            "Połączenie zostało przerwane. Pobrana część zostaje, kolejna próba dokończy pobieranie."
        null -> "Nieznany błąd."
        else -> e.message ?: e.javaClass.simpleName
    }

    private suspend fun fetchLatest(): EmeraldRelease? = withContext(Dispatchers.IO) {
        val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/vnd.github+json")
        }
        if (conn.responseCode != 200) {
            Logger.warning(TAG, "GitHub API returned ${conn.responseCode}")
            return@withContext null
        }
        val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        val assets = json.getJSONArray("assets")
        val apks = (0 until assets.length()).map { assets.getJSONObject(it) }
            .filter { it.getString("name").endsWith(".apk") }
        //plik dla architektury telefonu, a jeśli go nie ma, wersja uniwersalna
        val asset = Build.SUPPORTED_ABIS.firstNotNullOfOrNull { abi ->
            apks.firstOrNull { it.getString("name").contains("-$abi.apk") }
        } ?: apks.firstOrNull { name -> Build.SUPPORTED_ABIS.none { name.getString("name").contains(it) } }
        ?: return@withContext null
        EmeraldRelease(
            version = json.getString("tag_name").removePrefix("v"),
            notes = json.optString("body", ""),
            apkUrl = asset.getString("browser_download_url"),
            apkName = asset.getString("name"),
            apkSize = asset.optLong("size", -1)
        )
    }

    private fun apkFile(context: Context, release: EmeraldRelease) =
        File(File(context.cacheDir, "emerald-update"), release.apkName)

    private fun isMetered(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        return cm.isActiveNetworkMetered
    }
}

/** "0.2.0" > "0.1.9"; przyrostki typu "-debug" są pomijane */
internal fun isNewer(remote: String, local: String): Boolean {
    fun parts(v: String) = v.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
    val r = parts(remote)
    val l = parts(local)
    for (i in 0 until maxOf(r.size, l.size)) {
        val a = r.getOrElse(i) { 0 }
        val b = l.getOrElse(i) { 0 }
        if (a != b) return a > b
    }
    return false
}

private fun mb(bytes: Long) = "%.0f MB".format(bytes / 1024f / 1024f)

@Composable
fun EmeraldUpdateDialogs(viewModel: EmeraldUpdaterViewModel, context: Context) {
    when (val s = viewModel.state) {
        is EmeraldUpdateState.Idle -> {}
        is EmeraldUpdateState.Available -> SimpleAlertDialog(
            title = "Nowa wersja Emerald ${s.release.version}",
            text = { ReleaseNotes("Pobieranie: ${mb(s.release.apkSize)}. Jesteś na danych komórkowych.", s.release.notes) },
            confirmText = "Pobierz",
            dismissText = "Później",
            onConfirm = { viewModel.startDownload(context, s.release) },
            onCancel = { viewModel.dismiss() },
            onDismissRequest = { viewModel.dismiss() }
        )
        is EmeraldUpdateState.Downloading -> if (s.visible) SimpleAlertDialog(
            title = "Pobieranie Emerald ${s.release.version}",
            text = {
                Column {
                    if (s.progress != null) {
                        LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Text("${(s.progress * 100).toInt()}% z ${mb(s.release.apkSize)}")
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmText = "Ukryj",
            onDismiss = { viewModel.dismiss() }
        )
        is EmeraldUpdateState.Ready -> SimpleAlertDialog(
            title = "Aktualizacja Emerald ${s.release.version} jest gotowa",
            text = { ReleaseNotes("Gra i światy zostają, wymieniany jest tylko launcher.", s.release.notes) },
            confirmText = "Zainstaluj",
            dismissText = "Później",
            onConfirm = { viewModel.install(context, s.apk) },
            onCancel = { viewModel.dismiss() },
            onDismissRequest = { viewModel.dismiss() }
        )
        is EmeraldUpdateState.Failed -> SimpleAlertDialog(
            title = "Nie udało się pobrać aktualizacji",
            text = s.message,
            confirmText = "Spróbuj ponownie",
            dismissText = "Później",
            onConfirm = { viewModel.startDownload(context, s.release) },
            onDismiss = { viewModel.dismiss() }
        )
    }
}

@Composable
private fun ReleaseNotes(header: String, notes: String) {
    Column(
        modifier = Modifier
            .heightIn(max = 260.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(header, style = MaterialTheme.typography.bodyMedium)
        if (notes.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(notes.trim(), style = MaterialTheme.typography.bodySmall)
        }
    }
}
