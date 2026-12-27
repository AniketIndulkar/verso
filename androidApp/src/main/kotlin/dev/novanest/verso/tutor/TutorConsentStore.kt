package dev.novanest.verso.tutor

import android.content.Context

object TutorConsentStore {
    private const val PREFS = "verso_tutor"
    private const val KEY_REMEMBERED = "call_consent_remembered"

    fun isRemembered(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_REMEMBERED, false)

    fun remember(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_REMEMBERED, true)
            .apply()
    }
}
