package com.deniscerri.ytdl

import com.deniscerri.ytdl.util.FileUtil
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileUtilMediaTest {

    @Test
    fun recognizesVideoContainers() {
        assertTrue(FileUtil.isMediaFile("/storage/emulated/0/Download/clip.mp4"))
        assertTrue(FileUtil.isMediaFile("/storage/emulated/0/Download/clip.MKV"))
        assertTrue(FileUtil.isMediaFile("/storage/emulated/0/Download/clip.webm"))
        assertTrue(FileUtil.isMediaFile("/storage/emulated/0/Download/clip.3gp"))
    }

    @Test
    fun recognizesStandaloneAudio() {
        assertTrue(FileUtil.isMediaFile("/storage/emulated/0/Music/song.mp3"))
        assertTrue(FileUtil.isMediaFile("/storage/emulated/0/Music/song.m4a"))
        assertTrue(FileUtil.isMediaFile("/storage/emulated/0/Music/song.opus"))
        assertTrue(FileUtil.isMediaFile("/storage/emulated/0/Music/song.FLAC"))
    }

    @Test
    fun rejectsNonMediaAndMissingExtensions() {
        assertFalse(FileUtil.isMediaFile("/storage/emulated/0/Download/info.json"))
        assertFalse(FileUtil.isMediaFile("/storage/emulated/0/Download/thumbnail.jpg"))
        assertFalse(FileUtil.isMediaFile("/storage/emulated/0/Download/description.txt"))
        assertFalse(FileUtil.isMediaFile("/storage/emulated/0/Download/song.lrc"))
        assertFalse(FileUtil.isMediaFile("/storage/emulated/0/Download/noextension"))
        assertFalse(FileUtil.isMediaFile(""))
    }
}