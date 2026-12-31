// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.engine

import android.content.Context
import android.content.Intent
import android.graphics.PointF
import android.media.AudioManager
import android.net.Uri
import android.view.KeyEvent

class IntentMediaEngine(
    private val context: Context
) : InputEngine {

    override val id: EngineId = EngineId.SYSTEM_INTENT_MEDIA
    override val name: String = "System Intent & AudioManager"

    override val capabilities: Set<Capability> = setOf(
        Capability.VOLUME,
        Capability.HOME,
        Capability.TEXT,
        Capability.MEDIA
    )

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    override suspend fun probe(): EngineStatus {
        return EngineStatus.Ready
    }

    override suspend fun press(key: RemoteKey, action: KeyAction): Result<Unit> {
        return try {
            when (key) {
                RemoteKey.VOLUME_UP -> {
                    audioManager.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_RAISE,
                        AudioManager.FLAG_SHOW_UI
                    )
                    Result.success(Unit)
                }
                RemoteKey.VOLUME_DOWN -> {
                    audioManager.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_LOWER,
                        AudioManager.FLAG_SHOW_UI
                    )
                    Result.success(Unit)
                }
                RemoteKey.VOLUME_MUTE -> {
                    audioManager.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_TOGGLE_MUTE,
                        AudioManager.FLAG_SHOW_UI
                    )
                    Result.success(Unit)
                }
                RemoteKey.HOME -> {
                    val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_HOME)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(homeIntent)
                    Result.success(Unit)
                }
                RemoteKey.PLAY_PAUSE -> {
                    dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                    Result.success(Unit)
                }
                RemoteKey.MEDIA_NEXT -> {
                    dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
                    Result.success(Unit)
                }
                RemoteKey.MEDIA_PREV -> {
                    dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                    Result.success(Unit)
                }
                else -> Result.failure(IllegalArgumentException("Unsupported key for Intent/Media engine: $key"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun movePointer(dx: Float, dy: Float): Result<Unit> {
        return Result.failure(UnsupportedOperationException("Pointer movement not supported by Intent engine"))
    }

    override suspend fun tap(): Result<Unit> {
        return Result.failure(UnsupportedOperationException("Tap not supported by Intent engine"))
    }

    override suspend fun swipe(from: PointF, to: PointF, durationMs: Long): Result<Unit> {
        return Result.failure(UnsupportedOperationException("Swipe not supported by Intent engine"))
    }

    override suspend fun sendText(text: String): Result<Unit> {
        return try {
            val searchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                putExtra("query", text)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(searchIntent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun launchYoutube(): Result<Unit> = try {
        val pm = context.packageManager
        val intent = pm.getLeanbackLaunchIntentForPackage("com.google.android.youtube.tv")
            ?: pm.getLaunchIntentForPackage("com.google.android.youtube")
            ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com"))
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun launchYoutubeSearch(query: String): Result<Unit> {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(query)}")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun dispatchMediaKey(keyCode: Int) {
        val downEvent = KeyEvent(KeyEvent.ACTION_DOWN, keyCode)
        val upEvent = KeyEvent(KeyEvent.ACTION_UP, keyCode)
        audioManager.dispatchMediaKeyEvent(downEvent)
        audioManager.dispatchMediaKeyEvent(upEvent)
    }
}
