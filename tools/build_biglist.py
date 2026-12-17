"""Builds docs/biglist.bin and docs/biglist.json from public gambling domain lists.

biglist.bin = sorted 6-byte fingerprints (first 6 bytes of SHA-256 of each domain).
The app checks a website name by hashing it the same way.

Sources (default = medium, good coverage without huge download size):
  - HaGeZi gambling medium (or full if USE_FULL=1)
  - Block List Project gambling
  - University of Toulouse (UT1) gambling list
"""
import hashlib
import io
import json
import os
import sys
import tarfile
import urllib.request

# Set USE_FULL=1 in the workflow env to switch HaGeZi medium -> full (~700k domains).
USE_FULL = os.environ.get("USE_FULL", "0").strip() in ("1", "true", "yes")

HAGEZI_MEDIUM = (
    "https://raw.githubusercontent.com/hagezi/dns-blocklists/main/"
    "wildcard/gambling.medium-onlydomains.txt"
)
HAGEZI_FULL = (
    "https://raw.githubusercontent.com/hagezi/dns-blocklists/main/"
    "wildcard/gambling-onlydomains.txt"
)

URLS = [
    HAGEZI_FULL if USE_FULL else HAGEZI_MEDIUM,
    ("https://raw.githubusercontent.com/blocklistproject/Lists/master/"
     "gambling.txt"),
    # arkynx gambling list (small, plain domains)
    ("https://raw.githubusercontent.com/arkynx/blocklists/main/"
     "gambling-domains.txt"),
]
UT1 = "https://dsi.ut-capitole.fr/blacklists/download/gambling.tar.gz"
DOCS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "docs")
BIN = os.path.join(DOCS, "biglist.bin")
META = os.path.join(DOCS, "biglist.json")

# Never block these, even if a list wrongly contains them.
NEVER = ("github.io", "github.com", "githubusercontent.com", "supabase.co",
         "google.com", "googleapis.com", "gstatic.com", "gvt1.com",
         "cloudflare.com", "microsoft.com", "apple.com", "whatsapp.com",
         "facebook.com", "youtube.com", "wikipedia.org",
         "amazon.com", "amazonaws.com", "twitter.com", "x.com", "instagram.com",
         "tiktok.com", "telegram.org", "t.me", "linkedin.com", "reddit.com",
         "yahoo.com", "bing.com", "live.com", "office.com", "windows.com",
         "paypal.com", "paystack.com", "flutterwave.com", "opay.com",
         "gtbank.com", "zenithbank.com", "accessbankplc.com", "jumia.com.ng",
         "bbc.com", "bbc.co.uk", "cnn.com", "espn.com", "skysports.com",
         "goal.com", "fifa.com", "uefa.com", "premierleague.com",
         "nairaland.com", "punchng.com", "vanguardngr.com", "legit.ng",
         "steampowered.com", "epicgames.com", "playstation.com", "xbox.com",
         "roblox.com", "twitch.tv", "discord.com", "spotify.com", "netflix.com",
         "zoom.us", "dropbox.com", "adobe.com", "cloudfront.net", "akamai.net",
         "fastly.net", "gov.ng", "edu.ng", "gov.uk", "gov", "edu")

def clean_lines(text):
    for line in text.splitlines():
        d = line.split("#")[0].strip().lower()
        if not d:
            continue
        parts = d.split()
        d = parts[-1]  # hosts format: "0.0.0.0 domain"
        if len(parts) > 2 or "." not in d or d in ("localhost", "0.0.0.0"):
            continue
        d = d.lstrip("*.")
        if not all(c.isalnum() or c in ".-" for c in d):
            continue
        if any(d == n or d.endswith("." + n) for n in NEVER):
            continue
        yield d


domains = set()
for url in URLS:
    req = urllib.request.Request(url, headers={"User-Agent": "auctifex-biglist"})
    text = urllib.request.urlopen(req, timeout=180).read().decode("utf-8", "ignore")
    found = set(clean_lines(text))
    print("%-55s %d domains" % (url.split("/")[-1], len(found)))
    domains |= found

# University of Toulouse (UT1) gambling list. Optional: if it fails, the others still publish.
try:
    req = urllib.request.Request(UT1, headers={"User-Agent": "auctifex-biglist"})
    raw = urllib.request.urlopen(req, timeout=180).read()
    found = set()
    with tarfile.open(fileobj=io.BytesIO(raw), mode="r:gz") as tar:
        for m in tar.getmembers():
            if m.isfile() and m.name.endswith("gambling/domains"):
                found |= set(clean_lines(tar.extractfile(m).read().decode("utf-8", "ignore")))
    print("UT1 gambling                                      %d domains" % len(found))
    # Safety: a list that suddenly doubles is suspicious, so cap what UT1 may add.
    if len(found) <= 1500000:
        domains |= found
    else:
        print("UT1 too large, skipped")
except Exception as e:
    print("UT1 skipped:", e)

# Popular sites that must never be blocked. Report if a list contained any of them.
CHECK = ("google.com", "facebook.com", "wikipedia.org", "youtube.com", "amazon.com", "bbc.com",
         "whatsapp.com", "github.com", "microsoft.com", "apple.com", "paystack.com", "flutterwave.com",
         "jumia.com.ng", "nairaland.com", "legit.ng", "punchng.com", "gtbank.com", "opay-nigeria.com",
         "reddit.com", "twitter.com", "x.com", "linkedin.com", "netflix.com", "spotify.com")
bad = [c for c in CHECK if c in domains]
print("Popular sites found in the list (should be none):", bad)
for c in bad:
    domains.discard(c)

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

hagezi_label = "HaGeZi gambling (full)" if USE_FULL else "HaGeZi gambling (medium)"
source = (
    f"{hagezi_label} GPL-3.0 + Blocklist Project gambling Unlicense "
    "+ UT1 gambling (University of Toulouse, CC BY-SA 4.0)"
)
json.dump({"version": version + 1, "count": len(keys), "source": source}, open(META, "w"))
print("Wrote %d fingerprints, version %d (USE_FULL=%s)" % (len(keys), version + 1, USE_FULL))
