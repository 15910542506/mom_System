#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SOURCE="$ROOT/frontend/mom-ui/src"
TARGET="$ROOT/frontend/plus-ui/src"
test -f "$ROOT/frontend/plus-ui/package.json" || { echo "Pinned frontend submodule is missing" >&2; exit 1; }
test -f "$SOURCE/api/mom/master.ts" || { echo "MOM frontend overlay is incomplete" >&2; exit 1; }
mkdir -p "$TARGET/api/mom" "$TARGET/views/mom"
cp -R "$SOURCE/api/mom/." "$TARGET/api/mom/"
cp -R "$SOURCE/views/mom/." "$TARGET/views/mom/"
echo "MOM frontend overlay applied to pinned plus-ui worktree."
