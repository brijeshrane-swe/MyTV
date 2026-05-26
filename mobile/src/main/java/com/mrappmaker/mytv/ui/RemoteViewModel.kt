package com.mrappmaker.mytv.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrappmaker.mytv.NetworkRemoteController
import com.mrappmaker.mytv.SensorFusionProcessor
import com.mrappmaker.mytv.data.SettingsRepository
import com.mrappmaker.mytv.data.UdpService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RemoteUiState(
    val tvIp: String = "192.168.0.200",
    val title: String = "Google",
    val url: String = "www.google.com",
    val isTrackpadMode: Boolean = true,
    val isMouseActive: Boolean = false,
    val connectionState: ConnectionState = ConnectionState.CONNECTED
)

enum class ConnectionState {
    DISCONNECTED,
    REGISTERING,
    WAITING_CONNECTION,
    CONNECTED
}

@HiltViewModel
class RemoteViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val udpService: UdpService,
    private val networkRemoteController: NetworkRemoteController,
    private val sensorFusionProcessor: SensorFusionProcessor
) : ViewModel() {

    private val _uiState = MutableStateFlow(RemoteUiState())
    val uiState: StateFlow<RemoteUiState> = _uiState.asStateFlow()

    init {
        val ip = settingsRepository.getTvIp()
        _uiState.value = _uiState.value.copy(tvIp = ip)
        
        sensorFusionProcessor.listener = object : SensorFusionProcessor.Listener {
            override fun onMouseDelta(dx: Int, dy: Int) {
                viewModelScope.launch {
                    networkRemoteController.sendMouseMove(_uiState.value.tvIp, dx.toFloat(), dy.toFloat())
                }
            }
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

    fun sendLink() {
        val state = _uiState.value
        viewModelScope.launch {
            udpService.sendAddLink(state.tvIp, state.title, state.url)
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
    }
}
