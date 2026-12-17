#!/usr/bin/env python3
"""One-shot: restore docs/blocklist.json from a known-good commit, then merge additions."""
import json
import urllib.request

GOOD = (
    "https://raw.githubusercontent.com/erelxjadei-ux/AUCTIFEX-Bet-blocker/"
    "990a79a824dcf96412344fbfddac3cbdd19f2d72/docs/blocklist.json"
)

def load(url):
    req = urllib.request.Request(url, headers={"User-Agent": "auctifex-restore"})
    return json.loads(urllib.request.urlopen(req, timeout=60).read().decode())

main = load(GOOD)
print("restored base version", main.get("version"), "brands", len(main["brands"]))

for path in ("docs/blocklist_extra.json", "docs/blocklist_additions.json"):
    try:
        with open(path) as f:
            extra = json.load(f)
    except FileNotFoundError:
        continue
    existing = {b["name"].lower(): b for b in main["brands"]}
    for b in extra.get("brands", []):
        key = b["name"].lower()
        if key in existing:
            e = existing[key]
            e["domains"] = list(dict.fromkeys((e.get("domains") or []) + (b.get("domains") or [])))
            e["packages"] = list(dict.fromkeys((e.get("packages") or []) + (b.get("packages") or [])))
            e["keywords"] = list(dict.fromkeys((e.get("keywords") or []) + (b.get("keywords") or [])))
        else:
            main["brands"].append(b)
            existing[key] = b
    print("merged", path, "->", len(main["brands"]), "brands")

main["version"] = 6
with open("docs/blocklist.json", "w") as f:
    json.dump(main, f, indent=1)
    f.write("\n")
print("wrote docs/blocklist.json version", main["version"], "brands", len(main["brands"]))
