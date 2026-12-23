package com.vanipy.munyuk

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Writes a crash's stack trace where the user can find it, and reads it back. */
object CrashLog {
    const val FILE_NAME = "crash.txt"

    fun write(context: Context, trace: String): File {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val file = File(context.filesDir, FILE_NAME)
        file.writeText("munyuk ${BuildConfig.VERSION_NAME} crashed at $stamp\n\n$trace\n")
        return file
    }

    fun read(context: Context): String {
        val file = File(context.filesDir, FILE_NAME)
        return if (file.exists()) file.readText() else ""
    }
}
