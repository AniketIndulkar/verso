package dev.novanest.verso.ai

object TutorDailyCap {
    fun remainingSeconds(
        usedSeconds: Int,
        dailyCapSeconds: Int = TutorCallLimits.DAILY_CAP_SECONDS,
    ): Int = (dailyCapSeconds - usedSeconds.coerceAtLeast(0)).coerceAtLeast(0)

    fun canStart(
        usedSeconds: Int,
        dailyCapSeconds: Int = TutorCallLimits.DAILY_CAP_SECONDS,
    ): Boolean = remainingSeconds(usedSeconds, dailyCapSeconds) > 0

    fun callCapSeconds(
        usedSeconds: Int,
        requestedCapSeconds: Int = TutorCallLimits.DEFAULT_CAP_SECONDS,
        dailyCapSeconds: Int = TutorCallLimits.DAILY_CAP_SECONDS,
    ): Int {
        val remaining = remainingSeconds(usedSeconds, dailyCapSeconds)
        val requested = requestedCapSeconds.coerceIn(1, TutorCallLimits.HARD_MAX_CAP_SECONDS)
        return minOf(requested, remaining)
    }

    fun addUsed(usedSeconds: Int, elapsedSeconds: Int): Int =
        (usedSeconds.coerceAtLeast(0) + elapsedSeconds.coerceAtLeast(0))
}

class SilenceWatch(
    private val timeoutMs: Long = TutorCallLimits.SILENCE_AUTO_END_SECONDS * 1_000L,
) {
    private var lastActivityAtMs: Long = 0L

    fun markActivity(nowMs: Long) {
        lastActivityAtMs = nowMs
    }

    fun expired(nowMs: Long): Boolean {
        if (lastActivityAtMs <= 0L) return false
        return nowMs - lastActivityAtMs >= timeoutMs
    }
}
