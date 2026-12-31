package com.googlefitmute.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutMuteStateMachineTest {

    private fun fitWorkoutNotification(
        key: String = "fit-workout-1",
        title: String? = "Paced walking",
        text: String? = "00:12 • 100 steps/min",
        isOngoing: Boolean = true,
        packageName: String = GOOGLE_FIT_PACKAGE,
        channelId: String? = "workout_channel",
    ) = FitNotificationSnapshot(
        packageName = packageName,
        key = key,
        isOngoing = isOngoing,
        title = title,
        text = text,
        channelId = channelId,
    )

    @Test
    fun ongoingFitWorkoutNotificationMutesOnce() {
        val sm = WorkoutMuteStateMachine()

        val first = sm.onNotificationsUpdated(listOf(fitWorkoutNotification()), nowMs = 1_000L)
        assertTrue(first is AudioControlCommand.MuteMedia)
        assertEquals(1, sm.totalMuteCount)
        assertTrue(sm.state is WorkoutSessionState.ActiveMuted)

        val tick = sm.onNotificationsUpdated(
            listOf(fitWorkoutNotification(text = "00:13 • 102 steps/min")),
            nowMs = 2_000L,
        )
        assertEquals(AudioControlCommand.None, tick)
        assertEquals(1, sm.totalMuteCount)
    }

    @Test
    fun nonFitOngoingNotificationIsIgnored() {
        val sm = WorkoutMuteStateMachine()
        val other = fitWorkoutNotification(packageName = "com.spotify.music", title = "Music")

        val cmd = sm.onNotificationsUpdated(listOf(other), nowMs = 1_000L)
        assertEquals(AudioControlCommand.None, cmd)
        assertEquals(WorkoutSessionState.Idle, sm.state)
        assertEquals(0, sm.totalMuteCount)
    }

    @Test
    fun syncNotificationFromFitIsIgnored() {
        val sm = WorkoutMuteStateMachine()
        val sync = fitWorkoutNotification(title = "Syncing data", text = "Please wait")

        val cmd = sm.onNotificationsUpdated(listOf(sync), nowMs = 1_000L)
        assertEquals(AudioControlCommand.None, cmd)
        assertEquals(WorkoutSessionState.Idle, sm.state)
    }

    @Test
    fun notificationRemovalRestoresAndSecondSessionMutesAgain() {
        val sm = WorkoutMuteStateMachine()

        val start1 = sm.onNotificationsUpdated(listOf(fitWorkoutNotification()), nowMs = 1_000L)
        assertTrue(start1 is AudioControlCommand.MuteMedia)
        assertEquals(1, sm.totalMuteCount)

        val stop1 = sm.onNotificationsUpdated(emptyList(), nowMs = 60_000L)
        assertTrue(stop1 is AudioControlCommand.RestoreMedia)
        assertEquals(WorkoutSessionState.Idle, sm.state)

        val start2 = sm.onNotificationsUpdated(listOf(fitWorkoutNotification(key = "fit-workout-2")), nowMs = 120_000L)
        assertTrue(start2 is AudioControlCommand.MuteMedia)
        assertEquals(2, sm.totalMuteCount)

        val stop2 = sm.onNotificationsUpdated(emptyList(), nowMs = 180_000L)
        assertTrue(stop2 is AudioControlCommand.RestoreMedia)
        assertEquals(WorkoutSessionState.Idle, sm.state)
    }

    @Test
    fun accessibilityScreenStartWorksInJapaneseAndEnglish() {
        val smJa = WorkoutMuteStateMachine()
        val jaScreen = FitScreenSnapshot(
            packageName = GOOGLE_FIT_PACKAGE,
            nodeTexts = listOf("一定ペースのウォーキング", "01:23", "一時停止", "停止"),
            viewIds = emptyList(),
        )
        assertTrue(smJa.onScreenObserved(jaScreen, nowMs = 1_000L) is AudioControlCommand.MuteMedia)

        val smEn = WorkoutMuteStateMachine()
        val enScreen = FitScreenSnapshot(
            packageName = GOOGLE_FIT_PACKAGE,
            nodeTexts = listOf("Paced walking", "00:45", "Pause", "Stop"),
            viewIds = emptyList(),
        )
        assertTrue(smEn.onScreenObserved(enScreen, nowMs = 1_000L) is AudioControlCommand.MuteMedia)

        val homeScreen = FitScreenSnapshot(
            packageName = GOOGLE_FIT_PACKAGE,
            nodeTexts = listOf("Home", "Journal", "Browse", "Profile"),
            viewIds = emptyList(),
        )
        assertTrue(smEn.onScreenObserved(homeScreen, nowMs = 20_000L) is AudioControlCommand.RestoreMedia)
    }

    @Test
    fun switchingAppsDuringOngoingNotificationKeepsMuted() {
        val sm = WorkoutMuteStateMachine()
        sm.onNotificationsUpdated(listOf(fitWorkoutNotification()), nowMs = 1_000L)

        val homeScreen = FitScreenSnapshot(
            packageName = GOOGLE_FIT_PACKAGE,
            nodeTexts = listOf("Home", "Journal", "Browse", "Profile"),
            viewIds = emptyList(),
        )
        assertEquals(AudioControlCommand.None, sm.onScreenObserved(homeScreen, nowMs = 5_000L))
        assertTrue(sm.state is WorkoutSessionState.ActiveMuted)

        val stop = sm.onNotificationsUpdated(emptyList(), nowMs = 10_000L)
        assertTrue(stop is AudioControlCommand.RestoreMedia)
    }

    @Test
    fun disablingAutoMuteMidWorkoutRestoresImmediately() {
        val sm = WorkoutMuteStateMachine()
        sm.onNotificationsUpdated(listOf(fitWorkoutNotification()), nowMs = 1_000L)

        val cmd = sm.onAutoMuteDisabled()
        assertTrue(cmd is AudioControlCommand.RestoreMedia)
        assertEquals(WorkoutSessionState.Idle, sm.state)

        assertEquals(AudioControlCommand.None, sm.onAutoMuteDisabled())
    }
}
