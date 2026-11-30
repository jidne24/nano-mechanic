package com.nanomechanic.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

val GlassPrimaryText = Color.White
val GlassSecondaryText = Color(0xFFA09E9C)
val OrganicButtonContent = Color(0xFF1A1A1A)

val organicGreenGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFF1D3021),
        Color(0xFF334F38),
        Color(0xFF507356),
    ),
    start = Offset(0f, 0f),
    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
)

fun Modifier.liquidGlass(shape: Shape = RoundedCornerShape(24.dp)): Modifier =
    this
        .background(Color.White.copy(alpha = 0.85f), shape)
        .border(1.dp, Color(0xFFE0E0E0).copy(alpha = 0.8f), shape)
        .clip(shape)

fun Modifier.trueGlass(shape: Shape = RoundedCornerShape(24.dp)): Modifier =
    this
        .clip(shape)
        .background(Color.Black.copy(alpha = 0.80f))
        .background(
            Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.15f), Color.Transparent),
                start = Offset(0f, 0f),
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
            ),
        )
        .border(1.dp, Color.White.copy(alpha = 0.2f), shape)

fun Modifier.motherGlass(shape: Shape = RoundedCornerShape(24.dp)): Modifier =
    this
        .clip(shape)
        .background(Color(0xFFF0F8FF).copy(alpha = 0.85f))
        .background(
            Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.4f), Color.Transparent),
            ),
        )
        .border(1.dp, Color.White.copy(alpha = 0.6f), shape)

fun Modifier.childGlass(shape: Shape = RoundedCornerShape(20.dp)): Modifier =
    this
        .clip(shape)
        .background(Color(0xFFBBDEFB).copy(alpha = 0.4f))
        .border(1.dp, Color.White.copy(alpha = 0.3f), shape)

fun Modifier.organicDarkGlass(shape: Shape = RoundedCornerShape(32.dp)): Modifier =
    this
        .clip(shape)
        .background(Color(0xFF1E1C1A).copy(alpha = 0.85f))
        .background(
            Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
            ),
        )
        .border(1.dp, Color.White.copy(alpha = 0.12f), shape)

fun Modifier.organicChildGlass(shape: Shape = RoundedCornerShape(24.dp)): Modifier =
    this
        .clip(shape)
        .background(Color(0xFF2D2A28).copy(alpha = 0.35f))
        .background(
            Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
            ),
        )
        .border(1.dp, Color.White.copy(alpha = 0.08f), shape)

fun Modifier.cleanCard(shape: Shape = RoundedCornerShape(24.dp)): Modifier =
    this
        .shadow(
            elevation = 8.dp,
            shape = shape,
            spotColor = Color.Black.copy(alpha = 0.08f),
        )
        .clip(shape)
        .background(Color.White)
        .border(1.dp, Color(0xFFF0F0F0), shape)
