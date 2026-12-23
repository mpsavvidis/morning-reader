import sys
from datetime import datetime
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parents[1]))
from sites import ATHENS, capital_list, mononews_article, mononews_links  # noqa: E402

BOX = '<div class="article snip"><span class="time">08:00</span><span class="date">{}</span><h2><a href="/arthra/1/x/">Τίτλος</a></h2></div>'


def test_capital_year():
    now = datetime(2027, 1, 2, 6, tzinfo=ATHENS)
    dates = [capital_list(BOX.format(d), "https://www.capital.gr/", now)[0].published for d in ("19/12", "02/01")]
    assert [d.isoformat() for d in dates] == ["2026-12-19T08:00:00+02:00", "2027-01-02T08:00:00+02:00"]


def test_mononews():
    html = '''<script type="application/ld+json">{"@graph":[{"author":{"name":"Λώρη Κέζα"},"headline":"Α &amp; Β","datePublished":"2026-12-21T22:00:17+00:00"}]}</script>'''
    author, article = mononews_article(html, "https://m/x")
    assert (author, article.title, article.published.isoformat()) == ("Λώρη Κέζα", "Α & Β", "2026-12-22T00:00:17+02:00")
    links = mononews_links('<a href="/politics/room-301/a"></a><a href="/category/politics/room-301"></a>', "https://m/", "/category/politics/room-301")
    assert links == ["https://m/politics/room-301/a"]
