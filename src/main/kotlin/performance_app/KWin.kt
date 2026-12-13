package org.iftikar.performance_app

import org.freedesktop.dbus.connections.impl.DBusConnection
import org.iftikar.power_profile.PowerProfileConfiguration
import java.nio.file.Files
import java.nio.file.Path

class KWin(private val sessionBus: DBusConnection, val performanceApp: PerformanceApp, private val powerProfileConfiguration: PowerProfileConfiguration) {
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
    // Ask KWin to load your JavaScript.

    val scriptId = kwinScripting.loadScript(
        scriptFile.toString(),
        "auto-power-profile-kde"
    ).also {
        check(it >= 0) {
            "KWin script is already loaded or could not be registered."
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
            KWinTrackerService(performanceApp, powerProfileConfiguration)
        )
        println("KWin tracker D-Bus service registered")

        kwinScript.run()
        println("KWin script started. ID: $scriptId")
    }

    fun unload() {
        kwinScripting.unloadScript(
            "auto-power-profile-kde"
        )
        println("KWin Script unloaded")
    }
}