package com.nanomechanic.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nanomechanic.app.presentation.MechanicViewModel
import com.nanomechanic.app.ui.scanner.ScannerScreen
import com.nanomechanic.app.ui.theme.NanoMechanicTheme
import dagger.hilt.android.AndroidEntryPoint

private const val SCANNER_ROUTE = "scanner"

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            NanoMechanicTheme {
                val viewModel: MechanicViewModel = hiltViewModel()
                val state by viewModel.state.collectAsStateWithLifecycle()
                val nanoState by viewModel.nanoState.collectAsStateWithLifecycle()
                val userSkippedNanoDownload by viewModel.userSkippedNanoDownloadState
                    .collectAsStateWithLifecycle()
                val context = LocalContext.current
                var hasCameraPermission by remember {
                    mutableStateOf(
                        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                            PackageManager.PERMISSION_GRANTED,
                    )
                }
                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission(),
                ) { granted ->
                    hasCameraPermission = granted
                }
                val navController = rememberNavController()
                val currentBackStackEntry by navController.currentBackStackEntryAsState()

                LaunchedEffect(viewModel, context) {
                    viewModel.checkNanoAvailability(context)
                }
                LaunchedEffect(currentBackStackEntry) {
                    if (
                        currentBackStackEntry?.destination?.route == SCANNER_ROUTE &&
                        !hasCameraPermission
                    ) {
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = SCANNER_ROUTE,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    composable(
                        route = SCANNER_ROUTE,
                        enterTransition = {
                            slideIntoContainer(
                                AnimatedContentTransitionScope.SlideDirection.Left,
                                animationSpec = tween(400),
                            ) + fadeIn()
                        },
                        exitTransition = {
                            slideOutOfContainer(
                                AnimatedContentTransitionScope.SlideDirection.Left,
                                animationSpec = tween(400),
                            ) + fadeOut()
                        },
                        popEnterTransition = {
                            slideIntoContainer(
                                AnimatedContentTransitionScope.SlideDirection.Right,
                                animationSpec = tween(400),
                            ) + fadeIn()
                        },
                        popExitTransition = {
                            slideOutOfContainer(
                                AnimatedContentTransitionScope.SlideDirection.Right,
                                animationSpec = tween(400),
                            ) + fadeOut()
                        },
                    ) {
                        ScannerScreen(
                            state = state,
                            nanoState = nanoState,
                            userSkippedNanoDownload = userSkippedNanoDownload,
                            hasCameraPermission = hasCameraPermission,
                            onStartNanoDownload = { viewModel.startNanoDownload(context) },
                            onSkipNanoDownload = { viewModel.userSkippedNanoDownload = true },
                            onRequestCameraPermission = {
                                permissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            onAnalyzeImage = { bitmap ->
                                viewModel.analyzeImage(bitmap)
                            },
                            onAnalyzeImageUri = { uri ->
                                viewModel.analyzeImageFromUri(context, uri)
                            },
                            onShowError = viewModel::showError,
                            onDismissError = viewModel::resetToIdle,
                            onDismissState = viewModel::resetToIdle,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}
