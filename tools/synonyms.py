#!/usr/bin/env python3
"""Build the offline Russian synonym database from the MIT-licensed Abramov JSON."""
import json
import pathlib
import sqlite3
import urllib.request

ROOT = pathlib.Path(__file__).resolve().parents[1]
ASSETS = ROOT / "app" / "src" / "main" / "assets"
SOURCE = "https://raw.githubusercontent.com/egorkaru/synonym_dictionary/7e84f72746a7a9f3c25e060281f282718d2ec30e/dictionary.json"
LICENSE = "https://raw.githubusercontent.com/egorkaru/synonym_dictionary/7e84f72746a7a9f3c25e060281f282718d2ec30e/LICENSE"


def clean(value):
    if not isinstance(value, str):
        return ""
    return " ".join(value.strip().lower().replace("ё", "е").split())


def build():
    ASSETS.mkdir(parents=True, exist_ok=True)
    request = urllib.request.Request(SOURCE, headers={"User-Agent": "RhymeLab-build"})
    with urllib.request.urlopen(request, timeout=90) as response:
        payload = json.load(response)
    entries = payload.get("wordlist", [])
    if len(entries) < 10000:
        raise RuntimeError(f"Unexpected synonym source size: {len(entries)}")

    target = ASSETS / "synonyms.db"
    target.unlink(missing_ok=True)
    db = sqlite3.connect(target)
    db.executescript("""
        PRAGMA journal_mode=OFF;
        PRAGMA synchronous=OFF;
        CREATE TABLE groups(
            id INTEGER PRIMARY KEY,
            name TEXT NOT NULL,
            normalized TEXT NOT NULL,
            definition TEXT NOT NULL
        );
        CREATE TABLE terms(
            group_id INTEGER NOT NULL,
            term TEXT NOT NULL,
            normalized TEXT NOT NULL,
            relation TEXT NOT NULL,
            FOREIGN KEY(group_id) REFERENCES groups(id)
        );
    """)
    group_rows, term_rows = [], []
    for entry in entries:
        name = str(entry.get("name", "")).strip()
        normalized = clean(name)
        if not normalized:
            continue
        synonyms = entry.get("synonyms", [])
        similars = entry.get("similars", [])
        if not isinstance(synonyms, list):
            synonyms = []
        if not isinstance(similars, list):
            similars = []
        group_id = int(entry.get("id", len(group_rows)))
        definition = str(entry.get("definition", "")).strip()
        group_rows.append((group_id, name, normalized, definition))
        seen = set()
        for relation, values in (("synonym", synonyms), ("similar", similars)):
            for value in values:
                term = str(value).strip()
                norm = clean(term)
                if not norm or norm == normalized or norm in seen:
                    continue
                seen.add(norm)
                term_rows.append((group_id, term, norm, relation))
        if len(group_rows) >= 1000:
            db.executemany("INSERT INTO groups VALUES(?,?,?,?)", group_rows)
            db.executemany("INSERT INTO terms VALUES(?,?,?,?)", term_rows)
            group_rows.clear()
            term_rows.clear()
    if group_rows:
        db.executemany("INSERT INTO groups VALUES(?,?,?,?)", group_rows)
    if term_rows:
        db.executemany("INSERT INTO terms VALUES(?,?,?,?)", term_rows)
    db.executescript("""
        CREATE INDEX groups_normalized ON groups(normalized);
        CREATE INDEX terms_normalized ON terms(normalized);
        CREATE INDEX terms_group_relation ON terms(group_id, relation);
        PRAGMA user_version=1;
    """)
    db.commit()
    db.execute("VACUUM")
    count = db.execute("SELECT COUNT(*) FROM groups").fetchone()[0]
    relations = db.execute("SELECT COUNT(*) FROM terms").fetchone()[0]
    db.close()
    if count < 10000 or relations < 10000:
        raise RuntimeError("Generated synonym database is unexpectedly small")

    for url, filename in ((LICENSE, "Synonyms-LICENSE.txt"),):
        req = urllib.request.Request(url, headers={"User-Agent": "RhymeLab-build"})
        with urllib.request.urlopen(req, timeout=30) as response:
            (ASSETS / filename).write_bytes(response.read())
    (ASSETS / "Synonyms-ATTRIBUTION.txt").write_text(
        "Russian synonym data: Dictionary of Russian synonyms and similar-in-meaning "
        "expressions by N. Abramov (1999), JSON conversion by Egor Rudinsky / Aleksandr Ilin. "
        "Source: https://github.com/egorkaru/synonym_dictionary . "
        "The converted dictionary JSON is distributed under the MIT License; see "
        "Synonyms-LICENSE.txt. RhymeLab stores a normalized SQLite derivative.\n",
        encoding="utf-8",
    )
    print(f"Built Russian synonym database: {count} headwords, {relations} relations, "
          f"{target.stat().st_size} bytes")


if __name__ == "__main__":
    build()
