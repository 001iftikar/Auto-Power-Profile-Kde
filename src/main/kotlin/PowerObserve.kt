package org.iftikar

import org.freedesktop.dbus.connections.impl.DBusConnection
import org.freedesktop.dbus.interfaces.Properties
import org.freedesktop.dbus.types.UInt32
import java.util.concurrent.CountDownLatch

class PowerObserve(val systemBus: DBusConnection) {
    fun observe(onSignalChange: (isRunningOnAC: Boolean) -> Unit) {

        val uPower = systemBus.getRemoteObject(
            "org.freedesktop.UPower",
            "/org/freedesktop/UPower",
            UPower::class.java
        )
        val paths = uPower.enumerateDevices()
        for (devicePath in paths) {
            val device = systemBus.getRemoteObject(
                "org.freedesktop.UPower",
                devicePath.path,
                Properties::class.java
            )

            val properties = device.GetAll("org.freedesktop.UPower.Device")

            val type = (properties["Type"]?.value as? UInt32)?.toInt()

            if (type == 1) {
                systemBus.addSigHandler(
                    Properties.PropertiesChanged::class.java,
                    device
                ) { signal ->
                    val online = signal.propertiesChanged["Online"]?.value as? Boolean
                    if (online != null) {
                        onSignalChange(online)
                    }
                }
                val initialProperties = device.GetAll("org.freedesktop.UPower.Device")
                val initialOnline = initialProperties["Online"]?.value as? Boolean
                    ?: error("UPower did not provide the Online property")
                onSignalChange(initialOnline)
                break

            }
        }
        println("Listening for power-supply changes...")

        CountDownLatch(1).await()

    }
}