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
     * The pet's face alone, filling the square edge to edge.
     *
     * A full frame is mostly body and tail, and a face cropped with margins shows
     * up in a round notification slot as a small picture with a ring of background
     * around it. So this finds the head's own drawn pixels and scales exactly that
     * to the square: the picture touches all four edges, like an app icon does.
     */
    fun renderFace(context: Context, sizePx: Int, cell: Int): Bitmap {
        val atlas = context.assets.open(ASSET_ATLAS).use { BitmapFactory.decodeStream(it) }
        val column = cell % Atlas.COLUMNS
        val row = cell / Atlas.COLUMNS
        val frameLeft = column * Atlas.FRAME_WIDTH
        val frameTop = row * Atlas.FRAME_HEIGHT
        val drawn = drawnBox(atlas, frameLeft, frameTop)

        // The head is the top of the drawn area; take its own pixels, not the band.
        val headBandBottom = (drawn.top + drawn.height() * FACE_HEIGHT / 100)
            .coerceAtMost(drawn.bottom)
        val head = drawnBox(atlas, drawn.left, drawn.top, drawn.right, headBandBottom)

        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        // Fill, not fit: the longer side decides the scale and the overflow is
        // cropped, so no transparent band survives.
        val scale = maxOf(sizePx.toFloat() / head.width(), sizePx.toFloat() / head.height())
        val drawnWidth = (head.width() * scale).toInt()
        val drawnHeight = (head.height() * scale).toInt()
        val left = (sizePx - drawnWidth) / 2
        val top = (sizePx - drawnHeight) / 2
        canvas.drawBitmap(
            atlas,
            head,
            Rect(left, top, left + drawnWidth, top + drawnHeight),
            Paint(Paint.FILTER_BITMAP_FLAG),
        )
        return bitmap
    }

    /** The part of a region that is not transparent, in atlas coordinates. */
    private fun drawnBox(
        atlas: Bitmap,
        fromX: Int,
        fromY: Int,
        toX: Int = fromX + Atlas.FRAME_WIDTH,
        toY: Int = fromY + Atlas.FRAME_HEIGHT,
    ): Rect {
        var left = toX
        var top = toY
        var right = fromX
        var bottom = fromY
        for (y in fromY until toY) {
            for (x in fromX until toX) {
                if (Color.alpha(atlas.getPixel(x, y)) != 0) {
                    if (x < left) left = x
                    if (y < top) top = y
                    if (x > right) right = x
                    if (y > bottom) bottom = y
                }
            }
        }
        if (right < left || bottom < top) return Rect(fromX, fromY, toX, toY)
        return Rect(left, top, right + 1, bottom + 1)
    }

    /** How much of the drawn area's height the head takes, as a percentage. */
    const val FACE_HEIGHT = 58

    /** The cell the notification shows: the current idle frame, or a reaction. */
    fun cellFor(nowMillis: Long, reaction: Boolean): Int =
        if (reaction) {
            ClassicSlots.IDLE_ROW * Atlas.COLUMNS + ClassicSlots.BLINK_COLUMN
        } else {
            ClassicSlots.idle().cellAt(nowMillis)
        }
}
