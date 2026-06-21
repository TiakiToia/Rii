package com.remotehub.android.domain.discovery

import com.google.android.gms.cast.framework.CastContext
import com.remotehub.android.domain.model.DeviceType
import com.remotehub.android.domain.model.DiscoveredDevice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Named

/**
 * Wraps Cast SDK / MediaRouter device scanning so Chromecast & Google TV
 * devices show up in the same discovery list as everything else, without the
 * UI needing to know two different scan mechanisms are running. The Cast SDK
 * manages its own scan lifecycle/battery behavior internally — we just observe it.
 *
 * TODO: replace this flow body with a real MediaRouter.Callback registered via
 * castContext.mergedSelector, mapping each MediaRouter.RouteInfo to a
 * DiscoveredDevice. Left minimal here since it requires a live Cast-enabled
 * network to verify against.
 */
class CastDiscoveryAdapter @Inject constructor(
    private val castContext: CastContext,
) : DeviceDiscoveryService {

    override fun startDiscovery(): Flow<List<DiscoveredDevice>> = flow {
        // TODO: emit real Cast routes here.
        emit(emptyList<DiscoveredDevice>())
    }

    override fun stopDiscovery() {
        // Cast SDK scan lifecycle is managed by MediaRouter callback registration,
        // tied to flow collection once the TODO above is implemented.
    }
}

/**
 * Merges all discovery sources into one de-duplicated list, so the device list
 * screen depends on a single DeviceDiscoveryService rather than juggling several.
 * Bind this as the unqualified DeviceDiscoveryService implementation in AppModule.
 */
class CompositeDiscoveryService @Inject constructor(
    @Named("mdns") private val mdns: DeviceDiscoveryService,
    @Named("cast") private val cast: DeviceDiscoveryService,
    @Named("ssdp") private val ssdp: DeviceDiscoveryService,
) : DeviceDiscoveryService {

    override fun startDiscovery(): Flow<List<DiscoveredDevice>> =
        combine(
            mdns.startDiscovery(),
            cast.startDiscovery(),
            ssdp.startDiscovery(),
        ) { mdnsList, castList, ssdpList ->
            (mdnsList + castList + ssdpList).distinctBy { it.address.ifEmpty { it.name } }
        }

    override fun stopDiscovery() {
        mdns.stopDiscovery()
        cast.stopDiscovery()
        ssdp.stopDiscovery()
    }
}
