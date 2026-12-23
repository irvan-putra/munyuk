package com.vanipy.munyuk

import android.Manifest
import org.junit.Assert.assertNotNull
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
    fun bubbleActivityStarts() {
        val controller = Robolectric.buildActivity(PetBubbleActivity::class.java).setup()

        assertNotNull(controller.get())
    }
}
