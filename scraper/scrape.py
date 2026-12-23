"""Γράφει το articles.json. Χρήση: python scraper/scrape.py data/articles.json"""
import json
import sys
import time
from datetime import datetime
from pathlib import Path

import requests

from core import build_feed
from sites import ATHENS, scrape_capital, scrape_mononews

SCRAPERS = {"capital": scrape_capital, "mononews": scrape_mononews}


def main(out: Path) -> int:
    sources = json.loads(Path(__file__).with_name("sources.json").read_text("utf-8"))
    previous = json.loads(out.read_text("utf-8")) if out.exists() else None
    now = datetime.now(ATHENS)
    session = requests.Session()
    session.headers["User-Agent"] = "morning-reader/0.1 (personal reader)"

    def get(url: str) -> str:
        for attempt in range(3):
            time.sleep(0.5 + 3 * attempt)
            try:
                r = session.get(url, timeout=25)
                if r.status_code < 500:
                    break
            except requests.RequestException:
                if attempt == 2:
                    raise
        r.raise_for_status()
        r.encoding = "utf-8"
        return r.text

    found = {}
    for source in sources:
        if source["id"] in SCRAPERS:
            part = SCRAPERS[source["id"]](source, get, now, lambda m: print("ΠΡΟΣΟΧΗ:", m, file=sys.stderr))
            print(f"{source['name']}: {len(part)}/{len(source['authors'])}")
            found |= part
    if not found:
        print("Δεν βρέθηκε τίποτα· το αρχείο μένει όπως ήταν.", file=sys.stderr)
        return 1
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(build_feed(sources, found, previous, now), ensure_ascii=False, indent=1) + "\n", "utf-8")
    return 0


if __name__ == "__main__":
    sys.exit(main(Path(sys.argv[1])))
