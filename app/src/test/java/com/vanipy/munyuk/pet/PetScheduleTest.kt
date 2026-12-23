package com.vanipy.munyuk.pet

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import androidx.core.app.NotificationCompat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import com.vanipy.munyuk.PetBubbleActivity
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PetScheduleTest {
    private val context: Application get() = RuntimeEnvironment.getApplication()

    @Test
    fun schedulesARepeatingAlarmForThePetUpdate() {
        PetSchedule.start(context)

        val alarms = shadowOf(context.getSystemService(AlarmManager::class.java)).scheduledAlarms
        assertEquals(1, alarms.size)
        assertEquals(PetSchedule.EVERY_MILLIS, alarms[0].triggerAtTime)
        assertEquals(PetSchedule.EVERY_MILLIS, alarms[0].interval)
    }

    @Test
    fun cancelsTheSameAlarmItSet() {
        PetSchedule.start(context)
        PetSchedule.stop(context)

        val alarms = shadowOf(context.getSystemService(AlarmManager::class.java)).scheduledAlarms
        assertTrue(alarms.isEmpty())
    }

    @Test
    fun postingTheCurrentLineUsesTheClock() {
        PetSchedule.postCurrent(context)

        val manager = context.getSystemService(NotificationManager::class.java)
        val posted = manager.activeNotifications.firstOrNull { it.id == PetNotification.NOTIFICATION_ID }
        assertNotNull(posted)
        val expected = PetLines.lineFor(
            PetLines.indexAt(System.currentTimeMillis() / 60_000, PetBubbleActivity.UPDATE_MINUTES),
        )
        assertEquals(expected, posted!!.notification.extras.getCharSequence(NotificationCompat.EXTRA_TEXT).toString())
    }

    @Test
    fun theReceiverPostsTheLine() {
        PetUpdateReceiver().onReceive(context, Intent(context, PetUpdateReceiver::class.java))

        val manager = context.getSystemService(NotificationManager::class.java)
        assertNotNull(manager.activeNotifications.firstOrNull { it.id == PetNotification.NOTIFICATION_ID })
    }
}
