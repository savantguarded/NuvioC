#!/usr/bin/env python3
"""Nuvio C round 106: one wording for official's English texts, "add-on" and "show", as in ours.

Official writes "addon" and "series". Editing its strings.xml would clash on every merge, so the changed texts live in the
"full" build's own file, which wins over the main one. Run after an upstream merge: python3 scripts/nuvio-c-wording.py
With --check it only says whether the file is up to date and no text of Settings holds a full stop (exit 1 when not).
"""
import glob
import re
import sys

# Settings texts have no full stop at their end (owner's rule, 2027-01-01: all of them, also of two sentences and messages).
PAGES = ["settings", "addon", "plugin", "account"]
ALSO = re.compile(r"(settings|collections|experience_mode|profile_copy_settings)_")
# Left alone: licence texts, the sample subtitle, and parts that are joined to another sentence on screen.
KEEP = re.compile(r"licenses_attributions_\w+_body$|sub_preview_text$|nuvio_c_\w+_credit")
# Shown in Settings, but asked for by code outside its folders.
ALSO_SHOWN = {
    "p2p_consent_body", "addon_tracking_consent_body", "trakt_error_rate_limited_minutes", "trakt_library_error_list_limit_reached", "web_stream_badge_error_import_limit",
    "web_stream_badge_error_url_required", "web_stream_badge_error_url_scheme", "web_stream_badge_import_error", "audio_center_mix_unavailable", "nuvio_c_night_mode_help",
}
# A full stop between two sentences: not e.g., 5.1, .ttf or an address.
MIDDLE = re.compile(r"(?<![.\s])(?<!e\.g)(?<!vs)(?<!Mr)\.(?=\s+\S|\\n)")


def dots(t):
    """Two sentences side by side: a dot between them. On two lines: nothing."""
    t = re.sub(r"\. Please (\w)", lambda m: ". " + m.group(1).upper(), t)
    t = MIDDLE.sub("\0", t)
    t = re.sub("\0(?=\\\\n)", "", t)
    return re.sub("\0\\s+", " \u00b7 ", t)


def has_stop(t):
    t = t.rstrip()
    return bool(MIDDLE.search(t)) or (t.endswith(".") and not t.endswith(".."))


def ours(name):
    return (name in in_settings or name in ALSO_SHOWN or bool(ALSO.match(name))) and not KEEP.match(name)


def no_stop(name, t):
    if not ours(name):
        return t
    t = dots(t.rstrip())
    return t[:-1] if t.endswith(".") and not t.endswith("..") else t


SRC = "app/src/main/res/values/strings.xml"
OUT = "app/src/full/res/values/nuvio_c_wording.xml"
SHOWS = {
    "type_series": "Show", "type_series_plural": "Shows", "nav_series": "Shows", "search_placeholder": "Search movies &amp; shows",
}
# Round 139: no ending marker decides any more. Round 140: the long ones, shorter.
TEXTS = {
    "account_sign_in_description": "Sign in to sync your library, watch progress, add-ons and plugins across devices \u00b7 With Trakt connected, either of the two can keep your watch progress",
    "about_update_optimize_install_subtitle": "Faster first launch after an update, but the app closes for about a minute while it installs \u00b7 Off: Android\\'s own installer screen",
    "audio_night_mode_desc": "Lifts dialogue and quiet sounds, loud scenes stay as mixed \u00b7 For audio the app decodes, not Dolby or DTS sent on to a receiver or soundbar",
    "audio_enable_downmix_subtitle": "Uses the FFmpeg downmix path \u00b7 Needs Prefer app decoders (FFmpeg) \u00b7 Off: the Android and device path",
    "custom_server_review_description": "The server answered as it should \u00b7 Connecting signs you out and restarts the app \u00b7 Go on only if you own or trust this server",
    "debrid_prepare_stream_count_warning": "Keep it low if you can: services limit how many links they give in a while, and opening a title uses some of them even if you don\\'t press Watch",
    "dv7_libdovi_mode_caption": "Conversion mode, chosen automatically \u00b7 Change it only when told to \u00b7 Works only when DV7 Handling is Convert to DV8.1",
    "playback_buffer_back_sub": "How much already played content stays in memory, for quick seeking back \u00b7 0 turns it off and saves memory",
    "playback_buffer_max_sub": "The most that is buffered, never less than the minimum \u00b7 Higher uses more memory and is smoother on unstable connections",
    "playback_buffer_target_sub": "The most memory used for buffering ahead \u00b7 The limit follows what this device gives an app",
    "playback_cache_vod_sub": "Keeps what was downloaded of the current stream on disk, for instant seeking back and short network drops \u00b7 Not for HLS or DASH",
    "playback_net_parallel_sub": "Fetches a stream over several connections at once \u00b7 Turn it on if it buffers although your connection is fast enough",
    "playback_release_decoder_on_background_sub": "Frees the video decoder when Nuvio goes to the background \u00b7 For decoder errors after coming back \u00b7 The player reloads, also after the screensaver",
    "playback_afr_capability_both_problem_body": "Auto Frame Rate and resolution matching are on, but your display reports one refresh rate and one resolution \u00b7 Better to turn both off",
    "settings_tracking_rewatch_pro_description": "Simkl records rewatches only for Pro or VIP accounts \u00b7 Sessions already there stay if your plan changes",
    "simkl_sync_info_activity": "Each refresh first asks Simkl whether anything changed and downloads only that, as its rules ask",
    "stream_test_error_connection": "Connection failed \u00b7 The last stream link may have expired \u00b7 Play the video again, then retry",
    "usenet_fallback_description": "If a Usenet stream fails, the Usenet sources after it are tried, up to your limit \u00b7 Torrents and other streams never switch by themselves",
    "addon_tracking_consent_body": "%1$s is a tracking add-on\\n\\nNuvio will send it your activity: what you play, pause and stop with the playback position, what you add to or remove from your library, and what you mark as watched or unwatched\\n\\nThis data leaves Nuvio and is handled by the add-on\\'s developer and the service it connects to",
    "autoplay_threshold_pct_sub": "When the next episode is offered",
    "autoplay_threshold_min_sub": "When the next episode is offered",
    "autoplay_threshold_pct_desc": "By how much of the episode has played",
    "autoplay_threshold_min_desc": "By the minutes left in the episode",
}
PHRASES = {
    "autoplay_post_play_recommendations_sub": ("movies and series", "movies and shows"),
    "layout_catalog_type_sub": ("Movie/Series", "Movie/Show"),
    "layout_show_premieres_in_cw_sub": ("new series", "new shows"),
    "layout_random_episode_sub": ("any series", "any show"),
}

