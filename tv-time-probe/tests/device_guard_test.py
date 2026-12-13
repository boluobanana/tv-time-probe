"""Explicit real-device smoke test. Uses a temporary PIN only when no family PIN exists."""
import json
import os
from pathlib import Path
import re
import secrets
import subprocess
import time

SERIAL = os.environ.get("TV_SERIAL", "192.168.50.186:5555")
BASE = ["adb", "-s", SERIAL]
ROOT = Path(__file__).resolve().parents[1]
RESULTS = ROOT / "results"
RESULTS.mkdir(exist_ok=True)
VERSION = os.environ.get("TV_TEST_VERSION", "v02")
PIN = f"{secrets.randbelow(10000):04d}"
WRONG = "0000" if PIN != "0000" else "1111"
passed = []
provisioned = False

def shell(*args):
    return subprocess.check_output(BASE + ["shell", *map(str, args)], text=True, timeout=15)

def command(cmd, **extras):
    args = ["am", "broadcast", "-n", "com.example.tvtimeprobe/.ProbeReceiver", "--es", "cmd", cmd]
    for key, value in extras.items():
        args += ["--ei" if isinstance(value, int) else "--es", key, str(value)]
    output = shell(*args)
    return dict(re.findall(r"([A-Z_]+)=([^\s\"\n]+)", output))

def wait(predicate, seconds=12):
    until = time.monotonic() + seconds
    while time.monotonic() < until:
        state = command("snapshot")
        if predicate(state):
            return state
        time.sleep(.6)
    raise AssertionError("state timeout: " + str(state))

def check(value, name):
    if not value:
        raise AssertionError(name)
    passed.append(name)
    print("PASS:", name, flush=True)

def parent(op, pin=PIN):
    return command("parent", pin=pin, operation=op)

try:
    state = wait(lambda s: "STATE" in s)
    if state["STATE"] == "PAUSED":
        command("gesture")
    wait(lambda s: s.get("STATE") == "PLAYING")
    result = command("setup_test", pin=PIN, seconds=5, rest=12)
    provisioned = result.get("ENABLED") == "true" and "TEST_SETUP=true" in str(result)
    if not provisioned:
        raise AssertionError("temporary test setup rejected; will not overwrite a family PIN")
    # This regression suite exercises the original whole-TV rest restrictions.
    parent("scope_on")
    state = wait(lambda s: s.get("LOCKED") == "true" and s.get("OVERLAY") == "true")
    check(state["AUDIO"] == "false", "automatic pause and full rest overlay")
    used = int(state["USED_MS"])
    shell("input", "keyevent", "85")
    shell("input", "keyevent", "23")
    shell("input", "keyevent", "4")
    time.sleep(2)
    state = command("snapshot")
    check(state["LOCKED"] == "true" and state["AUDIO"] == "false", "media/confirm/back cannot resume during rest")
    check(int(state["USED_MS"]) == used, "rest does not accumulate playback quota")
    state = parent("skip", WRONG)
    check(state["LOCKED"] == "true" and state.get("ACTION") == "PIN_REJECTED", "wrong PIN cannot skip rest")
    state = wait(lambda s: s.get("LOCKED") == "false" and s.get("STATE") == "PAUSED", seconds=15)
    check(state["STATE"] == "PAUSED", "natural rest expiry unlocks without auto playing")
    command("gesture")
    state = wait(lambda s: s.get("LOCKED") == "true" and s.get("OVERLAY") == "true")
    today = int(state["TODAY_MS"])
    state = parent("skip")
    check(state["LOCKED"] == "false" and int(state["USED_MS"]) == 0 and int(state["TODAY_MS"]) == today,
          "correct PIN skips rest and preserves daily usage")
    state = parent("extra")
    check(state["LOCKED"] == "false", "authenticated temporary extension")
    parent("rest")
    wait(lambda s: s.get("OVERLAY") == "true")
    state = parent("disable", WRONG)
    check(state["ENABLED"] == "true", "wrong PIN cannot disable control")
    state = parent("disable")
    check(state["ENABLED"] == "false" and state["OVERLAY"] == "false", "authenticated disable removes lock")
    parent("enable")
    command("test_limits", pin=PIN, seconds=5, rest=12, daily=12)
    command("gesture")
    state = wait(lambda s: s.get("LOCKED") == "true" and s.get("OVERLAY") == "true")
    check(int(state["TODAY_MS"]) == 12000, "daily limit caps credited viewing")
    state = parent("skip")
    check(state["LOCKED"] == "true", "skip rest cannot bypass exhausted daily allowance")
    parent("extra")
    command("test_limits", pin=PIN, seconds=5, rest=60, daily=600)
    parent("rest")
    state = wait(lambda s: s.get("OVERLAY") == "true")
    saved_today = int(state["TODAY_MS"])
    pid = shell("pidof", "com.example.tvtimeprobe").strip().split()[0]
    shell("run-as", "com.example.tvtimeprobe", "kill", "-9", pid)
    state = wait(lambda s: s.get("OVERLAY") == "true", seconds=20)
    check(state["LOCKED"] == "true" and int(state["REST_MS"]) > 0 and int(state["TODAY_MS"]) == saved_today,
          "process restart restores rest lock and daily usage")
    shell("input", "keyevent", "3")
    time.sleep(1)
    state = command("snapshot")
    check(state["OVERLAY"] == "true" and state["AUDIO"] == "false", "HOME keeps rest overlay and no video audio")
    Path("/private/tmp/tv-guard-test-state.json").write_text(json.dumps({"pin": PIN, "serial": SERIAL}))
    os.chmod("/private/tmp/tv-guard-test-state.json", 0o600)
    (RESULTS / (VERSION + "-device-checks.json")).write_text(json.dumps({"passed": passed, "last_state": state}, ensure_ascii=False, indent=2))
    (RESULTS / (VERSION + "-guard.log")).write_text(shell("run-as", "com.example.tvtimeprobe", "cat", "files/guard.log"))
    print("All device checks passed; temporary test lock remains for UI inspection.", flush=True)
except Exception:
    if provisioned:
        try:
            command("clear_test", pin=PIN)
        except Exception:
            pass
    (RESULTS / (VERSION + "-device-checks.json")).write_text(json.dumps({"passed": passed, "failed": True}, indent=2))
    raise
