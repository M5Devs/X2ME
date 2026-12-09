#!/usr/bin/env python3
"""Headless acceptance checks for the X2ME Phase 3 run.

Usage: verify_phase3.py ROOT
Reads build/phase3-*.log and build/phase3-*.bmp. Exits non-zero on the first
failed assertion.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from verify_phase2 import Bmp, require  # noqa: E402


def read(root, name):
    path = os.path.join(root, "build", name)
    with open(path, "r", errors="replace") as handle:
        return handle.read()


def no_error(name, text):
    require("Exception" not in text, "%s: Java exception in log" % name)
    require("UnsatisfiedLinkError" not in text,
            "%s: native binding missing" % name)
    require("[X2ME] exit 0" in text, "%s: emulator did not exit cleanly" % name)
    require("[X2ME] frames=" in text, "%s: frame loop did not run" % name)


def check_audio(root):
    text = read(root, "phase3-audio.log")
    no_error("audio", text)
    for key in ("microedition.platform=X2ME", "microedition.locale=en-US",
                "microedition.encoding=UTF-8", "microedition.profiles=MIDP-2.0",
                "microedition.configuration=CLDC-1.1"):
        require("[TEST] prop." + key in text, "audio: missing system property " + key)
    require("[TEST] tone=ok" in text, "audio: Manager.playTone failed")
    require("[TEST] wav-state=300" in text, "audio: WAV did not prefetch")
    require("[TEST] wav-duration=120" in text, "audio: WAV duration is wrong")
    for event in ("started", "stopped", "closed"):
        require("[TEST] audio-event=" + event in text,
                "audio: missing PlayerListener " + event)
    require("[TEST] wav-started=400" in text, "audio: WAV did not start")
    require("[TEST] wav-stopped=300" in text, "audio: WAV did not stop")
    require("[TEST] wav-closed=500" in text, "audio: WAV did not close")
    require("[TEST] midi-started=400" in text, "audio: MIDI did not start")
    require("[TEST] midi=ok" in text, "audio: MIDI lifecycle failed")
    require("[TEST] nokia-sound-state=0" in text,
            "audio: Nokia Sound did not enter SOUND_PLAYING")
    require("[TEST] nokia-sound=ok" in text, "audio: Nokia Sound failed")
    require("[TEST] tone-seq=ok" in text, "audio: tone sequence failed")
    require("[TEST] unsupported=ok" in text, "audio: unsupported format was not silent")
    require("Mixer 22050" in text or "mixer 22050" in text,
            "audio: SDL mixer was not initialised")


def check_list(root):
    text = read(root, "phase3-list.log")
    no_error("list", text)
    require("[TEST] list-exclusive=1" in text, "list: EXCLUSIVE selection failed")
    require("[TEST] list-multiple=true,false,true" in text, "list: MULTIPLE flags failed")
    require("[TEST] list-implicit=1" in text, "list: IMPLICIT selection failed")
    require("[TEST] list-cmd=Open selected=2" in text,
            "list: FIRE did not select Gamma/Open")
    require("[TEST] list-cmd=Quit selected=2" in text,
            "list: softkey command menu did not fire Quit")

    menu = Bmp(os.path.join(root, "build", "phase3-list-menu.bmp"))
    require(menu.count((48, 80, 160)) > 200, "list: highlight/menu blue missing")
    require(menu.count((255, 255, 255), 20, 130, 220, 210) > 2000,
            "list: command menu panel missing")
    require(menu.count((232, 232, 232)) > 1000, "list: widget background missing")


def check_form(root):
    text = read(root, "phase3-form.log")
    no_error("form", text)
    require("[TEST] form-shown items=6" in text, "form: items not appended")
    require("[TEST] form-gauge-changed=6" in text,
            "form: Gauge/ItemStateListener did not fire")
    require("[TEST] form-choice-changed=0" in text,
            "form: ChoiceGroup/ItemStateListener did not fire")
    require("[TEST] form-cmd=Back gauge=6 choice=0 text=abAB" in text,
            "form: focus, text editing or softkey command failed")

    bmp = Bmp(os.path.join(root, "build", "phase3-form.bmp"))
    require(bmp.count((48, 80, 160)) > 200, "form: focused item/softbar blue missing")
    require(bmp.count((64, 128, 192)) > 30, "form: Gauge fill missing")
    require(bmp.count((48, 128, 192)) > 20, "form: ImageItem icon missing")


def check_alert(root):
    shot = read(root, "phase3-alert.log")
    no_error("alert", shot)
    require("[TEST] alert-shown timeout=300" in shot, "alert: timeout not set")
    require("[audio] playTone" in shot, "alert: AlertType sound did not play")

    returned = read(root, "phase3-alert-return.log")
    no_error("alert-return", returned)
    require("[TEST] alert-return=yes" in returned,
            "alert: timed alert did not return to the next screen")

    bmp = Bmp(os.path.join(root, "build", "phase3-alert.bmp"))
    require(bmp.count((48, 80, 160), 0, 14, 240, 34) > 300,
            "alert: type header not painted")
    require(bmp.count((0, 0, 0), 0, 34, 240, 70) > 40,
            "alert: message text not painted")


def check_canvas(root):
    text = read(root, "phase3-canvas.log")
    no_error("canvas", text)
    require("[TEST] fullcanvas=240x320 full=true" in text,
            "canvas: FullCanvas size/fullscreen mode wrong")
    require("[TEST] nokia-vibra=true" in text, "canvas: DeviceControl failed")
    require("[nokia] setLights" in text, "canvas: DeviceControl.setLights failed")
    for key in (-5, -6, -7, -1, -2, -3, -4):
        require("[TEST] canvas-key=%d" % key in text,
                "canvas: key %d not delivered" % key)
    require("[TEST] canvas-keyup=-5" in text, "canvas: keyReleased not delivered")

    bmp = Bmp(os.path.join(root, "build", "phase3-canvas.bmp"))
    require(bmp.count((0, 192, 0)) > 500, "canvas: fillPolygon missing")
    require(bmp.count((192, 0, 0)) > 200, "canvas: fillTriangle missing")
    require(bmp.count((255, 255, 0)) > 80, "canvas: drawTriangle missing")
    require(bmp.count((255, 255, 255)) > 30, "canvas: DirectGraphics text missing")


def check_net(root):
    text = read(root, "phase3-net.log")
    no_error("net", text)
    require("[TEST] net-url=http://127.0.0.1:" in text,
            "net: test URL was not passed through the JAD")
    require("[TEST] net-code=200" in text,
            "net: HTTP response code was not 200")
    require("[TEST] net-body=hello-x2me" in text,
            "net: HTTP body was not read through Connector/HttpConnection")


def check_text(root):
    text = read(root, "phase3-text.log")
    no_error("text", text)
    require("[TEST] textbox-shown=Hi" in text, "textbox: initial text wrong")
    require("[TEST] textbox-cmd=Back text=HiAB  caret=5" in text,
            "textbox: characters, space, backspace or softkey failed")
    bmp = Bmp(os.path.join(root, "build", "phase3-text.bmp"))
    require(bmp.count((48, 80, 160)) > 100, "textbox: softbar/command text missing")


def main(argv):
    if len(argv) != 2:
        print(__doc__)
        return 2
    root = argv[1]
    check_audio(root)
    check_list(root)
    check_form(root)
    check_alert(root)
    check_canvas(root)
    check_text(root)
    check_net(root)
    print("[verify] phase 3 checks passed")
    print("[verify] audio: tone + WAV + MIDI + tone-sequence + silent unknown format")
    print("[verify] LCDUI: List/Form/Gauge/ChoiceGroup/TextField/TextBox/Alert + softkey menu")
    print("[verify] Nokia: FullCanvas + DirectGraphics polygons/pixels + DeviceControl")
    print("[verify] network: Connector/HttpConnection GET against a local test server")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
