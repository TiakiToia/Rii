package com.remotehub.android.domain.discovery

import com.remotehub.android.domain.model.DiscoveredDevice
import kotlinx.coroutines.flow.Flow

/**
 * Abstraction over "find devices on the network." Implementations are composed,
 * not branched on, so a single discovery screen sees one merged list regardless
 * of how many underlying protocols (mDNS, Cast SDK scanning, SSDP for Roku) are
 * involved. See ARCHITECTURE.md §4.
 */
interface DeviceDiscoveryService {
    /** Emits the current best-known list of discovered devices; starts scanning on collection. */
    fun startDiscovery(): Flow<List<DiscoveredDevice>>
    fun stopDiscovery()
}
