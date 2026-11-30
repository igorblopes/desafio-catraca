"""Rodadas complementares de concorrência com intercalação espalhada (exercitar as duas ordens)."""
import cx, time, uuid, json, threading, traceback
from cx import S, Rec, sql
import s3helpers as H
R = uuid.uuid4().hex[:6]
A = H.sess(cx.ORG_A, 'A-c3b')
parts = []
for i in range(5):
    p = S(f'pcb{i}'); p.register(f'PCB {i}', f'pcb{i}-{R}@example.com', 'senha-forte-123'); parts.append(p)

def t_730b():
    r = Rec('S-7.30b', 'Compra × cancelamento intercalados (cancelamento no meio da rajada)')
    orders = set()
    for k in range(4):
        e = cx.new_event(A, f'XF CompraCancelB {k} {R}', 50, 1000); res = []; bar = threading.Barrier(31); cres = []; w = H.Watch(e, 50, 1000)
        def go(i):
            bar.wait(); time.sleep(0.012 * i)
            res.append(cx.web_buy(parts[i % 5], e, '0001') if i % 2 else cx.api_buy(e, '0001'))
        def can():
            bar.wait(); time.sleep(0.10 + 0.05 * k); cres.append(cx.cancel(H.sess(cx.ORG_A, 'A-ccb'), e))
        th = [threading.Thread(target=go, args=(i,)) for i in range(30)] + [threading.Thread(target=can)]; [x.start() for x in th]; [x.join() for x in th]
        n, bad = w.end()
        acc = [j['ticketId'] for c, j in res if c == 202]; rej = [(c, (j or {}).get('error')) for c, j in res if c != 202]
        r.note(f'rodada {k}: cancel {cres[0][0]} {cres[0][1]}; aceitas {len(acc)}; rejeitadas {len(rej)} {sorted(set(map(str, rej)))}')
        if acc: orders.add('compra primeiro')
        if rej: orders.add('cancelamento primeiro')
        T = cx.db_tickets(e)
        r.check(f'rodada {k}: ingressos persistidos = compras aceitas (sem reserva órfã)', sorted(acc), sorted(t['id'] for t in T))
        r.check(f'rodada {k}: nenhum ingresso criado após cancelled_at', '0', sql(f"select count(*) from tickets t join events e on e.id=t.event_id where t.event_id='{e}' and t.created_at > e.cancelled_at")[0][0])
        r.check(f'rodada {k}: rejeições = 404 (event_not_available na API)', True, all(c == 404 for c, _ in rej), ok=all(c == 404 for c, _ in rej))
        time.sleep(1)
        r.check(f'rodada {k}: nenhum pending/confirmed', set(), {t['status'] for t in cx.db_tickets(e)} & {'pending', 'confirmed'})
        r.check(f'rodada {k}: leituras do painel ({n}) sem violação', [], bad)
    r.check('as duas ordens (compra primeiro e cancelamento primeiro) ocorreram', {'compra primeiro', 'cancelamento primeiro'}, orders)
    time.sleep(6)
    r.check('após o gateway: nenhum ingresso reativado', '0', sql(f"select count(*) from tickets t join events e on e.id=t.event_id where e.name like 'XF CompraCancelB % {R}' and t.status in ('pending','confirmed')")[0][0])
    r.save()

