package com.gameapicapture.service

import android.content.Context
import android.util.Log
import com.gameapicapture.model.CapturedRequest
import com.gameapicapture.model.CapturedResponse
import com.gameapicapture.utils.ExportUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LoggingManager(private val context: Context) {

    private val TAG = "LoggingManager"
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
    private val sessionDir: File by lazy {
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        File(context.getExternalFilesDir(null), "captures/session_$ts").also { it.mkdirs() }
    }

    suspend fun logCapture(
        request: CapturedRequest,
        response: CapturedResponse?
    ) = withContext(Dispatchers.IO) {
        try {
            val endpointName = sanitizeFilename(request.endpoint)
            val file = File(sessionDir, "$endpointName.txt")
            val content = ExportUtils.buildEndpointLog(request.endpoint, request, response)
            file.appendText(content)
            Log.d(TAG, "Logged ${request.endpoint} → ${file.absolutePath}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to log capture: ${e.message}", e)
        }
    }

    suspend fun logRawBinary(request: CapturedRequest, response: CapturedResponse?) =
        withContext(Dispatchers.IO) {
            try {
                val endpointName = sanitizeFilename(request.endpoint)
                request.body?.let { body ->
                    val file = File(sessionDir, "${endpointName}_request.bin")
                    file.writeBytes(body)
                }
                response?.body?.let { body ->
                    val file = File(sessionDir, "${endpointName}_response.bin")
                    file.writeBytes(body)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to log binary: ${e.message}", e)
            }
        }

    fun getSessionDirectory(): File = sessionDir

    fun getAllLogFiles(): List<File> =
        sessionDir.listFiles()?.filter { it.extension == "txt" } ?: emptyList()

    private fun sanitizeFilename(name: String): String {
        val clean = name.trimStart('/')
            .replace('/', '_')
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return if (clean.isEmpty()) "unknown" else clean
    }
}
