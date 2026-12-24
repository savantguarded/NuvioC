#!/usr/bin/env python3
"""Nuvio C round 118: lists the largest functions of an APK. Android never compiles one of more than 10,000 code units, so a
screen drawn by such a function stays slow on every device. Names are shortened by R8; the texts used inside tell which it is.

python3 scripts/nuvio-c-dex-sizes.py app.apk     (in CI: a warning, never a failed build)
"""
import re
import struct
import sys
import zipfile

LIMIT = 10_000
SHOW = 7_000


def uleb(b, o):
    r = s = 0
    while True:
        c = b[o]
        o += 1
        r |= (c & 127) << s
        s += 7
        if c < 128:
            return r, o


def large(apk):
    z = zipfile.ZipFile(apk)
    for name in z.namelist():
        if not re.fullmatch(r"classes\d*\.dex", name):
            continue
        b = z.read(name)

        def u(o):
            return struct.unpack_from("<I", b, o)[0]

        strings, count, types, methods, classes, at = u(60), u(56), u(68), u(92), u(96), u(100)

        def text(i):
            _, o = uleb(b, u(strings + 4 * i))
            return b[o:b.index(0, o)].decode("utf8", "replace")

        for c in range(classes):
            data = u(at + 32 * c + 24)
            if not data:
                continue
            o, sizes = data, []
            for _ in range(4):
                n, o = uleb(b, o)
                sizes.append(n)
            for _ in range(sizes[0] + sizes[1]):
                _, o = uleb(b, o)
                _, o = uleb(b, o)
            for n in sizes[2:]:
                m = 0
                for _ in range(n):
                    d, o = uleb(b, o)
                    m += d
                    _, o = uleb(b, o)
                    code, o = uleb(b, o)
                    size = u(code + 12) if code else 0
                    if size < SHOW:
                        continue
                    cls, _, nm = struct.unpack_from("<HHI", b, methods + 8 * m)
                    ins = struct.unpack_from("<%dH" % size, b, code + 16)
                    said = {text(ins[i + 1]) for i in range(size - 1) if ins[i] & 0xFF == 0x1A and ins[i + 1] < count}
                    said = sorted((s for s in said if re.fullmatch(r"[\w :,.=()-]{8,40}", s)), key=len, reverse=True)[:6]
                    yield size, text(u(types + 4 * cls)), text(nm), said


for size, cls, nm, said in sorted(large(sys.argv[1]), reverse=True):
    mark = "::warning::too large to be compiled: " if size > LIMIT else ""
    print(f"{mark}{size} {cls} {nm} {said}")
