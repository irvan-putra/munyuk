package com.vanipy.munyuk.pet

import android.content.Context
import android.util.Log
import com.vanipy.munyuk.PetBubbleActivity

/**
 * Posts the pet, one guarded step at a time.
 *
 * A throw in the channel or the shortcut must not stop the notification from
 * being posted, and every step's outcome is recorded so the pet screen can show
 * which one is broken instead of failing quietly.
 */
object PetPoster {
    fun post(context: Context): List<PetDiagnostics.Step> {
        PetDiagnostics.clear()

        val allowed = PetNotification.notificationsAllowed(context)
        PetDiagnostics.record(
            "permission",
            allowed,
            if (allowed) "notifications allowed" else "notifications blocked",
        )

        guard("channel") {
            PetNotification.ensureChannel(context)
            "channel ${PetNotification.CHANNEL_ID} ready"
        }

        guard("shortcut") {
            if (PetNotification.pushShortcut(context)) {
                "bubble shortcut pushed"
            } else {
                throw IllegalStateException("the shortcut manager refused it")
            }
        }

        guard("notification") {
            check(allowed) { "not posted: notifications are blocked" }
            PetNotification.post(context, PetLines.lineFor(currentLineIndex()))
            "posted to the shade"
        }

        guard("bubbles allowed") {
            check(PetNotification.appAllowsBubbles(context)) {
                "bubbles are off for munyuk: turn on Bubbles (All) on munyuk's notification page"
            }
            val chosen = PetNotification.activeChannelId(context)
            val chosenBubbles = PetNotification.channelAllowsBubbles(context, chosen)
            val primaryBubbles = PetNotification.channelAllowsBubbles(context, PetNotification.CHANNEL_ID)
            "app allows bubbles; category $chosen ${if (chosenBubbles) "allows" else "reports not allowing"} them (pet ${if (primaryBubbles) "allows" else "reports not allowing"})"
        }

        guard("bubble ready") {
            val notification = PetNotification.build(context, PetLines.lineFor(currentLineIndex()))
            val metadata = androidx.core.app.NotificationCompat.getBubbleMetadata(notification)
                ?: throw IllegalStateException("the notification carries no bubble metadata")
            check(metadata.intent != null) { "the bubble has no intent to open" }
            val shortcutId = androidx.core.app.NotificationCompat.getShortcutId(notification)
            check(shortcutId == PetNotification.SHORTCUT_ID) { "the notification names no bubble shortcut" }
            val registered = androidx.core.content.pm.ShortcutManagerCompat.getDynamicShortcuts(context)
                .any { it.id == PetNotification.SHORTCUT_ID }
            check(registered) { "the launcher has no shortcut ${PetNotification.SHORTCUT_ID}" }
            val target = PetNotification.shortcut(context).intent
            check(context.packageManager.resolveActivity(target, 0) != null) {
                "the shortcut points at an activity that cannot be started"
            }
            val panel = context.packageManager.getActivityInfo(
                android.content.ComponentName(context, PetBubbleActivity::class.java),
                0,
            )
            check(panel.exported) { "the panel activity is not exported, so the system cannot start it" }
            val channelBubbles = PetNotification.channelAllowsBubbles(context, PetNotification.activeChannelId(context))
            val panelIntent = metadata.intent
            check(panelIntent != null) { "the bubble has no panel intent" }
            "posted notification is bubble-ready: metadata, shortcut $shortcutId registered, panel startable, channel bubbles ${if (channelBubbles) "on" else "off"}"
        }

        guard("posted") {
            "posted with bubbles ${if (PetNotification.bubblesAllowed(context)) "on" else "off"}"
        }

        guard("alarm") {
            PetSchedule.start(context)
            "line updates every ${PetBubbleActivity.UPDATE_MINUTES} minutes"
        }

        return PetDiagnostics.snapshot()
    }

    fun currentLineIndex(): Int =
        PetLines.indexAt(System.currentTimeMillis() / 60_000, PetBubbleActivity.UPDATE_MINUTES)

    private fun guard(name: String, block: () -> String) {
        try {
            PetDiagnostics.record(name, true, block())
        } catch (error: RuntimeException) {
            Log.e("munyuk", "$name failed", error)
            PetDiagnostics.record(name, false, error.message ?: error.javaClass.simpleName)
        }
    }
}
