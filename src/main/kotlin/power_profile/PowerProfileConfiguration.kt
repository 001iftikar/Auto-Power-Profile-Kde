package org.iftikar.power_profile

import org.freedesktop.dbus.connections.impl.DBusConnection
import org.freedesktop.dbus.interfaces.Properties
import org.iftikar.di.DependencyInjection

class PowerProfileConfiguration(
    private val systemBus: DBusConnection
) {
    private val endpoint = DependencyInjection.provideEndpoint(systemBus)
    fun setProfile(profile: String) {
        println("Setting profile to: $profile")
        // When we give try catch -> we will send notification about what went wrong
        val propertiesProxy = systemBus.getRemoteObject(
            endpoint.busName,
            endpoint.objectPath,
            Properties::class.java
        )
        val properties = propertiesProxy.GetAll(endpoint.interfaceName)
        val activeProfile = properties["ActiveProfile"]?.value as? String ?: error("Active Profile key not found")
        if (activeProfile.lowercase() == profile) {
            println("Power Profile Already Applied, Skipping!")
            return
        }
        propertiesProxy.Set(
            endpoint.interfaceName,
            "ActiveProfile",
            profile
        )
    }
}