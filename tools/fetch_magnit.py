# -*- coding: utf-8 -*-
"""Fetches real prices, promos, pack sizes and product names from magnit.ru.

Usage:
    python tools/fetch_magnit.py --dry-run   # show matched products, do not write
    python tools/fetch_magnit.py             # update assets/catalog/products.json + magnet_meta.json

The scanner uses the public webgate API of magnit.ru (same requests as the website).
Matching rules live in tools/magnit_rules.json and are copied to app assets, so the
Android app can refresh prices by itself using the same rules.
"""
import argparse
import io
import json
import math
import re
import shutil
import sys
import time
import urllib.parse
from pathlib import Path

sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
sys.path.insert(0, str(Path(__file__).resolve().parent))
from magnit_api import Magnit, rub  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "app" / "src" / "main" / "assets" / "catalog"
RULES_FILE = Path(__file__).resolve().parent / "magnit_rules.json"

MULTI_RE = re.compile(r"(\d+)\s*(?:шт|пак[а-я]*|уп[а-я]*)?\s*[*xх]\s*(\d+(?:[.,]\d+)?)\s*(кг|г|гр|мл|л)")
PACK_RE = re.compile(r"(\d+(?:\.\d+)?)\s*(кг|г|гр|мл|л)(?![а-яa-z])")
COUNT_RE = re.compile(r"(\d+)\s*шт")


def norm(text):
    return re.sub(r"\s+", " ", str(text).lower().replace("ё", "е").replace(",", ".")).strip()


def _to_base(value, unit):
    if unit == "кг":
        return value * 1000.0
    if unit == "л":
        return value * 1000.0
    return value


def parse_pack(name, unit, item):
    """Pack size in the ingredient's base unit (g / ml / pcs)."""
    weighted = item.get("weighted") or {}
    if weighted.get("isWeighted"):
        if unit == "pcs":
            return None
        shelf = weighted.get("shelfWeight")
        return float(shelf) if shelf else None
    text = norm(name)
    if unit == "pcs":
        m = COUNT_RE.search(text)
        return float(m.group(1)) if m else None
    multi = MULTI_RE.search(text)
    if multi:
        return _to_base(float(multi.group(2)), multi.group(3)) * int(multi.group(1))
    matches = list(PACK_RE.finditer(text))
    if not matches:
        return None
    last = matches[-1]
    return _to_base(float(last.group(1)), last.group(2))


def pack_label(pack, unit, item):
    weighted = item.get("weighted") or {}
    if weighted.get("isWeighted"):
        return "весовой, " + str(weighted.get("shelfLabel") or f"{pack:g} г")
    if unit == "pcs":
        return f"{int(round(pack))} шт"
    if pack >= 1000:
        return ("упаковка " + f"{pack / 1000:.2f}".rstrip("0").rstrip(".") + " л") if unit == "ml" else ("упаковка " + f"{pack / 1000:.2f}".rstrip("0").rstrip(".") + " кг")
    return f"упаковка {pack:g} " + ("мл" if unit == "ml" else "г")


def offer_from_item(ingredient, rule, item, index):
    unit = ingredient["unit"]
    name = (item.get("name") or "").strip()
    if not name:
        return None
    nname = norm(name)
    for group in rule.get("require") or []:
        if not any(norm(token) in nname for token in group):
            return None
    for bad in rule.get("forbid") or []:
        if norm(bad) in nname:
            return None
    price_kop = item.get("price")
    if not isinstance(price_kop, (int, float)) or price_kop <= 0:
        return None
    weighted = item.get("weighted") or {}
    if weighted.get("isWeighted") and unit == "pcs":
        return None

    if rule.get("packSize"):
        pack = float(rule["packSize"])
    else:
        pack = parse_pack(name, unit, item)
        if not pack or pack <= 0:
            return None

    promo = item.get("promotion") or {}
    old_kop = promo.get("oldPrice")
    old_price = None
    discount = 0
    if isinstance(old_kop, (int, float)) and old_kop > price_kop:
        old_price = rub(round(old_kop))
        discount = promo.get("discountPercent")
        if not isinstance(discount, (int, float)) or discount <= 0:
            discount = round((1 - price_kop / old_kop) * 100)
        discount = int(discount)
        if discount <= 0:
            old_price, discount = None, 0
    # canonical magnit.ru product page: /product/<id>-<seoCode> (redirects from /product/<id>)
    item_id = str(item.get("id") or item.get("productId") or "").strip()
    seo_code = str(item.get("seoCode") or "").strip()
    product_url = ""
    if item_id.isdigit():
        product_url = "https://magnit.ru/product/" + item_id
        if seo_code:
            product_url += "-" + urllib.parse.quote(seo_code, safe="-_~")
    return {
        "ingredientId": ingredient["id"],
        "title": name,
        "packSize": round(pack, 2),
        "packLabel": rule.get("packLabel") or pack_label(pack, unit, item),
        "unit": unit,
        "price": rub(round(price_kop)),
        "oldPrice": old_price,
        "discountPercent": discount,
        "url": product_url,
        "_dist": 0.0,
        "_order": index,
    }


