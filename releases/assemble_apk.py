#!/usr/bin/env python3
"""Reassemble Pivot-debug.apk from verified split parts in releases/."""

import hashlib
import json
import os
import sys


def main() -> int:
    base_dir = os.path.dirname(os.path.abspath(__file__))
    manifest_path = os.path.join(base_dir, "pivot_manifest.json")
    if not os.path.isfile(manifest_path):
        print("Error: pivot_manifest.json not found.", file=sys.stderr)
        return 1

    with open(manifest_path, "r", encoding="utf-8") as f:
        manifest = json.load(f)

    out_name = manifest.get("outputFile", "Pivot-debug.apk")
    out_path = os.path.join(base_dir, out_name)
    tmp_path = out_path + ".tmp"

    full_hasher = hashlib.sha256()
    written = 0

    with open(tmp_path, "wb") as out_f:
        for part in manifest["parts"]:
            part_path = os.path.join(base_dir, part["file"])
            if not os.path.isfile(part_path):
                print(f"Missing part: {part['file']}", file=sys.stderr)
                return 1
            with open(part_path, "rb") as pf:
                data = pf.read()
            if len(data) != part["bytes"]:
                print(f"Size mismatch in {part['file']}", file=sys.stderr)
                return 1
            if hashlib.sha256(data).hexdigest() != part["sha256"]:
                print(f"Checksum mismatch in {part['file']}", file=sys.stderr)
                return 1
            out_f.write(data)
            full_hasher.update(data)
            written += len(data)

    actual_sha = full_hasher.hexdigest()
    expected_sha = manifest["sha256"]
    if written != manifest["totalBytes"] or actual_sha != expected_sha:
        os.remove(tmp_path)
        print(
            f"Verification failed! Expected {expected_sha}, got {actual_sha}",
            file=sys.stderr,
        )
        return 1

    os.replace(tmp_path, out_path)
    print(f"Successfully assembled {out_path} ({written} bytes)")
    print(f"SHA-256 verified: {actual_sha}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
