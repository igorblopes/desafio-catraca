"""Cenários temporais e de ciclo de vida (gateway com tempos oficiais)."""
import cx, time, uuid, json, threading, traceback
from cx import S, Rec, partner, sql
R = uuid.uuid4().hex[:6]
def sess(email, tag):
    s = S(tag); s.login(email); return s
def T(f):
    def w():
        try: f()
        except Exception: traceback.print_exc()
    return threading.Thread(target=w)
def dsub(d): return {k: d[k] for k in ('confirmed', 'pending', 'checkIns', 'availableSeats', 'revenueCents', 'refunded')}

def t_713():
    r = Rec('S-7.13', 'Reserva compartilhada vitrine × API (lotação 2)')
    A = sess(cx.ORG_A, 'A-713'); P = S('p-713'); em = f'p713-{R}@example.com'; P.register('P 713', em, 'senha-forte-123')
    e = cx.new_event(A, f'XF E1 {R}', 2, 10000)
    t = time.time(); c, j = cx.web_buy(P, e, '0001'); r.check('1. compra web 0001 -> 202 pending', (202, 'pending'), (c, j['status']))
    c1 = j['code']; st, dt = cx.wait_status(j['ticketId'], ('confirmed', 'declined'), 8, 0.2)
    r.check('2. confirmada em ≤5 s (0001)', True, st == 'confirmed' and dt is not None and dt <= 5.2, ok=(st == 'confirmed' and dt is not None and dt <= 5.2)); r.note(f'web 0001 confirmou em {dt:.2f}s (poll API)')
    c, mine = P.call('GET', '/api/me/tickets'); m = next(x for x in mine if x['ticketId'] == j['ticketId'])
    r.check('Meus ingressos: evento, status confirmed, código', (e, 'confirmed', c1), (m['eventId'], m['status'], m['code']))
    t6 = time.time(); c, j2 = cx.api_buy(e, '0004', email='t2@example.com'); r.check('3/4. compra API 0004 -> 202 pending', (202, 'pending'), (c, j2['status']))
    T2 = j2['ticketId']
    r.check('5/6. API availableSeats 0', 0, cx.api_event(e)['availableSeats'])
    r.check('vitrine availableSeats 0', 0, cx.vit_event(e)['availableSeats'])
    A2 = sess(cx.ORG_A, 'A-713b'); c, d = cx.dash(A2, e); r.check('painel: vagas 0, pendentes 1, confirmados 1', (0, 1, 1), (d['availableSeats'], d['pending'], d['confirmed']))
    c, j3 = cx.api_buy(e, '0001'); el = time.time() - t6
    r.check(f'7/8. API antes de 30 s ({el:.1f}s) -> 409 sold_out', (409, 'sold_out'), (c, (j3 or {}).get('error')))
    c, j4 = cx.web_buy(P, e, '0001'); r.check('vitrine antes de 30 s -> 409 sold_out (Ingressos esgotados)', (409, 'sold_out'), (c, (j4 or {}).get('error')))
    r.check('T2 ainda pending antes de 30 s', 'pending', cx.ticket(T2)[1]['status'])
    st, dt = cx.wait_status(T2, ('declined', 'confirmed'), 46 - (time.time() - t6), 0.5); dtot = time.time() - t6
    r.note(f'T2 (0004) mudou para {st} em {dtot:.1f}s desde a compra')
    r.check('10. T2 declined; tempo de resposta 30–40 s', True, st == 'declined' and 29.5 <= dtot <= 41.5, ok=(st == 'declined' and 29.5 <= dtot <= 41.5))
    while time.time() - t6 < 45: time.sleep(0.2)
    r.check('11. após 45 s: availableSeats 1 (API)', 1, cx.api_event(e)['availableSeats'])
    r.check('vitrine availableSeats 1', 1, cx.vit_event(e)['availableSeats'])
    c, d = cx.dash(A2, e); r.check('painel vagas 1, pendentes 0, confirmados 1', (1, 0, 1), (d['availableSeats'], d['pending'], d['confirmed']))
    c, j5 = cx.api_buy(e, '0001'); r.check('12. nova compra 202', 202, c)
    st, dt = cx.wait_status(j5['ticketId'], ('confirmed',), 8, 0.2); r.check('T3 confirmed ≤5 s', True, st == 'confirmed' and dt <= 5.2, ok=(st == 'confirmed' and dt is not None and dt <= 5.2))
    o = cx.oracle(e); c, d = cx.dash(A2, e)
    r.check('painel = oráculo', o, dsub(d)); r.check('oráculo esperado (2 conf, 0 vagas, 20000)', (2, 0, 20000), (o['confirmed'], o['availableSeats'], o['revenueCents']))
    r.check('vitrine = API = painel (vagas)', (0, 0, 0), (cx.vit_event(e)['availableSeats'], cx.api_event(e)['availableSeats'], d['availableSeats']))
    chans = sorted(t['channel'] for t in cx.db_tickets(e)); r.check('mesmas vagas disputadas pelos dois canais (persistência)', ['partner', 'partner', 'storefront'], chans)
    r.save()

