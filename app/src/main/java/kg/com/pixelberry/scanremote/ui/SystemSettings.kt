// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import kg.com.pixelberry.scanremote.R
import kg.com.pixelberry.scanremote.service.ScanRemoteAccessibilityService

/** TV boxes keep the accessibility page in different places, so try each and end at the main settings. */
fun openAccessibilitySettings(context: Context) {
    val service = ComponentName(context, ScanRemoteAccessibilityService::class.java).flattenToString()
    val highlight = Bundle().apply { putString(":settings:fragment_args_key", service) }
    val pages = listOf(
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .putExtra(":settings:fragment_args_key", service)
            .putExtra(":settings:show_fragment_args", highlight),
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
        Intent().setClassName("com.android.settings", "com.android.settings.Settings\$AccessibilitySettingsActivity"),
        Intent().setClassName("com.android.tv.settings", "com.android.tv.settings.system.AccessibilityActivity"),
        Intent().setClassName("com.android.tv.settings", "com.android.tv.settings.accessibility.AccessibilityActivity"),
        Intent(Settings.ACTION_SETTINGS),
        Intent().setClassName("com.android.settings", "com.android.settings.Settings"),
        Intent().setClassName("com.android.tv.settings", "com.android.tv.settings.MainSettings")
    )
    openFirstVisible(context, pages, firstGeneral = 5)
}

private val handler = Handler(Looper.getMainLooper())

/**
 * Some boxes accept the request and show nothing. So look whether ScanRemote really left the
 * screen, and if it did not, go on to the next page.
 */
private fun openFirstVisible(context: Context, pages: List<Intent>, firstGeneral: Int, index: Int = 0) {
    val wasOnScreen = MainActivity.inFront
    var i = index
    while (i < pages.size && !start(context, pages[i])) i++
    if (i >= pages.size) {
        Toast.makeText(context, R.string.control_not_opened, Toast.LENGTH_LONG).show()
        return
    }
    if (i >= firstGeneral) Toast.makeText(context, R.string.control_manual, Toast.LENGTH_LONG).show()
    if (!wasOnScreen) return
    handler.postDelayed({
        if (MainActivity.inFront) openFirstVisible(context, pages, firstGeneral, i + 1)
    }, 1800)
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
