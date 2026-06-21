package com.remotehub.android.presentation.devicelist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.remotehub.android.domain.discovery.DeviceDiscoveryService
import com.remotehub.android.domain.model.Device
import com.remotehub.android.domain.model.DiscoveredDevice
import com.remotehub.android.domain.repository.DeviceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DeviceListUiState(
    val savedDevices: List<Device> = emptyList(),
    val discoveredDevices: List<DiscoveredDevice> = emptyList(),
    val isScanning: Boolean = false,
)

@HiltViewModel
class DeviceListViewModel @Inject constructor(
    private val deviceRepository: DeviceRepository,
    private val discoveryService: DeviceDiscoveryService,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DeviceListUiState())
    val uiState: StateFlow<DeviceListUiState> = _uiState.asStateFlow()

    init {
        // Saved devices observed for the lifetime of the screen; discovery is
        // started explicitly via startScan() so it doesn't run unnecessarily
        // (ARCHITECTURE.md §8 — discovery is opt-in per visit, not continuous).
        viewModelScope.launch {
            deviceRepository.observeDevices().collect { devices ->
                _uiState.value = _uiState.value.copy(savedDevices = devices)
            }
        }
    }

    fun startScan() {
        _uiState.value = _uiState.value.copy(isScanning = true)
        viewModelScope.launch {
            discoveryService.startDiscovery().collect { discovered ->
                _uiState.value = _uiState.value.copy(discoveredDevices = discovered)
            }
        }
    }

    fun stopScan() {
        discoveryService.stopDiscovery()
        _uiState.value = _uiState.value.copy(isScanning = false)
    }

    fun saveDiscoveredDevice(discovered: DiscoveredDevice, room: String? = null) {
        viewModelScope.launch {
            deviceRepository.saveDevice(
                Device(
                    id = discovered.address.ifEmpty { discovered.name },
                    name = discovered.name,
                    type = discovered.type,
                    address = discovered.address,
                    room = room,
                )
            )
        }
    }
}
