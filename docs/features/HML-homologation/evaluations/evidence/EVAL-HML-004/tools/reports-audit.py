# EVAL-HML-004: CT-HML-002/003 — front matter e evidências citadas em todos os relatórios EVAL-*
import re, os, glob, sys, json
root = sys.argv[1]; os.chdir(root)
fields = ['evaluationId','feature','previousEvaluation','evaluatedAt','evaluatedCommit','evaluatedBranch','contractVersion','moment','agentTool','agentModel','evaluatorSession','independentContext','verdict']
out = []
for f in sorted(glob.glob('docs/features/*/evaluations/EVAL-*.md')):
    s = open(f, encoding='utf-8').read()
    fm = {}
    m = re.match(r'---\n(.*?)\n---\n', s, re.S)
    if m:
        for line in m.group(1).splitlines():
            if ':' in line:
                k, v = line.split(':', 1); fm[k.strip()] = v.strip()
    missing = [k for k in fields if not fm.get(k) or fm.get(k) in ('-', 'n/a')]
    d = os.path.dirname(f)
    # links markdown e caminhos em crase começando por evidence/
    cites = set()
    for l in re.findall(r'\]\(([^)#\s]+)', s):
        if 'evidence/' in l and not l.startswith('http'): cites.add(l)
    for l in re.findall(r'`(evidence/[^`\s]+)`', s): cites.add(l)
    exists, missing_ev = [], []
    for c in sorted(cites):
        p = os.path.normpath(os.path.join(d, c))
        # wildcard/descrições com chaves não são caminhos concretos
        if any(ch in c for ch in '*<>{}'): continue
        (exists if os.path.exists(p) else missing_ev).append(c)
    items = re.findall(r'^\|\s*(CT-[A-Z0-9]+-\d+[a-z]?)\s*\|[^\n]*?\|\s*(PASS|FAIL|BLOCKED|NOT_RUN)\s*\|', s, re.M)
    res = {}
    for it, r in items: res.setdefault(r, set()).add(it)
    out.append({'file': f, 'fmMissing': missing, 'verdict': fm.get('verdict'), 'commit': fm.get('evaluatedCommit'), 'tool': fm.get('agentTool'), 'model': fm.get('agentModel'), 'session': fm.get('evaluatorSession'), 'independentContext': fm.get('independentContext'), 'evaluatedAt': fm.get('evaluatedAt'),
                'citedEvidence': len(exists) + len(missing_ev), 'existing': len(exists), 'missingEvidence': missing_ev, 'sample3': exists[:1] + exists[len(exists)//2:len(exists)//2+1] + exists[-1:] if exists else [],
                'itemResults': {k: len(v) for k, v in res.items()}})
print(json.dumps(out, indent=1, ensure_ascii=False))

# Amostragem do CT-HML-003: 3 itens por relatório (primeiro, do meio, último da tabela de itens); cada arquivo citado em crase
# na coluna de evidência é resolvido relativo à pasta do relatório e a evidence/<EVAL-ID>/; '*' é tratado como glob.
print('\n### AMOSTRA')
for r in out:
    f = r['file']; s = open(f, encoding='utf-8').read(); d = os.path.dirname(f)
    eid = os.path.basename(f)[:12] if os.path.basename(f).startswith('EVAL-HML') or True else ''
    eid = re.match(r'(EVAL-[A-Z0-9]+-\d+)', os.path.basename(f)).group(1)
    rows = [l for l in s.splitlines() if re.match(r'^\|\s*CT-[A-Z0-9]+-\d+', l)]
    seen = []; 
    for l in rows:
        k = l.split('|')[1].strip()
        if k not in [x[0] for x in seen]: seen.append((k, l))
    pick = [seen[0], seen[len(seen)//2], seen[-1]] if len(seen) >= 3 else seen
    for k, l in pick:
        cols = l.split('|')
        evcol = cols[4] if len(cols) > 5 else l
        toks = [t for t in re.findall(r'`([^`]+)`', evcol) if ('/' in t or re.search(r'\.[a-z]{2,5}$', t)) and ' ' not in t]
        toks += [t for t in re.findall(r'\]\(([^)#\s]+)\)', evcol)]
        res = []
        for t in toks:
            cands = [os.path.join(d, t), os.path.join(d, 'evidence', eid, t), os.path.join('.', t)]
            ok = any(glob.glob(os.path.normpath(c)) for c in cands)
            res.append(f"{t}={'existe' if ok else 'AUSENTE'}")
        print(f"{os.path.basename(f)} {k}: " + ('; '.join(res) if res else '(sem caminho de arquivo na coluna de evidência: ' + evcol.strip()[:120] + ')'))
