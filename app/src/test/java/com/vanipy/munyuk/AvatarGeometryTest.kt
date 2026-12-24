package com.vanipy.munyuk

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.IconCompat
import com.vanipy.munyuk.pet.PetNotification
import com.vanipy.munyuk.pet.PetThumbnail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Measures the avatar the notification carries, and draws what the template does
 * with it, so the size can be checked in pixels rather than in attributes.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AvatarGeometryTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val density get() = context.resources.displayMetrics.density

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

    @Test
    fun thePersonCarriesAColourFaceAtTheAvatarSize() {
        val notification = PetNotification.build(context, "still here")
        val person = NotificationCompat.MessagingStyle
            .extractMessagingStyleFromNotification(notification)!!
            .user
        val icon = person.icon
        assertNotNull("the person has an avatar", icon)
        assertEquals("the avatar is a bitmap, not the monochrome small icon", IconCompat.TYPE_BITMAP, icon!!.type)
        assertEquals(IconCompat.TYPE_BITMAP, PetNotification.avatar(context).type)

        val avatarPx = PetNotification.avatarPx(context)
        val face = PetThumbnail.renderFace(context, avatarPx, PetThumbnail.cellFor(0, reaction = false))
        val box = bounds(face)
        val width = box[2] - box[0]
        val height = box[3] - box[1]
        println("density=$density avatarPx=$avatarPx avatarDp=${avatarPx / density}")
        println("face drawn box: left=${box[0]} top=${box[1]} right=${box[2]} bottom=${box[3]} width=$width height=$height of ${face.width}")
        println("face fills ${(100 * width / face.width)}% wide and ${(100 * height / face.height)}% tall of its box")
        println("reference 48dp app icon slot = ${(48 * density).toInt()} px")
        assertTrue("the avatar is at least 48dp", avatarPx >= (48 * density).toInt() - 1)
        assertTrue("the face fills most of the avatar", width > face.width * 3 / 4 && height > face.height * 3 / 4)
    }

    /** The row as his phone draws it: 411dp wide at 420dpi, which is density 2.625. */
    @Test
    fun drawsTheRowAtHisDensity() {
        val slotDp = 48
        val slot = (slotDp * density).toInt()
        val rowDp = 72
        val rowHeight = (rowDp * density).toInt()
        val width = (411 * density).toInt()
        val gap = (16 * density).toInt()
        val bitmap = Bitmap.createBitmap(width, rowHeight * 2, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor("#1B1510"))
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply { isAntiAlias = true }

        val avatarPx = PetNotification.avatarPx(context)
        val face = PetThumbnail.renderFace(context, avatarPx, PetThumbnail.cellFor(0, reaction = false))
        val faceBox = bounds(face)

        // Row 1: munyuk's icon in the slot, the way the template clips it round.
        val circle = Path2()
        canvas.save()
        canvas.clipPath(circle.of(gap + slot / 2f, (rowHeight - slot) / 2f + slot / 2f, slot / 2f))
        canvas.drawBitmap(Bitmap.createScaledBitmap(face, slot, slot, true), gap.toFloat(), (rowHeight - slot) / 2f, paint)
        canvas.restore()

        // Row 2: a normal app icon at the same slot, full bleed, for comparison.
        val reference = Bitmap.createBitmap(slot, slot, Bitmap.Config.ARGB_8888)
        val refCanvas = Canvas(reference)
        refCanvas.drawColor(Color.parseColor("#3A6EA5"))
        canvas.save()
        canvas.translate(gap.toFloat(), rowHeight.toFloat() + (rowHeight - slot) / 2f)
        canvas.clipPath(circle.of(slot / 2f, slot / 2f, slot / 2f))
        canvas.drawBitmap(reference, 0f, 0f, null)
        canvas.restore()

        // Labels and a text line, so the row reads like the shade.
        val text = Paint().apply {
            color = Color.parseColor("#E8DCC8")
            textSize = 14 * density
            isAntiAlias = true
        }
        val sub = Paint().apply {
            color = Color.parseColor("#A89478")
            textSize = 12 * density
            isAntiAlias = true
        }
        canvas.drawText("munyuk", (gap * 2 + slot).toFloat(), rowHeight / 2f, text)
        canvas.drawText("drink some water", (gap * 2 + slot).toFloat(), rowHeight / 2f + 16 * density, sub)
        canvas.drawText("another app", (gap * 2 + slot).toFloat(), rowHeight * 1.5f, text)
        canvas.drawText("a notification", (gap * 2 + slot).toFloat(), rowHeight * 1.5f + 16 * density, sub)

        FileOutputStream(File("/tmp/row-at-his-density.png")).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        val fw = faceBox[2] - faceBox[0]
        val fh = faceBox[3] - faceBox[1]
        println("density=$density slot=${slot}px (${slotDp}dp) row=${rowHeight}px")
        println("face bitmap ${face.width}x${face.height}: drawn box left=${faceBox[0]} top=${faceBox[1]} right=${faceBox[2]} bottom=${faceBox[3]}")
        println("face fills ${100 * fw / face.width}% wide and ${100 * fh / face.height}% tall")
    }

    @Test
    fun theBubbleIconIsAnAdaptiveCanvas() {
        val icon = PetNotification.bubbleIcon(context)
        assertEquals(IconCompat.TYPE_ADAPTIVE_BITMAP, icon.type)
        val bitmap = icon.bitmap!!
        val box = bounds(bitmap)
        val width = box[2] - box[0]
        val height = box[3] - box[1]
        println("bubble icon canvas ${bitmap.width}x${bitmap.height}px at density $density")
        println("bubble icon content left=${box[0]} top=${box[1]} right=${box[2]} bottom=${box[3]} width=$width height=$height")
        println("content is ${100 * width / bitmap.width}% of the canvas, centred at ${(box[0] + box[2]) / 2.0}, ${(box[1] + box[3]) / 2.0}")
        // IconCompat normalises an adaptive bitmap, so the canvas comes back scaled;
        // what matters is that the face is centred and fills the icon, not a ring.
        assertTrue("the face fills the icon", width > bitmap.width * 9 / 10 && height > bitmap.height * 9 / 10)
        assertEquals(bitmap.width / 2.0, (box[0] + box[2]) / 2.0, 3.0)
        assertEquals(bitmap.height / 2.0, (box[1] + box[3]) / 2.0, 3.0)
    }

    /** The three candidates in the same slot: the launcher icon, the face, a stock icon. */
    @Test
    fun drawsTheCandidatesInTheSameSlot() {
        val slot = (48 * density).toInt()
        val rowHeight = (72 * density).toInt()
        val width = (411 * density).toInt()
        val gap = (16 * density).toInt()
        val bitmap = Bitmap.createBitmap(width, rowHeight * 4, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor("#1B1510"))
        val circle = Path2()
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply { isAntiAlias = true }

        val launcher = android.graphics.BitmapFactory.decodeResource(context.resources, R.drawable.ic_launcher)
        val face = PetThumbnail.renderFace(context, PetNotification.avatarPx(context), PetThumbnail.cellFor(0, reaction = false))
        val reference = Bitmap.createBitmap(slot, slot, Bitmap.Config.ARGB_8888)
        Canvas(reference).drawColor(Color.parseColor("#3A6EA5"))

        val bubble = PetNotification.bubbleIcon(context).bitmap!!
        val labels = listOf("launcher icon in the slot", "bubble icon, adaptive canvas", "the notification's own face", "a stock app icon")
        val sources = listOf(launcher, bubble, face, reference)
        val text = Paint().apply {
            color = Color.parseColor("#E8DCC8")
            textSize = 14 * density
            isAntiAlias = true
        }
        sources.forEachIndexed { index, source ->
            val top = rowHeight * index + (rowHeight - slot) / 2f
            canvas.save()
            canvas.clipPath(circle.of(gap + slot / 2f, top + slot / 2f, slot / 2f))
            canvas.drawBitmap(Bitmap.createScaledBitmap(source, slot, slot, true), gap.toFloat(), top, paint)
            canvas.restore()
            canvas.drawText(labels[index], (gap * 2 + slot).toFloat(), top + slot / 2f, text)
        }
        FileOutputStream(File("/tmp/slot-candidates.png")).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        println("slot=${slot}px at density $density; launcher ${launcher.width}x${launcher.height}, face ${face.width}x${face.height}, reference ${reference.width}x${reference.height}")
    }

    @Test
    fun drawsWhatTheTemplateDoesWithIt() {
        val avatarPx = PetNotification.avatarPx(context)
        val face = PetThumbnail.renderFace(context, avatarPx, PetThumbnail.cellFor(0, reaction = false))
        val slot = (48 * density).toInt()
        val small = context.getDrawable(R.drawable.ic_notification_small)!!
        val gap = (16 * density).toInt()

        val width = slot * 2 + gap * 3
        val height = slot + gap * 2 + (12 * density).toInt()
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor("#1B1510"))

        // The avatar as the template draws it: clipped into a circle at the slot size.
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply { isAntiAlias = true }
        val circle = Path2()
        canvas.save()
        canvas.clipPath(circle.of(gap + slot / 2f, gap + slot / 2f, slot / 2f))
        canvas.drawBitmap(
            Bitmap.createScaledBitmap(face, slot, slot, true),
            gap.toFloat(),
            gap.toFloat(),
            paint,
        )
        canvas.restore()

        // A reference app icon at the same slot, and the small icon at 24dp.
        val reference = Bitmap.createBitmap(slot, slot, Bitmap.Config.ARGB_8888)
        val refCanvas = Canvas(reference)
        refCanvas.drawColor(Color.parseColor("#3A6EA5"))
        canvas.drawBitmap(reference, (gap * 2 + slot).toFloat(), gap.toFloat(), null)
        small.setBounds(gap * 3 + slot * 2, gap, gap * 3 + slot * 2 + (24 * density).toInt(), gap + (24 * density).toInt())
        small.draw(canvas)

        FileOutputStream(File("/tmp/avatar-slot.png")).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        println("slot=${slot}px (48dp), avatar bitmap=${avatarPx}px, small icon=${(24 * density).toInt()}px (24dp)")
    }

    /** A circle path, so the render matches the template's round avatar slot. */
    private class Path2 {
        private val path = android.graphics.Path()
        fun of(cx: Float, cy: Float, radius: Float): android.graphics.Path {
            path.reset()
            path.addCircle(cx, cy, radius, android.graphics.Path.Direction.CW)
            return path
        }
    }
}
