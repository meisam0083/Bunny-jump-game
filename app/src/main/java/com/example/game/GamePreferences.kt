package com.example.game

import android.content.Context

class GamePreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var bestScore: Int
        get() = prefs.getInt(KEY_BEST_SCORE, 0)
        set(value) {
            if (value > bestScore) {
                prefs.edit().putInt(KEY_BEST_SCORE, value).apply()
            }
        }

    var isMuted: Boolean
        get() = prefs.getBoolean(KEY_MUTED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_MUTED, value).apply()
        }

    companion object {
        private const val PREFS_NAME = "bunny_jump_prefs"
        private const val KEY_BEST_SCORE = "best_score"
        private const val KEY_MUTED = "sound_muted"
    }
}
