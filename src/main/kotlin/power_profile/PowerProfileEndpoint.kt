package org.iftikar.power_profile

data class PowerProfileEndpoint(
    val busName: String,
    val objectPath: String,
    val interfaceName: String
)

val endpoints = listOf(
    PowerProfileEndpoint(
        "net.hadess.PowerProfiles",
        "/net/hadess/PowerProfiles",
        "net.hadess.PowerProfiles"
    ),
    PowerProfileEndpoint(
        "net.hadess.PowerProfiles",
        "/org/freedesktop/UPower/PowerProfiles",
        "org.freedesktop.UPower.PowerProfiles"
    ),
    PowerProfileEndpoint(
        "org.freedesktop.UPower",
        "/org/freedesktop/UPower/PowerProfiles",
        "org.freedesktop.UPower.PowerProfiles"
    )
)
