package com.googlefitmute.service

import android.content.Context
import android.os.SystemClock
import com.googlefitmute.audio.MediaVolumeController
import com.googlefitmute.audio.MuteStatusRepository
import com.googlefitmute.domain.AudioControlCommand
import com.googlefitmute.domain.FitNotificationSnapshot
import com.googlefitmute.domain.FitScreenSnapshot
import com.googlefitmute.domain.WorkoutMuteStateMachine

object FitWorkoutCoordinator {
    private val stateMachine = WorkoutMuteStateMachine()

    @Synchronized
    fun onNotificationsUpdated(
        context: Context,
        notifications: List<FitNotificationSnapshot>,
        nowMs: Long = SystemClock.elapsedRealtime(),
    ) {
        val repo = MuteStatusRepository(context)
        if (!repo.enabled) {
            return
        }
        stateMachine.syncRestoredMutedState(repo.isMutedByApp, nowMs)
        val command = stateMachine.onNotificationsUpdated(notifications, nowMs)
        execute(context, repo, command)
    }

    @Synchronized
    fun onScreenObserved(
        context: Context,
        snapshot: FitScreenSnapshot,
        nowMs: Long = SystemClock.elapsedRealtime(),
    ) {
        val repo = MuteStatusRepository(context)
        if (!repo.enabled) {
            return
        }
        stateMachine.syncRestoredMutedState(repo.isMutedByApp, nowMs)
        val command = stateMachine.onScreenObserved(snapshot, nowMs)
        execute(context, repo, command)
    }

    @Synchronized
    fun setEnabled(context: Context, enabled: Boolean) {
        val repo = MuteStatusRepository(context)
        repo.enabled = enabled
        if (!enabled) {
            val command = stateMachine.onAutoMuteDisabled()
            execute(context, repo, command)
        } else {
            repo.lastEvent = "有効にしました"
        }
    }

    @Synchronized
    fun restoreNow(context: Context) {
        val repo = MuteStatusRepository(context)
        stateMachine.onAutoMuteDisabled()
        MediaVolumeController(context, repo).restore("手動復元")
    }

    private fun execute(
        context: Context,
        repo: MuteStatusRepository,
        command: AudioControlCommand,
    ) {
        val controller = MediaVolumeController(context, repo)
        when (command) {
            is AudioControlCommand.None -> Unit
            is AudioControlCommand.MuteMedia -> controller.mute(command.reason)
            is AudioControlCommand.RestoreMedia -> controller.restore(command.reason)
        }
    }
}
