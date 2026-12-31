package com.googlefitmute.domain

class WorkoutMuteStateMachine {
    var state: WorkoutSessionState = WorkoutSessionState.Idle
        private set

    var totalMuteCount: Int = 0
        private set

    fun onNotificationsUpdated(
        notifications: List<FitNotificationSnapshot>,
        nowMs: Long,
    ): AudioControlCommand {
        val activeNotification = notifications.firstOrNull(FitWorkoutDetector::isActiveWorkoutNotification)
        return when (val current = state) {
            is WorkoutSessionState.Idle -> {
                if (activeNotification != null) {
                    totalMuteCount += 1
                    state = WorkoutSessionState.ActiveMuted(
                        startedAtMs = nowMs,
                        sessionCount = totalMuteCount,
                        triggerSource = TriggerSource.NOTIFICATION,
                        seenOngoingNotification = true,
                    )
                    AudioControlCommand.MuteMedia(
                        reason = "workout notification started: ${activeNotification.title ?: activeNotification.key}",
                    )
                } else {
                    AudioControlCommand.None
                }
            }

            is WorkoutSessionState.ActiveMuted -> {
                if (activeNotification != null) {
                    if (!current.seenOngoingNotification) {
                        state = current.copy(seenOngoingNotification = true)
                    }
                    AudioControlCommand.None
                } else if (current.seenOngoingNotification) {
                    state = WorkoutSessionState.Idle
                    AudioControlCommand.RestoreMedia(
                        reason = "workout notification removed",
                    )
                } else {
                    AudioControlCommand.None
                }
            }
        }
    }

    fun syncRestoredMutedState(isMutedByApp: Boolean, nowMs: Long) {
        if (isMutedByApp && state is WorkoutSessionState.Idle) {
            state = WorkoutSessionState.ActiveMuted(
                startedAtMs = nowMs,
                sessionCount = totalMuteCount,
                triggerSource = TriggerSource.ACCESSIBILITY,
                seenOngoingNotification = false,
            )
        }
    }

    fun onScreenObserved(
        snapshot: FitScreenSnapshot,
        nowMs: Long,
    ): AudioControlCommand {
        val screenKind = FitWorkoutDetector.classifyScreen(snapshot)
        return when (val current = state) {
            is WorkoutSessionState.Idle -> {
                if (screenKind == FitScreenKind.ACTIVE_WORKOUT) {
                    totalMuteCount += 1
                    state = WorkoutSessionState.ActiveMuted(
                        startedAtMs = nowMs,
                        sessionCount = totalMuteCount,
                        triggerSource = TriggerSource.ACCESSIBILITY,
                        seenOngoingNotification = false,
                    )
                    AudioControlCommand.MuteMedia(
                        reason = "active workout screen detected",
                    )
                } else {
                    AudioControlCommand.None
                }
            }

            is WorkoutSessionState.ActiveMuted -> {
                if (current.seenOngoingNotification) {
                    AudioControlCommand.None
                } else if (screenKind == FitScreenKind.NON_WORKOUT) {
                    state = WorkoutSessionState.Idle
                    AudioControlCommand.RestoreMedia(
                        reason = "workout ended screen detected",
                    )
                } else {
                    AudioControlCommand.None
                }
            }
        }
    }

    fun onAutoMuteDisabled(): AudioControlCommand {
        return when (state) {
            is WorkoutSessionState.ActiveMuted -> {
                state = WorkoutSessionState.Idle
                AudioControlCommand.RestoreMedia(reason = "auto-mute disabled")
            }

            is WorkoutSessionState.Idle -> AudioControlCommand.None
        }
    }
}
