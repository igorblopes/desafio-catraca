"""Harness de avaliação cross-feature (Passo 18). Só HTTP real + leitura do banco; sem rotas alternativas."""
import requests, subprocess, json, time, datetime, uuid, threading, os
BASE = os.environ.get('BASE', 'http://127.0.0.1:18080')
KEY = os.environ['KEY']  # chave do README (Credenciais)
PW = os.environ['SEED_PASSWORD']  # senha da seed do README (Credenciais)
ORG_A, ORG_B, PART = 'organizador.a@catraca.test', 'organizador.b@catraca.test', 'participante@catraca.test'
DBC = os.environ.get('DBC', 'catraca-xf18-db-1')
LOG = open(os.environ.get('XLOG', '/home/user/xf-eval/out/http.log'), 'a')
_l = threading.Lock()

def now(): return datetime.datetime.now(datetime.timezone.utc)
def ts(): return now().strftime('%H:%M:%S.%f')[:-3]
def mask(s):
    import re
    return re.sub(r'\b(\d{12})(\d{4})\b', r'************\2', s)
def log(tag, method, path, body, code, resp):
    with _l:
        LOG.write(f"{now().isoformat()} [{tag}] {method} {path} {mask(json.dumps(body)) if body is not None else ''} -> {code} {mask(resp)[:600]}\n"); LOG.flush()

class S:
    def __init__(self, tag):
        self.tag = tag; self.s = requests.Session(); self.s.trust_env = False
        self.s.get(BASE + '/api/auth/me')
    def xsrf(self): return self.s.cookies.get('XSRF-TOKEN', '')
    def call(self, method, path, body=None):
        r = self.s.request(method, BASE + path, json=body, headers={'X-XSRF-TOKEN': self.xsrf()})
        log(self.tag, method, path, body, r.status_code, r.text)
        try: j = r.json()
        except Exception: j = None
        return r.status_code, j
    def login(self, email, pw=PW):
        return self.call('POST', '/api/auth/login', {'email': email, 'password': pw})
    def register(self, name, email, pw):
        return self.call('POST', '/api/auth/register', {'name': name, 'email': email, 'password': pw})
    def page(self, path):
        r = self.s.get(BASE + path); return r.status_code, r.text

def partner(method, path, body=None, key=KEY, tag='partner', raw=False):
    h = {} if key is None else {'X-Api-Key': key}
    t0 = time.time()
    r = requests.request(method, BASE + path, json=body, headers=h, proxies={'http': None, 'https': None})
    log(tag, method, path, body, r.status_code, r.text)
    try: j = r.json()
    except Exception: j = None
    return r.status_code, j

def sql(q):
    out = subprocess.run(['docker', 'exec', DBC, 'psql', '-U', 'catraca', '-d', 'catraca', '-At', '-F', '|', '-c', q], capture_output=True, text=True)
    if out.returncode: raise RuntimeError(out.stderr)
    return [l.split('|') for l in out.stdout.strip().splitlines() if l]

def future(days=30, hour=21):
    d = (now() + datetime.timedelta(days=days)).replace(hour=hour, minute=0, second=0, microsecond=0)
    return d.isoformat().replace('+00:00', 'Z')

def new_event(org, name, cap, price, publish=True, days=30):
    c, j = org.call('POST', '/api/organizer/events', {'name': name, 'startsAt': future(days), 'venue': 'Local XF', 'capacity': cap, 'priceCents': price})
    assert c == 201, (c, j)
    if publish:
        c2, j2 = org.call('POST', f"/api/organizer/events/{j['id']}/publish"); assert c2 == 200, (c2, j2)
    return j['id']

def update(org, eid, **kw):
    c, cur = org.call('GET', f'/api/organizer/events/{eid}')
    body = {k: cur[k] for k in ('name', 'startsAt', 'venue', 'capacity', 'priceCents')} if c == 200 else {}
    body.update(kw)
    return org.call('PUT', f'/api/organizer/events/{eid}', body)

