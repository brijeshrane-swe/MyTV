package com.mrappmaker.mytv.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UdpService @Inject constructor() {

    suspend fun sendAddLink(ipAddress: String, title: String, url: String): Result<Unit> {
        return withContext(Dispatchers.IO) {
            try {
                val finalUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
                val address = InetAddress.getByName(ipAddress)
                val socket = DatagramSocket()
                val message = "ADD_LINK|$title|$finalUrl"
                val bytes = message.toByteArray()
                socket.send(DatagramPacket(bytes, bytes.size, address, 9999))
                socket.close()
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun sendDeleteLink(ipAddress: String, url: String): Result<Unit> {
        return withContext(Dispatchers.IO) {
            try {
                val address = InetAddress.getByName(ipAddress)
                val socket = DatagramSocket()
                val message = "DELETE_LINK|$url"
                val bytes = message.toByteArray()
                socket.send(DatagramPacket(bytes, bytes.size, address, 9999))
                socket.close()
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun sendEditLink(ipAddress: String, oldUrl: String, newTitle: String, newUrl: String): Result<Unit> {
        return withContext(Dispatchers.IO) {
            try {
                val finalNewUrl = if (newUrl.startsWith("http://") || newUrl.startsWith("https://")) newUrl else "https://$newUrl"
                val address = InetAddress.getByName(ipAddress)
                val socket = DatagramSocket()
                val message = "EDIT_LINK|$oldUrl|$newTitle|$finalNewUrl"
                val bytes = message.toByteArray()
                socket.send(DatagramPacket(bytes, bytes.size, address, 9999))
                socket.close()
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun sendOpenLink(ipAddress: String, url: String): Result<Unit> {
        return withContext(Dispatchers.IO) {
            try {
                val address = InetAddress.getByName(ipAddress)
                val socket = DatagramSocket()
                val message = "OPEN_LINK|$url"
                val bytes = message.toByteArray()
                socket.send(DatagramPacket(bytes, bytes.size, address, 9999))
                socket.close()
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
}
