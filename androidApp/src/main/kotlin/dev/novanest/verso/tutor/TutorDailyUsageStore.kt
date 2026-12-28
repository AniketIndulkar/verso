package dev.novanest.verso.tutor

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import dev.novanest.verso.VersoApp
import dev.novanest.verso.ai.TutorCallLimits
import dev.novanest.verso.ai.TutorDailyCap
import dev.novanest.verso.sync.awaitResult
import java.util.Calendar
import java.util.Locale

object TutorDailyUsageStore {
    private const val PREFS = "verso_tutor_usage"

    fun todayKey(nowMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMs
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun usedLocal(context: Context, date: String = todayKey()): Int =
        prefs(context).getInt(date, 0).coerceAtLeast(0)

    suspend fun usedSeconds(context: Context): Int {
        val date = todayKey()
        val local = usedLocal(context, date)
        val remote = runCatching { readRemote(date) }.getOrDefault(0)
        val used = maxOf(local, remote)
        if (used > local) writeLocal(context, date, used)
        return used
    }

    suspend fun recordElapsed(context: Context, elapsedSeconds: Int) {
        if (elapsedSeconds <= 0) return
        val date = todayKey()
        val next = TutorDailyCap.addUsed(usedLocal(context, date), elapsedSeconds)
        writeLocal(context, date, next)
        runCatching { recordRemote(date, elapsedSeconds) }
    }

    private suspend fun readRemote(date: String): Int {
        if (!VersoApp.instance.firebaseConfigured) return 0
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return 0
        val snap = FirebaseFirestore.getInstance()
            .collection("users").document(uid)
            .collection("usage").document(date)
            .get()
            .awaitResult()
        return (snap.getLong("tutorSeconds") ?: 0L).toInt().coerceAtLeast(0)
    }

    private suspend fun recordRemote(date: String, elapsedSeconds: Int) {
        if (!VersoApp.instance.firebaseConfigured) return
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        if (uid.isBlank()) return
        val add = elapsedSeconds.coerceIn(1, TutorCallLimits.HARD_MAX_CAP_SECONDS)
        FirebaseFunctions.getInstance("us-central1")
            .getHttpsCallable("recordTutorUsage")
            .call(mapOf("date" to date, "addSeconds" to add))
            .awaitResult()
    }

    private fun writeLocal(context: Context, date: String, used: Int) {
        prefs(context).edit().putInt(date, used.coerceAtLeast(0)).apply()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
