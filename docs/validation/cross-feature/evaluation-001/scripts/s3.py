"""Cenários de concorrência (Etapas 7.28–7.34, 7.37)."""
import cx, time, uuid, json, threading, subprocess, traceback, os
from cx import S, Rec, partner, sql
R = uuid.uuid4().hex[:6]
OUT = '/home/user/xf-eval/out'
def sess(email, tag): s = S(tag); s.login(email); return s
def dsub(d): return {k: d[k] for k in ('confirmed', 'pending', 'checkIns', 'availableSeats', 'revenueCents', 'refunded')}
A = sess(cx.ORG_A, 'A-conc')
parts = []
for i in range(5):
    p = S(f'pc{i}'); p.register(f'PC {i}', f'pc{i}-{R}@example.com', 'senha-forte-123'); parts.append(p)

class Watch:
    """Leitor concorrente do painel (7.37): cada resposta é um snapshot único; checa invariantes internos."""
    def __init__(self, eid, cap, price):
        self.eid, self.cap, self.price, self.n, self.bad, self.stop = eid, cap, price, 0, [], False
        self.s = sess(cx.ORG_A, 'A-watch'); self.t = threading.Thread(target=self.run); self.t.start()
    def run(self):
        while not self.stop:
            c, d = cx.dash(self.s, self.eid)
            if c != 200: self.bad.append(('http', c)); continue
            self.n += 1; occ = d['confirmed'] + d['pending']
            ev_cancel = d['availableSeats'] == 0 and occ == 0 and d['refunded'] >= 0
            ok = occ <= self.cap and d['checkIns'] <= d['confirmed'] and d['revenueCents'] == d['confirmed'] * self.price and d['availableSeats'] >= 0 \
                 and (d['availableSeats'] == self.cap - occ or d['availableSeats'] == 0)
            if not ok: self.bad.append(d)
    def end(self): self.stop = True; self.t.join(); return self.n, self.bad

def official_round(r, label):
    e = cx.new_event(A, f'XF {label} {R}', 5, 1000)
    cmd = f'''seq 30 | xargs -P 30 -I{{}} curl -s \\
  -o /dev/null -w "%{{http_code}}\\n" \\
  -X POST "{cx.BASE}/api/partner/events/{e}/purchases" \\
  -H "X-Api-Key: $KEY" \\
  -H "Content-Type: application/json" \\
  -d '{{"buyerEmail":"carga{{}}@example.com","cardNumber":"4000000000000001"}}' \\
  | sort | uniq -c'''
    t0 = cx.now(); out = subprocess.run(['bash', '-c', cmd], capture_output=True, text=True, env={**os.environ, 'KEY': cx.KEY, 'NO_PROXY': '*'}); t1 = cx.now()
    open(f'{OUT}/conc-{label}.txt', 'w').write(f'# evento {e}\n# inicio {t0.isoformat()} fim {t1.isoformat()}\n$ {cmd.replace(cx.KEY, "$KEY")}\n{out.stdout}{out.stderr}')
    norm = ' '.join(out.stdout.split())
    r.check(f'{label}: saída "5 202 / 25 409"', '5 202 25 409', norm)
    conv = None; tl = time.time()
    while time.time() - tl < 10:
        c, d = cx.dash(A, e)
        if d['confirmed'] == 5 and d['availableSeats'] == 0: conv = time.time() - tl; break
        time.sleep(0.25)
    r.check(f'{label}: painel Confirmados 5 e Vagas 0 em ≤10 s (convergência {conv and round(conv, 2)} s após fim da carga)', True, conv is not None, ok=conv is not None)
    c, d = cx.dash(A, e)
    r.check(f'{label}: painel completo', {'confirmed': 5, 'pending': 0, 'checkIns': 0, 'availableSeats': 0, 'revenueCents': 5000, 'refunded': 0}, dsub(d))
    T = cx.db_tickets(e); r.check(f'{label}: 5 ingressos persistidos, códigos únicos', (5, 5), (len(T), len({t['code'] for t in T})))
    r.check(f'{label}: API availableSeats 0', 0, cx.api_event(e)['availableSeats'])
    return e

