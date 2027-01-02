"""Overpass API HTTP client and OSM query definitions for South Korea location seeds."""

import json
import sys
import time
import urllib.parse
import urllib.request

OVERPASS_ENDPOINTS = (
    "https://overpass-api.de/api/interpreter",
    "https://overpass.private.coffee/api/interpreter",
)

USER_AGENT = "FortuneNoteSeedBuilder/0.1.0 (offline-ephemeris-dataset)"

BOUNDARIES_QUERY = """
[out:json][timeout:120];
area["ISO3166-1"="KR"][admin_level=2]->.kr;
rel["boundary"="administrative"]["admin_level"="4"](area.kr);
out center tags;
rel["boundary"="administrative"]["admin_level"~"^(6|7)$"](area.kr);
out geom;
"""

LEAF_QUERY = """
[out:json][timeout:120];
area["ISO3166-1"="KR"][admin_level=2]->.kr;
(
  rel["boundary"="administrative"]["admin_level"="8"](area.kr);
  rel["boundary"="legal"](area.kr);
  node["railway"~"^(station|halt)$"](area.kr);
  way["railway"~"^(station|halt)$"](area.kr);
  rel["railway"~"^(station|halt)$"](area.kr);
);
out center tags;
"""


def _post_overpass_once(endpoint: str, payload: bytes, timeout_sec: int = 180) -> list[dict]:
    req = urllib.request.Request(
        endpoint,
        data=payload,
        headers={"User-Agent": USER_AGENT},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=timeout_sec) as resp:
        data = json.loads(resp.read().decode("utf-8"))
    elements = data.get("elements", [])
    if not elements:
        raise RuntimeError(f"Empty elements returned (remark={data.get('remark')})")
    return elements


def fetch_overpass_json(query: str, label: str) -> list[dict]:
    payload = urllib.parse.urlencode({"data": query}).encode("utf-8")
    last_err: Exception | None = None
    for endpoint in OVERPASS_ENDPOINTS:
        for attempt in range(2):
            try:
                print(f"[{label}] Fetching from {endpoint} (attempt {attempt + 1})...", flush=True)
                return _post_overpass_once(endpoint, payload)
            except Exception as exc:
                last_err = exc
                print(f"[{label}] Warning: {endpoint} failed: {exc}", file=sys.stderr, flush=True)
                time.sleep(3)
    raise RuntimeError(f"Overpass fetch failed for {label}: {last_err}")