def t_712():
    r = Rec('S-7.12', 'Gateway simulado em tempos oficiais')
    A = sess(cx.ORG_A, 'A-712'); e = cx.new_event(A, f'XF Gateway {R}', 10, 1000)
    exp = {'0001': ('confirmed', 2, 5), '0002': ('declined', 2, 5), '0003': ('confirmed', 30, 40), '0004': ('declined', 30, 40), '0009': ('declined', 2, 5)}
    res = {}
    def one(end):
        t0 = time.time(); c, j = cx.api_buy(e, end); rt = time.time() - t0
        res[end] = {'http': c, 'status0': j['status'], 'resp_s': rt, 'tid': j['ticketId'], 't0': t0}
        st, dt = cx.wait_status(j['ticketId'], ('confirmed', 'declined'), 45, 0.2)
        res[end].update(final=st, obs_s=(time.time() - t0) if dt is not None else None)
    th = [threading.Thread(target=one, args=(k,)) for k in exp]; [x.start() for x in th]
    time.sleep(1.0)
    c, d = cx.dash(A, e); r.check('reserva imediata: 5 pendentes ocupam vagas (vagas 5)', (5, 5), (d['pending'], d['availableSeats']))
    [x.join() for x in th]
    for k, (st, lo, hi) in exp.items():
        x = res[k]
        r.check(f'final {k}: 202 pending imediato (resp {x["resp_s"]*1000:.0f} ms)', (202, 'pending', True), (x['http'], x['status0'], x['resp_s'] < 1.5))
        srv = sql(f"select extract(epoch from status_changed_at-created_at) from tickets where id='{x['tid']}'")[0][0]
        x['server_s'] = float(srv)
        r.check(f'final {k}: {st} entre {lo}-{hi}s (obs poll {x["obs_s"]:.2f}s; servidor {float(srv):.2f}s)', True, x['final'] == st and lo - 0.3 <= float(srv) <= hi + 0.3, ok=(x['final'] == st and lo - 0.3 <= float(srv) <= hi + 0.3))
    c, d = cx.dash(A, e); r.check('após respostas: recusas liberam vaga (conf 2, vagas 8)', (2, 0, 8), (d['confirmed'], d['pending'], d['availableSeats']))
    r.note(json.dumps({k: {kk: (round(v, 3) if isinstance(v, float) else v) for kk, v in x.items() if kk != 'tid'} for k, x in res.items()}))
    r.save()

def t_725(end, sid):
    r = Rec(sid, f'Resposta tardia protegida (lento {end} + rápido 0001)')
    A = sess(cx.ORG_A, 'A-' + sid); e = cx.new_event(A, f'XF Tardia {end} {R}', 5, 5000)
    t5 = time.time(); c, j5 = cx.api_buy(e, end); c, j6 = cx.api_buy(e, '0001')
    st, _ = cx.wait_status(j6['ticketId'], ('confirmed',), 8, 0.2); r.check('rápido confirmed antes do cancelamento', 'confirmed', st)
    r.check('lento ainda pending', 'pending', cx.ticket(j5['ticketId'])[1]['status'])
    tc = time.time(); c, j = cx.cancel(A, e); r.check(f'cancelamento antes de 30 s ({tc - t5:.1f}s) -> 200', 200, c); r.note(f'resposta cancel: {j}')
    s5, d5 = cx.wait_status(j5['ticketId'], ('cancelled',), 10, 0.2); s6, d6 = cx.wait_status(j6['ticketId'], ('refunded',), 10, 0.2)
    r.check('≤10 s: lento cancelled', 'cancelled', s5); r.check('≤10 s: rápido refunded', 'refunded', s6); r.note(f'convergência lento {d5}s rápido {d6}s após o cancel')
    while time.time() - t5 < 45: time.sleep(0.3)
    r.check('após 45 s: lento continua cancelled', 'cancelled', cx.ticket(j5['ticketId'])[1]['status'])
    r.check('após 45 s: rápido continua refunded', 'refunded', cx.ticket(j6['ticketId'])[1]['status'])
    job = sql(f"select count(*) from payment_jobs where ticket_id='{j5['ticketId']}'")
    r.note(f'payment_jobs do lento: {job}')
    c, d = cx.dash(A, e); r.check('painel 0/0/0/0/R$0/estornados 1', {'confirmed': 0, 'pending': 0, 'checkIns': 0, 'availableSeats': 0, 'revenueCents': 0, 'refunded': 1}, dsub(d))
    r.check('painel = oráculo', cx.oracle(e), dsub(d))
    r.save()

