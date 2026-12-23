import json
import sys
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).parents[1]
sys.path.insert(0, str(ROOT))
from core import Article, build_feed, latest, same_author  # noqa: E402

NOW = datetime(2026, 12, 23, tzinfo=timezone.utc)
SRC = [{"id": "s", "name": "S", "home": "https://s.gr/", "authors": ["Α Αα", "Β Ββ"]}]


def art(t, day=None):
    return Article(t, f"https://s.gr/{t}", datetime(2026, 12, day, tzinfo=timezone.utc) if day else None)


def test_names():
    assert same_author("Στάθης Ν. Καλύβας", "ΣΤΑΘΗΣ ΚΑΛΥΒΑΣ")
    assert same_author("Τασούλα Καραϊσκάκη", "Καραϊσκάκη Τασούλα")
    assert not same_author("Ηλίας Ψυχογιός", "Ηλίας Μαγκλίνης")
    assert not same_author("", "")


def test_latest():
    assert latest([art("a", 1), art("b", 3), art("c")]).title == "b"
    assert latest([]) is None


def test_feed_keeps_previous():
    first = build_feed(SRC, {("s", "Α Αα"): art("a", 5)}, None, NOW)
    second = build_feed(SRC, {("s", "Α Αα"): art("old", 2), ("s", "Β Ββ"): art("b", 1)}, first, NOW)
    assert [x["article"]["title"] for x in second["sources"][0]["authors"]] == ["a", "b"]


def test_config_counts():
    src = json.loads((ROOT / "sources.json").read_text("utf-8"))
    assert [len(s["authors"]) for s in src] == [10, 6, 4, 26]
