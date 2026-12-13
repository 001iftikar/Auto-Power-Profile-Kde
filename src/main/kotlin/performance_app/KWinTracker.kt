package org.iftikar.performance_app

import org.freedesktop.dbus.annotations.DBusInterfaceName
import org.freedesktop.dbus.annotations.DBusMemberName
import org.freedesktop.dbus.interfaces.DBusInterface

@DBusInterfaceName(
    "io.github.iftikar.AutoPowerProfileKDE.Tracker"
)
interface KWinTracker : DBusInterface {

    @DBusMemberName("WindowAdded")
    fun windowAdded(
        windowId: String,
        appId: String
    ): Boolean

    @DBusMemberName("WindowRemoved")
    fun windowRemoved(
        windowId: String,
        appId: String
    ): Boolean

    @DBusMemberName("TrackerReady")
    fun trackerReady(windowCount: Int): Boolean

    @DBusMemberName("SyncWindows")
    fun syncWindows(snapshot: String): Boolean
}