def t_724():
    r = Rec('S-7.24', 'Cancelamento integrado com ingressos de todos os estados e canais')
    A = sess(cx.ORG_A, 'A-724'); P = S('p-724'); P.register('P 724', f'p724-{R}@example.com', 'senha-forte-123')
    e = cx.new_event(A, f'XF Cancel {R}', 10, 7000); y = cx.new_event(A, f'XF Outro {R}', 5, 1000)
    tk = {}
    c, j = cx.web_buy(P, e, '0001'); tk['web_conf'] = j
    c, j = cx.api_buy(e, '0001'); tk['api_conf'] = j
    c, j = cx.api_buy(e, '0001'); tk['api_used'] = j
    c, j = cx.web_buy(P, e, '0002'); tk['web_decl'] = j
    c, j = cx.web_buy(P, e, '0003'); tk['web_pend'] = j
    c, j = cx.api_buy(e, '0004'); tk['api_pend'] = j
    c, jy = cx.api_buy(y, '0001')
    for k in ('web_conf', 'api_conf', 'api_used'): cx.wait_status(tk[k]['ticketId'], ('confirmed',), 8)
    cx.wait_status(tk['web_decl']['ticketId'], ('declined',), 8); cx.wait_status(jy['ticketId'], ('confirmed',), 8)
    c, k = cx.checkin(A, e, tk['api_used']['code']); r.check('pré: check-in do api_used', 'Entrada liberada', k['message'])
    before = {k: cx.ticket(v['ticketId'])[1] for k, v in tk.items()}
    r.check('pré: estados', {'web_conf': 'confirmed', 'api_conf': 'confirmed', 'api_used': 'confirmed', 'web_decl': 'declined', 'web_pend': 'pending', 'api_pend': 'pending'}, {k: v['status'] for k, v in before.items()})
    prices0 = {t['id']: (t['code'], t['price']) for t in cx.db_tickets(e)}; ybefore = cx.db_tickets(y)
    tc = time.time(); c, j = cx.cancel(A, e); r.check('cancelar -> 200', 200, c); r.note(f'resposta: {j}')
    exp = {'web_conf': 'refunded', 'api_conf': 'refunded', 'api_used': 'refunded', 'web_decl': 'declined', 'web_pend': 'cancelled', 'api_pend': 'cancelled'}
    while time.time() - tc < 10:
        obs = {k: cx.ticket(v['ticketId'])[1]['status'] for k, v in tk.items()}
        if obs == exp: break
        time.sleep(0.2)
    r.check(f'transições em ≤10 s (obs em {time.time() - tc:.2f}s)', exp, obs)
    r.check('ingressos permanecem consultáveis, códigos e preços preservados', prices0, {t['id']: (t['code'], t['price']) for t in cx.db_tickets(e)})
    r.check('checkedIn do usado preservado como histórico', True, cx.ticket(tk['api_used']['ticketId'])[1]['checkedIn'])
    r.check('evento ausente da vitrine', None, cx.vit_event(e)); r.check('evento ausente da API', None, cx.api_event(e))
    c, _ = S('anon-724').call('GET', f'/api/public/events/{e}'); r.check('detalhe público indisponível', 404, c)
    n0 = len(cx.db_tickets(e))
    c, j = cx.api_buy(e, '0001'); r.check('compra API -> 404 event_not_available', (404, 'event_not_available'), (c, (j or {}).get('error')))
    c, j = cx.web_buy(P, e, '0001'); r.check('compra vitrine rejeitada', True, c in (404, 409), ok=c in (404, 409))
    r.check('nenhum ingresso novo', n0, len(cx.db_tickets(e)))
    c, j = cx.update(A, e, name='edit pós cancel'); r.check('edição rejeitada', True, c in (409, 422, 404), ok=c in (409, 422, 404))
    c, j = cx.update(A, e, capacity=50); r.check('edição de lotação rejeitada', True, c in (409, 422, 404), ok=c in (409, 422, 404))
    c, j = cx.update(A, e, priceCents=1); r.check('edição de preço rejeitada', True, c in (409, 422, 404), ok=c in (409, 422, 404))
    c, j = A.call('POST', f'/api/organizer/events/{e}/publish'); r.check('republicação rejeitada', True, c in (409, 422), ok=c in (409, 422))
    r.check('evento continua cancelled, dados intactos', ('cancelled', '10', '7000'), (cx.db_event(e)['status'], cx.db_event(e)['capacity'], cx.db_event(e)['price']))
    # R10 em evento cancelado (XAC-F05-F06-001/002)
    for name, code, msg in (('código de outro evento', jy['code'], 'Ingresso inválido para este evento'), ('inexistente', 'ZZZZZZZZ', 'Ingresso inválido para este evento'),
                            ('confirmed→refunded não usado', tk['web_conf']['code'], 'Evento cancelado'), ('pending→cancelled', tk['web_pend']['code'], 'Evento cancelado'),
                            ('declined', tk['web_decl']['code'], 'Evento cancelado'), ('usado', tk['api_used']['code'], 'Evento cancelado')):
        c, k = cx.checkin(A, e, code); r.check(f'check-in em cancelado: {name}', msg, (k or {}).get('message'))
    # cancelamentos repetidos (7.27)
    c, j = cx.cancel(A, e); r.check('cancelamento repetido sequencial: resposta', True, c in (200, 409), ok=c in (200, 409)); r.note(f'repetido: {c} {j}')
    res = []; th = [threading.Thread(target=lambda: res.append(cx.cancel(sess(cx.ORG_A, 'A-rep'), e))) for _ in range(5)]; [x.start() for x in th]; [x.join() for x in th]
    r.note(f'repetidos concorrentes: {[x[0] for x in res]} {res[0][1]}')
    r.check('repetidos concorrentes sem 5xx', True, all(x[0] < 500 for x in res))
    r.check('após repetições: estados idênticos (sem estorno duplicado/reativação)', exp, {k: cx.ticket(v['ticketId'])[1]['status'] for k, v in tk.items()})
    r.check('outro evento intacto', ybefore, cx.db_tickets(y))
    while time.time() - tc < 42: time.sleep(0.5)
    r.check('após 40 s (gateway lento respondeu): estados mantidos', exp, {k: cx.ticket(v['ticketId'])[1]['status'] for k, v in tk.items()})
    c, d = cx.dash(A, e); r.check('painel: 0/0/0/0/0/estornados 3', {'confirmed': 0, 'pending': 0, 'checkIns': 0, 'availableSeats': 0, 'revenueCents': 0, 'refunded': 3}, dsub(d))
    r.check('painel = oráculo', cx.oracle(e), dsub(d))
    c, mine = P.call('GET', '/api/me/tickets'); r.check('Meus ingressos mostra estados finais', {'refunded', 'declined', 'cancelled'}, {m['status'] for m in mine if m['eventId'] == e})
    r.save()

