package com.vanipy.munyuk

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import com.vanipy.munyuk.pet.PetNotification
import com.vanipy.munyuk.pet.PetThumbnail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.nio.file.Files
import java.io.FileOutputStream

/** Renders the notification's own layouts and the icon comparison as pictures. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NotificationShotTest {

    // Renders land in a directory this run creates, never a fixed /tmp path:
    // two runs on one machine would otherwise write over each other's pictures.
    private val renders: File = Files.createTempDirectory("munyuk-render-").toFile()

    private fun render(name: String): String = File(renders, name).path
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val density get() = context.resources.displayMetrics.density

    private fun card(layout: Int, line: String): Bitmap {
        val view = LayoutInflater.from(context).inflate(layout, null, false)
        val image = view.findViewById<ImageView>(R.id.pet_image)
        val sizePx = (image.layoutParams.width * density).toInt().coerceAtLeast(56)
        image.setImageBitmap(PetThumbnail.render(context, sizePx, PetThumbnail.cellFor(0, reaction = false)))
        view.findViewById<TextView>(R.id.pet_line).text = line
        val width = (360 * density).toInt()
        view.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        view.layout(0, 0, width, view.measuredHeight)
        val bitmap = Bitmap.createBitmap(width, view.measuredHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor("#1B1510"))
        view.draw(canvas)
        return bitmap
    }

    private fun save(bitmap: Bitmap, path: String) {
        FileOutputStream(File(path)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun drawsBothForms() {
        save(card(R.layout.notification_pet_expanded, "drink some water"), render("notification-expanded.png"))
        save(card(R.layout.notification_pet, "drink some water"), render("notification-collapsed.png"))
    }

    /** The notification's small icon as the status bar draws it, and blown up. */
    @Test
    fun drawsTheSmallIcon() {
        val sizes = listOf(24, 96)
        val gap = (12 * density).toInt()
        val width = sizes.sumOf { (it * density).toInt() } + gap * (sizes.size + 1)
        val height = (96 * density).toInt() + gap * 2
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor("#1B1510"))
        var x = gap.toFloat()
        for (size in sizes) {
            val drawable = context.getDrawable(R.drawable.ic_notification_small)!!
            val px = (size * density).toInt()
            drawable.setBounds(0, 0, px, px)
            canvas.save()
            canvas.translate(x, gap.toFloat())
            drawable.draw(canvas)
            canvas.restore()
            x += px + gap
        }
        save(bitmap, render("small-icon.png"))
    }

    @Test
    fun drawsTheIconComparison() {
        val slot = (72 * density).toInt()
        val width = (360 * density).toInt()
        val height = slot + (56 * density).toInt()
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor("#1B1510"))

        val launcher = BitmapFactory.decodeResource(context.resources, R.drawable.ic_launcher)
        val pet = PetThumbnail.render(context, PetNotification.LARGE_ICON_PX, PetThumbnail.cellFor(0, reaction = false))
        val label = Paint().apply {
            color = Color.parseColor("#A89478")
            textSize = 11 * density
        }
        val gap = (24 * density).toInt()
        val left = gap
        val right = gap + slot + gap
        canvas.drawBitmap(Bitmap.createScaledBitmap(launcher, slot, slot, true), left.toFloat(), gap.toFloat(), null)
        canvas.drawBitmap(Bitmap.createScaledBitmap(pet, slot, slot, true), right.toFloat(), gap.toFloat(), null)
        canvas.drawText("app icon", left.toFloat(), (gap + slot + 18 * density), label)
        canvas.drawText("large icon", right.toFloat(), (gap + slot + 18 * density), label)
        save(bitmap, render("icon-compare.png"))
    }
}
