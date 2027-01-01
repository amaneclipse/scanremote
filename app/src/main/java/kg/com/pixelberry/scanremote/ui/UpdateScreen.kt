// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kg.com.pixelberry.scanremote.R
import kg.com.pixelberry.scanremote.update.Updater
import kg.com.pixelberry.scanremote.update.Updater.Step

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpdateScreen(state: Updater.State) {
    val context = LocalContext.current
    val info = state.info ?: return
    BackHandler { if (state.step != Step.DOWNLOADING) Updater.later() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(modifier = Modifier.widthIn(max = 620.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Label(
                stringResource(
                    when (state.step) {
                        Step.DOWNLOADING -> R.string.update_downloading
                        Step.INSTALLING -> R.string.update_installing
                        Step.FAILED, Step.WRONG_KEY -> R.string.update_failed_title
                        else -> R.string.update_title
                    }
                ),
                32.sp, Ink, FontWeight.Bold
            )
            Label(
                stringResource(R.string.update_versions, Updater.currentVersionName(context), info.versionName),
                18.sp, Dim
            )
            when (state.step) {
                Step.DOWNLOADING -> Progress(state.percent)
                Step.INSTALLING -> Label(stringResource(R.string.update_confirm), 18.sp, Ink)
                Step.FAILED -> Label(stringResource(R.string.update_failed), 18.sp, Ink)
                Step.WRONG_KEY -> Label(stringResource(R.string.update_wrong_key), 18.sp, Ink)
                else -> info.notesFor(Updater.language()).takeIf { it.isNotBlank() }?.let { Label(it, 18.sp, Ink) }
            }
            FlowRow(
                modifier = Modifier.padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (state.step) {
                    Step.AVAILABLE -> {
                        ScreenButton(stringResource(R.string.update_now), true) { Updater.start(context) }
                        ScreenButton(stringResource(R.string.update_later), false) { Updater.later() }
                        ScreenButton(stringResource(R.string.update_skip), false) { Updater.skip(context) }
                    }
                    Step.FAILED -> {
                        ScreenButton(stringResource(R.string.update_retry), true) { Updater.start(context) }
                        ScreenButton(stringResource(R.string.update_browser), false) { openDownload(context) }
                        ScreenButton(stringResource(R.string.update_later), false) { Updater.later() }
                    }
                    Step.WRONG_KEY -> {
                        ScreenButton(stringResource(R.string.update_browser), true) { openDownload(context) }
                        ScreenButton(stringResource(R.string.update_later), false) { Updater.later() }
                    }
                    Step.INSTALLING ->
                        ScreenButton(stringResource(R.string.update_later), false) { Updater.later() }
                    else -> {}
                }
            }
        }
    }
}

/** The spare way: the browser downloads the APK and Android offers to install it. */
private fun openDownload(context: Context) {
    val link = Uri.parse(context.getString(R.string.update_base) + "/ScanRemote.apk")
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, link).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        Toast.makeText(context, R.string.update_no_browser, Toast.LENGTH_LONG).show()
    }
}

@Composable
private fun Progress(percent: Int) {
    Label("$percent%", 22.sp, Hot, FontWeight.Bold)
    Box(Modifier.fillMaxWidth().height(12.dp).background(Surface2, RoundedCornerShape(6.dp))) {
        Box(Modifier.fillMaxWidth(percent / 100f).fillMaxHeight().background(Hot, RoundedCornerShape(6.dp)))
    }
}
