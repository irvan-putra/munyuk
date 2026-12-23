package com.vanipy.munyuk.pet

import android.app.Application
import android.content.Intent
import android.app.NotificationManager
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
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PetNotificationTest {
    private val context: Application get() = RuntimeEnvironment.getApplication()

    @Test
    fun createsTheChannelOnce() {
        PetNotification.ensureChannel(context)
        PetNotification.ensureChannel(context)

        val channel = context.getSystemService(NotificationManager::class.java).getNotificationChannel(PetNotification.CHANNEL_ID)
        assertNotNull(channel)
        assertEquals("Pet", channel.name)
    }

    @Test
    fun pushesALongLivedShortcutForTheBubble() {
        PetNotification.pushShortcut(context)

        val shortcut = ShortcutManagerCompat.getDynamicShortcuts(context)
            .firstOrNull { it.id == PetNotification.SHORTCUT_ID }
        assertNotNull(shortcut)
        assertEquals("munyuk", shortcut!!.shortLabel.toString())
        assertEquals(Intent.ACTION_VIEW, shortcut.intent.action)
    }

    @Test
    fun buildsANotificationThatCarriesABubble() {
        val notification = PetNotification.build(context, "still here")

        val bubble = NotificationCompat.getBubbleMetadata(notification)
        assertNotNull(bubble)
        assertEquals(PetNotification.SHORTCUT_ID, NotificationCompat.getShortcutId(notification))
        assertEquals("still here", notification.extras.getCharSequence(NotificationCompat.EXTRA_TEXT).toString())
    }

    @Test
    fun theBubbleOpensThePanelActivity() {
        val bubble = NotificationCompat.getBubbleMetadata(PetNotification.build(context, "rest is allowed"))

        assertNotNull(bubble!!.intent)
        assertFalse(bubble.autoExpandBubble)
    }

    @Test
    fun postsTheNotificationUnderThePetId() {
        PetNotification.post(context, "keep going")

        val manager = context.getSystemService(NotificationManager::class.java)
        val posted = manager.activeNotifications.firstOrNull { it.id == PetNotification.NOTIFICATION_ID }
        assertNotNull(posted)
        assertEquals("keep going", posted!!.notification.extras.getCharSequence(NotificationCompat.EXTRA_TEXT).toString())
    }
}