def t_714():
    r = Rec('S-7.14', 'Preço histórico, painel R$ 350,00 e indicadores após cancelamento')
    A = sess(cx.ORG_A, 'A-714'); P = S('p-714'); P.register('P 714', f'p714-{R}@example.com', 'senha-forte-123')
    e = cx.new_event(A, f'XF Preço {R}', 2, 10000)
    c, j1 = cx.web_buy(P, e, '0001'); c, j2 = cx.api_buy(e, '0001')
    cx.wait_status(j1['ticketId'], ('confirmed',), 8); cx.wait_status(j2['ticketId'], ('confirmed',), 8)
    c, _ = cx.update(A, e, capacity=1); r.check('reduzir lotação para 1 (<2 ocupadas) rejeitado', True, c in (409, 422), ok=c in (409, 422))
    c, j = cx.update(A, e, priceCents=15000, capacity=3); r.check('preço 15000 e lotação 3 aceitos', (200, 15000, 3), (c, j['priceCents'], j['capacity']))
    r.check('API mostra preço atual 15000', 15000, cx.api_event(e)['priceCents'])
    c, j3 = cx.api_buy(e, '0001'); cx.wait_status(j3['ticketId'], ('confirmed',), 8)
    c, d = cx.dash(A, e); r.check('painel: confirmados 3, receita 35000, vagas 0, pend 0, chk 0, estorn 0', {'confirmed': 3, 'pending': 0, 'checkIns': 0, 'availableSeats': 0, 'revenueCents': 35000, 'refunded': 0}, dsub(d))
    r.check('preços históricos 10000,10000,15000', ['10000', '10000', '15000'], [t['price'] for t in cx.db_tickets(e)])
    c, j = cx.update(A, e, priceCents=99900); r.check('novo preço sem venda aceito', 200, c)
    c, d = cx.dash(A, e); r.check('receita permanece 35000', 35000, d['revenueCents'])
    r.check('API mostra o novo preço atual', 99900, cx.api_event(e)['priceCents'])
    r.check('preços históricos inalterados', ['10000', '10000', '15000'], [t['price'] for t in cx.db_tickets(e)])
    c, j = cx.update(A, e, capacity=5); c, j4 = cx.api_buy(e, '0003')
    c, k = cx.checkin(A, e, j1['code']); r.check('check-in de 1 confirmado', 'Entrada liberada', k['message'])
    c, d = cx.dash(A, e); r.check('antes do cancel: conf 3, pend 1, chk 1, vagas 1, receita 35000', (3, 1, 1, 1, 35000), (d['confirmed'], d['pending'], d['checkIns'], d['availableSeats'], d['revenueCents']))
    c, j = cx.cancel(A, e)
    time.sleep(0.5)
    c, d = cx.dash(A, e); r.check('XAC-F06-F07-001/XAC-M-004: 0/0/0/0/0/estornados 3', {'confirmed': 0, 'pending': 0, 'checkIns': 0, 'availableSeats': 0, 'revenueCents': 0, 'refunded': 3}, dsub(d))
    r.check('painel = oráculo', cx.oracle(e), dsub(d))
    r.save()

