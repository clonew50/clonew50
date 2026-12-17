package com.deniscerri.ytdl

import com.deniscerri.ytdl.util.FileUtil
import org.junit.Assert.assertEquals
import org.junit.Test

class FileUtilTest {

    @Test
    fun convertFileSize_formatsEachUnit() {
        assertEquals("?", FileUtil.convertFileSize(0L))
        assertEquals("?", FileUtil.convertFileSize(1L))
        assertEquals("512 B", FileUtil.convertFileSize(512L))
        assertEquals("1 kB", FileUtil.convertFileSize(1024L))
        assertEquals("1.5 kB", FileUtil.convertFileSize(1536L))
        assertEquals("1 MB", FileUtil.convertFileSize(1024L * 1024))
        assertEquals("2.5 GB", FileUtil.convertFileSize((2.5 * 1024 * 1024 * 1024).toLong()))
        assertEquals("1 TB", FileUtil.convertFileSize(1024L * 1024 * 1024 * 1024))
    }

    @Test
    fun convertFileSize_staysInTBBeyondTerabyte() {
        assertEquals("1.1 TB", FileUtil.convertFileSize((1.1 * 1024L * 1024 * 1024 * 1024).toLong()))
        assertEquals("4 TB", FileUtil.convertFileSize(4L * 1024L * 1024 * 1024 * 1024))
    }
}