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
    }

    @Test
    fun theOldCategoryIsNotTouched() {
        // The phone's old pet category, with settings the user changed.
        manager.createNotificationChannel(
            NotificationChannel("pet", "Pet", NotificationManager.IMPORTANCE_LOW).apply {
                setAllowBubbles(false)
            },
        )

        PetNotification.ensureChannel(context)

        val old = manager.getNotificationChannel("pet")
        assertTrue("the old category still exists", old != null)
        assertEquals("its importance is unchanged", NotificationManager.IMPORTANCE_LOW, old.importance)
        assertFalse("its bubble setting is unchanged", old.canBubble())
        assertNotEquals("the new category is a different id", "pet", PetNotification.CHANNEL_ID)
    }

    @Test
    fun theNotificationPostsOnTheNewCategory() {
        val notification = PetNotification.build(context, "still here")

        assertEquals(PetNotification.CHANNEL_ID, notification.channelId)
        assertNotEquals("pet", notification.channelId)
    }
}
