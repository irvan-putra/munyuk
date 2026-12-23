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
    private lateinit var bubbleHint: TextView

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
        bubbleHint = TextView(this).apply {
            id = R.id.bubble_hint
            setTextColor(0xFFC98A4B.toInt())
            textSize = 12f
            gravity = Gravity.CENTER
            text = ""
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
        lastPostedWithBubblesOn = PetNotification.bubblesAllowed(this)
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
        val allowed = PetNotification.bubblesAllowed(this)
        refreshBubbleHint(allowed)
        maybeRepost(allowed)
    }

    /** The line and its button exist only while bubbles are actually off. */
    internal fun refreshBubbleHint(allowed: Boolean = PetNotification.bubblesAllowed(this)) {
        findViewById<android.view.View>(R.id.bubble_row)?.visibility =
            if (allowed) android.view.View.GONE else android.view.View.VISIBLE
        // Name only a switch that exists on the phone: the app-wide Bubbles page.
        // The category's own state is not user-visible on every One UI build, so
        // when that is the missing half the app says it is handling it.
        bubbleHint.text = when {
            PetNotification.appAllowsBubbles(this) && !PetNotification.channelAllowsBubbles(this) ->
                "Android is not allowing munyuk's bubble category, and the app cannot change that. The diagnostics below say what it reports."
            else ->
                "bubbles are off for munyuk, so the pet cannot float over your apps. Turn on Bubbles (All) on munyuk's notification page."
        }
    }

    /**
     * Straight to the page that carries "Show as bubbles".
     *
     * Order, and what each one opens:
     *  1. ACTION_APP_NOTIFICATION_BUBBLE_SETTINGS (API 29+) - the app's bubble
     *     settings: "Show as bubbles" with the app's categories under it.
     *  2. ACTION_APP_NOTIFICATION_SETTINGS - the app's notification page, one
     *     level up; the bubble row is below the fold there.
     *  3. ACTION_CHANNEL_NOTIFICATION_SETTINGS - the Pet category alone.
     *  4. ACTION_APPLICATION_DETAILS_SETTINGS - the app's own page, last resort.
     * Whichever answers is named on screen and in the diagnostics, so a report
     * from a phone says which page actually opened.
     */
    private fun openBubbleSettings() {
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(
                    "app notification bubble settings" to Intent(Settings.ACTION_APP_NOTIFICATION_BUBBLE_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
                )
            }
            add(
                "app notification settings" to Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
            )
            add(
                "channel notification settings" to Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                    .putExtra(Settings.EXTRA_CHANNEL_ID, PetNotification.CHANNEL_ID),
            )
            add(
                "app details" to Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)),
            )
        }
        for ((label, intent) in candidates) {
            try {
                startActivity(intent)
                status.text = "bubble settings: opened $label"
                PetDiagnostics.record("bubble settings", true, label)
                return
            } catch (error: android.content.ActivityNotFoundException) {
                continue
            }
        }
        status.text = "bubble settings: no settings page answered"
        PetDiagnostics.record("bubble settings", false, "no settings page answered")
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
