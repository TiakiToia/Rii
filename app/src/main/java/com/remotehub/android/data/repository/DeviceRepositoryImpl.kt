package com.remotehub.android.data.repository

import com.remotehub.android.data.local.dao.DeviceDao
import com.remotehub.android.data.local.entities.DeviceEntity
import com.remotehub.android.domain.model.Device
import com.remotehub.android.domain.model.DeviceType
import com.remotehub.android.domain.repository.DeviceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Translates between DeviceEntity (Room) and Device (domain). This mapping
 * boundary is why presentation/domain never import androidx.room.* — swapping
 * persistence later only touches this file.
 */
class DeviceRepositoryImpl @Inject constructor(
    private val deviceDao: DeviceDao,
) : DeviceRepository {

    override fun observeDevices(): Flow<List<Device>> =
        deviceDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getDevice(id: String): Device? =
        deviceDao.getById(id)?.toDomain()

    override suspend fun saveDevice(device: Device) =
        deviceDao.upsert(device.toEntity())

    override suspend fun deleteDevice(device: Device) =
        deviceDao.delete(device.toEntity())

    private fun DeviceEntity.toDomain() = Device(
        id = id,
        name = name,
        type = DeviceType.valueOf(type),
        address = address,
        room = room,
        iconKey = iconKey,
        isFavorite = isFavorite,
    )

    private fun Device.toEntity() = DeviceEntity(
        id = id,
        name = name,
        type = type.name,
        address = address,
        room = room,
        iconKey = iconKey,
        isFavorite = isFavorite,
    )
}