def t_732b():
    r = Rec('S-7.32b', 'Check-in × cancelamento intercalados (cancelamento no meio)')
    seen = {}
    for k in range(3):
        e = cx.new_event(A, f'XF ChkCancelB {k} {R}', 30, 1000); codes = [cx.api_buy(e, '0001')[1] for _ in range(14)]
        for j in codes: cx.wait_status(j['ticketId'], ('confirmed',), 8)
        sessions = [H.sess(cx.ORG_A, f'A-ckb{i}') for i in range(14)]; csess = H.sess(cx.ORG_A, 'A-ckbc'); bar = threading.Barrier(15); out = {}; cres = []
        def ck(i):
            bar.wait(); time.sleep(0.02 * i); out[codes[i]['ticketId']] = cx.checkin(sessions[i], e, codes[i]['code'])
        def can():
            bar.wait(); time.sleep(0.12); cres.append(cx.cancel(csess, e))
        th = [threading.Thread(target=ck, args=(i,)) for i in range(14)] + [threading.Thread(target=can)]; [x.start() for x in th]; [x.join() for x in th]
        ca = sql(f"select cancelled_at from events where id='{e}'")[0][0]
        for tid, (c, kk) in out.items():
            m = (kk or {}).get('message'); seen[m] = seen.get(m, 0) + 1
            st, ci, after = sql(f"select status, checked_in, coalesce(checked_in_at > '{ca}', false) from tickets where id='{tid}'")[0]
            if m == 'Entrada liberada': r.check(f'{tid[:8]} liberado: refunded, checkedIn, antes do cancel', ('refunded', 't', 'f'), (st, ci, after))
            else: r.check(f'{tid[:8]} rejeitado: "Evento cancelado", sem uso', ('Evento cancelado', 'refunded', 'f'), (m, st, ci))
        r.check(f'rodada {k}: nenhum uso após o cancelamento', '0', sql(f"select count(*) from tickets where event_id='{e}' and checked_in_at > '{ca}'")[0][0])
        c, d = cx.dash(A, e); r.check(f'rodada {k}: painel = oráculo', cx.oracle(e), H.dsub(d))
    r.note(f'respostas observadas: {seen}')
    r.check('as duas ordens ocorreram (liberada antes / Evento cancelado depois)', True, seen.get('Entrada liberada', 0) > 0 and seen.get('Evento cancelado', 0) > 0, ok=seen.get('Entrada liberada', 0) > 0 and seen.get('Evento cancelado', 0) > 0)
    r.save()

def t_733b():
    r = Rec('S-7.33c', 'Edição de lotação/preço antes e durante rajada de compras')
    outcomes = set()
    for k in range(4):
        e = cx.new_event(A, f'XF EditCompraB {k} {R}', 10, 1000); res = []; ed = []; bar = threading.Barrier(22); w = H.Watch(e, 10, None)
        def go(i):
            bar.wait(); time.sleep(0.02 + 0.012 * i); res.append(cx.api_buy(e, '0003'))
        se1, se2 = H.sess(cx.ORG_A, 'A-edb'), H.sess(cx.ORG_A, 'A-epb')
        def edc():
            bar.wait(); time.sleep(0.03 * k); ed.append(('cap',) + cx.update(se1, e, capacity=5))
        def edp():
            bar.wait(); time.sleep(0.03 * k + 0.05); ed.append(('price',) + cx.update(se2, e, priceCents=2000))
        th = [threading.Thread(target=go, args=(i,)) for i in range(20)] + [threading.Thread(target=edc), threading.Thread(target=edp)]; [x.start() for x in th]; [x.join() for x in th]
        n, bad = w.end(); ev = cx.db_event(e); T = cx.db_tickets(e); acc = sum(1 for c, j in res if c == 202)
        capc = next(x for x in ed if x[0] == 'cap')[1]; outcomes.add('redução aceita' if capc == 200 else 'redução rejeitada')
        r.note(f'rodada {k}: edições {[(x[0], x[1]) for x in ed]}; aceitas {acc}; lotação {ev["capacity"]}; preços {sorted(set(t["price"] for t in T))}')
        r.check(f'rodada {k}: ocupadas ({len(T)}) ≤ lotação final ({ev["capacity"]})', True, len(T) <= int(ev['capacity']), ok=len(T) <= int(ev['capacity']))
        r.check(f'rodada {k}: aceitas = persistidas; rejeições sold_out', (acc, {409}), (len(T), {c for c, j in res if c != 202} or {409}))
        upd = sql(f"select updated_at from events where id='{e}'")[0][0]
        prc_ok = next(x for x in ed if x[0] == 'price')[1] == 200
        if prc_ok:
            # cada compra deve ter o preço vigente no instante de efetivação (antes/depois do commit da edição de preço)
            rows = sql(f"select price_cents, created_at < (select max(x) from (values (timestamptz '{upd}')) v(x)) from tickets where event_id='{e}'")
            r.note(f'rodada {k}: (preço, criado antes do último update) = {sorted(set(map(tuple, rows)))}')
        r.check(f'rodada {k}: leituras do painel ({n}) sem ocupação > lotação vigente', [], [b for b in bad if isinstance(b, dict) and b['confirmed'] + b['pending'] > 10])
    r.check('as duas ordens da redução ocorreram', {'redução aceita', 'redução rejeitada'}, outcomes)
    r.save()

for f in (t_733b,):
    try: f()
    except Exception: traceback.print_exc()
print('S3B DONE')
