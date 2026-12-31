"""For `build.sh lean`: the test helpers look up private fields and methods by name, and the phone build shortens names. Writes the rules that keep them into logs/lean.pro."""
import pathlib, re
CALL = re.compile(r'\b(?:field|call|value|invoke|method|read|looksUp|get(?:Declared)?(?:Field|Method))\((?:[^()"]|\([^()]*\))*"(\w+)"')
# put(of, "name", value) and set(of, "name", value)
GIVE = re.compile(r'\b(?:put|set)\((?:[^()",]|\([^()]*\))+,\s*"(\w+)"\s*,')
# given to a helper of the test, which looks it up
NAME = re.compile(r'"([a-z]+[A-Z]\w*)"')
# one of all methods, by its name
SAME = re.compile(r'"(\w+)"\.equals\(\w+\.getName\(\)\)')
# made by a test: else the parameters get narrower than what it gives
MADE = re.compile(r'Class\.forName\("([\w.$]+)"\)\.getDeclaredConstructor')
# read from what was read
DEEP = re.compile(r'\), "(\w+)"(?=\))')
# looked for on the screen by the name of its class: the color picker (ProThemeTest)
PICKER = 'org.telegram.ui.Components.Paint.ColorPickerBottomSheet'
SHOWN = f'-keepnames class {PICKER}\n-keep class {PICKER}$ColorPickerView {{ *; }}\n'
# Finger knows a page of ours by its name, and stands in for methods of Android that the shrinker does not know
FINGER = '-keepnames class org.nekograph.** extends org.telegram.ui.ActionBar.BaseFragment\n-keepnames class org.telegram.tlgen.**\n-keep class org.nekograph.Finger$Fence { *; }\n'
# several names in one call
MANY, WORD = re.compile(r'\bmessages\([^;]*?\)'), re.compile(r'"(\w+)"')
texts = [f.read_text(encoding='utf-8') for f in pathlib.Path('staging/test/debug/java').rglob('*.java')]
names = sorted({n for t in texts for n in CALL.findall(t) + GIVE.findall(t) + NAME.findall(t) + SAME.findall(t) + DEEP.findall(t) + [w for m in MANY.findall(t) for w in WORD.findall(m)] if not n.isdigit()})
rules = ''.join(f'    *** {n}; *** {n}(...);\n' for n in names)
made = ''.join(f'-keep class {c} {{ <init>(...); }}\n' for c in sorted({c for t in texts for c in MADE.findall(t)}))
pathlib.Path('logs/lean.pro').write_text('-keepclassmembers class org.telegram.**, org.nekograph.** {\n' + rules + '}\n' + made + SHOWN + FINGER, encoding='utf-8')
print(len(names), 'names of the tests are kept')
