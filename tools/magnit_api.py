# -*- coding: utf-8 -*-
"""Minimal client for the public web API of magnit.ru (webgate).

Used by tools/fetch_magnit.py to build the real-price catalog snapshot.
No authentication is required: the client bootstraps cookies from the home
page and sends the same headers as the website.
"""
import gzip
import http.cookiejar
import json
import re
import time
import urllib.request
import uuid

UA = (
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
    "(KHTML, like Gecko) Chrome/126.0 Safari/537.36"
)
FALLBACK_VERSION = "2026.12.25-16.23"
FALLBACK_STORE = "992301"
HOME_URL = "https://magnit.ru/"
API_BASE = "https://magnit.ru/webgate"


class MagnitError(RuntimeError):
    pass


class Magnit:
    def __init__(self, bootstrap=True, store=None, timeout=20):
        self.timeout = timeout
        self.cookies = http.cookiejar.CookieJar()
        self.opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(self.cookies))
        self.device_id = str(uuid.uuid4())
        self.version = FALLBACK_VERSION
        self.store = store or FALLBACK_STORE
        if bootstrap:
            html = self.get(HOME_URL).decode("utf-8", "replace")
            m = re.search(r'version:"([^"]+)"', html)
            if m:
                self.version = m.group(1)
            if not store:
                m = re.search(r"shopCode=(\d+)", html) or re.search(r'"storeCode":"(\d+)"', html)
                if m:
                    self.store = m.group(1)

    def _request_headers(self):
        return {
            "User-Agent": UA,
            "Accept": "application/json",
            "Content-Type": "application/json",
            "Accept-Language": "ru-RU,ru;q=0.9",
            "X-Device-ID": self.device_id,
            "X-Client-Name": "magnit",
            "X-Device-Platform": "Web",
            "X-App-Version": self.version,
            "X-Device-Tag": "disabled",
            "X-Platform-Version": "10",
            "Origin": "https://magnit.ru",
            "Referer": "https://magnit.ru/",
        }

    def get(self, url):
        req = urllib.request.Request(url, headers={
            "User-Agent": UA,
            "Accept": "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
            "Accept-Language": "ru-RU,ru;q=0.9",
        })
        with self.opener.open(req, timeout=self.timeout) as resp:
            data = resp.read()
        if data[:2] == b"\x1f\x8b":
            data = gzip.decompress(data)
        return data

    def post(self, path, body):
        data = json.dumps(body, ensure_ascii=False).encode("utf-8")
        req = urllib.request.Request(API_BASE + path, data=data, headers=self._request_headers(), method="POST")
        try:
            with self.opener.open(req, timeout=self.timeout) as resp:
                raw = resp.read()
        except Exception as exc:  # urllib.error.HTTPError and network errors
            raise MagnitError(f"POST {path}: {exc}") from exc
        if raw[:2] == b"\x1f\x8b":
            raw = gzip.decompress(raw)
        return json.loads(raw.decode("utf-8"))

    def search(self, term, limit=12, sort_type="popularity", sort_order="desc"):
        return self.post("/v2/goods/search", {
            "categories": [],
            "correctQuery": True,
            "filters": [],
            "includeAdultGoods": True,
            "pagination": {"limit": limit, "offset": 0},
            "sort": {"order": sort_order, "type": sort_type},
            "term": term,
            "storeCode": self.store,
            "storeType": "dostavka",
            "catalogType": "3",
        })

    def search_with_retry(self, term, limit=12, retries=2):
        last = None
        for attempt in range(retries + 1):
            try:
                return self.search(term, limit=limit)
            except Exception as exc:  # noqa: BLE001 - retry any transport error
                last = exc
                time.sleep(0.6 * (attempt + 1))
        raise last


def rub(kopecks):
    """Kopecks (int) -> rubles rounded to 2 decimals."""
    return round(kopecks / 100.0, 2)
