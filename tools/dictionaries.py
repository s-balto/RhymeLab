import gzip, hashlib, pathlib, sqlite3, urllib.request, tempfile
A=pathlib.Path('app/src/main/assets'); base='https://raw.githubusercontent.com/eugenysilin/russian-ukrainian-stress-data/main/'
checks={'ru':'adf32b9cd1059597a14519a8f9348f9dc53e9dfb79e0e42989e884e108f41185','uk':'80484623e66283da1b5d04778d3a55b3e2f0c2d6a441910ed1e2d996bf1e61d3'}
vowels='аеёиоуыэюяіїє'
mapping={'а':'A','я':'A','о':'O','ё':'O','е':'E','э':'E','є':'E','и':'I','і':'I','ї':'I','ы':'Y','у':'U','ю':'U'}
cons={'б':'P','п':'P','в':'F','ф':'F','г':'K','ґ':'K','к':'K','д':'T','т':'T','ж':'SH','ш':'SH','з':'S','с':'S','й':'J','л':'L','м':'M','н':'N','р':'R','х':'KH','ц':'TS','ч':'CH','щ':'SHCH'}
def row(lang,w,p):
    if not 0<p<=len(w) or w[p-1] not in vowels or not all(c in vowels or c in cons or c in "ьъ-'’" for c in w): return None
    return lang,w,w[:p]+'\u0301'+w[p:], ('Y' if lang=='uk' and w[p-1]=='и' else mapping[w[p-1]]),next((cons[c] for c in reversed(w[p:]) if c in cons),'') , sum(c in vowels for c in w), w[-3:], w[-2:]
def build():
    out=A/'slavic.db'; out.unlink(missing_ok=True); db=sqlite3.connect(out)
    db.execute('create table words(lang text, plain text, marked text, vowel text, ending text, syllables integer, suffix3 text, suffix2 text, primary key(lang,marked)) without rowid')
    for lang,sha in checks.items():
        with tempfile.NamedTemporaryFile() as f:
            with urllib.request.urlopen(base+'data/'+lang+'-stress-dict.gz',timeout=120) as r: data=r.read()
            assert hashlib.sha256(data).hexdigest()==sha, 'Dictionary checksum mismatch'
            f.write(data); f.flush(); count=0; batch=[]
            with gzip.open(f.name,'rt',encoding='utf8') as lines:
                for line in lines:
                    parts=line.rstrip('\n').split('\t')
                    if len(parts)!=2 or not parts[1].isdigit(): continue
                    item=row(lang,parts[0],int(parts[1]))
                    if item: batch.append(item)
                    if len(batch)>=10000: db.executemany('insert or ignore into words values(?,?,?,?,?,?,?,?)',batch); count+=len(batch);batch=[]
            db.executemany('insert or ignore into words values(?,?,?,?,?,?,?,?)',batch);count+=len(batch); assert count>100000,(lang,count); print(lang,count)
    db.executescript('create index by_suffix3 on words(lang,suffix3); create index by_suffix2 on words(lang,suffix2); create index by_both on words(lang,vowel,ending,syllables); create index lookup on words(lang,plain); create index by_ending on words(lang,ending,syllables); ANALYZE;');db.execute('VACUUM');db.execute('PRAGMA optimize');db.commit(); sizes=db.execute('select lang,count(*) from words group by lang').fetchall(); print('Optimized SQLite rows:',sizes,'file bytes:',out.stat().st_size);db.close()
    (A/'Slavic-LICENSE.txt').write_bytes(urllib.request.urlopen(base+'LICENSE',timeout=60).read())
    (A/'Slavic-ATTRIBUTION.txt').write_text('Wiktionary contributors, via https://github.com/eugenysilin/russian-ukrainian-stress-data (CC BY-SA 4.0). Modified: filtered rows, accent insertion and SQLite indexing. Derived database CC BY-SA 4.0. Rebuild with tools/dictionaries.py. Source: https://www.wiktionary.org/\n')
if __name__=='__main__': build()
