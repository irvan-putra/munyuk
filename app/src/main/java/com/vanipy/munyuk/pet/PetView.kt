package com.vanipy.munyuk.pet

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.SystemClock
import android.view.View

/** Draws one pet atlas and plays a loop from it. */
class PetView(context: Context) : View(context) {
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val source = Rect()
    private val target = Rect()

    private var atlas: Bitmap? = null
    private var pet: PetPackage? = null
    private var loop: SpriteLoop = ClassicSlots.idle()
    private var startedAt = SystemClock.uptimeMillis()

    fun show(pet: PetPackage, atlas: Bitmap) {
        this.pet = pet
        this.atlas = atlas
        this.startedAt = SystemClock.uptimeMillis()
        invalidate()
    }

    fun play(next: SpriteLoop) {
        loop = next
        startedAt = SystemClock.uptimeMillis()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bitmap = atlas ?: return
        val current = pet ?: return

        val cell = loop.cellAt(SystemClock.uptimeMillis() - startedAt)
        val column = cell % Atlas.COLUMNS
        val row = cell / Atlas.COLUMNS
        if (row >= current.rows) return

        source.set(
            column * Atlas.FRAME_WIDTH,
            row * Atlas.FRAME_HEIGHT,
            (column + 1) * Atlas.FRAME_WIDTH,
            (row + 1) * Atlas.FRAME_HEIGHT,
        )

        val scale = minOf(
            width.toFloat() / Atlas.FRAME_WIDTH,
            height.toFloat() / Atlas.FRAME_HEIGHT,
        )
        val drawnWidth = (Atlas.FRAME_WIDTH * scale).toInt()
        val drawnHeight = (Atlas.FRAME_HEIGHT * scale).toInt()
        val left = (width - drawnWidth) / 2
        val top = (height - drawnHeight) / 2
        target.set(left, top, left + drawnWidth, top + drawnHeight)

        canvas.drawBitmap(bitmap, source, target, paint)
        postInvalidateOnAnimation()
    }
}
