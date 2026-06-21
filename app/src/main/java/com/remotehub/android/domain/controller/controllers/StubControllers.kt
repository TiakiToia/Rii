package com.remotehub.android.domain.controller.controllers

import com.remotehub.android.domain.controller.RemoteController
import com.remotehub.android.domain.model.Device
import com.remotehub.android.domain.model.DeviceConnectionState
import com.remotehub.android.domain.model.RemoteCapability
import com.remotehub.android.domain.model.RemoteCommand
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/**
 * Deliberately left stubbed — see ARCHITECTURE.md §9, step 5.
 *
 * Unlike Chromecast (official Cast SDK) and Roku (documented ECP), the
 * protocol Android's own "Android TV Remote Control" app uses against
 * Google TV / Android TV devices is not publicly documented by Google. It's
 * been reverse-engineered by community projects (e.g. the `androidtvremote2`
 * Python library) as: mDNS advertisement under `_androidtvremote2._tcp`,
 * a one-time TLS pairing flow with an on-screen PIN, then key events sent as
 * length-prefixed protobuf messages over a persistent TLS socket on port 6466.
 *
 * That's enough to implement against, but it's worth a deliberate call before
 * investing real time: depending on an unofficial, reverse-engineered protocol
 * for a *production* feature carries real risk if Google changes it, versus
 * Roku's ECP and the Cast SDK, which are both stable and either documented or
 * officially supported.
 */
class AndroidTvController @Inject constructor() : RemoteController {

    override val capabilities: Set<RemoteCapability> = setOf(
        RemoteCapability.POWER,
        RemoteCapability.VOLUME,
        RemoteCapability.NAVIGATION,
        RemoteCapability.MEDIA_TRANSPORT,
        RemoteCapability.APP_LAUNCH,
        RemoteCapability.INPUT_SWITCH,
    )

    private val state = MutableStateFlow<DeviceConnectionState>(DeviceConnectionState.Disconnected)

    override suspend fun connect(device: Device): Result<Unit> =
        Result.failure(NotImplementedError("AndroidTvController: bind to TV Remote Service, see class doc"))

    override suspend fun send(command: RemoteCommand): Result<Unit> =
        Result.failure(NotImplementedError("AndroidTvController.send"))

    override fun observeState(): StateFlow<DeviceConnectionState> = state

    override suspend fun disconnect() {
        state.value = DeviceConnectionState.Disconnected
    }
}