def t_728():
    r = Rec('S-7.28', 'Fluxo oficial de concorrência (XAC-M-005, XAC-M-008)')
    evs = [official_round(r, 'E4'), official_round(r, 'E5')]
    # coleta complementar com respostas individuais (5 rodadas adicionais)
    for k in range(5):
        e = cx.new_event(A, f'XF CONC+{k} {R}', 5, 1000); res = []; bar = threading.Barrier(30)
        def go(i):
            bar.wait(); res.append(cx.api_buy(e, '0001', email=f'carga{i}@example.com', tag=f'conc+{k}'))
        th = [threading.Thread(target=go, args=(i,)) for i in range(30)]; [x.start() for x in th]; [x.join() for x in th]
        codes = sorted(c for c, j in res); errs = {(j or {}).get('error') for c, j in res if c != 202}
        r.check(f'complementar {k}: 5×202, 25×409 sold_out', ([202] * 5 + [409] * 25, {'sold_out'}), (codes, errs))
        r.check(f'complementar {k}: ingressos persistidos 5', 5, len(cx.db_tickets(e)))
        evs.append(e)
    json.dump(evs, open(f'{OUT}/conc-events.json', 'w'))
    r.save()

def t_729():
    r = Rec('S-7.29', 'Vitrine e API disputando as mesmas vagas (XAC-M-006, 7.37)')
    for k in range(3):
        e = cx.new_event(A, f'XF Canais {k} {R}', 5, 1000); w = Watch(e, 5, 1000); res = []; bar = threading.Barrier(30)
        def go(i):
            bar.wait()
            if i < 15: res.append(('web',) + cx.web_buy(parts[i % 5], e, '0001'))
            else: res.append(('api',) + cx.api_buy(e, '0001'))
        th = [threading.Thread(target=go, args=(i,)) for i in range(30)]; [x.start() for x in th]; [x.join() for x in th]
        acc = [x for x in res if x[1] == 202]; rej = [x for x in res if x[1] != 202]
        r.check(f'rodada {k}: 5 aceitas no total ({sum(1 for x in acc if x[0]=="web")} web + {sum(1 for x in acc if x[0]=="api")} API)', 5, len(acc))
        r.check(f'rodada {k}: 25 rejeitadas sold_out', (25, {409}, {'sold_out'}), (len(rej), {x[1] for x in rej}, {(x[2] or {}).get('error') for x in rej}))
        time.sleep(6); n, bad = w.end()
        T = cx.db_tickets(e); jobs = sql(f"select count(*) from payment_jobs j join tickets t on t.id=j.ticket_id where t.event_id='{e}'")[0][0]
        r.check(f'rodada {k}: persistência 5 ingressos, 5 jobs, códigos únicos', (5, '5', 5), (len(T), jobs, len({t['code'] for t in T})))
        c, d = cx.dash(A, e); r.check(f'rodada {k}: painel = oráculo e vitrine/API = 0', (cx.oracle(e), 0, 0), (dsub(d), cx.vit_event(e)['availableSeats'], cx.api_event(e)['availableSeats']))
        r.check(f'rodada {k}: {n} leituras concorrentes do painel sem violação de invariante', [], bad)
    r.save()

