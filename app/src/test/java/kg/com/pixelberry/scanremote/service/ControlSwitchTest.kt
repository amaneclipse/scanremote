package kg.com.pixelberry.scanremote.service

import org.junit.Assert.assertEquals
import org.junit.Test

class ControlSwitchTest {
    @Test
    fun keepsOtherServices() {
        assertEquals(emptyList<String>(), ControlSwitch.others(null, "me/.S"))
        assertEquals(listOf("bot/.A", "x/.B"), ControlSwitch.others("bot/.A:me/.S:x/.B", "me/me.S", "me/.S"))
    }
}
