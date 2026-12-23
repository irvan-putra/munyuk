package com.vanipy.munyuk.pet

import android.app.Application
import com.vanipy.munyuk.R
import androidx.core.app.NotificationCompat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PetNotificationShapeTest {
    private val context: Application get() = RuntimeEnvironment.getApplication()

    @Test
    fun theNotificationIsTheSystemOneWithTheButton() {
        val notification = PetNotification.build(context, "still here")

        // No custom content view of ours: the system draws this one.
        assertEquals(1, notification.actions.size)
        assertEquals("Pet him", notification.actions[0].title.toString())
        assertNotNull("the pet's picture is the large icon", notification.getLargeIcon())
        // The card is in the expanded form only; the collapsed row the bubble
        // hangs from stays the system's own.
        assertEquals(null, notification.contentView)
        assertEquals(null, notification.bigContentView)
        // The small icon is the silhouette, not the launcher bitmap.
        assertEquals(R.drawable.ic_notification_small, notification.icon)
        // What a bubble needs is still there.
        assertNotNull(
            NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification),
        )
        assertNotNull(NotificationCompat.getBubbleMetadata(notification))
    }

    @Test
    fun theThumbnailComesFromTheSameAtlas() {
        val bitmap = PetThumbnail.render(context, 96, PetThumbnail.cellFor(0, reaction = false))

        assertEquals(96, bitmap.width)
        assertEquals(96, bitmap.height)
        // The atlas has a transparent margin around the pet, so the middle is drawn.
        assertTrue(bitmap.getPixel(48, 48) != 0)
    }

    @Test
    fun aReactionShowsTheBlinkCell() {
        assertEquals(
            ClassicSlots.IDLE_ROW * Atlas.COLUMNS + ClassicSlots.BLINK_COLUMN,
            PetThumbnail.cellFor(0, reaction = true),
        )
    }

    @Test
    fun theIdleFrameFollowsTheClock() {
        val idle = ClassicSlots.idle()
        assertEquals(idle.cellAt(1_000), PetThumbnail.cellFor(1_000, reaction = false))
    }

    @Test
    fun theReactionHasItsOwnLines() {
        assertTrue(PetReaction.lines.size >= 3)
        assertTrue(PetReaction.lines.all { it.isNotBlank() })
        assertEquals(PetReaction.lines.first(), PetReaction.lineFor(0))
        assertEquals(PetReaction.lines.first(), PetReaction.lineFor(PetReaction.lines.size))
    }
}
