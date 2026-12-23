package com.vanipy.munyuk.pet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PetLinesTest {
    @Test
    fun hasLinesToSay() {
        assertTrue(PetLines.lines.size >= 5)
        assertTrue(PetLines.lines.all { it.isNotBlank() && it.length <= 24 })
    }

    @Test
    fun wrapsForwardAndBackward() {
        assertEquals(PetLines.lines.first(), PetLines.lineFor(0))
        assertEquals(PetLines.lines.first(), PetLines.lineFor(PetLines.lines.size))
        assertEquals(PetLines.lines.last(), PetLines.lineFor(-1))
    }

    @Test
    fun stepsToTheNextLine() {
        assertEquals(1, PetLines.nextIndex(0))
        assertEquals(0, PetLines.nextIndex(PetLines.lines.size - 1))
    }

    @Test
    fun changesLineOnTheInterval() {
        assertEquals(0, PetLines.indexAt(0, 15))
        assertEquals(0, PetLines.indexAt(14, 15))
        assertEquals(1, PetLines.indexAt(15, 15))
        assertEquals(2, PetLines.indexAt(31, 15))
    }

    @Test
    fun wrapsTheScheduleAroundTheLines() {
        val steps = PetLines.lines.size.toLong()
        assertEquals(0, PetLines.indexAt(steps * 15, 15))
    }

    @Test
    fun treatsTimeBeforeTheStartAsTheFirstLine() {
        assertEquals(0, PetLines.indexAt(-90, 15))
    }

    @Test
    fun refusesAnIntervalOfZero() {
        try {
            PetLines.indexAt(10, 0)
            throw AssertionError("expected a zero interval to be refused")
        } catch (error: IllegalArgumentException) {
            assertEquals("a schedule needs a positive interval", error.message)
        }
    }
}
