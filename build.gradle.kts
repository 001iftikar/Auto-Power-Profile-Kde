plugins {
    kotlin("jvm") version "2.4.21"
    application
}

application {
    applicationName = "auto-power-profile-kde"
    mainClass.set("org.iftikar.MainKt")
    applicationDefaultJvmArgs = listOf(
        "-Xms16m",
        "-Xmx96m",
        "-XX:+UseSerialGC",
        "-Xss512k",
        "-XX:CICompilerCount=2",
        "-XX:ReservedCodeCacheSize=48m"
    )
}
group = "org.iftikar"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    implementation("com.google.code.gson:gson:2.15.0")
    implementation("com.github.hypfvieh:dbus-java-core:5.2.2")
    implementation("com.github.hypfvieh:dbus-java-transport-native-unixsocket:5.2.2")
    testImplementation(kotlin("test"))
}

kotlin {
    jvmToolchain(21)
}

distributions {
    main {
        contents {
            exclude("**/*.bat")
        }
    }
}

tasks.test {
    useJUnitPlatform()
}