package org.iftikar

import org.iftikar.display_config.DisplayController
import org.iftikar.display_config.KDEDisplayController
import org.iftikar.power_profile.PowerProfileConfiguration


class SystemConfigurationController(
    private val powerProfileConfiguration: PowerProfileConfiguration,
    private val displayController: DisplayController
) {

    fun applyPowerConfiguration(profile: String, mode: String, brightnessLevel: Int) {
        powerProfileConfiguration.setProfile(profile)
        displayController.setRefreshRate(mode)
        displayController.setBrightness(brightnessLevel)
    }
}
