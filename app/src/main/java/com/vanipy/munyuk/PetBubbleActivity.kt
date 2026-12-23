package com.vanipy.munyuk

import android.app.Activity
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.vanipy.munyuk.pet.PetLines
import com.vanipy.munyuk.pet.PetNotification
import com.vanipy.munyuk.pet.PetPackageReader
import com.vanipy.munyuk.pet.PetPackageResult
import com.vanipy.munyuk.pet.PetReaction
import com.vanipy.munyuk.pet.PetView

/**
 * The panel a bubble expands into: a card with the pet, its current line and the
 * Pet him button.
 *
 * A layout belongs here, not on the notification: the bubble carries the
 * notification, and a custom content view on that notification is what stopped
 * the bubble floating at 0.1.16. This activity is the bubble's own content, so
 * it can look like the app.
 */
class PetBubbleActivity : Activity() {
    private lateinit var petView: PetView
    private lateinit var line: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        petView = PetView(this).apply { id = R.id.bubble_pet }
        line = TextView(this).apply {
            id = R.id.bubble_line
            text = currentLine()
            setTextColor(0xFFE8DCC8.toInt())
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 10, 0, 10)
        }
        val petHim = Button(this).apply {
            id = R.id.bubble_button
            text = getString(R.string.pet_button)
            setOnClickListener { petHim() }
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(0xFF14100D.toInt())
            setPadding(16, 12, 16, 16)
            addView(petView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
            addView(line, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            addView(petHim, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
        setContentView(card)

        val json = assets.open("pets/munyuk/pet.json").bufferedReader().use { it.readText() }
        val atlas = assets.open("pets/munyuk/spritesheet.png").use { BitmapFactory.decodeStream(it) }
        when (val result = PetPackageReader.read(json, atlas.width, atlas.height)) {
            is PetPackageResult.Ok -> petView.show(result.pet, atlas)
            is PetPackageResult.Invalid -> line.text = result.reason
        }
    }

    /** The button answers here too, and the shade keeps up with it. */
    private fun petHim() {
        val answer = PetReaction.lineAt(System.currentTimeMillis())
        line.text = answer
        try {
            PetNotification.post(this, answer, reaction = true)
        } catch (error: RuntimeException) {
            // A blocked notification must not take the card down with it.
            line.text = "$answer · $error"
        }
    }

    internal fun currentLine(): String =
        PetLines.lineFor(PetLines.indexAt(System.currentTimeMillis() / 60_000, UPDATE_MINUTES))

    companion object {
        /** How often the bubble picks a new line. */
        const val UPDATE_MINUTES = 15L
    }
}
