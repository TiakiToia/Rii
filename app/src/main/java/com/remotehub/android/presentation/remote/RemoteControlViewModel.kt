package com.remotehub.android.presentation.remote

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.remotehub.android.domain.controller.RemoteControllerFactory
import com.remotehub.android.domain.model.DeviceConnectionState
import com.remotehub.android.domain.model.RemoteCommand
import com.remotehub.android.domain.repository.DeviceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RemoteControlViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val deviceRepository: DeviceRepository,
    private val controllerFactory: RemoteControllerFactory,
) : ViewModel() {

    private val deviceId: String = checkNotNull(savedStateHandle["deviceId"]) {
        "RemoteControlViewModel requires a deviceId nav argument"
    }

    private val _connectionState =
        MutableStateFlow<DeviceConnectionState>(DeviceConnectionState.Connecting)
    val connectionState: StateFlow<DeviceConnectionState> = _connectionState.asStateFlow()

    init {
        viewModelScope.launch {
            val device = deviceRepository.getDevice(deviceId)
            if (device == null) {
                _connectionState.value = DeviceConnectionState.Error("Device not found")
                return@launch
            }
            val controller = controllerFactory.controllerFor(device.type)
            launch {
                controller.observeState().collect { _connectionState.value = it }
            }
            controller.connect(device).onFailure { e ->
                _connectionState.value = DeviceConnectionState.Error(e.message ?: "Connection failed")
            }
        }
    }

    fun send(command: RemoteCommand) {
        viewModelScope.launch {
            val device = deviceRepository.getDevice(deviceId) ?: return@launch
            controllerFactory.controllerFor(device.type).send(command)
                .onFailure { e ->
                    // Surfaced via connectionState rather than a separate error channel,
                    // since a failed send on a flaky connection usually means reconnect.
                    _connectionState.value = DeviceConnectionState.Error(e.message ?: "Command failed")
                }
        }
    }

    override fun onCleared() {
        // NOTE: viewModelScope is cancelled shortly after onCleared() returns, so a
        // disconnect() launched here can be cut off mid-flight. For a real release,
        // inject a process-scoped CoroutineScope (e.g. via an @ApplicationScope
        // qualifier) for cleanup work that must survive the ViewModel's own scope.
        viewModelScope.launch {
            val device = deviceRepository.getDevice(deviceId) ?: return@launch
            controllerFactory.controllerFor(device.type).disconnect()
        }
    }
}
