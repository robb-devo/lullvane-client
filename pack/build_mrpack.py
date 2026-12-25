#!/usr/bin/env python3
"""Packs the modpack as an .mrpack with the mod inside: modrinth.index.json, overrides/ and the jar in overrides/mods/.
The other mods are not in it. The index names their files on Modrinth with their hashes, and the launcher loads them there.

    build_mrpack.py <mod jar> <out.mrpack> <version>
"""
import json
import sys
import zipfile
from pathlib import Path

HERE = Path(__file__).parent
FIXED_TIME = (1980, 1, 1, 0, 0, 0)  # the same input gives the same file


def main():
    jar, out, version = Path(sys.argv[1]), Path(sys.argv[2]), sys.argv[3]
    index = json.loads((HERE / "modrinth.index.json").read_text(encoding="utf-8"))
    index["versionId"] = version
    entries = {"modrinth.index.json": (json.dumps(index, indent=2, ensure_ascii=False) + "\n").encode()}
    for path in sorted(p for p in (HERE / "overrides").rglob("*") if p.is_file()):
        entries[path.relative_to(HERE).as_posix()] = path.read_bytes()
    entries["overrides/mods/" + jar.name] = jar.read_bytes()
    with zipfile.ZipFile(out, "w") as pack:
        for name, data in entries.items():
            info = zipfile.ZipInfo(name, FIXED_TIME)
            info.external_attr = 0o644 << 16
            pack.writestr(info, data, zipfile.ZIP_DEFLATED)


if __name__ == "__main__":
    main()
