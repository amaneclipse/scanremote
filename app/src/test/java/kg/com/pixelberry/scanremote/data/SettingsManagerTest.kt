package kg.com.pixelberry.scanremote.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsManagerTest {

    @Test
    fun testStartupModeDefaultFallback() {
        val fallback = runCatching { StartupMode.valueOf("INVALID_MODE") }.getOrDefault(StartupMode.CARD)
        assertEquals("Default fallback mode must be CARD", StartupMode.CARD, fallback)
    }
}
