// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kg.com.pixelberry.scanremote.engine.EngineId
import kg.com.pixelberry.scanremote.engine.EngineRouter
import kg.com.pixelberry.scanremote.engine.EngineStatus
import kg.com.pixelberry.scanremote.engine.RemoteKey
import kg.com.pixelberry.scanremote.service.EventLog
import kg.com.pixelberry.scanremote.service.ScanRemoteAccessibilityService
import kotlinx.coroutines.launch

@Composable
fun ScanRemoteCheckScreen(
    engineRouter: EngineRouter
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var engineStatuses by remember { mutableStateOf<Map<EngineId, EngineStatus>>(emptyMap()) }
    var isAccessibilityEnabled by remember { mutableStateOf(false) }
    var canDrawOverlays by remember { mutableStateOf(false) }
    var lastActionLog by remember { mutableStateOf("Ready for testing") }

    fun refreshState() {
        isAccessibilityEnabled = ScanRemoteAccessibilityService.state(context) ==
                ScanRemoteAccessibilityService.ControlState.ON
        canDrawOverlays = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else true

        coroutineScope.launch {
            engineStatuses = engineRouter.probeAll()
        }
    }

    LaunchedEffect(Unit) {
        refreshState()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF0E1A1C)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "ScanRemote Check — Risk Verification",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFE9F1EE)
            )
            Text(
                text = "Trial diagnostic app to probe control engines and system permissions.",
                fontSize = 14.sp,
                color = Color(0xFF9DB5B2)
            )

            Spacer(modifier = Modifier.height(16.dp))

            DeviceInfoCard(context)

            Spacer(modifier = Modifier.height(16.dp))

            EngineStatusSection(
                isAccessibilityEnabled = isAccessibilityEnabled,
                canDrawOverlays = canDrawOverlays,
                engineStatuses = engineStatuses,
                onOpenAccessibilitySettings = {
                    openAccessibilitySettings(context)
                },
                onOpenOverlaySettings = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        try {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            Toast.makeText(context, "Cannot open overlay settings: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onRefresh = { refreshState() }
            )

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF172A2D))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Last Action Status", fontSize = 12.sp, color = Color(0xFF9DB5B2))
                    Text(lastActionLog, fontSize = 14.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFFF8E72))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            InteractiveTestSection(
                engineRouter = engineRouter,
                onLog = { log -> lastActionLog = log }
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text("Events", fontWeight = FontWeight.Bold, color = Color.White)
            EventLog.last(context, 15).reversed().forEach { Text(it, color = Color(0xFF9DB5B2)) }

            Spacer(modifier = Modifier.height(24.dp))

            NavButton(
                onClick = {
                    val report = generateDiagnosticReport(context, isAccessibilityEnabled, canDrawOverlays, engineStatuses, lastActionLog)
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("ScanRemote Report", report))
                    Toast.makeText(context, "Report copied to clipboard!", Toast.LENGTH_LONG).show()
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8E72), contentColor = Color(0xFF2B0F08))
            ) {
                Text("Copy Diagnostic Report (for docs/devices.md)", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun DeviceInfoCard(context: Context) {
    val dm = context.resources.displayMetrics
    val screenRes = "${dm.widthPixels} x ${dm.heightPixels} (${dm.densityDpi} dpi)"

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF172A2D))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Device Information", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFE9F1EE))
            Spacer(modifier = Modifier.height(8.dp))
            Text("Model: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.BRAND})", fontSize = 14.sp, color = Color(0xFF9DB5B2))
            Text("Android Version: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})", fontSize = 14.sp, color = Color(0xFF9DB5B2))
            Text("Display Resolution: $screenRes", fontSize = 14.sp, color = Color(0xFF9DB5B2))
            Text("TV Device / Leanback: ${context.packageManager.hasSystemFeature("android.software.leanback")}", fontSize = 14.sp, color = Color(0xFF9DB5B2))
            Text("Touchscreen Present: ${context.packageManager.hasSystemFeature("android.hardware.touchscreen")}", fontSize = 14.sp, color = Color(0xFF9DB5B2))
        }
    }
}

