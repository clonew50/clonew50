package com.deniscerri.ytdl.util

/**
 * w50: yt-dlp metadata fetches fail the same way for everyone fetching without cookies:
 * youtube throttles the guest session (~300 videos/hour) by ip reputation and answers
 * with 403 / "Sign in to confirm you're not a bot" / "This content isn't available".
 * The message yt-dlp prints names none of that, so the app attaches the real
 * troubleshooting steps (install a js runtime, add cookies, change player client,
 * check network/vpn — the order ytdlnis documents itself).
 *
 * Kept free of android types so it can be unit tested
 */
object FetchErrorUtil {

    private val BOT_PATTERNS = listOf(
        "sign in to confirm",
        "not a bot",
        "this content isn't available",
        "this content is not available",
        "this video is unavailable",
        "http error 403",
        "error 403",
        "403 forbidden",
        "forbidden (403)",
        "unable to download video data",
        "unable to download webpage",
        "video unavailable",
        "private video",
        "age-restricted",
        "age restricted",
        "login required",
        "cookies"
    )

    /** True when the failure smells like a throttled or bot-checked guest session */
    fun isBotOrCookieError(message: String?): Boolean {
        if (message.isNullOrBlank()) return false
        val lower = message.lowercase()
        return BOT_PATTERNS.any { lower.contains(it) }
    }

    /** Appends the hint to bot/cookie failures only, never twice, never to unrelated errors */
    fun enhance(message: String, hint: String?): String {
        if (message.isBlank() || hint.isNullOrBlank()) return message
        if (!isBotOrCookieError(message)) return message
        if (message.contains(hint)) return message
        return "$message\n\n$hint"
    }
}