package com.deniscerri.ytdl.util

/**
 * w50: pure logic behind the stall watchdog that kills silent yt-dlp runs (issue #1441),
 * extracted so the timing rules can be unit tested without a device (see DownloadStallUtilTest).
 */
object DownloadStallUtil {

    /** Used when the preference holds a value that isn't a number */
    const val DEFAULT_STALL_MINUTES = 15

    /** How often the watchdog looks at the last output timestamp */
    const val WATCHDOG_POLL_MS = 60_000L

    /** Preference minutes (null/invalid -> default, 0 or negative -> watchdog off) to a millisecond limit */
    fun stallLimitMs(minutes: Int?): Long {
        val effective = minutes ?: DEFAULT_STALL_MINUTES
        return if (effective <= 0) 0L else effective * 60_000L
    }

    /** True when no output arrived for at least the limit; 0 limit means the watchdog is disabled */
    fun isStalled(nowMs: Long, lastOutputMs: Long, limitMs: Long): Boolean {
        if (limitMs <= 0L) return false
        return nowMs - lastOutputMs >= limitMs
    }
}