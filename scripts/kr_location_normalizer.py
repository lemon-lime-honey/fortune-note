"""Pure domain normalization and polygon containment matching for South Korea OSM locations."""

from dataclasses import dataclass, field

from osm_geometry import PolygonBoundary, build_polygon, find_containing_polygon

LocationRow = tuple[str, str, float, float]

KR_PROVINCE_SHORT = {
    "서울특별시": "서울",
    "부산광역시": "부산",
    "대구광역시": "대구",
    "인천광역시": "인천",
    "광주광역시": "광주",
    "대전광역시": "대전",
    "울산광역시": "울산",
    "세종특별자치시": "세종",
    "경기도": "경기",
    "강원특별자치도": "강원",
    "강원도": "강원",
    "충청북도": "충북",
    "충청남도": "충남",
    "전북특별자치도": "전북",
    "전라북도": "전북",
    "전라남도": "전남",
    "경상북도": "경북",
    "경상남도": "경남",
    "제주특별자치도": "제주",
}

MOIS_PROVINCE_PREFIX = {
    "11": "서울특별시",
    "26": "부산광역시",
    "27": "대구광역시",
    "28": "인천광역시",
    "29": "광주광역시",
    "30": "대전광역시",
    "31": "울산광역시",
    "36": "세종특별자치시",
    "41": "경기도",
    "42": "강원특별자치도",
    "43": "충청북도",
    "44": "충청남도",
    "45": "전북특별자치도",
    "46": "전라남도",
    "47": "경상북도",
    "48": "경상남도",
    "50": "제주특별자치도",
    "51": "강원특별자치도",
    "52": "전북특별자치도",
}

ADMIN_SUFFIXES = ("특별시", "광역시", "특별자치시", "시", "군", "구")


@dataclass(frozen=True)
class AdminBoundaryIndex:
    admin_rows: list[LocationRow]
    level7_polys: list[PolygonBoundary]
    level6_polys: list[PolygonBoundary]


@dataclass
class LeafCollection:
    dong_rows: list[LocationRow] = field(default_factory=list)
    dedup_stations: list[dict] = field(default_factory=list)


def sanitize(text: str) -> str:
    cleaned = text.replace(",", " ").replace("\t", " ").replace("\n", " ").replace("\r", " ")
    return " ".join(cleaned.split()).strip()


def has_hangul(text: str) -> bool:
    return any("\uac00" <= ch <= "\ud7a3" for ch in text)


def is_in_korea_bbox(lat: float, lon: float) -> bool:
    return 32.5 <= lat <= 39.0 and 124.0 <= lon <= 132.5


def extract_coords(el: dict) -> tuple[float | None, float | None]:
    if "lat" in el and "lon" in el:
        return float(el["lat"]), float(el["lon"])
    center = el.get("center")
    if isinstance(center, dict) and "lat" in center and "lon" in center:
        return float(center["lat"]), float(center["lon"])
    bounds = el.get("bounds")
    if isinstance(bounds, dict) and "minlat" in bounds and "maxlat" in bounds:
        return (
            (float(bounds["minlat"]) + float(bounds["maxlat"])) / 2.0,
            (float(bounds["minlon"]) + float(bounds["maxlon"])) / 2.0,
        )
    return None, None


def strip_admin_suffix(name: str) -> str:
    for suffix in ADMIN_SUFFIXES:
        if len(name) > len(suffix) + 1 and name.endswith(suffix):
            return name[: -len(suffix)]
    return name


def normalize_station_name(raw_name: str) -> str:
    name = sanitize(raw_name)
    if not name:
        return ""
    if "(" in name and ")" in name:
        base = name.split("(")[0].strip()
        if base and has_hangul(base):
            name = base
    if has_hangul(name) and not name.endswith("역"):
        return f"{name}역"
    return name


def get_mois_code(tags: dict) -> str:
    for key in ("ref:KR:mois:admin", "ref:KR:mois:legal", "ref"):
        val = str(tags.get(key, "")).strip()
        if len(val) >= 5 and val[:5].isdigit():
            return val
    return ""


def partition_boundary_elements(
    elements: list[dict],
) -> tuple[list[LocationRow], dict[str, tuple[str, str]], list[tuple], list[tuple]]:
    prov_rows: list[LocationRow] = []
    city_by_prefix4: dict[str, tuple[str, str]] = {}
    level6_items: list[tuple] = []
    level7_items: list[tuple] = []

    for el in elements:
        tags = el.get("tags", {})
        lvl = tags.get("admin_level", "")
        name_ko = sanitize(tags.get("name:ko") or tags.get("name") or "")
        lat, lon = extract_coords(el)
        if not name_ko or lat is None or lon is None or not is_in_korea_bbox(lat, lon):
            continue
        name_en = sanitize(tags.get("name:en") or "")
        code = get_mois_code(tags)

        if lvl == "4":
            short_p = KR_PROVINCE_SHORT.get(name_ko, name_ko)
            prov_rows.append((sanitize(f"{short_p} {name_ko} {name_en}"), name_ko, lat, lon))
        elif lvl == "6":
            prov = MOIS_PROVINCE_PREFIX.get(code[:2], "")
            if len(code) >= 4:
                city_by_prefix4[code[:4]] = (prov, name_ko)
            level6_items.append((el, name_ko, name_en, prov, lat, lon))
        elif lvl == "7":
            level7_items.append((el, name_ko, name_en, code, lat, lon))

    return prov_rows, city_by_prefix4, level6_items, level7_items


