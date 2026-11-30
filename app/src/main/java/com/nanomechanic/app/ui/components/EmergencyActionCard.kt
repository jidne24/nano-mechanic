package com.nanomechanic.app.ui.components

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private data class EmergencyActionStyle(
    val cardBorderColor: Color,
    val iconColor: Color,
    val titleText: String,
    val subtitleText: String,
)

@Composable
fun EmergencyActionCard(
    severity: String,
    mapsSearchQuery: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val normalizedSeverity = severity.trim().uppercase()
    val (cardBorderColor, iconColor, titleText, subtitleText) = when (normalizedSeverity) {
        "CRITICAL" -> EmergencyActionStyle(
            cardBorderColor = Color(0xFFFFCDD2),
            iconColor = Color(0xFFD32F2F),
            titleText = "Need immediate help?",
            subtitleText = "Find nearby emergency towing or mechanics",
        )
        "MODERATE" -> EmergencyActionStyle(
            cardBorderColor = Color(0xFFFFE082),
            iconColor = Color(0xFFF57F17),
            titleText = "Need repair assistance?",
            subtitleText = "Locate nearby mechanics or parts stores",
        )
        else -> EmergencyActionStyle(
            cardBorderColor = Color(0xFFBBDEFB),
            iconColor = Color(0xFF1976D2),
            titleText = "Need help fixing this?",
            subtitleText = "Find nearby repair shops or supplies",
        )
    }
    val actionIcon = when (normalizedSeverity) {
        "CRITICAL" -> Icons.Rounded.LocalShipping
        "MODERATE" -> Icons.Rounded.Build
        else -> Icons.Rounded.Storefront
    }
    Button(
        onClick = {
            val aiQuery = mapsSearchQuery.trim()
            if (aiQuery.isNotEmpty()) {
                val finalQuery = if (
                    aiQuery.contains("nearest", ignoreCase = true) ||
                    aiQuery.contains("nearby", ignoreCase = true)
                ) {
                    aiQuery
                } else {
                    "nearest $aiQuery"
                }
                val encodedQuery = Uri.encode(finalQuery)
                val mapUri = Uri.parse("geo:0,0?q=$encodedQuery")
                val mapIntent = Intent(Intent.ACTION_VIEW, mapUri).apply {
                    setPackage("com.google.android.apps.maps")
                }
                try {
                    context.startActivity(mapIntent)
                } catch (e: ActivityNotFoundException) {
                    val webIntent = Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://www.google.com/maps/search/?api=1&query=$encodedQuery"),
                    )
                    context.startActivity(webIntent)
                }
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .organicChildGlass(RoundedCornerShape(24.dp))
            .border(1.dp, cardBorderColor.copy(alpha = 0.5f), RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White,
        ),
        contentPadding = PaddingValues(16.dp),
    ) {
        Icon(
            imageVector = actionIcon,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = iconColor,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        ) {
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall,
                color = GlassSecondaryText,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = Color.White,
        )
    }
}
