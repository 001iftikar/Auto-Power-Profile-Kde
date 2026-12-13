package org.iftikar.json

data class KScreenConfig(
    val outputs: List<DisplayOutput>
)


data class DisplayOutput(
    val id: Int,
    val currentModeId: String,
    val modes: List<DisplayMode>
)

data class DisplayMode(
    val id: String,
    val name: String
)
