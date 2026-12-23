package com.vanipy.munyuk.pet

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PetPosterTest {
    private val context: Application get() = RuntimeEnvironment.getApplication()

    @Test
    fun postsEveryStepWhenNotificationsAreAllowed() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val steps = PetPoster.post(context)

        assertEquals(
            listOf("permission", "channel", "shortcut", "notification", "bubble", "alarm"),
            steps.map { it.name },
        )
        assertTrue(steps.all { it.ok })
        assertNotNull(
            context.getSystemService(NotificationManager::class.java).activeNotifications
                .firstOrNull { it.id == PetNotification.NOTIFICATION_ID },
        )
    }

    @Test
    fun aBlockedPermissionIsReportedAndDoesNotStopTheOtherSteps() {
        val steps = PetPoster.post(context)

        val permission = steps.first { it.name == "permission" }
        assertEquals(false, permission.ok)
        assertEquals("notifications blocked", permission.detail)
        val notification = steps.first { it.name == "notification" }
        assertEquals(false, notification.ok)
        assertEquals("not posted: notifications are blocked", notification.detail)
        // The steps after a failure still ran.
        assertTrue(steps.first { it.name == "channel" }.ok)
        assertTrue(steps.first { it.name == "shortcut" }.ok)
        assertTrue(steps.first { it.name == "alarm" }.ok)
    }

    @Test
    fun theBubbleLineChecksTheShortcutAndThePanel() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val bubble = PetPoster.post(context).first { it.name == "bubble" }

        assertTrue(bubble.ok)
        assertTrue(bubble.detail.contains("shortcut"))
    }

    @Test
    fun everyAttemptReplacesTheLastReport() {
        PetPoster.post(context)
        val steps = PetPoster.post(context)

        assertEquals(6, steps.size)
        assertEquals(6, PetDiagnostics.snapshot().size)
    }
}
