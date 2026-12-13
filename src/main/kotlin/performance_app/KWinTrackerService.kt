package org.iftikar.performance_app

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.iftikar.json.WindowInfo
import org.iftikar.power_profile.PowerProfileConfiguration

class KWinTrackerService(
    val performanceApp: PerformanceApp,
    private val powerProfileConfiguration: PowerProfileConfiguration
) : KWinTracker {

    override fun getObjectPath(): String {
        return "/io/github/iftikar/AutoPowerProfileKDE"
    }

    override fun isRemote(): Boolean = false

    override fun windowAdded(
        windowId: String,
        appId: String
    ): Boolean {
        println("Window opened: $appId ($windowId)")
        performanceApp.apply {
            if (openedWindows[appId] == null) {
                openedWindows[appId] = mutableSetOf(windowId)
                if (performanceApps.contains(appId)) {
                    val profile = if (performanceApp.isOnline!!) "performance" else "balanced"
                    powerProfileConfiguration.setProfile(profile)
                }
                openedWindows[appId]!!.add(windowId)
            } else {
                if (performanceApp.performanceApps.contains(appId)) {
                    if (performanceApp.openedWindows[appId]!!.isNotEmpty()) {
                        openedWindows[appId]!!.add(windowId)
                        return true
                    }
                    val profile = if (performanceApp.isOnline!!) "performance" else "balanced"
                    powerProfileConfiguration.setProfile(profile)
                    openedWindows[appId]!!.add(windowId)
                }
            }
        }
        return true
    }

    override fun windowRemoved(
        windowId: String,
        appId: String
    ): Boolean {
        println("Window closed: $appId ($windowId)")
        performanceApp.apply {
            openedWindows[appId]!!.remove(windowId)
        }

        if (!performanceApp.performanceApps.contains(appId)) return true
        var shouldChangeProfile = false
        for (app in performanceApp.performanceApps) {
            if (performanceApp.openedWindows[app]!!.isNotEmpty()) {
                return true
            } else {
                shouldChangeProfile = true
            }
        }

        if (shouldChangeProfile) {
            val profile = if (performanceApp.isOnline!!) "balanced" else "power-saver"
            powerProfileConfiguration.setProfile(profile)
        }

        return true
    }

    override fun trackerReady(windowCount: Int): Boolean {
        println("KWin tracker ready. Existing windows: $windowCount")
        return true
    }

    override fun syncWindows(snapshot: String): Boolean {
        println("RUNNING SYNC")
        val windows: List<WindowInfo> = Gson().fromJson(
            snapshot,
            object : TypeToken<List<WindowInfo>>() {}.type
        )

        performanceApp.apply {
            if (windows.isNotEmpty()) {
                windows.forEach { windowInfo ->
                    if (openedWindows[windowInfo.windowName] == null) {
                        openedWindows[windowInfo.windowName] = mutableSetOf()
                    }
                    openedWindows[windowInfo.windowName]!!.add(windowInfo.windowId)
                }
            }
        }
        return true
    }
}