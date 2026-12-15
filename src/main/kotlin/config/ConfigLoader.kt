package org.iftikar.config

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import java.nio.file.Files
import java.nio.file.Path

class ConfigLoader {
    val appConfig = AppConfig()
    private val gson = GsonBuilder()
        .setPrettyPrinting()
        .create()

    private fun resolveConfigPath(): Path {
        val configHome = System.getenv("XDG_CONFIG_HOME")
            ?.takeIf { it.isNotBlank() }
            ?.let(Path::of)
            ?: Path.of(System.getProperty("user.home"), ".config")

        return configHome
            .resolve("auto-power-profile-kde")
            .resolve("config.json")
    }

    val configPath = resolveConfigPath()

    fun loadConfig(): AppConfig {
        if (Files.exists(configPath)) {
            println("config.json found on ${configPath.parent}")
            val json = Files.readString(configPath)
            val config = Gson().fromJson(json, AppConfig::class.java)
            return appConfig.copy(
                performanceApps = config.performanceApps,
                profiles = config.profiles,
                display = config.display
            )
        } else {
            println("Creating config.json on ${configPath.parent}")
            Files.createDirectories(configPath.parent)
            Files.writeString(
                configPath,
                gson.toJson(appConfig)
            )
        }
        return appConfig
    }
}