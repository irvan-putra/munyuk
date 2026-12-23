package com.vanipy.munyuk.pet

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.vanipy.munyuk.PetBubbleActivity

/**
 * Keeps the bubble's line moving while the app is closed.
 *
 * An inexact repeating alarm is enough for a pet: the system may shift it, and
 * the line it picks comes from the clock anyway, so a late wake shows the right
 * line rather than a stale one.
 */
object PetSchedule {
    const val EVERY_MILLIS = PetBubbleActivity.UPDATE_MINUTES * 60_000L

    fun start(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java)
        manager.setInexactRepeating(
            AlarmManager.ELAPSED_REALTIME,
            EVERY_MILLIS,
            EVERY_MILLIS,
            intent(context),
        )
    }

    fun stop(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(intent(context))
    }

    private fun intent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, PetUpdateReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Picks the line the clock says is current and posts it. */
    fun postCurrent(context: Context) {
        val index = PetLines.indexAt(System.currentTimeMillis() / 60_000, PetBubbleActivity.UPDATE_MINUTES)
        PetNotification.post(context, PetLines.lineFor(index))
    }
}

/** The alarm's landing point: post the current line. */
class PetUpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        PetSchedule.postCurrent(context)
    }
}
