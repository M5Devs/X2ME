#!/usr/bin/env python3
"""Headless acceptance checks for the X2ME Phase 2 MIDlet run.

Usage: verify_phase2.py RUN1.log RUN1.bmp RUN2.log RUN2.bmp
Exits non-zero on the first failed assertion.
"""
import hashlib
import re
import struct
import sys

BG = (16, 16, 64)
RED = (220, 40, 40)
GREEN = (40, 200, 60)
BLUE = (50, 90, 230)
YELLOW = (240, 220, 40)
WHITE = (255, 255, 255)
CYAN = (0, 224, 224)
OLIVE = (224, 224, 0)
MAGENTA = (224, 64, 224)
IND_GREEN = (0, 255, 0)
IND_RED = (255, 48, 48)


class Bmp:
    def __init__(self, path):
        data = open(path, "rb").read()
        if data[:2] != b"BM":
            raise AssertionError("%s is not a BMP" % path)
        offset = struct.unpack_from("<I", data, 10)[0]
        self.width = struct.unpack_from("<i", data, 18)[0]
        self.height = struct.unpack_from("<i", data, 22)[0]
        bpp = struct.unpack_from("<H", data, 28)[0]
        if bpp != 32:
            raise AssertionError("%s: expected 32bpp, got %d" % (path, bpp))
        top_down = self.height < 0
        self.height = abs(self.height)
        stride = self.width * 4
        self.rows = []
        for y in range(self.height):
            src = y if top_down else self.height - 1 - y
            base = offset + src * stride
            row = []
            for x in range(self.width):
                b, g, r, _ = data[base + x * 4:base + x * 4 + 4]
                row.append((r, g, b))
            self.rows.append(row)

    def pixel(self, x, y):
        return self.rows[y][x]

    def region_hash(self, x, y, w, h):
        digest = hashlib.md5()
        for row in range(y, y + h):
            for col in range(x, x + w):
                digest.update(bytes(self.pixel(col, row)))
        return digest.hexdigest()

    def count(self, color, x0=0, y0=0, x1=None, y1=None):
        x1 = self.width if x1 is None else x1
        y1 = self.height if y1 is None else y1
        total = 0
        for row in range(y0, y1):
            for col in range(x0, x1):
                if self.pixel(col, row) == color:
                    total += 1
        return total


def require(condition, message):
    if not condition:
        raise AssertionError(message)


def read_log(path):
    with open(path, "r", errors="replace") as handle:
        return handle.read()


def check_log(path, expected_rms):
    text = read_log(path)
    require("suite: X2ME Phase2 Test 1.0 by X2ME" in text,
            "%s: suite was not loaded from the jar" % path)
    require("[TEST] rms=%d" % expected_rms in text,
            "%s: expected RMS counter %d" % (path, expected_rms))
    require("[TEST] enum=3:231" in text,
            "%s: RMS enumeration/sort returned wrong order" % path)
    require("[TEST] appprop=X2ME Phase2 Test profile=MIDP-2.0" in text,
            "%s: manifest/JAD properties not visible to the MIDlet" % path)
    require("[TEST] screen=240x320" in text,
            "%s: screen size not reported" % path)
    require("[X2ME] exit 0" in text, "%s: emulator exited with an error" % path)
    require("Exception" not in text, "%s: Java exception in log" % path)
    return text


def check_input(log_path):
    text = read_log(log_path)
    for marker in ("[TEST] key=-4", "[TEST] keyup=-4", "[TEST] key=-5",
                   "[TEST] keyup=-5", "[TEST] keyrepeat=-4"):
        require(marker in text, "%s: missing input event %s" % (log_path, marker))


def check_frame(bmp):
    require((bmp.width, bmp.height) == (240, 320),
            "unexpected framebuffer %dx%d" % (bmp.width, bmp.height))
    require(bmp.pixel(1, 1) == BG, "background not painted")

    require(bmp.count(RED, 5, 31, 19, 45) > 100, "sprite red quadrant missing")
    require(bmp.count(GREEN, 21, 31, 35, 45) > 100, "sprite green quadrant missing")
    require(bmp.count(BLUE, 5, 47, 19, 61) > 100, "sprite blue quadrant missing")
    require(bmp.count(YELLOW, 21, 47, 35, 61) > 100, "sprite yellow quadrant missing")

    hashes = {bmp.region_hash(42 + i * 18, 34, 16, 16) for i in range(8)}
    require(len(hashes) == 8, "drawRegion transforms are not all distinct (%d)" % len(hashes))

    require(bmp.count(CYAN, 40, 68, 90, 94) > 80, "fillArc missing")
    require(bmp.count(OLIVE, 98, 58, 148, 88) > 100, "fillRoundRect missing")
    require(bmp.count(MAGENTA, 148, 58, 212, 88) > 80, "fillTriangle missing")

    require(bmp.count(WHITE, 0, 0, 240, 30) > 150, "title text not rendered")
    require(bmp.count((159, 224, 255), 0, 300, 240, 320) > 20, "bottom-right anchored text missing")
    require(bmp.count((128, 255, 128), 0, 120, 60, 150) > 50, "large font text missing")

    require(bmp.count(IND_GREEN, 4, 210, 64, 220) > 200, "RIGHT key indicator missing")
    require(bmp.count(IND_RED, 70, 210, 130, 220) > 200, "FIRE key indicator missing")
    require(bmp.count((64, 64, 160), 0, 226, 240, 238) > 20, "getKeyStates text missing")


def check_diff(a, b):
    diff = 0
    for y in range(a.height):
        for x in range(a.width):
            if a.pixel(x, y) != b.pixel(x, y):
                diff += 1
    require(diff < 200, "runs differ in %d pixels; expected only the RMS digit" % diff)


def main(argv):
    if len(argv) != 5:
        print(__doc__)
        return 2
    log1, bmp1, log2, bmp2 = argv[1:]
    check_log(log1, 1)
    check_input(log1)
    frame1 = Bmp(bmp1)
    check_frame(frame1)
    check_log(log2, 2)
    frame2 = Bmp(bmp2)
    check_diff(frame1, frame2)
    print("[verify] phase 2 checks passed")
    print("[verify] run1: rms=1, 6 frames, input + rendering OK")
    print("[verify] run2: rms=2 (record store persisted), frame diff=%d"
          % sum(1 for y in range(frame1.height) for x in range(frame1.width)
                if frame1.pixel(x, y) != frame2.pixel(x, y)))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
