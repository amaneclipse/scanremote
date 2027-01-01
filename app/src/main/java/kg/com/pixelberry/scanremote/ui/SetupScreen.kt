// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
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
import kg.com.pixelberry.scanremote.service.ScanRemoteAccessibilityService.ControlState

/** Comes before the code until the remote can really control the screen and start by itself. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(control: ControlState, onLater: () -> Unit) {
    val context = LocalContext.current
    BackHandler(onBack = onLater)

    val (title, lead) = when (control) {
        ControlState.OFF -> R.string.setup_control_title to R.string.setup_control_lead
        ControlState.STUCK -> R.string.control_stuck_title to R.string.control_stuck_lead
        ControlState.ON -> R.string.setup_autostart_title to R.string.setup_autostart_lead
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(modifier = Modifier.widthIn(max = 640.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Label(stringResource(title), 32.sp, Ink, FontWeight.Bold)
            Label(stringResource(lead), 18.sp, Ink)
            FlowRow(
                modifier = Modifier.padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScreenButton(stringResource(R.string.control_button), true) {
                    if (control == ControlState.ON) openAutostartSettings(context) else openAccessibilitySettings(context)
                }
                ScreenButton(stringResource(R.string.update_later), false, onLater)
            }
        }
    }
}
