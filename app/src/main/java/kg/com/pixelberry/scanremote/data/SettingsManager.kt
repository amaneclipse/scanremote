// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.data

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class StartupMode {
    CARD,         // Default: Small card with the code in the corner
    FULL_SCREEN,  // Open main full screen app
    DONT_SHOW     // Server runs silently in background
}

class SettingsManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _startupModeFlow = MutableStateFlow(getStartupMode())
    val startupModeFlow: StateFlow<StartupMode> get() = _startupModeFlow

    fun getStartupMode(): StartupMode {
        val name = prefs.getString(KEY_STARTUP_MODE, StartupMode.CARD.name) ?: StartupMode.CARD.name
        return runCatching { StartupMode.valueOf(name) }.getOrDefault(StartupMode.CARD)
    }

    fun setStartupMode(mode: StartupMode) {
        prefs.edit().putString(KEY_STARTUP_MODE, mode.name).apply()
        _startupModeFlow.value = mode
    }

    fun isRestrictedSettingsLikely(context: Context): Boolean {
        return Build.VERSION.SDK_INT >= 33
    }

    companion object {
        private const val PREFS_NAME = "scanremote_settings"
        private const val KEY_STARTUP_MODE = "startup_mode"
        const val DEFAULT_CARD_DURATION_MS = 15_000L
    }
}
