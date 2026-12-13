package org.iftikar

import org.freedesktop.dbus.DBusPath
import org.freedesktop.dbus.annotations.DBusInterfaceName
import org.freedesktop.dbus.annotations.DBusMemberName
import org.freedesktop.dbus.interfaces.DBusInterface

@DBusInterfaceName("org.freedesktop.UPower")
interface UPower : DBusInterface {
    @DBusMemberName("EnumerateDevices")
    fun enumerateDevices(): Array<DBusPath>
}