@Composable
private fun EngineStatusSection(
    isAccessibilityEnabled: Boolean,
    canDrawOverlays: Boolean,
    engineStatuses: Map<EngineId, EngineStatus>,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onRefresh: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF172A2D))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Engine & Permission Status", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFE9F1EE))
                NavButton(onClick = onRefresh) {
                    Text("Refresh Probe", fontSize = 12.sp, color = Color(0xFFE9F1EE))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Engine 1: Accessibility Service", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFFE9F1EE))
                    Text(
                        text = if (isAccessibilityEnabled) "Active & Ready" else "Disabled — Setup Required",
                        fontSize = 12.sp,
                        color = if (isAccessibilityEnabled) Color(0xFF4CAF50) else Color(0xFFFF9800)
                    )
                }
                if (!isAccessibilityEnabled) {
                    NavButton(
                        onClick = onOpenAccessibilitySettings,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF223C40))
                    ) {
                        Text("Enable", fontSize = 12.sp, color = Color(0xFFE9F1EE))
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF223C40))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Display Over Other Apps (Overlay)", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFFE9F1EE))
                    Text(
                        text = if (canDrawOverlays) "Granted" else "Not Granted (Card / Cursor overlay restricted)",
                        fontSize = 12.sp,
                        color = if (canDrawOverlays) Color(0xFF4CAF50) else Color(0xFFFF9800)
                    )
                }
                if (!canDrawOverlays) {
                    NavButton(
                        onClick = onOpenOverlaySettings,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF223C40))
                    ) {
                        Text("Grant", fontSize = 12.sp, color = Color(0xFFE9F1EE))
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF223C40))

            val tvStatus = engineStatuses[EngineId.TV_REMOTE_V2]
            Text("Engine 2: Android TV Remote v2 (ports 6466/6467)", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFFE9F1EE))
            Text(
                text = when (tvStatus) {
                    is EngineStatus.Ready -> "Ready"
                    is EngineStatus.NeedsSetup -> "Service detected (${tvStatus.step})"
                    is EngineStatus.Unsupported -> "Unsupported (${tvStatus.reason})"
                    null -> "Probing..."
                },
                fontSize = 12.sp,
                color = when (tvStatus) {
                    is EngineStatus.Ready -> Color(0xFF4CAF50)
                    is EngineStatus.NeedsSetup -> Color(0xFF2196F3)
                    else -> Color(0xFF9E9E9E)
                }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF223C40))

            val adbStatus = engineStatuses[EngineId.ADB_LOOPBACK]
            Text("Engine 3: ADB Loopback (127.0.0.1:5555)", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFFE9F1EE))
            Text(
                text = when (adbStatus) {
                    is EngineStatus.Ready -> "Ready"
                    is EngineStatus.NeedsSetup -> "Port 5555 Open (${adbStatus.step})"
                    is EngineStatus.Unsupported -> "Closed (${adbStatus.reason})"
                    null -> "Probing..."
                },
                fontSize = 12.sp,
                color = when (adbStatus) {
                    is EngineStatus.Ready -> Color(0xFF4CAF50)
                    is EngineStatus.NeedsSetup -> Color(0xFF2196F3)
                    else -> Color(0xFF9E9E9E)
                }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFF223C40))

            Text("Engine 4: System Intent & Volume", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFFE9F1EE))
            Text("Always Ready (No root/permissions needed)", fontSize = 12.sp, color = Color(0xFF4CAF50))
        }
    }
}

