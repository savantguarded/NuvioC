package com.nuvio.tv.core.nuvioc

// [fork] Nuvio C round 105: small rules kept apart from the screens so they can be tested.
object NuvioCRound105Rules {
    /**
     * SUB_SOURCE_105, "Default source: Add-on". [addon] and [builtIn] are the positions of the best match in your language
     * list (0 = preferred, 1 = second, -1 = none). The add-on subtitle wins when it is in a language you rank at least as
     * high as the built-in one's, so a second-language add-on never replaces a built-in one in your first language.
     */
    fun addonWins(addon: Int, builtIn: Int): Boolean = addon >= 0 && (builtIn < 0 || addon <= builtIn)

    /** SUB_SETTINGS_105: the three SDH choices, from the two switches they replace (Hide wins when both were on). */
    enum class Sdh { NO_PREFERENCE, PREFER, HIDE }
    fun sdh(prefer: Boolean, strip: Boolean): Sdh = when {
        strip -> Sdh.HIDE
        prefer -> Sdh.PREFER
        else -> Sdh.NO_PREFERENCE
    }

    /** TRAILER_IDLE_FULL_105: whether the page has been left alone long enough. Times in ms, [seconds] 0 = never. */
    fun idleLongEnough(now: Long, lastTouch: Long, playSince: Long, seconds: Int): Boolean =
        seconds > 0 && now - maxOf(lastTouch, playSince) >= seconds * 1000L
}
