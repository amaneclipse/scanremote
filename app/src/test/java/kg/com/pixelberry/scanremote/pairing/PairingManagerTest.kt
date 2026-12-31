package kg.com.pixelberry.scanremote.pairing

import org.junit.Assert.assertEquals
import org.junit.Test

class PairingManagerTest {

    @Test
    fun testSha256Hashing() {
        val input = "test_token_12345"
        val hash1 = PairingManager.hashSha256(input)
        val hash2 = PairingManager.hashSha256(input)
        
        assertEquals("Hash must be deterministic", hash1, hash2)
        assertEquals("SHA-256 hex string length must be 64 characters", 64, hash1.length)
    }
}
