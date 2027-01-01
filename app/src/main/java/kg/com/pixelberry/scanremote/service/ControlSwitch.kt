// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.service

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import android.util.Log
import kg.com.pixelberry.scanremote.service.ScanRemoteAccessibilityService.ControlState

/**
 * Some boxes hide the accessibility page or forget the switch after a restart. The owner can allow
 * ScanRemote to set its own switch, once, from a computer:
 *
 *     adb shell pm grant kg.com.pixelberry.scanremote android.permission.WRITE_SECURE_SETTINGS
 *
 * Without that command Android refuses, and nothing here has any effect.
 */
object ControlSwitch {

    fun allowed(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    fun turnOnIfAllowed(context: Context) {
        if (!allowed(context) || ScanRemoteAccessibilityService.state(context) == ControlState.ON) return
        try {
            val me = ComponentName(context, ScanRemoteAccessibilityService::class.java)
            val resolver = context.contentResolver
            val current = Settings.Secure.getString(resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            // Other services stay as they are. Writing the list without ours first restarts a stuck one.
            val others = others(current, me.flattenToString(), me.flattenToShortString())
            if (others.size != split(current).size) {
                Settings.Secure.putString(resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, others.joinToString(":"))
                Thread.sleep(500)
            }
            Settings.Secure.putString(
                resolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                (others + me.flattenToString()).joinToString(":")
            )
            Settings.Secure.putInt(resolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
        } catch (e: Exception) {
            Log.e("ControlSwitch", "Cannot turn control on", e)
        }
    }

    private fun split(list: String?): List<String> = list.orEmpty().split(':').filter { it.isNotBlank() }

    internal fun others(list: String?, vararg mine: String): List<String> = split(list).filter { it !in mine }
}
