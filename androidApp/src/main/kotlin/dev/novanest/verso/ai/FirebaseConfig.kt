package dev.novanest.verso.ai

import android.content.Context
import com.google.firebase.FirebaseApp
import dev.novanest.verso.BuildConfig

object FirebaseConfig {
    fun isPresent(context: Context): Boolean {
        if (!BuildConfig.HAS_FIREBASE) return false
        return try {
            if (FirebaseApp.getApps(context).isNotEmpty()) return true
            FirebaseApp.initializeApp(context) != null
        } catch (_: Exception) {
            false
        }
    }
}
