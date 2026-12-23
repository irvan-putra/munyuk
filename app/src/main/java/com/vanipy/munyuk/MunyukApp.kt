package com.vanipy.munyuk

import android.app.Application
import android.content.Intent
import android.util.Log

/**
 * Nothing in this app closes silently.
 *
 * A crash writes its trace to the app's files and shows it on a plain screen, so
 * the next report has a stack trace in it even when the phone gives none.
 */
class MunyukApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Thread.setDefaultUncaughtExceptionHandler { _, error ->
            Log.e(TAG, "uncaught", error)
            runCatching { CrashLog.write(this, Log.getStackTraceString(error)) }
            runCatching {
                startActivity(
                    Intent(this, CrashActivity::class.java)
                        .putExtra(CrashActivity.EXTRA_TRACE, Log.getStackTraceString(error))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
                )
            }
            // The screen stays up so the trace can be read and copied; the app is
            // not in a usable state, but a silent close tells nobody anything.
        }
    }

    private companion object {
        const val TAG = "munyuk"
    }
}
