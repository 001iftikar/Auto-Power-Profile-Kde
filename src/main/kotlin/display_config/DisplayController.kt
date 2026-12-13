package org.iftikar.display_config

interface DisplayController {
    fun setRefreshRate(mode: String)
    fun setBrightness(level: Int) {
        val process = ProcessBuilder(
            "brightnessctl",
            "set",
            "${level}%"
        )
            .redirectOutput(ProcessBuilder.Redirect.INHERIT)
            .redirectError(ProcessBuilder.Redirect.INHERIT)
            .start()
        val exitCode = process.waitFor()
        check(exitCode == 0) {
            "Failed to change brightness"
        }
    }
}