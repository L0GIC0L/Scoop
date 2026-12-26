#!/usr/bin/env python3
"""Packs EasyList and EasyPrivacy into app/src/main/assets/filters.txt, the lists a new installation starts with.

The app fetches newer ones by itself. To renew the packed ones, download both from https://easylist.to and run
    scripts/filters.py easylist.txt easyprivacy.txt
Only what the app's blocker understands is kept: see block/Filters.kt.
"""
import re
import sys
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "app/src/main/assets/filters.txt"
# Rules for windows that open by themselves, which the app never lets a page open, and for what a WebView cannot do.
USELESS = re.compile(r"\$(?:.*,)?(?:popup|csp|rewrite|webrtc|header|permissions-policy)\b")


def main(files):
    kept, seen = ["! EasyList and EasyPrivacy, https://easylist.to, GPL-3.0-or-later or CC BY-SA 3.0-or-later"], set()
    for name in files:
        for line in Path(name).read_text("utf-8").splitlines():
            line = line.strip()
            if line.startswith(("! Version", "! Last modified")):
                kept.append(line)
            if not line or line[0] in "![" or line in seen:
                continue
            if re.search(r"#\?#|#\$#|#%#", line) or ("##" not in line and "#@#" not in line and USELESS.search(line)):
                continue
            seen.add(line)
            kept.append(line)
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text("\n".join(kept) + "\n", "utf-8")
    print(f"{len(kept)} lines, {OUT.stat().st_size} bytes")


main(sys.argv[1:])
