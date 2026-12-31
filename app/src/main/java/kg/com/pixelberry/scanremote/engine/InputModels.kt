// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.engine

import android.graphics.PointF

enum class EngineId {
    ACCESSIBILITY,
    TV_REMOTE_V2,
    ADB_LOOPBACK,
    SYSTEM_INTENT_MEDIA
}

enum class Capability {
    DPAD,
    POINTER,
    SWIPE,
    HOME,
    BACK,
    VOLUME,
    TEXT,
    POWER,
    MEDIA
}

sealed class EngineStatus {
    object Ready : EngineStatus()
    data class NeedsSetup(val step: String, val settingsIntentAction: String? = null) : EngineStatus()
    data class Unsupported(val reason: String) : EngineStatus()

    val isReady: Boolean get() = this is Ready
}

enum class RemoteKey {
    DPAD_UP, DPAD_DOWN, DPAD_LEFT, DPAD_RIGHT, DPAD_CENTER,
    BACK, HOME, MENU,
    VOLUME_UP, VOLUME_DOWN, VOLUME_MUTE,
    PLAY_PAUSE, MEDIA_NEXT, MEDIA_PREV, POWER
}

enum class KeyAction {
    DOWN, UP, CLICK
}

interface InputEngine {
    val id: EngineId
    val name: String
    val capabilities: Set<Capability>

    suspend fun probe(): EngineStatus
    suspend fun press(key: RemoteKey, action: KeyAction = KeyAction.CLICK): Result<Unit>
    suspend fun movePointer(dx: Float, dy: Float): Result<Unit>
    suspend fun tap(): Result<Unit>
    suspend fun swipe(from: PointF, to: PointF, durationMs: Long): Result<Unit>
    suspend fun sendText(text: String): Result<Unit>
}