text = open(SRC, encoding="utf-8").read()
code = "".join(open(f, encoding="utf-8").read() for p in PAGES for f in sorted(glob.glob(f"app/src/main/java/com/nuvio/tv/ui/screens/{p}/*.kt")))
in_settings = set(re.findall(r"R\.string\.(\w+)", code))
rows = []
for name, attrs, value in re.findall(r'<string name="([^"]+)"([^>]*)>(.*?)</string>', text, re.S):
    if "translatable" in attrs:
        new = no_stop(name, TEXTS.get(name, value))
        if new != value:
            rows.append(f'    <string name="{name}"{attrs}>{new}</string>')
        continue
    new = TEXTS.get(name) or SHOWS.get(name, value)
    if name in PHRASES:
        new = new.replace(*PHRASES[name])
    new = re.sub(r"\b([Aa])ddon(s?)\b(?![/_]|\.\w)", r"\1dd-on\2", new)
    new = no_stop(name, new)
    if new != value:
        rows.append(f'    <string name="{name}"{attrs}>{new}</string>')
out = ('<?xml version="1.0" encoding="utf-8"?>\n<!-- Nuvio C: written by scripts/nuvio-c-wording.py, don\'t edit by hand -->\n'
       '<resources xmlns:tools="http://schemas.android.com/tools">\n' + "\n".join(rows) + "\n</resources>\n")
if "--check" in sys.argv:
    try:
        same = open(OUT, encoding="utf-8").read() == out
    except FileNotFoundError:
        same = False
    wrong = [] if same else ["the wording file is old: run python3 scripts/nuvio-c-wording.py"]
    # round 140: our own texts, and the ones written in the code of Settings
    for f in sorted(glob.glob("app/src/main/res/values/strings_nuvio_c*.xml")):
        for name, value in re.findall(r'<string name="([^"]+)"[^>]*>(.*?)</string>', open(f, encoding="utf-8").read(), re.S):
            if ours(name) and has_stop(value):
                wrong.append(f"{name}: {value[:80]}")
    for p in PAGES:
        for f in sorted(glob.glob(f"app/src/main/java/com/nuvio/tv/ui/screens/{p}/*.kt")):
            for n, line in enumerate(open(f, encoding="utf-8"), 1):
                if re.match(r"\s*(//|\*|/\*)", line) or "error(" in line:
                    continue
                for s in re.findall(r'"((?:[^"\\]|\\.)*)"', line.split(" // ")[0]):
                    if " " in s and "Mr. Robot" not in s and re.search(r"[a-z]{2}[)\u201d%]?\.( [A-Z]|$)", s):
                        wrong.append(f"{f.split('/')[-1]}:{n}: {s[:80]}")
    # round 141: and code that adds a full stop while drawing (round 106 did, on every row, so the texts alone looked right)
    for f in sorted(glob.glob("app/src/main/java/com/nuvio/tv/**/*.kt", recursive=True)):
        for n, line in enumerate(open(f, encoding="utf-8"), 1):
            if "/ui/screens/settings/" in f and re.search(r'\}\."|\+ *"\."|\$\w+\."|append\(.\..\)', line) or re.search(r"fun \w*(fullStop|Stop106)\b", line):
                wrong.append(f"{f.split('/')[-1]}:{n} adds a full stop: {line.strip()[:80]}")
    print("wording up to date" if not wrong else "No full stops in Settings texts (use \" \u00b7 \"):\n  " + "\n  ".join(wrong))
    sys.exit(1 if wrong else 0)
import os
os.makedirs(os.path.dirname(OUT), exist_ok=True)
open(OUT, "w", encoding="utf-8").write(out)
print(len(rows), "texts")
