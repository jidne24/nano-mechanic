package com.nanomechanic.app.ui.scanner

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateValue
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nanomechanic.app.R
import com.nanomechanic.app.presentation.MechanicUiState
import com.nanomechanic.app.presentation.NanoState
import com.nanomechanic.app.ui.components.GlassSecondaryText
import com.nanomechanic.app.ui.components.OrganicButtonContent
import com.nanomechanic.app.ui.components.organicChildGlass
import com.nanomechanic.app.ui.components.organicDarkGlass
import com.nanomechanic.app.ui.components.organicGreenGradient
import com.nanomechanic.app.ui.diagnostic.DiagnosticResultSheet
import com.nanomechanic.app.ui.history.HistoryScreen
import com.nanomechanic.app.ui.theme.NanoBlue
import com.nanomechanic.app.ui.theme.NanoInk
import com.nanomechanic.app.ui.theme.NanoMuted
import com.nanomechanic.app.util.isInternetAvailable

@Composable
fun ScannerScreen(
    state: MechanicUiState,
    nanoState: NanoState,
    userSkippedNanoDownload: Boolean,
    hasCameraPermission: Boolean,
    onStartNanoDownload: () -> Unit,
    onSkipNanoDownload: () -> Unit,
    onRequestCameraPermission: () -> Unit,
    onAnalyzeImage: (Bitmap) -> Unit,
    onAnalyzeImageUri: (Uri) -> Unit,
    onShowError: (String) -> Unit,
    onDismissError: () -> Unit,
    onDismissState: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cameraCaptureController = rememberCameraCaptureController()
    var showHistorySheet by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val captureErrorMessage = stringResource(R.string.error_capture)
    val offlineErrorMessage = stringResource(R.string.error_offline_no_nano)
    fun canStartAnalysis(): Boolean {
        val isOffline = !isInternetAvailable(context)
        val isNanoReady = nanoState is NanoState.Ready
        return if (isOffline && !isNanoReady) {
            onShowError(offlineErrorMessage)
            false
        } else {
            true
        }
    }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onAnalyzeImageUri(uri)
        }
    }

    val isAnalyzing = state is MechanicUiState.Loading
    val isReportVisible = state is MechanicUiState.Success || state is MechanicUiState.Error
    val isHistoryOpen = showHistorySheet
    val capturedImage = when (state) {
        is MechanicUiState.Loading -> state.capturedImage
        is MechanicUiState.Success -> state.capturedImage
        is MechanicUiState.Error -> state.bitmap
        else -> null
    }
    val showCapturedImage = !isHistoryOpen &&
        (isAnalyzing || isReportVisible) &&
        capturedImage != null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White),
    ) {
        when {
            showCapturedImage -> capturedImage.let { bitmap ->
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.captured_photo),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
            hasCameraPermission -> CameraPreview(
                imageCapture = cameraCaptureController.imageCapture,
                onCaptureError = { onShowError(captureErrorMessage) },
                modifier = Modifier.fillMaxSize(),
            )
            else -> CameraPermissionContent(
                onEnableCamera = onRequestCameraPermission,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
        ) {
            if (
                hasCameraPermission &&
                !isAnalyzing &&
                !isReportVisible &&
                !isHistoryOpen
            ) {
                ScannerInstructions(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, bottom = 36.dp),
                )
            }

            AnimatedVisibility(
                visible = !isReportVisible && !isHistoryOpen,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                CaptureDock(
                    state = state,
                    onCapture = {
                        if (canStartAnalysis()) {
                            if (hasCameraPermission) {
                                cameraCaptureController.capture(
                                    onImageCaptured = onAnalyzeImage,
                                    onCaptureError = { onShowError(captureErrorMessage) },
                                )
                            } else {
                                onRequestCameraPermission()
                            }
                        }
                    },
                    onGalleryClick = {
                        if (canStartAnalysis()) {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        }
                    },
                    onHistoryClick = { showHistorySheet = true },
                )
            }
        }

        AnimatedVisibility(
            visible = !userSkippedNanoDownload &&
                !isAnalyzing &&
                !isReportVisible &&
                !isHistoryOpen &&
                (nanoState is NanoState.NeedsDownload || nanoState is NanoState.Downloading),
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                NanoDownloadModal(
                    nanoState = nanoState,
                    onDownload = onStartNanoDownload,
                    onLater = onSkipNanoDownload,
                )
            }
        }

        if (showHistorySheet) {
            HistoryScreen(
                onDismiss = { showHistorySheet = false },
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (state is MechanicUiState.Error) {
            ErrorOverlay(
                message = state.message,
                onDismiss = onDismissError,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        if (state is MechanicUiState.Success) {
            DiagnosticResultSheet(
                result = state.result,
                inferenceSource = state.inferenceSource,
                onDismiss = onDismissState,
            )
        }
    }
}

@Composable
private fun ScannerInstructions(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.scanner_title),
            modifier = Modifier.padding(horizontal = 32.dp),
            style = MaterialTheme.typography.titleMedium.copy(
                color = Color.White,
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.8f),
                    offset = Offset(0f, 2f),
                    blurRadius = 4f,
                ),
            ),
            fontSize = 25.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.3.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.scanner_guidance),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            style = MaterialTheme.typography.titleMedium.copy(
                color = Color.White,
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.8f),
                    offset = Offset(0f, 2f),
                    blurRadius = 4f,
                ),
            ),
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun NanoDownloadModal(
    nanoState: NanoState,
    onDownload: () -> Unit,
    onLater: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .padding(24.dp)
            .organicDarkGlass(RoundedCornerShape(32.dp))
            .padding(24.dp),
    ) {
        Text(
            text = stringResource(R.string.offline_ai_available),
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.nano_download_message),
            style = MaterialTheme.typography.bodyMedium,
            color = GlassSecondaryText,
        )
        Spacer(Modifier.height(24.dp))
        if (nanoState is NanoState.Downloading) {
            val progress = nanoState.progress
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50)),
                color = Color(0xFF9FB296),
                trackColor = Color.White.copy(alpha = 0.1f),
            )
            Text(
                text = stringResource(
                    R.string.nano_download_progress,
                    (progress * 100).toInt(),
                ),
                modifier = Modifier.padding(top = 8.dp),
                color = Color.White,
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onLater) {
                    Text(
                        text = stringResource(R.string.later),
                        color = GlassSecondaryText,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onDownload,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = OrganicButtonContent,
                    ),
                ) {
                    Text(stringResource(R.string.download))
                }
            }
        }
    }
}

