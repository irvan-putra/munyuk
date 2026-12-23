package com.vanipy.munyuk.pet

/** What the pet does when the notification's button is pressed. */
object PetReaction {
    val lines: List<String> = listOf(
        "heh, that tickles",
        "munyuk wriggles",
        "he likes that",
    )

    fun lineFor(index: Int): String = lines[Math.floorMod(index, lines.size)]

    /** Picks a line from the clock, so pressing twice in a row says something new. */
    fun lineAt(nowMillis: Long): String = lineFor((nowMillis / 1_000L).toInt())
}
