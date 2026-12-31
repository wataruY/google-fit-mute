package com.googlefitmute.ui

import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import com.googlefitmute.R
import com.googlefitmute.audio.MuteStatusRepository
import com.googlefitmute.service.FitAccessibilityService
import com.googlefitmute.service.FitWorkoutCoordinator

class MainActivity : AppCompatActivity() {

    private lateinit var repository: MuteStatusRepository
    private lateinit var switchAutoMute: Switch
    private lateinit var textNotificationStatus: TextView
    private lateinit var textAccessibilityStatus: TextView
    private lateinit var textRuntimeStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        repository = MuteStatusRepository(this)
        switchAutoMute = findViewById(R.id.switch_auto_mute)
        textNotificationStatus = findViewById(R.id.text_notification_status)
        textAccessibilityStatus = findViewById(R.id.text_accessibility_status)
        textRuntimeStatus = findViewById(R.id.text_runtime_status)

        switchAutoMute.isChecked = repository.enabled
        switchAutoMute.setOnCheckedChangeListener { _, isChecked ->
            FitWorkoutCoordinator.setEnabled(this, isChecked)
            refreshStatus()
        }

        findViewById<Button>(R.id.btn_notification_settings).setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        findViewById<Button>(R.id.btn_accessibility_settings).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        findViewById<Button>(R.id.btn_refresh).setOnClickListener {
            refreshStatus()
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        val notificationEnabled = NotificationManagerCompat
            .getEnabledListenerPackages(this)
            .contains(packageName)
        val accessibilityEnabled = isAccessibilityServiceEnabled()

        switchAutoMute.isChecked = repository.enabled
        textNotificationStatus.text = "Notification Access: ${if (notificationEnabled) "ENABLED" else "DISABLED"}"
        textAccessibilityStatus.text = "Accessibility Service: ${if (accessibilityEnabled) "ENABLED" else "DISABLED"}"
        textRuntimeStatus.text = buildString {
            appendLine("State: ${if (repository.isMutedByApp) "MUTED (workout active)" else "IDLE"}")
            appendLine("Mute count: ${repository.muteCount}")
            appendLine("Saved volume: ${repository.savedVolume}")
            appendLine("Last event: ${repository.lastEvent}")
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        val expected = ComponentName(this, FitAccessibilityService::class.java).flattenToString()
        val expectedShort = ComponentName(this, FitAccessibilityService::class.java).flattenToShortString()
        return enabledServices.split(':').any { it == expected || it == expectedShort }
    }
}
