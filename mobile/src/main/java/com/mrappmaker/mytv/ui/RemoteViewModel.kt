package com.mrappmaker.mytv.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrappmaker.mytv.NetworkRemoteController
import com.mrappmaker.mytv.SensorFusionProcessor
import com.mrappmaker.mytv.data.SettingsRepository
import com.mrappmaker.mytv.data.UdpService
import com.mrappmaker.mytv.data.WebsiteEntry
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.net.DatagramPacket
import java.net.DatagramSocket
import javax.inject.Inject

data class RemoteUiState(
    val tvIp: String = "192.168.0.200",
    val title: String = "Google",
    val url: String = "www.google.com",
    val isTrackpadMode: Boolean = true,
    val isMouseActive: Boolean = false,
    val websites: List<WebsiteEntry> = emptyList(),
    val isScrollActive: Boolean = false,
    val currentScreen: String = "remote" // "remote" or "settings"
)

@HiltViewModel
class RemoteViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val udpService: UdpService,
    private val networkRemoteController: NetworkRemoteController,
    private val sensorFusionProcessor: SensorFusionProcessor
) : ViewModel() {

    private val _uiState = MutableStateFlow(RemoteUiState())
    val uiState: StateFlow<RemoteUiState> = _uiState.asStateFlow()

    private var statusSocket: DatagramSocket? = null

    init {
        val ip = settingsRepository.getTvIp()
        val websites = settingsRepository.getWebsites()
        _uiState.value = _uiState.value.copy(
            tvIp = ip,
            websites = websites
        )
        
        sensorFusionProcessor.listener = object : SensorFusionProcessor.Listener {
            override fun onMouseDelta(dx: Int, dy: Int) {
                viewModelScope.launch {
                    networkRemoteController.sendMouseMove(_uiState.value.tvIp, dx.toFloat(), dy.toFloat())
                }
            }
        }

        startStatusListener()
        pingTv()
    }

    private fun startStatusListener() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                statusSocket = DatagramSocket(9092)
                val buffer = ByteArray(1024)
                while (true) {
                    val packet = DatagramPacket(buffer, buffer.size)
                    statusSocket?.receive(packet)
                    val msg = String(packet.data, 0, packet.length).trim()
                    if (msg.startsWith("STATUS:SCROLL_ACTIVE=")) {
                        val active = msg.removePrefix("STATUS:SCROLL_ACTIVE=").toBoolean()
                        _uiState.value = _uiState.value.copy(isScrollActive = active)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun pingTv() {
        viewModelScope.launch {
            networkRemoteController.sendCommand(_uiState.value.tvIp, "PING")
        }
    }

    fun navigateTo(screen: String) {
        _uiState.value = _uiState.value.copy(currentScreen = screen)
        if (screen == "remote") {
            pingTv()
        }
    }

    fun getIpOctets(): List<String> {
        val ip = _uiState.value.tvIp
        val octets = ip.split(".")
        return if (octets.size == 4) octets else listOf("192", "168", "0", "200")
    }

    fun updateIpOctet(index: Int, value: String) {
        val octets = getIpOctets().toMutableList()
        if (index in 0..3) {
            octets[index] = value
        }
        val newIp = octets.joinToString(".")
        _uiState.value = _uiState.value.copy(tvIp = newIp)
        settingsRepository.saveTvIp(newIp)
    }

    fun updateTitle(title: String) {
        _uiState.value = _uiState.value.copy(title = title)
    }

    fun updateUrl(url: String) {
        _uiState.value = _uiState.value.copy(url = url)
    }

    fun addLocalWebsite(title: String, url: String) {
        val list = _uiState.value.websites.toMutableList()
        val finalUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        val entry = WebsiteEntry(title, finalUrl)
        
        // Avoid duplicate URLs
        list.removeAll { it.url == finalUrl }
        list.add(0, entry)
        
        _uiState.value = _uiState.value.copy(websites = list)
        settingsRepository.saveWebsites(list)
        
        viewModelScope.launch {
            udpService.sendAddLink(_uiState.value.tvIp, title, finalUrl)
        }
    }

    fun deleteLocalWebsite(entry: WebsiteEntry) {
        val list = _uiState.value.websites.toMutableList()
        list.remove(entry)
        _uiState.value = _uiState.value.copy(websites = list)
        settingsRepository.saveWebsites(list)
        
        viewModelScope.launch {
            udpService.sendDeleteLink(_uiState.value.tvIp, entry.url)
        }
    }

    fun editLocalWebsite(oldEntry: WebsiteEntry, newTitle: String, newUrl: String) {
        val list = _uiState.value.websites.toMutableList()
        val index = list.indexOf(oldEntry)
        if (index != -1) {
            val finalNewUrl = if (newUrl.startsWith("http://") || newUrl.startsWith("https://")) newUrl else "https://$newUrl"
            val newEntry = WebsiteEntry(newTitle, finalNewUrl)
            list[index] = newEntry
            _uiState.value = _uiState.value.copy(websites = list)
            settingsRepository.saveWebsites(list)
            
            viewModelScope.launch {
                udpService.sendEditLink(_uiState.value.tvIp, oldEntry.url, newTitle, finalNewUrl)
            }
        }
    }

    fun openWebsiteOnTv(url: String) {
        viewModelScope.launch {
            udpService.sendOpenLink(_uiState.value.tvIp, url)
        }
    }

    fun toggleMouseMode() {
        val newState = !_uiState.value.isMouseActive
        _uiState.value = _uiState.value.copy(isMouseActive = newState)
        if (newState) {
            sensorFusionProcessor.start()
        } else {
            sensorFusionProcessor.stop()
        }
    }
    
    fun toggleTrackpadMode() {
        _uiState.value = _uiState.value.copy(isTrackpadMode = !_uiState.value.isTrackpadMode)
    }

    fun onTrackpadMove(dx: Float, dy: Float) {
        viewModelScope.launch {
            networkRemoteController.sendMouseMove(_uiState.value.tvIp, dx, dy)
        }
    }

    fun onTrackpadClick() {
        viewModelScope.launch {
            networkRemoteController.sendMouseClick(_uiState.value.tvIp)
        }
    }
    
    fun onDpadMove(dx: Int, dy: Int) {
        val direction = when {
            dy < 0 -> "UP"
            dy > 0 -> "DOWN"
            dx < 0 -> "LEFT"
            dx > 0 -> "RIGHT"
            else -> return
        }
        viewModelScope.launch {
            networkRemoteController.sendDpad(_uiState.value.tvIp, direction)
        }
    }
    
    fun onDpadClick() {
        viewModelScope.launch {
            networkRemoteController.sendDpad(_uiState.value.tvIp, "CENTER")
        }
    }
    
    fun onScroll(amount: Int) {
        viewModelScope.launch {
            networkRemoteController.sendScroll(_uiState.value.tvIp, amount)
        }
    }

    override fun onCleared() {
        super.onCleared()
        sensorFusionProcessor.stop()
        sensorFusionProcessor.listener = null
        try {
            statusSocket?.close()
        } catch (e: Exception) {}
    }
}
