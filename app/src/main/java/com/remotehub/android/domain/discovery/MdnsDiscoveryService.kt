package com.remotehub.android.domain.discovery

import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.remotehub.android.domain.model.DeviceType
import com.remotehub.android.domain.model.DiscoveredDevice
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject

/**
 * Generic mDNS/Bonjour discovery via Android's NsdManager. Covers devices that
 * advertise standard service types (AV receivers, generic smart-home gear,
 * some projectors) but NOT Chromecast (handled by CastDiscoveryAdapter, which
 * rides the Cast SDK's own MediaRouter scan) or Roku (SSDP, not mDNS — see
 * StubControllers.kt RokuController doc).
 *
 * Lifecycle: registerServiceInfoListener only while collected, unregistered in
 * awaitClose — this is what keeps discovery from running while the app is
 * backgrounded (ARCHITECTURE.md §8, battery policy).
 */
class MdnsDiscoveryService @Inject constructor(
    private val nsdManager: NsdManager,
) : DeviceDiscoveryService {

    private val serviceType = "_googlecast._tcp." // example; real impl scans multiple service types

    override fun startDiscovery(): Flow<List<DiscoveredDevice>> = callbackFlow {
        val found = MutableStateFlow<List<DiscoveredDevice>>(emptyList())

        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) {}
            override fun onServiceFound(service: NsdServiceInfo) {
                // TODO: nsdManager.resolveService(...) to get the real IP before
                // emitting; service.serviceName alone isn't enough to control anything.
                val device = DiscoveredDevice(
                    name = service.serviceName,
                    type = DeviceType.GENERIC_SMART_HOME,
                    address = "", // filled in after resolveService callback
                    isReachable = true,
                )
                found.value = found.value + device
                trySend(found.value)
            }
            override fun onServiceLost(service: NsdServiceInfo) {
                found.value = found.value.filterNot { it.name == service.serviceName }
                trySend(found.value)
            }
            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                close()
            }
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
        }

        nsdManager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
        awaitClose { nsdManager.stopServiceDiscovery(listener) }
    }

    override fun stopDiscovery() {
        // No-op: lifecycle is tied to flow collection via awaitClose above.
        // Kept as an explicit method so callers have an obvious way to stop
        // discovery without needing to know it's flow-scoped internally.
    }
}
