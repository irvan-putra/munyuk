package com.vanipy.munyuk

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.TextView
import com.vanipy.munyuk.pet.PetSchedule
import com.vanipy.munyuk.pet.PetPackageReader
import com.vanipy.munyuk.pet.PetPackageResult
import com.vanipy.munyuk.pet.PetView

/** Shows the built-in pet and posts its bubble. The overlay comes later. */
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

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
        } else {
            postBubble()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_NOTIFICATIONS &&
            grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
        ) {
            postBubble()
        }
    }

    private fun postBubble() {
        try {
            PetSchedule.postCurrent(this)
            PetSchedule.start(this)
        } catch (error: RuntimeException) {
            // The bubble is a bonus: if the platform refuses it, the pet still draws.
            Log.e("munyuk", "the bubble could not be posted", error)
        }
    }

    private companion object {
        const val REQUEST_NOTIFICATIONS = 1
    }
}
