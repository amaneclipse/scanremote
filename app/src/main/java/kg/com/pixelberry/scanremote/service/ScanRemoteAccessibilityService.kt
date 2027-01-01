// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.PointF
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kg.com.pixelberry.scanremote.ui.MainActivity
import kotlin.math.abs

class ScanRemoteAccessibilityService : AccessibilityService() {

    private var windowManager: WindowManager? = null
    private var cursorView: CursorOverlayView? = null
    private var cursorLayoutParams: WindowManager.LayoutParams? = null

    @Volatile
    private var mouseMode = false
    /** Where the D-pad cursor stands when an app has no focus of its own. */
    @Volatile
    private var navPoint: PointF? = null

    private var cursorX = 500f
    private var cursorY = 500f
    private var screenWidth = 1920
    private var screenHeight = 1080

    private val hideHandler = Handler(Looper.getMainLooper())
    // Looking for the element under the cursor can take long, so never on the main thread.
    private val tapThread = HandlerThread("taps").apply { start() }
    private val tapHandler = Handler(tapThread.looper)
    private val hideRunnable = Runnable {
        cursorView?.visibility = View.GONE
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        // Some boxes block autostart after power-on, but the system itself always starts this service.
        if (!MainActivity.onScreen) Autostart.onAutomaticStart(applicationContext)
        RemoteService.startService(applicationContext)
        Log.i(TAG, "ScanRemote Accessibility Service connected")
        updateScreenDimensions()
        cursorX = screenWidth / 2f
        cursorY = screenHeight / 2f
        initOverlayCursor()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    }

    override fun onInterrupt() {
        Log.w(TAG, "ScanRemote Accessibility Service interrupted")
    }

    override fun onUnbind(intent: Intent?): Boolean {
        if (instance == this) instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        tapThread.quitSafely()
        super.onDestroy()
        removeOverlayCursor()
        if (instance == this) {
            instance = null
        }
    }

    private fun updateScreenDimensions() {
        val dm = android.util.DisplayMetrics()
        @Suppress("DEPRECATION")
        (getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(dm)
        if (dm.widthPixels > 0 && dm.heightPixels > 0) {
            screenWidth = dm.widthPixels
            screenHeight = dm.heightPixels
        }
        if (cursorX <= 0f) cursorX = screenWidth / 2f
        if (cursorY <= 0f) cursorY = screenHeight / 2f
    }

    private fun initOverlayCursor() {
        try {
            windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
            cursorView = CursorOverlayView(this)

            // Needs no extra permission and exists on every version we support (API 22+).
            val layoutType = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY

            cursorLayoutParams = WindowManager.LayoutParams(
                CURSOR_SIZE_PX, CURSOR_SIZE_PX,
                layoutType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = cursorX.toInt() - CURSOR_SIZE_PX / 2
                y = cursorY.toInt() - CURSOR_SIZE_PX / 2
            }

            cursorView?.visibility = View.GONE
            windowManager?.addView(cursorView, cursorLayoutParams)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize overlay cursor", e)
        }
    }

    private fun removeOverlayCursor() {
        cursorView?.let { view ->
            windowManager?.removeView(view)
        }
        cursorView = null
    }

    fun moveCursor(dx: Float, dy: Float) {
        updateScreenDimensions()
        navPoint = null
        placeCursor(cursorX + dx, cursorY + dy)
    }

    /** Mouse mode keeps the cursor on the screen; otherwise it hides after a short rest. */
    fun setMouseMode(on: Boolean) {
        mouseMode = on
        if (on) {
            updateScreenDimensions()
            placeCursor(cursorX, cursorY)
        } else {
            hideHandler.post { cursorView?.visibility = View.GONE }
        }
    }

    private fun placeCursor(x: Float, y: Float) {
        cursorX = x.coerceIn(0f, screenWidth - 1f)
        cursorY = y.coerceIn(0f, screenHeight - 1f)
        hideHandler.post {
            if (cursorView == null) initOverlayCursor()
            val view = cursorView ?: return@post
            val params = cursorLayoutParams ?: return@post
            params.x = cursorX.toInt() - CURSOR_SIZE_PX / 2
            params.y = cursorY.toInt() - CURSOR_SIZE_PX / 2
            view.visibility = View.VISIBLE
            try {
                windowManager?.updateViewLayout(view, params)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to move cursor", e)
            }
            hideHandler.removeCallbacks(hideRunnable)
            if (!mouseMode) hideHandler.postDelayed(hideRunnable, CURSOR_HIDE_DELAY_MS)
        }
    }

    // Many TV boxes report no touchscreen, and the system then drops injected gestures.
    private val hasTouchInput: Boolean by lazy {
        packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN) ||
                packageManager.hasSystemFeature(PackageManager.FEATURE_FAKETOUCH)
    }

