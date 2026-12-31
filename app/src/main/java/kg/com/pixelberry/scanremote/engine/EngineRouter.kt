// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.engine

import android.content.Context
import android.graphics.PointF

class EngineRouter(context: Context) {

    val accessibilityEngine = AccessibilityInputEngine(context)
    val tvRemoteEngine = AndroidTvRemoteEngine()
    val adbEngine = AdbInputEngine()
    val intentMediaEngine = IntentMediaEngine(context)

    val engines: List<InputEngine> = listOf(
        accessibilityEngine,
        tvRemoteEngine,
        adbEngine,
        intentMediaEngine
    )

    suspend fun probeAll(): Map<EngineId, EngineStatus> {
        return engines.associate { it.id to it.probe() }
    }

    suspend fun getAvailableCapabilities(): Set<Capability> {
        val readyEngines = engines.filter { it.probe().isReady }
        return readyEngines.flatMap { it.capabilities }.toSet()
    }

    suspend fun pressKey(key: RemoteKey, action: KeyAction = KeyAction.CLICK): Result<Unit> {
        val statuses = probeAll()

        if (statuses[EngineId.ACCESSIBILITY]?.isReady == true) {
            val result = accessibilityEngine.press(key, action)
            if (result.isSuccess) return result
        }

        if (statuses[EngineId.SYSTEM_INTENT_MEDIA]?.isReady == true) {
            val result = intentMediaEngine.press(key, action)
            if (result.isSuccess) return result
        }

        return Result.failure(IllegalStateException("No active engine ready for key $key"))
    }

    suspend fun movePointer(dx: Float, dy: Float): Result<Unit> {
        if (accessibilityEngine.probe().isReady) {
            return accessibilityEngine.movePointer(dx, dy)
        }
        return Result.failure(IllegalStateException("Accessibility service is required for pointer movement"))
    }

    suspend fun tap(): Result<Unit> {
        if (accessibilityEngine.probe().isReady) {
            return accessibilityEngine.tap()
        }
        return Result.failure(IllegalStateException("Accessibility service is required for tap gesture"))
    }

    suspend fun swipe(from: PointF, to: PointF, durationMs: Long): Result<Unit> {
        if (accessibilityEngine.probe().isReady) {
            return accessibilityEngine.swipe(from, to, durationMs)
        }
        return Result.failure(IllegalStateException("Accessibility service is required for swipe gesture"))
    }

    fun dragFromCursor(dx: Float, dy: Float, durationMs: Long): Result<Unit> {
        return accessibilityEngine.dragFromCursor(dx, dy, durationMs)
    }

    suspend fun sendText(text: String): Result<Unit> {
        if (accessibilityEngine.probe().isReady) {
            return accessibilityEngine.sendText(text)
        }
        return Result.failure(IllegalStateException("Accessibility service is required for text input"))
    }
}
