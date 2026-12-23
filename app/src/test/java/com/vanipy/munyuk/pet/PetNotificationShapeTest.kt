package com.vanipy.munyuk.pet

import android.app.Application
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
    fun theNotificationCarriesItsOwnLayouts() {
        val notification = PetNotification.build(context, "still here")

        // Custom content: the picture, the line and the button, in both forms.
        assertNotNull(notification.contentView)
        assertNotNull(notification.bigContentView)
        assertNotNull(
            NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification),
        )
        assertNotNull(NotificationCompat.getBubbleMetadata(notification))
    }

    @Test
    fun theButtonIsAnActionToo() {
        val notification = PetNotification.build(context, "still here")

        assertEquals(1, notification.actions.size)
        assertEquals("Pet him", notification.actions[0].title.toString())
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
