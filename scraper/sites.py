"""Ανάγνωση Capital.gr και Mononews.gr από δημόσιες σελίδες που επιτρέπει το robots.txt τους."""
import json
import re
from datetime import datetime
from urllib.parse import urljoin
from zoneinfo import ZoneInfo

from bs4 import BeautifulSoup

from core import Article, latest, same_author

ATHENS = ZoneInfo("Europe/Athens")


def capital_list(html: str, base: str, now: datetime) -> list[Article]:
    """Σελίδα ετικέτας αρθρογράφου. Η ημερομηνία είναι «19/12» χωρίς έτος."""
    result = []
    for box in BeautifulSoup(html, "html.parser").select("div.article.snip"):
        link, day, time = box.select_one("h2 a[href]"), box.select_one(".date"), box.select_one(".time")
        if link:
            result.append(Article(link.get_text(" ", strip=True), urljoin(base, link["href"]),
                                  _date(day, time, now)))
    return result


def _date(day, time, now: datetime) -> datetime | None:
    d = re.fullmatch(r"(\d{1,2})/(\d{1,2})", day.get_text(strip=True)) if day else None
    t = re.fullmatch(r"(\d{1,2}):(\d{2})", time.get_text(strip=True)) if time else None
    if not d:
        return None
    hour, minute = (int(t[1]), int(t[2])) if t else (0, 0)
    for year in (now.year, now.year - 1):
        try:
            value = datetime(year, int(d[2]), int(d[1]), hour, minute, tzinfo=ATHENS)
        except ValueError:  # 29/2 σε μη δίσεκτο
            continue
        if value.date() <= now.astimezone(ATHENS).date():
            return value
    return None


def mononews_links(html: str, base: str, category: str) -> list[str]:
    section = category.removeprefix("/category")
    links = (urljoin(base, a["href"]) for a in BeautifulSoup(html, "html.parser").find_all("a", href=True))
    return list(dict.fromkeys(u for u in links if u.startswith(urljoin(base, section) + "/")))


def mononews_article(html: str, url: str) -> tuple[str, Article] | None:
    """(συντάκτης, άρθρο) από το JSON-LD της σελίδας."""
    for script in BeautifulSoup(html, "html.parser").find_all("script", type="application/ld+json"):
        try:
            data = json.loads(script.string or "")
        except json.JSONDecodeError:
            continue
        for node in data.get("@graph", [data]) if isinstance(data, dict) else data:
            author = node.get("author") if isinstance(node, dict) else None
            author = author[0] if isinstance(author, list) and author else author
            if isinstance(author, dict) and author.get("name") and node.get("headline") and node.get("datePublished"):
                published = datetime.fromisoformat(node["datePublished"]).astimezone(ATHENS)
                title = BeautifulSoup(node["headline"], "html.parser").get_text()
                return author["name"], Article(title, url, published)
    return None


def scrape_capital(source, get, now, warn) -> dict:
    found = {}
    for name, path in source["pages"].items():
        url = urljoin(source["home"], path)
        try:
            article = latest(capital_list(get(url), url, now))
        except Exception as e:
            warn(f"capital / {name}: {e}")
            continue
        if article:
            found[source["id"], name] = article
        else:
            warn(f"capital / {name}: καμία καταχώριση")
    return found


def scrape_mononews(source, get, now, warn, per_section=3, per_columns=12) -> dict:
    def articles(category, limit):
        try:
            links = mononews_links(get(urljoin(source["home"], category)), source["home"], category)[:limit]
        except Exception as e:
            warn(f"mononews {category}: {e}")
            return []
        result = []
        for url in links:
            try:
                item = mononews_article(get(url), url)
            except Exception as e:
                warn(f"mononews {url}: {e}")
                continue
            if item:
                result.append(item)
        return result

    found = {}
    # Στήλες: ταυτίζονται με την κατηγορία (το ROOM 301 υπογράφεται με όνομα δημοσιογράφου).
    for name, category in source["categories"].items():
        article = latest([a for _, a in articles(category, per_section)])
        if article:
            found[source["id"], name] = article
    columns = articles(source["columns"], per_columns)
    for name in source["authors"]:
        if name not in source["categories"]:
            article = latest([a for author, a in columns if same_author(author, name)])
            if article:
                found[source["id"], name] = article
            else:
                warn(f"mononews / {name}: όχι στα {per_columns} πιο πρόσφατα")
    return found
