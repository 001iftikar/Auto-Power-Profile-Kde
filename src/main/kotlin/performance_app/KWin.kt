package org.iftikar.performance_app

import org.freedesktop.dbus.connections.impl.DBusConnection
import org.iftikar.config.AppConfig
import org.iftikar.power_profile.PowerProfileConfiguration
import java.nio.file.Files
import java.nio.file.Path

class KWin(
    private val sessionBus: DBusConnection, val performanceApp: PerformanceApp,
    private val appConfig: AppConfig,
    private val powerProfileConfiguration: PowerProfileConfiguration
) {
    val scriptFile: Path = Path.of(
        "kwin/auto-power-profile-kde/contents/code/main.js"
    ).toAbsolutePath().normalize().also {
        require(Files.isRegularFile(it)) {
            "KWin script not found: $it"
        }
    }

    // Get a proxy to KWin's scripting manager.
    val kwinScripting = sessionBus.getRemoteObject(
        "org.kde.KWin",
        "/Scripting",
        KWinScripting::class.java
    ) ?: error("KWin Scripting not found.")
    // Ask KWin to load your JavaScript.\

    val scriptId: Int = loadScript("auto-power-profile-kde").also {
        check(it >= 0) {
            "KWin script could not be loaded."
        }
    }
    val kwinScript = sessionBus.getRemoteObject(
        "org.kde.KWin",
        "/Scripting/Script$scriptId",
        KWinScript::class.java
    ) ?: error("KWin Scripting not found.")

    fun run() {
        sessionBus.requestBusName(
            "io.github.iftikar.AutoPowerProfileKDE"
        )
        sessionBus.exportObject(
            "/io/github/iftikar/AutoPowerProfileKDE",
            KWinTrackerService(performanceApp, appConfig, powerProfileConfiguration)
        )
        println("KWin tracker D-Bus service registered")

        kwinScript.run()
        println("KWin script started. ID: $scriptId")
    }

    fun unload(pluginName: String): Boolean {
        return kwinScripting.unloadScript(
            pluginName = pluginName
        )
    }

    private fun loadScript(pluginName: String): Int {
        println("Loading KWin script recursively until the already loaded script is unloaded.")
        val scriptId: Int = kwinScripting.loadScript(
            scriptFile.toString(),
            pluginName
        )

        if (scriptId == -1) {
            val unloaded = unload(pluginName)
            check(unloaded) {
                "KWin reported the script as loaded, but unloading failed."
            }

            return loadScript(pluginName)
        } else {
            return scriptId
        }
    }
}