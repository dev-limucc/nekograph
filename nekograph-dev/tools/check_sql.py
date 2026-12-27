"""Runs every CREATE of NekoDb in memory and checks our INSERT, SELECT, UPDATE and DELETE texts against it."""
import pathlib, re, sqlite3
root = pathlib.Path(__file__).parent.parent / 'staging/src/org/nekograph'
db = sqlite3.connect(':memory:')
text = (root / 'core/NekoDb.java').read_text(encoding='utf-8')
join = lambda s: re.sub(r'"\s*\+\s*"', '', s)
for sql in re.findall(r'"((?:CREATE|ALTER)[^"]+)"', join(text)):
    try: db.execute(sql)
    except sqlite3.Error as e: print('create', e, sql[:90])
tables = {r[0] for r in db.execute("SELECT name FROM sqlite_master WHERE type='table'")}
bad = seen = 0
for f in root.rglob('*.java'):
    for sql in re.findall(r'"((?:INSERT|REPLACE|SELECT|UPDATE|DELETE)\s[^"]+)"', join(f.read_text(encoding='utf-8'))):
        if not any(re.search(r'\b%s\b' % t, sql) for t in tables): continue
        seen += 1
        try: db.execute('EXPLAIN ' + sql, [0] * sql.count('?'))
        except sqlite3.Error as e:
            if 'incomplete' in str(e) or 'syntax' in str(e): print('part ', f.name, sql[:110])
            else: bad += 1; print('WRONG', f.name, e, '|', sql[:110])
print(len(tables), 'tables', seen, 'statements', bad, 'wrong')
