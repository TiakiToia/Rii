package com.remotehub.android.domain.controller.controllers

import com.remotehub.android.domain.controller.RemoteController
import com.remotehub.android.domain.model.Device
import com.remotehub.android.domain.model.DeviceConnectionState
import com.remotehub.android.domain.model.RemoteCapability
import com.remotehub.android.domain.model.RemoteCommand
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject

/**
 * Real implementation against Roku's External Control Protocol (ECP) — plain
 * HTTP on port 8060, no SDK or auth needed on the local network. Reference:
 * Roku's "External Control API" developer docs.
 *
 * Protocol limitations are mapped honestly below rather than hidden:
 * - Power.On ("PowerOn" keypress) only works on Roku TV / soundbar hardware.
 *   Roku streaming players (Express, Stick, Ultra) fully power off and can't
 *   be woken over the network — there's no protocol-level workaround, so this
 *   will simply fail against a streaming player and the UI should treat that
 *   as expected, not a bug.
 * - "Play" is a single toggle key; Roku's own physical remote has no separate
 *   Pause button, so Media.Play and Media.Pause map to the same keypress.
 * - ECP only supports relative VolumeUp/VolumeDown — there's no absolute-level
 *   call, so Volume.SetLevel fails explicitly rather than silently no-op'ing.
 * - No track-skip keys exist in ECP, only Rev/Fwd (rewind/fast-forward).
 */
class RokuController @Inject constructor(
    private val httpClient: OkHttpClient,
) : RemoteController {

    private var baseUrl: String? = null

    override val capabilities: Set<RemoteCapability> = setOf(
        RemoteCapability.VOLUME,
        RemoteCapability.NAVIGATION,
        RemoteCapability.MEDIA_TRANSPORT,
        RemoteCapability.APP_LAUNCH,
        RemoteCapability.INPUT_SWITCH,
        RemoteCapability.POWER, // gated per-command — see class doc on Roku TV vs. streaming players
    )

    override suspend fun connect(device: Device): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "http://${device.address}:8060"
            httpClient.newCall(Request.Builder().url("$url/query/device-info").build())
                .execute().use { response ->
                    require(response.isSuccessful) {
                        "Roku at ${device.address} returned HTTP ${response.code}"
                    }
                }
            baseUrl = url
        }
    }

    override suspend fun send(command: RemoteCommand): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val base = baseUrl ?: error("Not connected — call connect() first")
            when (command) {
                is RemoteCommand.LaunchApp -> ecpPost("$base/launch/${command.appId}")
                is RemoteCommand.SwitchInput -> ecpPost("$base/keypress/Input${command.inputId}")
                is RemoteCommand.Volume.SetLevel ->
                    error("Roku ECP has no absolute volume call — only VolumeUp/VolumeDown keypresses")
                else -> ecpPost("$base/keypress/${command.toRokuKeyOrThrow()}")
            }
        }
    }

    /** Maps our protocol-neutral commands to Roku ECP key names, per the class doc's caveats. */
    private fun RemoteCommand.toRokuKeyOrThrow(): String = when (this) {
        RemoteCommand.Navigation.Up -> "Up"
        RemoteCommand.Navigation.Down -> "Down"
        RemoteCommand.Navigation.Left -> "Left"
        RemoteCommand.Navigation.Right -> "Right"
        RemoteCommand.Navigation.Select -> "Select"
        RemoteCommand.Navigation.Back -> "Back"
        RemoteCommand.Navigation.Home -> "Home"
        RemoteCommand.Navigation.Menu -> "Info" // closest equivalent: the * options button
        RemoteCommand.Media.Play -> "Play"      // also functions as Pause — see class doc
        RemoteCommand.Media.Pause -> "Play"
        RemoteCommand.Media.Rewind -> "Rev"
        RemoteCommand.Media.FastForward -> "Fwd"
        RemoteCommand.Media.Stop -> error("Roku ECP has no Stop key")
        RemoteCommand.Media.Next -> error("Roku ECP has no track-skip keys, only Rev/Fwd")
        RemoteCommand.Media.Previous -> error("Roku ECP has no track-skip keys, only Rev/Fwd")
        RemoteCommand.Volume.Up -> "VolumeUp"
        RemoteCommand.Volume.Down -> "VolumeDown"
        RemoteCommand.Volume.Mute -> "VolumeMute"
        RemoteCommand.Power.On -> "PowerOn"   // Roku TV / soundbar only, see class doc
        RemoteCommand.Power.Off -> "PowerOff"
        RemoteCommand.Power.Sleep -> "PowerOff"
        else -> error("Unhandled command for Roku: $this")
    }

    private fun ecpPost(url: String) {
        val response = httpClient.newCall(
            Request.Builder().url(url).post("".toRequestBody(null)).build()
        ).execute()
        response.use {
            require(it.isSuccessful) { "Roku command to $url failed: HTTP ${it.code}" }
        }
    }

    override fun observeState(): Flow<DeviceConnectionState> = flow {
        // ECP has no push/event channel, and per ARCHITECTURE.md §8 this app
        // never polls devices on a timer — so this reflects only the result of
        // the last connect() call, not continuously-live state. A manual
        // "still reachable" recheck (e.g. pull-to-refresh) can be added later
        // without violating the no-background-polling policy.
        emit(
            if (baseUrl != null) DeviceConnectionState.Connected(capabilities)
            else DeviceConnectionState.Disconnected
        )
    }

    override suspend fun disconnect() {
        baseUrl = null // ECP is stateless HTTP — nothing to tear down server-side
    }
}
