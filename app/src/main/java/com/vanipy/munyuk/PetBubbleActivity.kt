package com.vanipy.munyuk

import android.app.Activity
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.TextView
import com.vanipy.munyuk.pet.PetLines
import com.vanipy.munyuk.pet.PetPackageReader
import com.vanipy.munyuk.pet.PetPackageResult
import com.vanipy.munyuk.pet.PetView

/** The panel a bubble expands into: the pet and its current line. */
class PetBubbleActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val petView = PetView(this)
        val line = TextView(this).apply {
            text = PetLines.lineFor(PetLines.indexAt(System.currentTimeMillis() / 60_000, UPDATE_MINUTES))
            setTextColor(0xFFE8DCC8.toInt())
            gravity = Gravity.CENTER
        }
        val layout = FrameLayout(this).apply {
            setBackgroundColor(0xFF14100D.toInt())
            addView(petView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            addView(line, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))
        }
        setContentView(layout)

        val json = assets.open("pets/munyuk/pet.json").bufferedReader().use { it.readText() }
        val atlas = assets.open("pets/munyuk/spritesheet.png").use { BitmapFactory.decodeStream(it) }
        when (val result = PetPackageReader.read(json, atlas.width, atlas.height)) {
            is PetPackageResult.Ok -> petView.show(result.pet, atlas)
            is PetPackageResult.Invalid -> line.text = result.reason
        }
    }

    companion object {
        /** How often the bubble picks a new line. */
        const val UPDATE_MINUTES = 15L
    }
}
