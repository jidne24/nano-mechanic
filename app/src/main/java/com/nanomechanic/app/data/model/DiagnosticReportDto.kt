package com.nanomechanic.app.data.model

import com.google.firebase.ai.annotations.Generable
import com.google.firebase.ai.annotations.Guide
import kotlinx.serialization.Serializable

@Serializable
@Generable(description = "A cautious first-pass vehicle diagnostic based on one photo")
data class DiagnosticReportDto(
    @Guide(description = "The visible vehicle part or dashboard warning, or Unknown if unclear")
    val partName: String,
    @Guide(description = "Safety-aware severity of the visible issue")
    val severity: SeverityDto,
    @Guide(description = "One concise, practical action the driver should take now")
    val immediateAction: String,
    @Guide(description = "False for brake, steering, tire, overheating, or other safety-critical danger")
    val canDriveSafely: Boolean = false,
    @Guide(description = "Basic tools needed for inspection or repair; empty if none are known")
    val toolsNeeded: List<String> = emptyList(),
    @Guide(description = "A concise local service search derived from immediateAction and toolsNeeded; empty for UNKNOWN severity")
    val mapsSearchQuery: String = "",
) {
    companion object
}

@Serializable
enum class SeverityDto {
    LOW,
    MODERATE,
    CRITICAL,
    UNKNOWN,
}
