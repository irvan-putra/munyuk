package com.vanipy.munyuk

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.vanipy.munyuk.pet.PetNotification
import com.vanipy.munyuk.pet.PetReaction

/** "Pet him" without opening the app: the pet answers in the notification. */
class PetReactionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        PetNotification.post(context, PetReaction.lineAt(System.currentTimeMillis()), reaction = true)
    }
}
