# -*- coding: utf-8 -*-
"""Fetches real prices, promos, pack sizes, product pages and alternatives from magnit.ru.

Usage:
    python tools/fetch_magnit.py --dry-run   # show matched products, do not write
    python tools/fetch_magnit.py             # update assets/catalog/products.json,
                                             # product_alternatives.json, magnet_meta.json

For every ingredient:
  * the default product is chosen from the rule's main `queries` (closest pack, cheapest
    among comparable packs — same logic as before) and saved to products.json;
  * alternatives are collected from `altQueries` (broad queries like "молоко" for milk)
    and the main queries, up to `maxAlternatives` (default 12; milk 20), and saved to
    product_alternatives.json with the default first so the user can switch products
    in the shopping list.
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
PACK_RE = re.compile(r"(\d+(?:[.,]\d+)?)\s*(кг|г|гр|мл|л)(?![а-яa-z])")
COUNT_RE = re.compile(r"(\d+)\s*шт")

DEFAULT_MAX_ALTERNATIVES = 12
DEFAULT_ALT_LIMIT = 24
MAX_SEARCH_LIMIT = 40


def norm(text):
    return re.sub(r"\s+", " ", str(text).lower().replace("ё", "е").replace(",", ".")).strip()


def _to_base(value, unit):
    if unit in ("кг", "л"):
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
        suffix = " л" if unit == "ml" else " кг"
        return "упаковка " + f"{pack / 1000:.2f}".rstrip("0").rstrip(".") + suffix
    return f"упаковка {pack:g} " + ("мл" if unit == "ml" else "г")


def offer_from_item(ingredient, rule, item, order):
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
        "productId": item_id,
        "title": name,
        "packSize": round(pack, 2),
        "packLabel": rule.get("packLabel") or pack_label(pack, unit, item),
        "unit": unit,
        "price": rub(round(price_kop)),
        "oldPrice": old_price,
        "discountPercent": discount,
        "url": product_url,
        "_dist": 0.0,
        "_order": order,
    }


def collect_candidates(ingredient, rule, items, seq_start):
    target = float(rule.get("targetPack") or 1000)
    result = []
    for idx, item in enumerate(items):
        offer = offer_from_item(ingredient, rule, item, seq_start + idx)
        if offer is None:
            continue
        offer["_dist"] = abs(math.log(offer["packSize"] / target))
        result.append(offer)
    return result


def offer_key(offer):
    return offer.get("productId") or offer.get("url") or (norm(offer["title"]) + "|" + str(offer["price"]))


def order_offers(candidates, limit):
    """Default first (cheapest among comparable packs), then the rest by pack closeness and price."""
    if not candidates:
        return []
    unique = {}
    for c in candidates:
        unique.setdefault(offer_key(c), c)
    cands = list(unique.values())
    best_dist = min(c["_dist"] for c in cands)
    near = [c for c in cands if c["_dist"] <= best_dist + 0.2 + 1e-9]
    default = sorted(near, key=lambda o: (o["price"], o["_order"]))[0]
    rest = [c for c in cands if c is not default]
    rest.sort(key=lambda o: (round(o["_dist"], 6), o["price"], o["_order"]))
    return ([default] + rest)[:limit]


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
    parser.add_argument("--delay", type=float, default=0.08, help="pause between requests, seconds")
    parser.add_argument("--limit", type=int, default=20, help="search results per main query")
    args = parser.parse_args()

    ingredients = json.loads((ASSETS / "ingredients.json").read_text(encoding="utf-8"))
    old_products = json.loads((ASSETS / "products.json").read_text(encoding="utf-8"))
    rules = json.loads(RULES_FILE.read_text(encoding="utf-8"))["ingredients"]

    client = Magnit(store=args.store)
    print(f"magnit.ru: store={client.store}, version={client.version}, cookies={len(client.cookies)}")

    fetched = {}
    alternatives = {}
    missing = []
    targets = [ing for ing in ingredients if not ing.get("staple")]
    requests_made = 0
    for n, ing in enumerate(targets, 1):
        iid = ing["id"]
        rule = rules.get(iid)
        if not rule:
            missing.append(iid)
            print(f"  [{n:2d}/{len(targets)}] {iid}: NO RULE -> keep current product")
            continue
        max_alts = int(rule.get("maxAlternatives") or DEFAULT_MAX_ALTERNATIVES)
        alt_limit = min(MAX_SEARCH_LIMIT, int(rule.get("altLimit") or DEFAULT_ALT_LIMIT))
        alt_queries = list(rule.get("altQueries") or [])

        default = None
        all_candidates = []
        seen = set()
        last_error = None

        def add_candidates(items, base_order):
            added = []
            for cand in collect_candidates(ing, rule, items, base_order):
                key = offer_key(cand)
                if key in seen:
                    continue
                seen.add(key)
                added.append(cand)
            all_candidates.extend(added)
            return added

        # 1) default product: first main query that returns any matching product
        for query in rule["queries"]:
            try:
                response = client.search_with_retry(query, limit=args.limit)
            except Exception as exc:  # noqa: BLE001
                last_error = exc
                break
            requests_made += 1
            added = add_candidates(response.get("items") or [], len(all_candidates) * 100)
            if added:
                default = order_offers(added, max_alts)[0]
                break
            time.sleep(args.delay)

        # 2) broader alternatives only for rules that define altQueries (e.g. "молоко" for milk)
        if default is not None:
            for query in alt_queries:
                try:
                    response = client.search_with_retry(query, limit=alt_limit)
                except Exception as exc:  # noqa: BLE001
                    last_error = exc
                    break
                requests_made += 1
                add_candidates(response.get("items") or [], len(all_candidates) * 100)
                time.sleep(args.delay)

        if default is None:
            # fallback: maybe alternatives queries find something even if main queries did not
            ordered = order_offers(all_candidates, max_alts)
            if ordered:
                default = ordered[0]

        if default is None:
            missing.append(iid)
            extra = f" ({last_error})" if last_error else ""
            print(f"  [{n:2d}/{len(targets)}] {iid:22s} !! NOT FOUND{extra} -> keep current product")
            continue

        others = [c for c in all_candidates if offer_key(c) != offer_key(default)]
        others.sort(key=lambda o: (round(o["_dist"], 6), o["price"], o["_order"]))
        ordered = [default] + others
        uniq = []
        used = set()
        for o in ordered:
            k = offer_key(o)
            if k in used:
                continue
            used.add(k)
            uniq.append(o)
            if len(uniq) >= max_alts:
                break
        alts = [public_offer(o) for o in uniq]
        alternatives[iid] = alts
        fetched[iid] = alts[0]
        extra = f"  (+{len(alts) - 1} ещё)" if len(alts) > 1 else ""
        print(f"  [{n:2d}/{len(targets)}] {iid:22s} <- {price_text(alts[0]):40s} | {alts[0]['title'][:74]}{extra}")
        time.sleep(args.delay)

    products = [fetched.get(old["ingredientId"], old) for old in old_products]
    promo_count = sum(1 for p in products if p.get("oldPrice") and p.get("oldPrice") > p.get("price", 0))
    alt_total = sum(len(v) for v in alternatives.values())
    multi = sum(1 for v in alternatives.values() if len(v) >= 2)
    print(f"\nMatched {len(fetched)}/{len(targets)} ingredients; requests: {requests_made}; "
          f"promos: {promo_count}; missing: {missing}")
    print(f"Alternatives: {alt_total} products total, {multi} ingredients have 2+ options "
          f"(avg {alt_total / max(1, len(alternatives)):.1f}, max {max((len(v) for v in alternatives.values()), default=0)})")

    if args.dry_run:
        return 0 if not missing else 1

    (ASSETS / "products.json").write_text(json.dumps(products, ensure_ascii=False, indent=1), encoding="utf-8")
    (ASSETS / "product_alternatives.json").write_text(json.dumps(alternatives, ensure_ascii=False, indent=1), encoding="utf-8")
    meta = {
        "storeCode": client.store,
        "storeVersion": client.version,
        "source": "magnit.ru webgate /v2/goods/search",
        "fetchedAt": int(time.time() * 1000),
        "productsCount": len(fetched),
        "alternativesCount": alt_total,
        "totalCount": len(products),
    }
    (ASSETS / "magnet_meta.json").write_text(json.dumps(meta, ensure_ascii=False, indent=1), encoding="utf-8")
    shutil.copyfile(RULES_FILE, ASSETS / "magnit_rules.json")
    print("Written:", ", ".join(["products.json", "product_alternatives.json", "magnet_meta.json", "magnit_rules.json"]))
    return 0 if not missing else 1


if __name__ == "__main__":
    sys.exit(main())
