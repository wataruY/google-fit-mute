package com.googlefitmute.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.googlefitmute.domain.FitNotificationSnapshot
import com.googlefitmute.domain.GOOGLE_FIT_PACKAGE
import com.googlefitmute.service.FitWorkoutCoordinator

class DebugWorkoutBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_DEBUG_WORKOUT_EVENT) {
            return
        }
        when (intent.getStringExtra(EXTRA_ACTION)) {
            "start" -> {
                val sessionKey = intent.getStringExtra(EXTRA_KEY) ?: "debug-session"
                val notification = FitNotificationSnapshot(
                    packageName = GOOGLE_FIT_PACKAGE,
                    key = sessionKey,
                    isOngoing = true,
                    title = intent.getStringExtra(EXTRA_TITLE) ?: "Paced walking",
                    text = intent.getStringExtra(EXTRA_TEXT) ?: "00:01 • 100 steps/min",
                    channelId = "workout_channel",
                )
                FitWorkoutCoordinator.onNotificationsUpdated(context, listOf(notification))
            }

            "stop" -> {
                FitWorkoutCoordinator.onNotificationsUpdated(context, emptyList())
            }
        }
    }

    private companion object {
        const val ACTION_DEBUG_WORKOUT_EVENT = "com.googlefitmute.DEBUG_WORKOUT_EVENT"
        const val EXTRA_ACTION = "action"
        const val EXTRA_KEY = "key"
        const val EXTRA_TITLE = "title"
        const val EXTRA_TEXT = "text"
    }
}
