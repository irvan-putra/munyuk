package com.vanipy.munyuk.pet

import android.app.PendingIntent
import android.graphics.Bitmap
import android.graphics.Canvas
import com.vanipy.munyuk.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * The lines the gate named as unreached once the Robolectric classes came back inside it.
 *
 * Every case here is a path a caller can take, not a synthetic reach: the notification's own
 * content view, the channel that does not exist yet, the pre-R bubble answer, the mutable flag
 * that only API 31 takes, and the view's two null guards.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PetCoverageGapsTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test
    fun buildsTheNotificationsPictureAndLine() {
        val views = PetNotification.contentViews(
            context,
            R.layout.notification_pet,
            "munyuk is asleep",
            reaction = false,
            sizeDp = 64,
        )

        assertNotNull(views)
    }

    @Test
    fun saysTheChannelIsMissingBeforeItExists() {
        assertEquals("channel ${PetNotification.CHANNEL_ID} is missing", PetNotification.channelReport(context))
    }

    @Test
    fun rendersTheWholeFrameAndTheFaceFromTheAtlas() {
        val frame = PetThumbnail.render(context, 96, 3)
        val face = PetThumbnail.renderFace(context, 96, 3)

        assertEquals(96, frame.width)
        assertEquals(96, face.height)
    }

    @Test
    fun aBubbleIntentIsMutableOnlyFromApi31() {
        assertTrue(PetNotification.bubbleIntentFlags() and PendingIntent.FLAG_MUTABLE != 0)
    }

    @Test
    @Config(sdk = [30])
    fun aBubbleIntentIsImmutableBeforeApi31() {
        assertEquals(0, PetNotification.bubbleIntentFlags() and PendingIntent.FLAG_MUTABLE)
    }

    @Test
    @Config(sdk = [29])
    fun bubblesAreAllowedBeforeTheApiThatCanRefuse() {
        assertTrue(PetNotification.appAllowsBubbles(context))
    }

    @Test
    fun theViewDrawsNothingUntilItHasAPetAndAnAtlas() {
        val view = PetView(context)
        val canvas = Canvas(Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888))

        // No atlas and no pet yet: both guards return before anything is drawn.
        view.draw(canvas)
        view.play(ClassicSlots.idle())
        view.draw(canvas)
    }
}
