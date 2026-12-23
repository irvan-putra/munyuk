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

    /** What the notification currently in the shade was posted with. */
    private var lastPostedWithBubblesOn: Boolean? = null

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
        lastPostedWithBubblesOn = PetNotification.appAllowsBubbles(this)
        status.text = PetDiagnostics.summary()
    }

    /**
     * A notification posted while bubbles were off keeps that state in the
     * shade. When the permission flips on, post a fresh one so the shade matches
     * the settings.
     */
    internal fun maybeRepost(allowed: Boolean) {
        if (allowed && lastPostedWithBubblesOn == false) {
            post()
        }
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
        maybeRepost(PetNotification.appAllowsBubbles(this))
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
