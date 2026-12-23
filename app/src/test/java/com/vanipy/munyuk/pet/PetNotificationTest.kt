package com.vanipy.munyuk.pet

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.content.pm.ShortcutManagerCompat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PetNotificationTest {
    private val context: Application get() = RuntimeEnvironment.getApplication()

    private fun grant() = shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

    @Test
    fun createsTheChannelOnce() {
        PetNotification.ensureChannel(context)
        PetNotification.ensureChannel(context)

        val channel = context.getSystemService(NotificationManager::class.java).getNotificationChannel(PetNotification.CHANNEL_ID)
        assertNotNull(channel)
        assertEquals("Pet bubble", channel.name)
    }

    @Test
    fun pushesALongLivedShortcutForTheBubble() {
        assertTrue(PetNotification.pushShortcut(context))

        val pushed = ShortcutManagerCompat.getDynamicShortcuts(context)
            .firstOrNull { it.id == PetNotification.SHORTCUT_ID }
        assertNotNull(pushed)
        assertEquals("munyuk", pushed!!.shortLabel.toString())
        assertEquals(Intent.ACTION_VIEW, pushed.intent.action)
        // A dynamic shortcut without an icon is refused on a device.
        assertNotNull(PetNotification.shortcut(context).icon)
    }

    @Test
    fun theNotificationIsAConversationThatCarriesABubble() {
        val notification = PetNotification.build(context, "still here")

        val bubble = NotificationCompat.getBubbleMetadata(notification)
        assertNotNull(bubble)
        assertFalse("the shade must still show it when bubbles are off", bubble!!.isNotificationSuppressed)
        assertEquals(PetNotification.SHORTCUT_ID, NotificationCompat.getShortcutId(notification))
        assertEquals(NotificationCompat.CATEGORY_MESSAGE, notification.category)
        assertTrue(notification.extras.getCharSequence(NotificationCompat.EXTRA_TEXT).toString().contains("still here"))
        assertNotNull(
            "a bubble needs a conversation style",
            NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification),
        )
    }

    @Test
    fun theBubbleIntentIsMutable() {
        // The platform refuses a bubble whose pending intent is immutable.
        assertTrue(PetNotification.bubbleIntentFlags() and android.app.PendingIntent.FLAG_MUTABLE != 0)
        assertTrue(PetNotification.bubbleIntentFlags() and android.app.PendingIntent.FLAG_UPDATE_CURRENT != 0)
    }

    @Test
    fun theBubbleOpensThePanelActivity() {
        val bubble = NotificationCompat.getBubbleMetadata(PetNotification.build(context, "rest is allowed"))

        assertNotNull(bubble!!.intent)
        assertFalse(bubble.autoExpandBubble)
    }

    @Test
    fun postsTheNotificationUnderThePetId() {
        grant()
        PetNotification.post(context, "keep going")

        val manager = context.getSystemService(NotificationManager::class.java)
        val posted = manager.activeNotifications.firstOrNull { it.id == PetNotification.NOTIFICATION_ID }
        assertNotNull(posted)
        assertTrue(posted!!.notification.extras.getCharSequence(NotificationCompat.EXTRA_TEXT).toString().contains("keep going"))
    }

    @Test
    fun knowsWhenNotificationsAreBlocked() {
        assertFalse(PetNotification.notificationsAllowed(context))
        grant()
        assertTrue(PetNotification.notificationsAllowed(context))
    }
}
