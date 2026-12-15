package org.iftikar.config

data class AppConfig(
    val performanceApps: Set<String> = emptySet(),
    val profiles: PowerProfiles = PowerProfiles(),
    val display: DisplayProfiles = DisplayProfiles()
)

data class PowerProfiles(
    val acWithPerformanceApp: String = "performance",
    val acWithoutPerformanceApp: String = "balanced",
    val batteryWithPerformanceApp: String = "balanced",
    val batteryWithoutPerformanceApp: String = "power-saver"
)

data class DisplayProfiles(
    val ac: DisplayPreset = DisplayPreset("1920x1080@144", 100),
    val battery: DisplayPreset = DisplayPreset("1920x1080@60", 50)
)

data class DisplayPreset(
    val mode: String,
    val brightness: Int
)