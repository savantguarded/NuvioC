#!/usr/bin/env python3
"""Nuvio C round 131: checks that every settings row in the code is listed in NuvioCSettingsTitles131.kt, the list "Find a setting"
and the "nothing is lost" test work from. Run it after every official merge: a row it names is new. Add it there, and to NEW in
NuvioCSettingsMap131.kt so it gets its "New" tag. With --list it prints the rows by section."""
import re, sys
from pathlib import Path
ROOT = Path(__file__).resolve().parent.parent
D = ROOT / 'app/src/main/java/com/nuvio/tv/ui/screens/settings'
FILES = """LayoutHomeSettings LayoutCardSettings LayoutDetailSettings BackgroundModeRow SidebarGlassRow NuvioCSidebarSettings124 NuvioCTrailerSettings
CalendarSettingsSection NuvioCCalendarSettings78 NuvioCConciergeSettings NuvioCExploreSettings PlaybackPlayerSettings PlaybackAutoPlaySettings
PlaybackAudioSettings NuvioCNightScheduleSettings PlaybackVideoSettings NuvioCSubtitleSettings105 NuvioCSubtitleSettings AutoSyncSettingsItems
AudioSyncSettingsItems PlaybackBufferNetworkSettings PlaybackP2pSettings NuvioCSkipSourcesSettings113 NuvioCOsdButtonsSettings AmbientModeSettings
ThemeSettingsScreen TrackingSettingsScreen NetworkSettingsScreen TmdbSettingsScreen AboutScreen UpdateChannelSettings""".split()
# rows a switch of ours leaves out, or that only stand in a window
SKIP = set("""layout_modern_sidebar layout_hide_floating_pill layout_collapse_sidebar layout_hide_calendar layout_show_discover layout_discover_location_action
nuvio_c_sidebar_style nuvio_c_activity_menu nuvio_c_concierge nuvio_c_explore_setting_menu nuvio_c_explore_setting_refresh calendar_setting_menu nuvio_c_calendar_tmdb_soon audio_night_mode
nuvio_c_prefer_sdh advanced_player_stats_hud trakt_comments_title tracking_ratings_title settings_card_depth_edge_value settings_card_depth_sheen_value settings_card_depth_coverage_value
calendar_coming_up_unhide_all nuvio_c_osd_buttons_reset nuvio_c_page_order_reset network_speed_test_running stream_test_btn_running""".split())
ROW = re.compile(r'(SettingsToggleRow|SettingsActionRow|SliderSettingsItem|ColorSettingsItem|OptionRow|AutoSkipToggle)\s*\((?:\s*//[^\n]*\n)?\s*(?:segment = [^\n]*\n\s*)?title = (stringResource\((?:[^()]|\([^()]*\))*\)|"[^"]*")', re.S)

def rows(name):
    text = (D / f'{name}.kt').read_text()
    for m in ROW.finditer(text):
        ids = re.findall(r'R\.string\.(\w+)', m[2])
        for i in ids or [m[2]]:
            yield i

def main():
    known = set(re.findall(r'R\.string\.(\w+)', (D / 'NuvioCSettingsTitles131.kt').read_text()))
    missing = []
    for f in FILES:
        for r in dict.fromkeys(rows(f)):
            if '--list' in sys.argv: print(f, r)
            if re.fullmatch(r'\w+', r) and r not in known and r not in SKIP: missing.append(f'{f}: {r}')
    if missing:
        print('Settings rows that NuvioCSettingsTitles131.kt does not know:'); print('\n'.join('  - ' + m for m in missing)); sys.exit(1)
    # round 132: a page finds its rows by their text, so two rows of one section must never read the same
    texts = {}
    for d in ('main', 'full'):
        for x in sorted((ROOT / f'app/src/{d}/res/values').glob('*.xml')):
            texts.update(re.findall(r'<string name="(\w+)"[^>]*>(.*?)</string>', x.read_text(), re.S))
    twice = []
    for part in re.split(r'\n        (?=[LP]\.|Src131\.)', (D / 'NuvioCSettingsTitles131.kt').read_text())[1:]:
        seen = {}
        for i in dict.fromkeys(re.findall(r'R\.string\.(\w+)', part)):
            word = texts.get(i, i).strip().lower()
            if word in seen and 'card(' not in part: twice.append(f'{part.split(" ")[0]}: {seen[word]} and {i} both read "{texts.get(i)}"')
            seen[word] = i
    if twice: print('Rows with the same text in one section:'); print('\n'.join('  - ' + m for m in twice)); sys.exit(1)
    print('Settings rows OK.')

if __name__ == '__main__':
    main()
