package com.vanipy.munyuk.pet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PetAnimationTest {
    @Test
    fun walksTheLoopOneFrameAtATime() {
        val loop = SpriteLoop(firstCell = 0, frameCount = 6, frameMillis = 180)

        assertEquals(0, loop.frameIndexAt(0))
        assertEquals(0, loop.frameIndexAt(179))
        assertEquals(1, loop.frameIndexAt(180))
        assertEquals(5, loop.frameIndexAt(900))
    }

    @Test
    fun wrapsAroundAtTheEndOfTheLoop() {
        val loop = SpriteLoop(firstCell = 0, frameCount = 6, frameMillis = 180)

        assertEquals(0, loop.frameIndexAt(1080))
        assertEquals(1, loop.frameIndexAt(1260))
    }

    @Test
    fun treatsTimeBeforeTheStartAsTheFirstFrame() {
        val loop = SpriteLoop(firstCell = 0, frameCount = 6, frameMillis = 180)

        assertEquals(0, loop.frameIndexAt(-500))
    }

    @Test
    fun offsetsTheCellByTheLoopStart() {
        val loop = SpriteLoop(firstCell = 8, frameCount = 4, frameMillis = 100)

        assertEquals(8, loop.cellAt(0))
        assertEquals(11, loop.cellAt(399))
    }

    @Test
    fun refusesALoopWithNoFrames() {
        try {
            SpriteLoop(firstCell = 0, frameCount = 0, frameMillis = 180)
            throw AssertionError("expected a loop with no frames to be refused")
        } catch (error: IllegalArgumentException) {
            assertEquals("a loop needs at least one frame", error.message)
        }
    }

    @Test
    fun refusesALoopWithNoFrameDuration() {
        try {
            SpriteLoop(firstCell = 0, frameCount = 6, frameMillis = 0)
            throw AssertionError("expected a loop with no duration to be refused")
        } catch (error: IllegalArgumentException) {
            assertEquals("a loop needs a frame duration", error.message)
        }
    }

    @Test
    fun idlePlaysTheSixFrameBreathingLoopInRowZero() {
        val loop = ClassicSlots.idle()

        assertEquals(0, loop.firstCell)
        assertEquals(6, loop.frameCount)
        assertEquals(180, loop.frameMillis)
    }

    @Test
    fun walkPlaysTheFourFrameWalkInRowOne() {
        val loop = ClassicSlots.walk()

        assertEquals(8, loop.firstCell)
        assertEquals(4, loop.frameCount)
        assertEquals(180, loop.frameMillis)
    }

    @Test
    fun loopsWithTheSameNumbersAreEqual() {
        val first = SpriteLoop(firstCell = 8, frameCount = 4, frameMillis = 100)
        val second = SpriteLoop(firstCell = 8, frameCount = 4, frameMillis = 100)

        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
        assertTrue(first.toString().contains("firstCell=8"))
    }

    @Test
    fun namesTheClassicColumns() {
        assertEquals(0, ClassicSlots.IDLE_ROW)
        assertEquals(6, ClassicSlots.IDLE_FRAMES)
        assertEquals(6, ClassicSlots.NEUTRAL_COLUMN)
        assertEquals(7, ClassicSlots.BLINK_COLUMN)
        assertEquals(1, ClassicSlots.WALK_ROW)
        assertEquals(4, ClassicSlots.WALK_FRAMES)
        assertEquals(180L, ClassicSlots.FRAME_MILLIS)
    }
}
