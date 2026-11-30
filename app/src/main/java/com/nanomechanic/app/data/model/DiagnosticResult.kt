package com.nanomechanic.app.data.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
data class DiagnosticResult(
    val partName: String,
    val severity: String,
    val immediateAction: String,
    val canDriveSafely: Boolean = false,
    val toolsNeeded: List<String> = emptyList(),
    val mapsSearchQuery: String = "",
    @Transient val inferenceMode: String = "UNSPECIFIED",
)
