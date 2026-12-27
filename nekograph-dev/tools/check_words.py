"""Compares our Russian and Uzbek texts with the English ones: names, %-marks, **, links, tags, line ends, escapes and letters. python tools/check_words.py [staging]"""
import pathlib, re, sys
import xml.etree.ElementTree as tree
res = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else 'staging') / 'res'
FILE, LANGUAGES = 'strings_neko.xml', ('ru', 'uz')
MARKS = re.compile(r'%(?:\d+\$)?[-+#0,(]*\d*(?:\.\d+)?[a-zA-Z%]|\*\*|\\n|\]\([^)]*\)|&lt;[^&]*&gt;|<[^>]*>|(?<!\w)un\d')
LETTERS = {
    'ru': [(re.compile('[ʻʼ‘’`´]'), 'an Uzbek mark')],
    'uz': [(re.compile('[\u0400-\u04ff]'), 'a Cyrillic letter'), (re.compile(r"[‘’`´]|\\'"), 'write ʻ in oʻ gʻ and ʼ everywhere else'),
           (re.compile('[oOgG]ʼ|(?<![oOgG])ʻ'), 'ʻ belongs to oʻ and gʻ, ʼ to all others')]}

def read(folder):
    path = res / folder / FILE
    if not path.exists(): return {}, [f'{folder}: there is no {FILE}']
    text, texts, wrong = path.read_text(encoding='utf-8'), {}, []
    try: tree.fromstring(text.encode('utf-8'))
    except tree.ParseError as e: wrong.append(f'{folder}: no XML, {e}')
    for name, words in re.findall(r'<string name="(\w+)"[^>]*>(.*?)</string>', text, re.S):
        if name in texts: wrong.append(f'{folder}: {name} stands there twice')
        texts[name] = words
        if not words.strip(): wrong.append(f'{folder}: {name} is empty')
        elif re.search(r"(?<!\\)'", words) or words[0] in '@?': wrong.append(f'{folder}: {name} needs a \\ | {words}')
    return texts, wrong

english, wrong = read('values')
report, bad = [], len(wrong)
for language in LANGUAGES:
    texts, more = read('values-' + language)
    for name, words in texts.items():
        if name not in english: more.append(f'values-{language}: {name} is not in the English file'); continue
        want, have = sorted(MARKS.findall(english[name])), sorted(MARKS.findall(words))
        if want != have: more.append(f'values-{language}: {name} has {have} instead of {want} | {words}')
        if re.search(r'(?<!\\)"', words): more.append(f'values-{language}: {name} loses its " | {words}')
        more += [f'values-{language}: {name}, {what} | {words}' for letters, what in LETTERS[language] if letters.search(words)]
    missing = [name for name in english if name not in texts]
    if missing: print(f'== {language}: these are missing, here in English', *(f'    <string name="{name}">{english[name]}</string>' for name in missing), sep='\n')
    print(f'== {language}: the same as in English:', *(name for name in texts if texts[name] == english.get(name)))
    report.append(f'{language} missing {len(missing)} wrong {len(more)}')
    wrong += more
    bad += len(missing) + len(more)
if wrong: print(*wrong, sep='\n')
print(len(english), 'names,', ', '.join(report))
sys.exit(bool(bad))
