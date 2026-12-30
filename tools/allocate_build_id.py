#!/usr/bin/env python3
"""Allocate the next Txtly Build ID (YYMMDDNNN) and persist build-state.json."""
import argparse
import json
import os
from datetime import datetime

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
STATE = os.path.join(ROOT, "build-state.json")

parser = argparse.ArgumentParser()
parser.add_argument("--phase", default=None, help="Override lifecycle phase (e.g. RC)")
args = parser.parse_args()

with open(STATE, "r", encoding="utf-8") as f:
    state = json.load(f)

if args.phase:
    state["phase"] = args.phase.strip()

now = datetime.now()
date_str = now.strftime("%Y-%m-%d")
day_prefix = now.strftime("%y%m%d")

if state.get("date") == date_str:
    sequence = int(state.get("sequence", 0)) + 1
else:
    sequence = 1

if sequence > 999:
    raise SystemExit("Daily build sequence exhausted (999). Ask the owner before changing the format.")

build_id = f"{day_prefix}{sequence:03d}"
phase = state.get("phase", "Alpha")
version_code = int(state.get("versionCode", 1)) + 1
version_name = f"{phase}-{build_id}"

state.update({
    "phase": phase,
    "buildId": build_id,
    "date": date_str,
    "sequence": sequence,
    "versionCode": version_code,
    "versionName": version_name,
    "lastResult": "allocated",
})

with open(STATE, "w", encoding="utf-8") as f:
    json.dump(state, f, indent=2, ensure_ascii=False)
    f.write("\n")

print(build_id)
