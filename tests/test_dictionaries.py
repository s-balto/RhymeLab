#!/usr/bin/env python3
"""Check that the compact Slavic DB preserves the complete source lexicon and indexed lookups."""
import pathlib
import sqlite3

DB = pathlib.Path(__file__).resolve().parents[1] / "app/src/main/assets/slavic.db"
if not DB.exists():
    raise SystemExit("slavic.db was not generated")

connection = sqlite3.connect(DB)
counts = dict(connection.execute("SELECT lang, COUNT(*) FROM words GROUP BY lang"))
expected = {"ru": 3015599, "uk": 542260}
if counts != expected:
    raise SystemExit(f"Dictionary row counts changed: {counts}; expected {expected}")

columns = {row[1] for row in connection.execute("PRAGMA table_info(words)")}
required = {"lang", "plain", "stress", "vowel", "ending", "syllables"}
if columns != required:
    raise SystemExit(f"Unexpected compact schema: {columns}")
indexes = {row[1] for row in connection.execute("PRAGMA index_list(words)")}
if not {"by_suffix3", "by_both"}.issubset(indexes):
    raise SystemExit(f"Missing search indexes: {indexes}")
if len(indexes) != 3:  # two search indexes plus the WITHOUT ROWID primary key
    raise SystemExit(f"Unexpected redundant indexes: {indexes}")

lookup_plan = " ".join(
    row[3] for row in connection.execute(
        "EXPLAIN QUERY PLAN SELECT plain,stress FROM words WHERE lang='ru' AND plain='море'"
    )
)
suffix_plan = " ".join(
    row[3] for row in connection.execute(
        "EXPLAIN QUERY PLAN SELECT plain,stress FROM words WHERE lang='ru' AND substr(plain,-3)='оре'"
    )
)
rhyme_plan = " ".join(
    row[3] for row in connection.execute(
        "EXPLAIN QUERY PLAN SELECT plain,stress FROM words "
        "WHERE lang='ru' AND vowel IN ('A','E','I') AND ending='T'"
    )
)
if "PRIMARY KEY" not in lookup_plan or "by_suffix3" not in suffix_plan or "by_both" not in rhyme_plan:
    raise SystemExit(f"Search indexes not selected: {lookup_plan}; {suffix_plan}; {rhyme_plan}")

invalid = connection.execute(
    "SELECT COUNT(*) FROM words WHERE stress < 0 OR stress >= length(plain)"
).fetchone()[0]
if invalid:
    raise SystemExit(f"Invalid stress offsets: {invalid}")

print(f"Compact Slavic DB OK: {sum(counts.values()):,} entries; indexed lookup and rhyme plans verified")
connection.close()