@Composable
private fun CameraPermissionContent(onEnableCamera: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = Color.White.copy(alpha = 0.94f),
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = NanoBlue,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.camera_permission_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = NanoInk,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.camera_permission_message),
                style = MaterialTheme.typography.bodyMedium,
                color = NanoMuted,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onEnableCamera,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = OrganicButtonContent,
                ),
            ) {
                Text(stringResource(R.string.enable_camera))
            }
        }
    }
}

@Composable
private fun ErrorOverlay(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .padding(horizontal = 32.dp)
            .fillMaxWidth()
            .organicChildGlass(RoundedCornerShape(24.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Rounded.Warning,
            contentDescription = null,
            modifier = Modifier.size(40.dp),
            tint = Color(0xFFB42318),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = OrganicButtonContent,
            ),
        ) {
            Text(stringResource(R.string.dismiss))
        }
    }
}

@Composable
private fun CaptureDock(
    state: MechanicUiState,
    onCapture: () -> Unit,
    onGalleryClick: () -> Unit,
    onHistoryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
            .background(organicGreenGradient)
            .navigationBarsPadding(),
    ) {
        AnimatedContent(
            targetState = state,
            contentKey = { it is MechanicUiState.Loading },
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp),
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            contentAlignment = Alignment.Center,
            label = "captureDockContent",
        ) { targetState ->
            when (targetState) {
                is MechanicUiState.Loading -> LoadingDockContent(
                    message = targetState.message,
                    modifier = Modifier.fillMaxSize(),
                )

                else -> Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 26.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GalleryAction(onClick = onGalleryClick)
                    CaptureAction(onClick = onCapture)
                    HistoryAction(onClick = onHistoryClick)
                }
            }
        }
    }
}

@Composable
private fun LoadingDockContent(message: String, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "loadingEllipsis")
    val dotCount by transition.animateValue(
        initialValue = 0,
        targetValue = 3,
        typeConverter = Int.VectorConverter,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "loadingDots",
    )
    val dots = ".".repeat(dotCount)

    Column(
        modifier = modifier.padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
            )
            Box(modifier = Modifier.width(24.dp)) {
                Text(
                    text = dots,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun GalleryAction(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = onClick,
            modifier = Modifier.size(50.dp),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White.copy(alpha = 0.08f),
                contentColor = Color.White,
            ),
            contentPadding = PaddingValues(0.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.PhotoLibrary,
                contentDescription = stringResource(R.string.choose_from_gallery),
                tint = Color.White,
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = stringResource(R.string.gallery),
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun CaptureAction(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(78.dp)
                .border(3.dp, Color.White, CircleShape)
                .padding(6.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = stringResource(R.string.capture_and_diagnose),
                tint = Color.White,
                modifier = Modifier.size(29.dp),
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.capture),
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun HistoryAction(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.width(50.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = onClick,
            modifier = Modifier.size(50.dp),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White.copy(alpha = 0.08f),
                contentColor = Color.White,
            ),
            contentPadding = PaddingValues(0.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = stringResource(R.string.history),
                tint = Color.White,
                modifier = Modifier.size(25.dp),
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = stringResource(R.string.history),
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}
