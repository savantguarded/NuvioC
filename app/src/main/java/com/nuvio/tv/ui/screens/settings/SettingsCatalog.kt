package com.nuvio.tv.ui.screens.settings

internal enum class SettingsRailGroup {
    YOU,
    LOOK,
    WATCH,
    SERVICES,
    SYSTEM,
    NUVIO_C // [fork] round 131 SETTINGS_MAP_131
}

internal enum class SettingsCategory(val group: SettingsRailGroup) {
    ACCOUNT(SettingsRailGroup.YOU),
    PROFILES(SettingsRailGroup.YOU),
    WATCH_PARTY(SettingsRailGroup.YOU),
    APPEARANCE(SettingsRailGroup.LOOK),
    LAYOUT(SettingsRailGroup.LOOK),
    CONTENT_DISCOVERY(SettingsRailGroup.WATCH),
    PLAYBACK(SettingsRailGroup.WATCH),
    LIVE_TV(SettingsRailGroup.WATCH), // [fork] round 111 LIVE_TV_111
    INTEGRATION(SettingsRailGroup.SERVICES),
    TRACKING(SettingsRailGroup.SERVICES),
    ADVANCED(SettingsRailGroup.SYSTEM),
    ABOUT(SettingsRailGroup.SYSTEM),
    DEBUG(SettingsRailGroup.SYSTEM),
    EXPERIENCE(SettingsRailGroup.SYSTEM),
    // [fork] round 131 SETTINGS_MAP_131: the groups of the new Settings (NuvioCSettingsMap131.kt)
    C_FIND(SettingsRailGroup.NUVIO_C),
    C_YOU(SettingsRailGroup.NUVIO_C),
    C_LOOK(SettingsRailGroup.NUVIO_C),
    C_HOME(SettingsRailGroup.NUVIO_C),
    C_PAGES(SettingsRailGroup.NUVIO_C),
    C_SOURCES(SettingsRailGroup.NUVIO_C),
    C_PLAYER(SettingsRailGroup.NUVIO_C),
    C_LIVE(SettingsRailGroup.NUVIO_C),
    C_TRACKING(SettingsRailGroup.NUVIO_C),
    C_SYSTEM(SettingsRailGroup.NUVIO_C)
}

internal fun visibleSettingsCategories(
    isPrimaryProfile: Boolean,
    isEssentialMode: Boolean,
    isDebugBuild: Boolean,
    isWatchPartyAvailable: Boolean = false
): List<SettingsCategory> = SettingsCategory.entries.filter { category ->
    if (category.group == SettingsRailGroup.NUVIO_C) return@filter false // [fork] round 131
    when (category) {
        SettingsCategory.ACCOUNT,
        SettingsCategory.PROFILES -> isPrimaryProfile
        SettingsCategory.WATCH_PARTY -> isWatchPartyAvailable
        SettingsCategory.DEBUG -> isDebugBuild && !isEssentialMode
        SettingsCategory.EXPERIENCE -> false
        SettingsCategory.LIVE_TV -> com.nuvio.tv.NuvioCFeatures.LIVE_TV_111 // [fork] round 111
        else -> true
    }
}

/** [fork] round 131: the new Settings' groups; Essential mode keeps official's short list. */
internal fun nuvioCSettingsGroups131(isDebugBuild: Boolean): List<SettingsCategory> =
    SettingsCategory.entries.filter { it.group == SettingsRailGroup.NUVIO_C && (it != SettingsCategory.C_LIVE || com.nuvio.tv.NuvioCFeatures.LIVE_TV_111) } + if (isDebugBuild) listOf(SettingsCategory.DEBUG) else emptyList()

internal fun List<SettingsCategory>.startsNewGroup(index: Int): Boolean =
    index > 0 && this[index - 1].group != this[index].group
