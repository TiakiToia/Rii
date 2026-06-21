package com.remotehub.android.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.remotehub.android.data.local.dao.DeviceDao
import com.remotehub.android.data.local.dao.MacroDao
import com.remotehub.android.data.local.dao.RemoteDao
import com.remotehub.android.data.local.entities.CustomButtonEntity
import com.remotehub.android.data.local.entities.DeviceEntity
import com.remotehub.android.data.local.entities.MacroEntity
import com.remotehub.android.data.local.entities.MacroStepEntity
import com.remotehub.android.data.local.entities.RemoteEntity

@Database(
    entities = [
        DeviceEntity::class,
        RemoteEntity::class,
        MacroEntity::class,
        MacroStepEntity::class,
        CustomButtonEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class RemoteHubDatabase : RoomDatabase() {
    abstract fun deviceDao(): DeviceDao
    abstract fun remoteDao(): RemoteDao
    abstract fun macroDao(): MacroDao

    companion object {
        const val DATABASE_NAME = "remote_hub.db"
    }
}
