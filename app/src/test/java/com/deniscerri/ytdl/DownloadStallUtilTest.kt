package com.deniscerri.ytdl

import com.deniscerri.ytdl.util.DownloadStallUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadStallUtilTest {

    @Test
    fun stallLimitConvertsMinutes() {
        assertEquals(15L * 60_000L, DownloadStallUtil.stallLimitMs(15))
        assertEquals(1L * 60_000L, DownloadStallUtil.stallLimitMs(1))
        assertEquals(0L, DownloadStallUtil.stallLimitMs(0))
        assertEquals(0L, DownloadStallUtil.stallLimitMs(-5))
        // missing or unparsable preference falls back to the default, not to "off"
        assertEquals(DownloadStallUtil.DEFAULT_STALL_MINUTES * 60_000L, DownloadStallUtil.stallLimitMs(null))
    }

    @Test
    fun isStalledTurnsStrictlyOffWithZeroLimit() {
        val now = 10_000_000L
        assertFalse(DownloadStallUtil.isStalled(now, 0L, 0L))
    }

    @Test
    fun isStalledFiresOnlyAfterTheLimit() {
        val now = 1_000_000L
        val last = now - 14 * 60_000L
        assertFalse(DownloadStallUtil.isStalled(now, last, 15 * 60_000L))
        assertTrue(DownloadStallUtil.isStalled(now + 60_000L, last, 15 * 60_000L))
        // fresh output protects the download
        assertFalse(DownloadStallUtil.isStalled(now, now, 15 * 60_000L))
    }
}