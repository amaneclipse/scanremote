// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.server

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import android.util.Log
import kg.com.pixelberry.scanremote.engine.EngineRouter
import kg.com.pixelberry.scanremote.engine.KeyAction
import kg.com.pixelberry.scanremote.engine.RemoteKey
import kg.com.pixelberry.scanremote.pairing.PairingManager
import kg.com.pixelberry.scanremote.presenter.PdfPresenter
import kg.com.pixelberry.scanremote.service.EventLog
import kg.com.pixelberry.scanremote.service.ScanRemoteAccessibilityService
import kg.com.pixelberry.scanremote.service.ScanRemoteAccessibilityService.ControlState
import kg.com.pixelberry.scanremote.ui.MainActivity
import kg.com.pixelberry.scanremote.ui.openAccessibilitySettings
import kg.com.pixelberry.scanremote.update.Updater
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCallPipeline
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import io.ktor.server.plugins.origin
import io.ktor.server.request.*
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import io.ktor.server.websocket.WebSocketServerSession
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import io.ktor.utils.io.jvm.javaio.toInputStream
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.ByteArrayOutputStream
import java.net.ServerSocket
import java.net.URLDecoder
import java.util.concurrent.Executors

class RemoteWebServer(
    private val context: Context,
    private val engineRouter: EngineRouter,
    val pairingManager: PairingManager,
    val pdfPresenter: PdfPresenter = PdfPresenter(context)
) {
    private var serverInstance: Any? = null
    @Volatile
    private var lastFailureMs = 0L
    @Volatile
    private var mouseOwner: Any? = null
    val isRunning: Boolean get() = serverInstance != null
    var boundPort: Int = DEFAULT_PORT
        private set

    suspend fun start(): Boolean = withContext(Dispatchers.IO) {
        try {
            boundPort = findAvailablePort(DEFAULT_PORT)
            val embedded = embeddedServer(CIO, port = boundPort) {
                install(WebSockets) {
                    // Commands are tiny: a stranger must not be able to fill the memory of a TV box.
                    maxFrameSize = 64 * 1024L
                    // Notices a phone that fell asleep, so its cursor leaves the screen.
                    pingPeriodMillis = 10_000L
                    timeoutMillis = 10_000L
                }

                intercept(ApplicationCallPipeline.Plugins) {
                    call.response.headers.append("X-Frame-Options", "DENY")
                    call.response.headers.append("X-Content-Type-Options", "nosniff")
                    call.response.headers.append("Referrer-Policy", "no-referrer")
                    call.response.headers.append("Cache-Control", "no-cache")
                    val clientIp = call.request.origin.remoteHost
                    if (!SecurityUtils.isPrivateSubnetAddress(clientIp)) {
                        Log.w(TAG, "Blocked request from non-private IP: $clientIp")
                        call.respond(HttpStatusCode.Forbidden, "Access Denied: Private subnet only")
                        finish()
                        return@intercept
                    }

                    val origin = call.request.header("Origin")
                    val host = call.request.host()
                    val localIp = NetworkUtils.getLocalIpAddress(this@RemoteWebServer.context)
                    if (!SecurityUtils.isAllowedOrigin(origin, host, localIp, boundPort)) {
                        Log.w(TAG, "Blocked request with untrusted Origin: $origin")
                        call.respond(HttpStatusCode.Forbidden, "Access Denied: Untrusted Origin")
                        finish()
                        return@intercept
                    }
                }

                routing {

                    get("/") {
                        try {
                            val stream = context.assets.open("web/index.html")
                            val content = stream.bufferedReader().use { it.readText() }
                            call.respondText(content, ContentType.Text.Html)
                        } catch (e: Exception) {
                            call.respondText("ScanRemote Web Asset Not Found", status = HttpStatusCode.InternalServerError)
                        }
                    }

                    get("/{filename}") {
                        val filename = call.parameters["filename"] ?: "index.html"
                        try {
                            val stream = context.assets.open("web/$filename")
                            val bytes = stream.use { it.readBytes() }
                            val contentType = when {
                                filename.endsWith(".css") -> ContentType.Text.CSS
                                filename.endsWith(".js") -> ContentType.Application.JavaScript
                                filename.endsWith(".html") -> ContentType.Text.Html
                                filename.endsWith(".png") -> ContentType.Image.PNG
                                filename.endsWith(".svg") -> ContentType.Image.SVG
                                filename.endsWith(".woff2") -> ContentType("font", "woff2")
                                else -> ContentType.Application.OctetStream
                            }
                            call.respondBytes(bytes, contentType)
                        } catch (e: Exception) {
                            call.respond(HttpStatusCode.NotFound)
                        }
                    }

                    get("/slide/{index}") {
                        val token = call.request.header("Authorization")?.removePrefix("Bearer ")
                        if (token == null || !pairingManager.isTokenValid(token)) {
                            call.respond(HttpStatusCode.Unauthorized)
                            return@get
                        }
                        val index = call.parameters["index"]?.toIntOrNull() ?: -1
                        val bitmap = pdfPresenter.renderPageBitmap(index, 640, 640)
                        if (bitmap == null) {
                            call.respond(HttpStatusCode.NotFound)
                        } else {
                            val out = ByteArrayOutputStream()
                            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
                            bitmap.recycle()
                            call.respondBytes(out.toByteArray(), ContentType.Image.JPEG)
                        }
                    }

                    post("/upload_pdf") {
                        val token = call.request.header("Authorization")?.removePrefix("Bearer ")
                            ?: call.request.header("X-Token")

                        if (token == null || !pairingManager.isTokenValid(token)) {
                            Log.w(TAG, "Unauthorized PDF upload attempt")
                            call.respond(HttpStatusCode.Unauthorized, "{\"ok\":false,\"err\":\"Unauthorized\"}")
                            return@post
                        }

                        // The file is the whole request body: parsing a multipart form was the slow part.
                        val fileName = call.request.header("X-File-Name")
                            ?.let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrNull() }
                            ?: "presentation.pdf"
                        val uploadedCount = pdfPresenter
                            .loadPdfFromStream(call.receiveChannel().toInputStream(), fileName)
                            .getOrDefault(0)

                        if (uploadedCount > 0) {
                            try {
                                val intent = Intent(context, MainActivity::class.java).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                }
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                Log.e(TAG, "Failed to launch MainActivity for PDF presentation", e)
                            }

                            call.respondText("{\"ok\":true,\"pages\":$uploadedCount}", ContentType.Application.Json)
                        } else {
                            call.respondText(
                                "{\"ok\":false,\"err\":\"This file is not a readable PDF or is over 200 MB\"}",
                                ContentType.Application.Json,
                                HttpStatusCode.BadRequest
                            )
                        }
                    }

                    webSocket("/ws") {
                        var isSessionAuthenticated = false
                        var sessionToken: String? = null

                        val presenterState = pdfPresenter.stateFlow.value
                        val caps = engineRouter.getAvailableCapabilities()
                        val stateMsg = buildJsonObject {
                            put("t", "state")
                            put("connected", true)
                            put("authenticated", false)
                            put("pdfLoaded", presenterState.isLoaded)
                            put("currentPage", presenterState.currentPage)
                            put("pageCount", presenterState.pageCount)
                            put("caps", kotlinx.serialization.json.buildJsonArray {
                                caps.forEach { add(kotlinx.serialization.json.JsonPrimitive(it.name)) }
                            })
                        }
                        send(Frame.Text(stateMsg.toString()))

                        // The switch lives in system settings, so tell the phone as soon as it changes.
                        val controlWatcher = launch {
                            var told: ControlState? = null
                            var previous: ControlState? = null
                            var toldUpdate: String? = null
                            while (true) {
                                val now = ScanRemoteAccessibilityService.state(context)
                                // The system needs a moment to start the service: report only a state that lasts.
                                val settled = now == ControlState.ON || now == previous
                                if (isSessionAuthenticated && settled && now != told) {
                                    told = now
                                    send(Frame.Text(buildJsonObject {
                                        put("t", "control")
                                        put("state", now.name.lowercase())
                                    }.toString()))
                                }
                                previous = now

                                val update = Updater.state.value
                                val offer = "${update.step} ${update.percent / 10} ${update.info?.versionCode}"
                                if (isSessionAuthenticated && offer != toldUpdate && (update.info != null || toldUpdate != null)) {
                                    toldUpdate = offer
                                    send(Frame.Text(buildJsonObject {
                                        put("t", "update")
                                        put("step", update.step.name.lowercase())
                                        put("percent", update.percent)
                                        put("from", Updater.currentVersionName(context))
                                        put("to", update.info?.versionName.orEmpty())
                                    }.toString()))
                                }
                                delay(1500)
                            }
                        }

                        try {
                            for (frame in incoming) {
                                if (frame is Frame.Text) {
                                    val text = frame.readText()
                                    val (auth, token) = handleIncomingMessage(
                                        textMessage = text,
                                        session = this,
                                        isCurrentlyAuthenticated = isSessionAuthenticated,
                                        sessionToken = sessionToken
                                    )
                                    isSessionAuthenticated = auth
                                    sessionToken = token
                                }
                            }
                        } finally {
                            controlWatcher.cancel()
                            if (isSessionAuthenticated) EventLog.add(context, "phone left, code ${closeReason.getCompletedOrNull()?.code}")
                            // The phone went to sleep or closed the page: do not leave its cursor on the screen.
                            if (mouseOwner === this) {
                                mouseOwner = null
                                ScanRemoteAccessibilityService.instance?.setMouseMode(false)
                            }
                        }
                    }
                }
            }
            serverInstance = embedded
            embedded.start(wait = false)

            Log.i(TAG, "Remote Web Server started on port $boundPort")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start Remote Web Server", e)
            false
        }
    }

    suspend fun stop() = withContext(Dispatchers.IO) {
        try {
            serverInstance?.let { instance ->
                val stopMethod = instance.javaClass.getMethod("stop", Long::class.javaPrimitiveType, Long::class.javaPrimitiveType)
                stopMethod.invoke(instance, 500L, 1000L)
            }
            serverInstance = null
            commandJob.cancel()
            commandThread.close()
            Log.i(TAG, "Remote Web Server stopped")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping server", e)
        }
    }

    private suspend fun handleIncomingMessage(
        textMessage: String,
        session: WebSocketServerSession,
        isCurrentlyAuthenticated: Boolean,
        sessionToken: String?
    ): Pair<Boolean, String?> {
        var authenticated = isCurrentlyAuthenticated
        var activeToken = sessionToken

        if (authenticated && activeToken != null && !pairingManager.isTokenValid(activeToken)) {
            Log.w(TAG, "Revoked device attempted command execution")
            authenticated = false
            activeToken = null
        }

        try {
            val json = Json.parseToJsonElement(textMessage).jsonObject
            val type = json["t"]?.jsonPrimitive?.content ?: return Pair(authenticated, activeToken)
            val msgId = json["id"]?.jsonPrimitive?.intOrNull

            if (type == "ping") {
                session.send(Frame.Text("{\"t\":\"pong\"}"))
                return Pair(authenticated, activeToken)
            }

            if (type == "auth") {
                val token = json["token"]?.jsonPrimitive?.content
                val key = json["key"]?.jsonPrimitive?.content
                val pin = json["pin"]?.jsonPrimitive?.content

                val deviceName = json["name"]?.jsonPrimitive?.contentOrNull?.take(40)?.ifBlank { null } ?: "Browser"

                val newToken = pairingManager.authenticateOrPair(token, key, pin, deviceName)
                if (newToken != null) {
                    authenticated = true
                    activeToken = newToken
                    EventLog.add(context, "phone connected: $deviceName")
                    val resp = buildJsonObject {
                        put("t", "auth")
                        put("ok", true)
                        put("token", newToken)
                        put("device", Build.MODEL)
                    }
                    session.send(Frame.Text(resp.toString()))
                } else {
                    authenticated = false
                    activeToken = null
                    val resp = buildJsonObject {
                        put("t", "auth")
                        put("ok", false)
                        put("err", "Invalid PIN code or pairing key")
                    }
                    session.send(Frame.Text(resp.toString()))
                }
                return Pair(authenticated, activeToken)
            }

            if (!authenticated) {
                if (msgId != null) {
                    val rejectMsg = buildJsonObject {
                        put("t", "ack")
                        put("id", msgId)
                        put("ok", false)
                        put("err", "unauthorized")
                    }
                    session.send(Frame.Text(rejectMsg.toString()))
                }
                Log.w(TAG, "Rejected unauthenticated command type: $type")
                return Pair(false, null)
            }

            when (type) {
                "move" -> queueMove(
                    json["dx"]?.jsonPrimitive?.doubleOrNull?.toFloat() ?: 0f,
                    json["dy"]?.jsonPrimitive?.doubleOrNull?.toFloat() ?: 0f
                )
                "key", "tap", "swipe", "scroll", "text", "app" ->
                    queueCommand(session, type) { runCommand(type, json, msgId, session) }
                else -> runCommand(type, json, msgId, session)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error processing WebSocket message", e)
        }

        return Pair(authenticated, activeToken)
    }

    /*
     * Pressing a button may mean asking the app on the screen what it shows, and an app that is
     * loading answers after many seconds. These commands wait in their own line, so that the
     * connection with the phone stays alive meanwhile.
     */
    private val commandThread = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val commands = Channel<suspend () -> Unit>(32)
    private val commandJob = CoroutineScope(commandThread).launch {
        for (command in commands) {
            try {
                command()
            } catch (e: Exception) {
                Log.e(TAG, "Command failed", e)
            }
        }
    }
    private val moveLock = Any()
    private var moveX = 0f
    private var moveY = 0f
    private var moveQueued = false

    private suspend fun queueCommand(session: WebSocketServerSession, type: String, run: suspend () -> Unit) {
        val asked = SystemClock.elapsedRealtime()
        val accepted = commands.trySend {
            val started = SystemClock.elapsedRealtime()
            // A press that waited this long is no longer wanted: do not fire a burst of old ones.
            if (started - asked > MAX_WAIT_MS) {
                sendFailure(session, "busy")
            } else {
                ScanRemoteAccessibilityService.instance?.startCommand()
                run()
                val took = SystemClock.elapsedRealtime() - started
                if (took > SLOW_MS) EventLog.add(context, "slow $type: $took ms")
            }
        }.isSuccess
        if (!accepted) sendFailure(session, "busy")
    }

    /** Finger movement comes many times a second: add it up while an earlier step still waits. */
    private fun queueMove(dx: Float, dy: Float) {
        synchronized(moveLock) {
            moveX += dx
            moveY += dy
            if (moveQueued) return
            moveQueued = commands.trySend {
                val (x, y) = synchronized(moveLock) {
                    val step = moveX to moveY
                    moveX = 0f
                    moveY = 0f
                    moveQueued = false
                    step
                }
                engineRouter.movePointer(x, y)
            }.isSuccess
        }
    }

    private suspend fun runCommand(type: String, json: JsonObject, msgId: Int?, session: WebSocketServerSession) {
        try {
            var success = false

            when (type) {
                "key" -> {
                    val keyStr = json["k"]?.jsonPrimitive?.content ?: ""
                    val actionStr = json["a"]?.jsonPrimitive?.content ?: "click"
                    val key = runCatching { RemoteKey.valueOf(keyStr) }.getOrNull()
                    val action = when (actionStr) {
                        "down" -> KeyAction.DOWN
                        "up" -> KeyAction.UP
                        else -> KeyAction.CLICK
                    }
                    if (key != null) {
                        val res = engineRouter.pressKey(key, action)
                        success = res.isSuccess
                    }
                }
                "tap" -> {
                    val res = engineRouter.tap()
                    success = res.isSuccess
                }
                "swipe" -> {
                    val dx = json["dx"]?.jsonPrimitive?.doubleOrNull?.toFloat() ?: 0f
                    val dy = json["dy"]?.jsonPrimitive?.doubleOrNull?.toFloat() ?: 0f
                    val ms = json["ms"]?.jsonPrimitive?.intOrNull ?: 300
                    val res = engineRouter.dragFromCursor(dx, dy, ms.coerceIn(100, 3000).toLong())
                    success = res.isSuccess
                }
                "update" -> {
                    // The system asks for confirmation on the screen, so bring the app to the front first.
                    runCatching {
                        context.startActivity(
                            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                    Updater.start(context)
                    success = true
                }
                "setup" -> {
                    withContext(Dispatchers.Main) { openAccessibilitySettings(context) }
                    success = true
                }
                "scroll" -> {
                    val dir = json["dir"]?.jsonPrimitive?.intOrNull ?: 1
                    success = ScanRemoteAccessibilityService.instance?.scroll(if (dir < 0) -1 else 1) == true
                }
                "mouse" -> {
                    val on = json["on"]?.jsonPrimitive?.booleanOrNull ?: true
                    val service = ScanRemoteAccessibilityService.instance
                    service?.setMouseMode(on)
                    mouseOwner = if (on) session else null
                    success = service != null || !on
                }
                "text" -> {
                    val text = json["v"]?.jsonPrimitive?.content ?: ""
                    val res = engineRouter.sendText(text)
                    success = res.isSuccess
                }
                "app" -> {
                    val name = json["name"]?.jsonPrimitive?.content ?: ""
                    val query = json["query"]?.jsonPrimitive?.content ?: ""
                    if (name.equals("youtube", ignoreCase = true)) {
                        val media = engineRouter.intentMediaEngine
                        val res = if (query.isBlank()) media.launchYoutube() else media.launchYoutubeSearch(query)
                        success = res.isSuccess
                    }
                }
                "slide" -> {
                    val go = json["go"]?.jsonPrimitive?.content ?: "next"
                    val page = json["page"]?.jsonPrimitive?.intOrNull
                    success = when (go) {
                        "next" -> pdfPresenter.nextSlide()
                        "prev" -> pdfPresenter.prevSlide()
                        "goto" -> if (page != null) pdfPresenter.gotoSlide(page) else false
                        "close" -> { pdfPresenter.closeCurrentPdf(); true }
                        else -> false
                    }
                    val now = pdfPresenter.stateFlow.value
                    session.send(Frame.Text(buildJsonObject {
                        put("t", "slide")
                        put("page", now.currentPage)
                        put("count", if (now.isLoaded) now.pageCount else 0)
                    }.toString()))
                }
                "laser" -> {
                    val x = json["x"]?.jsonPrimitive?.doubleOrNull?.toFloat() ?: 0f
                    val y = json["y"]?.jsonPrimitive?.doubleOrNull?.toFloat() ?: 0f
                    val active = json["active"]?.jsonPrimitive?.booleanOrNull ?: true
                    pdfPresenter.setLaserPointer(x, y, active)
                    success = true
                }
                "black" -> {
                    val enabled = json["enabled"]?.jsonPrimitive?.booleanOrNull
                    pdfPresenter.toggleBlackScreen(enabled)
                    success = true
                }
            }

            if (!success && type != "slide") reportFailure(session, type)

            if (msgId != null) {
                val ack = buildJsonObject {
                    put("t", "ack")
                    put("id", msgId)
                    put("ok", success)
                }
                session.send(Frame.Text(ack.toString()))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error running command $type", e)
        }
    }

    /** Tells the phone why nothing happened, but not for every message of a movement. */
    private suspend fun reportFailure(session: WebSocketServerSession, type: String) {
        val now = System.currentTimeMillis()
        if (now - lastFailureMs < 700) return
        lastFailureMs = now
        val reason = when {
            ScanRemoteAccessibilityService.instance == null ->
                if (ScanRemoteAccessibilityService.state(context) == ControlState.STUCK) "a11y_stuck" else "a11y_off"
            type == "text" -> "no_field"
            else -> "unsupported"
        }
        sendFailure(session, reason)
    }

    private suspend fun sendFailure(session: WebSocketServerSession, reason: String) {
        runCatching {
            session.send(Frame.Text(buildJsonObject {
                put("t", "fail")
                put("reason", reason)
            }.toString()))
        }
    }

    private fun isFree(port: Int): Boolean = try {
        ServerSocket(port).use { true }
    } catch (e: Exception) {
        false
    }

    private fun findAvailablePort(startPort: Int): Int {
        // Phones remember the address with its port, so wait for the usual one before taking another.
        repeat(10) {
            if (isFree(startPort)) return startPort
            Thread.sleep(300)
        }
        var port = startPort
        while (port < startPort + 10) {
            if (isFree(port)) return port
            port++
        }
        return startPort
    }

    companion object {
        private const val TAG = "RemoteWebServer"
        const val DEFAULT_PORT = 8765
        private const val MAX_WAIT_MS = 2_500L
        private const val SLOW_MS = 1_500L
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
private fun <T> Deferred<T>.getCompletedOrNull(): T? = if (isCompleted && !isCancelled) getCompleted() else null
