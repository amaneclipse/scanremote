// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.engine

import android.content.Context
import android.graphics.PointF
import android.os.Build
import android.provider.Settings
import kg.com.pixelberry.scanremote.service.ScanRemoteAccessibilityService

class AccessibilityInputEngine(
    private val context: Context
) : InputEngine {

    override val id: EngineId = EngineId.ACCESSIBILITY
    override val name: String = "Accessibility Service"

    override val capabilities: Set<Capability>
        get() = buildSet {
            add(Capability.POINTER)
            add(Capability.SWIPE)
            add(Capability.HOME)
            add(Capability.BACK)
            add(Capability.TEXT)
            add(Capability.DPAD)
            if (Build.VERSION.SDK_INT >= 31) {
                add(Capability.MEDIA)
            }
        }

    override suspend fun probe(): EngineStatus {
        val service = ScanRemoteAccessibilityService.instance
        return if (service != null) {
            EngineStatus.Ready
        } else {
            EngineStatus.NeedsSetup(
                step = "Enable ScanRemote in Accessibility Settings",
                settingsIntentAction = Settings.ACTION_ACCESSIBILITY_SETTINGS
            )
        }
    }

    override suspend fun press(key: RemoteKey, action: KeyAction): Result<Unit> {
        val service = ScanRemoteAccessibilityService.instance
            ?: return Result.failure(IllegalStateException("Accessibility Service is not enabled"))

        val success = when (key) {
            RemoteKey.BACK -> service.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
            RemoteKey.HOME -> service.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME)
            RemoteKey.DPAD_UP -> service.performDpadAction(ScanRemoteAccessibilityService.DpadDirection.UP)
            RemoteKey.DPAD_DOWN -> service.performDpadAction(ScanRemoteAccessibilityService.DpadDirection.DOWN)
            RemoteKey.DPAD_LEFT -> service.performDpadAction(ScanRemoteAccessibilityService.DpadDirection.LEFT)
            RemoteKey.DPAD_RIGHT -> service.performDpadAction(ScanRemoteAccessibilityService.DpadDirection.RIGHT)
            RemoteKey.DPAD_CENTER -> service.performDpadAction(ScanRemoteAccessibilityService.DpadDirection.CENTER)
            RemoteKey.POWER -> service.turnScreenOff()
            else -> false
        }

        return if (success) Result.success(Unit) else Result.failure(Exception("Action failed or not supported"))
    }

    override suspend fun movePointer(dx: Float, dy: Float): Result<Unit> {
        val service = ScanRemoteAccessibilityService.instance
            ?: return Result.failure(IllegalStateException("Accessibility Service is not enabled"))
        service.moveCursor(dx, dy)
        return Result.success(Unit)
    }

    override suspend fun tap(): Result<Unit> {
        val service = ScanRemoteAccessibilityService.instance
            ?: return Result.failure(IllegalStateException("Accessibility Service is not enabled"))
        val success = service.dispatchClickAtCurrentPointer()
        return if (success) Result.success(Unit) else Result.failure(Exception("Tap gesture failed"))
    }

    override suspend fun swipe(from: PointF, to: PointF, durationMs: Long): Result<Unit> {
        val service = ScanRemoteAccessibilityService.instance
            ?: return Result.failure(IllegalStateException("Accessibility Service is not enabled"))
        val success = service.dispatchSwipe(from.x, from.y, to.x, to.y, durationMs)
        return if (success) Result.success(Unit) else Result.failure(Exception("Swipe gesture failed"))
    }

    fun dragFromCursor(dx: Float, dy: Float, durationMs: Long): Result<Unit> {
        val service = ScanRemoteAccessibilityService.instance
            ?: return Result.failure(IllegalStateException("Accessibility Service is not enabled"))
        val success = service.dispatchDragFromCursor(dx, dy, durationMs)
        return if (success) Result.success(Unit) else Result.failure(Exception("Drag gesture failed"))
    }

    override suspend fun sendText(text: String): Result<Unit> {
        val service = ScanRemoteAccessibilityService.instance
            ?: return Result.failure(IllegalStateException("Accessibility Service is not enabled"))
        val success = service.sendTextToFocusedField(text)
        return if (success) Result.success(Unit) else Result.failure(Exception("Send text failed or no active text field"))
    }
}
