package com.remotehub.android.domain.controller

import com.remotehub.android.domain.model.Device
import com.remotehub.android.domain.model.DeviceConnectionState
import com.remotehub.android.domain.model.RemoteCapability
import com.remotehub.android.domain.model.RemoteCommand
import kotlinx.coroutines.flow.Flow

/**
 * Single abstraction every supported device protocol implements. Nothing above
 * this layer (UI, macro engine) knows or cares whether `send()` ends up as a
 * Cast SDK call, an Android TV Remote Service binding, or a Roku ECP HTTP POST.
 *
 * Adding a new device type = writing one new implementation of this interface
 * and registering it in RemoteControllerFactory. See ARCHITECTURE.md §3.
 */
interface RemoteController {

    /** What this device supports; UI uses this to hide irrelevant controls. */
    val capabilities: Set<RemoteCapability>

    suspend fun connect(device: Device): Result<Unit>

    suspend fun send(command: RemoteCommand): Result<Unit>

    /** Hot stream of connection state, e.g. to reflect a TV going to sleep. */
    fun observeState(): Flow<DeviceConnectionState>

    suspend fun disconnect()
}
