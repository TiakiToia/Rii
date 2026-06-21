package com.remotehub.android.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "devices")
data class DeviceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String,       // DeviceType.name — stored as string for Room simplicity + forward compat
    val address: String,
    val room: String?,
    val iconKey: String?,
    val isFavorite: Boolean,
)
