package com.remotehub.android.domain.model

/**
 * What a given RemoteController/device supports. The UI uses this to show only
 * relevant button groups instead of dead controls — see ARCHITECTURE.md §3.
 */
enum class RemoteCapability {
    POWER,
    VOLUME,
    NAVIGATION,
    MEDIA_TRANSPORT,
    APP_LAUNCH,
    INPUT_SWITCH,
}

/**
 * Every button press / macro step resolves to one of these before being handed
 * to a RemoteController. Keeping this a closed sealed type (rather than a raw
 * string command) means new controllers can't silently support commands the UI
 * never offers, and the macro engine can validate steps without protocol knowledge.
 */
sealed interface RemoteCommand {
    sealed interface Navigation : RemoteCommand {
        data object Up : Navigation
        data object Down : Navigation
        data object Left : Navigation
        data object Right : Navigation
        data object Select : Navigation
        data object Back : Navigation
        data object Home : Navigation
        data object Menu : Navigation
    }

    sealed interface Media : RemoteCommand {
        data object Play : Media
        data object Pause : Media
        data object Stop : Media
        data object Next : Media
        data object Previous : Media
        data object Rewind : Media
        data object FastForward : Media
    }

    sealed interface Volume : RemoteCommand {
        data object Up : Volume
        data object Down : Volume
        data object Mute : Volume
        data class SetLevel(val level: Int) : Volume // 0-100
    }

    sealed interface Power : RemoteCommand {
        data object On : Power
        data object Off : Power
        data object Sleep : Power
    }

    data class SwitchInput(val inputId: String) : RemoteCommand
    data class LaunchApp(val appId: String) : RemoteCommand
}
