package com.vanipy.munyuk.pet

import android.content.Context
import android.util.Log
import com.vanipy.munyuk.PetBubbleActivity

/**
 * Posts the pet, one guarded step at a time.
 *
 * A throw in the channel or the shortcut must not stop the notification from
 * being posted, and every step's outcome is recorded so the pet screen can show
 * which one is broken instead of failing quietly.
 */
object PetPoster {
    fun post(context: Context): List<PetDiagnostics.Step> {
        PetDiagnostics.clear()

        val allowed = PetNotification.notificationsAllowed(context)
        PetDiagnostics.record(
            "permission",
            allowed,
            if (allowed) "notifications allowed" else "notifications blocked",
        )

        guard("channel") {
            PetNotification.ensureChannel(context)
            "channel ${PetNotification.CHANNEL_ID} ready"
        }

        guard("shortcut") {
            if (PetNotification.pushShortcut(context)) {
                "bubble shortcut pushed"
            } else {
                throw IllegalStateException("the shortcut manager refused it")
            }
        }

        guard("notification") {
            check(allowed) { "not posted: notifications are blocked" }
            PetNotification.post(context, PetLines.lineFor(currentLineIndex()))
            "posted to the shade"
        }

        guard("alarm") {
            PetSchedule.start(context)
            "line updates every ${PetBubbleActivity.UPDATE_MINUTES} minutes"
        }

        return PetDiagnostics.snapshot()
    }

    fun currentLineIndex(): Int =
        PetLines.indexAt(System.currentTimeMillis() / 60_000, PetBubbleActivity.UPDATE_MINUTES)

    private fun guard(name: String, block: () -> String) {
        try {
            PetDiagnostics.record(name, true, block())
        } catch (error: RuntimeException) {
            Log.e("munyuk", "$name failed", error)
            PetDiagnostics.record(name, false, error.message ?: error.javaClass.simpleName)
        }
    }
}
