package com.nanomechanic.app.data

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.InferenceMode
import com.google.firebase.ai.OnDeviceConfig
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.appcheck.appCheck
import com.google.firebase.remoteconfig.remoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings
import com.nanomechanic.app.BuildConfig
import com.nanomechanic.app.data.local.DiagnosticDao
import com.nanomechanic.app.data.local.DiagnosticEntity
import com.nanomechanic.app.data.model.DiagnosticResult
import com.nanomechanic.app.domain.model.InferenceSource
import com.nanomechanic.app.domain.repository.MechanicDiagnosis
import com.nanomechanic.app.domain.repository.MechanicRepository
import com.nanomechanic.app.util.isInternetAvailable
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.SerializationException
import com.google.firebase.ai.InferenceSource as FirebaseInferenceSource

@Singleton
@OptIn(PublicPreviewAPI::class)
class HybridMechanicRepository @Inject constructor(
    private val diagnosticDao: DiagnosticDao,
    @ApplicationContext private val context: Context,
) : MechanicRepository {
    override suspend fun diagnose(
        image: Bitmap,
        isNanoReady: Boolean,
        onProgress: suspend (String) -> Unit,
        onFallback: () -> Unit,
        onInferenceSource: (InferenceSource) -> Unit,
    ): MechanicDiagnosis {
        val isOnline = isInternetAvailable(context)
        return if (isOnline) {
            try {
                runCloudInference(
                    image = image,
                    onProgress = onProgress,
                    onInferenceSource = onInferenceSource,
                )
            } catch (cloudError: CancellationException) {
                throw cloudError
            } catch (cloudError: Exception) {
                if (isNanoReady) {
                    Log.w("Router", "Cloud failed, falling back to Nano", cloudError)
                    onFallback()
                    runNanoInference(
                        image = image,
                        onProgress = onProgress,
                        onInferenceSource = onInferenceSource,
                    )
                } else {
                    val errorMessage = cloudError.localizedMessage ?: "Unknown SDK error"
                    throw Exception("Cloud analysis failed: $errorMessage", cloudError)
                }
            }
        } else {
            if (!isNanoReady) {
                throw Exception("No internet connection and on-device model is not downloaded.")
            }
            runNanoInference(
                image = image,
                onProgress = onProgress,
                onInferenceSource = onInferenceSource,
            )
        }
    }

    private suspend fun runNanoInference(
        image: Bitmap,
        onProgress: suspend (String) -> Unit,
        onInferenceSource: (InferenceSource) -> Unit,
    ): MechanicDiagnosis {
        val nanoModel = createGenerativeModel(
            modelName = DEFAULT_CLOUD_MODEL,
            inferenceMode = InferenceMode.ONLY_ON_DEVICE,
        )
        onProgress("Scanning vehicle component")
        val nanoModelName = nanoModel.onDeviceExtension?.getModelName() ?: "Gemini Nano"
        return runInference(
            generativeModel = nanoModel,
            image = image,
            modelName = nanoModelName,
            inferenceMode = InferenceMode.ONLY_ON_DEVICE,
            onProgress = onProgress,
            onInferenceSource = onInferenceSource,
        )
    }

    private suspend fun runCloudInference(
        image: Bitmap,
        onProgress: suspend (String) -> Unit,
        onInferenceSource: (InferenceSource) -> Unit,
    ): MechanicDiagnosis {
        val fallbackModels = try {
            val remoteConfig = Firebase.remoteConfig
            var fetchFailed = false
            try {
                val configCompleted = kotlinx.coroutines.withTimeoutOrNull(5000L) {
                    remoteConfig.setConfigSettingsAsync(
                        remoteConfigSettings {
                            minimumFetchIntervalInSeconds = if (BuildConfig.DEBUG) 0L else 3600L
                        },
                    ).await()
                    remoteConfig.setDefaultsAsync(
                        mapOf(
                            "fallback_model_chain" to DEFAULT_MODEL_CHAIN.joinToString(","),
                        ),
                    ).await()
                    remoteConfig.fetchAndActivate().await()
                }
                if (configCompleted == null) {
                    fetchFailed = true
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fetchFailed = true
                Log.w("ModelRouter", "Remote Config fetch failed; using hardcoded model chain", e)
            }
            val remoteString = remoteConfig.getString("fallback_model_chain")
            var modelChain = remoteString.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            if (fetchFailed || modelChain.isEmpty()) {
                modelChain = DEFAULT_MODEL_CHAIN
            }

            try {
                val appCheckTokenResult = kotlinx.coroutines.withTimeoutOrNull(5000L) {
                    Firebase.appCheck.getAppCheckToken(false).await()
                }
                when {
                    appCheckTokenResult == null -> {
                        Log.w("AppCheck", "App Check timed out; proceeding with SDK enforcement")
                    }
                    appCheckTokenResult.token.isNotEmpty() -> {
                        Log.d("ModelRouter", "App Check Token acquired")
                    }
                    else -> {
                        Log.w("AppCheck", "Local App Check token is empty; proceeding anyway")
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(
                    "AppCheck",
                    "Local token generation failed (sideloaded APK). Proceeding anyway.",
                    e,
                )
            }
            modelChain
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e.isNetworkFailure()) {
                throw Exception(OFFLINE_CLOUD_MESSAGE, e)
            }
            throw e
        }

        var attempt = 1
        var lastException: Exception? = null
        for (modelName in fallbackModels) {
            when (attempt) {
                1 -> onProgress("Scanning vehicle component")
                2 -> onProgress("Analyzing diagnostic data")
                else -> onProgress("Consulting secure fallback models")
            }
            Log.d("ModelRouter", "Initializing GenerativeModel with: $modelName")
            val generativeModel = createGenerativeModel(
                modelName = modelName,
                inferenceMode = InferenceMode.ONLY_IN_CLOUD,
            )

            try {
                return runInference(
                    generativeModel = generativeModel,
                    image = image,
                    modelName = modelName,
                    inferenceMode = InferenceMode.ONLY_IN_CLOUD,
                    onProgress = onProgress,
                    onInferenceSource = onInferenceSource,
                )
            } catch (e: Exception) {
                Log.e("ModelRouter", "Failed with $modelName: ${e.message}")
                if (e is TimeoutCancellationException) {
                    onProgress("Consulting secure fallback models")
                    delay(800L)
                } else if (e is CancellationException) {
                    throw e
                }
                lastException = e
                attempt++
            }
        }

        val errorMessage = lastException?.localizedMessage ?: "Unknown SDK error"
        throw Exception("Cloud AI blocked: $errorMessage", lastException)
    }

    private fun createGenerativeModel(
        modelName: String,
        inferenceMode: InferenceMode,
    ): GenerativeModel = Firebase.ai(
        backend = GenerativeBackend.googleAI(),
        useLimitedUseAppCheckTokens = true,
    ).generativeModel(
        modelName = modelName,
        generationConfig = if (inferenceMode == InferenceMode.ONLY_IN_CLOUD) {
            generationConfig {
                responseMimeType = "application/json"
            }
        } else {
            null
        },
        onDeviceConfig = OnDeviceConfig(
            mode = inferenceMode,
        ),
    )

    private fun scaleBitmapForNano(bitmap: Bitmap, maxDimension: Int = 800): Bitmap {
        val ratio = Math.min(
            maxDimension.toFloat() / bitmap.width,
            maxDimension.toFloat() / bitmap.height,
        )
        if (ratio >= 1.0f) return bitmap
        val width = (bitmap.width * ratio).toInt()
        val height = (bitmap.height * ratio).toInt()
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }

    private fun extractJsonObject(rawText: String): String {
        val start = rawText.indexOf('{')
        val end = rawText.lastIndexOf('}')
        if (start < 0 || end <= start) {
            throw SerializationException("AI response did not contain a JSON object")
        }
        return rawText.substring(start, end + 1)
    }

    private suspend fun runInference(
        generativeModel: GenerativeModel,
        image: Bitmap,
        modelName: String,
        inferenceMode: InferenceMode,
        onProgress: suspend (String) -> Unit,
        onInferenceSource: (InferenceSource) -> Unit,
    ): MechanicDiagnosis {
        val prompt = if (inferenceMode == InferenceMode.ONLY_ON_DEVICE) {
            val scaledBitmap = scaleBitmapForNano(image)
            val nanoPrompt =
                "$SYSTEM_PROMPT\n\nAnalyze the provided image and return the exact JSON object."
            content {
                image(scaledBitmap)
                text(nanoPrompt)
            }
        } else {
            content {
                text(SYSTEM_PROMPT)
                image(image)
            }
        }
        val response = withTimeout(45000L) {
            generativeModel.generateContent(prompt)
        }
        val rawText = requireNotNull(response.text) {
            "The model returned an empty diagnostic report"
        }
        val rawJson = if (inferenceMode == InferenceMode.ONLY_ON_DEVICE) {
            extractJsonObject(
                rawText
                    .replace("```json", "", ignoreCase = true)
                    .replace("```", "")
                    .trim(),
            )
        } else {
            rawText
        }
        val source = when (val inferenceSource = response.inferenceSource) {
            FirebaseInferenceSource.ON_DEVICE -> InferenceSource.ON_DEVICE
            FirebaseInferenceSource.IN_CLOUD -> InferenceSource.CLOUD_FALLBACK
            else -> error("Unknown inference source: $inferenceSource")
        }
        onInferenceSource(source)
        onProgress("Finalizing AI report")
        Log.d("ModelRouter", "Success with $modelName")
        return MechanicDiagnosis(rawJson = rawJson, modelName = modelName)
    }

    private fun Throwable.isNetworkFailure(): Boolean =
        generateSequence(this) { it.cause }.any { cause ->
            cause is UnknownHostException ||
                cause is ConnectException ||
                cause is SocketTimeoutException ||
                cause is FirebaseNetworkException ||
                cause.message?.contains("network", ignoreCase = true) == true ||
                cause.message?.contains("offline", ignoreCase = true) == true ||
                cause.message?.contains("internet", ignoreCase = true) == true
        }

    suspend fun saveDiagnosisLocally(
        context: Context,
        bitmap: Bitmap,
        result: DiagnosticResult,
        mode: String,
    ) {
        withContext(Dispatchers.IO) {
            val timestamp = System.currentTimeMillis()
            val imageFile = File(context.filesDir, "diagnosis_$timestamp.jpg")
            FileOutputStream(imageFile).use { output ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)) {
                    throw IOException("Failed to encode diagnostic image")
                }
            }
            val diagnostic = DiagnosticEntity(
                timestamp = timestamp,
                partName = result.partName,
                severity = result.severity,
                immediateAction = result.immediateAction,
                canDriveSafely = result.canDriveSafely,
                toolsNeeded = result.toolsNeeded.joinToString(","),
                imagePath = imageFile.absolutePath,
                inferenceMode = mode,
                mapsSearchQuery = result.mapsSearchQuery,
            )
            diagnosticDao.insert(diagnostic)
        }
    }

    suspend fun deleteDiagnosisLocally(entity: DiagnosticEntity) {
        withContext(Dispatchers.IO) {
            val imageFile = File(entity.imagePath)
            if (imageFile.exists() && !imageFile.delete()) {
                throw IOException("Failed to delete diagnostic image")
            }
            diagnosticDao.delete(entity)
        }
    }

    private companion object {
        const val DEFAULT_CLOUD_MODEL = "gemini-3.8-flash"
        val DEFAULT_MODEL_CHAIN =
            listOf("gemini-3.8-flash", "gemini-3.6-flash", "gemini-3.5-flash-lite")
        const val OFFLINE_CLOUD_MESSAGE =
            "No internet connection. Please connect to Wi-Fi or Cellular to use Cloud AI, or wait for the on-device model to download."

        val SYSTEM_PROMPT =
            """
            You are a Master Automotive Technician and Emergency Dispatcher assisting a driver. Analyze the provided image, which may show ANY vehicle component (dashboard warning lights, engine bay parts, exterior body damage, tires, undercarriage, fluid leaks, etc.).

            STRICT RULES:
            1. Image Validation: If the image is NOT a vehicle or car part, you MUST set "partName" to "Unrecognized Image", "severity" to "UNKNOWN", and "immediateAction" to "Please provide a clear image of a car component."
            2. Zero Hallucination: Only diagnose damage or warnings clearly visible in the image. Do not invent unseen issues.
            3. Identify the specific broken component, warning symbol, or damage type.
            4. Assess severity strictly as one of: 'CRITICAL', 'MODERATE', 'LOW', or 'UNKNOWN'.
            5. Provide 1-2 sentences of immediate, actionable safety advice for a stranded driver.
            6. List basic tools needed (e.g., 'Wrench', 'Jack', 'Tow Truck', or 'None').
            7. Emergency Dispatcher Rule: Based directly on your immediateAction, generate "mapsSearchQuery": a concise 2-4 word Google Maps search term for the local service needed (e.g., "24 hour tow truck", "mobile tire repair", "auto parts store"). Do NOT generate generic terms like "mechanic" if they need a tow. You MUST generate a mapsSearchQuery if the vehicle requires assistance, even if severity is "UNKNOWN".

            You MUST return ONLY a valid JSON object matching this exact schema, with no markdown formatting or extra text:
            {
              "partName": "string",
              "severity": "string",
              "immediateAction": "string",
              "canDriveSafely": boolean,
              "toolsNeeded": ["string"],
              "mapsSearchQuery": "string"
            }
            """.trimIndent()
    }
}
