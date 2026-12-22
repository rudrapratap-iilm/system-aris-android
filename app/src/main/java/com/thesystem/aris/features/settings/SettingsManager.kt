package com.thesystem.aris.features.settings

import android.content.Context
import com.thesystem.aris.storage.MemoryManager

/**
 * Stores A.R.I.S. app preferences locally.
 */
object SettingsManager {

    private const val VOICE_KEY = "setting_voice_enabled"
    private const val SOUND_KEY = "setting_sound_enabled"
    private const val ANIMATION_KEY = "setting_animation_enabled"
    private const val HANDS_FREE_KEY = "setting_hands_free_enabled"

    fun isVoiceEnabled(context: Context): Boolean =
        MemoryManager.getBoolean(context, VOICE_KEY, true)

    fun setVoiceEnabled(context: Context, enabled: Boolean) {
        MemoryManager.saveBoolean(context, VOICE_KEY, enabled)
    }

    fun isSoundEnabled(context: Context): Boolean =
        MemoryManager.getBoolean(context, SOUND_KEY, true)

    fun setSoundEnabled(context: Context, enabled: Boolean) {
        MemoryManager.saveBoolean(context, SOUND_KEY, enabled)
    }

    fun isAnimationEnabled(context: Context): Boolean =
        MemoryManager.getBoolean(context, ANIMATION_KEY, true)

    fun setAnimationEnabled(context: Context, enabled: Boolean) {
        MemoryManager.saveBoolean(context, ANIMATION_KEY, enabled)
    }

    /**
     * This is only a saved preference.
     * Actual listening must still be started visibly by the user.
     */
    fun isHandsFreeEnabled(context: Context): Boolean =
        MemoryManager.getBoolean(context, HANDS_FREE_KEY, false)

    fun setHandsFreeEnabled(context: Context, enabled: Boolean) {
        MemoryManager.saveBoolean(context, HANDS_FREE_KEY, enabled)
    }

    fun reset(context: Context) {
        setVoiceEnabled(context, true)
        setSoundEnabled(context, true)
        setAnimationEnabled(context, true)
        setHandsFreeEnabled(context, false)
    }
}