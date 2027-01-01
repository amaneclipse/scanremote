// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kg.com.pixelberry.scanremote.data.SettingsManager
import kg.com.pixelberry.scanremote.data.StartupMode
import kg.com.pixelberry.scanremote.service.Autostart
import kg.com.pixelberry.scanremote.service.RemoteService
import kg.com.pixelberry.scanremote.ui.MainActivity

class BootAndScreenReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        Log.i(TAG, "Received broadcast action: $action")

        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == "android.intent.action.QUICKBOOT_POWERON" ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            if (action != Intent.ACTION_MY_PACKAGE_REPLACED) Autostart.onAutomaticStart(context)
            // The service itself shows the card with the code when the network is ready.
            RemoteService.startService(context)

            if (SettingsManager(context).getStartupMode() == StartupMode.FULL_SCREEN) {
                runCatching {
                    context.startActivity(
                        Intent(context, MainActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    )
                }
            }
        }
    }

    companion object {
        private const val TAG = "BootAndScreenReceiver"
    }
}
