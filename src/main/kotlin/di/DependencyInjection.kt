package org.iftikar.di

import org.freedesktop.dbus.connections.impl.DBusConnection
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder
import org.freedesktop.dbus.errors.ServiceUnknown
import org.freedesktop.dbus.errors.UnknownInterface
import org.freedesktop.dbus.errors.UnknownMethod
import org.freedesktop.dbus.errors.UnknownObject
import org.freedesktop.dbus.interfaces.Properties
import org.iftikar.PowerObserve
import org.iftikar.config.ConfigLoader
import org.iftikar.display_config.DisplayController
import org.iftikar.display_config.KDEDisplayController
import org.iftikar.performance_app.PerformanceApp
import org.iftikar.power_profile.PowerProfileConfiguration
import org.iftikar.power_profile.PowerProfileEndpoint
import org.iftikar.power_profile.endpoints

object DependencyInjection {

    fun provideConfigLoader(): ConfigLoader {
        println("Initializing Config Loader")
        return ConfigLoader()
    }
    fun provideSystemBus(): DBusConnection {
        println("Initializing System Bus for power observation")
       return DBusConnectionBuilder.forSystemBus().build()
    }
    fun provideSessionBus(): DBusConnection  {
        println("Initializing Session Bus for KWin")
        return DBusConnectionBuilder.forSessionBus().build()
    }
    fun providePowerObserve(systemBus: DBusConnection) = PowerObserve(systemBus)

    fun provideEndpoint(
        systemBus: DBusConnection
    ): PowerProfileEndpoint {
        println("Finding endpoint to switch power profile")

        for (endpoint in endpoints) {
            try {
                val proxy = systemBus.getRemoteObject(
                    endpoint.busName,
                    endpoint.objectPath,
                    Properties::class.java
                )

                val properties = proxy.GetAll(endpoint.interfaceName)
                val activeProfile =
                    properties["ActiveProfile"]?.value as? String

                if (activeProfile != null) {
                    println("Using endpoint: $endpoint")
                    return endpoint
                }

            } catch (_: UnknownMethod) {
                println("Endpoint unavailable: ${endpoint.objectPath}")
            } catch (_: UnknownObject) {
                println("Object not found: ${endpoint.objectPath}")
            } catch (_: UnknownInterface) {
                println("Interface not found: ${endpoint.interfaceName}")
            } catch (_: ServiceUnknown) {
                println("Service not found: ${endpoint.busName}")
            }
        }

        error("No compatible power-profiles-daemon endpoint found")
    }

    fun providePowerProfileConfiguration(systemBus: DBusConnection): PowerProfileConfiguration {
        println("Initializing Power Profile Configuration")
        return PowerProfileConfiguration(systemBus)
    }

    fun providePerformanceApp(): PerformanceApp {
        println("Initializing class OpenedWindows")
        return PerformanceApp()
    }
}

abstract class RepositoryInjection {
    abstract fun bindDisplayController(impl: KDEDisplayController): DisplayController
}

class BindRepositoryInjection : RepositoryInjection() {
    override fun bindDisplayController(impl: KDEDisplayController): DisplayController {
        return impl
    }
}
