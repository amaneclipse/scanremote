// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.ui

import android.content.pm.PackageManager
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kg.com.pixelberry.scanremote.engine.EngineRouter
import kg.com.pixelberry.scanremote.service.RemoteService
import kg.com.pixelberry.scanremote.update.Updater

class MainActivity : ComponentActivity() {

    private lateinit var engineRouter: EngineRouter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        engineRouter = EngineRouter(applicationContext)

        RemoteService.startService(applicationContext)
        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)) KeyNav.visible = true

        setContent {
            var currentScreen by remember { mutableStateOf(Screen.MAIN) }
            val service = RemoteService.serviceFlow.collectAsState().value
            val pdfPresenter = service?.webServer?.pdfPresenter
            val update by Updater.state.collectAsState()
            val presenterState by (pdfPresenter?.stateFlow?.collectAsState() ?: remember { mutableStateOf(null) })

            if (pdfPresenter != null && presenterState?.isLoaded == true) {
                PresentationScreen(
                    pdfPresenter = pdfPresenter,
                    onClosePresentation = { pdfPresenter.closeCurrentPdf() }
                )
            } else if (update.step != Updater.Step.NONE && !update.hidden) {
                UpdateScreen(update)
            } else {
                when (currentScreen) {
                    Screen.MAIN -> {
                        MainScreen(
                            engineRouter = engineRouter,
                            onOpenCheckScreen = { currentScreen = Screen.CHECK }
                        )
                    }
                    Screen.CHECK -> {
                        BackHandler { currentScreen = Screen.MAIN }
                        ScanRemoteCheckScreen(
                            engineRouter = engineRouter
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        Updater.onAppOpened(this)
    }

    /** The ordinary TV remote: slides while a show is on, buttons on the screen otherwise. */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val pdf = RemoteService.serviceFlow.value?.webServer?.pdfPresenter
        if (pdf != null && pdf.stateFlow.value.isLoaded) {
            val forward = when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_PAGE_DOWN -> true
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_PAGE_UP -> false
                else -> return super.dispatchKeyEvent(event)
            }
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                if (forward) pdf.nextSlide() else pdf.prevSlide()
            }
            return true
        }
        return KeyNav.handle(event) || super.dispatchKeyEvent(event)
    }

    enum class Screen {
        MAIN,
        CHECK
    }
}
