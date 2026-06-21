package com.remotehub.android.domain.controller

import com.remotehub.android.domain.controller.controllers.AndroidTvController
import com.remotehub.android.domain.controller.controllers.ChromecastController
import com.remotehub.android.domain.controller.controllers.RokuController
import com.remotehub.android.domain.model.DeviceType
import javax.inject.Inject

/**
 * Resolves which RemoteController implementation a given DeviceType needs.
 * This is the only place that branches on DeviceType for control purposes —
 * everything else in the app talks to the RemoteController interface.
 *
 * Adding a device type: implement RemoteController, add one line here.
 */
class RemoteControllerFactory @Inject constructor(
    private val chromecastController: ChromecastController,
    private val androidTvController: AndroidTvController,
    private val rokuController: RokuController,
) {
    fun controllerFor(type: DeviceType): RemoteController = when (type) {
        DeviceType.CHROMECAST -> chromecastController
        DeviceType.GOOGLE_TV, DeviceType.ANDROID_TV, DeviceType.NVIDIA_SHIELD -> androidTvController
        DeviceType.ROKU -> rokuController
        DeviceType.FIRE_TV,
        DeviceType.SAMSUNG_TV,
        DeviceType.LG_TV,
        DeviceType.PROJECTOR,
        DeviceType.AV_RECEIVER,
        DeviceType.GENERIC_SMART_HOME ->
            throw NotImplementedError(
                "$type has no RemoteController yet — see ARCHITECTURE.md §9 build order"
            )
    }
}
