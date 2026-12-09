#!/usr/bin/env python3
"""Phase 4 acceptance checks: M3G, Mascot Capsule, touch input, JSR-75, GLES2."""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from verify_phase2 import Bmp, require, read_log  # noqa: E402


def check_m3g(build):
    text = read_log(os.path.join(build, "phase4-m3g.log"))
    for marker in ("[TEST] m3g-props=x2me-portable", "[TEST] m3g-camera=50",
                   "[TEST] m3g-mesh=1 vertices=8", "[TEST] m3g-render=ok"):
        require(marker in text, "M3G log missing %s" % marker)
    require("[X2ME] exit 0" in text, "M3G run did not exit cleanly")
    bmp = Bmp(os.path.join(build, "phase4-m3g.bmp"))
    require((bmp.width, bmp.height) == (240, 320), "M3G screenshot has wrong size")
    for color, minimum in (((255, 0, 0), 1000), ((0, 255, 0), 1000),
                           ((0, 0, 255), 1000), ((255, 255, 0), 1000),
                           ((16, 24, 48), 1000)):
        count = bmp.count(color)
        require(count >= minimum,
                "M3G screenshot missing textured color %s (count=%d)" % (color, count))


def check_mascot(build):
    text = read_log(os.path.join(build, "phase4-mascot.log"))
    require("[TEST] mascot-figure=ok" in text, "Mascot log missing figure marker")
    require("[X2ME] exit 0" in text, "Mascot run did not exit cleanly")
    bmp = Bmp(os.path.join(build, "phase4-mascot.bmp"))
    require(bmp.count((224, 32, 32)) > 10000,
            "Mascot screenshot did not contain the filled figure")
    require(bmp.count((0, 0, 0)) > 1000,
            "Mascot screenshot lost the surrounding background")


def check_touch(build):
    text = read_log(os.path.join(build, "phase4-touch.log"))
    for marker in ("[TEST] pointer-events=true motion=true",
                   "[TEST] pointer-down=40,60", "[TEST] pointer-move=80,120",
                   "[TEST] pointer-up=80,120", "[TEST] touch-render=ok"):
        require(marker in text, "Touch log missing %s" % marker)
    bmp = Bmp(os.path.join(build, "phase4-touch.bmp"))
    require(bmp.count((255, 128, 0)) >= 90,
            "Touch screenshot did not show the dragged pointer marker")


def check_file(build):
    text = read_log(os.path.join(build, "phase4-file.log"))
    for marker in ("[TEST] file-size=17", "[TEST] file-read=hello-x2me-file",
                   "[TEST] file-list=test.txt", "[TEST] file-list-count=1",
                   "[TEST] file-root=file:///", "[TEST] file=ok"):
        require(marker in text, "FileConnection log missing %s" % marker)
    require("[X2ME] exit 0" in text, "FileConnection run did not exit cleanly")


def check_gl(build):
    text = read_log(os.path.join(build, "phase4-gl.log"))
    require("[TEST] gles2-available=true" in text, "GLES2 backend was not compiled in")
    require("[TEST] gles2-smoke=1" in text, "GLES2 shader smoke render failed")
    require("[TEST] gles2-colored=" in text, "GLES2 smoke output was empty")
    require("[X2ME] exit 0" in text, "GLES2 run did not exit cleanly")


def main():
    build = sys.argv[1] if len(sys.argv) > 1 else "build"
    check_m3g(build)
    check_mascot(build)
    check_touch(build)
    check_file(build)
    check_gl(build)
    print("phase 4 verification: OK (M3G, Mascot, touch, JSR-75, GLES2)")


if __name__ == "__main__":
    main()
