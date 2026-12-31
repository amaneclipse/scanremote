// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.pairing

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.security.SecureRandom

@kotlinx.serialization.Serializable
data class PairedDevice(
    val id: String,
    val name: String,
    val tokenHash: String,
    val pairedAtTimestamp: Long,
    val lastSeenTimestamp: Long
)

class PairingManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    private var currentOneTimeKey: String = ""
    @Volatile
    private var oneTimeKeyExpiryMs: Long = 0L

    private val _pinCodeFlow = MutableStateFlow(generateRandomPin())
    val pinCodeFlow: StateFlow<String> get() = _pinCodeFlow
    val currentPinCode: String get() = _pinCodeFlow.value

    /** Called after a new device is paired, once the used key or PIN has been replaced. */
    @Volatile
    var onPaired: (() -> Unit)? = null

    private var failedPinAttempts = 0
    private var lockoutUntilMs = 0L

    private val _pairedDevicesFlow = MutableStateFlow<List<PairedDevice>>(emptyList())
    val pairedDevicesFlow: StateFlow<List<PairedDevice>> get() = _pairedDevicesFlow

    init {
        loadPairedDevices()
        refreshOneTimeKey()
    }

    @Synchronized
    fun refreshOneTimeKey(): String {
        currentOneTimeKey = generateSecureRandomString(16)
        oneTimeKeyExpiryMs = System.currentTimeMillis() + ONE_TIME_KEY_TTL_MS
        return currentOneTimeKey
    }

    fun getActiveOneTimeKey(): String {
        val now = System.currentTimeMillis()
        if (now >= oneTimeKeyExpiryMs) {
            return refreshOneTimeKey()
        }
        return currentOneTimeKey
    }

    @Synchronized
    fun refreshPinCode(): String {
        _pinCodeFlow.value = generateRandomPin()
        failedPinAttempts = 0
        lockoutUntilMs = 0L
        return currentPinCode
    }

    fun isTokenValid(token: String): Boolean {
        if (token.isBlank()) return false
        val tokenHash = hashSha256(token)
        val devices = _pairedDevicesFlow.value
        val matched = devices.find { it.tokenHash == tokenHash }
        if (matched != null) {
            if (System.currentTimeMillis() - matched.lastSeenTimestamp >= LAST_SEEN_INTERVAL_MS) {
                updateLastSeen(matched.id)
            }
            return true
        }
        return false
    }

    @Synchronized
    fun authenticateOrPair(
        token: String?,
        oneTimeKey: String?,
        pinCode: String?,
        deviceName: String = "Remote Client"
    ): String? {
        val now = System.currentTimeMillis()

        if (!token.isNullOrBlank() && isTokenValid(token)) {
            return token
        }

        if (!oneTimeKey.isNullOrBlank()) {
            if (now <= oneTimeKeyExpiryMs && oneTimeKey == currentOneTimeKey) {
                val newToken = generateSecureRandomString(32)
                registerPairedDevice(deviceName, newToken)
                refreshOneTimeKey()
                onPaired?.invoke()
                return newToken
            }
        }

        if (!pinCode.isNullOrBlank()) {
            if (now < lockoutUntilMs) {
                Log.w(TAG, "PIN authentication locked out until $lockoutUntilMs")
                return null
            }

            if (pinCode == currentPinCode) {
                failedPinAttempts = 0
                val newToken = generateSecureRandomString(32)
                registerPairedDevice(deviceName, newToken)
                refreshPinCode()
                onPaired?.invoke()
                return newToken
            } else {
                failedPinAttempts++
                if (failedPinAttempts >= MAX_PIN_ATTEMPTS) {
                    val step = (failedPinAttempts - MAX_PIN_ATTEMPTS).coerceAtMost(6)
                    val backoffMs = ((1L shl step) * 5000L).coerceAtMost(300_000L)
                    lockoutUntilMs = now + backoffMs
                    // A guessed-at code is never used again, so guesses cannot add up.
                    _pinCodeFlow.value = generateRandomPin()
                    Log.w(TAG, "Too many failed PIN attempts. Lockout for ${backoffMs / 1000}s")
                }
                return null
            }
        }

        return null
    }

    @Synchronized
    fun revokeDevice(deviceId: String) {
        val updated = _pairedDevicesFlow.value.filterNot { it.id == deviceId }
        savePairedDevices(updated)
    }

    @Synchronized
    fun revokeAllDevices() {
        savePairedDevices(emptyList())
    }

    private fun registerPairedDevice(name: String, token: String) {
        val now = System.currentTimeMillis()
        val deviceId = generateSecureRandomString(8)
        val tokenHash = hashSha256(token)
        val newDevice = PairedDevice(
            id = deviceId,
            name = name,
            tokenHash = tokenHash,
            pairedAtTimestamp = now,
            lastSeenTimestamp = now
        )
        val updated = _pairedDevicesFlow.value + newDevice
        savePairedDevices(updated)
    }

    @Synchronized
    private fun updateLastSeen(deviceId: String) {
        val now = System.currentTimeMillis()
        val updated = _pairedDevicesFlow.value.map {
            if (it.id == deviceId) it.copy(lastSeenTimestamp = now) else it
        }
        savePairedDevices(updated)
    }

    private fun loadPairedDevices() {
        val jsonStr = prefs.getString(KEY_PAIRED_DEVICES, null)
        if (!jsonStr.isNullOrEmpty()) {
            try {
                val devices = Json.decodeFromString<List<PairedDevice>>(jsonStr)
                _pairedDevicesFlow.value = devices
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load paired devices", e)
            }
        }
    }

    private fun savePairedDevices(list: List<PairedDevice>) {
        _pairedDevicesFlow.value = list
        try {
            val jsonStr = Json.encodeToString(list)
            prefs.edit().putString(KEY_PAIRED_DEVICES, jsonStr).apply()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save paired devices", e)
        }
    }

    companion object {
        private const val TAG = "PairingManager"
        private const val PREFS_NAME = "scanremote_pairing_prefs"
        private const val KEY_PAIRED_DEVICES = "paired_devices_json"

        const val ONE_TIME_KEY_TTL_MS = 120_000L
        const val MAX_PIN_ATTEMPTS = 5
        private const val LAST_SEEN_INTERVAL_MS = 60_000L

        fun hashSha256(input: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val hashBytes = digest.digest(input.toByteArray(Charsets.UTF_8))
            return hashBytes.joinToString("") { "%02x".format(it) }
        }

        private fun generateSecureRandomString(length: Int): String {
            val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
            val random = SecureRandom()
            val sb = StringBuilder(length)
            for (i in 0 until length) {
                sb.append(chars[random.nextInt(chars.length)])
            }
            return sb.toString()
        }

        private fun generateRandomPin(): String {
            val random = SecureRandom()
            val pinNum = random.nextInt(900000) + 100000
            return pinNum.toString()
        }
    }
}
