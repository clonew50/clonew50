package com.deniscerri.ytdl

import com.deniscerri.ytdl.util.Extensions.getIDFromYoutubeURL
import com.deniscerri.ytdl.util.Extensions.isYoutubeURL
import com.deniscerri.ytdl.util.PlaylistRequestUtil
import com.deniscerri.ytdl.util.PlaylistRequestUtil.Target
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * w50: covers the branching behind issue #1490, where non-youtube playlist items without a
 * playlist index were built as "--match-filter id~='null'" and failed every download
 */
class PlaylistRequestUtilTest {

    private val playlist = "https://www.youtube.com/playlist?list=PL123"
    private val title = "My Playlist"

    /** Runs the real decision the way buildYTDLRequest does, so the url helpers are covered too */
    private fun targetFor(
        url: String,
        playlistURL: String?,
        playlistTitle: String,
        playlistIndex: Int?,
        useItemURL: Boolean = false
    ): Target {
        return PlaylistRequestUtil.targetFor(
            url = url,
            playlistURL = playlistURL,
            playlistTitle = playlistTitle,
            playlistIndex = playlistIndex,
            useItemURL = useItemURL,
            isYoutubeURL = url.isYoutubeURL(),
            youtubeVideoID = url.getIDFromYoutubeURL()
        )
    }

    @Test
    fun youtubeItemMatchesOnVideoId() {
        val url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        assertEquals(
            Target.PLAYLIST_MATCH_ID,
            targetFor(url, playlist, title, playlistIndex = null)
        )
        // even with an index known, a youtube video is matched by its id
        assertEquals(
            Target.PLAYLIST_MATCH_ID,
            targetFor(url, playlist, title, playlistIndex = 7)
        )
    }

    @Test
    fun nonYoutubeItemWithIndexUsesIndex() {
        assertEquals(
            Target.PLAYLIST_INDEX,
            targetFor(
                "https://soundcloud.com/artist/track",
                "https://soundcloud.com/artist/album",
                title,
                playlistIndex = 3
            )
        )
    }

    @Test
    fun nonYoutubeItemWithoutIndexFallsBackToItemUrl() {
        // this is the #1490 path: no video id and no index, so it can't be selected inside the playlist
        assertEquals(
            Target.ITEM,
            targetFor(
                "https://soundcloud.com/artist/track",
                "https://soundcloud.com/artist/album",
                title,
                playlistIndex = null
            )
        )
        assertEquals(
            Target.ITEM,
            targetFor(
                "https://www.bilibili.com/video/BV1xx411c7mD",
                "https://www.bilibili.com/list/ml123",
                title,
                playlistIndex = null
            )
        )
    }

    @Test
    fun missingPlaylistOrPreferenceForcesItemUrl() {
        val url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        assertEquals(Target.ITEM, targetFor(url, null, title, playlistIndex = null))
        assertEquals(Target.ITEM, targetFor(url, playlist, "", playlistIndex = null))
        assertEquals(Target.ITEM, targetFor(url, playlist, title, playlistIndex = null, useItemURL = true))
    }

    @Test
    fun textFileBatchUsesTxtTarget() {
        assertEquals(
            Target.TXT,
            targetFor(
                "file:///storage/emulated/0/Download/urls.txt",
                playlist,
                title,
                playlistIndex = null
            )
        )
    }

    @Test
    fun videoIdParsingSeparatesYoutubeFromEverythingElse() {
        assertEquals("dQw4w9WgXcQ", "https://www.youtube.com/watch?v=dQw4w9WgXcQ".getIDFromYoutubeURL())
        assertEquals("dQw4w9WgXcQ", "https://youtu.be/dQw4w9WgXcQ".getIDFromYoutubeURL())
        // the whole bug: non-youtube urls never yield an id, so a null match filter was built
        assertEquals(null, "https://soundcloud.com/artist/track".getIDFromYoutubeURL())
        assertEquals(null, "https://www.bilibili.com/video/BV1xx411c7mD".getIDFromYoutubeURL())
    }
}