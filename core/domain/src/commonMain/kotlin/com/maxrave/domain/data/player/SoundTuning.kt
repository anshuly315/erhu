package com.maxrave.domain.data.player

/**
 * Tone and stereo controls that sit beside the ten-band equalizer, after Poweramp's Tone/Balance/
 * Stereo panel: a bass and a treble shelf, left/right balance, stereo width (0 = mono, 1 = as
 * recorded, 2 = twice as wide) and a peak limiter that keeps boosts from clipping.
 *
 * Stored as one string (`sound_tuning` in the settings file) so a change is one write and one
 * value to compare. Like [AudioEffects], every change hands the player a NEW object: the Android
 * processor decides "has this changed?" by identity on each buffer.
 */
data class SoundTuning(
    val bassDb: Float = 0f,
    val trebleDb: Float = 0f,
    val balance: Float = 0f,
    val width: Float = 1f,
    val limiter: Boolean = false,
) {
    /** Nothing to do: the processor passes the audio straight through. */
    val isNeutral: Boolean
        get() = bassDb == 0f && trebleDb == 0f && balance == 0f && width == 1f && !limiter

    fun normalized(): SoundTuning =
        SoundTuning(
            bassDb = bassDb.finiteOr(0f).coerceIn(-TONE_RANGE_DB, TONE_RANGE_DB),
            trebleDb = trebleDb.finiteOr(0f).coerceIn(-TONE_RANGE_DB, TONE_RANGE_DB),
            balance = balance.finiteOr(0f).coerceIn(-1f, 1f),
            width = width.finiteOr(1f).coerceIn(0f, MAX_WIDTH),
            limiter = limiter,
        )

    fun encode(): String = listOf(VERSION, bassDb, trebleDb, balance, width, if (limiter) 1 else 0).joinToString(";")

    companion object {
        const val KEY = "sound_tuning"
        const val TONE_RANGE_DB = 12f
        const val MAX_WIDTH = 2f

        /** Shelf corner frequencies, in Hz: Poweramp's tone controls sit about here too. */
        const val BASS_HZ = 100.0
        const val TREBLE_HZ = 10_000.0

        private const val VERSION = "1"

        val NEUTRAL = SoundTuning()

        /** Anything unreadable, from an older or newer build, is the neutral setting. */
        fun decode(raw: String?): SoundTuning {
            val parts = raw?.split(';') ?: return NEUTRAL
            if (parts.size < 6 || parts[0] != VERSION) return NEUTRAL
            return SoundTuning(
                bassDb = parts[1].toFloatOrNull() ?: 0f,
                trebleDb = parts[2].toFloatOrNull() ?: 0f,
                balance = parts[3].toFloatOrNull() ?: 0f,
                width = parts[4].toFloatOrNull() ?: 1f,
                limiter = parts[5] == "1",
            ).normalized()
        }

        private fun Float.finiteOr(fallback: Float) = if (isFinite()) this else fallback
    }
}
