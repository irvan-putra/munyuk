package com.vanipy.munyuk

import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BubbleHintTest {
    private fun row(activity: MainActivity) = activity.findViewById<View>(R.id.bubble_row)

    @Test
    fun theHintIsShownWhileBubblesAreOff() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()

        assertEquals(View.VISIBLE, row(activity).visibility)
    }

    @Test
    fun theHintDisappearsWhenBubblesAreOn() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()

        activity.refreshBubbleHint(allowed = true)

        assertEquals(View.GONE, row(activity).visibility)
    }

    @Test
    fun theHintComesBackWhenTheyAreTurnedOffAgain() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()

        activity.refreshBubbleHint(allowed = true)
        activity.refreshBubbleHint(allowed = false)

        assertEquals(View.VISIBLE, row(activity).visibility)
    }

    @Test
    fun theButtonOpensTheAppNotificationSettings() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        // The first launch asks for notifications; that intent is not this one.
        org.robolectric.Shadows.shadowOf(activity).nextStartedActivity

        activity.findViewById<View>(R.id.bubble_settings).performClick()

        val started = org.robolectric.Shadows.shadowOf(activity).nextStartedActivity
        assertEquals(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS, started.action)
        assertEquals(activity.packageName, started.getStringExtra(android.provider.Settings.EXTRA_APP_PACKAGE))
        // Package only: the page whose top carries the bubble switch.
        assertEquals(null, started.getStringExtra(android.provider.Settings.EXTRA_CHANNEL_ID))
    }
}
