package com.remotehub.android.domain.controller.controllers

import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManager
import com.google.android.gms.cast.framework.SessionManagerListener
import com.remotehub.android.domain.controller.RemoteController
import com.remotehub.android.domain.model.Device
import com.remotehub.android.domain.model.DeviceConnectionState
import com.remotehub.android.domain.model.RemoteCapability
import com.remotehub.android.domain.model.RemoteCommand
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject

/**
 * Reference RemoteController implementation, backed by the Google Cast SDK.
 * This is the adapter to copy when implementing AndroidTvController / RokuController
 * for real — the shape (connect/send/observeState/disconnect) stays identical;
 * only the protocol calls inside each method change.
 */
class ChromecastController @Inject constructor(
    private val castContext: CastContext,
) : RemoteController {

    private val sessionManager: SessionManager get() = castContext.sessionManager
    private var session: CastSession? = null

    override val capabilities: Set<RemoteCapability> = setOf(
        RemoteCapability.POWER,
        RemoteCapability.VOLUME,
        RemoteCapability.MEDIA_TRANSPORT,
        RemoteCapability.APP_LAUNCH,
        // Chromecast has no physical navigation pad / D-pad concept; Google TV
        // devices do, and would be handled by a separate GoogleTvController that
        // additionally implements the Android TV Remote Service binding.
    )

    override suspend fun connect(device: Device): Result<Unit> = runCatching {
        // Real implementation: resolve the CastDevice for `device.address`, call
        // sessionManager.startSession(castDevice) and await the SessionManagerListener
        // onSessionStarted callback before returning. Stubbed here:
        session = sessionManager.currentCastSession
        requireNotNull(session) { "No active Cast session for ${device.name}" }
    }

    override suspend fun send(command: RemoteCommand): Result<Unit> = runCatching {
        val remoteMediaClient = session?.remoteMediaClient
            ?: error("Not connected")

        when (command) {
            is RemoteCommand.Media.Play -> remoteMediaClient.play()
            is RemoteCommand.Media.Pause -> remoteMediaClient.pause()
            is RemoteCommand.Media.Stop -> remoteMediaClient.stop()
            is RemoteCommand.Media.Next -> remoteMediaClient.queueNext(null)
            is RemoteCommand.Media.Previous -> remoteMediaClient.queuePrev(null)
            is RemoteCommand.Volume.SetLevel ->
                session?.volume = command.level / 100.0
            is RemoteCommand.Volume.Mute -> session?.isMute = true
            is RemoteCommand.Volume.Up ->
                session?.let { it.volume = (it.volume + 0.05).coerceAtMost(1.0) }
            is RemoteCommand.Volume.Down ->
                session?.let { it.volume = (it.volume - 0.05).coerceAtLeast(0.0) }
            is RemoteCommand.Power.Off -> sessionManager.endCurrentSession(true)
            is RemoteCommand.LaunchApp ->
                error("App launch requires a CastMediaControlIntent per-app; TODO map appId -> namespace")
            else -> error("${command::class.simpleName} is not supported by Chromecast")
        }
    }

    override fun observeState(): Flow<DeviceConnectionState> = callbackFlow {
        val listener = object : SessionManagerListener<CastSession> {
            override fun onSessionStarted(s: CastSession, sessionId: String) {
                session = s
                trySend(DeviceConnectionState.Connected(capabilities))
            }
            override fun onSessionEnded(s: CastSession, error: Int) {
                trySend(DeviceConnectionState.Disconnected)
            }
            override fun onSessionResumed(s: CastSession, wasSuspended: Boolean) {
                session = s
                trySend(DeviceConnectionState.Connected(capabilities))
            }
            override fun onSessionStartFailed(s: CastSession, error: Int) {
                trySend(DeviceConnectionState.Error("Cast session failed to start: $error"))
            }
            override fun onSessionSuspended(s: CastSession, reason: Int) {}
            override fun onSessionResumeFailed(s: CastSession, error: Int) {}
            override fun onSessionStarting(s: CastSession) {}
            override fun onSessionEnding(s: CastSession) {}
            override fun onSessionResuming(s: CastSession, sessionId: String) {}
        }
        sessionManager.addSessionManagerListener(listener, CastSession::class.java)
        awaitClose { sessionManager.removeSessionManagerListener(listener, CastSession::class.java) }
    }

    override suspend fun disconnect() {
        sessionManager.endCurrentSession(true)
        session = null
    }
}