@Composable
private fun InteractiveTestSection(
    engineRouter: EngineRouter,
    onLog: (String) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF172A2D))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Interactive Controls Test", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFE9F1EE))
            Text("Test D-pad, gestures, volume, and search intents directly.", fontSize = 12.sp, color = Color(0xFF9DB5B2))

            Spacer(modifier = Modifier.height(12.dp))

            Text("D-Pad / Navigation Controls", fontSize = 14.sp, color = Color(0xFFE9F1EE))
            Spacer(modifier = Modifier.height(4.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                NavButton(
                    onClick = {
                        coroutineScope.launch {
                            val res = engineRouter.pressKey(RemoteKey.DPAD_UP)
                            onLog("DPAD UP -> $res")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF223C40))
                ) { Text("▲ UP") }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NavButton(
                        onClick = {
                            coroutineScope.launch {
                                val res = engineRouter.pressKey(RemoteKey.DPAD_LEFT)
                                onLog("DPAD LEFT -> $res")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF223C40))
                    ) { Text("◄ LEFT") }

                    NavButton(
                        onClick = {
                            coroutineScope.launch {
                                val res = engineRouter.pressKey(RemoteKey.DPAD_CENTER)
                                onLog("DPAD CENTER (OK) -> $res")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8E72), contentColor = Color(0xFF2B0F08))
                    ) { Text("OK") }

                    NavButton(
                        onClick = {
                            coroutineScope.launch {
                                val res = engineRouter.pressKey(RemoteKey.DPAD_RIGHT)
                                onLog("DPAD RIGHT -> $res")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF223C40))
                    ) { Text("RIGHT ►") }
                }

                NavButton(
                    onClick = {
                        coroutineScope.launch {
                            val res = engineRouter.pressKey(RemoteKey.DPAD_DOWN)
                            onLog("DPAD DOWN -> $res")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF223C40))
                ) { Text("▼ DOWN") }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                NavButton(
                    onClick = {
                        coroutineScope.launch {
                            val res = engineRouter.pressKey(RemoteKey.BACK)
                            onLog("BACK -> $res")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF223C40))
                ) { Text("BACK") }

                NavButton(
                    onClick = {
                        coroutineScope.launch {
                            val res = engineRouter.pressKey(RemoteKey.HOME)
                            onLog("HOME -> $res")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF223C40))
                ) { Text("HOME") }

                NavButton(
                    onClick = {
                        coroutineScope.launch {
                            val res = engineRouter.pressKey(RemoteKey.VOLUME_UP)
                            onLog("VOL UP -> $res")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF223C40))
                ) { Text("VOL +") }

                NavButton(
                    onClick = {
                        coroutineScope.launch {
                            val res = engineRouter.pressKey(RemoteKey.VOLUME_DOWN)
                            onLog("VOL DOWN -> $res")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF223C40))
                ) { Text("VOL -") }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text("Touchpad & Cursor Test", fontSize = 14.sp, color = Color(0xFFE9F1EE))
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                NavButton(
                    onClick = {
                        coroutineScope.launch {
                            val res = engineRouter.movePointer(50f, 50f)
                            onLog("Move Pointer (+50, +50) -> $res")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF223C40))
                ) { Text("Move Pointer +50") }

                NavButton(
                    onClick = {
                        coroutineScope.launch {
                            val res = engineRouter.tap()
                            onLog("Tap gesture at pointer -> $res")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF223C40))
                ) { Text("Tap Here") }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text("Intent Launch Test", fontSize = 14.sp, color = Color(0xFFE9F1EE))
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                NavButton(
                    onClick = {
                        coroutineScope.launch {
                            val res = engineRouter.intentMediaEngine.launchYoutubeSearch("ScanRemote")
                            onLog("Launch YouTube Search -> $res")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF223C40))
                ) { Text("YouTube Search") }

                NavButton(
                    onClick = {
                        coroutineScope.launch {
                            val res = engineRouter.sendText("Avatar 3")
                            onLog("Send Text ('Avatar 3') -> $res")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF223C40))
                ) { Text("Send 'Avatar 3'") }
            }
        }
    }
}

private fun generateDiagnosticReport(
    context: Context,
    isAccessibilityEnabled: Boolean,
    canDrawOverlays: Boolean,
    engineStatuses: Map<EngineId, EngineStatus>,
    lastActionLog: String
): String {
    val dm = context.resources.displayMetrics
    val screenRes = "${dm.widthPixels}x${dm.heightPixels}"
    val isTv = context.packageManager.hasSystemFeature("android.software.leanback")

    return """
| Parameter | Value |
|---|---|
| **Device Model** | ${Build.MANUFACTURER} ${Build.MODEL} (${Build.BRAND}) |
| **Android Version** | Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) |
| **Screen Resolution** | $screenRes (${dm.densityDpi} dpi) |
| **Form Factor / Leanback** | ${if (isTv) "Android TV / Leanback" else "Standard Android / Box / Tablet"} |
| **Engine 1 (Accessibility)** | ${if (isAccessibilityEnabled) "Ready" else "Disabled"} |
| **Overlay Window Permission** | ${if (canDrawOverlays) "Granted" else "Not Granted"} |
| **Engine 2 (TV Remote v2)** | ${engineStatuses[EngineId.TV_REMOTE_V2] ?: "Not tested"} |
| **Engine 3 (ADB 5555)** | ${engineStatuses[EngineId.ADB_LOOPBACK] ?: "Not tested"} |
| **Engine 4 (Intent/Volume)** | Ready |
| **Last Action Test Log** | $lastActionLog |
    """.trimIndent() + "\n\n" + EventLog.last(context, 40).joinToString("\n")
}
