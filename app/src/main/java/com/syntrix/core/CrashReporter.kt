package com.syntrix.core

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import android.util.Log
import java.io.File
import java.util.Date

/**
 * Lightweight crash diagnostics so a crash on a phone can be reported without a computer.
 * Java crashes are written to a file; native crashes are read from Android's exit history.
 */
object CrashReporter {
    private const val FILE_NAME = "last_crash.txt"
    private const val PREFS = "crash_reporter"
    private const val KEY_NATIVE_SEEN = "native_seen"

    fun install(context: Context) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                File(appContext.filesDir, FILE_NAME).writeText(
                    "Java crash at ${Date()}\nThread: ${thread.name}\n" + Log.getStackTraceString(throwable)
                )
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    /** Returns a report about the previous run's crash, if any, and marks it as shown. */
    fun collect(context: Context): String? {
        val parts = listOfNotNull(readJavaCrash(context), readNativeCrash(context))
        return if (parts.isEmpty()) null else parts.joinToString("\n\n").take(6000)
    }

    private fun readJavaCrash(context: Context): String? {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return null
        val text = runCatching { file.readText() }.getOrNull()
        file.delete()
        return text
    }

    private fun readNativeCrash(context: Context): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return runCatching {
            val manager = context.getSystemService(ActivityManager::class.java)
            val info = manager.getHistoricalProcessExitReasons(context.packageName, 0, 1).firstOrNull()
                ?: return null
            if (info.reason != ApplicationExitInfo.REASON_CRASH_NATIVE) return null
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (info.timestamp <= prefs.getLong(KEY_NATIVE_SEEN, 0L)) return null
            prefs.edit().putLong(KEY_NATIVE_SEEN, info.timestamp).apply()

            val details = runCatching {
                info.traceInputStream?.use { printableLines(it.readBytes()) }
            }.getOrNull().orEmpty()
            "Native crash at ${Date(info.timestamp)}\n${info.description.orEmpty()}\n$details"
        }.getOrNull()
    }

    /** Pulls readable text (abort messages, library names) out of a native crash dump. */
    private fun printableLines(bytes: ByteArray): String {
        val keywords = Regex("abort|assert|precondition|panic|filament|not found|check failed|sceneview", RegexOption.IGNORE_CASE)
        val runs = mutableListOf<String>()
        val current = StringBuilder()
        for (b in bytes) {
            val c = b.toInt() and 0xFF
            if (c in 32..126) {
                current.append(c.toChar())
            } else {
                if (current.length >= 10) runs += current.toString()
                current.clear()
            }
        }
        if (current.length >= 10) runs += current.toString()
        return runs.filter { keywords.containsMatchIn(it) }.distinct().take(12).joinToString("\n").take(2500)
    }
}
