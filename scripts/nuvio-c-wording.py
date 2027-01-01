#!/usr/bin/env python3
"""Nuvio C round 106: one wording for official's English texts, "add-on" and "show", as in ours.

Official writes "addon" and "series". Editing its strings.xml would clash on every merge, so the changed texts live in the
"full" build's own file, which wins over the main one. Run after an upstream merge: python3 scripts/nuvio-c-wording.py
With --check it only says whether the file is up to date (exit 1 when not).
"""
import glob
import re
import sys

# Settings texts have no full stop at their end (owner's rule, 2027-01-01: all of them, also of two sentences and messages).
PAGES = ["settings", "addon", "plugin", "account"]
ALSO = re.compile(r"(settings|collections|experience_mode|profile_copy_settings)_")
# Left alone: licence texts, the sample subtitle, and parts that are joined to another sentence on screen.
KEEP = re.compile(r"licenses_attributions_\w+_body$|sub_preview_text$|playback_cache_info_|nuvio_c_concierge_set_test_bad$|nuvio_c_skip113_credit_")


def no_stop(name, t):
    if name not in in_settings and not ALSO.match(name) or KEEP.match(name):
        return t
    t = t.rstrip()
    return t[:-1] if t.endswith(".") and not t.endswith("..") else t


SRC = "app/src/main/res/values/strings.xml"
OUT = "app/src/full/res/values/nuvio_c_wording.xml"
SHOWS = {
    "type_series": "Show", "type_series_plural": "Shows", "nav_series": "Shows", "search_placeholder": "Search movies &amp; shows",
}
# Round 139: no ending marker decides any more.
TEXTS = {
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
        if no_stop(name, value) != value:
            rows.append(f'    <string name="{name}"{attrs}>{no_stop(name, value)}</string>')
        continue
    new = TEXTS.get(name) or SHOWS.get(name, value)
    if name in PHRASES:
        new = new.replace(*PHRASES[name])
    new = re.sub(r"\b([Aa])ddon(s?)\b(?![/_]|\.\w)", r"\1dd-on\2", new)
    if new.rstrip().endswith("."):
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
    print("wording up to date" if same else "wording file is old: run python3 scripts/nuvio-c-wording.py")
    sys.exit(0 if same else 1)
import os
os.makedirs(os.path.dirname(OUT), exist_ok=True)
open(OUT, "w", encoding="utf-8").write(out)
print(len(rows), "texts")
