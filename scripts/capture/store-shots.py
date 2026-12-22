"""Takes RapidRead's Play Store screenshots on one emulator (RR-T48), resized to each shape Play asks for.

  python scripts/capture/store-shots.py [--avd NAME] [--only phone,tablet10] [--keep-emulator]

It installs the debug APK (`gradlew :app:assembleDebug` first), fills the library with three public-domain books
and writes fastlane/metadata/android/en-US/images/<slot>/<n>-<screen>[-shape].png as 24-bit PNGs. Look at every
image before publishing it. Needs Pillow and the Android SDK (ANDROID_HOME, or D:/Android/Sdk).
"""
import argparse
import io
import os
import re
import subprocess
import tempfile
import time
import urllib.request
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
SDK = Path(os.environ.get("ANDROID_HOME", "D:/Android/Sdk"))
ADB, EMULATOR = SDK / "platform-tools/adb.exe", SDK / "emulator/emulator.exe"
APK = ROOT / "app/build/outputs/apk/debug/app-debug.apk"
IMAGES = ROOT / "fastlane/metadata/android/en-US/images"
APP = "com.mindattic.rapidread"
SERIAL = "emulator-5584"

# slot, file suffix, width, height, density. Play: phone and tablets 16:9 or 9:16; foldable 1:1, 4:3 and 10:16.
SHAPES = {
    "phone": [("phoneScreenshots", "", 1080, 1920, 400)],
    "tablet7": [("sevenInchScreenshots", "", 1920, 1080, 280)],
    "tablet10": [("tenInchScreenshots", "", 2560, 1440, 320)],
    "foldable": [
        ("foldableScreenshots", "-square", 1840, 1840, 400),
        ("foldableScreenshots", "-unfolded", 2208, 1656, 400),
        ("foldableScreenshots", "-folded", 1080, 1728, 400),
    ],
}
# Play takes at most 8 foldable screenshots.
FOLDABLE = {"1-reader-square", "1-reader-unfolded", "1-reader-folded", "2-reading-unfolded",
            "3-chapters-folded", "4-library-square", "5-settings-unfolded", "6-black-unfolded"}
# Oldest first: the last one opened is the one under "Continue reading". (title, Project Gutenberg number, chapters to skip)
BOOKS = [("The Adventures of Sherlock Holmes", 1661, 3), ("The Time Machine", 35, 6), ("Alice in Wonderland", 11, 7)]
LEFT, RIGHT, SPACE, BACK, KEY_N = 21, 22, 62, 4, 42


def adb(*args, binary=False):
    out = subprocess.run([str(ADB), "-s", SERIAL, *map(str, args)], capture_output=True).stdout
    return out if binary else out.decode("utf-8", "replace")


def shell(cmd):
    return adb("shell", cmd)


def key(code, times=1):
    shell(f"for i in $(seq {times}); do input keyevent {code}; done" if times > 1 else f"input keyevent {code}")


