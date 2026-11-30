package com.nanomechanic.app.ui.diagnostic

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nanomechanic.app.R
import com.nanomechanic.app.data.model.DiagnosticResult
import com.nanomechanic.app.domain.model.InferenceSource
import com.nanomechanic.app.ui.components.EmergencyActionCard
import com.nanomechanic.app.ui.components.FullHeightModalBottomSheet
import com.nanomechanic.app.ui.components.GlassPrimaryText
import com.nanomechanic.app.ui.components.GlassSecondaryText
import com.nanomechanic.app.ui.components.organicChildGlass
import com.nanomechanic.app.ui.components.organicGreenGradient
import java.util.Locale

private val geminiGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFF4285F4),
        Color(0xFF9B72CB),
        Color(0xFFD96570),
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticResultSheet(
    result: DiagnosticResult,
    inferenceSource: InferenceSource,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val modelName = result.inferenceMode.replace("-", " ").split(" ").joinToString(" ") {
        it.replaceFirstChar { char -> char.uppercase() }
    }
    val annotatedString = buildAnnotatedString {
        withStyle(style = SpanStyle(color = GlassSecondaryText)) {
            append("Powered by ")
        }
        withStyle(style = SpanStyle(brush = geminiGradient, fontWeight = FontWeight.Bold)) {
            append(modelName)
        }
    }

    FullHeightModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(organicGreenGradient),
        ) {
            Spacer(Modifier.height(8.dp))
            BottomSheetDefaults.DragHandle(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                color = Color.White.copy(alpha = 0.3f),
            )
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(24.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.ai_diagnostic_report),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.3.sp,
                        color = GlassPrimaryText,
                    )
                    Spacer(Modifier.width(12.dp))
                    InferenceBadge(source = inferenceSource)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = annotatedString,
                    style = MaterialTheme.typography.labelMedium,
                )
                Spacer(Modifier.height(16.dp))
                SafetyPill(canDriveSafely = result.canDriveSafely)
                Spacer(Modifier.height(16.dp))
                RepairCard(result = result)
                val normalizedSeverity = result.severity.trim().uppercase()
                val showHelpCard =
                    normalizedSeverity in listOf("LOW", "MODERATE", "CRITICAL", "UNKNOWN")
                if (showHelpCard) {
                    Spacer(Modifier.height(16.dp))
                    EmergencyActionCard(
                        severity = result.severity,
                        mapsSearchQuery = result.mapsSearchQuery,
                    )
                }
                Spacer(Modifier.height(16.dp))
                SafetyDisclaimer()
            }
        }
    }
}

@Composable
fun InferenceBadge(
    source: InferenceSource,
    modifier: Modifier = Modifier,
    contentColor: Color = GlassPrimaryText,
) {
    val isOnDevice = source == InferenceSource.ON_DEVICE
    Row(
        modifier = modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (isOnDevice) Icons.Rounded.Memory else Icons.Rounded.Cloud,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = contentColor,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = stringResource(
                if (isOnDevice) R.string.on_device_badge else R.string.cloud_badge,
            ),
            color = contentColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun SafetyPill(canDriveSafely: Boolean, modifier: Modifier = Modifier) {
    val contentColor = if (canDriveSafely) Color(0xFF4ADE80) else Color(0xFFF87171)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF2D2A28).copy(alpha = 0.6f),
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (canDriveSafely) {
                    Icons.Rounded.CheckCircle
                } else {
                    Icons.Rounded.WarningAmber
                },
                contentDescription = null,
                tint = contentColor,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(
                    if (canDriveSafely) R.string.safe_to_drive else R.string.unsafe_to_drive,
                ),
                color = GlassPrimaryText,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun RepairCard(result: DiagnosticResult, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .organicChildGlass(RoundedCornerShape(28.dp))
            .padding(22.dp),
    ) {
        Text(
            text = stringResource(R.string.identified_part),
            style = MaterialTheme.typography.labelLarge,
            color = GlassSecondaryText,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = result.partName,
            style = MaterialTheme.typography.titleLarge,
            color = GlassPrimaryText,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(12.dp))
        SeverityBadge(severity = result.severity)
        SectionDivider()
        SectionTitle(text = stringResource(R.string.immediate_action))
        Spacer(Modifier.height(8.dp))
        Text(
            text = result.immediateAction,
            style = MaterialTheme.typography.bodyLarge,
            color = GlassPrimaryText,
            lineHeight = MaterialTheme.typography.bodyLarge.lineHeight,
        )
        SectionDivider()
        SectionTitle(text = stringResource(R.string.tools_needed))
        Spacer(Modifier.height(10.dp))
        ToolsList(tools = result.toolsNeeded)
    }
}

@Composable
private fun SeverityBadge(severity: String, modifier: Modifier = Modifier) {
    val normalizedSeverity = severity.uppercase(Locale.ROOT)
    val accentColor = when (normalizedSeverity) {
        "CRITICAL" -> Color(0xFFF87171)
        "MODERATE", "HIGH" -> Color(0xFFFBBF24)
        "LOW" -> Color(0xFF4ADE80)
        else -> GlassSecondaryText
    }
    val severityLabel = stringResource(
        when (normalizedSeverity) {
            "LOW" -> R.string.severity_low
            "MODERATE" -> R.string.severity_moderate
            "HIGH" -> R.string.severity_high
            "CRITICAL" -> R.string.severity_critical
            else -> R.string.severity_unknown
        },
    )
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = Color(0xFF2D2A28).copy(alpha = 0.6f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.severity_format, stringResource(R.string.severity), severityLabel),
                color = GlassPrimaryText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.labelLarge,
        color = GlassSecondaryText,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun SectionDivider(modifier: Modifier = Modifier) {
    Spacer(
        modifier
            .padding(vertical = 20.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(Color.White.copy(alpha = 0.08f)),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ToolsList(tools: List<String>, modifier: Modifier = Modifier) {
    if (tools.isEmpty()) {
        Text(
            text = stringResource(R.string.no_tools),
            modifier = modifier,
            style = MaterialTheme.typography.bodyMedium,
            color = GlassSecondaryText,
        )
    } else {
        FlowRow(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            tools.forEach { tool ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF2D2A28).copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                ) {
                    Text(
                        text = tool,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = GlassPrimaryText,
                    )
                }
            }
        }
    }
}

@Composable
private fun SafetyDisclaimer(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF2D2A28).copy(alpha = 0.6f))
            .padding(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = Icons.Rounded.HealthAndSafety,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = Color.White.copy(alpha = 0.6f),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.safety_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = GlassSecondaryText,
        )
    }
}
