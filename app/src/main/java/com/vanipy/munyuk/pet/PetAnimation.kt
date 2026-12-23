package com.vanipy.munyuk.pet

/** A looping strip of cells inside one atlas row. */
data class SpriteLoop(
    val firstCell: Int,
    val frameCount: Int,
    val frameMillis: Long,
) {
    init {
        require(frameCount > 0) { "a loop needs at least one frame" }
        require(frameMillis > 0) { "a loop needs a frame duration" }
    }

    /** Which frame of the loop is showing after [elapsedMillis] of playing it. */
    fun frameIndexAt(elapsedMillis: Long): Int {
        val elapsed = if (elapsedMillis < 0) 0L else elapsedMillis
        return ((elapsed / frameMillis) % frameCount).toInt()
    }

    fun cellAt(elapsedMillis: Long): Int = firstCell + frameIndexAt(elapsedMillis)
}

/** The classic atlas rows this renderer knows how to play. */
object ClassicSlots {
    const val IDLE_ROW = 0
    const val IDLE_FRAMES = 6
    const val NEUTRAL_COLUMN = 6
    const val BLINK_COLUMN = 7
    const val WALK_ROW = 1
    const val WALK_FRAMES = 4
    const val FRAME_MILLIS = 180L

    fun idle(): SpriteLoop = SpriteLoop(
        firstCell = IDLE_ROW * Atlas.COLUMNS,
        frameCount = IDLE_FRAMES,
        frameMillis = FRAME_MILLIS,
    )

    fun walk(): SpriteLoop = SpriteLoop(
        firstCell = WALK_ROW * Atlas.COLUMNS,
        frameCount = WALK_FRAMES,
        frameMillis = FRAME_MILLIS,
    )
}
