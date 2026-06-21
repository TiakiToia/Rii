package com.remotehub.android.di

import android.content.Context
import android.net.nsd.NsdManager
import com.google.android.gms.cast.framework.CastContext
import com.remotehub.android.data.repository.DeviceRepositoryImpl
import com.remotehub.android.domain.discovery.CastDiscoveryAdapter
import com.remotehub.android.domain.discovery.CompositeDiscoveryService
import com.remotehub.android.domain.discovery.DeviceDiscoveryService
import com.remotehub.android.domain.discovery.MdnsDiscoveryService
import com.remotehub.android.domain.discovery.SsdpDiscoveryService
import com.remotehub.android.domain.repository.DeviceRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds
    abstract fun bindDeviceRepository(impl: DeviceRepositoryImpl): DeviceRepository

    @Binds
    @Named("mdns")
    abstract fun bindMdnsDiscovery(impl: MdnsDiscoveryService): DeviceDiscoveryService

    @Binds
    @Named("cast")
    abstract fun bindCastDiscovery(impl: CastDiscoveryAdapter): DeviceDiscoveryService

    @Binds
    @Named("ssdp")
    abstract fun bindSsdpDiscovery(impl: SsdpDiscoveryService): DeviceDiscoveryService

    companion object {
        @Provides
        @Singleton
        fun provideNsdManager(@ApplicationContext context: Context): NsdManager =
            context.getSystemService(Context.NSD_SERVICE) as NsdManager

        @Provides
        @Singleton
        fun provideCastContext(@ApplicationContext context: Context): CastContext =
            CastContext.getSharedInstance(context)

        @Provides
        @Singleton
        fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            // Short timeouts — these are local-network calls to devices a few
            // feet away, not general internet requests; a slow/unreachable
            // device should fail fast rather than hang the remote screen.
            .connectTimeout(2, TimeUnit.SECONDS)
            .readTimeout(3, TimeUnit.SECONDS)
            .build()

        @Provides
        @Singleton
        fun provideCompositeDiscoveryService(
            @Named("mdns") mdns: DeviceDiscoveryService,
            @Named("cast") cast: DeviceDiscoveryService,
            @Named("ssdp") ssdp: DeviceDiscoveryService,
        ): DeviceDiscoveryService = CompositeDiscoveryService(mdns, cast, ssdp)
    }
}
