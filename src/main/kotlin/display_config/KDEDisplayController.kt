package org.iftikar.display_config

import com.google.gson.Gson
import org.iftikar.json.KScreenConfig

class KDEDisplayController : DisplayController {
    // Caching values on first initialization
    private val jsonOutput = run {
        val process = ProcessBuilder(
            "kscreen-doctor",
            "-j"
        )
            .redirectError(ProcessBuilder.Redirect.INHERIT)
            .start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        check(process.waitFor() == 0) {
            "Failed to retrieve KScreen configuration"
        }

        output
    }
    private val screenConfig = Gson().fromJson(
        jsonOutput,
        KScreenConfig::class.java
    )
    private val selectOutput = screenConfig.outputs[0]
    private val outputId = selectOutput.id
    override fun setRefreshRate(mode: String) {
        println("Setting refresh rate for mode: $mode")
        for (display in selectOutput.modes) {
            if (display.name == mode) {
                println("Found matched mode")
                val command = listOf(
                    "kscreen-doctor",
                    "output.${outputId}.mode.$mode"
                )
                println(command)
                val process = ProcessBuilder(command)
                    .redirectOutput(ProcessBuilder.Redirect.INHERIT)
                    .redirectError(ProcessBuilder.Redirect.INHERIT)
                    .start()

                val exitCode = process.waitFor()
                check(exitCode == 0) {
                    "Failed to change refresh rate"
                }
                break
            } else {
                if (selectOutput.modes.last() == display) {
                    println(display)
                    error("Provided mode is not available for your device")
                }
                continue
            }
        }
    }
}