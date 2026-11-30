package com.nanomechanic.app.presentation

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.DownloadStatus
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.InferenceMode
import com.google.firebase.ai.OnDeviceConfig
import com.google.firebase.ai.OnDeviceExtension
import com.google.firebase.ai.OnDeviceModelStatus
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.PublicPreviewAPI
import com.nanomechanic.app.R
import com.nanomechanic.app.data.HybridMechanicRepository
import com.nanomechanic.app.data.model.DiagnosticResult
import com.nanomechanic.app.domain.model.InferenceSource
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

sealed class NanoState {
    object Checking : NanoState()
    object Unsupported : NanoState()
    object NeedsDownload : NanoState()
    data class Downloading(val progress: Float) : NanoState()
    object Ready : NanoState()
}

sealed interface MechanicUiState {
    data object Idle : MechanicUiState
    data class Loading(
        val message: String,
        val capturedImage: Bitmap,
    ) : MechanicUiState
    data class Success(
        val result: DiagnosticResult,
        val capturedImage: Bitmap,
        val inferenceSource: InferenceSource,
    ) : MechanicUiState
    data class Error(
        val message: String,
        val bitmap: Bitmap? = null,
    ) : MechanicUiState
}

@HiltViewModel
@OptIn(PublicPreviewAPI::class)
class MechanicViewModel @Inject constructor(
    private val repository: HybridMechanicRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    private val _state = MutableStateFlow<MechanicUiState>(MechanicUiState.Idle)
    val state: StateFlow<MechanicUiState> = _state.asStateFlow()
    private val _nanoState = MutableStateFlow<NanoState>(NanoState.Checking)
    val nanoState = _nanoState.asStateFlow()
    private val _userSkippedNanoDownload = MutableStateFlow(false)
    val userSkippedNanoDownloadState = _userSkippedNanoDownload.asStateFlow()
    var userSkippedNanoDownload: Boolean
        get() = _userSkippedNanoDownload.value
        set(value) {
            _userSkippedNanoDownload.value = value
        }
    private var nanoOperationJob: Job? = null
    private val diagnosticJson = Json { ignoreUnknownKeys = true }

    fun checkNanoAvailability(context: Context) {
        launchNanoOperation(downloadIfNeeded = false)
    }

    fun startNanoDownload(context: Context) {
        launchNanoOperation(downloadIfNeeded = true)
    }

    private fun launchNanoOperation(downloadIfNeeded: Boolean) {
        if (nanoOperationJob?.isActive == true) return

        _nanoState.value = if (downloadIfNeeded) {
            NanoState.Downloading(0f)
        } else {
            NanoState.Checking
        }
        nanoOperationJob = viewModelScope.launch {
            try {
                val extension = createNanoModel().onDeviceExtension
                if (extension == null) {
                    _nanoState.value = NanoState.Unsupported
                    return@launch
                }
                when (val status = extension.checkStatus()) {
                    OnDeviceModelStatus.AVAILABLE -> _nanoState.value = NanoState.Ready
                    OnDeviceModelStatus.DOWNLOADABLE -> {
                        if (downloadIfNeeded) {
                            downloadNanoModel(extension)
                        } else {
                            _nanoState.value = NanoState.NeedsDownload
                        }
                    }
                    OnDeviceModelStatus.DOWNLOADING -> downloadNanoModel(extension)
                    OnDeviceModelStatus.UNAVAILABLE -> _nanoState.value = NanoState.Unsupported
                    else -> {
                        Log.w("MechanicViewModel", "Unknown on-device model status: $status")
                        _nanoState.value = NanoState.Unsupported
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MechanicViewModel", "Unable to check Gemini Nano availability", e)
                _nanoState.value = if (downloadIfNeeded) {
                    NanoState.NeedsDownload
                } else {
                    NanoState.Unsupported
                }
            }
        }
    }

    private fun createNanoModel(): GenerativeModel = Firebase.ai(
        backend = GenerativeBackend.googleAI(),
        useLimitedUseAppCheckTokens = true,
    ).generativeModel(
        modelName = "gemini-3.8-flash",
        onDeviceConfig = OnDeviceConfig(
            mode = InferenceMode.ONLY_ON_DEVICE,
        ),
    )

    private suspend fun downloadNanoModel(extension: OnDeviceExtension) {
        var bytesToDownload = 0L
        _nanoState.value = NanoState.Downloading(0f)
        try {
            extension.download().collect { status ->
                when (status) {
                    is DownloadStatus.DownloadStarted -> {
                        bytesToDownload = status.bytesToDownload
                        _nanoState.value = NanoState.Downloading(0f)
                    }
                    is DownloadStatus.DownloadInProgress -> {
                        val progress = if (bytesToDownload > 0L) {
                            (status.totalBytesDownloaded.toFloat() / bytesToDownload.toFloat())
                                .coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        _nanoState.value = NanoState.Downloading(progress)
                    }
                    DownloadStatus.DownloadCompleted -> _nanoState.value = NanoState.Ready
                    is DownloadStatus.DownloadFailed -> {
                        Log.e("MechanicViewModel", "Gemini Nano download failed", status.exception)
                        _nanoState.value = NanoState.NeedsDownload
                    }
                    else -> Unit
                }
            }
            if (_nanoState.value is NanoState.Downloading) {
                _nanoState.value = if (extension.checkStatus() == OnDeviceModelStatus.AVAILABLE) {
                    NanoState.Ready
                } else {
                    NanoState.NeedsDownload
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("MechanicViewModel", "Gemini Nano download failed", e)
            _nanoState.value = NanoState.NeedsDownload
        }
    }

    fun analyzeImageFromUri(context: Context, uri: Uri) {
        if (_state.value is MechanicUiState.Loading) return

        viewModelScope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    GalleryBitmapDecoder.decode(context.contentResolver, uri)
                }
                if (bitmap == null) {
                    _state.value = MechanicUiState.Error(context.getString(R.string.error_gallery))
                } else {
                    analyzeImage(bitmap)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val errorMessage = when (e) {
                    is java.net.UnknownHostException, is java.net.ConnectException ->
                        "No internet connection. Cloud fallback requires a network."
                    is SecurityException -> "Permission denied to access this image."
                    else -> e.localizedMessage ?: "An unknown error occurred during analysis."
                }
                _state.value = MechanicUiState.Error(errorMessage)
            }
        }
    }

    fun analyzeImage(bitmap: Bitmap) {
        if (_state.value is MechanicUiState.Loading) return

        _state.update {
            MechanicUiState.Loading(
                message = "Initializing Hybrid AI Diagnostics...",
                capturedImage = bitmap,
            )
        }
        val isNanoReady = _nanoState.value is NanoState.Ready
        viewModelScope.launch {
            var inferenceSource: InferenceSource? = null
            try {
                Log.d("MechanicViewModel", "Starting AI generation...")
                val onFallback = {
                    _state.update {
                        MechanicUiState.Loading(
                            message = "Cloud unavailable. Switching to on-device AI...",
                            capturedImage = bitmap,
                        )
                    }
                }
                val onInferenceSource: (InferenceSource) -> Unit = { inferenceSource = it }
                val onProgress: suspend (String) -> Unit = { message ->
                    _state.update {
                        MechanicUiState.Loading(
                            message = message,
                            capturedImage = bitmap,
                        )
                    }
                }
                val diagnosis = repository.diagnose(
                    image = bitmap,
                    isNanoReady = isNanoReady,
                    onProgress = onProgress,
                    onFallback = onFallback,
                    onInferenceSource = onInferenceSource,
                )
                val source = requireNotNull(inferenceSource) {
                    "The repository did not report an inference source"
                }
                val result = diagnosticJson.decodeFromString<DiagnosticResult>(diagnosis.rawJson).copy(
                    inferenceMode = diagnosis.modelName,
                )
                _state.update {
                    MechanicUiState.Success(
                        result = result,
                        capturedImage = bitmap,
                        inferenceSource = source,
                    )
                }
                Log.d("MechanicViewModel", "AI success. Saving diagnosis locally...")
                viewModelScope.launch(Dispatchers.IO) {
                    try {
                        repository.saveDiagnosisLocally(
                            context = context,
                            bitmap = bitmap,
                            result = result,
                            mode = result.inferenceMode,
                        )
                        Log.d("MechanicViewModel", "Diagnosis saved locally.")
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e("MechanicViewModel", "Local save failed: ${e.message}", e)
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.w("MechanicViewModel", "AI analysis timed out", e)
                _state.value = MechanicUiState.Error(
                    message = "The AI analysis timed out. Please try again.",
                    bitmap = bitmap,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MechanicViewModel", "Exception: ${e.message}", e)
                val errorMessage = when (e) {
                    is java.net.UnknownHostException, is java.net.ConnectException ->
                        "No internet connection. Cloud fallback requires a network."
                    is SecurityException -> "Permission denied to access this image."
                    is SerializationException ->
                        "The AI returned an unreadable report. Please retake the photo."
                    else -> e.localizedMessage ?: "An unknown error occurred during analysis."
                }
                _state.value = MechanicUiState.Error(
                    message = errorMessage,
                    bitmap = bitmap,
                )
            }
        }
    }

    fun showError(message: String) {
        _state.update { MechanicUiState.Error(message) }
    }

    fun resetToIdle() {
        _state.value = MechanicUiState.Idle
    }
}