def t_715():
    r = Rec('S-7.15', 'Edição de capacidade com ocupação real e check-in')
    A = sess(cx.ORG_A, 'A-715'); e = cx.new_event(A, f'XF Lotação {R}', 2, 2000)
    c, j1 = cx.api_buy(e, '0001'); c, j2 = cx.api_buy(e, '0003')
    cx.wait_status(j1['ticketId'], ('confirmed',), 8)
    snap0 = [(t['status'], t['price']) for t in cx.db_tickets(e)]
    c, _ = cx.update(A, e, capacity=1); r.check('reduzir para 1 com 2 ocupadas (1 pending 0003) -> rejeitado', True, c in (409, 422), ok=c in (409, 422))
    c, j = cx.update(A, e, capacity=3); r.check('aumentar para 3 aceito', 200, c)
    c, d = cx.dash(A, e); r.check('1 vaga disponível; receita 2000', (1, 2000), (d['availableSeats'], d['revenueCents']))
    r.check('estados/preços inalterados', snap0, [(t['status'], t['price']) for t in cx.db_tickets(e)])
    c, k = cx.checkin(A, e, j1['code']); r.check('check-in', 'Entrada liberada', k['message'])
    c, _ = cx.update(A, e, capacity=1); r.check('após check-in, reduzir para 1 continua rejeitado (check-in não libera vaga)', True, c in (409, 422), ok=c in (409, 422))
    c, _ = cx.update(A, e, capacity=2); r.check('reduzir para 2 (= ocupadas) aceito', 200, c)
    c, d = cx.dash(A, e); r.check('vagas 0 e ocupação 2', (0, 1, 1), (d['availableSeats'], d['confirmed'], d['pending']))
    c, d = cx.dash(A, e); r.check('XAC-F02-F07-001 base: painel = oráculo', cx.oracle(e), dsub(d))
    # XAC-F02-F07-001 literal: lotação 5, 2 compras, aumenta para 8 -> vagas 6
    e2 = cx.new_event(A, f'XF Lot8 {R}', 5, 1000); cx.api_buy(e2, '0001'); cx.api_buy(e2, '0003')
    c, _ = cx.update(A, e2, capacity=8); c, d = cx.dash(A, e2); r.check('XAC-F02-F07-001: lotação 5→8 com 2 compras: vagas 6', 6, d['availableSeats'])
    r.save()

