package org.iftikar

import org.iftikar.di.BindRepositoryInjection
import org.iftikar.di.DependencyInjection
import org.iftikar.display_config.KDEDisplayController
import org.iftikar.performance_app.KWin
import java.util.concurrent.CountDownLatch

class Application {
    val shutdownLatch = CountDownLatch(1)
    val configLoader = DependencyInjection.provideConfigLoader()
    val appConfig = configLoader.loadConfig()
    val performanceApp = DependencyInjection.providePerformanceApp()
    val systemBus = DependencyInjection.provideSystemBus()
    val powerObserve = DependencyInjection.providePowerObserve(systemBus)
    val powerProfileConfiguration = DependencyInjection.providePowerProfileConfiguration(systemBus)
    val repoInjection = BindRepositoryInjection()
    val systemConfigurationController = SystemConfigurationController(
        powerProfileConfiguration, repoInjection.bindDisplayController(
            KDEDisplayController()
        )
    )

    // Performance App
    val performanceApps = appConfig.performanceApps
    val sessionBus = DependencyInjection.provideSessionBus()
    val kwin = KWin(sessionBus, performanceApp, appConfig, powerProfileConfiguration)

    init {
        Runtime.getRuntime().addShutdownHook(
            Thread({
                println("Application is shutting down...")
                terminate()
                shutdownLatch.countDown()
            }, "shutdown-hook")
        )
    }

    fun run() {
        kwin.run()
        powerObserve.observe(onSignalChange = { isRunningOnAC ->
            performanceApp.apply { isOnline = isRunningOnAC }
            var performanceNeeded = false
            val runningApps = performanceApp.openedWindows
            performanceApps.forEach { app ->
                val currentApp = runningApps[app]
                if (currentApp != null) {
                    if (currentApp.isNotEmpty()) {
                        performanceNeeded = true
                    }
                }
            }
            when (isRunningOnAC) {
                true -> {
                    println("Running on AC")
                    val profile = if (performanceNeeded) appConfig.profiles.acWithPerformanceApp else appConfig.profiles.acWithoutPerformanceApp
                    systemConfigurationController.applyPowerConfiguration(profile, appConfig.display.ac.mode, appConfig.display.ac.brightness)
                }

                false -> {
                    println("Running on Battery")
                    val profile = if (performanceNeeded) appConfig.profiles.batteryWithPerformanceApp else appConfig.profiles.batteryWithoutPerformanceApp
                    systemConfigurationController.applyPowerConfiguration(profile, appConfig.display.battery.mode, appConfig.display.battery.brightness)
                }
            }
        }
        )
        shutdownLatch.await()
    }

    fun terminate() {
        try {
            val unloaded = kwin.unload("auto-power-profile-kde")
            if (unloaded) {
                println("KWin Script Unloaded.")
            } else {
                println("Failed to Unload the Script.")
            }
        } catch (ex: Exception) {
            ex.printStackTrace()
        }

        try {
            sessionBus.close()
            println("Session Bus closed")
        } catch (ex: Exception) {
            ex.printStackTrace()
        }

        try {
            systemBus.close()
            println("System Bus closed")
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
    }
}