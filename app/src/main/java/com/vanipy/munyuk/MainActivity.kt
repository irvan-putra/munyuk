package com.vanipy.munyuk

import android.app.Activity
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.TextView
import com.vanipy.munyuk.pet.PetPackageResult
import com.vanipy.munyuk.pet.PetPackageReader
import com.vanipy.munyuk.pet.PetView

/** Shows the built-in pet. The bubble and the overlay come later. */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val view = PetView(this)
        val label = TextView(this).apply {
            text = "munyuk ${BuildConfig.VERSION_NAME}"
            setTextColor(0xFFE8DCC8.toInt())
            gravity = Gravity.CENTER
        }
        val layout = FrameLayout(this).apply {
            setBackgroundColor(0xFF14100D.toInt())
            addView(view, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            addView(label, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))
        }
        setContentView(layout)

        val json = assets.open("pets/munyuk/pet.json").bufferedReader().use { it.readText() }
        val atlas = assets.open("pets/munyuk/spritesheet.png").use { BitmapFactory.decodeStream(it) }
        when (val result = PetPackageReader.read(json, atlas.width, atlas.height)) {
            is PetPackageResult.Ok -> view.show(result.pet, atlas)
            is PetPackageResult.Invalid -> label.text = result.reason
        }
    }
}
