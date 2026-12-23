package com.vanipy.munyuk

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Draws the pet screen as the phone would, so the bubbles-off state can be seen
 * without a device. Not an assertion about pixels; it writes a picture.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotTest {
    private fun draw(activity: MainActivity, path: String) {
        val decor: View = activity.window.decorView
        val width = 1080
        val height = 2340
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
        )
        decor.layout(0, 0, width, height)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bitmap))
        FileOutputStream(File(path)).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun drawsTheBubblesOffScreen() {
        draw(Robolectric.buildActivity(MainActivity::class.java).setup().get(), "/tmp/bubbles-off.png")
    }

    @Test
    fun drawsTheScreenAfterPressingBubbleSettings() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        // The first launch asks for notifications; that is not the press.
        org.robolectric.Shadows.shadowOf(activity).nextStartedActivity
        activity.findViewById<View>(R.id.bubble_settings).performClick()
        draw(activity, "/tmp/bubble-settings-pressed.png")
    }
}
