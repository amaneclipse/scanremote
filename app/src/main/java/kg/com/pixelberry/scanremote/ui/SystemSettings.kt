// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import kg.com.pixelberry.scanremote.R
import kg.com.pixelberry.scanremote.service.ScanRemoteAccessibilityService

/** TV boxes keep the accessibility page in different places, so try each and end at the main settings. */
fun openAccessibilitySettings(context: Context) {
    val service = ComponentName(context, ScanRemoteAccessibilityService::class.java).flattenToString()
    val direct = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        .putExtra(":settings:fragment_args_key", service)
    val pages = listOf(
        direct,
        Intent().setClassName("com.android.tv.settings", "com.android.tv.settings.system.AccessibilityActivity"),
        Intent().setClassName("com.android.tv.settings", "com.android.tv.settings.accessibility.AccessibilityActivity"),
        Intent().setClassName("com.android.settings", "com.android.settings.Settings\$AccessibilitySettingsActivity")
    )
    if (pages.any { start(context, it) }) return

    val opened = start(context, Intent(Settings.ACTION_SETTINGS)) ||
            start(context, Intent().setClassName("com.android.tv.settings", "com.android.tv.settings.MainSettings"))
    Toast.makeText(context, if (opened) R.string.control_manual else R.string.control_missing, Toast.LENGTH_LONG).show()
}

private fun start(context: Context, intent: Intent): Boolean {
    // Some TV systems answer with an empty "not supported" page from a stub package.
    val answer = intent.resolveActivity(context.packageManager)?.packageName
    if (answer != null && answer.contains("stub", ignoreCase = true)) return false
    return try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: Exception) {
        Log.w("SystemSettings", "Cannot open $intent", e)
        false
    }
}

/** Boxes have no common autostart page: try the usual ones, then the page of the app itself. */
fun openAutostartSettings(context: Context) {
    val pages = listOf(
        Intent().setClassName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
        Intent().setClassName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName)),
        Intent(Settings.ACTION_SETTINGS)
    )
    if (pages.none { start(context, it) }) {
        Toast.makeText(context, R.string.control_missing, Toast.LENGTH_LONG).show()
    }
}
