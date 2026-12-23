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
import android.widget.RemoteViews
import com.vanipy.munyuk.MainActivity
import com.vanipy.munyuk.PetReactionReceiver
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
    /**
     * The channel the bubble notification posts on.
     *
     * It is the original id on purpose. 0.1.6 swapped it to pet-bubble to pick
     * up allowBubbles, and the bubble stopped popping on the phone while it had
     * worked on 0.1.5 with this id: the per-channel bubble flag the system keeps
     * for a channel the user has never opened a settings page for is not the same
     * as the app-wide switch, so a fresh id lost the working state. Keep this id.
     */
    const val CHANNEL_ID = "pet"

    /** The id 0.1.6 to 0.1.8 used. Not touched: deleting channels to fix bubble state was the mistake. */
    const val RETIRED_CHANNEL_ID = "pet-bubble"

    /** Created only when the phone will not let the existing category allow bubbles. */
    const val FALLBACK_CHANNEL_ID = "pet-bubbles"

    /** An id that has never existed on any install, so its creation is a clean test. */
    const val PROBE_CHANNEL_ID = "pet-bubble-v3"
    const val NOTIFICATION_ID = 1
    const val SHORTCUT_ID = "pet-bubble"

    /** Notification large icon size: larger than any density's slot, so scaling is down only. */
    const val LARGE_ICON_PX = 256

    fun notificationsAllowed(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Whether [PROBE_CHANNEL_ID] had to be created during this run. */
    @Volatile
    var probeCreatedThisRun: Boolean = false
        private set

    fun ensureChannel(context: Context) {
        probeCreatedThisRun = false
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(CHANNEL_ID, "Pet", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "The pet's bubble and its lines"
            setShowBadge(false)
            // Asked for at creation. Android 11 and later ignore it: from API 30
            // the per-channel bubble flag belongs to the user, and the app cannot
            // set or change it. The line on the pet screen says so instead.
            setAllowBubbles(true)
        }
        // Created or updated on every start: allow-bubbles is app-settable and not
        // one of the fields a user locks, so an existing channel can pick it up
        // without the id being deleted and recreated.
        manager.createNotificationChannel(channel)

        // A brand-new id, created once with bubbles asked for, so the app can read
        // back what Android actually grants instead of arguing about sticky state.
        if (manager.getNotificationChannel(PROBE_CHANNEL_ID) == null) {
            probeCreatedThisRun = true
            manager.createNotificationChannel(
                NotificationChannel(PROBE_CHANNEL_ID, "Pet", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "The pet's bubble and its lines"
                    setShowBadge(false)
                    setAllowBubbles(true)
                },
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !channelAllowsBubbles(context, CHANNEL_ID)) {
            // The phone kept the old state. One new id, created with bubbles
            // allowed from the start, is the only route left; the existing
            // channel is left alone.
            if (manager.getNotificationChannel(FALLBACK_CHANNEL_ID) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(FALLBACK_CHANNEL_ID, "Pet", NotificationManager.IMPORTANCE_DEFAULT).apply {
                        description = "The pet's bubble and its lines"
                        setShowBadge(false)
                        setAllowBubbles(true)
                    },
                )
            }
        }
    }

    /** What the system actually allows, not what the code asked for. */
    fun channelAllowsBubbles(context: Context, channelId: String = activeChannelId(context)): Boolean =
        context.getSystemService(NotificationManager::class.java)
            .getNotificationChannel(channelId)?.canBubble() ?: false

    /**
     * The category the notification posts on: the new one, unconditionally, so
     * the diagnostics describe one channel and its real read-back rather than a
     * preference order. The old pet and pet-bubbles channels are left alone.
     */
    fun activeChannelId(context: Context): String = PROBE_CHANNEL_ID

    /** What Android says about the category the notification posts on. */
    fun channelReport(context: Context): String {
        val id = activeChannelId(context)
        val channel = context.getSystemService(NotificationManager::class.java).getNotificationChannel(id)
        val canBubble = channel?.canBubble() ?: false
        val created = if (id == PROBE_CHANNEL_ID) probeCreatedThisRun else false
        return "channel $id (created this run: ${if (created) "yes" else "no"}) canBubble=$canBubble"
    }

    /** Both switches the phone has to have on for a bubble to appear. */
    fun bubblesAllowed(context: Context): Boolean =
        appAllowsBubbles(context) && channelAllowsBubbles(context)

    fun appAllowsBubbles(context: Context): Boolean =
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            true
        } else {
            context.getSystemService(NotificationManager::class.java).areBubblesAllowed()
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

    fun build(context: Context, line: String, reaction: Boolean = false): Notification {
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

        val builder = NotificationCompat.Builder(context, activeChannelId(context))
        builder
            .setCustomContentView(contentViews(context, R.layout.notification_pet, line, reaction, 56))
            .setCustomBigContentView(contentViews(context, R.layout.notification_pet_expanded, line, reaction, 82))
            .addAction(
                R.drawable.ic_notification,
                context.getString(R.string.pet_button),
                reactionPendingIntent(context),
            )

        return builder
            .setSmallIcon(R.drawable.ic_notification)
            // The launcher icon carries the version strip and is small in a
            // notification; the large icon is the pet alone, full height, drawn
            // big enough for the system to scale down cleanly.
            .setLargeIcon(PetThumbnail.render(context, LARGE_ICON_PX, PetThumbnail.cellFor(System.currentTimeMillis(), reaction)))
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

    /** The picture, the line and the button, laid out the way the notification shows them. */
    fun contentViews(context: Context, layout: Int, line: String, reaction: Boolean, sizeDp: Int): RemoteViews {
        val views = RemoteViews(context.packageName, layout)
        val sizePx = (sizeDp * context.resources.displayMetrics.density).toInt()
        views.setImageViewBitmap(R.id.pet_image, PetThumbnail.render(context, sizePx, PetThumbnail.cellFor(System.currentTimeMillis(), reaction)))
        views.setTextViewText(R.id.pet_line, line)
        views.setOnClickPendingIntent(R.id.pet_button, reactionPendingIntent(context))
        return views
    }

    fun reactionPendingIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        1,
        Intent(context, PetReactionReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Posts the pet's line. Throws what the system threw, so the caller can show it. */
    fun post(context: Context, line: String, reaction: Boolean = false) {
        context.getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, build(context, line, reaction))
    }
}
