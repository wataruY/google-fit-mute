package com.googlefitmute.ui

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.googlefitmute.R
import com.googlefitmute.audio.MuteStatusRepository
import com.googlefitmute.service.FitAccessibilityService
import com.googlefitmute.service.FitWorkoutCoordinator

class MainActivity : AppCompatActivity() {

    private lateinit var repository: MuteStatusRepository
    private lateinit var bannerStatus: LinearLayout
    private lateinit var textHeroTitle: TextView
    private lateinit var textHeroSubtitle: TextView
    private lateinit var switchAutoMute: SwitchCompat
    private lateinit var badgeAccessibility: TextView
    private lateinit var badgeNotification: TextView
    private lateinit var textRuntimeStatus: TextView
    private lateinit var btnRestoreNow: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        setSupportActionBar(findViewById(R.id.toolbar))
        supportActionBar?.title = getString(R.string.app_name)

        repository = MuteStatusRepository(this)
        bannerStatus = findViewById(R.id.banner_status)
        textHeroTitle = findViewById(R.id.text_hero_title)
        textHeroSubtitle = findViewById(R.id.text_hero_subtitle)
        switchAutoMute = findViewById(R.id.switch_auto_mute)
        badgeAccessibility = findViewById(R.id.badge_accessibility)
        badgeNotification = findViewById(R.id.badge_notification)
        textRuntimeStatus = findViewById(R.id.text_runtime_status)
        btnRestoreNow = findViewById(R.id.btn_restore_now)

        switchAutoMute.isChecked = repository.enabled
        switchAutoMute.setOnCheckedChangeListener { _, isChecked ->
            FitWorkoutCoordinator.setEnabled(this, isChecked)
            refreshStatus()
        }

        findViewById<Button>(R.id.btn_app_info).setOnClickListener {
            openAppInfoSettings()
        }
        findViewById<Button>(R.id.btn_accessibility_settings).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        findViewById<Button>(R.id.btn_notification_settings).setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        btnRestoreNow.setOnClickListener {
            FitWorkoutCoordinator.restoreNow(this)
            refreshStatus()
        }
        findViewById<Button>(R.id.btn_open_help).setOnClickListener {
            startActivity(Intent(this, HelpActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        val enabled = repository.enabled
        val accessibilityEnabled = isAccessibilityServiceEnabled()
        val notificationEnabled = NotificationManagerCompat
            .getEnabledListenerPackages(this)
            .contains(packageName)

        switchAutoMute.isChecked = enabled

        val isReady = accessibilityEnabled || notificationEnabled
        when {
            !enabled -> {
                applyBanner(
                    R.drawable.bg_banner_neutral,
                    R.color.status_neutral_text,
                    R.string.hero_paused_title,
                    R.string.hero_paused_subtitle,
                )
            }

            isReady -> {
                applyBanner(
                    R.drawable.bg_banner_ok,
                    R.color.status_ok_text,
                    R.string.hero_ready_title,
                    R.string.hero_ready_subtitle,
                )
            }

            else -> {
                applyBanner(
                    R.drawable.bg_banner_warn,
                    R.color.status_warn_text,
                    R.string.hero_setup_title,
                    R.string.hero_setup_subtitle,
                )
            }
        }

        applyBadge(
            badge = badgeAccessibility,
            isEnabled = accessibilityEnabled,
            disabledBg = R.drawable.bg_badge_warn,
            disabledTextColor = R.color.status_warn_text,
            disabledLabel = R.string.badge_disabled,
        )
        applyBadge(
            badge = badgeNotification,
            isEnabled = notificationEnabled,
            disabledBg = R.drawable.bg_badge_neutral,
            disabledTextColor = R.color.status_neutral_text,
            disabledLabel = R.string.badge_optional,
        )

        val muted = repository.isMutedByApp
        val stateLabel = getString(
            if (muted) R.string.status_state_muted else R.string.status_state_idle,
        )
        val savedVolLabel = if (repository.savedVolume >= 0) {
            repository.savedVolume.toString()
        } else {
            getString(R.string.status_saved_volume_none)
        }
        textRuntimeStatus.text = getString(
            R.string.status_format,
            stateLabel,
            repository.muteCount,
            savedVolLabel,
            repository.lastEvent,
        )
        btnRestoreNow.visibility = if (muted) View.VISIBLE else View.GONE
    }

    private fun applyBanner(
        bgRes: Int,
        textColorRes: Int,
        titleRes: Int,
        subtitleRes: Int,
    ) {
        bannerStatus.setBackgroundResource(bgRes)
        val color = ContextCompat.getColor(this, textColorRes)
        textHeroTitle.setTextColor(color)
        textHeroSubtitle.setTextColor(color)
        textHeroTitle.setText(titleRes)
        textHeroSubtitle.setText(subtitleRes)
    }

    private fun applyBadge(
        badge: TextView,
        isEnabled: Boolean,
        disabledBg: Int,
        disabledTextColor: Int,
        disabledLabel: Int,
    ) {
        if (isEnabled) {
            badge.setBackgroundResource(R.drawable.bg_badge_ok)
            badge.setTextColor(ContextCompat.getColor(this, R.color.status_ok_text))
            badge.setText(R.string.badge_enabled)
        } else {
            badge.setBackgroundResource(disabledBg)
            badge.setTextColor(ContextCompat.getColor(this, disabledTextColor))
            badge.setText(disabledLabel)
        }
    }

    private fun openAppInfoSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        startActivity(intent)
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
