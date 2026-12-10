package io.github.anshuly315.gunjan.radio.data

import kotlinx.coroutines.flow.MutableStateFlow

/** The station that is playing right now (null when something else, such as a local song, is). */
object RadioNow {
    val station = MutableStateFlow<RadioStation?>(null)

    /** The stations queued with it, so Next/Previous in the player can be told apart by id. */
    val queue = MutableStateFlow<List<RadioStation>>(emptyList())
}