def card(end): return '400000000000' + end

def api_buy(eid, end, email=None, tag='partner'):
    return partner('POST', f'/api/partner/events/{eid}/purchases', {'buyerEmail': email or f'xf-{uuid.uuid4().hex[:8]}@example.com', 'cardNumber': card(end)}, tag=tag)

def web_buy(part, eid, end):
    return part.call('POST', f'/api/me/events/{eid}/purchases', {'cardNumber': card(end)})

def ticket(tid): return partner('GET', f'/api/partner/tickets/{tid}')
def dash(org, eid): return org.call('GET', f'/api/organizer/events/{eid}/dashboard')
def checkin(org, eid, code): return org.call('POST', f'/api/organizer/events/{eid}/check-ins', {'code': code})
def cancel(org, eid): return org.call('POST', f'/api/organizer/events/{eid}/cancel')
def api_events(): return partner('GET', '/api/partner/events')
def api_event(eid):
    c, l = api_events(); return next((e for e in l if e['id'] == eid), None)
def vitrine(): 
    r = requests.get(BASE + '/api/public/events', proxies={'http': None}); return r.status_code, r.json()
def vit_event(eid):
    c, l = vitrine(); return next((e for e in l if e['id'] == eid), None)

def wait_status(tid, want, timeout, step=0.25):
    t0 = time.time()
    while time.time() - t0 < timeout:
        c, j = ticket(tid)
        if j and j.get('status') in want: return j['status'], time.time() - t0
        time.sleep(step)
    c, j = ticket(tid); return (j or {}).get('status'), None

def db_tickets(eid):
    return [dict(zip(['id','code','status','checked_in','price','channel','participant','email','created','changed'], r)) for r in sql(
        f"select id,code,status,checked_in,price_cents,channel,coalesce(participant_id::text,''),coalesce(buyer_email,''),created_at,status_changed_at from tickets where event_id='{eid}' order by created_at")]
def db_event(eid):
    r = sql(f"select status,capacity,price_cents,organizer_id,name from events where id='{eid}'")
    return dict(zip(['status','capacity','price','org','name'], r[0])) if r else None

def oracle(eid):
    """Oráculo independente (Etapa 7.7): fórmulas do brief sobre as linhas cruas, sem a consulta de produção."""
    ev = db_event(eid); T = db_tickets(eid)
    st = [t['status'] for t in T]
    conf = st.count('confirmed'); pend = st.count('pending')
    chk = sum(1 for t in T if t['status'] == 'confirmed' and t['checked_in'] == 't')
    occ = conf + pend
    avail = 0 if ev['status'] == 'cancelled' else int(ev['capacity']) - occ
    rev = sum(int(t['price']) for t in T if t['status'] == 'confirmed')
    return {'confirmed': conf, 'pending': pend, 'checkIns': chk, 'availableSeats': avail, 'revenueCents': rev, 'refunded': st.count('refunded')}

class Rec:
    """Registro de verificações de um cenário."""
    def __init__(self, sid, title):
        self.sid, self.title, self.checks, self.notes = sid, title, [], []
    def check(self, what, expected, observed, ok=None):
        ok = (expected == observed) if ok is None else ok
        self.checks.append({'t': ts(), 'what': what, 'expected': expected, 'observed': observed, 'ok': bool(ok)})
        print(f"[{self.sid}] {'OK ' if ok else 'XX '} {what}: exp={expected} obs={observed}", flush=True)
        return ok
    def note(self, s): self.notes.append(f"{ts()} {s}"); print(f"[{self.sid}] .. {s}", flush=True)
    def save(self, d='/home/user/xf-eval/out/results'):
        os.makedirs(d, exist_ok=True)
        json.dump({'id': self.sid, 'title': self.title, 'pass': all(c['ok'] for c in self.checks) and bool(self.checks), 'checks': self.checks, 'notes': self.notes}, open(f'{d}/{self.sid}.json', 'w'), indent=1, ensure_ascii=False, default=str)
