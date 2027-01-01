// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kg.com.pixelberry.scanremote.R
import kg.com.pixelberry.scanremote.engine.EngineRouter
import kg.com.pixelberry.scanremote.pairing.PairedDevice
import kg.com.pixelberry.scanremote.service.RemoteService
import kg.com.pixelberry.scanremote.service.ScanRemoteAccessibilityService
import kg.com.pixelberry.scanremote.service.ScanRemoteAccessibilityService.ControlState
import kg.com.pixelberry.scanremote.ui.util.QrCodeGenerator
import kotlinx.coroutines.delay

internal val Background = Color(0xFF0E1A1C)
internal val Surface1 = Color(0xFF172A2D)
internal val Surface2 = Color(0xFF223C40)
internal val Ink = Color(0xFFE9F1EE)
internal val Dim = Color(0xFF9DB5B2)
internal val Hot = Color(0xFFFF8E72)
internal val OnHot = Color(0xFF2B0F08)
internal val Good = Color(0xFF8FD6A9)

val Onest = FontFamily(
    Font(R.font.onest_regular, FontWeight.Normal),
    Font(R.font.onest_semibold, FontWeight.SemiBold),
    Font(R.font.onest_bold, FontWeight.Bold)
)

@Composable
fun MainScreen(
    engineRouter: EngineRouter,
    onOpenCheckScreen: () -> Unit
) {
    val context = LocalContext.current
    val service = RemoteService.serviceFlow.collectAsState().value
    val url = service?.serverUrlFlow?.collectAsState()?.value
    val pin = service?.pairingManager?.pinCodeFlow?.collectAsState()?.value
    val phones = service?.pairingManager?.pairedDevicesFlow?.collectAsState()?.value ?: emptyList()

    var control by remember { mutableStateOf(ScanRemoteAccessibilityService.state(context)) }
    var cardAllowed by remember { mutableStateOf(Settings.canDrawOverlays(context)) }

    LaunchedEffect(Unit) {
        // Both switches live in system settings, so look again after the person comes back.
        while (true) {
            control = ScanRemoteAccessibilityService.state(context)
            cardAllowed = Settings.canDrawOverlays(context)
            delay(1000)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {
        val wide = maxWidth > maxHeight
        val codeSide = if (wide) minOf(maxHeight * 0.72f, maxWidth * 0.4f) else minOf(maxWidth - 48.dp, 360.dp)
        val edge = PaddingValues(horizontal = maxWidth * 0.05f, vertical = maxHeight * 0.06f)
        if (wide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(edge),
                horizontalArrangement = Arrangement.spacedBy(48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CodePlate(url, codeSide)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
                ) {
                    Invitation(url, pin)
                    Setup(context, control, cardAllowed)
                    Phones(phones, service, onOpenCheckScreen)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 40.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CodePlate(url, codeSide)
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Invitation(url, pin)
                    Setup(context, control, cardAllowed)
                    Phones(phones, service, onOpenCheckScreen)
                }
            }
        }
    }
}

/** The code is the hero: a white plate, large enough to scan from the sofa. */
@Composable
private fun CodePlate(url: String?, side: Dp) {
    val bitmap = remember(url) { url?.let { QrCodeGenerator.generateQrCodeBitmap(it, 768, 768) } }
    Box(
        modifier = Modifier
            .size(side)
            .background(if (bitmap != null) Color.White else Surface1, RoundedCornerShape(36.dp))
            .padding(22.dp),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(bitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize())
        } else {
            Label(stringResource(R.string.no_network), 18.sp, Dim)
        }
    }
}

@Composable
private fun Invitation(url: String?, pin: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.ic_mark), contentDescription = null, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(10.dp))
            Label(stringResource(R.string.app_name), 17.sp, Ink, FontWeight.SemiBold)
        }
        Label(stringResource(R.string.scan_title), 32.sp, Ink, FontWeight.Bold)
        Label(stringResource(R.string.scan_lead) + " " + stringResource(R.string.same_wifi), 16.sp, Dim)
        if (url != null && pin != null) {
            Spacer(Modifier.height(2.dp))
            Label(
                stringResource(R.string.laptop_line) + " " +
                        url.substringBefore("/#").removePrefix("http://") + " " +
                        stringResource(R.string.code_line),
                16.sp, Dim
            )
            Label(pin.chunked(3).joinToString(" "), 34.sp, Hot, FontWeight.Bold)
        }
    }
}

@Composable
private fun Setup(context: Context, control: ControlState, cardAllowed: Boolean) {
    if (control != ControlState.ON) {
        val stuck = control == ControlState.STUCK
        Task(
            if (stuck) R.string.control_stuck_title else R.string.control_title,
            if (stuck) R.string.control_stuck_lead else R.string.control_lead,
            R.string.control_button,
            main = true
        ) {
            openAccessibilitySettings(context)
        }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).background(Good, RoundedCornerShape(5.dp)))
            Spacer(Modifier.width(10.dp))
            Label(stringResource(R.string.control_ready), 16.sp, Ink, FontWeight.SemiBold)
        }
        if (!cardAllowed) {
            Task(R.string.card_title, R.string.card_lead, R.string.card_button, main = false) {
                open(context, Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + context.packageName)))
            }
        }
    }
}

private fun open(context: Context, intent: Intent) {
    try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        Toast.makeText(context, R.string.control_missing, Toast.LENGTH_LONG).show()
    }
}

@Composable
private fun Task(title: Int, lead: Int, button: Int, main: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Surface1, RoundedCornerShape(26.dp))
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Label(stringResource(title), 17.sp, Ink, FontWeight.SemiBold)
            Label(stringResource(lead), 14.sp, Dim)
        }
        Spacer(Modifier.width(16.dp))
        ScreenButton(stringResource(button), main, onClick)
    }
}

@Composable
private fun Phones(phones: List<PairedDevice>, service: RemoteService?, onCheck: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (phones.isNotEmpty()) {
            Label(stringResource(R.string.phones_title), 16.sp, Ink, FontWeight.SemiBold)
            phones.takeLast(5).reversed().forEach { phone ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.widthIn(max = 460.dp)) {
                    Label(phone.name, 16.sp, Dim, modifier = Modifier.weight(1f))
                    ScreenButton(stringResource(R.string.disconnect), false) {
                        service?.pairingManager?.revokeDevice(phone.id)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (phones.size > 1) {
                ScreenButton(stringResource(R.string.disconnect_all), false) {
                    service?.pairingManager?.revokeAllDevices()
                }
            }
            ScreenButton(stringResource(R.string.check_button), false, onCheck)
        }
    }
}

@Composable
internal fun ScreenButton(text: String, main: Boolean, onClick: () -> Unit) {
    NavButton(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 11.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (main) Hot else Surface2,
            contentColor = if (main) OnHot else Ink
        )
    ) {
        Text(text, fontFamily = Onest, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}

@Composable
internal fun Label(
    text: String,
    size: TextUnit,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    modifier: Modifier = Modifier
) {
    Text(text, modifier = modifier, color = color, fontSize = size, lineHeight = size * 1.3f, fontFamily = Onest, fontWeight = weight)
}
