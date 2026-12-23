package com.vanipy.munyuk.pet

import android.app.Application
import android.app.NotificationManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ChannelProbeTest {
    private val context: Application get() = RuntimeEnvironment.getApplication()

    @Test
    fun theProbeChannelIsCreatedOnceAndReadBack() {
        PetNotification.ensureChannel(context)

        val channel = context.getSystemService(NotificationManager::class.java)
            .getNotificationChannel(PetNotification.PROBE_CHANNEL_ID)
        assertTrue("the probe category exists after the first run", channel != null)
        assertTrue(PetNotification.probeCreatedThisRun)
        assertTrue(PetNotification.channelReport(context).contains("channel ${PetNotification.PROBE_CHANNEL_ID}"))
        assertTrue(PetNotification.channelReport(context).contains("canBubble="))

        // A second run does not recreate it.
        PetNotification.ensureChannel(context)
        assertTrue(PetNotification.channelReport(context).contains("created this run: no"))
    }

    @Test
    fun theNotificationPostsOnTheProbeChannel() {
        PetNotification.ensureChannel(context)

        assertEquals(PetNotification.PROBE_CHANNEL_ID, PetNotification.activeChannelId(context))
        assertEquals(
            PetNotification.PROBE_CHANNEL_ID,
            PetNotification.build(context, "still here").channelId,
        )
    }

    @Test
    fun theOldCategoriesAreLeftAlone() {
        PetNotification.ensureChannel(context)

        val manager = context.getSystemService(NotificationManager::class.java)
        assertTrue(manager.getNotificationChannel(PetNotification.CHANNEL_ID) != null)
    }
}
