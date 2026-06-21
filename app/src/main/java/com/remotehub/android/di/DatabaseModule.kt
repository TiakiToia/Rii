package com.remotehub.android.di

import android.content.Context
import androidx.room.Room
import com.remotehub.android.data.local.RemoteHubDatabase
import com.remotehub.android.data.local.dao.DeviceDao
import com.remotehub.android.data.local.dao.MacroDao
import com.remotehub.android.data.local.dao.RemoteDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): RemoteHubDatabase =
        Room.databaseBuilder(context, RemoteHubDatabase::class.java, RemoteHubDatabase.DATABASE_NAME)
            .build()

    @Provides
    fun provideDeviceDao(db: RemoteHubDatabase): DeviceDao = db.deviceDao()

    @Provides
    fun provideRemoteDao(db: RemoteHubDatabase): RemoteDao = db.remoteDao()

    @Provides
    fun provideMacroDao(db: RemoteHubDatabase): MacroDao = db.macroDao()
}
