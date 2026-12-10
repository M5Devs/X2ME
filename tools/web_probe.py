#!/usr/bin/env python3
"""Drive a headless Chromium over CDP to check a running X2ME web bundle.

Starts chromium, loads the page, waits, then prints the browser console, the
page's own console pane (#log) and the result of an optional JS expression.
Optionally saves a screenshot. Exits non-zero if the page reported an error or
the expected text never showed up.

    python3 tools/web_probe.py 'http://127.0.0.1:12000/?jar=jars/2048.jar' \
        --wait 8 --expect 'suite: 2048' --js 'document.getElementById("log").textContent'
"""

import argparse
import base64
import json
import os
import shutil
import subprocess
import sys
import tempfile
import time
import urllib.request

import websocket


def find_browser():
    for name in ("chromium", "chromium-browser", "google-chrome", "google-chrome-stable"):
        path = shutil.which(name)
        if path:
            return path
    raise SystemExit("error: no chromium/google-chrome on PATH")


def free_port():
    import socket
    with socket.socket() as s:
        s.bind(("127.0.0.1", 0))
        return s.getsockname()[1]


class Session:
    def __init__(self, url, width, height, host_map=None):
        self.port = free_port()
        self.profile = tempfile.mkdtemp(prefix="x2me-web-probe-")
        self.proc = subprocess.Popen(
            [find_browser(), "--headless=new", "--no-sandbox", "--disable-dev-shm-usage",
             "--hide-scrollbars", "--mute-audio", "--use-angle=swiftshader",
             "--enable-unsafe-swiftshader", "--window-size=%d,%d" % (width, height),
             "--remote-debugging-port=%d" % self.port,
             "--user-data-dir=%s" % self.profile]
            + (["--host-resolver-rules=" + ",".join("MAP %s %s" % (h, ip) for h, ip in host_map)]
               if host_map else [])
            + [url],
            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        self.ws = websocket.create_connection(self.target(), timeout=30)
        self.next_id = 0
        self.console = []
        self.send("Runtime.enable")
        self.send("Log.enable")

    def target(self):
        deadline = time.time() + 30
        while time.time() < deadline:
            try:
                pages = json.load(urllib.request.urlopen(
                    "http://127.0.0.1:%d/json/list" % self.port, timeout=1))
                for page in pages:
                    if page.get("type") == "page" and page.get("webSocketDebuggerUrl"):
                        return page["webSocketDebuggerUrl"]
            except Exception:
                pass
            time.sleep(0.2)
        raise SystemExit("error: chromium did not expose a page target")

    def send(self, method, **params):
        self.next_id += 1
        self.ws.send(json.dumps({"id": self.next_id, "method": method, "params": params}))
        while True:
            msg = json.loads(self.ws.recv())
            if msg.get("method") == "Runtime.consoleAPICalled":
                text = " ".join(str(a.get("value", a.get("description", "")))
                                for a in msg["params"].get("args", []))
                self.console.append("[console.%s] %s" % (msg["params"]["type"], text))
            elif msg.get("method") == "Log.entryAdded":
                entry = msg["params"]["entry"]
                self.console.append("[%s] %s" % (entry.get("level"), entry.get("text")))
            elif msg.get("id") == self.next_id:
                if "error" in msg:
                    raise SystemExit("error: %s -> %s" % (method, msg["error"]))
                return msg.get("result", {})

    def evaluate(self, expression):
        result = self.send("Runtime.evaluate", expression=expression,
                           returnByValue=True, awaitPromise=True)
        if "exceptionDetails" in result:
            return "<exception: %s>" % result["exceptionDetails"].get("text")
        return result.get("result", {}).get("value")

    def screenshot(self, path):
        data = self.send("Page.captureScreenshot", format="png")["data"]
        with open(path, "wb") as handle:
            handle.write(base64.b64decode(data))

    def close(self):
        try:
            self.ws.close()
        finally:
            self.proc.terminate()
            try:
                self.proc.wait(timeout=10)
            except subprocess.TimeoutExpired:
                self.proc.kill()
            shutil.rmtree(self.profile, ignore_errors=True)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("url")
    parser.add_argument("--wait", type=float, default=8.0, help="seconds to let the page run")
    parser.add_argument("--js", action="append", default=[], help="expression to evaluate (repeatable)")
    parser.add_argument("--expect", action="append", default=[], help="text that must appear in the console pane")
    parser.add_argument("--screenshot")
    parser.add_argument("--size", default="1000x900")
    parser.add_argument("--map", action="append", default=[], metavar="HOST:IP",
                        help="resolve HOST to IP (tunnels the sandbox DNS cannot see)")
    args = parser.parse_args()

    width, height = (int(part) for part in args.size.split("x"))
    host_map = [tuple(item.split(":", 1)) for item in args.map]
    session = Session(args.url, width, height, host_map)
    try:
        time.sleep(args.wait)
        for expr in args.js:
            print("[js] %s\n%s" % (expr, session.evaluate(expr)))
        pane = session.evaluate("document.getElementById('log').textContent") or ""
        if session.console:
            print("\n".join(session.console))
        print("--- page console ---")
        print(pane)
        if args.screenshot:
            session.screenshot(args.screenshot)
            print("--- screenshot: %s" % args.screenshot)
        missing = [needle for needle in args.expect if needle not in pane and needle not in "\n".join(session.console)]
        if missing:
            print("FAIL: missing %r" % (missing,), file=sys.stderr)
            return 1
        # [err] carries stderr, which includes the VM's own [INFO] chatter;
        # only real failures should fail the probe.
        errors = [line for line in pane.splitlines()
                  if line.startswith("[err]") and "[INFO]" not in line]
        if errors:
            print("FAIL: page logged errors: %r" % (errors[:5],), file=sys.stderr)
            return 1
        print("OK")
        return 0
    finally:
        session.close()


if __name__ == "__main__":
    sys.exit(main())
