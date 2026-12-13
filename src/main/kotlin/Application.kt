package org.iftikar

import org.iftikar.di.BindRepositoryInjection
import org.iftikar.di.DependencyInjection
import org.iftikar.display_config.KDEDisplayController
import org.iftikar.performance_app.KWin
import java.util.concurrent.CountDownLatch

class Application {
    val shutdownLatch = CountDownLatch(1)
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
    val sessionBus = DependencyInjection.provideSessionBus()
    val kwin = KWin(sessionBus, performanceApp, powerProfileConfiguration)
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
            performanceApp.performanceApps.forEach { app ->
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
                    val profile = if (performanceNeeded) "performance" else "balanced"
                    systemConfigurationController.applyPowerConfiguration(profile, "1920x1080@144", 100)
                }

                false -> {
                    println("Running on Battery")
                    val profile =  if (performanceNeeded) "balanced" else "power-saver"
                    systemConfigurationController.applyPowerConfiguration(profile, "1920x1080@60", 50)
                }
            }
        }
        )
        shutdownLatch.await()
    }

    fun terminate() {
        kwin.unload()
        sessionBus.close()
        println("Session Bus closed")
        systemBus.close()
        println("System Bus closed")
    }
}