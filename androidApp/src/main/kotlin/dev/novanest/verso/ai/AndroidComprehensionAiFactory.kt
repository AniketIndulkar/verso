package dev.novanest.verso.ai

import android.content.Context
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import dev.novanest.verso.ai.ComprehensionAi

object AndroidComprehensionAiFactory {
    fun create(context: Context): ComprehensionAi {
        val appContext = context.applicationContext
        return if (FirebaseConfig.isPresent(appContext)) {
            runCatching {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance(),
                )
            }
            FirebaseHybridAi()
        } else {
            MlKitPromptAi()
        }
    }
}
