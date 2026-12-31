package kg.com.pixelberry.scanremote.server

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityFilterTest {

    @Test
    fun testPrivateSubnetAddressFiltering() {
        assertTrue("Loopback IPv4 must be allowed", SecurityUtils.isPrivateSubnetAddress("127.0.0.1"))
        assertTrue("Localhost IPv6 must be allowed", SecurityUtils.isPrivateSubnetAddress("::1"))
        assertTrue("192.168.x.x subnet must be allowed", SecurityUtils.isPrivateSubnetAddress("192.168.1.50"))
        assertTrue("10.x.x.x subnet must be allowed", SecurityUtils.isPrivateSubnetAddress("10.0.2.15"))
        assertTrue("172.16.x.x subnet must be allowed", SecurityUtils.isPrivateSubnetAddress("172.20.1.1"))

        assertFalse("Public IP 8.8.8.8 must be rejected", SecurityUtils.isPrivateSubnetAddress("8.8.8.8"))
        assertFalse("Public IP 1.1.1.1 must be rejected", SecurityUtils.isPrivateSubnetAddress("1.1.1.1"))
        assertFalse("Public IP 142.250.190.46 must be rejected", SecurityUtils.isPrivateSubnetAddress("142.250.190.46"))
    }

    @Test
    fun testAllowedOriginValidation() {
        val localIp = "192.168.1.100"
        val port = 8765

        assertTrue("Null origin (direct/mobile) must be allowed", SecurityUtils.isAllowedOrigin(null, "192.168.1.100:8765", localIp, port))
        assertTrue("Same local IP origin must be allowed", SecurityUtils.isAllowedOrigin("http://192.168.1.100:8765", "192.168.1.100:8765", localIp, port))
        assertTrue("Localhost origin must be allowed", SecurityUtils.isAllowedOrigin("http://localhost:8765", "localhost:8765", localIp, port))

        assertFalse("Foreign website origin must be blocked", SecurityUtils.isAllowedOrigin("http://evil-site.com", "192.168.1.100:8765", localIp, port))
        assertFalse("Foreign domain origin must be blocked", SecurityUtils.isAllowedOrigin("http://attacker.org:8765", "192.168.1.100:8765", localIp, port))
        assertFalse("Subdomain prefix spoofing must be blocked", SecurityUtils.isAllowedOrigin("http://192.168.1.100.evil.com", "192.168.1.100:8765", localIp, port))
        assertFalse("Untrusted host header must be blocked", SecurityUtils.isAllowedOrigin("http://192.168.1.100:8765", "evil.com:8765", localIp, port))
    }
}
