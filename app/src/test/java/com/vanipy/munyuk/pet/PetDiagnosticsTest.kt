package com.vanipy.munyuk.pet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PetDiagnosticsTest {
    @Test
    fun saysNothingWasTriedYet() {
        PetDiagnostics.clear()
        assertEquals("nothing tried yet", PetDiagnostics.summary())
    }

    @Test
    fun recordsEachStepAndSaysWhichFailed() {
        PetDiagnostics.clear()
        PetDiagnostics.record("channel", true, "ready")
        PetDiagnostics.record("notification", false, "blocked")

        val summary = PetDiagnostics.summary()
        assertTrue(summary.contains("ok · channel: ready"))
        assertTrue(summary.contains("failed · notification: blocked"))
        assertEquals(2, PetDiagnostics.snapshot().size)
    }

    @Test
    fun clearingForgetsTheLastAttempt() {
        PetDiagnostics.record("channel", true, "ready")
        PetDiagnostics.clear()

        assertEquals("nothing tried yet", PetDiagnostics.summary())
    }
}
