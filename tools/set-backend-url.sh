#!/usr/bin/env bash
# set-backend-url.sh
# Usage: ./tools/set-backend-url.sh [BACKEND_URL]
# If BACKEND_URL is provided it will be written to local.properties at the repo root.
# If omitted, the script will attempt to auto-detect a sensible LAN IP on macOS and use port 3000.

set -euo pipefail
REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
LOCAL_PROPERTIES="$REPO_ROOT/local.properties"

if [ "$#" -ge 1 ]; then
  URL="$1"
else
  # Try common macOS and Linux ways to get local LAN IP
  IP=""
  if command -v ipconfig >/dev/null 2>&1; then
    IP=$(ipconfig getifaddr en0 2>/dev/null || true)
    if [ -z "$IP" ]; then
      IP=$(ipconfig getifaddr en1 2>/dev/null || true)
    fi
  fi
  if [ -z "$IP" ] && command -v ip >/dev/null 2>&1; then
    IP=$(ip -4 route get 1.1.1.1 2>/dev/null | awk -F 'src ' '{print $2; exit}' | awk '{print $1}')
  fi
  if [ -z "$IP" ]; then
    echo "Could not auto-detect local IP. Provide BACKEND_URL as the first argument, e.g. ./tools/set-backend-url.sh http://192.168.1.42:3000" >&2
    exit 1
  fi
  URL="http://$IP:3000"
fi

# Ensure local.properties exists
if [ ! -f "$LOCAL_PROPERTIES" ]; then
  echo "Creating $LOCAL_PROPERTIES" > /dev/stderr
  touch "$LOCAL_PROPERTIES"
fi

# Replace or append BACKEND_URL property
if grep -q '^BACKEND_URL=' "$LOCAL_PROPERTIES"; then
  sed -i.bak "s|^BACKEND_URL=.*|BACKEND_URL=$URL|" "$LOCAL_PROPERTIES"
  rm -f "$LOCAL_PROPERTIES.bak"
else
  echo "BACKEND_URL=$URL" >> "$LOCAL_PROPERTIES"
fi

echo "Wrote BACKEND_URL=$URL to $LOCAL_PROPERTIES"
