package com.remotehub.android.domain.macro

import com.remotehub.android.domain.controller.RemoteControllerFactory
import com.remotehub.android.domain.model.Macro
import com.remotehub.android.domain.repository.DeviceRepository
import kotlinx.coroutines.delay
import javax.inject.Inject

sealed interface MacroExecutionResult {
    data object Success : MacroExecutionResult
    data class FailedAtStep(val stepIndex: Int, val reason: String) : MacroExecutionResult
}

/**
 * Runs a Macro's steps in order against whichever RemoteController each step's
 * device resolves to, honoring each step's delayAfterMs (important for steps
 * like "turn TV on" that need real time before the next command will land).
 *
 * TODO: decide and implement the failure policy referenced below — this is a
 * product decision (continue past a failed step, e.g. a TV that's already on
 * rejecting Power.On, vs. abort the whole macro) that should be confirmed
 * before this ships, not an engineering detail.
 */
class MacroExecutor @Inject constructor(
    private val deviceRepository: DeviceRepository,
    private val controllerFactory: RemoteControllerFactory,
) {
    suspend fun execute(macro: Macro): MacroExecutionResult {
        macro.steps.forEachIndexed { index, step ->
            val device = deviceRepository.getDevice(step.deviceId)
                ?: return MacroExecutionResult.FailedAtStep(index, "Device ${step.deviceId} not found")

            val controller = controllerFactory.controllerFor(device.type)
            controller.connect(device).onFailure {
                return MacroExecutionResult.FailedAtStep(index, "Connect failed: ${it.message}")
            }
            controller.send(step.command).onFailure {
                // TODO: this is the failure-policy decision noted above — currently
                // aborts the whole macro on first failure.
                return MacroExecutionResult.FailedAtStep(index, "Command failed: ${it.message}")
            }
            delay(step.delayAfterMs)
        }
        return MacroExecutionResult.Success
    }
}
