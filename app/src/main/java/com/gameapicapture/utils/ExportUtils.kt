package com.gameapicapture.utils

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.gameapicapture.model.CapturedRequest
import com.gameapicapture.model.CapturedResponse
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExportUtils {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)

    fun buildRequestText(req: CapturedRequest): String {
        val sb = StringBuilder()
        sb.appendLine("=== REQUEST ===")
        sb.appendLine("Time     : ${dateFormat.format(Date(req.timestamp))}")
        sb.appendLine("Method   : ${req.method}")
        sb.appendLine("URL      : ${req.url}")
        sb.appendLine("Endpoint : ${req.endpoint}")
        sb.appendLine()
        sb.appendLine("--- Headers ---")
        sb.appendLine(req.headersAsString())
        sb.appendLine()
        sb.appendLine("--- Body (Text) ---")
        sb.appendLine(req.bodyText ?: "(empty)")
        sb.appendLine()
        sb.appendLine("--- Body (Hex) ---")
        sb.appendLine(req.bodyHex ?: "(empty)")
        return sb.toString()
    }

    fun buildResponseText(req: CapturedRequest, res: CapturedResponse): String {
        val sb = StringBuilder()
        sb.appendLine("=== RESPONSE ===")
        sb.appendLine("Time       : ${dateFormat.format(Date(res.timestamp))}")
        sb.appendLine("Endpoint   : ${res.endpoint}")
        sb.appendLine("Status     : ${res.statusCode} ${res.statusMessage}")
        sb.appendLine("Duration   : ${res.durationMs}ms")
        sb.appendLine()
        sb.appendLine("--- Headers ---")
        sb.appendLine(res.headersAsString())
        sb.appendLine()
        sb.appendLine("--- Body (Text) ---")
        sb.appendLine(res.bodyText ?: "(empty)")
        sb.appendLine()
        sb.appendLine("--- Body (Hex) ---")
        sb.appendLine(res.bodyHex ?: "(empty)")
        return sb.toString()
    }

    fun buildEndpointLog(
        endpoint: String,
        request: CapturedRequest,
        response: CapturedResponse?
    ): String {
        val sb = StringBuilder()
        sb.appendLine("========================================")
        sb.appendLine("ENDPOINT: $endpoint")
        sb.appendLine("========================================")
        sb.appendLine()
        sb.appendLine(buildRequestText(request))
        sb.appendLine()
        if (response != null) {
            sb.appendLine(buildResponseText(request, response))
        } else {
            sb.appendLine("=== RESPONSE: Not yet received ===")
        }
        sb.appendLine()
        return sb.toString()
    }

    fun exportAllToFile(
        context: Context,
        requests: List<CapturedRequest>,
        responses: Map<String, CapturedResponse>
    ): File {
        val dir = File(context.getExternalFilesDir(null), "exports")
        dir.mkdirs()
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "capture_$ts.txt")
        file.bufferedWriter().use { writer ->
            requests.forEach { req ->
                val res = responses[req.id]
                writer.write(buildEndpointLog(req.endpoint, req, res))
            }
        }
        return file
    }

    fun shareFile(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export Capture Logs"))
    }
}
