#!/usr/bin/env python3
"""Validate a local F00 evidence package. Does not run V1 or certify relevance."""
import csv
import hashlib
import json
import math
import re
import sys
from pathlib import Path

MODES = {"Y1", "Y2", "Y2s", "Y3", "Y4"}
ARTIFACTS = {"corpus_manifest", "qrels", "queries", "results"}

def check_artifact(root, entry):
    if not isinstance(entry, dict) or not isinstance(entry.get("path"), str):
        raise ValueError("artifact path missing")
    path = (root / entry["path"]).resolve()
    if not path.is_relative_to(root) or not path.is_file() or path.stat().st_size == 0:
        raise ValueError("artifact missing, empty, or outside evidence directory")
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    if digest.hexdigest() != entry.get("sha256"):
        raise ValueError("artifact SHA-256 mismatch: " + path.name)
    return path

def validate(manifest_path):
    manifest_path = Path(manifest_path).resolve()
    data = json.loads(manifest_path.read_text(encoding="utf-8"))
    if not re.fullmatch(r"[0-9a-f]{40}", data.get("v1_commit") or ""):
        raise ValueError("real V1 commit SHA required")
    for key in ("device", "android_version", "run_date_utc", "protocol"):
        if not isinstance(data.get(key), str) or not data[key].strip():
            raise ValueError("missing " + key)
    root = manifest_path.parent
    artifacts = data.get("artifacts", {})
    if not ARTIFACTS.issubset(artifacts):
        raise ValueError("required artifact missing")
    paths = {key: check_artifact(root, artifacts[key]) for key in ARTIFACTS}
    if not isinstance(data.get("models"), list) or not data["models"]:
        raise ValueError("real model artifacts required")
    for model in data["models"]:
        check_artifact(root, model)
    with paths["queries"].open(encoding="utf-8", newline="") as stream:
        query_ids = [row["query_id"] for row in csv.DictReader(stream)]
    if len(query_ids) != 100 or len(set(query_ids)) != 100 or any(not x.strip() for x in query_ids):
        raise ValueError("exactly 100 unique query IDs required")
    expected = {(mode, q) for mode in MODES for q in query_ids}
    observed = set()
    with paths["results"].open(encoding="utf-8", newline="") as stream:
        for row in csv.DictReader(stream):
            pair = (row["method"], row["query_id"])
            if pair not in expected or pair in observed:
                raise ValueError("unexpected or duplicate result: " + str(pair))
            for key in ("ndcg_at_10", "recall_at_10", "mrr"):
                value = float(row[key])
                if not math.isfinite(value) or not 0 <= value <= 1:
                    raise ValueError("invalid " + key)
            latency = float(row["latency_ms"])
            if not math.isfinite(latency) or latency < 0:
                raise ValueError("invalid latency")
            observed.add(pair)
    if observed != expected:
        raise ValueError("missing results: " + str(len(expected - observed)))
    return len(observed)

if __name__ == "__main__":
    try:
        if len(sys.argv) != 2:
            raise ValueError("usage: verify_baseline.py evidence/local/manifest.json")
        print("Evidence structure and hashes PASS; normalized rows:", validate(sys.argv[1]))
        print("Not a benchmark execution or human/device acceptance.")
    except (OSError, ValueError, TypeError, KeyError, AttributeError, csv.Error) as exc:
        print("BLOCKED:", exc, file=sys.stderr)
        sys.exit(1)
