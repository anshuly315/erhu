package com.maxrave.domain.data.radio

/**
 * Radio stations are queued as ordinary tracks whose videoId is "radio:<stationuuid>".
 * This registry maps that id to the station's live stream URL so the player layer can
 * build a MediaItem that points straight at the stream instead of at a YouTube video id.
 *
 * Copy-on-write so reads from the player thread never lock.
 */
object RadioStreams {
    const val PREFIX = "radio:"

    private var streams: Map<String, String> = emptyMap()

    fun isRadio(mediaId: String?): Boolean = mediaId != null && mediaId.startsWith(PREFIX)

    /** Files from the phone are queued as "radio:local-<id>" so they share the direct-URI path, but they are not live. */
    fun isLocal(mediaId: String?): Boolean = mediaId != null && mediaId.startsWith(PREFIX + "local-")

    /** Podcast episodes are queued as "radio:local-pod-<hash>": files, not live, but not music either. */
    fun isPodcast(mediaId: String?): Boolean = mediaId != null && mediaId.startsWith(PREFIX + "local-pod-")

    /** A phone music file (not a station, not a podcast episode). */
    fun isPhoneSong(mediaId: String?): Boolean = isLocal(mediaId) && !isPodcast(mediaId)

    /** A live internet radio station (not a phone file or a podcast episode). */
    fun isStation(mediaId: String?): Boolean = isRadio(mediaId) && !isLocal(mediaId)

    /** A real song: a YouTube track or a phone music file. Stations and episodes are not. */
    fun isSong(mediaId: String?): Boolean = !isRadio(mediaId) || isPhoneSong(mediaId)

    fun idFor(stationUuid: String): String = PREFIX + stationUuid

    fun register(radioId: String, streamUrl: String) {
        streams = streams + (radioId to streamUrl)
    }

    fun registerAll(items: Map<String, String>) {
        streams = streams + items
    }

    fun urlFor(radioId: String): String? = streams[radioId]

    /**
     * The URI to open for a radio id: the registered stream, or for a phone file its MediaStore content URI.
     * The registry lives in memory, so after a restart (a restored queue) only the second half can answer,
     * and the bare "radio:local-<id>" must never reach the player: no data source can open that scheme.
     */
    fun playableUri(radioId: String): String? =
        urlFor(radioId)
            ?: if (isLocal(radioId)) {
                radioId.removePrefix(PREFIX + "local-").toLongOrNull()?.let { "content://media/external/audio/media/$it" }
            } else {
                null
            }
}
