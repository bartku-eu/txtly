#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

LOCK="build-state.lock"
exec 9>"$LOCK"
flock 9

BUILD_ID="$(python3 tools/allocate_build_id.py)"
echo "Txtly Build ID: $BUILD_ID"

./gradlew assembleRelease "$@"

python3 - "$BUILD_ID" <<'PY'
import json, sys
with open('build-state.json') as f:
    state = json.load(f)
state['lastResult'] = 'success'
with open('build-state.json', 'w') as f:
    json.dump(state, f, indent=2, ensure_ascii=False)
    f.write('\n')
PY

echo "APK: app/build/outputs/apk/release/app-release-unsigned.apk"
