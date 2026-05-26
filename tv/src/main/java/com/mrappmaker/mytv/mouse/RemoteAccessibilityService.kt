package com.mrappmaker.mytv.mouse

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.ImageView
import kotlinx.coroutines.*
import java.net.DatagramPacket
import java.net.DatagramSocket
import kotlin.math.max
import kotlin.math.min

class RemoteAccessibilityService : AccessibilityService() {

    private val targetPort = 9091
    private var udpSocket: DatagramSocket? = null
    private val serviceScope = CoroutineScope(Dispatchers.IO + Job())

    private lateinit var windowManager: WindowManager
    private var cursorView: ImageView? = null
    private var cursorLayoutParams: WindowManager.LayoutParams? = null

    private var cursorX = 500f
    private var cursorY = 500f
    private var screenWidth = 1920
    private var screenHeight = 1080

    override fun onServiceConnected() {
        super.onServiceConnected()
        setupCursor()
        startUdpServer()
    }

    private fun setupCursor() {
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()
        windowManager.defaultDisplay.getMetrics(metrics)
        screenWidth = metrics.widthPixels
        screenHeight = metrics.heightPixels
        cursorX = screenWidth / 2f
        cursorY = screenHeight / 2f

        cursorView = ImageView(this).apply {
            // Draw a simple red circle as a cursor for now
            setImageResource(android.R.drawable.presence_online) // Built-in icon
            setColorFilter(Color.RED)
        }

        cursorLayoutParams = WindowManager.LayoutParams(
            64,
            64,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = cursorX.toInt()
            y = cursorY.toInt()
        }

        try {
            windowManager.addView(cursorView, cursorLayoutParams)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun startUdpServer() {
        serviceScope.launch {
            try {
                udpSocket = DatagramSocket(targetPort)
                val buffer = ByteArray(1024)
                while (isActive) {
                    val packet = DatagramPacket(buffer, buffer.size)
                    udpSocket?.receive(packet)
                    val command = String(packet.data, 0, packet.length).trim()
                    handleCommand(command)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private suspend fun handleCommand(command: String) {
        withContext(Dispatchers.Main) {
            try {
                when {
                    command.startsWith("MOUSE_MOVE:") -> {
                        val parts = command.removePrefix("MOUSE_MOVE:").split(",")
                        if (parts.size == 2) {
                            val dx = parts[0].toFloat()
                            val dy = parts[1].toFloat()
                            updateCursorPosition(dx, dy)
                        }
                    }
                    command == "MOUSE_CLICK" -> {
                        performClick()
                    }
                    command.startsWith("SCROLL:") -> {
                        val amount = command.removePrefix("SCROLL:").toInt()
                        performScroll(amount)
                    }
                    command.startsWith("DPAD:") -> {
                        val direction = command.removePrefix("DPAD:")
                        performDpadSwipe(direction)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun updateCursorPosition(dx: Float, dy: Float) {
        cursorX = min(max(0f, cursorX + dx * 2f), screenWidth.toFloat())
        cursorY = min(max(0f, cursorY + dy * 2f), screenHeight.toFloat())

        cursorLayoutParams?.x = cursorX.toInt()
        cursorLayoutParams?.y = cursorY.toInt()
        try {
            windowManager.updateViewLayout(cursorView, cursorLayoutParams)
        } catch (e: Exception) {}
    }

    private fun performClick() {
        val path = Path().apply {
            moveTo(cursorX, cursorY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 50))
            .build()
        dispatchGesture(gesture, null, null)
    }

    private fun performScroll(amount: Int) {
        val path = Path().apply {
            moveTo(cursorX, cursorY)
            lineTo(cursorX, cursorY - (amount * 200f))
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 300))
            .build()
        dispatchGesture(gesture, null, null)
    }

    private fun performDpadSwipe(direction: String) {
        val startX = screenWidth / 2f
        val startY = screenHeight / 2f
        var endX = startX
        var endY = startY
        val swipeDist = 300f

        when (direction) {
            "UP" -> endY -= swipeDist
            "DOWN" -> endY += swipeDist
            "LEFT" -> endX -= swipeDist
            "RIGHT" -> endX += swipeDist
            "CENTER" -> {
                performClick()
                return
            }
        }

        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 150))
            .build()
        dispatchGesture(gesture, null, null)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        udpSocket?.close()
        if (cursorView != null) {
            try {
                windowManager.removeView(cursorView)
            } catch (e: Exception) {}
        }
    }
}
