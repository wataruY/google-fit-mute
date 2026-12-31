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

    private val navBarGroups = listOf(
        listOf("home", "ホーム"),
        listOf("journal", "ジャーナル"),
        listOf("browse", "参照"),
        listOf("profile", "プロフィール"),
    )

    private val postOrPreWorkoutTerms = listOf(
        "workout saved",
        "ワークアウトを保存",
        "アクティビティを保存",
        "開始",
        "ワークアウトを開始",
        "start workout",
        "削除",
        "共有",
        "完了",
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

    fun classifyScreen(snapshot: FitScreenSnapshot): FitScreenKind {
        if (snapshot.packageName != GOOGLE_FIT_PACKAGE) {
            return FitScreenKind.UNKNOWN
        }
        val joinedText = snapshot.nodeTexts.joinToString(separator = " ").lowercase()
        val hasActiveControl = activeControlTerms.any { joinedText.contains(it) }
        val hasTimer = timerPattern.containsMatchIn(joinedText)
        val hasWorkoutContext = workoutContextTerms.any { joinedText.contains(it) }
        val navBarMatches = navBarGroups.count { group -> group.any { joinedText.contains(it) } }
        val hasNavBar = navBarMatches >= 2
        val hasPostOrPreWorkoutMarker = postOrPreWorkoutTerms.any { joinedText.contains(it) }

        return when {
            hasNavBar && !hasActiveControl -> FitScreenKind.NON_WORKOUT
            hasActiveControl && (hasTimer || hasWorkoutContext) -> FitScreenKind.ACTIVE_WORKOUT
            !hasActiveControl && hasPostOrPreWorkoutMarker -> FitScreenKind.NON_WORKOUT
            else -> FitScreenKind.UNKNOWN
        }
    }
}
