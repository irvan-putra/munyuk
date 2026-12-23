package com.vanipy.munyuk

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.vanipy.munyuk.pet.PetNotification
import com.vanipy.munyuk.pet.PetPackageReader
import com.vanipy.munyuk.pet.PetPackageResult
import com.vanipy.munyuk.pet.PetDiagnostics
import com.vanipy.munyuk.pet.PetPoster
import com.vanipy.munyuk.pet.PetView

/** Shows the built-in pet, and a button that puts it in the notification shade. */
class MainActivity : Activity() {
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val petView = PetView(this)
        val label = TextView(this).apply {
            text = "munyuk ${BuildConfig.VERSION_NAME}"
            setTextColor(0xFFE8DCC8.toInt())
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            id = R.id.pet_status
            setTextColor(0xFFA89478.toInt())
            textSize = 12f
            gravity = Gravity.CENTER
        }
        val show = Button(this).apply {
            id = R.id.show_pet
            text = "Show munyuk"
            setOnClickListener { showPet() }
        }
        val settings = Button(this).apply {
            text = "Notification settings"
            setOnClickListener { openNotificationSettings() }
        }
        val bubbleHint = TextView(this).apply {
            id = R.id.bubble_hint
            setTextColor(0xFFC98A4B.toInt())
            textSize = 12f
            gravity = Gravity.CENTER
            text = "bubbles are off for munyuk, so the pet cannot float over your apps. On the page that opens, \"Show as bubbles\" sits at the top, under the app name."
        }
        val bubbleSettings = Button(this).apply {
            id = R.id.bubble_settings
            text = "Bubble settings"
            setOnClickListener { openBubbleSettings() }
        }
        val bubbleRow = LinearLayout(this).apply {
            id = R.id.bubble_row
            orientation = LinearLayout.VERTICAL
            addView(bubbleHint)
            addView(bubbleSettings)
        }
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            addView(show)
            addView(settings)
        }
        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 32)
            addView(status)
            addView(bubbleRow)
            addView(controls)
            addView(label)
        }
        val layout = FrameLayout(this).apply {
            setBackgroundColor(0xFF14100D.toInt())
            addView(petView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            addView(bottom, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM))
        }
        setContentView(layout)

        val json = assets.open("pets/munyuk/pet.json").bufferedReader().use { it.readText() }
        val atlas = assets.open("pets/munyuk/spritesheet.png").use { BitmapFactory.decodeStream(it) }
        when (val result = PetPackageReader.read(json, atlas.width, atlas.height)) {
            is PetPackageResult.Ok -> petView.show(result.pet, atlas)
            is PetPackageResult.Invalid -> status.text = result.reason
        }

        // Create the channel up front so the app's notification page shows the
        // Pet category even before the first post.
        PetNotification.ensureChannel(this)
        status.text = "not shown yet · ${describePermission()}"
        refreshBubbleHint()
        if (!PetNotification.notificationsAllowed(this) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
        }
    }

    /** The button: ask if it has to, then post and say what happened. */
    private fun showPet() {
        if (!PetNotification.notificationsAllowed(this) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
            status.text = "asking for notification permission"
            return
        }
        post()
    }

    private fun post() {
        PetPoster.post(this)
        status.text = PetDiagnostics.summary()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQUEST_NOTIFICATIONS) return
        // Either answer runs the whole attempt, so the screen shows the real
        // outcome instead of a hand-written line.
        post()
    }

    override fun onResume() {
        super.onResume()
        refreshBubbleHint()
    }

    /** The line and its button exist only while bubbles are actually off. */
    internal fun refreshBubbleHint(allowed: Boolean = PetNotification.bubblesAllowed(this)) {
        findViewById<android.view.View>(R.id.bubble_row)?.visibility =
            if (allowed) android.view.View.GONE else android.view.View.VISIBLE
    }

    /** Straight to the Pet category's page, with two fallbacks. */
    private fun openBubbleSettings() {
        // munyuk's own notification page, opened with the package alone: that is
        // the page whose top carries "Show as bubbles" under the app name, above
        // the category list. The channel page and the app's details page are the
        // fallbacks for phones that refuse it.
        val steps = listOf(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                .putExtra(Settings.EXTRA_CHANNEL_ID, PetNotification.CHANNEL_ID),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)),
        )
        for (intent in steps) {
            // Try rather than pre-resolve: some phones answer resolveActivity
            // with null for a settings page they would happily open.
            try {
                startActivity(intent)
                return
            } catch (error: android.content.ActivityNotFoundException) {
                continue
            }
        }
        status.text = "this phone has no settings page for munyuk"
    }

    private fun openNotificationSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
        }
        startActivity(intent)
    }

    private fun describePermission(): String {
        val allowed = PetNotification.notificationsAllowed(this)
        val channel = getSystemService(android.app.NotificationManager::class.java)
            .getNotificationChannel(PetNotification.CHANNEL_ID) != null
        return "notifications ${if (allowed) "allowed" else "blocked"} · channel ${if (channel) "on" else "off"}"
    }

    private companion object {
        const val REQUEST_NOTIFICATIONS = 1
    }
}