    fun dispatchClickAtCurrentPointer(): Boolean {
        val x = cursorX
        val y = cursorY
        if (hasTouchInput) {
            return dispatchTap(x, y) { clickNodeAt(x, y) } || clickNodeAt(x, y)
        }
        return clickNodeAt(x, y) || dispatchTap(x, y, null)
    }

    private fun dispatchTap(x: Float, y: Float, onCancelled: (() -> Unit)?): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0, 50)
        val callback = object : GestureResultCallback() {
            override fun onCancelled(gestureDescription: GestureDescription?) {
                startCommand()
                onCancelled?.invoke()
            }
        }
        return dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), callback, tapHandler)
    }

    /** Presses the smallest clickable element under the point, without a touch gesture. */
    private fun clickNodeAt(x: Float, y: Float): Boolean {
        val node = findNodes { it.isClickable && it.isEnabled && boundsOf(it).contains(x.toInt(), y.toInt()) }
            .minByOrNull { val r = boundsOf(it); r.width().toLong() * r.height() } ?: return false
        return node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
    }

    private fun boundsOf(node: AccessibilityNodeInfo): Rect = Rect().also { node.getBoundsInScreen(it) }

    @Volatile
    private var deadline = 0L

    /** Each command may question the app on the screen only for a short while. */
    fun startCommand() {
        deadline = SystemClock.uptimeMillis() + COMMAND_BUDGET_MS
    }

    /** Visible elements of the active window that match, limited so a huge page cannot stall the remote. */
    private fun findNodes(match: (AccessibilityNodeInfo) -> Boolean): List<AccessibilityNodeInfo> {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        rootInActiveWindow?.let { queue.addLast(it) }
        val found = mutableListOf<AccessibilityNodeInfo>()
        var seen = 0
        while (queue.isNotEmpty() && seen < MAX_NODES && SystemClock.uptimeMillis() < deadline) {
            val node = queue.removeFirst()
            seen++
            if (node.isVisibleToUser && match(node)) found.add(node)
            for (i in 0 until node.childCount) node.getChild(i)?.let { queue.addLast(it) }
        }
        return found
    }

    /** direction: 1 shows what is below, -1 what is above. */
    fun scroll(direction: Int): Boolean {
        val action = if (direction > 0) AccessibilityNodeInfo.ACTION_SCROLL_FORWARD else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        val x = cursorX
        val y = cursorY
        if (hasTouchInput) {
            val step = screenHeight * 0.3f * direction
            return dispatchSwipe(x, (y + step / 2).coerceIn(1f, screenHeight - 1f), x, (y - step / 2).coerceIn(1f, screenHeight - 1f), 220)
        }
        val nodes = findNodes { it.isScrollable }
        val target = nodes.filter { boundsOf(it).contains(x.toInt(), y.toInt()) }
            .minByOrNull { val r = boundsOf(it); r.width().toLong() * r.height() } ?: nodes.firstOrNull()
        return target?.performAction(action) == true
    }

    fun dispatchSwipe(startX: Float, startY: Float, endX: Float, endY: Float, durationMs: Long): Boolean {
        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0, durationMs.coerceAtLeast(100))
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGesture(gesture, null, null)
    }

    /** Drags from the cursor by an offset in screen pixels and leaves the cursor at the end point. */
    fun dispatchDragFromCursor(dx: Float, dy: Float, durationMs: Long): Boolean {
        updateScreenDimensions()
        val startX = cursorX.coerceIn(0f, screenWidth - 1f)
        val startY = cursorY.coerceIn(0f, screenHeight - 1f)
        val endX = (startX + dx).coerceIn(0f, screenWidth - 1f)
        val endY = (startY + dy).coerceIn(0f, screenHeight - 1f)
        val dispatched = if (hasTouchInput) {
            dispatchSwipe(startX, startY, endX, endY, durationMs)
        } else {
            scroll(if (dy < 0) 1 else -1)
        }
        if (dispatched) moveCursor(endX - startX, endY - startY)
        return dispatched
    }

    fun performDpadAction(action: DpadDirection): Boolean {
        if (Build.VERSION.SDK_INT >= 33) {
            val globalAction = when (action) {
                DpadDirection.UP -> GLOBAL_ACTION_DPAD_UP
                DpadDirection.DOWN -> GLOBAL_ACTION_DPAD_DOWN
                DpadDirection.LEFT -> GLOBAL_ACTION_DPAD_LEFT
                DpadDirection.RIGHT -> GLOBAL_ACTION_DPAD_RIGHT
                DpadDirection.CENTER -> GLOBAL_ACTION_DPAD_CENTER
            }
            if (performGlobalAction(globalAction)) return true
        }
        return if (action == DpadDirection.CENTER) pressSelected() else moveSelection(action)
    }

    /** Before Android 13 there are no D-pad actions, so OK presses the selected element itself. */
    private fun pressSelected(): Boolean {
        navPoint?.let { return clickNodeAt(it.x, it.y) || dispatchClickAtCurrentPointer() }
        var node = rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        while (node != null) {
            if (node.isClickable && node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
            node = node.parent
        }
        return if (mouseMode) dispatchClickAtCurrentPointer() else false
    }

    /** Moves real focus when the app supports it; otherwise the cursor jumps to the next element. */
    private fun moveSelection(direction: DpadDirection): Boolean {
        val root = rootInActiveWindow ?: return false
        val point = navPoint
        val focused = if (point == null) root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) else null

        if (focused != null) {
            val next = focused.focusSearch(
                when (direction) {
                    DpadDirection.UP -> View.FOCUS_UP
                    DpadDirection.LEFT -> View.FOCUS_LEFT
                    DpadDirection.RIGHT -> View.FOCUS_RIGHT
                    else -> View.FOCUS_DOWN
                }
            )
            if (next != null && next != focused && next.performAction(AccessibilityNodeInfo.ACTION_FOCUS)) return true
        }

        val from = when {
            point != null -> point
            focused != null -> boundsOf(focused).let { PointF(it.exactCenterX(), it.exactCenterY()) }
            else -> null
        }
        val targets = findNodes { (it.isClickable || it.isFocusable) && it.isEnabled && !boundsOf(it).isEmpty }
            .map { boundsOf(it) }
            .filter { it.width() < screenWidth * 0.95f || it.height() < screenHeight * 0.6f }
            .map { PointF(it.exactCenterX(), it.exactCenterY()) }
        val best = if (from == null) {
            targets.minByOrNull { it.y * 2 + it.x }
        } else {
            targets.mapNotNull { p ->
                val dx = p.x - from.x
                val dy = p.y - from.y
                val (ahead, aside) = when (direction) {
                    DpadDirection.UP -> -dy to dx
                    DpadDirection.LEFT -> -dx to dy
                    DpadDirection.RIGHT -> dx to dy
                    else -> dy to dx
                }
                if (ahead > 4f) p to (ahead + abs(aside) * 2.2f) else null
            }.minByOrNull { it.second }?.first
        }
        if (best == null) {
            return when (direction) {
                DpadDirection.DOWN -> scroll(1)
                DpadDirection.UP -> scroll(-1)
                else -> false
            }
        }
        placeCursor(best.x, best.y)
        navPoint = best
        return true
    }

    fun sendTextToFocusedField(text: String): Boolean {
        val field = rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.takeIf { it.isEditable }
            ?: findNodes { it.isEditable && it.isEnabled }.firstOrNull()
            ?: return false
        if (!field.isFocused) field.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        val arguments = android.os.Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)
    }

    fun turnScreenOff(): Boolean = performGlobalAction(
        if (Build.VERSION.SDK_INT >= 28) GLOBAL_ACTION_LOCK_SCREEN else GLOBAL_ACTION_POWER_DIALOG
    )

    enum class DpadDirection { UP, DOWN, LEFT, RIGHT, CENTER }

    private class CursorOverlayView(context: Context) : View(context) {
        private val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        private val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF8E72")
            style = Paint.Style.FILL
        }
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            canvas.drawCircle(cx, cy, 24f, outerPaint)
            canvas.drawCircle(cx, cy, 24f, strokePaint)
            canvas.drawCircle(cx, cy, 12f, innerPaint)
        }
    }

    companion object {
        private const val TAG = "ScanRemoteAccService"
        private const val CURSOR_HIDE_DELAY_MS = 3000L
        private const val CURSOR_SIZE_PX = 64
        private const val MAX_NODES = 3000
        private const val COMMAND_BUDGET_MS = 1_500L

        @Volatile
        var instance: ScanRemoteAccessibilityService? = null
            private set

        /** What the system setting says. The service itself may still not be running. */
        private fun isSwitchedOn(context: Context): Boolean {
            val expected = ComponentName(context, ScanRemoteAccessibilityService::class.java)
            return Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ).orEmpty().split(':').any { ComponentName.unflattenFromString(it) == expected }
        }

        fun state(context: Context): ControlState = when {
            instance != null -> ControlState.ON
            isSwitchedOn(context) -> ControlState.STUCK
            else -> ControlState.OFF
        }
    }

    /** STUCK: switched on in settings, but the device has not started the service. */
    enum class ControlState { ON, OFF, STUCK }
}