def t_719():
    r = Rec('S-7.19', 'Ciclo completo de ingresso web e externo; R10; check-in concorrente')
    A = sess(cx.ORG_A, 'A-719'); A2 = sess(cx.ORG_A, 'A-719b')
    P = S('p-719'); em = f'p719-{R}@example.com'; c, _ = P.register('P 719', em, 'senha-forte-123'); P = S('p-719'); P.login(em, 'senha-forte-123')
    e = cx.new_event(A, f'XF Ciclo {R}', 20, 4500); y = cx.new_event(A, f'XF CicloY {R}', 5, 1000)
    c, j = cx.web_buy(P, e, '0001'); r.check('web: 202 pending', (202, 'pending'), (c, j['status'])); W = j
    st, dt = cx.wait_status(W['ticketId'], ('confirmed',), 8, 0.2); r.check('web: confirmed ≤5 s', True, st == 'confirmed' and dt <= 5.2, ok=(st == 'confirmed' and dt is not None and dt <= 5.2))
    c, mine = P.call('GET', '/api/me/tickets'); m = next(x for x in mine if x['ticketId'] == W['ticketId'])
    r.check('Meus ingressos: código preservado', W['code'], m['code'])
    c, t = cx.ticket(W['ticketId']); r.check('API com id real do ingresso web', (W['code'], e, 'confirmed', False), (t['code'], t['eventId'], t['status'], t['checkedIn']))
    c, k = cx.checkin(A, e, W['code']); r.check('check-in web', 'Entrada liberada', k['message'])
    c, t = cx.ticket(W['ticketId']); r.check('API após check-in: confirmed, checkedIn true', ('confirmed', True, W['code']), (t['status'], t['checkedIn'], t['code']))
    c, d = cx.dash(A, e); r.check('painel após web: conf 1, chk 1, receita 4500, vagas 19', (1, 1, 4500, 19), (d['confirmed'], d['checkIns'], d['revenueCents'], d['availableSeats']))
    # externo
    c, X = cx.api_buy(e, '0001'); r.check('externo: 202 pending', (202, 'pending'), (c, X['status']))
    cx.wait_status(X['ticketId'], ('confirmed',), 8)
    c, t = cx.ticket(X['ticketId']); r.check('externo: API confirmed, checkedIn false', ('confirmed', False), (t['status'], t['checkedIn']))
    c, k = cx.checkin(A, e, X['code']); r.check('externo: 1ª tentativa', 'Entrada liberada', k['message'])
    c, t = cx.ticket(X['ticketId']); r.check('externo: checkedIn true, confirmed', ('confirmed', True), (t['status'], t['checkedIn']))
    c, k = cx.checkin(A, e, X['code']); r.check('externo: reutilização', 'Ingresso já utilizado', k['message'])
    c, d = cx.dash(A, e); r.check('painel: conf 2, chk 2, receita 9000, vagas 18', (2, 2, 9000, 18), (d['confirmed'], d['checkIns'], d['revenueCents'], d['availableSeats']))
    # R10 precedência e rejeições sem efeito (7.21/7.22)
    c, Pn = cx.api_buy(e, '0003'); c, Dn = cx.api_buy(e, '0002'); c, Yt = cx.api_buy(y, '0001')
    cx.wait_status(Dn['ticketId'], ('declined',), 8); cx.wait_status(Yt['ticketId'], ('confirmed',), 8)
    snap = cx.db_tickets(e) + cx.db_tickets(y); d0 = dsub(cx.dash(A, e)[1])
    cases = [('inexistente', 'ZZZZZZZZ', 'Ingresso inválido para este evento'), ('de outro evento (confirmado)', Yt['code'], 'Ingresso inválido para este evento'),
             ('pending', Pn['code'], 'Ingresso não confirmado'), ('declined', Dn['code'], 'Ingresso não confirmado'), ('já utilizado', W['code'], 'Ingresso já utilizado'),
             ('minúsculas/espaços no código usado', '  ' + W['code'].lower() + ' ', None)]
    for name, code, msg in cases:
        c, k = cx.checkin(A, e, code)
        if msg: r.check(f'R10 {name}', msg, (k or {}).get('message'))
        else: r.note(f'normalização: {name} -> {c} {k}')
    r.check('rejeições não alteram ingressos (status, checkedIn, código, preço)', snap, cx.db_tickets(e) + cx.db_tickets(y))
    r.check('rejeições não alteram o painel', d0, dsub(cx.dash(A, e)[1]))
    # check-in concorrente 2 e 10
    for n in (2, 10):
        c, Z = cx.api_buy(e, '0001'); cx.wait_status(Z['ticketId'], ('confirmed',), 8)
        d0 = dsub(cx.dash(A, e)[1]); sessions = [sess(cx.ORG_A, f'A-cc{n}-{i}') for i in range(n)]
        bar = threading.Barrier(n); out = []
        def go(s):
            bar.wait(); out.append(cx.checkin(s, e, Z['code']))
        th = [threading.Thread(target=go, args=(s,)) for s in sessions]; [x.start() for x in th]; [x.join() for x in th]
        msgs = sorted((k or {}).get('message') for c, k in out)
        r.check(f'{n} check-ins simultâneos: 1 Entrada liberada, {n-1} já utilizado', ['Entrada liberada'] + ['Ingresso já utilizado'] * (n - 1), sorted(msgs, key=lambda x: x != 'Entrada liberada'))
        c, t = cx.ticket(Z['ticketId']); r.check(f'{n}: checkedIn true, confirmed', (True, 'confirmed'), (t['checkedIn'], t['status']))
        d1 = dsub(cx.dash(A, e)[1])
        r.check(f'{n}: check-ins +1, ocupação/receita inalteradas', (d0['checkIns'] + 1, d0['availableSeats'], d0['revenueCents']), (d1['checkIns'], d1['availableSeats'], d1['revenueCents']))
    r.check('painel = oráculo', cx.oracle(e), dsub(cx.dash(A, e)[1]))
    r.save()

