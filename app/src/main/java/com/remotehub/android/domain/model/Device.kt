package com.remotehub.android.domain.model

/**
 * Plain domain model for a device the user can control. Never exposed outside
 * domain/presentation — data layer maps DeviceEntity <-> Device.
 */
data class Device(
    val id: String,
    val name: String,
    val type: DeviceType,
    val address: String,       // IP address or platform-specific identifier (e.g. Cast device ID)
    val room: String? = null,
    val iconKey: String? = null,
    val isFavorite: Boolean = false,
)

enum class DeviceType {
    CHROMECAST,
    GOOGLE_TV,
    ANDROID_TV,
    SAMSUNG_TV,
    LG_TV,
    ROKU,
    FIRE_TV,
    NVIDIA_SHIELD,
    PROJECTOR,
    AV_RECEIVER,
    GENERIC_SMART_HOME,
}

/** Result of an active or attempted connection to a device. */
sealed interface DeviceConnectionState {
    data object Disconnected : DeviceConnectionState
    data object Connecting : DeviceConnectionState
    data class Connected(val capabilities: Set<RemoteCapability>) : DeviceConnectionState
    data class Error(val message: String) : DeviceConnectionState
}

/** A device discovered on the network but not yet saved by the user. */
data class DiscoveredDevice(
    val name: String,
    val type: DeviceType,
    val address: String,
    val isReachable: Boolean,
)
