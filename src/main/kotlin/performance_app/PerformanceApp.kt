package org.iftikar.performance_app

class PerformanceApp {
    @Volatile
    var isOnline: Boolean? = null

    var openedWindows: MutableMap<String, MutableSet<String>> = mutableMapOf()
}