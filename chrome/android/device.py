"""Bounded ADB UI evidence helper; uses only Python's standard library.

Run against a dedicated test device. Does not authenticate, clear app data, or
install APKs. Evidence can contain page/account data: review before publishing.
"""
import argparse
import json
import re
import subprocess
import xml.etree.ElementTree as ET
from pathlib import Path


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--adb", default="adb")
    parser.add_argument("--serial", required=True)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--package", default="app.matthew.chrome.test")
    parser.add_argument("--tap", help="Exact visible text or content description")
    parser.add_argument("--long-press", action="store_true")
    parser.add_argument("--launch", action="store_true")
    parser.add_argument("--url", help="Open a test URL in the selected package")
    args = parser.parse_args()
    if not re.fullmatch(r"[A-Za-z][A-Za-z0-9_]*(?:\.[A-Za-z][A-Za-z0-9_]*)+", args.package):
        parser.error("Invalid Android package name")
    if args.long_press and not args.tap:
        parser.error("--long-press requires --tap")
    args.out.mkdir(parents=True, exist_ok=False)

    def adb(*command, binary=False):
        result = subprocess.run([args.adb, "-s", args.serial, *command],
                                capture_output=True, timeout=60)
        if result.returncode:
            raise RuntimeError(f"ADB exited {result.returncode}: " +
                               (result.stdout + result.stderr).decode(errors="replace"))
        return result.stdout if binary else result.stdout.decode(errors="replace")

    def snapshot(name):
        remote = "/sdcard/morphe-acceptance.xml"
        adb("shell", "rm", "-f", remote)
        for _ in range(3):
            output = adb("shell", "uiautomator", "dump", remote)
            if "UI hierchary dumped to:" in output:
                break
        else:
            raise RuntimeError("UI unavailable after three bounded attempts: " + output)
        xml = adb("exec-out", "cat", remote)
        (args.out / (name + ".xml")).write_text(xml, encoding="utf-8")
        (args.out / (name + ".png")).write_bytes(adb("exec-out", "screencap", "-p", binary=True))
        nodes = [dict(node.attrib) for node in ET.fromstring(xml).iter("node")]
        return nodes

    if args.launch:
        adb("shell", "am", "start", "-W", "-n", args.package + "/com.google.android.apps.chrome.Main")
    if args.url:
        if not args.url.startswith(("https://", "http://")) or not re.fullmatch(r"[A-Za-z0-9:/._?=%+~-]+", args.url):
            raise ValueError("Use a simple HTTP(S) test URL without shell metacharacters")
        adb("shell", "am", "start", "-W", "-a", "android.intent.action.VIEW",
            "-d", args.url, "-p", args.package)
    nodes = snapshot("before")
    if args.tap:
        matches = [n for n in nodes if n.get("package") == args.package and
                   args.tap in (n.get("text"), n.get("content-desc")) and n.get("enabled") == "true"]
        if len(matches) != 1:
            raise RuntimeError(f"Expected one enabled {args.tap!r} node, got {len(matches)}")
        bounds = re.fullmatch(r"\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]", matches[0]["bounds"])
        if bounds is None:
            raise RuntimeError("Invalid UI bounds")
        x1, y1, x2, y2 = map(int, bounds.groups())
        if x1 < 0 or y1 < 0 or x2 <= x1 or y2 <= y1:
            raise RuntimeError("UI target has empty or negative bounds")
        x, y = str((x1 + x2) // 2), str((y1 + y2) // 2)
        if args.long_press:
            adb("shell", "input", "swipe", x, y, x, y, "1000")
        else:
            adb("shell", "input", "tap", x, y)
        nodes = snapshot("after")
    for name, command in {
        "crash.txt": ("logcat", "-b", "crash", "-d", "-t", "400"),
        "exit-info.txt": ("shell", "dumpsys", "activity", "exit-info", args.package),
        "package.txt": ("shell", "dumpsys", "package", args.package),
        "fingerprint.txt": ("shell", "getprop", "ro.build.fingerprint"),
    }.items():
        (args.out / name).write_text(adb(*command), encoding="utf-8")
    visible = [{k: n.get(k, "") for k in ("text", "content-desc", "checked", "enabled", "bounds")}
               for n in nodes if n.get("text") or n.get("content-desc")]
    (args.out / "visible.json").write_text(json.dumps(visible, indent=2), encoding="utf-8")
    print(json.dumps(visible))


if __name__ == "__main__":
    main()
