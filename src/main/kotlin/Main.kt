package org.iftikar

import org.iftikar.di.BindRepositoryInjection
import org.iftikar.di.DependencyInjection
import org.iftikar.display_config.KDEDisplayController

fun main() {
    val repoInjection = BindRepositoryInjection()
    val sysBus = DependencyInjection.provideSystemBus()
    sysBus.use { systemBus ->
        val powerObserve = PowerObserve(systemBus)
        val powerProfileConfiguration = DependencyInjection.providePowerProfileConfiguration(systemBus)
        val systemConfigurationController = SystemConfigurationController(
            powerProfileConfiguration, repoInjection.bindDisplayController(
                KDEDisplayController()
            )
        )
        powerObserve.observe { isRunningOnAC ->
            when (isRunningOnAC) {
                true -> {
                    println("Running on AC")
                    systemConfigurationController.applyPowerConfiguration("balanced", "1920x1080@144", 100)
                }

                false -> {
                    println("Running on Battery")
                    systemConfigurationController.applyPowerConfiguration("power-saver", "1920x1080@60", 50)
                }
            }
        }
    }
}