def build_level6_polys(level6_items: list[tuple]) -> tuple[list[LocationRow], list[PolygonBoundary]]:
    rows: list[LocationRow] = []
    polys: list[PolygonBoundary] = []
    for el, name_ko, name_en, prov, lat, lon in level6_items:
        full_name = f"{prov} {name_ko}".strip() if prov and prov != name_ko else name_ko
        short_p = KR_PROVINCE_SHORT.get(prov, "")
        rows.append((sanitize(f"{strip_admin_suffix(name_ko)} {name_ko} {short_p} {name_en}"), full_name, lat, lon))
        poly = build_polygon(el, "6", full_name, prov, lat, lon)
        if poly is not None:
            polys.append(poly)
    return rows, polys


def build_level7_polys(
    level7_items: list[tuple],
    city_by_prefix4: dict[str, tuple[str, str]],
    level6_polys: list[PolygonBoundary],
) -> tuple[list[LocationRow], list[PolygonBoundary]]:
    rows: list[LocationRow] = []
    polys: list[PolygonBoundary] = []
    for el, name_ko, name_en, code, lat, lon in level7_items:
        prov, city_name = city_by_prefix4.get(code[:4], ("", ""))
        if not prov:
            parent = find_containing_polygon(lat, lon, [], level6_polys)
            if parent is not None:
                prov = parent.province
                city_name = parent.full_name.removeprefix(prov).strip()
        full_name = " ".join(dict.fromkeys(p for p in (prov, city_name, name_ko) if p))
        short_p = KR_PROVINCE_SHORT.get(prov, "")
        kw = sanitize(f"{strip_admin_suffix(name_ko)} {name_ko} {city_name} {short_p} {name_en}")
        rows.append((kw, full_name, lat, lon))
        poly = build_polygon(el, "7", full_name, prov, lat, lon)
        if poly is not None:
            polys.append(poly)
    return rows, polys


def build_admin_boundary_index(boundary_elements: list[dict]) -> AdminBoundaryIndex:
    prov_rows, city_by_prefix4, level6_items, level7_items = partition_boundary_elements(boundary_elements)
    l6_rows, level6_polys = build_level6_polys(level6_items)
    l7_rows, level7_polys = build_level7_polys(level7_items, city_by_prefix4, level6_polys)
    return AdminBoundaryIndex(
        admin_rows=prov_rows + l6_rows + l7_rows,
        level7_polys=level7_polys,
        level6_polys=level6_polys,
    )


def merge_station_into(deduped: list[dict], st: dict) -> None:
    for existing in deduped:
        same_place = (
            existing["name"] == st["name"]
            and abs(existing["lat"] - st["lat"]) < 0.004
            and abs(existing["lon"] - st["lon"]) < 0.004
        )
        if not same_place:
            continue
        if st["name_en"] and st["name_en"] not in existing["name_en"]:
            existing["name_en"] = sanitize(f"{existing['name_en']} {st['name_en']}")
        if st["network"] and st["network"] not in existing["network"]:
            existing["network"] = sanitize(f"{existing['network']} {st['network']}")
        return
    deduped.append(st)


def format_station_rows(dedup_stations: list[dict]) -> list[LocationRow]:
    rows: list[LocationRow] = []
    for st in dedup_stations:
        display_name = f"{st['name']} ({st['region']})" if st["region"] else st["name"]
        base = st["name"][:-1] if st["name"].endswith("역") and len(st["name"]) > 2 else st["name"]
        kw = sanitize(f"{st['name']} {base} {st['name_en']} {st['network']}")
        rows.append((kw, display_name, st["lat"], st["lon"]))
    return rows


def process_leaf_element(
    el: dict,
    boundaries: AdminBoundaryIndex,
    collected: LeafCollection,
) -> None:
    tags = el.get("tags", {})
    name_ko = sanitize(tags.get("name:ko") or tags.get("name") or "")
    lat, lon = extract_coords(el)
    if not name_ko or lat is None or lon is None or not is_in_korea_bbox(lat, lon):
        return

    parent = find_containing_polygon(lat, lon, boundaries.level7_polys, boundaries.level6_polys)
    region = parent.full_name if parent else ""
    short_p = KR_PROVINCE_SHORT.get(parent.province, "") if parent else ""
    name_en = sanitize(tags.get("name:en") or "")

    if tags.get("railway") in ("station", "halt"):
        st_name = normalize_station_name(name_ko) if has_hangul(name_ko) else ""
        if st_name:
            network = sanitize(tags.get("network") or tags.get("operator") or "")
            merge_station_into(
                collected.dedup_stations,
                {"name": st_name, "name_en": name_en, "network": network, "region": region, "lat": lat, "lon": lon},
            )
        return

    boundary = tags.get("boundary", "")
    if (boundary == "administrative" and tags.get("admin_level") == "8") or boundary == "legal":
        full_name = f"{region} {name_ko}".strip()
        collected.dong_rows.append((sanitize(f"{name_ko} {short_p} {name_en}"), full_name, lat, lon))


def extract_dong_and_station_rows(
    leaf_elements: list[dict],
    boundaries: AdminBoundaryIndex,
) -> tuple[list[LocationRow], list[LocationRow]]:
    collected = LeafCollection()
    for el in leaf_elements:
        process_leaf_element(el, boundaries, collected)
    return collected.dong_rows, format_station_rows(collected.dedup_stations)
