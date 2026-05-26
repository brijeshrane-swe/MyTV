package com.mrappmaker.mytv

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NetworkRemoteController @Inject constructor() {

    private val targetPort = 9091
    private var socket: DatagramSocket? = null

    init {
        try {
            socket = DatagramSocket()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun sendCommand(ipAddress: String, command: String) {
        withContext(Dispatchers.IO) {
            try {
                if (ipAddress.isBlank()) return@withContext
                val address = InetAddress.getByName(ipAddress)
                val buffer = command.toByteArray()
                val packet = DatagramPacket(buffer, buffer.size, address, targetPort)
                socket?.send(packet)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    suspend fun sendMouseMove(ipAddress: String, dx: Float, dy: Float) {
        sendCommand(ipAddress, "MOUSE_MOVE:${dx},${dy}")
    }

    suspend fun sendMouseClick(ipAddress: String) {
        sendCommand(ipAddress, "MOUSE_CLICK")
    }

    suspend fun sendScroll(ipAddress: String, amount: Int) {
        sendCommand(ipAddress, "SCROLL:${amount}")
    }

    suspend fun sendDpad(ipAddress: String, direction: String) {
        sendCommand(ipAddress, "DPAD:${direction}")
    }
}
