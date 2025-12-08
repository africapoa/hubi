package com.africapoa.hubi.services

import android.util.Log
import com.africapoa.hubi.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import okhttp3.*
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * WebSocket event types matching backend EventType enum.
 */
enum class WebSocketEventType {
    JOB_CREATED,
    JOB_STATUS_CHANGED,
    NEW_MESSAGE,
    CONNECTED,
    ERROR,
    DISCONNECTED
}

/**
 * WebSocket event data class.
 */
data class WebSocketEvent(
    val type: WebSocketEventType,
    val jobId: String? = null,
    val data: Map<String, Any?> = emptyMap()
)

/**
 * WebSocket service for real-time communication with the backend.
 * Connects when app is in foreground, disconnects in background.
 */
object WebSocketService {
    private const val TAG = "WebSocketService"

    private val client = OkHttpClient.Builder()
        .pingInterval(30, TimeUnit.SECONDS)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MINUTES) // No timeout for WebSocket
        .build()

    private var webSocket: WebSocket? = null
    private var token: String? = null
    private var isConnecting = false

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    // Event flow for UI to observe
    private val _events = MutableSharedFlow<WebSocketEvent>(replay = 0)
    val events: SharedFlow<WebSocketEvent> = _events.asSharedFlow()

    // Connection state
    private val _isConnected = MutableSharedFlow<Boolean>(replay = 1)
    val isConnected: SharedFlow<Boolean> = _isConnected.asSharedFlow()

    /**
     * Connect to WebSocket with the given JWT token.
     */
    fun connect(authToken: String) {
        if (webSocket != null || isConnecting) {
            Log.d(TAG, "Already connected or connecting")
            return
        }

        token = authToken
        isConnecting = true

        val baseUrl = BuildConfig.API_URL
            .replace("https://", "wss://")
            .replace("http://", "ws://")
            .trimEnd('/')

        val wsUrl = "$baseUrl/v1/ws?token=$authToken"
        Log.d(TAG, "Connecting to WebSocket: ${wsUrl.take(50)}...")

        val request = Request.Builder()
            .url(wsUrl)
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                Log.i(TAG, "WebSocket connected")
                isConnecting = false
                scope.launch {
                    _isConnected.emit(true)
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                Log.d(TAG, "WebSocket message: $text")
                parseAndEmitEvent(text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                Log.d(TAG, "WebSocket closing: $code $reason")
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                Log.i(TAG, "WebSocket closed: $code $reason")
                this@WebSocketService.webSocket = null
                isConnecting = false
                scope.launch {
                    _isConnected.emit(false)
                    _events.emit(WebSocketEvent(WebSocketEventType.DISCONNECTED))
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Log.e(TAG, "WebSocket error: ${t.message}", t)
                this@WebSocketService.webSocket = null
                isConnecting = false
                scope.launch {
                    _isConnected.emit(false)
                    _events.emit(WebSocketEvent(
                        type = WebSocketEventType.ERROR,
                        data = mapOf("error" to t.message)
                    ))
                }
                // Auto-reconnect after delay
                reconnectAfterDelay()
            }
        })
    }

    /**
     * Disconnect from WebSocket.
     */
    fun disconnect() {
        Log.d(TAG, "Disconnecting WebSocket")
        webSocket?.close(1000, "App going to background")
        webSocket = null
        isConnecting = false
    }

    /**
     * Reconnect with stored token after a delay.
     */
    private fun reconnectAfterDelay() {
        token?.let { t ->
            scope.launch {
                kotlinx.coroutines.delay(5000) // 5 second delay
                if (webSocket == null && !isConnecting) {
                    Log.d(TAG, "Attempting reconnect...")
                    connect(t)
                }
            }
        }
    }

    /**
     * Parse JSON message and emit as WebSocketEvent.
     */
    private fun parseAndEmitEvent(json: String) {
        try {
            val obj = JSONObject(json)
            val typeStr = obj.optString("type", "")
            val jobId = obj.optString("job_id", null)
            val dataObj = obj.optJSONObject("data")

            val type = when (typeStr) {
                "job_created" -> {
                    NotificationHelper.incrementDashboardBadge()
                    WebSocketEventType.JOB_CREATED
                }
                "job_status_changed" -> {
                    NotificationHelper.incrementBookingsBadge()
                    WebSocketEventType.JOB_STATUS_CHANGED
                }
                "new_message" -> WebSocketEventType.NEW_MESSAGE
                "connected" -> WebSocketEventType.CONNECTED
                "error" -> WebSocketEventType.ERROR
                else -> {
                    Log.w(TAG, "Unknown event type: $typeStr")
                    return
                }
            }

            val data = mutableMapOf<String, Any?>()
            dataObj?.keys()?.forEach { key ->
                data[key] = dataObj.opt(key)
            }

            scope.launch {
                _events.emit(WebSocketEvent(type, jobId, data))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing WebSocket message: ${e.message}", e)
        }
    }
}
