#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

TMP_APK="Pivot-debug.apk.tmp"
OUT_APK="Pivot-debug.apk"
rm -f "$TMP_APK"

mapfile -t PARTS < <(ls -1 pivot_part_*.bin 2>/dev/null | sort)
if [ "${#PARTS[@]}" -eq 0 ]; then
  echo "Error: No pivot_part_*.bin files found in $SCRIPT_DIR" >&2
  exit 1
fi

cat "${PARTS[@]}" > "$TMP_APK"
mv "$TMP_APK" "$OUT_APK"

if command -v sha256sum >/dev/null 2>&1; then
  sha256sum -c Pivot-debug.apk.sha256
elif command -v shasum >/dev/null 2>&1; then
  EXPECTED=$(awk '{print $1}' Pivot-debug.apk.sha256)
  ACTUAL=$(shasum -a 256 "$OUT_APK" | awk '{print $1}')
  if [ "$EXPECTED" != "$ACTUAL" ]; then
    echo "Checksum mismatch! Expected $EXPECTED, got $ACTUAL" >&2
    exit 1
  fi
  echo "$OUT_APK: OK"
fi

echo "Done: $SCRIPT_DIR/$OUT_APK"
