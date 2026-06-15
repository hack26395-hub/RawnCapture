package com.gameapicapture.service

import android.util.Log
import com.gameapicapture.shizuku.ShizukuManager

object ShizukuFileService {

    private const val TAG = "ShizukuFileService"

    private val LOCAL_CONFIG_CONTENT = """{"serverLoginUrl":"https://127.0.0.1:8080/"}"""

    private val TARGET_DIRECTORIES = listOf(
        "/storage/emulated/0/Android/data/com.dts.freefireth/files",
        "/storage/emulated/0/Android/data/com.dts.freefireth.max/files"
    )

    data class FileWriteResult(
        val path: String,
        val success: Boolean,
        val error: String? = null
    )

    fun writeLocalConfigFiles(): List<FileWriteResult> {
        val results = mutableListOf<FileWriteResult>()

        for (dir in TARGET_DIRECTORIES) {
            val filePath = "$dir/localconfig.json"
            Log.i(TAG, "Writing localconfig.json to: $filePath")

            val result = ShizukuManager.createFileWithShizuku(filePath, LOCAL_CONFIG_CONTENT)
            result.fold(
                onSuccess = {
                    Log.i(TAG, "✓ Written: $filePath")
                    results.add(FileWriteResult(filePath, true))
                },
                onFailure = { e ->
                    Log.e(TAG, "✗ Failed: $filePath — ${e.message}")
                    results.add(FileWriteResult(filePath, false, e.message))
                }
            )
        }
        return results
    }

    fun removeLocalConfigFiles(): List<FileWriteResult> {
        val results = mutableListOf<FileWriteResult>()

        for (dir in TARGET_DIRECTORIES) {
            val filePath = "$dir/localconfig.json"
            try {
                val process = rikka.shizuku.Shizuku.newProcess(
                    arrayOf("sh", "-c", "rm -f '$filePath'"),
                    null,
                    null
                )
                val exitCode = process.waitFor()
                process.destroy()
                results.add(
                    FileWriteResult(
                        filePath,
                        exitCode == 0,
                        if (exitCode != 0) "rm exit code $exitCode" else null
                    )
                )
            } catch (e: Exception) {
                results.add(FileWriteResult(filePath, false, e.message))
            }
        }
        return results
    }
}
