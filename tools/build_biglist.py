"""Builds docs/biglist.bin and docs/biglist.json from a public gambling domain list.

biglist.bin = sorted 6-byte fingerprints (first 6 bytes of SHA-256 of each domain).
The app checks a website name by hashing it the same way.
"""
import hashlib
import json
import os
import sys
import urllib.request

URL = ("https://raw.githubusercontent.com/hagezi/dns-blocklists/main/"
       "wildcard/gambling.medium-onlydomains.txt")
DOCS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "docs")
BIN = os.path.join(DOCS, "biglist.bin")
META = os.path.join(DOCS, "biglist.json")

# Never block these, even if a list wrongly contains them.
NEVER = ("github.io", "github.com", "githubusercontent.com", "supabase.co",
         "google.com", "googleapis.com", "gstatic.com", "gvt1.com",
         "cloudflare.com", "microsoft.com", "apple.com", "whatsapp.com",
         "facebook.com", "youtube.com", "wikipedia.org")

req = urllib.request.Request(URL, headers={"User-Agent": "auctifex-biglist"})
text = urllib.request.urlopen(req, timeout=120).read().decode("utf-8", "ignore")

domains = set()
for line in text.splitlines():
    d = line.strip().lower()
    if not d or d.startswith("#") or "." not in d or " " in d:
        continue
    if any(d == n or d.endswith("." + n) for n in NEVER):
        continue
    domains.add(d)

if len(domains) < 20000:
    sys.exit("Only %d domains downloaded: refusing to publish a broken list" % len(domains))

keys = sorted({hashlib.sha256(d.encode()).digest()[:6] for d in domains})
data = b"".join(keys)

old = open(BIN, "rb").read() if os.path.exists(BIN) else None
if old == data:
    print("No change.")
    sys.exit(0)

version = 0
if os.path.exists(META):
    try:
        version = int(json.load(open(META)).get("version", 0))
    except Exception:
        version = 0

os.makedirs(DOCS, exist_ok=True)
open(BIN, "wb").write(data)
json.dump({"version": version + 1, "count": len(keys),
           "source": "HaGeZi gambling (medium), GPL-3.0"},
          open(META, "w"))
print("Wrote %d fingerprints, version %d" % (len(keys), version + 1))