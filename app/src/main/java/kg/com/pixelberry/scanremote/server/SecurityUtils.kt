// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.server

import java.net.InetAddress

object SecurityUtils {

    fun isPrivateSubnetAddress(ipAddressStr: String): Boolean {
        if (ipAddressStr.isEmpty()) return false

        try {
            val ip = ipAddressStr.trim()
            if (ip == "127.0.0.1" || ip == "0:0:0:0:0:0:0:1" || ip == "::1") return true

            val addr = InetAddress.getByName(ip)
            if (addr.isLoopbackAddress || addr.isSiteLocalAddress || addr.isLinkLocalAddress) {
                return true
            }

            val parts = ip.split(".")
            if (parts.size == 4) {
                val p1 = parts[0].toIntOrNull() ?: return false
                val p2 = parts[1].toIntOrNull() ?: return false

                if (p1 == 10) return true
                if (p1 == 172 && p2 in 16..31) return true
                if (p1 == 192 && p2 == 168) return true
                if (p1 == 169 && p2 == 254) return true
            }
        } catch (e: Exception) {
            return false
        }

        return false
    }

    fun isAllowedOrigin(originHeader: String?, hostHeader: String?, localIp: String?, boundPort: Int): Boolean {
        val allowedHosts = listOf("localhost", "127.0.0.1", localIp).filterNotNull()

        if (!hostHeader.isNullOrEmpty()) {
            val hostPart = hostHeader.split(":")[0].lowercase()
            if (hostPart !in allowedHosts) {
                return false
            }
        }

        if (originHeader.isNullOrEmpty()) return true

        return try {
            val uri = java.net.URI(originHeader)
            val originHost = uri.host?.lowercase() ?: return false
            originHost in allowedHosts
        } catch (e: Exception) {
            false
        }
    }
}
