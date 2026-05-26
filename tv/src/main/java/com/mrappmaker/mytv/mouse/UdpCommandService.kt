package com.mrappmaker.mytv.mouse

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.net.DatagramPacket
import java.net.DatagramSocket

/**
 * UDP Command Service — listens for data commands from the mobile app.
 *
 * This service handles ONLY non-mouse commands (e.g., ADD_LINK).
 * Mouse/cursor movement is handled entirely by Bluetooth HID at the OS level.
 *
 * Protocol: UDP on port 9999
 * Message format: "COMMAND_TYPE|param1|param2|..."
 *
 * Supported commands:
 *   ADD_LINK|title|url   — adds a website entry to the TV database
 */
class UdpCommandService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var socket: DatagramSocket? = null
    private var isRunning = true

    companion object {
        private const val TAG = "UdpCommandService"
        private const val PORT = 9999

        private val _remoteCommands = MutableSharedFlow<RemoteCommand>(extraBufferCapacity = 10)
        val remoteCommands: SharedFlow<RemoteCommand> = _remoteCommands.asSharedFlow()
    }

    sealed class RemoteCommand {
        data class AddLink(val title: String, val url: String) : RemoteCommand()
        data class DeleteLink(val url: String) : RemoteCommand()
        data class EditLink(val oldUrl: String, val newTitle: String, val newUrl: String) : RemoteCommand()
        data class OpenLink(val url: String) : RemoteCommand()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startListening()
    }

    private fun startListening() {
        serviceScope.launch {
            try {
                socket = DatagramSocket(PORT).apply { receiveBufferSize = 1024 * 64 }
                val buffer = ByteArray(1024)
                Log.i(TAG, "Listening for commands on UDP port $PORT")

                while (isRunning && isActive) {
                    val packet = DatagramPacket(buffer, buffer.size)
                    socket?.receive(packet)
                    val message = String(packet.data, 0, packet.length)
                    parseAndProcess(message)
                }
            } catch (e: Exception) {
                if (isRunning) {
                    Log.e(TAG, "UDP listener error", e)
                }
            }
        }
    }

    /**
     * Parse incoming UDP messages.
     *
     * Format: "ADD_LINK|title|url"
     * We split with limit=3 so that URLs containing '|' are not broken.
     */
    private fun parseAndProcess(message: String) {
        try {
            val parts = message.split("|", limit = 3)
            if (parts.isEmpty()) return

            when (parts[0]) {
                "ADD_LINK" -> {
                    if (parts.size >= 3) {
                        val title = parts[1]
                        val url = parts[2]
                        Log.i(TAG, "Received ADD_LINK: title=$title, url=$url")
                        _remoteCommands.tryEmit(RemoteCommand.AddLink(title, url))
                    } else {
                        Log.w(TAG, "ADD_LINK: insufficient parts (${parts.size})")
                    }
                }
                "DELETE_LINK" -> {
                    if (parts.size >= 2) {
                        val url = parts[1]
                        Log.i(TAG, "Received DELETE_LINK: url=$url")
                        _remoteCommands.tryEmit(RemoteCommand.DeleteLink(url))
                    }
                }
                "EDIT_LINK" -> {
                    if (parts.size >= 4) {
                        val oldUrl = parts[1]
                        val newTitle = parts[2]
                        val newUrl = parts[3]
                        Log.i(TAG, "Received EDIT_LINK: oldUrl=$oldUrl, newTitle=$newTitle, newUrl=$newUrl")
                        _remoteCommands.tryEmit(RemoteCommand.EditLink(oldUrl, newTitle, newUrl))
                    }
                }
                "OPEN_LINK" -> {
                    if (parts.size >= 2) {
                        val url = parts[1]
                        Log.i(TAG, "Received OPEN_LINK: url=$url")
                        _remoteCommands.tryEmit(RemoteCommand.OpenLink(url))
                    }
                }
                else -> {
                    Log.d(TAG, "Unknown command: ${parts[0]}")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing message: $message", e)
        }
    }

    override fun onDestroy() {
        isRunning = false
        socket?.close()
        serviceScope.cancel()
        Log.i(TAG, "Service destroyed")
        super.onDestroy()
    }
}