def t_730():
    r = Rec('S-7.30', 'Compra × cancelamento concorrentes (XAC-F03-F06-005)')
    for k in range(3):
        e = cx.new_event(A, f'XF CompraCancel {k} {R}', 50, 1000); res = []; bar = threading.Barrier(31); w = Watch(e, 50, 1000); cres = []
        def go(i):
            bar.wait(); time.sleep(0.002 * i)
            if i < 15: res.append(cx.web_buy(parts[i % 5], e, '0001' if i % 2 else '0003'))
            else: res.append(cx.api_buy(e, '0001' if i % 2 else '0003'))
        def can():
            bar.wait(); time.sleep(0.03); cres.append(cx.cancel(sess(cx.ORG_A, 'A-cc'), e))
        th = [threading.Thread(target=go, args=(i,)) for i in range(30)] + [threading.Thread(target=can)]; [x.start() for x in th]; [x.join() for x in th]
        n, bad = w.end()
        acc = [j['ticketId'] for c, j in res if c == 202]; rej = [(c, (j or {}).get('error')) for c, j in res if c != 202]
        r.note(f'rodada {k}: cancel {cres[0][0]} {cres[0][1]}; aceitas {len(acc)}; rejeitadas {sorted(set(rej))}')
        r.check(f'rodada {k}: cancelamento 200', 200, cres[0][0])
        T = cx.db_tickets(e); canc_at = sql(f"select cancelled_at from events where id='{e}'")[0][0]
        r.check(f'rodada {k}: ingressos persistidos = compras aceitas', sorted(acc), sorted(t['id'] for t in T))
        late = sql(f"select count(*) from tickets t join events e on e.id=t.event_id where t.event_id='{e}' and t.created_at > e.cancelled_at")[0][0]
        r.check(f'rodada {k}: nenhum ingresso criado após o cancelamento', '0', late)
        r.check(f'rodada {k}: rejeições pós-barreira = 404 event_not_available (API) / 404 vitrine', True, all(c == 404 for c, _ in rej), ok=all(c == 404 for c, _ in rej))
        r.check(f'rodada {k}: nenhum pending/confirmed após cancelamento', set(), {t['status'] for t in T} & {'pending', 'confirmed'})
        r.check(f'rodada {k}: leituras do painel ({n}) sem violação', [], bad)
    # verificação após o gateway lento
    time.sleep(42)
    left = sql(f"select count(*) from tickets t join events e on e.id=t.event_id where e.name like 'XF CompraCancel % {R}' and t.status in ('pending','confirmed','declined')")[0][0]
    r.check('após 42 s (respostas tardias): nenhum ingresso reativado/recusado', '0', left)
    r.save()

def t_731():
    r = Rec('S-7.31', 'Pagamento × cancelamento: ordem efetiva pelos registros do worker')
    tally = {}
    for k in range(6):
        e = cx.new_event(A, f'XF PagCancel {k} {R}', 20, 1000); tids = []
        for i in range(10): tids.append((cx.api_buy(e, '0001' if i % 2 == 0 else '0002')[1]['ticketId'], '0001' if i % 2 == 0 else '0002'))
        time.sleep(2.0 + 0.5 * k); cx.cancel(A, e); ca = sql(f"select cancelled_at from events where id='{e}'")[0][0]
        time.sleep(6)
        for tid, end in tids:
            st, note, pat = sql(f"select t.status, j.result_note, j.processed_at < '{ca}' from tickets t join payment_jobs j on j.ticket_id=t.id where t.id='{tid}'")[0]
            exp = ({'0001': 'refunded', '0002': 'declined'}[end] if pat == 't' and note.startswith('applied') else 'cancelled')
            key = f'{end}:{"antes" if pat=="t" else "depois"}:{note}->{st}'; tally[key] = tally.get(key, 0) + 1
            r.check(f'evento {k} {end}: ordem efetiva → {exp}', exp, st)
    r.note('ordem efetiva observada: ' + json.dumps(tally))
    r.check('as quatro ordens foram exercitadas', True, all(any(k.startswith(p) for k in tally) for p in ('0001:antes', '0001:depois', '0002:antes', '0002:depois')),
            ok=all(any(k.startswith(p) for k in tally) for p in ('0001:antes', '0001:depois', '0002:antes', '0002:depois')))
    r.save()

