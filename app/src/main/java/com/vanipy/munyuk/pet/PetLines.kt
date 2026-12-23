package com.vanipy.munyuk.pet

/** The short lines the pet says in its bubble. Kept plain and quiet. */
object PetLines {
    val lines: List<String> = listOf(
        "still here",
        "the night is long",
        "small paws, no rush",
        "keep going",
        "drink some water",
        "i saw you working",
        "rest is allowed",
    )

    /** The line at [index], wrapping in both directions. */
    fun lineFor(index: Int): String = lines[Math.floorMod(index, lines.size)]

    /** The index after [index], wrapping. */
    fun nextIndex(index: Int): Int = Math.floorMod(index + 1, lines.size)

    /** The index that should be showing at [elapsedMinutes] with [everyMinutes] between lines. */
    fun indexAt(elapsedMinutes: Long, everyMinutes: Long): Int {
        require(everyMinutes > 0) { "a schedule needs a positive interval" }
        val steps = if (elapsedMinutes < 0) 0 else elapsedMinutes / everyMinutes
        return Math.floorMod(steps, lines.size.toLong()).toInt()
    }
}
