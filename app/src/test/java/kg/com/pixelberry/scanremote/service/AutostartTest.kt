package kg.com.pixelberry.scanremote.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutostartTest {
    @Test
    fun blockedOnlyAfterARestartWithoutAutomaticStart() {
        assertFalse("first launch ever", Autostart.isBlocked(boot = 7, seen = 0, automatic = 0))
        assertFalse("opened again without a restart", Autostart.isBlocked(boot = 7, seen = 7, automatic = 0))
        assertTrue("restarted, then opened by hand", Autostart.isBlocked(boot = 8, seen = 7, automatic = 0))
        assertFalse("restarted and started itself", Autostart.isBlocked(boot = 8, seen = 7, automatic = 8))
    }
}
