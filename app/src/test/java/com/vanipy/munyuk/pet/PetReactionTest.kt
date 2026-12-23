package com.vanipy.munyuk.pet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PetReactionTest {
    @Test
    fun hasShortReactions() {
        assertTrue(PetReaction.lines.size >= 3)
        assertTrue(PetReaction.lines.all { it.isNotBlank() && it.length <= 24 })
    }

    @Test
    fun wrapsTheReactionLines() {
        assertEquals(PetReaction.lines.first(), PetReaction.lineFor(0))
        assertEquals(PetReaction.lines.first(), PetReaction.lineFor(PetReaction.lines.size))
        assertEquals(PetReaction.lines.last(), PetReaction.lineFor(-1))
    }

    @Test
    fun picksTheReactionFromTheClock() {
        assertEquals(PetReaction.lines.first(), PetReaction.lineAt(0))
        assertEquals(PetReaction.lineFor(2), PetReaction.lineAt(2_000))
    }
}
