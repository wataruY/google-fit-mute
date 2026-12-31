package com.googlefitmute.domain

const val GOOGLE_FIT_PACKAGE = "com.google.android.apps.fitness"

data class FitNotificationSnapshot(
    val packageName: String,
    val key: String,
    val isOngoing: Boolean,
    val title: String?,
    val text: String?,
    val channelId: String?,
)

data class FitScreenSnapshot(
    val packageName: String,
    val nodeTexts: List<String>,
    val viewIds: List<String>,
)

enum class TriggerSource {
    NOTIFICATION,
    ACCESSIBILITY,
}

enum class FitScreenKind {
    ACTIVE_WORKOUT,
    NON_WORKOUT,
    UNKNOWN,
}

sealed interface WorkoutSessionState {
    data object Idle : WorkoutSessionState

    data class ActiveMuted(
        val startedAtMs: Long,
        val sessionCount: Int,
        val triggerSource: TriggerSource,
        val seenOngoingNotification: Boolean,
    ) : WorkoutSessionState
}

sealed interface AudioControlCommand {
    data object None : AudioControlCommand

    data class MuteMedia(val reason: String) : AudioControlCommand

    data class RestoreMedia(val reason: String) : AudioControlCommand
}
