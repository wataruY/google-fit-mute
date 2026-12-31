package com.googlefitmute.audio

import android.content.Context
import android.content.SharedPreferences

class MuteStatusRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, true)
        set(value) {
            prefs.edit().putBoolean(KEY_ENABLED, value).apply()
        }

    var isMutedByApp: Boolean
        get() = prefs.getBoolean(KEY_MUTED_BY_APP, false)
        set(value) {
            prefs.edit().putBoolean(KEY_MUTED_BY_APP, value).apply()
        }

    var savedVolume: Int
        get() = prefs.getInt(KEY_SAVED_VOLUME, -1)
        set(value) {
            prefs.edit().putInt(KEY_SAVED_VOLUME, value).apply()
        }

    var muteCount: Int
        get() = prefs.getInt(KEY_MUTE_COUNT, 0)
        set(value) {
            prefs.edit().putInt(KEY_MUTE_COUNT, value).apply()
        }

    var lastEvent: String
        get() = prefs.getString(KEY_LAST_EVENT, "Ready") ?: "Ready"
        set(value) {
            prefs.edit().putString(KEY_LAST_EVENT, value).apply()
        }

    private companion object {
        const val PREFS_NAME = "fit_mute_prefs"
        const val KEY_ENABLED = "enabled"
        const val KEY_MUTED_BY_APP = "is_muted_by_app"
        const val KEY_SAVED_VOLUME = "saved_volume"
        const val KEY_MUTE_COUNT = "mute_count"
        const val KEY_LAST_EVENT = "last_event"
    }
}
