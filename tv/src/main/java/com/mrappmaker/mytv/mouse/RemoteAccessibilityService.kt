package com.mrappmaker.mytv.mouse

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.*
import java.net.DatagramPacket
import java.net.DatagramSocket
import kotlin.math.max
import kotlin.math.min

class RemoteAccessibilityService : AccessibilityService() {

    private val targetPort = 9091
    private var udpSocket: DatagramSocket? = null
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private lateinit var windowManager: WindowManager
    private var cursorView: View? = null
    private var cursorLayoutParams: WindowManager.LayoutParams? = null

    private var cursorX = 500f
    private var cursorY = 500f
    private var screenWidth = 1920
    private var screenHeight = 1080

    private var lastClientIp: String? = null
    private var lastScrollActiveState: Boolean? = null

    inner class CursorView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.RED
            alpha = 128 // 50% transparent circular cursor
            style = Paint.Style.FILL
        }
        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            alpha = 180
            strokeWidth = 3f
            style = Paint.Style.STROKE
        }
        private var scale = 1.0f
        
        fun animateClick() {
            CoroutineScope(Dispatchers.Main).launch {
                val steps = 4
                // Shrink
                for (i in 1..steps) {
                    scale = 1.0f - (i * 0.08f)
                    invalidate()
                    delay(15)
                }
                // Snap back
                for (i in 1..steps) {
                    scale = 0.68f + (i * 0.08f)
                    invalidate()
                    delay(15)
                }
                scale = 1.0f
                invalidate()
            }
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            val radius = (width / 3f) * scale
            
            // Draw central transparent circle
            canvas.drawCircle(cx, cy, radius, paint)
            // Draw border ring for sleek premium contrast
            canvas.drawCircle(cx, cy, radius, ringPaint)
        }
    }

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

        cursorView = CursorView(this)

        cursorLayoutParams = WindowManager.LayoutParams(
            80,
            80,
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
                    
                    // Track mobile client's IP dynamically
                    lastClientIp = packet.address.hostAddress
                    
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
                    command == "PING" -> {
                        sendStatusToClient(lastScrollActiveState ?: false)
                    }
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
        // Trigger transparent circular cursor click animation
        (cursorView as? CursorView)?.animateClick()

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

    private fun sendStatusToClient(scrollActive: Boolean) {
        val ip = lastClientIp ?: return
        serviceScope.launch {
            try {
                val socket = DatagramSocket()
                val message = "STATUS:SCROLL_ACTIVE=$scrollActive"
                val bytes = message.toByteArray()
                val address = java.net.InetAddress.getByName(ip)
                socket.send(DatagramPacket(bytes, bytes.size, address, 9092))
                socket.close()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun updateScrollStatus(scrollActive: Boolean) {
        if (scrollActive != lastScrollActiveState) {
            lastScrollActiveState = scrollActive
            sendStatusToClient(scrollActive)
        }
    }

    private fun checkScrollable(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false
        if (node.isScrollable) return true
        
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (child.isScrollable) {
                child.recycle()
                return true
            }
            val childHasScrollable = checkScrollable(child)
            child.recycle()
            if (childHasScrollable) return true
        }
        return false
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                serviceScope.launch {
                    val root = rootInActiveWindow
                    val pkgName = event.packageName?.toString() ?: ""
                    val isBrowser = pkgName.contains("browser", ignoreCase = true) ||
                                    pkgName.contains("chrome", ignoreCase = true) ||
                                    pkgName.contains("mytv", ignoreCase = true)
                                    
                    val hasScrollable = if (root != null) {
                        val result = checkScrollable(root)
                        root.recycle()
                        result
                    } else false
                    
                    val active = hasScrollable || isBrowser
                    withContext(Dispatchers.Main) {
                        updateScrollStatus(active)
                    }
                }
            }
        }
    }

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
