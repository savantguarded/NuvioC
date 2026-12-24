package com.nuvio.tv.core.nuvioc.live

// [fork] Nuvio C round 111 LIVE_TV_111: Live TV's plain data, shared by the parsers, the store and the screens.

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

enum class LiveKind { XTREAM, M3U, STALKER }

/** One TV provider. Its login stays on this TV: never in sync, logs or diagnostics, so toString hides it. */
data class LiveProvider(
    val id: String,
    val kind: LiveKind,
    val name: String,
    val url: String,
    val user: String = "",
    val pass: String = "",
    val mac: String = "",
    val epgUrl: String = "",
    val backup: String = "",
    val userAgent: String = "",
    /** "auto", "ts" or "hls". */
    val format: String = "auto",
    val shiftMin: Int = 0,
    val expiresMs: Long = 0,
    val streams: Int = 0,
    val channelsMs: Long = 0,
    val guideMs: Long = 0,
    val channels: Int = 0,
    val error: String = ""
) {
    override fun toString() = "LiveProvider($kind, <hidden>)"

    fun toJson(): JsonObject = buildJsonObject {
        put("id", id); put("kind", kind.name); put("name", name); put("url", url); put("user", user); put("pass", pass); put("mac", mac)
        put("epg", epgUrl); put("backup", backup); put("ua", userAgent); put("format", format); put("shift", shiftMin); put("expires", expiresMs)
        put("streams", streams); put("channelsMs", channelsMs); put("guideMs", guideMs); put("channels", channels); put("error", error)
    }

    companion object {
        fun fromJson(o: JsonObject): LiveProvider? {
            fun s(k: String) = (o[k] as? JsonPrimitive)?.contentOrNull.orEmpty()
            val kind = LiveKind.entries.firstOrNull { it.name == s("kind") } ?: return null
            if (s("id").isBlank() || s("url").isBlank()) return null
            return LiveProvider(
                s("id"), kind, s("name").ifBlank { "My TV" }, s("url"), s("user"), s("pass"), s("mac"), s("epg"), s("backup"), s("ua"), s("format").ifBlank { "auto" },
                s("shift").toIntOrNull() ?: 0, s("expires").toLongOrNull() ?: 0, s("streams").toIntOrNull() ?: 0, s("channelsMs").toLongOrNull() ?: 0,
                s("guideMs").toLongOrNull() ?: 0, s("channels").toIntOrNull() ?: 0, s("error")
            )
        }

        fun encode(list: List<LiveProvider>): String = JsonArray(list.map { it.toJson() }).toString()
        fun decode(raw: String?): List<LiveProvider> =
            runCatching { (Json.parseToJsonElement(raw ?: "[]") as JsonArray).mapNotNull { e: JsonElement -> (e as? JsonObject)?.let(::fromJson) } }.getOrDefault(emptyList())
    }
}

/** A channel as the provider lists it. [link] is its address (M3U), its id (Xtream) or its portal command (Stalker). */
data class LiveRaw(
    val num: Int, val name: String, val group: String, val logo: String, val link: String, val epg: String,
    val headers: Map<String, String> = emptyMap()
)

data class LiveVersion(val label: String, val quality: Int, val link: String, val headers: String, val gid: String)

/** One row on screen: the same channel in every quality the provider has. */
data class LiveChannel(
    /** Survives the provider renumbering its channels: made from the provider and the channel's name. */
    val key: String,
    val pid: String,
    val num: Int,
    val name: String,
    val group: String,
    val logo: String,
    val versions: List<LiveVersion>
) {
    val gid: String get() = versions.firstOrNull { it.gid.isNotEmpty() }?.gid.orEmpty()
}

data class LiveProgram(val start: Long, val end: Long, val title: String, val text: String = "", val kind: String = "", val icon: String = "")

data class LiveGroup(val name: String, val count: Int, val kept: Boolean = true, val special: Special? = null) {
    enum class Special { FAVOURITES, RECENT }
}

/** Round 112: how far a new provider's first import is. Steps: 0 signing in, 1 channels, 2 groups. [sample]: name to logo of some that came in. */
data class LiveSetup(val name: String, val step: Int = 0, val count: Int = 0, val streams: Int = 0, val sample: List<Pair<String, String>> = emptyList())

/** Round 116: what went wrong ([title]) and what it means or what to do ([hint]). In the order of how much each one tells. */
enum class LiveFail(val title: String, val hint: String) {
    OFFLINE("This TV is offline", "Check its network connection."),
    EXPIRED("Your subscription has ended", "Your provider can renew it."),
    LOGIN("Your provider refused this login", "Check the username and password in Settings, Live TV."),
    LIMIT("Too many streams at once", "Stop this account on another screen, then try again."),
    REFUSED("Your provider refused this", "It may not be part of your plan, or the account is in use somewhere else."),
    FORMAT("This TV cannot play this channel", "Another version of it may work."),
    SERVER("Your provider has a problem", "Its server answered with an error. Other channels may still work."),
    GONE("This channel is not there right now", "Your provider lists it, but there is nothing at its address."),
    JUNK("This channel sent something that is not video", "Often that is a message page from the provider."),
    ENDED("This channel stopped", "Its stream came to an end. It may be back in a moment."),
    SLOW("Nothing is arriving from this channel", "It opened, but no picture came for a while."),
    NETWORK("Your provider cannot be reached", "Its server did not answer. It may be down for a while."),
    EMPTY("No channels were found there", "Check the address, or ask your provider for a new one."),
    ANSWER("That address did not answer like a TV provider", "Check it for a typing mistake."),
    STORAGE("This TV could not save the channels", "It may be out of space.");

    /** On one line, for Settings and the login page. */
    val text: String get() = "$title. $hint"
}

/** One failed try: [side] = on the provider's other address or in the other stream type, which says less about the channel. */
data class LiveTry(val fail: LiveFail, val code: String = "", val side: Boolean = false)

class LiveFailure(val why: LiveFail) : Exception(why.name)
