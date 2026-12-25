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
import java.nio.file.Files
import java.io.FileOutputStream

/**
 * Draws the pet screen as the phone would, so it can be seen without a device.
 * Not an assertion about pixels; it writes a picture.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotTest {

    // Renders land in a directory this run creates, never a fixed /tmp path:
    // two runs on one machine would otherwise write over each other's pictures.
    private val renders: File = Files.createTempDirectory("munyuk-render-").toFile()

    private fun render(name: String): String = File(renders, name).path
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

    /** The bubble's card, at the size the bubble asks for. */
    private fun drawBubble(activity: PetBubbleActivity, path: String) {
        val decor: View = activity.window.decorView
        val width = (360 * activity.resources.displayMetrics.density).toInt()
        val height = (280 * activity.resources.displayMetrics.density).toInt()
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
    fun drawsTheBubbleCard() {
        drawBubble(Robolectric.buildActivity(PetBubbleActivity::class.java).setup().get(), render("bubble-card.png"))
    }

    @Test
    fun drawsThePetScreen() {
        draw(Robolectric.buildActivity(MainActivity::class.java).setup().get(), render("pet-screen.png"))
    }
}
