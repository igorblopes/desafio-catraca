# EVAL-HML-004 CT-HML-011: itens que cobrem XAC (matriz §5) × casos JUnit de uma execução de gates.
import re, glob, xml.etree.ElementTree as ET, os, sys
RUN = sys.argv[1]; items = [l.split() for l in open(sys.argv[2])]
cases = []
for f in glob.glob(RUN + '/**/*.xml', recursive=True):
    try: root = ET.parse(f).getroot()
    except Exception: continue
    for tc in root.iter('testcase'):
        st = 'FAIL' if tc.find('failure') is not None or tc.find('error') is not None else ('SKIP' if tc.find('skipped') is not None else 'PASS')
        cases.append((tc.get('name') or '', tc.get('classname') or '', st, os.path.relpath(f, RUN)))
java = {}
for f in glob.glob('backend/src/test/java/**/*.java', recursive=True):
    s = open(f, encoding='utf-8').read(); cls = os.path.basename(f)[:-5]
    for m in re.finditer(r'@DisplayName\("((?:[^"\\]|\\.)*)"\)(?:\s*@\w+(?:\([^)]*\))?)*\s*(?:public\s+)?void\s+(\w+)\s*\(', s):
        for ct in set(re.findall(r'CT-F\d\d-\d{3}', m.group(1))): java.setdefault(ct, []).append((cls, m.group(2)))
print('# EVAL-HML-004 CT-HML-011: itens que cobrem XAC (matriz §5) × casos JUnit da execução de gates', RUN.rstrip('/').split('/')[-1], '(main 886db84)')
print('# backend: método com @DisplayName contendo o ID do item, procurado no XML do Surefire/Failsafe; frontend (Vitest) e E2E (Playwright): ID no nome do caso')
print(f'# casos JUnit lidos: {len(cases)}')
byct = {}
for ct, xac in items: byct.setdefault(ct, []).append(xac)
for ct in sorted(byct):
    hits = [(n, c, s, f) for n, c, s, f in cases if re.search(re.escape(ct) + r'(?!\d)', n)]
    for cls, meth in java.get(ct, []):
        hits += [(n, c, s, f) for n, c, s, f in cases if c.endswith('.' + cls) and (n == meth or n.startswith(meth + '('))]
    sts = sorted(set(h[2] for h in hits)); where = sorted(set((h[1].split('.')[-1] or h[3].split('/')[0]) for h in hits))
    print(f"{ct} ({', '.join(byct[ct])}): casos={len(hits)} resultados={sts or '-'} onde={where[:5]}")
