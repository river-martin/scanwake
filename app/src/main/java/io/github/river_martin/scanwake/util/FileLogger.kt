package io.github.river_martin.scanwake.util

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FileLogger {
    private const val LOG_FILE_NAME = "scanwake_debug.log"
    private const val MAX_FILE_SIZE = 512 * 1024L // 512 KB
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun log(tag: String, message: String, throwable: Throwable? = null) {
        if (throwable != null) {
            Log.e(tag, message, throwable)
        } else {
            Log.d(tag, message)
        }

        try {
            val ctx = appContext ?: return
            val logFile = File(ctx.filesDir, LOG_FILE_NAME)
            if (logFile.exists() && logFile.length() > MAX_FILE_SIZE) {
                logFile.writeText("")
            }

            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
            val logEntry = "$timestamp [$tag] $message${if (throwable != null) "\n${Log.getStackTraceString(throwable)}" else ""}\n"

            logFile.appendText(logEntry)
        } catch (e: Exception) {
            Log.e("FileLogger", "Failed to write to log file", e)
        }
    }

    fun getLogFile(context: Context): File {
        return File(context.filesDir, LOG_FILE_NAME)
    }

    fun clearLogs(context: Context) {
        try {
            val logFile = File(context.filesDir, LOG_FILE_NAME)
            if (logFile.exists()) {
                logFile.writeText("")
            }
        } catch (_: Exception) {}
    }
}