def t_f07_002():
    r = Rec('S-XAC-F03-F07-002', 'Status reais refletidos no painel ao longo do tempo; XAC-F02-F03-006')
    A = sess(cx.ORG_A, 'A-f07'); e = cx.new_event(A, f'XF Status {R}', 5, 1000)
    t0 = time.time(); a = cx.api_buy(e, '0001')[1]; b = cx.api_buy(e, '0002')[1]; c_ = cx.api_buy(e, '0003')[1]
    c, d = cx.dash(A, e); r.check('logo após: pend 3, conf 0, vagas 2', (3, 0, 2), (d['pending'], d['confirmed'], d['availableSeats']))
    while time.time() - t0 < 6: time.sleep(0.2)
    c, d = cx.dash(A, e); r.check('após 6 s: pend 1, conf 1, vagas 3 (recusado não conta)', (1, 1, 3), (d['pending'], d['confirmed'], d['availableSeats']))
    r.check('= oráculo', cx.oracle(e), dsub(d))
    while time.time() - t0 < 41: time.sleep(0.5)
    c, d = cx.dash(A, e); r.check('após 41 s: pend 0, conf 2, vagas 3, receita 2000', (0, 2, 3, 2000), (d['pending'], d['confirmed'], d['availableSeats'], d['revenueCents']))
    # XAC-F02-F03-006
    e1 = cx.new_event(A, f'XF Recusa {R}', 1, 1000); q = cx.api_buy(e1, '0002')[1]
    c, j = cx.api_buy(e1, '0001'); r.check('lotação 1 ocupada por pending 0002 -> 409', 409, c)
    cx.wait_status(q['ticketId'], ('declined',), 8); r.check('após recusa vitrine volta a 1 vaga', 1, cx.vit_event(e1)['availableSeats'])
    c, j = cx.api_buy(e1, '0001'); r.check('segunda compra aceita', 202, c)
    r.save()

ths = [T(t_713), T(t_712), T(lambda: t_725('0003', 'S-7.25a')), T(lambda: t_725('0004', 'S-7.25b')), T(t_724), T(t_714), T(t_715), T(t_719), T(t_f07_002)]
[x.start() for x in ths]; [x.join() for x in ths]
print('S2 DONE')
