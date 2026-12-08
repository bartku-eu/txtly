#!/usr/bin/env python3
"""Allocate the next Txtly Build ID (YYMMDDNNN) and persist build-state.json."""
import json
import os
import sys
from datetime import datetime

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
STATE = os.path.join(ROOT, "build-state.json")

with open(STATE, "r", encoding="utf-8") as f:
    state = json.load(f)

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
version_name = f"{state.get('phase', 'Alpha')}-{build_id}"

state.update({
    "buildId": build_id,
    "date": date_str,
    "sequence": sequence,
    "versionName": version_name,
    "lastResult": "allocated",
})

with open(STATE, "w", encoding="utf-8") as f:
    json.dump(state, f, indent=2, ensure_ascii=False)
    f.write("\n")

print(build_id)
