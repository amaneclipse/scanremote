// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kg.com.pixelberry.scanremote.data.SettingsManager
import kg.com.pixelberry.scanremote.data.StartupMode
import kg.com.pixelberry.scanremote.service.RemoteService
import kg.com.pixelberry.scanremote.ui.MainActivity
import kg.com.pixelberry.scanremote.ui.overlay.OverlayCardWindow

class BootAndScreenReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        Log.i(TAG, "Received broadcast action: $action")

        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == "android.intent.action.QUICKBOOT_POWERON" ||
            action == Intent.ACTION_SCREEN_ON ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            RemoteService.startService(context)

            val settingsManager = SettingsManager(context)
            val mode = settingsManager.getStartupMode()

            when (mode) {
                StartupMode.CARD -> {
                    val service = RemoteService.instance
                    val url = service?.serverUrlFlow?.value
                    val pin = service?.pairingManager?.currentPinCode
                    if (url != null) {
                        OverlayCardWindow.showCard(context, url, pin)
                    }
                }
                StartupMode.FULL_SCREEN -> {
                    val mainIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    context.startActivity(mainIntent)
                }
                StartupMode.DONT_SHOW -> {
                    // Do nothing, server runs silently
                }
            }
        }
    }

    companion object {
        private const val TAG = "BootAndScreenReceiver"
    }
}
