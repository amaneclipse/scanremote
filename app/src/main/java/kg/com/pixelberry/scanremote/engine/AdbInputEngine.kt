// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.engine

import android.graphics.PointF
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

class AdbInputEngine : InputEngine {

    override val id: EngineId = EngineId.ADB_LOOPBACK
    override val name: String = "ADB Loopback (127.0.0.1:5555)"

    override val capabilities: Set<Capability> = setOf(
        Capability.DPAD,
        Capability.POINTER,
        Capability.SWIPE,
        Capability.HOME,
        Capability.BACK,
        Capability.VOLUME,
        Capability.TEXT,
        Capability.POWER,
        Capability.MEDIA
    )

    override suspend fun probe(): EngineStatus = withContext(Dispatchers.IO) {
        val open = isPortOpen("127.0.0.1", 5555, 500)
        return@withContext if (open) {
            EngineStatus.NeedsSetup(
                step = "Pair / authorize ADB debugging connection on 127.0.0.1:5555"
            )
        } else {
            EngineStatus.Unsupported(
                reason = "Network debugging disabled or port 5555 closed"
            )
        }
    }

    override suspend fun press(key: RemoteKey, action: KeyAction): Result<Unit> {
        return Result.failure(Exception("ADB loopback requires ADB key exchange & pairing"))
    }

    override suspend fun movePointer(dx: Float, dy: Float): Result<Unit> {
        return Result.failure(Exception("ADB pointer movement requires active ADB connection"))
    }

    override suspend fun tap(): Result<Unit> {
        return Result.failure(Exception("ADB tap requires active ADB connection"))
    }

    override suspend fun swipe(from: PointF, to: PointF, durationMs: Long): Result<Unit> {
        return Result.failure(Exception("ADB swipe requires active ADB connection"))
    }

    override suspend fun sendText(text: String): Result<Unit> {
        return Result.failure(Exception("ADB send text requires active ADB connection"))
    }

    private fun isPortOpen(host: String, port: Int, timeoutMs: Int): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), timeoutMs)
                true
            }
        } catch (e: Exception) {
            false
        }
    }
}
