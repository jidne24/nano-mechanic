package com.nanomechanic.app.domain.repository

import android.graphics.Bitmap
import com.nanomechanic.app.domain.model.InferenceSource

class AllModelsExhaustedException : Exception("All models failed.")

data class MechanicDiagnosis(
    val rawJson: String,
    val modelName: String,
)

interface MechanicRepository {
    suspend fun diagnose(
        image: Bitmap,
        isNanoReady: Boolean,
        onProgress: suspend (String) -> Unit = {},
        onFallback: () -> Unit = {},
        onInferenceSource: (InferenceSource) -> Unit = {},
    ): MechanicDiagnosis
}
