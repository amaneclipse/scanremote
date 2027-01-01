// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.os.Binder
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import kg.com.pixelberry.scanremote.R
import kg.com.pixelberry.scanremote.data.SettingsManager
import kg.com.pixelberry.scanremote.data.StartupMode
import kg.com.pixelberry.scanremote.engine.EngineRouter
import kg.com.pixelberry.scanremote.pairing.PairingManager
import kg.com.pixelberry.scanremote.server.NetworkUtils
import kg.com.pixelberry.scanremote.server.RemoteWebServer
import kg.com.pixelberry.scanremote.ui.MainActivity
import kg.com.pixelberry.scanremote.ui.overlay.OverlayCardWindow
import kg.com.pixelberry.scanremote.update.Updater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class RemoteService : Service() {

    private val binder = LocalBinder()
    private val serverStart = Mutex()
    private var cardJob: Job? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)

    lateinit var pairingManager: PairingManager
        private set
    lateinit var engineRouter: EngineRouter
        private set
    lateinit var webServer: RemoteWebServer
        private set

    private val _serverUrlFlow = MutableStateFlow<String?>(null)
    val serverUrlFlow: StateFlow<String?> get() = _serverUrlFlow

    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var dynamicScreenReceiver: BroadcastReceiver? = null

    inner class LocalBinder : Binder() {
        fun getService(): RemoteService = this@RemoteService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "RemoteService onCreate")
        EventLog.addStart(applicationContext)
        // Without this some boxes let Wi-Fi doze and answer the phone late.
        wifiLock = runCatching {
            val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION")
            wifi.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "ScanRemote:link").apply {
                setReferenceCounted(false)
                acquire()
            }
        }.getOrNull()

        pairingManager = PairingManager(applicationContext)
        engineRouter = EngineRouter(applicationContext)
        webServer = RemoteWebServer(applicationContext, engineRouter, pairingManager)
        pairingManager.onPaired = { serviceScope.launch { updateServerUrl() } }
        // Publish only after all fields above are ready.
        instance = this
        _serviceFlow.value = this

        createNotificationChannel()
        startAsForeground()

        serviceScope.launch {
            if (ensureServer()) {
                updateServerUrl()
            }
        }
        showCodeCard()

        serviceScope.launch(Dispatchers.IO) {
            while (isActive) {
                // Give the system time to start the service by itself before helping.
                delay(8_000L)
                ControlSwitch.turnOnIfAllowed(applicationContext)
                delay(30_000L)
            }
        }

        serviceScope.launch {
            while (isActive) {
                delay(5_000L)
                ensureServer()
                updateServerUrl()
            }
        }

        serviceScope.launch {
            // Lets a connected phone offer the update even when nobody opens the app on the TV.
            delay(60_000L)
            while (isActive) {
                Updater.check(applicationContext)
                delay(6 * 60 * 60_000L)
            }
        }

        registerNetworkCallback()
        registerDynamicScreenReceiver()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAsForeground()
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterNetworkCallback()
        unregisterDynamicScreenReceiver()
        runCatching { wifiLock?.release() }
        serviceJob.cancel()
        // Outside the cancelled scope, or the old server would keep the port and phones would lose the TV.
        val server = webServer
        Thread { runBlocking { server.stop() } }.start()
        if (instance == this) {
            instance = null
            _serviceFlow.value = null
        }
        Log.i(TAG, "RemoteService onDestroy")
    }

    /** Right after power-on the first attempt can fail, so the service keeps trying. */
    private suspend fun ensureServer(): Boolean = serverStart.withLock {
        webServer.isRunning || webServer.start()
    }

    /**
     * A small card with the code after power-on or waking up, never the whole app. Wi-Fi and the
     * accessibility service appear some seconds after the start, so wait for them.
     */
    private fun showCodeCard() {
        if (SettingsManager(applicationContext).getStartupMode() != StartupMode.CARD) return
        cardJob?.cancel()
        cardJob = serviceScope.launch {
            repeat(180) {
                if (MainActivity.onScreen) return@launch
                updateServerUrl()
                val url = _serverUrlFlow.value
                val canDraw = ScanRemoteAccessibilityService.instance != null || Settings.canDrawOverlays(applicationContext)
                if (url != null && canDraw) {
                    OverlayCardWindow.showCard(applicationContext, url, pairingManager.currentPinCode)
                    return@launch
                }
                delay(1_000L)
            }
        }
    }

    fun updateServerUrl() {
        val ip = NetworkUtils.getLocalIpAddress(applicationContext)
        val port = webServer.boundPort
        val key = pairingManager.getActiveOneTimeKey()
        val url = if (ip != null) "http://$ip:$port/#p=$key" else null
        if (url != null && url == _serverUrlFlow.value) return
        _serverUrlFlow.value = url
        updateNotification(url)
    }

    private fun startAsForeground() {
        val notification = buildNotification(_serverUrlFlow.value)
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start foreground service safely", e)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "ScanRemote Server",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "ScanRemote background web remote server"
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(url: String?): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(if (url != null) R.string.service_running else R.string.service_no_network))
            .setContentText(url?.substringBefore("/#")?.removePrefix("http://"))
            .setContentIntent(open)
            .setSmallIcon(R.drawable.ic_stat_remote)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun updateNotification(url: String?) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(url))
    }

    private fun registerNetworkCallback() {
        try {
            connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            networkCallback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    serviceScope.launch { updateServerUrl() }
                }

                override fun onLost(network: Network) {
                    serviceScope.launch { updateServerUrl() }
                }
            }
            connectivityManager?.registerDefaultNetworkCallback(networkCallback!!)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register network callback", e)
        }
    }

    private fun unregisterNetworkCallback() {
        try {
            networkCallback?.let { connectivityManager?.unregisterNetworkCallback(it) }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to unregister network callback", e)
        }
    }

    private fun registerDynamicScreenReceiver() {
        try {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
            }
            dynamicScreenReceiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    if (intent.action == Intent.ACTION_SCREEN_ON) {
                        showCodeCard()
                    }
                }
            }
            registerReceiver(dynamicScreenReceiver, filter)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register dynamic screen receiver", e)
        }
    }

    private fun unregisterDynamicScreenReceiver() {
        try {
            dynamicScreenReceiver?.let { unregisterReceiver(it) }
            dynamicScreenReceiver = null
        } catch (e: Exception) {
            Log.e(TAG, "Failed to unregister dynamic screen receiver", e)
        }
    }

    companion object {
        private const val TAG = "RemoteService"
        private const val CHANNEL_ID = "scanremote_server_channel"
        private const val NOTIFICATION_ID = 8765

        @Volatile
        var instance: RemoteService? = null
            private set

        private val _serviceFlow = MutableStateFlow<RemoteService?>(null)
        val serviceFlow: StateFlow<RemoteService?> get() = _serviceFlow

        fun startService(context: Context) {
            val intent = Intent(context, RemoteService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                Log.e(TAG, "The system refused to start the remote", e)
            }
        }
    }
}
