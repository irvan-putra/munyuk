package com.vanipy.munyuk

import android.Manifest
import android.app.NotificationManager
import com.vanipy.munyuk.pet.PetNotification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RepostTest {
    private fun posted(activity: MainActivity) =
        activity.getSystemService(NotificationManager::class.java).activeNotifications
            .firstOrNull { it.id == PetNotification.NOTIFICATION_ID }

    @Test
    fun aNotificationPostedWhileBubblesWereOffIsReplacedWhenTheyComeOn() {
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.findViewById<android.widget.Button>(R.id.show_pet).performClick()
        val before = posted(activity)
        assertNotNull(before)

        activity.maybeRepost(allowed = true)

        val after = posted(activity)
        assertNotNull(after)
        assert(after!!.postTime != before!!.postTime)
    }

    @Test
    fun nothingIsRepostedWhileBubblesAreStillOff() {
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.findViewById<android.widget.Button>(R.id.show_pet).performClick()
        val before = posted(activity)

        activity.maybeRepost(allowed = false)

        assertEquals(before!!.postTime, posted(activity)!!.postTime)
    }
}
