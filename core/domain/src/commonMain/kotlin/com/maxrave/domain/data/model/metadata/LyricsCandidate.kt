package com.maxrave.domain.data.model.metadata

/** One set of lyrics a search found, offered so the listener can pick the right one by hand. */
data class LyricsCandidate(
    val title: String,
    val artist: String,
    val album: String,
    val durationSeconds: Int,
    val lyrics: Lyrics,
) {
    val synced: Boolean get() = lyrics.syncType == "LINE_SYNCED" || lyrics.syncType == "RICH_SYNCED"
    val wordSynced: Boolean get() = lyrics.syncType == "RICH_SYNCED"
}
