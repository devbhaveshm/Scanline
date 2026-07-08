package com.scanline.app.onboarding

import android.content.Context

/** Tiny SharedPreferences flag so the first-run tour shows once (and can be replayed). */
object OnboardingPrefs {
    private const val PREFS = "scanline_prefs"
    private const val KEY_SEEN = "onboarding_seen"

    fun isSeen(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_SEEN, false)

    fun setSeen(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SEEN, true)
            .apply()
    }
}