def t_732():
    r = Rec('S-7.32', 'Check-in × cancelamento concorrentes (XAC-M-007)')
    for k in range(3):
        e = cx.new_event(A, f'XF ChkCancel {k} {R}', 30, 1000); codes = []
        for i in range(12):
            j = cx.api_buy(e, '0001')[1]; codes.append(j)
        for j in codes: cx.wait_status(j['ticketId'], ('confirmed',), 8)
        late = [cx.api_buy(e, '0001')[1] for _ in range(4)]  # pendentes que vencem durante a disputa
        time.sleep(1.5)
        sessions = [sess(cx.ORG_A, f'A-ck{i}') for i in range(12)]; bar = threading.Barrier(13); out = {}; cres = []
        def ck(i):
            bar.wait(); time.sleep(0.004 * i); out[codes[i]['ticketId']] = cx.checkin(sessions[i], e, codes[i]['code'])
        def can():
            bar.wait(); time.sleep(0.02); cres.append(cx.cancel(sess(cx.ORG_A, 'A-ckc'), e))
        th = [threading.Thread(target=ck, args=(i,)) for i in range(12)] + [threading.Thread(target=can)]; [x.start() for x in th]; [x.join() for x in th]
        ca = sql(f"select cancelled_at from events where id='{e}'")[0][0]
        msgs = {}
        for tid, (c, kk) in out.items():
            m = (kk or {}).get('message'); msgs[m] = msgs.get(m, 0) + 1
            st, ci, after = sql(f"select status, checked_in, coalesce(checked_in_at > '{ca}', false) from tickets where id='{tid}'")[0]
            if m == 'Entrada liberada': r.check(f'{tid[:8]} liberado antes: refunded, checkedIn, antes do cancel', ('refunded', 't', 'f'), (st, ci, after))
            else: r.check(f'{tid[:8]} após cancel: "Evento cancelado", sem uso', ('Evento cancelado', 'refunded', 'f'), (m, st, ci))
        r.note(f'rodada {k}: cancel {cres[0][0]}; respostas {msgs}')
        time.sleep(5)
        r.check(f'rodada {k}: pendentes que venciam → cancelled; nenhum ativo', set(), {t['status'] for t in cx.db_tickets(e)} & {'pending', 'confirmed'})
        c, kk = cx.checkin(A, e, codes[0]['code']); r.check(f'rodada {k}: check-in posterior → Evento cancelado', 'Evento cancelado', kk['message'])
        r.check(f'rodada {k}: nenhum uso registrado após o cancelamento', '0', sql(f"select count(*) from tickets where event_id='{e}' and checked_in_at > '{ca}'")[0][0])
        c, d = cx.dash(A, e); r.check(f'rodada {k}: painel = oráculo (checkIns 0)', (cx.oracle(e), 0), (dsub(d), d['checkIns']))
    r.save()

def t_733():
    r = Rec('S-7.33', 'Edição × compras concorrentes (XAC-F02-F03-007)')
    for k in range(3):
        e = cx.new_event(A, f'XF EditCompra {k} {R}', 10, 1000); res = []; ed = []; bar = threading.Barrier(22); w = Watch(e, 10, 1000); w.price = None
        def go(i):
            bar.wait(); time.sleep(0.003 * i); res.append(cx.api_buy(e, '0003'))
        def edit_cap():
            bar.wait(); time.sleep(0.02); ed.append(('cap',) + cx.update(sess(cx.ORG_A, 'A-ed'), e, capacity=5))
        def edit_price():
            bar.wait(); time.sleep(0.03); ed.append(('price',) + cx.update(sess(cx.ORG_A, 'A-ep'), e, priceCents=2000))
        th = [threading.Thread(target=go, args=(i,)) for i in range(20)] + [threading.Thread(target=edit_cap), threading.Thread(target=edit_price)]
        [x.start() for x in th]; [x.join() for x in th]; w.stop = True; w.t.join()
        ev = cx.db_event(e); T = cx.db_tickets(e); acc = sum(1 for c, j in res if c == 202)
        r.note(f'rodada {k}: edições {[(x[0], x[1]) for x in ed]}; aceitas {acc}; capacidade final {ev["capacity"]}; preço final {ev["price"]}')
        r.check(f'rodada {k}: ocupadas ≤ lotação final', True, len(T) <= int(ev['capacity']), ok=len(T) <= int(ev['capacity']))
        r.check(f'rodada {k}: aceitas = persistidas', acc, len(T))
        r.check(f'rodada {k}: redução aceita só se coerente', True, (next(x for x in ed if x[0] == 'cap')[1] != 200) or len(T) <= 5, ok=(next(x for x in ed if x[0] == 'cap')[1] != 200) or len(T) <= 5)
        upd = sql(f"select updated_at from events where id='{e}'")[0][0]
        pc = next(x for x in ed if x[0] == 'price')[1] == 200
        wrong = sql(f"select count(*) from tickets t where event_id='{e}' and ((t.created_at > '{upd}' and t.price_cents <> 2000))")[0][0] if pc else '0'
        r.check(f'rodada {k}: preço histórico = preço vigente na efetivação da compra', '0', wrong)
        r.check(f'rodada {k}: preços ∈ {{1000, 2000}}', True, {t['price'] for t in T} <= {'1000', '2000'})
        r.check(f'rodada {k}: leituras do painel sem ocupação > lotação', [], [b for b in w.bad if isinstance(b, dict) and b['confirmed'] + b['pending'] > 10])
    r.save()

