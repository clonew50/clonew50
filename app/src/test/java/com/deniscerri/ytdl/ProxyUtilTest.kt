package com.deniscerri.ytdl

import com.deniscerri.ytdl.util.ProxyUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProxyUtilTest {

    @Test
    fun normalize_dropsBlanksSortsAndDedupesCase() {
        val out = ProxyUtil.normalize(setOf(" socks5://b:1080 ", "http://a:8080", "SOCKS5://B:1080", "  ", "http://a:8080"))
        assertEquals(listOf("http://a:8080", "socks5://b:1080"), out)
    }

    @Test
    fun addPreset_appendsSortedAndIgnoresDuplicates() {
        val start = listOf("socks5://b:1080")
        assertEquals(listOf("http://a:8080", "socks5://b:1080"), ProxyUtil.addPreset(start, "http://a:8080"))
        assertEquals(start, ProxyUtil.addPreset(start, "SOCKS5://b:1080"))
        assertEquals(start, ProxyUtil.addPreset(start, "   "))
    }

    @Test
    fun removePresets_dropsCheckedEntriesOnly() {
        val presets = listOf("a", "b", "c")
        val remaining = ProxyUtil.removePresets(presets, booleanArrayOf(false, true, false))
        assertEquals(listOf("a", "c"), remaining)
    }

    @Test
    fun activePresetStillAvailable_handlesBlankActiveAndRemovedActive() {
        assertTrue(ProxyUtil.activePresetStillAvailable("", listOf("a")))
        assertTrue(ProxyUtil.activePresetStillAvailable("a", listOf("a", "b")))
        assertFalse(ProxyUtil.activePresetStillAvailable("a", listOf("b")))
    }
}