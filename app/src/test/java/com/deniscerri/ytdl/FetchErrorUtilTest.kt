package com.deniscerri.ytdl

import com.deniscerri.ytdl.util.FetchErrorUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FetchErrorUtilTest {

    private val hint = "install a js runtime or add cookies"

    @Test
    fun recognizesThrottledGuestSessions() {
        assertTrue(FetchErrorUtil.isBotOrCookieError("ERROR: Sign in to confirm you're not a bot"))
        assertTrue(FetchErrorUtil.isBotOrCookieError("HTTP Error 403: Forbidden"))
        assertTrue(FetchErrorUtil.isBotOrCookieError("This content isn't available, try again later"))
        assertTrue(FetchErrorUtil.isBotOrCookieError("unable to download video data: http error 403"))
        assertTrue(FetchErrorUtil.isBotOrCookieError("Video unavailable. This video is age-restricted"))
    }

    @Test
    fun ignoresUnrelatedErrors() {
        assertFalse(FetchErrorUtil.isBotOrCookieError("ERROR: Unsupported URL"))
        assertFalse(FetchErrorUtil.isBotOrCookieError("network timeout"))
        assertFalse(FetchErrorUtil.isBotOrCookieError(null))
        assertFalse(FetchErrorUtil.isBotOrCookieError(""))
    }

    @Test
    fun appendsHintOnlyToBotFailures() {
        val bot = "ERROR: Sign in to confirm you're not a bot"
        assertEquals(bot + "\n\n" + hint, FetchErrorUtil.enhance(bot, hint))

        val other = "ERROR: Unsupported URL"
        assertEquals(other, FetchErrorUtil.enhance(other, hint))

        assertEquals(other, FetchErrorUtil.enhance(other, null))
        // a blank message stays blank, it is returned unchanged rather than turned into the hint
        assertEquals("", FetchErrorUtil.enhance("", hint))
    }

    @Test
    fun neverAppendsTheHintTwice() {
        val already = "ERROR: 403\n\n$hint"
        assertEquals(already, FetchErrorUtil.enhance(already, hint))
    }
}