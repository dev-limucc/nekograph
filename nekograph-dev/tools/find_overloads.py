# static + instance overloads of one name in one class: the trap that just bit us
import re,sys,os
for root,_,fs in os.walk(sys.argv[1]):
    for f in fs:
        if not f.endswith('.java'): continue
        t=open(os.path.join(root,f),encoding='utf-8').read(); m={}
        for s in re.finditer(r'^    (?:@\w+(?:\([^)]*\))? )*((?:public |private |protected |final |static |synchronized )*)(?:<[^>]+> )?[\w<>\[\],.? ]+ (\w+)\(([^)]*)\) *(?:throws \w+ )?\{',t,re.M):
            n=len([p for p in s[3].split(',') if p.strip()]); m.setdefault((s[2],n),set()).add('static' in s[1])
        for k,v in m.items():
            if len(v)==2: print(f,k)
