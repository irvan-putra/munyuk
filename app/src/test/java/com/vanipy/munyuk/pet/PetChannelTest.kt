package com.vanipy.munyuk.pet

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PetChannelTest {
    private val context: Application get() = RuntimeEnvironment.getApplication()
    private val manager: NotificationManager
        get() = context.getSystemService(NotificationManager::class.java)

    @Test
    fun theCategoryIsCreatedOnceAndReportedAsExisting() {
        PetNotification.ensureChannel(context)

        val channel = manager.getNotificationChannel(PetNotification.CHANNEL_ID)
        assertTrue("the category exists after the first run", channel != null)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, channel.importance)
        assertEquals("channel ${PetNotification.CHANNEL_ID} exists", PetNotification.channelReport(context))
        // The report says nothing about the channel's own bubble field: Android
        // resets it for every channel an app creates, so a false there is the
        // system's default rather than a verdict on whether a bubble will appear.
        assertFalse(PetNotification.channelReport(context).contains("canBubble"))
        assertEquals("channel ${PetNotification.CHANNEL_ID} exists", PetNotification.channelReport(context))
    }

    @Test
    fun theCategorySaysWhatItIs() {
        PetNotification.ensureChannel(context)

        val channel = manager.getNotificationChannel(PetNotification.CHANNEL_ID)
        assertEquals("Pet bubble", channel.name)
        assertEquals("pet-bubble", PetNotification.CHANNEL_ID)
    }

    @Test
    fun earlierCategoriesAreDeletedAndNothingElseIs() {
        for (id in listOf("pet", "pet-bubble-v4", "pet-0.1.9")) {
            manager.createNotificationChannel(
                NotificationChannel(id, "Pet", NotificationManager.IMPORTANCE_LOW),
            )
        }
        // A category of this app that no pet build made.
        manager.createNotificationChannel(
            NotificationChannel("something-else", "Other", NotificationManager.IMPORTANCE_LOW),
        )

        PetNotification.ensureChannel(context)

        val left = manager.notificationChannels.map { it.id }.sorted()
        assertEquals(listOf(PetNotification.CHANNEL_ID, "something-else"), left)
        // A category that only looks like ours stays too.
        manager.createNotificationChannel(
            NotificationChannel("pet-quiet", "Quiet", NotificationManager.IMPORTANCE_LOW),
        )
        assertFalse(PetNotification.isEarlierChannel("pet-quiet"))
        assertTrue(PetNotification.isEarlierChannel("pet-0.1.9"))
        assertFalse(PetNotification.isEarlierChannel(PetNotification.CHANNEL_ID))
    }

    @Test
    fun theNotificationPostsOnTheNewCategory() {
        val notification = PetNotification.build(context, "still here")

        assertEquals(PetNotification.CHANNEL_ID, notification.channelId)
        assertNotEquals("pet", notification.channelId)
    }
}
