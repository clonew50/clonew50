package com.deniscerri.ytdl

import com.deniscerri.ytdl.util.PlayerResumeUtil
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerResumeUtilTest {

    @Test
    fun positionKeyUsesThePath() {
        assertEquals("player_position_/storage/emulated/0/a.mp4", PlayerResumeUtil.positionKey("/storage/emulated/0/a.mp4"))
    }

    @Test
    fun positionToSaveKeepsMidPlaybackPositions() {
        assertEquals(30_000L, PlayerResumeUtil.positionToSave(30_000L, 300_000L))
        assertEquals(0L, PlayerResumeUtil.positionToSave(0L, 300_000L))
        // duration unknown (-1 from media3) keeps the raw position
        assertEquals(5_000L, PlayerResumeUtil.positionToSave(5_000L, -1L))
        // a position within the near end window restarts from zero
        assertEquals(0L, PlayerResumeUtil.positionToSave(299_500L, 300_000L))
        assertEquals(0L, PlayerResumeUtil.positionToSave(300_000L, 300_000L))
        // window is configurable
        assertEquals(45_000L, PlayerResumeUtil.positionToSave(45_000L, 300_000L, nearEndMs = 10_000L))
        // negative positions never persist
        assertEquals(0L, PlayerResumeUtil.positionToSave(-5L, 0L))
    }
}