#!/usr/bin/env python3
"""Validate the bundled Russian/English slang lexicon."""
import csv
import pathlib
import sys

path = pathlib.Path(__file__).resolve().parents[1] / "app/src/main/assets/slang.tsv"
with path.open(encoding="utf-8", newline="") as stream:
    rows = list(csv.DictReader(stream, delimiter="\t"))

required = {"word", "language", "meaning", "category", "variants", "era", "register", "genres", "status"}
if not rows or set(rows[0]) != required:
    raise SystemExit("Invalid slang TSV header or empty dataset")
if len(rows) < 80:
    raise SystemExit(f"Slang dataset unexpectedly small: {len(rows)}")

seen = set()
for number, row in enumerate(rows, start=2):
    if any(not row[key].strip() for key in required):
        raise SystemExit(f"Empty field at TSV line {number}")
    if row["language"] not in {"ru", "en"}:
        raise SystemExit(f"Unsupported language at TSV line {number}: {row['language']}")
    key = (row["language"], row["word"].casefold())
    if key in seen:
        raise SystemExit(f"Duplicate headword at TSV line {number}: {key}")
    seen.add(key)
    if "|" in row["meaning"]:
        raise SystemExit(f"Unexpected delimiter in meaning at TSV line {number}")

print(f"Slang lexicon OK: {len(rows)} entries ({sum(r['language']=='ru' for r in rows)} RU, {sum(r['language']=='en' for r in rows)} EN)")
