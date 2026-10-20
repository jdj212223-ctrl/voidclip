#!/usr/bin/env bash
# Calls the Modrinth API with the token from ~/.config/voidclip/modrinth.json.
# The token is never printed. Usage:
#   tools/modrinth.sh GET /user
#   tools/modrinth.sh GET /project/voidclip
#   tools/modrinth.sh POST /version -F data=@meta.json -F file=@build/libs/voidclip-0.1.0.jar
set -euo pipefail
CONFIG="${VOIDCLIP_MODRINTH_CONFIG:-$HOME/.config/voidclip/modrinth.json}"
[ -f "$CONFIG" ] || { echo "missing $CONFIG" >&2; exit 1; }
TOKEN=$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["token"])' "$CONFIG")
case "$TOKEN" in ""|PASTE_*) echo "put your Modrinth token in $CONFIG first" >&2; exit 1;; esac
METHOD="$1"; ENDPOINT="$2"; shift 2
exec curl -sS -X "$METHOD" "https://api.modrinth.com/v2$ENDPOINT" \
  -H "Authorization: $TOKEN" -H "User-Agent: jdj212223-ctrl/voidclip" "$@"
