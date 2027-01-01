// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.service

import android.content.Context
import android.provider.Settings

/**
 * Android cannot tell an app whether the device lets it start after power-on. So ScanRemote notes
 * each start and compares it with the system's own count of restarts.
 */
object Autostart {
    private const val PREFS = "scanremote_autostart"
    private const val KEY_SEEN = "seen_boot"
    private const val KEY_AUTOMATIC = "automatic_boot"
    private const val KEY_BLOCKED = "blocked"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun bootNumber(context: Context): Int =
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)

    /** The system started us by itself. */
    fun onAutomaticStart(context: Context) {
        val boot = bootNumber(context)
        prefs(context).edit().putInt(KEY_AUTOMATIC, boot).putInt(KEY_SEEN, boot).putBoolean(KEY_BLOCKED, false).apply()
    }

    /** A person opened the app. If the device was restarted since and nothing started us, autostart is blocked. */
    fun onOpenedByPerson(context: Context) {
        val boot = bootNumber(context)
        val seen = prefs(context).getInt(KEY_SEEN, 0)
        val automatic = prefs(context).getInt(KEY_AUTOMATIC, 0)
        val edit = prefs(context).edit().putInt(KEY_SEEN, boot)
        if (isBlocked(boot, seen, automatic)) edit.putBoolean(KEY_BLOCKED, true)
        edit.apply()
    }

    internal fun isBlocked(boot: Int, seen: Int, automatic: Int): Boolean =
        boot > 0 && seen in 1 until boot && automatic != boot

    fun blocked(context: Context): Boolean = prefs(context).getBoolean(KEY_BLOCKED, false)
}
