"""Κοινή λογική του scraper, ανεξάρτητη από το κάθε site."""
import re
import unicodedata
from dataclasses import dataclass
from datetime import datetime


@dataclass(frozen=True)
class Article:
    title: str
    url: str
    published: datetime | None  # πάντα με ζώνη ώρας

    def to_json(self):
        return {"title": self.title, "url": self.url,
                "publishedAt": self.published.isoformat() if self.published else None}


def name_key(name: str) -> tuple[str, ...]:
    """Κλειδί σύγκρισης: χωρίς τόνους, κεφαλαία/πεζά, αρχικά («Ι.») και σειρά λέξεων."""
    text = unicodedata.normalize("NFD", name)
    text = "".join(c for c in text if not unicodedata.combining(c)).casefold().replace("ς", "σ")
    words = re.findall(r"\w+", text)
    return tuple(sorted(w for w in words if len(w) > 1))


def same_author(a: str, b: str) -> bool:
    return bool(name_key(a)) and name_key(a) == name_key(b)


def latest(articles: list[Article]) -> Article | None:
    """Το πιο πρόσφατο· όσα δεν έχουν ημερομηνία μπαίνουν τελευταία."""
    dated = [a for a in articles if a.published]
    return max(dated, key=lambda a: a.published) if dated else (articles[0] if articles else None)


def build_feed(sources: list[dict], found: dict, previous: dict | None, now: datetime) -> dict:
    """found[(source_id, author)] = Article. Αν κάτι λείπει, κρατιέται το προηγούμενο γνωστό άρθρο."""
    old = {(s["id"], a["name"]): a["article"]
           for s in (previous or {}).get("sources", []) for a in s["authors"]}
    result = []
    for s in sources:
        authors = []
        for name in s["authors"]:
            key = (s["id"], name)
            new = found[key].to_json() if key in found else None
            prev = old.get(key)
            # Ένα προσωρινά ελλιπές αποτέλεσμα δεν πρέπει να γυρίσει τη λίστα πίσω στον χρόνο.
            if prev and new and prev["publishedAt"] and (
                    not new["publishedAt"]
                    or datetime.fromisoformat(new["publishedAt"]) < datetime.fromisoformat(prev["publishedAt"])):
                new = prev
            entry = {"name": name, "article": new or prev}
            if name in s.get("openPage", {}):
                entry["page"] = s["openPage"][name]
            authors.append(entry)
        source = {"id": s["id"], "name": s["name"], "home": s["home"], "authors": authors}
        if "news" in s:  # αυτή την πηγή τη συμπληρώνει το κινητό μέσω Google News
            source["news"] = s["news"]
        result.append(source)
    return {"generatedAt": now.isoformat(timespec="seconds"), "sources": result}
