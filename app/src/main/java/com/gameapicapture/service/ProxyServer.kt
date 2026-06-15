package com.gameapicapture.service

import android.util.Log
import com.gameapicapture.model.CapturedRequest
import com.gameapicapture.model.CapturedResponse
import com.gameapicapture.utils.HexUtils
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class ProxyServer(
    private val scope: CoroutineScope,
    private val onCapture: (CapturedRequest, CapturedResponse) -> Unit,
    private val onLog: (String) -> Unit
) : NanoHTTPD("127.0.0.1", 8080) {

    private val TAG = "ProxyServer"
    private val REAL_BASE_URL = "https://clientbp.ggpolarbear.com"

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    override fun serve(session: IHTTPSession): Response {
        val method = session.method.name
        val path = session.uri
        val endpoint = extractEndpoint(path)
        val startTime = System.currentTimeMillis()

        onLog("→ $method $path")

        // Read request headers
        val reqHeaders = session.headers.toMutableMap()

        // Read request body
        val bodyBytes: ByteArray? = try {
            val contentLength = reqHeaders["content-length"]?.toLongOrNull() ?: 0L
            if (contentLength > 0) {
                val buf = ByteArray(contentLength.toInt())
                session.inputStream.read(buf)
                buf
            } else null
        } catch (e: Exception) {
            Log.w(TAG, "Could not read body: ${e.message}")
            null
        }

        val bodyText = bodyBytes?.let {
            try { String(it, Charsets.UTF_8) } catch (e: Exception) { null }
        }
        val bodyHex = HexUtils.toHexString(bodyBytes)

        val capturedRequest = CapturedRequest(
            method = method,
            url = "$REAL_BASE_URL$path",
            endpoint = endpoint,
            headers = reqHeaders,
            body = bodyBytes,
            bodyText = bodyText,
            bodyHex = bodyHex
        )

        // Forward to real server
        return try {
            val realResponse = forwardRequest(method, path, reqHeaders, bodyBytes)
            val duration = System.currentTimeMillis() - startTime
            val respBodyBytes = realResponse.body?.bytes()
            val respBodyText = respBodyBytes?.let {
                try { String(it, Charsets.UTF_8) } catch (e: Exception) { null }
            }
            val respBodyHex = HexUtils.toHexString(respBodyBytes)

            val respHeaders = mutableMapOf<String, String>()
            realResponse.headers.forEach { (name, value) -> respHeaders[name] = value }

            val capturedResponse = CapturedResponse(
                requestId = capturedRequest.id,
                statusCode = realResponse.code,
                statusMessage = realResponse.message,
                endpoint = endpoint,
                headers = respHeaders,
                body = respBodyBytes,
                bodyText = respBodyText,
                bodyHex = respBodyHex,
                durationMs = duration
            )

            onLog("← ${realResponse.code} $endpoint (${duration}ms)")

            scope.launch { onCapture(capturedRequest, capturedResponse) }

            val mimeType = respHeaders["content-type"] ?: "application/octet-stream"
            val response = newFixedLengthResponse(
                Response.Status.lookup(realResponse.code),
                mimeType,
                respBodyBytes?.inputStream(),
                (respBodyBytes?.size ?: 0).toLong()
            )
            // Copy response headers (skip content-length/transfer-encoding)
            respHeaders.forEach { (k, v) ->
                if (!k.equals("content-length", true) && !k.equals("transfer-encoding", true)) {
                    response.addHeader(k, v)
                }
            }
            realResponse.close()
            response

        } catch (e: IOException) {
            onLog("✗ Error forwarding $endpoint: ${e.message}")
            Log.e(TAG, "Forward error", e)
            scope.launch { onCapture(capturedRequest, buildErrorResponse(capturedRequest.id, endpoint, e)) }
            newFixedLengthResponse(
                Response.Status.INTERNAL_ERROR,
                "text/plain",
                "Proxy error: ${e.message}"
            )
        }
    }

    private fun forwardRequest(
        method: String,
        path: String,
        headers: Map<String, String>,
        body: ByteArray?
    ): okhttp3.Response {
        val url = "$REAL_BASE_URL$path"
        val contentType = headers["content-type"]?.toMediaTypeOrNull()

        val reqBody = when {
            body != null && method !in listOf("GET", "HEAD", "DELETE") ->
                body.toRequestBody(contentType)
            method !in listOf("GET", "HEAD") ->
                ByteArray(0).toRequestBody(contentType)
            else -> null
        }

        val builder = Request.Builder().url(url)
        headers.forEach { (k, v) ->
            // Skip hop-by-hop headers
            if (k.lowercase() !in listOf("host", "connection", "transfer-encoding",
                    "content-length", "keep-alive", "proxy-authenticate",
                    "proxy-authorization", "te", "trailers", "upgrade")) {
                try { builder.addHeader(k, v) } catch (e: Exception) { /* skip invalid */ }
            }
        }
        // Set real host
        builder.header("Host", "clientbp.ggpolarbear.com")

        val request = builder.method(method, reqBody).build()
        return httpClient.newCall(request).execute()
    }

    private fun buildErrorResponse(
        requestId: String,
        endpoint: String,
        e: Exception
    ): CapturedResponse = CapturedResponse(
        requestId = requestId,
        statusCode = 503,
        statusMessage = "Proxy Error",
        endpoint = endpoint,
        headers = emptyMap(),
        body = null,
        bodyText = e.message,
        bodyHex = null,
        durationMs = -1
    )

    private fun extractEndpoint(path: String): String {
        val withoutQuery = path.split("?").first()
        val parts = withoutQuery.trimStart('/').split("/")
        return parts.firstOrNull { it.isNotEmpty() }?.let { "/$it" } ?: path
    }
}