def t_734():
    r = Rec('S-7.34', 'Edição × cancelamento concorrentes e cancelamentos simultâneos (7.27)')
    for k in range(5):
        e = cx.new_event(A, f'XF EditCancel {k} {R}', 10, 1000); cx.api_buy(e, '0001'); res = []; bar = threading.Barrier(6)
        def ed(i):
            bar.wait(); res.append(('put',) + cx.update(sess(cx.ORG_A, f'A-pe{i}'), e, priceCents=1000 + i, capacity=11 + i))
        def can():
            bar.wait(); res.append(('cancel',) + cx.cancel(sess(cx.ORG_A, 'A-pc'), e))
        th = [threading.Thread(target=ed, args=(i,)) for i in range(5)] + [threading.Thread(target=can)]; [x.start() for x in th]; [x.join() for x in th]
        ev = cx.db_event(e); ca = sql(f"select cancelled_at, updated_at from events where id='{e}'")[0]
        r.check(f'rodada {k}: evento final cancelled; updated_at = cancelled_at (nada aplicado depois)', ('cancelled', True), (ev['status'], ca[0] == ca[1]))
        r.check(f'rodada {k}: PUTs → 200 (antes) ou 409 event_cancelled', True, all(x[1] in (200, 409) for x in res if x[0] == 'put'), ok=all(x[1] in (200, 409) for x in res if x[0] == 'put'))
        r.note(f'rodada {k}: {[(x[0], x[1], (x[2] or {}).get("error")) for x in res]}')
    for k in range(3):
        e = cx.new_event(A, f'XF CancelDup {k} {R}', 5, 1000); cx.api_buy(e, '0001'); cx.api_buy(e, '0003'); time.sleep(5.5)
        ss = [sess(cx.ORG_A, f'A-cd{i}') for i in range(6)]; bar = threading.Barrier(6); res = []
        def can(s): bar.wait(); res.append(cx.cancel(s, e))
        th = [threading.Thread(target=can, args=(s,)) for s in ss]; [x.start() for x in th]; [x.join() for x in th]
        codes = sorted(c for c, _ in res)
        r.check(f'cancel simultâneos {k}: exatamente 1×200 e 5×409 not_cancellable', ([200] + [409] * 5, {'not_cancellable'}), (codes, {(j or {}).get('error') for c, j in res if c == 409}))
        r.check(f'cancel simultâneos {k}: 1 refunded + 1 cancelled', ['cancelled', 'refunded'], sorted(t['status'] for t in cx.db_tickets(e)))
    r.save()

for f in (t_728, t_729, t_730, t_731, t_732, t_733, t_734):
    try: f()
    except Exception: traceback.print_exc()
print('S3 DONE')
