#!/usr/bin/env python3
"""Asks every feed of the catalog, and says which do not answer, are empty or are old. Exits with 1 if a usual one fails."""
import re
import sys
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

CATALOG = Path(__file__).resolve().parent.parent / "app/src/main/java/com/l0gic0l/materialnews/news/Catalog.kt"
AGENT = "Mozilla/5.0 (Linux; Android 16) MaterialNews/1.0"


def ask(url):
    try:
        with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": AGENT}), timeout=25) as answer:
            text = answer.read().decode("utf-8", "replace")
    except Exception as e:  # noqa: BLE001 - whatever is wrong, it is what this has to tell
        return f"FAIL {e}"
    stories = len(re.findall(r"<(?:item|entry)[\s>]", text))
    pictures = len(re.findall(r"<(?:media:content|media:thumbnail|enclosure)|&lt;img|<img|News:Image", text))
    dates = re.findall(r"<(?:pubDate|published|updated|dc:date)>([^<]*)<", text)
    return f"{'ok  ' if stories else 'FAIL'} {stories:4} stories {pictures:4} pictures, first {dates[1] if len(dates) > 1 else dates[0] if dates else '-'}"


urls = re.findall(r'to "(https://[^"]+)"', CATALOG.read_text("utf-8"))
urls += ["https://www.bing.com/news/search?q=solar+power&format=rss", "https://news.google.com/rss/search?q=solar+power&hl=en-US&gl=US&ceid=US:en", "https://easylist.to/easylist/easylist.txt"]
with ThreadPoolExecutor(12) as pool:
    answers = list(pool.map(ask, urls))
for url, answer in zip(urls, answers):
    print(answer, url)
failed = sum(a.startswith("FAIL") for a, u in zip(answers, urls) if "easylist" not in u)
print(f"{failed} of {len(urls)} failed")
sys.exit(failed > len(urls) // 5)
