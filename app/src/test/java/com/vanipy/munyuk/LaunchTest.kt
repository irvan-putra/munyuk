package com.vanipy.munyuk

import android.Manifest
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The first launch has to survive on a phone; this is the closest run available here. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LaunchTest {
    @Test
    fun mainActivityStartsWithNotificationsAllowed() {
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()

        assertNotNull(controller.get())
    }

    @Test
    fun mainActivityStartsBeforeThePermissionIsAnswered() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()

        assertNotNull(controller.get())
    }

    @Test
    fun theShowButtonPostsAndSaysWhatHappened() {
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()

        activity.findViewById<android.widget.Button>(com.vanipy.munyuk.R.id.show_pet).performClick()

        val status = activity.findViewById<android.widget.TextView>(com.vanipy.munyuk.R.id.pet_status)
        assertTrue(status.text.toString().contains("ok · notification: posted to the shade"))
    }

    @Test
    fun theShowButtonAsksFirstAndThenSaysWhyItCouldNotPost() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val status = activity.findViewById<android.widget.TextView>(com.vanipy.munyuk.R.id.pet_status)

        activity.findViewById<android.widget.Button>(com.vanipy.munyuk.R.id.show_pet).performClick()
        assertTrue(status.text.toString().contains("asking for notification permission"))

        activity.onRequestPermissionsResult(
            1,
            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
            intArrayOf(android.content.pm.PackageManager.PERMISSION_DENIED),
        )
        assertTrue(status.text.toString().contains("failed · notification: not posted: notifications are blocked"))
        assertTrue(status.text.toString().contains("ok · channel"))
    }

    @Test
    fun bubbleActivityStarts() {
        val controller = Robolectric.buildActivity(PetBubbleActivity::class.java).setup()

        assertNotNull(controller.get())
    }
}
