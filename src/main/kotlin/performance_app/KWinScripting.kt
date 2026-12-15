package org.iftikar.performance_app

import org.freedesktop.dbus.annotations.DBusInterfaceName
import org.freedesktop.dbus.interfaces.DBusInterface

@DBusInterfaceName("org.kde.kwin.Scripting")
interface KWinScripting : DBusInterface {

    fun loadScript(
        filePath: String,
        pluginName: String
    ): Int

    fun unloadScript(pluginName: String): Boolean
    fun isScriptLoaded(pluginName: String): Boolean
}

@DBusInterfaceName("org.kde.kwin.Script")
interface KWinScript : DBusInterface {

    fun run()
}