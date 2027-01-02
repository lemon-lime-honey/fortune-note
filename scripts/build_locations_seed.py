#!/usr/bin/env python3
"""
Generate bundled offline location seed CSV for Fortune Note Android app.

Orchestrates:
  - Overpass API dataset acquisition (`overpass_client`)
  - South Korea administrative boundary & railway station normalization (`kr_location_normalizer`)
  - Curated world major cities (`world_cities_data`)
  - Coordinate deduplication and CSV output (`android/app/src/main/assets/locations_seed.csv`)
"""

import csv
import time
from pathlib import Path

from kr_location_normalizer import (
    LocationRow,
    build_admin_boundary_index,
    extract_dong_and_station_rows,
    sanitize,
)
from overpass_client import BOUNDARIES_QUERY, LEAF_QUERY, fetch_overpass_json
from world_cities_data import WORLD_MAJOR_CITIES

ROOT_DIR = Path(__file__).resolve().parent.parent
OUTPUT_CSV = ROOT_DIR / "android" / "app" / "src" / "main" / "assets" / "locations_seed.csv"


def deduplicate_all_rows(rows: list[LocationRow]) -> list[tuple[str, str, str, str]]:
    seen: set[tuple[str, float, float]] = set()
    final_rows: list[tuple[str, str, str, str]] = []
    for kw, display_name, lat, lon in rows:
        if not display_name or not (-90.0 <= lat <= 90.0) or not (-180.0 <= lon <= 180.0):
            continue
        key = (display_name, round(lat, 3), round(lon, 3))
        if key in seen:
            continue
        seen.add(key)
        final_rows.append((sanitize(kw), sanitize(display_name), f"{lat:.4f}", f"{lon:.4f}"))
    return final_rows


def write_and_verify_csv(final_rows: list[tuple[str, str, str, str]]) -> None:
    OUTPUT_CSV.parent.mkdir(parents=True, exist_ok=True)
    with OUTPUT_CSV.open("w", encoding="utf-8", newline="") as handle:
        writer = csv.writer(handle)
        writer.writerow(["query", "displayName", "latitude", "longitude"])
        writer.writerows(final_rows)

    size_kb = OUTPUT_CSV.stat().st_size / 1024.0
    print(f"[SUCCESS] Wrote {len(final_rows)} locations to {OUTPUT_CSV} ({size_kb:.1f} KB)", flush=True)
    for keyword in ("킨텍스역", "강남역", "대화동", "역삼동", "판교역", "해운대구", "뉴욕"):
        matches = [r for r in final_rows if keyword in r[0] or keyword in r[1]]
        print(f"  Check '{keyword}': {len(matches)} matches -> {matches[:2]}", flush=True)


def main() -> None:
    t0 = time.time()
    boundary_elements = fetch_overpass_json(BOUNDARIES_QUERY, "KR_BOUNDARIES")
    boundaries = build_admin_boundary_index(boundary_elements)
    print(
        f"[KR_BOUNDARIES] admin_rows={len(boundaries.admin_rows)}, "
        f"L7_polys={len(boundaries.level7_polys)}, L6_polys={len(boundaries.level6_polys)}",
        flush=True,
    )

    time.sleep(2)
    leaf_elements = fetch_overpass_json(LEAF_QUERY, "KR_LEAF")
    dong_rows, station_rows = extract_dong_and_station_rows(leaf_elements, boundaries)
    print(
        f"[KR_LEAF] dongs={len(dong_rows)}, stations={len(station_rows)} (elapsed {time.time() - t0:.1f}s)",
        flush=True,
    )

    all_rows = boundaries.admin_rows + dong_rows + station_rows + WORLD_MAJOR_CITIES
    write_and_verify_csv(deduplicate_all_rows(all_rows))


if __name__ == "__main__":
    main()
