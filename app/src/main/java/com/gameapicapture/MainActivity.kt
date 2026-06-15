package com.gameapicapture

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.gameapicapture.ui.screens.MainCaptureScreen
import com.gameapicapture.ui.screens.RequestDetailScreen
import com.gameapicapture.ui.screens.ShizukuCheckScreen
import com.gameapicapture.ui.theme.GameAPICaptureTheme
import com.gameapicapture.viewmodel.CaptureViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: CaptureViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GameAPICaptureTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val uiState by viewModel.uiState.collectAsState()
                    val navController = rememberNavController()

                    // Always gate on Shizuku before allowing access
                    if (!uiState.shizukuAvailable || !uiState.shizukuPermissionGranted) {
                        ShizukuCheckScreen(
                            shizukuAvailable = uiState.shizukuAvailable,
                            permissionGranted = uiState.shizukuPermissionGranted,
                            onRequestPermission = { viewModel.requestShizukuPermission() },
                            onRetryCheck = { viewModel.checkShizukuStatus() }
                        )
                    } else {
                        NavHost(
                            navController = navController,
                            startDestination = "capture"
                        ) {
                            composable("capture") {
                                MainCaptureScreen(
                                    uiState = uiState,
                                    onStartCapture = { viewModel.startCapture() },
                                    onStopCapture = { viewModel.stopCapture() },
                                    onClearCaptures = { viewModel.clearCaptures() },
                                    onSearchChanged = { viewModel.setSearchQuery(it) },
                                    onEndpointFilterChanged = { viewModel.setEndpointFilter(it) },
                                    onRequestSelected = { requestId ->
                                        navController.navigate("detail/$requestId")
                                    },
                                    onDismissError = { viewModel.dismissError() }
                                )
                            }
                            composable("detail/{requestId}") { backStack ->
                                val requestId = backStack.arguments?.getString("requestId") ?: return@composable
                                val request = uiState.requests.find { it.id == requestId }
                                val response = uiState.responses[requestId]
                                if (request != null) {
                                    RequestDetailScreen(
                                        request = request,
                                        response = response,
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
