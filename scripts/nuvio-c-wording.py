#!/usr/bin/env python3
"""Nuvio C round 106: one wording for official's English texts, "add-on" and "show", as in ours.

Official writes "addon" and "series". Editing its strings.xml would clash on every merge, so the changed texts live in the
"full" build's own file, which wins over the main one. Run after an upstream merge: python3 scripts/nuvio-c-wording.py
With --check it only says whether the file is up to date (exit 1 when not).
"""
import glob
import re
import sys

# Round 138: in Settings a description of one sentence has no full stop; two or more sentences keep theirs.
PAGES = ["settings", "addon", "plugin"]
DESCRIPTION = re.compile(r"_(sub|subtitle|desc|description|hint|summary)(_|$)")
MORE = re.compile(r"[.!?](\s|\\n)")


def one_sentence(t):
    t = t.rstrip()
    return t.endswith(".") and not t.endswith("..") and not MORE.search(t[:-1])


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

text = open(SRC, encoding="utf-8").read()
code = "".join(open(f, encoding="utf-8").read() for p in PAGES for f in sorted(glob.glob(f"app/src/main/java/com/nuvio/tv/ui/screens/{p}/*.kt")))
in_settings = set(re.findall(r"R\.string\.(\w+)", code))
rows = []
for name, attrs, value in re.findall(r'<string name="([^"]+)"([^>]*)>(.*?)</string>', text, re.S):
    if "translatable" in attrs:
        continue
    new = SHOWS.get(name, value)
    if name in PHRASES:
        new = new.replace(*PHRASES[name])
    new = re.sub(r"\b([Aa])ddon(s?)\b(?![/_]|\.\w)", r"\1dd-on\2", new)
    if name in in_settings and DESCRIPTION.search(name) and one_sentence(new):
        new = new.rstrip()[:-1]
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
