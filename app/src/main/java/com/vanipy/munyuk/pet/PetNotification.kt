package com.vanipy.munyuk.pet

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.vanipy.munyuk.PetBubbleActivity
import com.vanipy.munyuk.R

/**
 * The pet as a notification bubble: a round pet avatar over other apps that
 * expands into a panel holding the pet.
 *
 * This is Android's bubble, which is a notification, not a floating pet: it
 * needs no overlay permission, and it disappears when the notification is
 * dismissed.
 */
object PetNotification {
    const val CHANNEL_ID = "pet"
    const val NOTIFICATION_ID = 1
    const val SHORTCUT_ID = "pet-bubble"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(CHANNEL_ID, "Pet", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "The pet's bubble and its lines"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    /** A long-lived sharing shortcut is what a bubble hangs from. */
    fun shortcut(context: Context): ShortcutInfoCompat =
        ShortcutInfoCompat.Builder(context, SHORTCUT_ID)
            .setShortLabel(context.getString(R.string.pet_shortcut_label))
            .setIcon(IconCompat.createWithResource(context, R.drawable.ic_notification))
            .setLongLived(true)
            .setPerson(Person.Builder().setName(context.getString(R.string.pet_shortcut_label)).setImportant(true).build())
            .setIntent(Intent(context, PetBubbleActivity::class.java).setAction(Intent.ACTION_VIEW))
            .build()

    fun pushShortcut(context: Context) {
        ShortcutManagerCompat.pushDynamicShortcut(context, shortcut(context))
    }

    fun build(context: Context, line: String): Notification {
        ensureChannel(context)
        pushShortcut(context)

        val bubbleIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, PetBubbleActivity::class.java).setAction(Intent.ACTION_VIEW),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val bubble = NotificationCompat.BubbleMetadata.Builder(bubbleIntent, IconCompat.createWithResource(context, R.drawable.ic_notification))
            .setDesiredHeight(context.resources.getDimensionPixelSize(R.dimen.bubble_height))
            .setAutoExpandBubble(false)
            .setSuppressNotification(true)
            .build()

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.pet_notification_title))
            .setContentText(line)
            .setShortcutId(SHORTCUT_ID)
            .setBubbleMetadata(bubble)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setOngoing(false)
            .build()
    }

    fun post(context: Context, line: String) {
        context.getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, build(context, line))
    }
}