def nodes():
    """(text or description, centre) of everything on screen."""
    shell("uiautomator dump /sdcard/ui.xml")
    xml = shell("cat /sdcard/ui.xml")
    found = []
    for node in re.findall(r"<node [^>]*>", xml):
        attr = dict(re.findall(r'([\w-]+)="([^"]*)"', node))
        x0, y0, x1, y1 = map(int, re.findall(r"\d+", attr.get("bounds", "0 0 0 0")))
        found.append((attr.get("text") or attr.get("content-desc") or "", ((x0 + x1) // 2, (y0 + y1) // 2)))
    return found


def tap(label, size, scrolls=0):
    """Taps the first thing starting with [label], scrolling down up to [scrolls] times to find it."""
    for attempt in range(scrolls + 1):
        hit = next((c for t, c in nodes() if t.startswith(label)), None)
        if hit:
            shell(f"input tap {hit[0]} {hit[1]}")
            time.sleep(1.5)
            return
        w, h = size
        shell(f"input swipe {w // 2} {h * 3 // 4} {w // 2} {h * 2 // 5} 300")
        time.sleep(0.6)
    raise SystemExit(f"'{label}' is not on screen: {[t for t, _ in nodes() if t][:40]}")


def book(number):
    """The book without the header and licence that wrap it, which name a trademark."""
    with urllib.request.urlopen(f"https://www.gutenberg.org/cache/epub/{number}/pg{number}.txt", timeout=60) as r:
        text = r.read().decode("utf-8-sig").replace("\r\n", "\n")
    return re.search(r"\*\*\* START OF.*?\*\*\*\n(.*?)\*\*\* END OF", text, re.S).group(1)


def open_book(title):
    uri = f"file:///data/data/{APP}/files/shots/{title.replace(' ', '%20')}.txt"
    for _ in range(3):  # a freshly booted emulator can drop a launch
        shell(f"am start -W -a android.intent.action.VIEW -d '{uri}' -t text/plain -n {APP}/.MainActivity")
        if wait_for("Reader", fail=False):
            return
    raise SystemExit(f"'{title}' did not open: {[t for t, _ in nodes() if t][:40]}")


def wait_for(label, fail=True):
    for _ in range(20):
        if any(t.startswith(label) for t, _ in nodes()):
            time.sleep(1)
            return True
        time.sleep(1)
    if not fail:
        return False
    raise SystemExit(f"'{label}' never appeared: {[t for t, _ in nodes() if t][:40]}")


def shape(w, h, density):
    shell(f"am force-stop {APP}")
    shell(f"wm size {w}x{h}")
    shell(f"wm density {density}")
    time.sleep(4)


def tidy_status_bar(image, density):
    """Leaves only the clock and battery: demo mode adds one more signal icon at every resize."""
    dp = density / 160
    left, bottom = int(image.width * 0.62), int(32 * dp)
    bar = image.crop((left, 0, image.width, bottom))
    background = bar.getpixel((bar.width - 1, 0))
    inked = [any(sum(abs(a - b) for a, b in zip(bar.getpixel((x, y)), background)) > 12 for y in range(bottom)) for x in range(bar.width)]
    battery_end = max((x for x, on in enumerate(inked) if on), default=None)
    if battery_end is None:
        return
    x = battery_end
    while x > 0 and any(inked[max(0, x - int(2 * dp)):x]):
        x -= 1
    image.paste(background, (left, 0, left + x, bottom))


def snap(slot, name, suffix, size, density):
    if slot == "foldableScreenshots" and f"{name}{suffix}" not in FOLDABLE:
        return
    image = Image.open(io.BytesIO(adb("exec-out", "screencap", "-p", binary=True))).convert("RGB")
    if image.size != size:
        raise SystemExit(f"{name}{suffix}: screen is {image.size}, wanted {size}")
    tidy_status_bar(image, density)
    folder = IMAGES / slot
    folder.mkdir(parents=True, exist_ok=True)
    image.save(folder / f"{name}{suffix}.png", optimize=True)
    print(f"  {slot}/{name}{suffix}.png", flush=True)


def demo_status_bar():
    shell("settings put global sysui_demo_allowed 1")
    for extra in ("enter", "clock -e hhmm 1047", "battery -e level 100 -e plugged false",
                  "network -e mobile hide", "notifications -e visible false"):
        shell(f"am broadcast -a com.android.systemui.demo -e command {extra}")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--avd", default="trekui_pixel_7_api36")
    parser.add_argument("--only", default=",".join(SHAPES))
    parser.add_argument("--keep-emulator", action="store_true")
    args = parser.parse_args()
    shapes = [s for name in args.only.split(",") for s in SHAPES[name]]

    if "device" not in adb("get-state"):
        subprocess.Popen([str(EMULATOR), "-avd", args.avd, "-port", SERIAL.split("-")[1], "-no-window", "-no-audio",
                          "-no-snapshot", "-no-boot-anim", "-memory", "2048"], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        for _ in range(150):
            if adb("shell", "getprop sys.boot_completed").strip() == "1":
                break
            time.sleep(2)
        else:
            raise SystemExit("The emulator did not boot.")
        time.sleep(20)  # System UI is still settling after a cold boot
    try:
        adb("install", "-r", APK)
        shell(f"pm clear {APP}")
        shell(f"run-as {APP} mkdir -p files/shots")
        with tempfile.TemporaryDirectory() as tmp:
            for title, number, _ in BOOKS:
                path = Path(tmp) / f"{title}.txt"
                path.write_text(book(number), encoding="utf-8", newline="\n")
                adb("push", path, "/data/local/tmp/book.txt")
                shell(f"chmod 644 /data/local/tmp/book.txt; run-as {APP} cp /data/local/tmp/book.txt 'files/shots/{title}.txt'")
        demo_status_bar()
        shape(*shapes[0][2:])
        for title, _, chapters in BOOKS:
            open_book(title)
            key(KEY_N, chapters)
            key(RIGHT, 24)
            time.sleep(1)
        current = BOOKS[-1][0]

        for slot, suffix, w, h, density in shapes:
            size = (w, h)
            shape(w, h, density)
            demo_status_bar()
            open_book(current)
            snap(slot, "1-reader", suffix, size, density)
            tap_chapter_list(size)
            snap(slot, "3-chapters", suffix, size, density)
            key(BACK)
            time.sleep(1)
            key(SPACE)
            time.sleep(1.5)
            snap(slot, "2-reading", suffix, size, density)
            key(SPACE)
            key(LEFT, 6)
            time.sleep(1)
            key(BACK)
            time.sleep(1.5)
            snap(slot, "4-library", suffix, size, density)
            tap("Settings", size)
            wait_for("Words per minute")
            snap(slot, "5-settings", suffix, size, density)

        tap("Black", (w, h), scrolls=12)
        for slot, suffix, w, h, density in shapes:
            shape(w, h, density)
            demo_status_bar()
            open_book(current)
            snap(slot, "6-black", suffix, (w, h), density)
    finally:
        shell("am broadcast -a com.android.systemui.demo -e command exit; wm size reset; wm density reset")
        if not args.keep_emulator:
            adb("emu", "kill")


def tap_chapter_list(size):
    """The chapter button reads "<title>, 8 of 13 · All chapters", in one node or two."""
    hit = next((c for t, c in nodes() if "All chapters" in t), None)
    if not hit:
        raise SystemExit(f"No chapter bar on screen: {[t for t, _ in nodes() if t][:40]}")
    shell(f"input tap {hit[0]} {hit[1]}")
    time.sleep(1.5)


if __name__ == "__main__":
    main()
