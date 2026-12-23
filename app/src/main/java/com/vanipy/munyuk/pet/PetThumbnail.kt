package com.vanipy.munyuk.pet

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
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

    /** The cell the notification shows: the current idle frame, or a reaction. */
    fun cellFor(nowMillis: Long, reaction: Boolean): Int =
        if (reaction) {
            ClassicSlots.IDLE_ROW * Atlas.COLUMNS + ClassicSlots.BLINK_COLUMN
        } else {
            ClassicSlots.idle().cellAt(nowMillis)
        }
}
