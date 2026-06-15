package com.gameapicapture.viewmodel

import android.app.Application
import android.content.pm.PackageManager
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gameapicapture.model.CapturedRequest
import com.gameapicapture.model.CapturedResponse
import com.gameapicapture.model.LogEntry
import com.gameapicapture.model.LogLevel
import com.gameapicapture.service.ProxyForegroundService
import com.gameapicapture.service.ShizukuFileService
import com.gameapicapture.shizuku.ShizukuManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku

data class CaptureUiState(
    val shizukuAvailable: Boolean = false,
    val shizukuPermissionGranted: Boolean = false,
    val isCapturing: Boolean = false,
    val requests: List<CapturedRequest> = emptyList(),
    val responses: Map<String, CapturedResponse> = emptyMap(),
    val logs: List<LogEntry> = emptyList(),
    val searchQuery: String = "",
    val selectedEndpointFilter: String? = null,
    val fileWriteStatus: String = "",
    val errorMessage: String? = null
) {
    val filteredRequests: List<CapturedRequest>
        get() {
            var list = requests
            if (searchQuery.isNotBlank()) {
                list = list.filter {
                    it.endpoint.contains(searchQuery, ignoreCase = true) ||
                            it.url.contains(searchQuery, ignoreCase = true) ||
                            it.bodyText?.contains(searchQuery, ignoreCase = true) == true
                }
            }
            if (selectedEndpointFilter != null) {
                list = list.filter { it.endpoint == selectedEndpointFilter }
            }
            return list
        }

    val allEndpoints: List<String>
        get() = requests.map { it.endpoint }.distinct().sorted()
}

class CaptureViewModel(application: Application) : AndroidViewModel(application) {

    private val TAG = "CaptureViewModel"
    private val _uiState = MutableStateFlow(CaptureUiState())
    val uiState: StateFlow<CaptureUiState> = _uiState.asStateFlow()

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
        val granted = grantResult == PackageManager.PERMISSION_GRANTED
        _uiState.update { it.copy(shizukuPermissionGranted = granted) }
        appendLog(LogLevel.INFO, "Shizuku", if (granted) "Permission granted" else "Permission denied")
    }

    init {
        setupServiceCallbacks()
        startShizukuPolling()
    }

    private fun setupServiceCallbacks() {
        ProxyForegroundService.captureCallback = { req, res ->
            _uiState.update { state ->
                state.copy(
                    requests = listOf(req) + state.requests,
                    responses = state.responses + (req.id to res)
                )
            }
        }
        ProxyForegroundService.logCallback = { msg ->
            appendLog(LogLevel.INFO, "Proxy", msg)
        }
    }

    private fun startShizukuPolling() {
        viewModelScope.launch {
            while (true) {
                checkShizukuStatus()
                delay(2000)
            }
        }
    }

    fun checkShizukuStatus() {
        val available = ShizukuManager.isShizukuAvailable()
        val granted = if (available) ShizukuManager.hasPermission() else false
        _uiState.update { it.copy(shizukuAvailable = available, shizukuPermissionGranted = granted) }
    }

    fun requestShizukuPermission() {
        ShizukuManager.requestPermission(permissionListener)
        appendLog(LogLevel.INFO, "Shizuku", "Requesting permission...")
    }

    fun startCapture() {
        viewModelScope.launch(Dispatchers.IO) {
            appendLog(LogLevel.INFO, "Capture", "Writing localconfig.json via Shizuku...")

            val results = ShizukuFileService.writeLocalConfigFiles()
            val statusLines = results.joinToString("\n") { r ->
                if (r.success) "✓ ${r.path}" else "✗ ${r.path}: ${r.error}"
            }
            _uiState.update { it.copy(fileWriteStatus = statusLines) }
            appendLog(
                if (results.all { it.success }) LogLevel.INFO else LogLevel.WARNING,
                "FileService",
                statusLines
            )

            appendLog(LogLevel.INFO, "Proxy", "Starting embedded proxy server...")
            ProxyForegroundService.start(getApplication())
            _uiState.update { it.copy(isCapturing = true, errorMessage = null) }
        }
    }

    fun stopCapture() {
        viewModelScope.launch(Dispatchers.IO) {
            ProxyForegroundService.stop(getApplication())
            ShizukuFileService.removeLocalConfigFiles()
            _uiState.update { it.copy(isCapturing = false) }
            appendLog(LogLevel.INFO, "Capture", "Capture stopped. localconfig.json removed.")
        }
    }

    fun clearCaptures() {
        _uiState.update { it.copy(requests = emptyList(), responses = emptyMap()) }
        appendLog(LogLevel.DEBUG, "Capture", "Captures cleared")
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setEndpointFilter(endpoint: String?) {
        _uiState.update { it.copy(selectedEndpointFilter = endpoint) }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun appendLog(level: LogLevel, tag: String, message: String) {
        val entry = LogEntry(level = level, tag = tag, message = message)
        _uiState.update { state ->
            state.copy(logs = state.logs + entry)
        }
        Log.d(TAG, "[$tag] $message")
    }

    override fun onCleared() {
        super.onCleared()
        ShizukuManager.removePermissionListener(permissionListener)
        ProxyForegroundService.captureCallback = null
        ProxyForegroundService.logCallback = null
    }
}
