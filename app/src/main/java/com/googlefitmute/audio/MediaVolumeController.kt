package com.googlefitmute.audio

import android.content.Context
import android.media.AudioManager
import android.util.Log

class MediaVolumeController(
    context: Context,
    private val repository: MuteStatusRepository,
) {
    private val audioManager: AudioManager =
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun mute(reason: String) {
        if (repository.isMutedByApp) {
            Log.i(TAG, "mute skipped (already muted by app) reason=$reason")
            return
        }
        val currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        repository.savedVolume = currentVolume
        repository.isMutedByApp = true
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
        val newCount = repository.muteCount + 1
        repository.muteCount = newCount
        repository.lastEvent = "Muted ($currentVolume -> 0): $reason"
        Log.i(TAG, "MUTED STREAM_MUSIC $currentVolume -> 0 muteCount=$newCount reason=$reason")
    }

    fun restore(reason: String) {
        if (!repository.isMutedByApp) {
            Log.i(TAG, "restore skipped (not muted by app) reason=$reason")
            return
        }
        val saved = repository.savedVolume
        if (saved >= 0) {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, saved, 0)
        }
        repository.isMutedByApp = false
        repository.lastEvent = "Restored (0 -> $saved): $reason"
        Log.i(TAG, "RESTORED STREAM_MUSIC 0 -> $saved reason=$reason")
    }

    companion object {
        const val TAG = "FitMuteService"
    }
}
