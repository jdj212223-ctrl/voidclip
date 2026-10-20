#!/usr/bin/env bash
# Creates the VoidClip project on Modrinth (as a draft) and uploads the current jar as a version.
# Run it yourself from the repo root:   tools/modrinth/publish.sh
# Reads the token from ~/.config/voidclip/modrinth.json and never prints it.
set -euo pipefail
cd "$(dirname "$0")/../.."
CONFIG="$HOME/.config/voidclip/modrinth.json"
TOKEN=$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["token"])' "$CONFIG")
API=https://api.modrinth.com/v2
UA="jdj212223-ctrl/voidclip"
JAR=build/libs/voidclip-0.1.0.jar
VERSION=0.1.0
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT

[ -f "$JAR" ] || ./gradlew build -q

api() { curl -sS -H "Authorization: $TOKEN" -H "User-Agent: $UA" "$@"; }
field() { python3 -c 'import json,sys; d=json.load(sys.stdin); print(d.get(sys.argv[1]) or "")' "$1"; }

echo "Checking token..."
USER_JSON=$(api "$API/user")
USERNAME=$(echo "$USER_JSON" | field username)
[ -n "$USERNAME" ] || { echo "Token rejected: $USER_JSON"; exit 1; }
echo "Logged in as $USERNAME"

PROJECT_ID=$(api "$API/project/voidclip" | field id || true)
if [ -z "$PROJECT_ID" ]; then
  echo "Creating project..."
  python3 - "$TMP/project.json" <<'PY'
import json, sys
json.dump({
    "slug": "voidclip",
    "title": "VoidClip",
    "description": "A liminal Backrooms horror mod. Noclip out of reality into silence, echo and wrongness. Everything echoes. Nothing is quite the right size.",
    "body": open("tools/modrinth/body.md").read(),
    "categories": ["adventure", "mobs", "worldgen"],
    "additional_categories": [],
    "client_side": "required",
    "server_side": "required",
    "project_type": "mod",
    "license_id": "MIT",
    "source_url": "https://github.com/jdj212223-ctrl/voidclip",
    "issues_url": "https://github.com/jdj212223-ctrl/voidclip/issues",
    "initial_versions": [],
    "is_draft": True,
}, open(sys.argv[1], "w"))
PY
  RESP=$(api -X POST "$API/project" -F "data=@$TMP/project.json;type=application/json" -F "icon=@tools/modrinth/icon.png;type=image/png")
  PROJECT_ID=$(echo "$RESP" | field id)
  [ -n "$PROJECT_ID" ] || { echo "Project creation failed: $RESP"; exit 1; }
  echo "Created project $PROJECT_ID"
else
  echo "Project already exists ($PROJECT_ID)"
fi

echo "Uploading version $VERSION..."
python3 - "$TMP/version.json" "$PROJECT_ID" "$VERSION" <<'PY'
import json, sys
out, pid, ver = sys.argv[1:4]
json.dump({
    "name": f"VoidClip {ver}",
    "version_number": ver,
    "changelog": "First release. Echo and the noclip sequence are tested in-game; most entities, trauma stacks and the overworld bleed have had little play yet. Please report anything broken.",
    "dependencies": [
        {"project_id": "9eGKb6K1", "dependency_type": "optional"},
        {"project_id": "3KUWeVhG", "dependency_type": "optional"},
    ],
    "game_versions": ["1.21.1"],
    "version_type": "beta",
    "loaders": ["neoforge"],
    "featured": True,
    "project_id": pid,
    "file_parts": ["file"],
    "primary_file": "file",
}, open(out, "w"))
PY
RESP=$(api -X POST "$API/version" -F "data=@$TMP/version.json;type=application/json" -F "file=@$JAR;type=application/java-archive")
VID=$(echo "$RESP" | field id)
[ -n "$VID" ] || { echo "Version upload failed: $RESP"; exit 1; }
echo "Uploaded version $VID"
echo
echo "Done. Draft page: https://modrinth.com/mod/voidclip"
echo "Last step: open it and click 'Submit for review' (Modrinth staff approve new projects)."
