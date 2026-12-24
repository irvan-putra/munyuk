package com.vanipy.munyuk.pet

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.vanipy.munyuk.MainActivity
import com.vanipy.munyuk.PetBubbleActivity
import com.vanipy.munyuk.PetReactionReceiver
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
     * The one category pet notifications post on.
     *
     * Named for what it is rather than numbered: the phone's notification page
     * then has a single entry called "Pet bubble". If a build ever has to replace
     * it, it gets another clear name, not a number, and the categories earlier
     * builds created are deleted when the new one is made.
     */
    const val CHANNEL_ID = "pet-bubble"

    /** The category name, the one entry the phone's notification page shows. */
    const val CHANNEL_NAME = "Pet bubble"
    const val NOTIFICATION_ID = 1
    const val SHORTCUT_ID = "pet-bubble"

    /** Notification large icon size: larger than any density's slot, so scaling is down only. */
    const val LARGE_ICON_PX = 256

    /** The avatar's own size: 48dp at the common densities, so the slot never upscales it. */
    const val AVATAR_DP = 48

    /** A bubble icon is an adaptive icon: a 108-unit canvas with the art inside 72. */
    const val ADAPTIVE_CANVAS_DP = 108
    const val ADAPTIVE_CONTENT_DP = 72

    /**
     * The pet's face on an adaptive icon's canvas, for the bubble.
     *
     * A bubble icon is treated as an adaptive icon: a 108-unit canvas where the
     * artwork belongs inside the inner 72. Handed a bitmap that fills its own
     * square, the system shrinks the art into the safe zone and fills the margin,
     * which reads as a ring around the face and a smaller icon than other apps'.
     * This builds the canvas the way Telegram's fix does: the face centred inside
     * the inner 72 of 108, then passed as an adaptive bitmap.
     */
    fun bubbleIcon(context: Context): IconCompat {
        val density = context.resources.displayMetrics.density
        val canvasPx = (ADAPTIVE_CANVAS_DP * density).toInt().coerceAtLeast(ADAPTIVE_CANVAS_DP)
        val contentPx = (ADAPTIVE_CONTENT_DP * density).toInt().coerceAtLeast(ADAPTIVE_CONTENT_DP)
        val bitmap = Bitmap.createBitmap(canvasPx, canvasPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val face = PetThumbnail.renderFace(
            context,
            contentPx,
            PetThumbnail.cellFor(System.currentTimeMillis(), reaction = false),
        )
        val offset = (canvasPx - contentPx) / 2f
        canvas.drawBitmap(face, offset, offset, Paint(Paint.FILTER_BITMAP_FLAG))
        return IconCompat.createWithAdaptiveBitmap(bitmap)
    }

    /** The avatar bitmap's pixel size at this device's density. */
    fun avatarPx(context: Context): Int =
        (AVATAR_DP * context.resources.displayMetrics.density).toInt().coerceAtLeast(AVATAR_DP)

    fun notificationsAllowed(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /**
     * Whether the category the notification posts on exists.
     *
     * The channel's own `canBubble` is deliberately not reported: Android resets
     * it to unset for every channel an app creates, so it reads false whatever
     * the app asks for and says nothing about whether a bubble will appear. The
     * one app-level answer that does mean something is [appAllowsBubbles].
     */
    fun channelReport(context: Context): String =
        if (context.getSystemService(NotificationManager::class.java).getNotificationChannel(CHANNEL_ID) != null) {
            "channel $CHANNEL_ID exists"
        } else {
            "channel $CHANNEL_ID is missing"
        }

    /** The app-level bubbles switch, the only one an app can read and the user can set. */
    fun appAllowsBubbles(context: Context): Boolean =
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            true
        } else {
            context.getSystemService(NotificationManager::class.java).areBubblesAllowed()
        }

    /**
     * One channel, created once with bubbles asked for, and the categories earlier
     * builds left behind removed.
     */
    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "The pet's bubble and its lines"
                setShowBadge(false)
                setAllowBubbles(true)
            },
        )
        deleteEarlierChannels(manager)
    }

    /**
     * The categories earlier builds of this app created, and only those.
     *
     * `pet` and `pet-bubble-v4` are the ids earlier releases used, and one release
     * used `pet-` with a version number. The current id is never in the list, and
     * nothing outside this app's own pet categories is touched.
     */
    fun isEarlierChannel(id: String): Boolean {
        if (id == CHANNEL_ID) return false
        if (id == "pet" || id == "pet-bubble-v4") return true
        return Regex("""pet-\d+\.\d+\.\d+""").matches(id)
    }

    private fun deleteEarlierChannels(manager: NotificationManager) {
        manager.notificationChannels
            .map { it.id }
            .filter { isEarlierChannel(it) }
            .forEach { manager.deleteNotificationChannel(it) }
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

    /**
     * The pet's face as an avatar, in colour.
     *
     * A MessagingStyle notification draws the sender's avatar on the left of the
     * row. Without one the platform falls back to the monochrome small icon in a
     * circle, which is not a picture of anything.
     */
    fun avatar(context: Context): IconCompat =
        IconCompat.createWithBitmap(
            PetThumbnail.renderFace(
                context,
                avatarPx(context),
                PetThumbnail.cellFor(System.currentTimeMillis(), reaction = false),
            ),
        )

    fun person(context: Context): Person = Person.Builder()
        .setName(context.getString(R.string.pet_shortcut_label))
        .setKey(SHORTCUT_ID)
        .setIcon(avatar(context))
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

    /** The picture, the line and the button, laid out the way the notification shows them. */
    fun contentViews(context: Context, layout: Int, line: String, reaction: Boolean, sizeDp: Int): RemoteViews {
        val views = RemoteViews(context.packageName, layout)
        val sizePx = (sizeDp * context.resources.displayMetrics.density).toInt()
        views.setImageViewBitmap(
            R.id.pet_image,
            PetThumbnail.render(context, sizePx, PetThumbnail.cellFor(System.currentTimeMillis(), reaction)),
        )
        views.setTextViewText(R.id.pet_line, line)
        return views
    }

    fun reactionPendingIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        1,
        Intent(context, PetReactionReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /**
     * The system's own notification: the pet's picture as the large icon, the
     * title, one line, and the Pet him button.
     *
     * No custom content view in either form. A custom collapsed row cost the
     * bubble at 0.1.16 and a custom expanded row cost it again at 0.1.20, so the
     * shade is drawn entirely by the system and the card lives in the bubble's
     * own activity instead.
     */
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
            bubbleIcon(context),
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
            // The small icon is a silhouette the system tints; the launcher icon
            // carries the version strip and turns to mush at 24dp.
            .setSmallIcon(R.drawable.ic_notification_small)
            // The launcher icon carries the version strip and is small here; the
            // large icon is the pet alone, full height.
            // The face, not the full frame: the template draws this in a circle,
            // and a frame that is mostly transparent reads as an empty circle.
            .setLargeIcon(
                PetThumbnail.renderFace(context, LARGE_ICON_PX, PetThumbnail.cellFor(System.currentTimeMillis(), reaction)),
            )
            .setContentTitle(context.getString(R.string.pet_notification_title))
            .setContentText(line)
            .setStyle(conversation)
            .addPerson(person)
            .setShortcutId(SHORTCUT_ID)
            .setBubbleMetadata(bubble)
            .addAction(
                R.drawable.ic_notification,
                context.getString(R.string.pet_button),
                reactionPendingIntent(context),
            )
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setOnlyAlertOnce(true)
            .setShowWhen(true)
            .setOngoing(false)
            .build()
    }

    /** Posts the pet's line. Throws what the system threw, so the caller can show it. */
    fun post(context: Context, line: String, reaction: Boolean = false) {
        context.getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, build(context, line, reaction))
    }
}
