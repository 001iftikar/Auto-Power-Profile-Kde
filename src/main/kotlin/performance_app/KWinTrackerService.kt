package org.iftikar.performance_app

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.iftikar.config.AppConfig
import org.iftikar.json.WindowInfo
import org.iftikar.power_profile.PowerProfileConfiguration
import kotlin.collections.mutableSetOf

class KWinTrackerService(
    val performanceApp: PerformanceApp,
    val appConfig: AppConfig,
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
        if (!appConfig.performanceApps.contains(appId)) {
            println("Since this app is not registered as performance app, we are gonna ignore it.")
            return true
        }
        performanceApp.apply {
            if (openedWindows[appId] == null) {
                openedWindows[appId] = mutableSetOf(windowId)
                if (appConfig.performanceApps.contains(appId)) {
                    val profile =
                        if (performanceApp.isOnline!!) appConfig.profiles.acWithPerformanceApp else appConfig.profiles.batteryWithPerformanceApp
                    powerProfileConfiguration.setProfile(profile)
                }
                openedWindows
                    .getOrPut(appId) { mutableSetOf() }
                    .add(windowId)
            } else {
                if (appConfig.performanceApps.contains(appId)) {
                    if (performanceApp.openedWindows[appId]!!.isNotEmpty()) {
                        openedWindows[appId]!!.add(windowId)
                        return true
                    }
                    val profile =
                        if (performanceApp.isOnline!!) appConfig.profiles.acWithPerformanceApp else appConfig.profiles.batteryWithPerformanceApp
                    powerProfileConfiguration.setProfile(profile)
                    openedWindows
                        .getOrPut(appId) { mutableSetOf() }
                        .add(windowId)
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

        if (!appConfig.performanceApps.contains(appId)) {
            println("Since this app is not registered as performance app, we are gonna ignore it.")
            return true
        }

        performanceApp.openedWindows[appId]?.let { windowIds ->
            windowIds.remove(windowId)

            if (windowIds.isEmpty()) {
                performanceApp.openedWindows.remove(appId)
            }
        }

        val hasRunningPerformanceApp = appConfig.performanceApps.any { app ->
            !performanceApp.openedWindows[app].isNullOrEmpty()
        }

        if (!hasRunningPerformanceApp) {
            println("No performance app running")

            val profile = if (performanceApp.isOnline!!) {
                appConfig.profiles.acWithoutPerformanceApp
            } else {
                appConfig.profiles.batteryWithoutPerformanceApp
            }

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

        val updatedWindows = mutableMapOf<String, MutableSet<String>>()
        for ((windowId, windowName) in windows) {
            if (!appConfig.performanceApps.contains(windowName)) {
                continue
            } else {
                updatedWindows
                    .getOrPut(windowName) { mutableSetOf() }
                    .add(windowId)
            }
        }
        println(updatedWindows.toString())
        performanceApp.openedWindows = updatedWindows
        return true
    }
}