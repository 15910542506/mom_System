#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SUBMODULE="$ROOT/framework/ruoyi-vue-plus"
PATCH="$ROOT/patches/ruoyi-vue-plus-java17.patch"

if [[ ! -d "$SUBMODULE/.git" && ! -f "$SUBMODULE/.git" ]]; then
  echo "Pinned RuoYi submodule is not initialized: $SUBMODULE" >&2
  exit 1
fi
if [[ ! -f "$PATCH" ]]; then
  echo "Java 17 compatibility patch not found: $PATCH" >&2
  exit 1
fi

if git -C "$SUBMODULE" apply --reverse --check "$PATCH" >/dev/null 2>&1; then
  echo "Java 17 compatibility patch already applied."
  exit 0
fi

git -C "$SUBMODULE" apply --check "$PATCH"
git -C "$SUBMODULE" apply "$PATCH"
echo "Applied Java 17 compatibility patch to pinned RuoYi submodule."
