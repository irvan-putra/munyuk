package com.vanipy.munyuk

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.Drawable
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.nio.file.Files
import java.io.FileOutputStream

/**
 * Measures what the notification's small icon actually draws, in pixels.
 *
 * Android scales the drawable's whole 24dp box into the status-bar slot, so any
 * empty space inside the box shows up as an icon that looks small and off-centre.
 * This rasterizes it at 24x24 px and reports the bounding box of the pixels that
 * are not transparent, then draws the comparison picture.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SmallIconGeometryTest {

    // Renders land in a directory this run creates, never a fixed /tmp path:
    // two runs on one machine would otherwise write over each other's pictures.
    private val renders: File = Files.createTempDirectory("munyuk-render-").toFile()

    private fun render(name: String): String = File(renders, name).path
    private val context get() = RuntimeEnvironment.getApplication()
    private val density get() = context.resources.displayMetrics.density

    private fun raster(drawable: Drawable, size: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        return bitmap
    }

    /** Left, top, right and bottom of the drawn pixels, exclusive on the right and bottom. */
    private fun bounds(bitmap: Bitmap): IntArray {
        var left = bitmap.width
        var top = bitmap.height
        var right = -1
        var bottom = -1
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                if (Color.alpha(bitmap.getPixel(x, y)) != 0) {
                    if (x < left) left = x
                    if (y < top) top = y
                    if (x > right) right = x
                    if (y > bottom) bottom = y
                }
            }
        }
        return intArrayOf(left, top, right + 1, bottom + 1)
    }

    private fun report(label: String, bitmap: Bitmap) {
        val b = bounds(bitmap)
        val w = b[2] - b[0]
        val h = b[3] - b[1]
        println(
            "$label: left=${b[0]} top=${b[1]} right=${b[2]} bottom=${b[3]} " +
                "width=$w height=$h centreX=${(b[0] + b[2]) / 2.0} centreY=${(b[1] + b[3]) / 2.0}",
        )
    }

    @Test
    fun measuresTheSmallIcon() {
        val icon = context.getDrawable(R.drawable.ic_notification_small)!!
        report("munyuk small icon at 24px", raster(icon, 24))

        // Android's own guidance for a notification icon: the shape inside a 22dp
        // circle with 1dp of padding, so this is what "correct" measures.
        report("reference 22-in-24 circle at 24px", reference(24))
    }

    /** A filled circle of diameter 22 in a 24 box, drawn the same way the icon is. */
    private fun reference(size: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = Color.WHITE
        }
        val scale = size / 24f
        canvas.drawCircle(12 * scale, 12 * scale, 11 * scale, paint)
        return bitmap
    }

    /** The icon where it actually lives: a dark status bar, beside a clock. */
    @Test
    fun drawsTheStatusBar() {
        val width = (411 * density).toInt()
        val barHeight = (28 * density).toInt()
        val bitmap = Bitmap.createBitmap(width, barHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor("#0B0B0B"))
        val icon = context.getDrawable(R.drawable.ic_notification_small)!!
        val size = (18 * density).toInt()
        val left = (6 * density).toInt()
        icon.setBounds(left, (barHeight - size) / 2, left + size, (barHeight + size) / 2)
        icon.draw(canvas)
        val text = android.graphics.Paint().apply {
            color = Color.parseColor("#EDEDED")
            textSize = 13 * density
            isAntiAlias = true
        }
        canvas.drawText("17:31", (14 * density).toFloat(), barHeight / 2f + 5 * density, text)
        FileOutputStream(File(render("status-bar.png"))).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        println("status bar icon ${size}px (18dp) on a ${barHeight}px bar")
    }

    @Test
    fun drawsTheComparison() {
        val icon = context.getDrawable(R.drawable.ic_notification_small)!!
        val sizes = listOf(24, 96)
        val gap = 16
        val width = sizes.sumOf { it * 2 } + gap * (sizes.size * 2 + 1)
        val height = 96 + gap * 2
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor("#1B1510"))
        var x = gap.toFloat()
        for (size in sizes) {
            canvas.drawBitmap(raster(icon, size), x, gap.toFloat(), null)
            x += size + gap
            canvas.drawBitmap(reference(size), x, gap.toFloat(), null)
            x += size + gap
        }
        FileOutputStream(File(render("small-icon-compare.png"))).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
