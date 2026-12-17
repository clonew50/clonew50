package com.deniscerri.ytdl.util

/**
 * w50: pure helpers for the download tuning settings (speed).
 * Kept free of android types so they can be unit tested
 */
object DownloadTuningUtil {

    /**
     * Default arguments for the in-process aria2 downloader (libaria2c.so).
     * -x16 -> up to 16 connections per server, -s16 -> split into 16 parts of at least
     * the split size, -j16 -> 16 parallel jobs, -k1M -> 1MB chunks. This is the single
     * biggest speedup for direct file downloads, which otherwise use a single connection
     */
    const val DEFAULT_ARIA2_ARGS = "-x16 -s16 -j16 -k1M"

    /** yt-dlp needs at least one fragment, and endless fragments only thrash the cpu */
    const val MAX_CONCURRENT_FRAGMENTS = 32

    /** Upper bound for the fragment count, so a stray huge value cant stall the download */
    fun clampConcurrentFragments(value: Int): Int {
        return value.coerceIn(1, MAX_CONCURRENT_FRAGMENTS)
    }

    /**
     * Collapses the args to a single line of single-spaced tokens. The finished string reaches
     * yt-dlp as one argv entry "libaria2c.so:<args>", so no shell escaping is needed and only
     * whitespace (and stray control chars) can break it
     */
    fun normalizeAria2Args(raw: String?): String {
        return raw.orEmpty()
            // control chars (newlines, tabs) become spaces so the tokens stay separated
            .map { if (it == ' ' || it.code >= 32) it else ' ' }
            .joinToString("")
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .joinToString(" ")
    }

    /** True when the args are usable, false when they only contain whitespace or were stripped away */
    fun hasUsableAria2Args(raw: String?): Boolean {
        return normalizeAria2Args(raw).isNotBlank()
    }
}