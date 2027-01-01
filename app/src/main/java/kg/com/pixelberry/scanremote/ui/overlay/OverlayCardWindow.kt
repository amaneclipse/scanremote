// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.ui.overlay

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import kg.com.pixelberry.scanremote.data.SettingsManager
import kg.com.pixelberry.scanremote.service.ScanRemoteAccessibilityService
import kg.com.pixelberry.scanremote.R
import kg.com.pixelberry.scanremote.ui.util.QrCodeGenerator
import androidx.core.content.res.ResourcesCompat

object OverlayCardWindow {

    private const val TAG = "OverlayCardWindow"
    private var windowManager: WindowManager? = null
    private var cardView: View? = null
    private val handler = Handler(Looper.getMainLooper())
    private var dismissRunnable: Runnable? = null

    fun showCard(
        context: Context,
        serverUrl: String?,
        pinCode: String?,
        durationMs: Long = SettingsManager.DEFAULT_CARD_DURATION_MS
    ) {
        if (serverUrl.isNullOrEmpty()) return

        // The accessibility service may draw over other apps without one more permission.
        val service = ScanRemoteAccessibilityService.instance
        if (service == null && !Settings.canDrawOverlays(context)) {
            Log.w(TAG, "Cannot show the card: neither accessibility nor overlay permission is on")
            return
        }
        val owner: Context = service ?: context

        handler.post {
            try {
                dismissCard()

                windowManager = owner.getSystemService(Context.WINDOW_SERVICE) as WindowManager

                val layoutType = if (service != null) {
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                } else {
                    @Suppress("DEPRECATION")
                    WindowManager.LayoutParams.TYPE_PHONE
                }

                val density = context.resources.displayMetrics.density
                val cardWidthPx = (400 * density).toInt()
                val cardHeightPx = (160 * density).toInt()

                val params = WindowManager.LayoutParams(
                    cardWidthPx,
                    cardHeightPx,
                    layoutType,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    title = "ScanRemoteCard"
                    gravity = Gravity.BOTTOM or Gravity.END
                    x = (24 * density).toInt()
                    y = (24 * density).toInt()
                }

                val view = createCardView(owner, serverUrl, pinCode)
                cardView = view
                windowManager?.addView(view, params)

                dismissRunnable = Runnable { dismissCard() }
                handler.postDelayed(dismissRunnable!!, durationMs)

            } catch (e: Exception) {
                Log.e(TAG, "Failed to show overlay card window", e)
            }
        }
    }

    fun dismissCard() {
        dismissRunnable?.let { handler.removeCallbacks(it) }
        dismissRunnable = null

        cardView?.let { view ->
            try {
                windowManager?.removeView(view)
            } catch (e: Exception) {
                Log.e(TAG, "Error removing overlay card view", e)
            }
        }
        cardView = null
    }

    private fun createCardView(context: Context, serverUrl: String, pinCode: String?): View {
        val d = context.resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        fun plate(color: String, radius: Int) = GradientDrawable().apply {
            setColor(Color.parseColor(color))
            cornerRadius = radius * d
        }
        fun font(id: Int) = runCatching { ResourcesCompat.getFont(context, id) }.getOrNull()
        fun line(text: String, size: Float, color: String, fontId: Int) = TextView(context).apply {
            this.text = text
            textSize = size
            setTextColor(Color.parseColor(color))
            typeface = font(fontId)
        }

        val qr = ImageView(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(128), dp(128)).apply { marginEnd = dp(18) }
            background = plate("#FFFFFF", 16)
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setImageBitmap(QrCodeGenerator.generateQrCodeBitmap(serverUrl, 512, 512))
        }
        val words = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            addView(line(context.getString(R.string.scan_title), 17f, "#E9F1EE", R.font.onest_semibold))
            addView(line(serverUrl.substringBefore("/#").removePrefix("http://"), 14f, "#9DB5B2", R.font.onest_regular).apply {
                setPadding(0, dp(6), 0, 0)
            })
            addView(line(pinCode?.chunked(3)?.joinToString(" ").orEmpty(), 22f, "#FF8E72", R.font.onest_bold))
        }
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = plate("#172A2D", 28)
            setPadding(dp(16), dp(16), dp(20), dp(16))
            addView(qr)
            addView(words)
        }
    }
}
