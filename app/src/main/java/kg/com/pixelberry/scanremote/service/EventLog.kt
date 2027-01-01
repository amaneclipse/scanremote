// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.service

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * A short diary kept only on the device: starts, lost connections, slow answers. Shown in
 * "Device check", because many boxes have the system log switched off.
 */
object EventLog {
    private const val KEEP = 60

    private fun file(context: Context) = File(context.filesDir, "events.txt")

    @Synchronized
    fun add(context: Context, text: String) {
        Log.i("EventLog", text)
        try {
            val time = SimpleDateFormat("dd.MM HH:mm:ss", Locale.US).format(Date())
            file(context).writeText((last(context, KEEP - 1) + "$time  $text").joinToString("\n"))
        } catch (e: Exception) {
            Log.w("EventLog", "Cannot write the diary", e)
        }
    }

    @Synchronized
    fun last(context: Context, count: Int): List<String> = try {
        file(context).readLines().filter { it.isNotBlank() }.takeLast(count)
    } catch (e: Exception) {
        emptyList()
    }

    /** Says why the previous process ended, if the system knows. */
    fun addStart(context: Context) {
        val reason = if (Build.VERSION.SDK_INT >= 30) {
            runCatching {
                val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                manager.getHistoricalProcessExitReasons(context.packageName, 0, 1).firstOrNull()?.let {
                    "; before: reason ${it.reason}, importance ${it.importance}, ${it.description ?: "-"}"
                }
            }.getOrNull().orEmpty()
        } else ""
        add(context, "started$reason")
    }
}
