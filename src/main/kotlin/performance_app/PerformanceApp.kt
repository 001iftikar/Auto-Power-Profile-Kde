package org.iftikar.performance_app

class PerformanceApp {
    @Volatile
    var isOnline: Boolean? = null
    val performanceApps = setOf(
        "org.kde.dolphin"
    )
    var openedWindows: MutableMap<String, MutableSet<String>> = mutableMapOf()
}