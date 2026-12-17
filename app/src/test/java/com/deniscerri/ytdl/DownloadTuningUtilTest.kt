package com.deniscerri.ytdl

import com.deniscerri.ytdl.util.DownloadTuningUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadTuningUtilTest {

    @Test
    fun normalizeAria2Args_collapsesWhitespace() {
        assertEquals("-x16 -s16", DownloadTuningUtil.normalizeAria2Args("  -x16\n  -s16  "))
        assertEquals("-x16", DownloadTuningUtil.normalizeAria2Args("-x16\t\t"))
        // control chars must separate tokens, not glue them together
        assertEquals("-x16 -s16", DownloadTuningUtil.normalizeAria2Args("-x16\n-s16"))
    }

    @Test
    fun normalizeAria2Args_keepsLongOptions() {
        assertEquals(
            "--max-connection-per-server=16 --split=8",
            DownloadTuningUtil.normalizeAria2Args("--max-connection-per-server=16\n--split=8")
        )
    }

    @Test
    fun normalizeAria2Args_blankIsEmpty() {
        assertEquals("", DownloadTuningUtil.normalizeAria2Args(null))
        assertEquals("", DownloadTuningUtil.normalizeAria2Args("   \n "))
    }

    @Test
    fun hasUsableAria2Args_onlyForRealContent() {
        assertTrue(DownloadTuningUtil.hasUsableAria2Args("-x16"))
        assertFalse(DownloadTuningUtil.hasUsableAria2Args(null))
        assertFalse(DownloadTuningUtil.hasUsableAria2Args("  "))
    }

    @Test
    fun clampConcurrentFragments_staysInBounds() {
        assertEquals(1, DownloadTuningUtil.clampConcurrentFragments(0))
        assertEquals(8, DownloadTuningUtil.clampConcurrentFragments(8))
        assertEquals(32, DownloadTuningUtil.clampConcurrentFragments(99))
        assertEquals(
            DownloadTuningUtil.MAX_CONCURRENT_FRAGMENTS,
            DownloadTuningUtil.clampConcurrentFragments(DownloadTuningUtil.MAX_CONCURRENT_FRAGMENTS)
        )
    }
}