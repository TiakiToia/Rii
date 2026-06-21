package com.remotehub.android.domain.model

/**
 * A saved sequence of commands across one or more devices, e.g. "Movie Time":
 * turn TV on, launch Netflix, set volume to 15. See domain/macro/MacroExecutor
 * for execution (stubbed — see ARCHITECTURE.md §7).
 */
data class Macro(
    val id: String,
    val name: String,
    val steps: List<MacroStep>,
)

data class MacroStep(
    val deviceId: String,
    val command: RemoteCommand,
    val delayAfterMs: Long = 500, // gives slow devices (TVs waking up) time to respond
)
