package com.deniscerri.ytdl.util

/**
 * w50: pure logic behind the built-in player's resume behaviour, kept free of android types
 * so it can be unit tested without a device (see PlayerResumeUtilTest).
 */
object PlayerResumeUtil {

    /** A position this close to the end restarts from zero next time instead */
    const val NEAR_END_MS = 2000L

    /** Shared preferences key where the position of one file is remembered */
    fun positionKey(path: String): String = "player_position_$path"

    /** What to remember when playback pauses: anything within [nearEndMs] of the end is not worth resuming */
    fun positionToSave(positionMs: Long, durationMs: Long, nearEndMs: Long = NEAR_END_MS): Long {
        if (durationMs > 0 && positionMs >= durationMs - nearEndMs) return 0L
        return positionMs.coerceAtLeast(0L)
    }
}