package com.gameapicapture.shizuku

import android.content.Context
import android.util.Log
import java.io.File

/**
 * This service runs inside the Shizuku privileged process.
 * It has shell/root-level access so it can read/write Android/data directories directly.
 */
class ShizukuUserService : IRemoteService.Stub() {

    private val TAG = "ShizukuUserService"

    override fun getVersion(): Int = 1

    override fun createFile(path: String, content: String) {
        try {
            val file = File(path)
            file.parentFile?.mkdirs()
            file.writeText(content, Charsets.UTF_8)
            Log.i(TAG, "Created file: $path")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create $path: ${e.message}")
            throw RuntimeException("createFile failed: ${e.message}")
        }
    }

    override fun fileExists(path: String): Boolean {
        return try {
            File(path).exists()
        } catch (e: Exception) {
            false
        }
    }

    override fun deleteFile(path: String) {
        try {
            File(path).delete()
            Log.i(TAG, "Deleted file: $path")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to delete $path: ${e.message}")
        }
    }

    override fun readFile(path: String): String {
        return try {
            File(path).readText(Charsets.UTF_8)
        } catch (e: Exception) {
            throw RuntimeException("readFile failed: ${e.message}")
        }
    }
}

