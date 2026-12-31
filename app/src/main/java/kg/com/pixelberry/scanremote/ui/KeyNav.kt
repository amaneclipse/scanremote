// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.ui

import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.dp

/**
 * Selection for an ordinary TV remote. System focus is unreliable on many boxes, so the arrows
 * walk through the buttons on the screen in reading order and OK presses the selected one.
 */
@OptIn(ExperimentalFoundationApi::class)
object KeyNav {

    class Item {
        var x by mutableFloatStateOf(0f)
        var y by mutableFloatStateOf(0f)
        var onClick: () -> Unit = {}
        val requester = BringIntoViewRequester()
    }

    private val items = mutableStateListOf<Item>()
    private var chosen by mutableStateOf<Item?>(null)

    /** Off on touch devices until an arrow is pressed. */
    var visible by mutableStateOf(false)

    val current: Item? get() = chosen ?: ordered().firstOrNull()

    private fun ordered(): List<Item> = items.sortedWith(compareBy<Item>({ (it.y / 12).toInt() }, { it.x }))

    fun add(item: Item) {
        items.add(item)
    }

    fun remove(item: Item) {
        items.remove(item)
        if (chosen === item) chosen = null
    }

    fun handle(event: KeyEvent): Boolean {
        val step = when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_TAB -> 1
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_LEFT -> -1
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_BUTTON_A -> 0
            else -> return false
        }
        val list = ordered()
        if (list.isEmpty()) return false
        if (event.action != KeyEvent.ACTION_DOWN) return true

        val item = current ?: return false
        if (!visible) {
            visible = true
            chosen = item
        } else if (step == 0) {
            if (event.repeatCount == 0) item.onClick()
        } else {
            chosen = list[(list.indexOf(item) + step).coerceIn(0, list.lastIndex)]
        }
        return true
    }
}

/** A button that both a finger and the TV remote can press. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NavButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = ButtonDefaults.shape,
    colors: ButtonColors = ButtonDefaults.buttonColors(containerColor = Color(0xFF223C40)),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val item = remember { KeyNav.Item() }
    SideEffect { item.onClick = onClick }
    DisposableEffect(item) {
        KeyNav.add(item)
        onDispose { KeyNav.remove(item) }
    }
    val selected = KeyNav.visible && KeyNav.current === item
    LaunchedEffect(selected) {
        if (selected) item.requester.bringIntoView()
    }
    Button(
        onClick = onClick,
        modifier = modifier
            .bringIntoViewRequester(item.requester)
            .onGloballyPositioned {
                val place = it.positionInWindow()
                item.x = place.x
                item.y = place.y
            },
        shape = shape,
        colors = colors,
        border = if (selected) BorderStroke(4.dp, Color.White) else null,
        contentPadding = contentPadding,
        content = content
    )
}
