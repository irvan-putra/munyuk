package com.vanipy.munyuk

import android.Manifest
import android.app.NotificationManager
import android.widget.Button
import android.widget.TextView
import com.vanipy.munyuk.pet.PetNotification
import com.vanipy.munyuk.pet.PetReaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The card a bubble opens: the pet, its line and the button. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BubbleCardTest {
    private fun activity() = Robolectric.buildActivity(PetBubbleActivity::class.java).setup().get()

    @Test
    fun theCardShowsTheLineAndTheButton() {
        val card = activity()

        val line = card.findViewById<TextView>(R.id.bubble_line)
        val button = card.findViewById<Button>(R.id.bubble_button)
        assertNotNull(card.findViewById<android.view.View>(R.id.bubble_pet))
        assertTrue(line.text.toString().isNotBlank())
        assertEquals("Pet him", button.text.toString())
    }

    @Test
    fun theButtonAnswersInTheCard() {
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val card = activity()

        card.findViewById<Button>(R.id.bubble_button).performClick()

        val line = card.findViewById<TextView>(R.id.bubble_line).text.toString()
        assertTrue(PetReaction.lines.contains(line))
        // And the notification in the shade carries the same answer.
        val posted = card.getSystemService(NotificationManager::class.java).activeNotifications
            .firstOrNull { it.id == PetNotification.NOTIFICATION_ID }
        assertNotNull(posted)
        assertTrue(
            posted!!.notification.extras.getCharSequence(android.app.Notification.EXTRA_TEXT).toString().contains(line),
        )
    }
}
