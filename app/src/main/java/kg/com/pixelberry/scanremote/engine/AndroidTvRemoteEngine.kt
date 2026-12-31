// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.engine

import android.graphics.PointF
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

class AndroidTvRemoteEngine : InputEngine {

    override val id: EngineId = EngineId.TV_REMOTE_V2
    override val name: String = "Android TV Remote v2"

    override val capabilities: Set<Capability> = setOf(
        Capability.DPAD,
        Capability.TEXT,
        Capability.MEDIA,
        Capability.POWER,
        Capability.HOME,
        Capability.BACK,
        Capability.VOLUME
    )

    override suspend fun probe(): EngineStatus = withContext(Dispatchers.IO) {
        val port6466Open = isPortOpen("127.0.0.1", 6466, 500)
        val port6467Open = isPortOpen("127.0.0.1", 6467, 500)

        return@withContext if (port6466Open || port6467Open) {
            EngineStatus.NeedsSetup(
                step = "Pair with local TV Remote service at 127.0.0.1:6467 (Enter pairing code)"
            )
        } else {
            EngineStatus.Unsupported(
                reason = "Android TV Remote v2 service is not listening on 127.0.0.1:6466/6467"
            )
        }
    }

    override suspend fun press(key: RemoteKey, action: KeyAction): Result<Unit> {
        return Result.failure(Exception("TV Remote v2 requires pairing code setup"))
    }

    override suspend fun movePointer(dx: Float, dy: Float): Result<Unit> {
        return Result.failure(Exception("TV Remote v2 protocol does not support pointer movement"))
    }

    override suspend fun tap(): Result<Unit> {
        return Result.failure(Exception("Pointer tap not supported on TV Remote v2"))
    }

    override suspend fun swipe(from: PointF, to: PointF, durationMs: Long): Result<Unit> {
        return Result.failure(Exception("Swipe not supported on TV Remote v2"))
    }

    override suspend fun sendText(text: String): Result<Unit> {
        return Result.failure(Exception("TV Remote v2 text input requires pairing setup"))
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
