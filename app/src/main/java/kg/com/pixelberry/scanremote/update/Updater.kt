// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.util.Log
import androidx.core.content.pm.PackageInfoCompat
import kg.com.pixelberry.scanremote.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

/** update.json, published next to the APK in every release. */
@Serializable
data class UpdateInfo(
    val versionCode: Long,
    val versionName: String,
    val sha256: String,
    val size: Long,
    val notes: Map<String, String> = emptyMap()
) {
    fun notesFor(language: String): String = notes[language] ?: notes["en"].orEmpty()
}

/**
 * Finds a newer release and installs it. Android itself accepts an update only if it is signed
 * with the same key as the installed app, so a foreign APK cannot get in this way.
 */
object Updater {

    enum class Step { NONE, AVAILABLE, DOWNLOADING, INSTALLING, FAILED, WRONG_KEY }

    data class State(
        val step: Step = Step.NONE,
        val info: UpdateInfo? = null,
        val percent: Int = 0,
        /** "Later" hides the offer until the app is opened again. */
        val hidden: Boolean = false
    )

    private const val TAG = "Updater"
    private const val PREFS = "scanremote_update"
    private const val KEY_SKIPPED = "skipped_version"
    private const val CHECK_PAUSE_MS = 5 * 60_000L
    private const val MAX_APK_BYTES = 150L * 1024 * 1024

    private val json = Json { ignoreUnknownKeys = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val busy = Mutex()
    private var checkedAt = 0L

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> get() = _state

    fun parse(text: String): UpdateInfo = json.decodeFromString(text)

    fun currentVersionName(context: Context): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()

    private fun currentVersionCode(context: Context): Long =
        PackageInfoCompat.getLongVersionCode(context.packageManager.getPackageInfo(context.packageName, 0))

    /** The app was opened: show an offer that was put off, and look for a fresh one. */
    fun onAppOpened(context: Context) {
        val now = _state.value
        if (now.step == Step.AVAILABLE) _state.value = now.copy(hidden = false)
        check(context)
    }

    fun check(context: Context) {
        val app = context.applicationContext
        scope.launch {
            val step = _state.value.step
            if (step != Step.NONE && step != Step.AVAILABLE) return@launch
            if (System.currentTimeMillis() - checkedAt < CHECK_PAUSE_MS || !busy.tryLock()) return@launch
            try {
                val info = open("${app.getString(R.string.update_base)}/update.json").run {
                    try {
                        parse(inputStream.readNBytesCompat(64 * 1024).decodeToString())
                    } finally {
                        disconnect()
                    }
                }
                checkedAt = System.currentTimeMillis()
                val skipped = prefs(app).getLong(KEY_SKIPPED, 0)
                if (info.versionCode > currentVersionCode(app) && info.versionCode != skipped) {
                    val hidden = _state.value.hidden && _state.value.info?.versionCode == info.versionCode
                    _state.value = State(Step.AVAILABLE, info, hidden = hidden)
                }
            } catch (e: Exception) {
                // No internet is normal for a remote: try again next time.
                Log.i(TAG, "No update information: $e")
            } finally {
                busy.unlock()
            }
        }
    }

    fun later() {
        val now = _state.value
        _state.value = if (now.info == null) State() else State(Step.AVAILABLE, now.info, hidden = true)
    }

    fun skip(context: Context) {
        _state.value.info?.let { prefs(context).edit().putLong(KEY_SKIPPED, it.versionCode).apply() }
        _state.value = State()
    }

    fun start(context: Context) {
        val app = context.applicationContext
        val info = _state.value.info ?: return
        scope.launch {
            if (!busy.tryLock()) return@launch
            val file = File(app.cacheDir, "update.apk")
            try {
                _state.value = State(Step.DOWNLOADING, info)
                download("${app.getString(R.string.update_base)}/ScanRemote.apk", file, info)
                _state.value = State(Step.INSTALLING, info, 100)
                install(app, file)
            } catch (e: Exception) {
                Log.e(TAG, "Update failed", e)
                _state.value = State(Step.FAILED, info)
            } finally {
                file.delete()
                busy.unlock()
            }
        }
    }

    private fun download(url: String, file: File, info: UpdateInfo) {
        require(info.size in 1..MAX_APK_BYTES) { "Unexpected size ${info.size}" }
        val digest = MessageDigest.getInstance("SHA-256")
        val connection = open(url)
        try {
            connection.inputStream.use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(128 * 1024)
                    var done = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        done += read
                        check(done <= info.size) { "The file is larger than announced" }
                        digest.update(buffer, 0, read)
                        output.write(buffer, 0, read)
                        val percent = (done * 100 / info.size).toInt()
                        if (percent != _state.value.percent) _state.value = State(Step.DOWNLOADING, info, percent)
                    }
                }
            }
        } finally {
            connection.disconnect()
        }
        val sum = digest.digest().joinToString("") { "%02x".format(it) }
        check(sum.equals(info.sha256, ignoreCase = true)) { "The file is damaged" }
    }

    private fun install(context: Context, file: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setAppPackageName(context.packageName)
        if (Build.VERSION.SDK_INT >= 31) {
            // Once ScanRemote has updated itself, Android 12+ may install the next one without a question.
            params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            session.openWrite("ScanRemote.apk", 0, file.length()).use { output ->
                file.inputStream().use { it.copyTo(output, 128 * 1024) }
                session.fsync(output)
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                    if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
            val result = PendingIntent.getBroadcast(context, id, Intent(context, UpdateReceiver::class.java), flags)
            session.commit(result.intentSender)
        }
    }

    internal fun onInstallResult(status: Int, message: String?) {
        Log.i(TAG, "Install result $status: $message")
        val info = _state.value.info
        when (status) {
            PackageInstaller.STATUS_SUCCESS -> _state.value = State()
            PackageInstaller.STATUS_FAILURE_ABORTED -> later()
            else -> {
                val otherKey = status == PackageInstaller.STATUS_FAILURE_CONFLICT ||
                        message.orEmpty().contains("UPDATE_INCOMPATIBLE")
                _state.value = State(if (otherKey) Step.WRONG_KEY else Step.FAILED, info)
            }
        }
    }

    private fun open(url: String): HttpURLConnection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 10_000
        readTimeout = 20_000
        useCaches = false
        check(responseCode == 200) { "HTTP $responseCode" }
    }

    private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray = use { input ->
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        while (out.size() < limit) {
            val read = input.read(buffer)
            if (read < 0) break
            out.write(buffer, 0, read)
        }
        out.toByteArray()
    }

    fun language(): String = Locale.getDefault().language

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
