// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import kg.com.pixelberry.scanremote.R
import kg.com.pixelberry.scanremote.presenter.PdfPresenter

@Composable
fun PresentationScreen(
    pdfPresenter: PdfPresenter,
    onClosePresentation: () -> Unit
) {
    val state by pdfPresenter.stateFlow.collectAsState()
    var currentSlideBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val view = LocalView.current

    BackHandler { onClosePresentation() }

    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
        }
    }

    // The next page is drawn ahead of time, so "Next" shows it at once even on a slow box.
    var ahead by remember { mutableStateOf<Pair<Int, Bitmap>?>(null) }
    LaunchedEffect(state.startTimeMs) {
        ahead = null
        currentSlideBitmap = null
    }
    LaunchedEffect(state.currentPage, state.isLoaded, state.startTimeMs) {
        if (state.isLoaded) {
            val page = state.currentPage
            currentSlideBitmap = ahead?.takeIf { it.first == page }?.second ?: pdfPresenter.renderPageBitmap(page)
            ahead = pdfPresenter.renderPageBitmap(page + 1)?.let { (page + 1) to it }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        if (state.isBlackScreen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            )
        } else if (state.isLoaded && currentSlideBitmap != null) {
            Image(
                bitmap = currentSlideBitmap!!.asImageBitmap(),
                contentDescription = "Slide ${state.currentPage + 1}",
                modifier = Modifier.fillMaxSize()
            )

            if (state.laserActive) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // The phone points at the slide itself, which may be narrower than the screen.
                    val slide = currentSlideBitmap ?: return@Canvas
                    val scale = minOf(size.width / slide.width, size.height / slide.height)
                    val cx = size.width / 2 + (state.laserX - 0.5f) * slide.width * scale
                    val cy = size.height / 2 + (state.laserY - 0.5f) * slide.height * scale
                    drawCircle(
                        color = Color.Red,
                        radius = 16f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 6f,
                        center = Offset(cx, cy)
                    )
                }
            }
        } else {
            Text(
                text = stringResource(R.string.slides_loading),
                color = Color(0xFF9DB5B2),
                fontSize = 24.sp,
                fontFamily = Onest
            )
        }
    }
}
