package com.deniscerri.ytdl.util

/**
 * w50: decides how a queued playlist item is addressed inside the yt-dlp command (issue #1490).
 * Kept free of android and database types so the branching is unit tested
 */
object PlaylistRequestUtil {

    enum class Target {
        /** batch file of urls, fetched with -a */
        TXT,
        /** the item url is downloaded on its own */
        ITEM,
        /** the playlist url is fetched and the item selected by match-filter on its video id */
        PLAYLIST_MATCH_ID,
        /** the playlist url is fetched and the item selected by its playlist index */
        PLAYLIST_INDEX
    }

    /**
     * @param youtubeVideoID the item id parsed from the url, null for anything that is not a youtube video
     */
    fun targetFor(
        url: String,
        playlistURL: String?,
        playlistTitle: String,
        playlistIndex: Int?,
        useItemURL: Boolean,
        isYoutubeURL: Boolean,
        youtubeVideoID: String?,
    ): Target {
        if (url.endsWith(".txt")) return Target.TXT
        if (playlistURL.isNullOrBlank() || playlistTitle.isBlank() || useItemURL) return Target.ITEM
        if (youtubeVideoID != null && (playlistIndex == null || isYoutubeURL)) return Target.PLAYLIST_MATCH_ID
        if (playlistIndex != null) return Target.PLAYLIST_INDEX
        // the item cannot be addressed inside the playlist: no video id to match on and no
        // index either. match-filtering on a null id fails every download with
        // "did not pass the filter", so the item is downloaded on its own instead
        return Target.ITEM
    }
}