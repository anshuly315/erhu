package com.maxrave.domain.data.radio

/**
 * Reads the lyrics a phone file carries (its own lyrics tag, or an .lrc beside it). Set by the
 * radio module at app start; null on platforms without phone files.
 */
object LocalLyrics {
    @Volatile
    var reader: (suspend (trackId: String) -> String?)? = null
}
