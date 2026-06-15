package com.gameapicapture.shizuku

import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.gameapicapture.IRemoteService
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuRemoteProcess

object ShizukuManager {

    private const val TAG = "ShizukuManager"
    private const val REQUEST_CODE = 1001

    private var remoteService: IRemoteService? = null

    fun isShizukuAvailable(): Boolean {
        return try {
            Shizuku.pingBinder()
        } catch (e: Exception) {
            Log.w(TAG, "Shizuku not available: ${e.message}")
            false
        }
    }

    fun hasPermission(): Boolean {
        return try {
            if (Shizuku.isPreV11() || Shizuku.getVersion() < 11) {
                false
            } else {
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error checking permission: ${e.message}")
            false
        }
    }

    fun requestPermission(listener: Shizuku.OnRequestPermissionResultListener) {
        try {
            if (Shizuku.isPreV11()) return
            Shizuku.addRequestPermissionResultListener(listener)
            Shizuku.requestPermission(REQUEST_CODE)
        } catch (e: Exception) {
            Log.e(TAG, "Error requesting permission: ${e.message}")
        }
    }

    fun removePermissionListener(listener: Shizuku.OnRequestPermissionResultListener) {
        try {
            Shizuku.removeRequestPermissionResultListener(listener)
        } catch (e: Exception) {
            Log.w(TAG, "Error removing listener: ${e.message}")
        }
    }

    /**
     * Creates a file using Shizuku shell execution.
     * Uses `sh -c 'cat > /path/to/file << EOF ... EOF'` approach via Shizuku shell.
     */
    fun createFileWithShizuku(path: String, content: String): Result<Unit> {
        return try {
            if (!isShizukuAvailable() || !hasPermission()) {
                return Result.failure(Exception("Shizuku not available or no permission"))
            }

            // Escape the content for safe shell writing
            val escapedContent = content.replace("'", "'\\''")

            // Build shell command to create parent dirs and write file
            val command = "mkdir -p '${path.substringBeforeLast('/')}' && printf '%s' '$escapedContent' > '$path'"

            val process = Shizuku.newProcess(
                arrayOf("sh", "-c", command),
                null,
                null
            )
            val exitCode = process.waitFor()
            process.destroy()

            if (exitCode == 0) {
                Log.i(TAG, "File created successfully at $path")
                Result.success(Unit)
            } else {
                val error = process.errorStream.bufferedReader().readText()
                Log.e(TAG, "Failed to create file at $path: exit=$exitCode, err=$error")
                Result.failure(Exception("Shell exit code $exitCode: $error"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception creating file: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Checks if a path exists using Shizuku shell.
     */
    fun pathExists(path: String): Boolean {
        return try {
            if (!isShizukuAvailable() || !hasPermission()) return false
            val process = Shizuku.newProcess(
                arrayOf("sh", "-c", "[ -e '$path' ] && echo yes || echo no"),
                null,
                null
            )
            val output = process.inputStream.bufferedReader().readText().trim()
            process.waitFor()
            process.destroy()
            output == "yes"
        } catch (e: Exception) {
            Log.w(TAG, "Error checking path: ${e.message}")
            false
        }
    }
}
