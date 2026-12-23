package com.vanipy.munyuk.pet

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect

/**
 * Draws one atlas cell into a bitmap, so the notification's picture comes from
 * the same artwork and the same renderer rules as the pet on screen.
 */
object PetThumbnail {
    const val ASSET_MANIFEST = "pets/munyuk/pet.json"
    const val ASSET_ATLAS = "pets/munyuk/spritesheet.png"

    fun render(context: Context, sizePx: Int, cell: Int): Bitmap {
        val atlas = context.assets.open(ASSET_ATLAS).use { BitmapFactory.decodeStream(it) }
        val column = cell % Atlas.COLUMNS
        val row = cell / Atlas.COLUMNS
        val source = Rect(
            column * Atlas.FRAME_WIDTH,
            row * Atlas.FRAME_HEIGHT,
            (column + 1) * Atlas.FRAME_WIDTH,
            (row + 1) * Atlas.FRAME_HEIGHT,
        )
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val scale = sizePx.toFloat() / Atlas.FRAME_HEIGHT
        val drawnWidth = (Atlas.FRAME_WIDTH * scale).toInt()
        val left = (sizePx - drawnWidth) / 2
        canvas.drawBitmap(
            atlas,
            source,
            Rect(left, 0, left + drawnWidth, sizePx),
            Paint(Paint.FILTER_BITMAP_FLAG),
        )
        return bitmap
    }

    /**
     * The pet's face alone, for the notification's avatar and large icon.
     *
     * A full frame is mostly body and tail; in a round avatar slot that reads as
     * an empty circle with a small shape in it. This finds the frame's drawn area,
     * takes the head off the top of it and centres it, so the face fills the slot
     * whatever the artwork does inside its frame.
     */
    fun renderFace(context: Context, sizePx: Int, cell: Int): Bitmap {
        val atlas = context.assets.open(ASSET_ATLAS).use { BitmapFactory.decodeStream(it) }
        val column = cell % Atlas.COLUMNS
        val row = cell / Atlas.COLUMNS
        val frameLeft = column * Atlas.FRAME_WIDTH
        val frameTop = row * Atlas.FRAME_HEIGHT
        val drawn = drawnBox(atlas, frameLeft, frameTop)

        val headWidth = (drawn.width() * FACE_WIDTH / 100).coerceAtMost(Atlas.FRAME_WIDTH)
        val centreX = drawn.centerX()
        val left = (centreX - headWidth / 2).coerceIn(frameLeft, frameLeft + Atlas.FRAME_WIDTH - headWidth)
        val top = drawn.top
        val bottom = (drawn.top + drawn.height() * FACE_HEIGHT / 100)
            .coerceAtMost(frameTop + Atlas.FRAME_HEIGHT)
        val source = Rect(left, top, left + headWidth, bottom)

        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val scale = minOf(
            sizePx.toFloat() / source.width(),
            sizePx.toFloat() / source.height(),
        )
        val drawnWidth = (source.width() * scale).toInt()
        val drawnHeight = (source.height() * scale).toInt()
        val x = (sizePx - drawnWidth) / 2
        val y = (sizePx - drawnHeight) / 2
        canvas.drawBitmap(
            atlas,
            source,
            Rect(x, y, x + drawnWidth, y + drawnHeight),
            Paint(Paint.FILTER_BITMAP_FLAG),
        )
        return bitmap
    }

    /** The part of one frame that is not transparent, in atlas coordinates. */
    private fun drawnBox(atlas: Bitmap, frameLeft: Int, frameTop: Int): Rect {
        var left = frameLeft + Atlas.FRAME_WIDTH
        var top = frameTop + Atlas.FRAME_HEIGHT
        var right = frameLeft
        var bottom = frameTop
        for (y in frameTop until frameTop + Atlas.FRAME_HEIGHT) {
            for (x in frameLeft until frameLeft + Atlas.FRAME_WIDTH) {
                if (Color.alpha(atlas.getPixel(x, y)) != 0) {
                    if (x < left) left = x
                    if (y < top) top = y
                    if (x > right) right = x
                    if (y > bottom) bottom = y
                }
            }
        }
        if (right < left || bottom < top) return Rect(frameLeft, frameTop, frameLeft + Atlas.FRAME_WIDTH, frameTop + Atlas.FRAME_HEIGHT)
        return Rect(left, top, right + 1, bottom + 1)
    }

    /** How much of the drawn area the head takes, as a percentage. */
    const val FACE_WIDTH = 84
    const val FACE_HEIGHT = 58

    /** The cell the notification shows: the current idle frame, or a reaction. */
    fun cellFor(nowMillis: Long, reaction: Boolean): Int =
        if (reaction) {
            ClassicSlots.IDLE_ROW * Atlas.COLUMNS + ClassicSlots.BLINK_COLUMN
        } else {
            ClassicSlots.idle().cellAt(nowMillis)
        }
}
