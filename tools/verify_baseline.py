#!/usr/bin/env python3
"""Verify normalized local baseline evidence; not proof of benchmark execution."""
import csv
import hashlib
import json
import math
import re
import sys
from datetime import datetime, timedelta
from pathlib import Path

MODES = {"Y1", "Y2", "Y2s", "Y3", "Y4"}
ARTIFACTS = {"corpus_manifest", "qrels", "queries", "results", "raw_results"}
MODEL_ROLES = {"vision", "text"}

def check_artifact(root, entry):
    if not isinstance(entry, dict) or not isinstance(entry.get("path"), str):
        raise ValueError("artifact path missing")
    relative = Path(entry["path"])
    if relative.is_absolute() or ".." in relative.parts:
        raise ValueError("artifact path must be relative and confined")
    path = (root / relative).resolve()
    if not path.is_relative_to(root) or not path.is_file() or path.stat().st_size == 0:
        raise ValueError("artifact missing, empty, or outside evidence directory")
    expected = entry.get("sha256")
    if not isinstance(expected, str) or not re.fullmatch(r"[0-9a-f]{64}", expected):
        raise ValueError("SHA-256 must be 64 lowercase hexadecimal characters")
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    if digest.hexdigest() != expected:
        raise ValueError("artifact SHA-256 mismatch: " + path.name)
    return path

def rows(path, required):
    with path.open(encoding="utf-8-sig", newline="") as stream:
        reader = csv.DictReader(stream, strict=True)
        fields = reader.fieldnames or []
        if len(fields) != len(set(fields)) or not set(required).issubset(fields):
            raise ValueError("invalid CSV header: " + path.name)
        for row in reader:
            if None in row or any(value is None for value in row.values()):
                raise ValueError("malformed CSV row: " + path.name)
            if any(not row[key].strip() for key in required):
                raise ValueError("blank required CSV field: " + path.name)
            yield row

def validate(manifest_path):
    manifest_path = Path(manifest_path).resolve()
    data = json.loads(manifest_path.read_text(encoding="utf-8-sig"))
    if not isinstance(data, dict) or data.get("schema_version") != 2:
        raise ValueError("schema_version 2 required")
    commit = data.get("v1_commit")
    if not isinstance(commit, str) or not re.fullmatch(r"[0-9a-f]{40}", commit) or commit == "0"*40:
        raise ValueError("real V1 commit SHA required")
    for key in ("device", "android_version", "run_date_utc", "protocol", "index_settings"):
        if not isinstance(data.get(key), str) or not data[key].strip():
            raise ValueError("missing " + key)
    stamp = datetime.fromisoformat(data["run_date_utc"].replace("Z", "+00:00"))
    if stamp.utcoffset() != timedelta(0) or "T" not in data["run_date_utc"]:
        raise ValueError("run_date_utc must be an ISO 8601 UTC timestamp")
    root = manifest_path.parent
    artifacts = data.get("artifacts")
    if not isinstance(artifacts, dict) or not ARTIFACTS.issubset(artifacts):
        raise ValueError("required artifact missing")
    paths = {key: check_artifact(root, artifacts[key]) for key in sorted(ARTIFACTS)}
    models = data.get("models")
    if not isinstance(models, list) or not models:
        raise ValueError("real model artifacts required")
    roles = set()
    model_paths = []
    for model in models:
        path = check_artifact(root, model)
        role = model.get("role")
        if not isinstance(role, str) or not role.strip() or role in roles:
            raise ValueError("missing or duplicate model role")
        roles.add(role)
        model_paths.append(path)
    if not MODEL_ROLES.issubset(roles):
        raise ValueError("vision and text model roles required")
    all_paths = list(paths.values()) + model_paths
    if len(set(all_paths)) != len(all_paths) or manifest_path in all_paths:
        raise ValueError("evidence files must be distinct")

    media_ids = set()
    for row in rows(paths["corpus_manifest"], {"media_id"}):
        key = row["media_id"]
        if key in media_ids:
            raise ValueError("duplicate corpus media_id")
        media_ids.add(key)
    if not media_ids:
        raise ValueError("empty corpus")
    query_ids = [row["query_id"] for row in rows(paths["queries"], {"query_id", "query_text"})]
    if len(query_ids) != 100 or len(set(query_ids)) != 100:
        raise ValueError("exactly 100 unique query IDs required")
    query_set = set(query_ids)
    judged = set()
    judged_queries = set()
    for row in rows(paths["qrels"], {"query_id", "media_id", "relevance"}):
        pair = (row["query_id"], row["media_id"])
        if pair in judged or pair[0] not in query_set or pair[1] not in media_ids:
            raise ValueError("duplicate or unknown qrels ID")
        grade = float(row["relevance"])
        if not math.isfinite(grade) or grade < 0 or not grade.is_integer():
            raise ValueError("invalid relevance grade")
        judged.add(pair)
        judged_queries.add(pair[0])
    if judged_queries != query_set:
        raise ValueError("qrels must cover every query (explicit zero grade allowed)")

    expected = {(mode, q) for mode in MODES for q in query_ids}
    observed = set()
    metrics = {"ndcg_at_10", "recall_at_10", "mrr"}
    for row in rows(paths["results"], metrics | {"method", "query_id", "latency_ms"}):
        pair = (row["method"], row["query_id"])
        if pair not in expected or pair in observed:
            raise ValueError("unexpected or duplicate result: " + str(pair))
        for key in metrics:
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

def main():
    try:
        if len(sys.argv) != 2:
            raise ValueError("usage: verify_baseline.py evidence/local/manifest.json")
        print("Evidence structure and hashes PASS; normalized rows:", validate(sys.argv[1]))
        print("Not a benchmark execution or human/device acceptance.")
        return 0
    except (OSError, ValueError, TypeError, KeyError, AttributeError, csv.Error) as exc:
        print("BLOCKED:", exc, file=sys.stderr)
        return 1

if __name__ == "__main__":
    sys.exit(main())
