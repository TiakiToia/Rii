package com.remotehub.android.domain.repository

import com.remotehub.android.domain.model.Device
import kotlinx.coroutines.flow.Flow

interface DeviceRepository {
    fun observeDevices(): Flow<List<Device>>
    suspend fun getDevice(id: String): Device?
    suspend fun saveDevice(device: Device)
    suspend fun deleteDevice(device: Device)
}
