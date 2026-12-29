#!/usr/bin/env python3
"""Nuvio C round 106: one wording for official's English texts, "add-on" and "show", as in ours.

Official writes "addon" and "series". Editing its strings.xml would clash on every merge, so the changed texts live in the
"full" build's own file, which wins over the main one. Run after an upstream merge: python3 scripts/nuvio-c-wording.py
With --check it only says whether the file is up to date (exit 1 when not).
"""
import re
import sys

SRC = "app/src/main/res/values/strings.xml"
OUT = "app/src/full/res/values/nuvio_c_wording.xml"
SHOWS = {
    "type_series": "Show", "type_series_plural": "Shows", "nav_series": "Shows", "search_placeholder": "Search movies &amp; shows",
}
PHRASES = {
    "autoplay_post_play_recommendations_sub": ("movies and series", "movies and shows"),
    "layout_catalog_type_sub": ("Movie/Series", "Movie/Show"),
    "layout_show_premieres_in_cw_sub": ("new series", "new shows"),
    "layout_random_episode_sub": ("any series", "any show"),
}

WORDS = "scripts/nuvio-c-settings-words.txt"  # round 132: every settings row in plain words, one per line: name | text
SETTINGS = dict(tuple(x.strip() for x in line.split(" | ", 1)) for line in open(WORDS, encoding="utf-8") if " | " in line and not line.startswith("#"))

text = open(SRC, encoding="utf-8").read()
rows = []
for name, attrs, value in re.findall(r'<string name="([^"]+)"([^>]*)>(.*?)</string>', text, re.S):
    if "translatable" in attrs:
        continue
    new = SETTINGS.get(name) or SHOWS.get(name, value)
    if name in SETTINGS and sorted(re.findall(r"%\d\$[sd]", new)) != sorted(re.findall(r"%\d\$[sd]", value)):
        sys.exit(f"{name}: the placeholders differ from official's text now: {value}")
    if name in PHRASES:
        new = new.replace(*PHRASES[name])
    new = re.sub(r"\b([Aa])ddon(s?)\b(?![/_]|\.\w)", r"\1dd-on\2", new)
    if new != value:
        rows.append(f'    <string name="{name}"{attrs}>{new}</string>')
gone = [n for n in SETTINGS if f'name="{n}"' not in text]
if gone:
    sys.exit("official no longer has these, take them out of " + WORDS + ": " + ", ".join(gone))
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
