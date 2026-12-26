# -*- coding: utf-8 -*-
"""Tiny adb UI driver for manual QA of «МоеМеню» on a real device.

Usage:
  python tools/ui.py texts
  python tools/ui.py tap "Начать" [--index 0] [--desc]
  python tools/ui.py tapxy 540 2100
  python tools/ui.py swipe up|down
  python tools/ui.py shot 02_onboarding_step1
  python tools/ui.py back
"""
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

sys.stdout.reconfigure(encoding="utf-8")

ROOT = Path(__file__).resolve().parent.parent
ADB = os.environ.get("ADB", r"C:\Users\Home\AppData\Local\Android\Sdk\platform-tools\adb.exe")
DEV = os.environ.get("ANDROID_SERIAL", "192.168.0.18:38661")
SHOTS = ROOT / "screenshots"


def adb(*args, check=False, binary=False):
    cmd = [ADB, "-s", DEV] + list(args)
    res = subprocess.run(cmd, capture_output=True)
    if check and res.returncode != 0:
        raise RuntimeError(res.stderr.decode("utf-8", "replace"))
    return res.stdout if binary else res.stdout.decode("utf-8", "replace")


def dump():
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    data = adb("exec-out", "cat", "/sdcard/ui.xml")
    if not data.strip().startswith("<?xml"):
        time.sleep(0.5)
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
        data = adb("exec-out", "cat", "/sdcard/ui.xml")
    return ET.fromstring(data.encode("utf-8"))


def nodes():
    root = dump()
    result = []
    for node in root.iter("node"):
        bounds = node.get("bounds", "")
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", bounds)
        if not m:
            continue
        x1, y1, x2, y2 = map(int, m.groups())
        result.append(dict(
            text=node.get("text", ""), desc=node.get("content-desc", ""),
            cls=node.get("class", ""), clickable=node.get("clickable", ""),
            cx=(x1 + x2) // 2, cy=(y1 + y2) // 2, x1=x1, y1=y1, x2=x2, y2=y2,
        ))
    return result


def cmd_texts():
    seen = []
    for n in nodes():
        label = n["text"] or n["desc"]
        if not label:
            continue
        key = (label, n["cy"])
        if key in seen:
            continue
        seen.append(key)
        print(f"({n['cx']:4d},{n['cy']:4d}) [{n['x1']},{n['y1']}][{n['x2']},{n['y2']}] {label}")


def cmd_tap(query, index=0, desc=False):
    q = query.lower()
    matches = []
    for n in nodes():
        label = n["desc"] if desc else n["text"]
        if q in label.lower():
            matches.append((label.lower() == q, n))
    # exact matches first, then by vertical position
    matches.sort(key=lambda t: (not t[0], t[1]["cy"]))
    if not matches:
        print("NOT FOUND:", query)
        sys.exit(2)
    if len(matches) > 1:
        print("matches:", [(m[1]["text"] or m[1]["desc"], m[1]["cx"], m[1]["cy"]) for m in matches[:8]])
    n = matches[index][1]
    print(f"tap {query!r} -> ({n['cx']},{n['cy']}) {n['text'] or n['desc']!r}")
    adb("shell", "input", "tap", str(n["cx"]), str(n["cy"]))


def cmd_tapxy(x, y):
    adb("shell", "input", "tap", str(x), str(y))
    print("tap", x, y)


def cmd_swipe(direction):
    if direction == "up":
        adb("shell", "input", "swipe", "540", "1750", "540", "650", "350")
    else:
        adb("shell", "input", "swipe", "540", "750", "540", "1850", "350")
    print("swipe", direction)


def cmd_shot(name):
    SHOTS.mkdir(exist_ok=True)
    path = SHOTS / (name if name.endswith(".png") else name + ".png")
    data = adb("exec-out", "screencap", "-p", binary=True)
    path.write_bytes(data)
    print("saved", path, len(data))


def main():
    args = sys.argv[1:]
    if not args:
        print(__doc__)
        return
    cmd = args[0]
    if cmd == "texts":
        cmd_texts()
    elif cmd == "tap":
        idx = 0
        desc = "--desc" in args
        rest = [a for a in args[1:] if a != "--desc"]
        if "--index" in rest:
            i = rest.index("--index")
            idx = int(rest[i + 1])
            rest = rest[:i] + rest[i + 2:]
        cmd_tap(rest[0], idx, desc)
    elif cmd == "tapxy":
        cmd_tapxy(int(args[1]), int(args[2]))
    elif cmd == "swipe":
        cmd_swipe(args[1])
    elif cmd == "shot":
        cmd_shot(args[1])
    elif cmd == "back":
        adb("shell", "input", "keyevent", "4")
    else:
        print(__doc__)


if __name__ == "__main__":
    main()
