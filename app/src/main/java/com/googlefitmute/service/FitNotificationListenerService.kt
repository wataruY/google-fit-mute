package com.googlefitmute.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.googlefitmute.domain.FitNotificationSnapshot

class FitNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        dispatchActiveNotifications()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        dispatchActiveNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        dispatchActiveNotifications()
    }

    private fun dispatchActiveNotifications() {
        val snapshots = runCatching { activeNotifications }
            .getOrNull()
            .orEmpty()
            .map { sbn ->
                val extras = sbn.notification.extras
                FitNotificationSnapshot(
                    packageName = sbn.packageName.orEmpty(),
                    key = sbn.key.orEmpty(),
                    isOngoing = sbn.isOngoing,
                    title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
                    text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
                    channelId = sbn.notification.channelId,
                )
            }
        FitWorkoutCoordinator.onNotificationsUpdated(this, snapshots)
    }
}
