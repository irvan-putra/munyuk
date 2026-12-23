package com.vanipy.munyuk.pet

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.vanipy.munyuk.MainActivity
import com.vanipy.munyuk.PetBubbleActivity
import com.vanipy.munyuk.R

/**
 * The pet as a notification bubble: a round pet avatar over other apps that
 * expands into a panel holding the pet.
 *
 * Android's bubble is a notification, not a floating pet: no overlay permission,
 * and it disappears when the notification is dismissed. The notification is
 * always posted as a conversation, because the system only offers a bubble for
 * one, and it is never suppressed, so it shows in the shade even when the phone
 * has bubbles switched off.
 */
object PetNotification {
    const val CHANNEL_ID = "pet"
    const val NOTIFICATION_ID = 1
    const val SHORTCUT_ID = "pet-bubble"

    fun notificationsAllowed(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(CHANNEL_ID, "Pet", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "The pet's bubble and its lines"
            setShowBadge(false)
            setAllowBubbles(true)
        }
        manager.createNotificationChannel(channel)
    }

    /** A long-lived sharing shortcut is what a bubble hangs from. */
    fun shortcut(context: Context): ShortcutInfoCompat =
        ShortcutInfoCompat.Builder(context, SHORTCUT_ID)
            .setShortLabel(context.getString(R.string.pet_shortcut_label))
            .setLongLabel(context.getString(R.string.pet_shortcut_label))
            .setIcon(IconCompat.createWithResource(context, R.drawable.ic_notification))
            .setLongLived(true)
            .setPerson(person(context))
            // A shortcut must point at an activity the launcher can start; the
            // bubble's own intent (below) is what opens the panel.
            .setIntent(Intent(context, MainActivity::class.java).setAction(Intent.ACTION_VIEW))
            .build()

    fun person(context: Context): Person = Person.Builder()
        .setName(context.getString(R.string.pet_shortcut_label))
        .setKey(SHORTCUT_ID)
        .setImportant(true)
        .build()

    /**
     * Bubbles are stricter than ordinary notifications: the platform refuses a
     * bubble whose pending intent is immutable ("pending intents attached to
     * bubbles must be mutable"), so this one is mutable on API 31 and later.
     */
    fun bubbleIntentFlags(): Int =
        PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0

    /** Pushing can be rate-limited or refused; the caller reports it rather than hiding it. */
    fun pushShortcut(context: Context): Boolean =
        try {
            ShortcutManagerCompat.pushDynamicShortcut(context, shortcut(context))
            true
        } catch (error: RuntimeException) {
            false
        }

    fun build(context: Context, line: String): Notification {
        ensureChannel(context)
        val person = person(context)

        val bubbleIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, PetBubbleActivity::class.java).setAction(Intent.ACTION_VIEW),
            bubbleIntentFlags(),
        )

        val bubble = NotificationCompat.BubbleMetadata.Builder(
            bubbleIntent,
            IconCompat.createWithResource(context, R.drawable.ic_notification),
        )
            .setDesiredHeight(context.resources.getDimensionPixelSize(R.dimen.bubble_height))
            .setAutoExpandBubble(false)
            // Keep the notification in the shade: a suppressed one only shows as a
            // bubble, and a phone with bubbles switched off then shows nothing.
            .setSuppressNotification(false)
            .build()

        val conversation = NotificationCompat.MessagingStyle(person)
            .addMessage(line, System.currentTimeMillis(), person)

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.pet_notification_title))
            .setContentText(line)
            .setStyle(conversation)
            .addPerson(person)
            .setShortcutId(SHORTCUT_ID)
            .setBubbleMetadata(bubble)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setOnlyAlertOnce(true)
            .setShowWhen(true)
            .setOngoing(false)
            .build()
    }

    /** Posts the pet's line. Throws what the system threw, so the caller can show it. */
    fun post(context: Context, line: String) {
        context.getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, build(context, line))
    }
}
