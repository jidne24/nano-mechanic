package com.nanomechanic.app.domain.model

data class Diagnostic(
    val partName: String,
    val severity: Severity,
    val immediateAction: String,
    val canDriveSafely: Boolean,
    val toolsNeeded: List<String>,
)

enum class Severity {
    LOW,
    MODERATE,
    HIGH,
    CRITICAL,
}

enum class InferenceSource {
    ON_DEVICE,
    CLOUD_FALLBACK,
}

data class DiagnosticResult(
    val diagnostic: Diagnostic,
    val inferenceSource: InferenceSource,
)