def pick_offer(ingredient, rule, items):
    target = float(rule.get("targetPack") or 1000)
    offers = []
    for idx, item in enumerate(items):
        offer = offer_from_item(ingredient, rule, item, idx)
        if offer is None:
            continue
        offer["_dist"] = abs(math.log(offer["packSize"] / target))
        offers.append(offer)
    if not offers:
        return None
    best_dist = min(o["_dist"] for o in offers)
    # among candidates with a comparable pack size (within ~22%), take the cheapest one
    near = [o for o in offers if o["_dist"] <= best_dist + 0.2 + 1e-9]
    near.sort(key=lambda o: (o["price"], o["_order"]))
    return near[0]


def public_offer(offer):
    return {k: v for k, v in offer.items() if not k.startswith("_")}


def price_text(offer):
    text = f"{offer['price']:.2f}".rstrip("0").rstrip(".") + " ₽"
    if offer.get("oldPrice"):
        text += f" (было {offer['oldPrice']:.2f}".rstrip("0").rstrip(".") + f", −{offer['discountPercent']}%)"
    return text


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--dry-run", action="store_true", help="print matches without writing assets")
    parser.add_argument("--store", default=None, help="store code (default: from magnit.ru home page)")
    parser.add_argument("--delay", type=float, default=0.12, help="pause between requests, seconds")
    parser.add_argument("--limit", type=int, default=12, help="search results per query")
    args = parser.parse_args()

    ingredients = json.loads((ASSETS / "ingredients.json").read_text(encoding="utf-8"))
    old_products = json.loads((ASSETS / "products.json").read_text(encoding="utf-8"))
    old_by_ing = {p["ingredientId"]: p for p in old_products}
    rules = json.loads(RULES_FILE.read_text(encoding="utf-8"))["ingredients"]

    client = Magnit(store=args.store)
    print(f"magnit.ru: store={client.store}, version={client.version}, cookies={len(client.cookies)}")

    fetched = {}
    missing = []
    targets = [ing for ing in ingredients if not ing.get("staple")]
    for n, ing in enumerate(targets, 1):
        iid = ing["id"]
        rule = rules.get(iid)
        if not rule:
            missing.append(iid)
            print(f"  [{n:2d}/{len(targets)}] {iid}: NO RULE -> keep current product")
            continue
        offer = None
        used_query = None
        last_error = None
        for query in rule["queries"]:
            try:
                response = client.search_with_retry(query, limit=args.limit)
            except Exception as exc:  # noqa: BLE001
                last_error = exc
                break
            offer = pick_offer(ing, rule, response.get("items") or [])
            if offer:
                used_query = query
                break
            time.sleep(args.delay)
        if offer:
            fetched[iid] = public_offer(offer)
            print(f"  [{n:2d}/{len(targets)}] {iid:22s} <- {price_text(offer):40s} | {offer['title'][:80]}")
        else:
            missing.append(iid)
            extra = f" ({last_error})" if last_error else ""
            print(f"  [{n:2d}/{len(targets)}] {iid:22s} !! NOT FOUND{extra} -> keep current product")
        time.sleep(args.delay)

    products = []
    for old in old_products:
        products.append(fetched.get(old["ingredientId"], old))

    promos = [p for p in products if p.get("oldPrice") and p.get("oldPrice") > p.get("price", 0)]
    print(f"\nMatched {len(fetched)}/{len(targets)} ingredients; promos: {len(promos)}; missing: {missing}")

    if args.dry_run:
        return 0 if not missing else 1

    (ASSETS / "products.json").write_text(json.dumps(products, ensure_ascii=False, indent=1), encoding="utf-8")
    meta = {
        "storeCode": client.store,
        "storeVersion": client.version,
        "source": "magnit.ru webgate /v2/goods/search",
        "fetchedAt": int(time.time() * 1000),
        "productsCount": len(fetched),
        "totalCount": len(products),
    }
    (ASSETS / "magnet_meta.json").write_text(json.dumps(meta, ensure_ascii=False, indent=1), encoding="utf-8")
    shutil.copyfile(RULES_FILE, ASSETS / "magnit_rules.json")
    print("Written:", ASSETS / "products.json", "|", ASSETS / "magnet_meta.json", "|", ASSETS / "magnit_rules.json")
    return 0 if not missing else 1


if __name__ == "__main__":
    sys.exit(main())
