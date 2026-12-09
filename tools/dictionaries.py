import gzip, hashlib, pathlib, sqlite3, urllib.request, tempfile

ASSETS = pathlib.Path("app/src/main/assets")
BASE = "https://raw.githubusercontent.com/eugenysilin/russian-ukrainian-stress-data/main/"
CHECKS = {
    "ru": "adf32b9cd1059597a14519a8f9348f9dc53e9dfb79e0e42989e884e108f41185",
    "uk": "80484623e66283da1b5d04778d3a55b3e2f0c2d6a441910ed1e2d996bf1e61d3",
}
VOWELS = "аеёиоуыэюяіїє"
MAPPING = {
    "а": "A", "я": "A", "о": "O", "ё": "O", "е": "E", "э": "E",
    "є": "E", "и": "I", "і": "I", "ї": "I", "ы": "Y", "у": "U", "ю": "U",
}
CONS = {
    "б": "P", "п": "P", "в": "F", "ф": "F", "г": "K", "ґ": "K",
    "к": "K", "д": "T", "т": "T", "ж": "SH", "ш": "SH", "з": "S",
    "с": "S", "й": "J", "л": "L", "м": "M", "н": "N", "р": "R",
    "х": "KH", "ц": "TS", "ч": "CH", "щ": "SHCH",
}


def row(lang, word, stress_position):
    if not 0 < stress_position <= len(word) or word[stress_position - 1] not in VOWELS:
        return None
    if not all(char in VOWELS or char in CONS or char in "ьъ-'’" for char in word):
        return None
    # Store the unmarked spelling once and the zero-based stressed-vowel index.
    # The combining acute accent is reconstructed by Lexicon when reading.
    return (
        lang,
        word,
        stress_position - 1,
        "Y" if lang == "uk" and word[stress_position - 1] == "и" else MAPPING[word[stress_position - 1]],
        next((CONS[char] for char in reversed(word[stress_position:]) if char in CONS), ""),
        sum(char in VOWELS for char in word),
    )


def build():
    ASSETS.mkdir(parents=True, exist_ok=True)
    target = ASSETS / "slavic.db"
    target.unlink(missing_ok=True)
    db = sqlite3.connect(target)
    db.execute("""
        CREATE TABLE words(
            lang TEXT NOT NULL,
            plain TEXT NOT NULL,
            stress INTEGER NOT NULL,
            vowel TEXT NOT NULL,
            ending TEXT NOT NULL,
            syllables INTEGER NOT NULL,
            PRIMARY KEY(lang, plain, stress)
        ) WITHOUT ROWID
    """)
    for lang, checksum in CHECKS.items():
        with tempfile.NamedTemporaryFile() as temp:
            with urllib.request.urlopen(BASE + f"data/{lang}-stress-dict.gz", timeout=120) as response:
                compressed = response.read()
            assert hashlib.sha256(compressed).hexdigest() == checksum, "Dictionary checksum mismatch"
            temp.write(compressed)
            temp.flush()
            count = 0
            batch = []
            with gzip.open(temp.name, "rt", encoding="utf8") as lines:
                for line in lines:
                    parts = line.rstrip("\n").split("\t")
                    if len(parts) != 2 or not parts[1].isdigit():
                        continue
                    item = row(lang, parts[0], int(parts[1]))
                    if item:
                        batch.append(item)
                    if len(batch) >= 10000:
                        db.executemany("INSERT OR IGNORE INTO words VALUES(?,?,?,?,?,?)", batch)
                        count += len(batch)
                        batch.clear()
            if batch:
                db.executemany("INSERT OR IGNORE INTO words VALUES(?,?,?,?,?,?)", batch)
                count += len(batch)
            assert count > 100000, (lang, count)
            print(lang, "source entries processed:", count)
    # The primary key also serves word lookup. Two covering search indexes
    # replace four large secondary indexes from the previous schema.
    db.executescript("""
        CREATE INDEX by_suffix3 ON words(lang, substr(plain, -3));
        CREATE INDEX by_both ON words(lang, vowel, ending, syllables);
        ANALYZE;
    """)
    db.execute("VACUUM")
    db.execute("PRAGMA optimize")
    counts = db.execute("SELECT lang, COUNT(*) FROM words GROUP BY lang").fetchall()
    total = sum(count for _, count in counts)
    print("Optimized SQLite rows:", counts, "total:", total, "file bytes:", target.stat().st_size)
    db.close()
    (ASSETS / "Slavic-LICENSE.txt").write_bytes(
        urllib.request.urlopen(BASE + "LICENSE", timeout=60).read()
    )
    (ASSETS / "Slavic-ATTRIBUTION.txt").write_text(
        "Wiktionary contributors, via https://github.com/eugenysilin/russian-ukrainian-stress-data "
        "(CC BY-SA 4.0). Modified: filtered rows, stored stress offsets, and SQLite indexing. "
        "Derived database CC BY-SA 4.0. Rebuild with tools/dictionaries.py. "
        "Source: https://www.wiktionary.org/\\n",
        encoding="utf-8",
    )


if __name__ == "__main__":
    build()
