#!/usr/bin/env python3
"""Types bank.tsv on the phone, tap by tap, and reports what the keyboard left in the field.

The debug build must be the selected keyboard and the phone unlocked: `bench.py [es|en]...`
"""
import pathlib
import subprocess
import sys
import time
import xml.etree.ElementTree as ElementTree

ACTIVITY = "io.github.gabialonso.homiboard.debug/helium314.keyboard.CalibrationActivity"
LOCALES = {"es": "es-US", "en": "en-US"}
BATCH = 10
WARM_UP = "a"  # the first tap may be lost while the keyboard loads, so this line is not looked at

# shortcut: key centres of a 1268x2756 portrait screen with number row, measure again for another phone
STEP = 125.4
ROWS = {
    "es": {"qwertyuiop": (69.5, 1910), "asdfghjklñ": (69.5, 2098), "zxcvbnm": (257, 2286)},
    "en": {"qwertyuiop": (69.5, 1910), "asdfghjkl": (132.2, 2098), "zxcvbnm": (257, 2286)},
}
SPACE, ENTER = (696, 2474), (1166, 2474)


def adb(*args):
    return subprocess.run(["adb", *args], check=True, capture_output=True, text=True).stdout


def keys(lang):
    positions = {letter: (x + i * STEP, y) for row, (x, y) in ROWS[lang].items() for i, letter in enumerate(row)}
    positions[" "] = SPACE
    positions["\n"] = ENTER
    return positions


def check_field():
    """Taps must never land anywhere else: stop unless the test field is in front with its keyboard up."""
    state = adb("shell", "dumpsys window | grep mCurrentFocus; dumpsys input_method | grep mInputShown")
    if "CalibrationActivity" not in state or "mInputShown=true" not in state:
        sys.exit("the test field or its keyboard is not in front, stopping")


def type_entries(lang, entries):
    adb("shell", "am", "start", "-W", "--activity-clear-task", "-n", ACTIVITY, "-e", "lang", LOCALES[lang],
        "--ez", "keyboard", "true", "--ez", "incognito", "true")
    time.sleep(5)  # the keyboard has to finish sliding in, taps before that hit the wrong keys
    positions = keys(lang)
    for start in range(0, len(entries), BATCH):
        text = "".join(typed + " \n" for typed, _ in entries[start:start + BATCH])
        if start == 0:
            text = WARM_UP + " \n" + text
        check_field()
        adb("shell", ";".join("input tap %d %d" % positions[c] for c in text))
    time.sleep(1)
    dump = adb("exec-out", "uiautomator", "dump", "/dev/tty")
    root = ElementTree.fromstring(dump[dump.index("<hierarchy"):dump.rindex(">") + 1])
    field = next(node for node in root.iter("node") if node.get("class") == "android.widget.EditText")
    return [line.rstrip(" ") for line in field.get("text").split("\n")[1:]]


def main():
    bank = [line.split("\t") for line in (pathlib.Path(__file__).parent / "bank.tsv").read_text().splitlines()
            if line and not line.startswith("#")]
    totals = {}
    for lang in sys.argv[1:] or ["es", "en"]:
        rows = [row for row in bank if row[0] == lang]
        got = type_entries(lang, [(typed, expected) for _, _, typed, expected in rows])
        if len(got) < len(rows):
            sys.exit(f"the field has {len(got)} lines for {len(rows)} entries, look at the phone")
        for (_, kind, typed, expected), result in zip(rows, got):
            good = result == expected
            done, count = totals.get((lang, kind), (0, 0))
            totals[lang, kind] = done + good, count + 1
            if not good:
                print(f"FAIL {lang} {kind:6} {typed} -> {result} (expected {expected})")
    for (lang, kind), (done, count) in totals.items():
        print(f"{lang} {kind:6} {done}/{count}")


if __name__ == "__main__":
    main()
