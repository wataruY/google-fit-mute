package com.googlefitmute.domain

object FitWorkoutDetector {
    private val timerPattern = Regex("""\b\d{1,2}:\d{2}(:\d{2})?\b""")

    private val excludedNotificationTerms = listOf(
        "syncing",
        "sync complete",
        "backup",
        "同期中",
        "同期完了",
        "バックアップ",
    )

    private val activeControlTerms = listOf(
        "pause",
        "resume",
        "stop",
        "一時停止",
        "再開",
        "停止",
        "終了",
    )

    private val workoutContextTerms = listOf(
        "paced walking",
        "一定ペース",
        "ペースウォーキング",
        "walking",
        "ウォーキング",
        "running",
        "ランニング",
        "steps/min",
        "歩/分",
        "bpm",
    )

    private val homeOrSummaryTerms = listOf(
        "home",
        "ホーム",
        "journal",
        "ジャーナル",
        "browse",
        "参照",
        "profile",
        "プロフィール",
        "workout saved",
        "ワークアウトを保存しました",
        "アクティビティを保存",
    )

    fun isActiveWorkoutNotification(notification: FitNotificationSnapshot): Boolean {
        if (notification.packageName != GOOGLE_FIT_PACKAGE || !notification.isOngoing) {
            return false
        }
        val combined = buildString {
            notification.title?.let { append(it).append(' ') }
            notification.text?.let { append(it).append(' ') }
            notification.channelId?.let { append(it) }
        }.lowercase()

        if (excludedNotificationTerms.any { combined.contains(it) }) {
            return false
        }
        return true
    }

    fun isActiveWorkoutScreen(snapshot: FitScreenSnapshot): Boolean {
        if (snapshot.packageName != GOOGLE_FIT_PACKAGE) {
            return false
        }
        val joinedText = snapshot.nodeTexts.joinToString(separator = " ").lowercase()
        val hasTimer = timerPattern.containsMatchIn(joinedText)
        val hasControl = activeControlTerms.any { joinedText.contains(it) }
        val hasWorkoutContext = workoutContextTerms.any { joinedText.contains(it) }
        return hasTimer && (hasControl || hasWorkoutContext)
    }

    fun isWorkoutEndedScreen(snapshot: FitScreenSnapshot): Boolean {
        if (snapshot.packageName != GOOGLE_FIT_PACKAGE) {
            return false
        }
        val joinedText = snapshot.nodeTexts.joinToString(separator = " ").lowercase()
        val hasControl = activeControlTerms.any { joinedText.contains(it) }
        val hasHomeOrSummary = homeOrSummaryTerms.any { joinedText.contains(it) }
        return !hasControl && hasHomeOrSummary
    }
}
