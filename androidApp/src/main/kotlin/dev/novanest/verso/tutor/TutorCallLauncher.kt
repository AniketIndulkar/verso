package dev.novanest.verso.tutor

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import dev.novanest.verso.VersoApp
import dev.novanest.verso.ai.TutorCallJson
import dev.novanest.verso.ai.TutorContext
import dev.novanest.verso.ai.TutorDailyCap
import dev.novanest.verso.domain.TutorMode

object TutorCallLauncher {
    suspend fun start(activity: Activity, context: TutorContext, mode: TutorMode): Boolean {
        if (!VersoApp.instance.firebaseConfigured) {
            Toast.makeText(
                activity,
                "Local-only: tutor needs your own Firebase project",
                Toast.LENGTH_SHORT,
            ).show()
            return false
        }
        val used = TutorDailyUsageStore.usedSeconds(activity)
        if (!TutorDailyCap.canStart(used)) {
            Toast.makeText(activity, "Daily tutor time is used up", Toast.LENGTH_SHORT).show()
            return false
        }
        val payload = TutorCallJson.encode(context, mode)
        activity.startActivity(
            Intent(activity, TutorCallActivity::class.java)
                .putExtra(TutorCallActivity.EXTRA_PAYLOAD, payload),
        )
        return true
    }
}
