"""7.38 isolamento entre eventos/organizadores e 7.40 persistência (fase: pre|post)."""
import cx, sys, json, time, uuid
from cx import S, Rec, sql
phase = sys.argv[1]
A = S('A-iso'); A.login(cx.ORG_A); B = S('B-iso'); B.login(cx.ORG_B)
if phase == 'pre':
    r = Rec('S-7.38', 'Isolamento entre eventos e organizadores')
    R = uuid.uuid4().hex[:6]
    eB = cx.new_event(B, f'XF B E2 {R}', 1, 2000); c3 = cx.api_buy(eB, '0001')[1]; cx.wait_status(c3['ticketId'], ('confirmed',), 8)
    eB2 = cx.new_event(B, f'XF B Cancel {R}', 4, 3300); x = cx.api_buy(eB2, '0001')[1]; cx.wait_status(x['ticketId'], ('confirmed',), 8)
    eA = cx.new_event(A, f'XF A Iso {R}', 4, 1700); a1 = cx.api_buy(eA, '0001')[1]; cx.wait_status(a1['ticketId'], ('confirmed',), 8)
    before = {e: cx.db_tickets(e) for e in (eA, eB)}
    c, k = cx.checkin(A, eA, c3['code']); r.check('A: código C3 (evento de B) no check-in de A', 'Ingresso inválido para este evento', k['message'])
    c, k = cx.checkin(B, eB, a1['code']); r.check('B: código de A no check-in de B', 'Ingresso inválido para este evento', k['message'])
    c, _ = cx.cancel(B, eB2); r.check('B cancela o próprio evento', 200, c)
    r.check('cancelamento de B não afeta eventos de A nem o outro de B', before, {e: cx.db_tickets(e) for e in (eA, eB)})
    c, _ = cx.update(B, eB, capacity=3); r.check('B altera lotação do próprio evento', 200, c)
    r.check('lotação de A inalterada', '4', cx.db_event(eA)['capacity'])
    # todos os eventos da avaliação: painel (pelo dono) = oráculo independente
    orgs = {r_[0]: r_[1] for r_ in sql("select id, email from users where role='organizer'")} if sql("select 1 from information_schema.columns where table_name='users' and column_name='role'") else {}
    evs = sql("select e.id, u.email from events e join users u on u.id=e.organizer_id where e.name like 'XF %'")
    mism = []; sess = {cx.ORG_A: A, cx.ORG_B: B}
    for eid, em in evs:
        c, d = cx.dash(sess[em], eid); o = cx.oracle(eid)
        if c != 200 or {k: d[k] for k in o} != o: mism.append((eid, d, o))
    r.check(f'{len(evs)} eventos da avaliação: painel = oráculo independente (indicadores não se misturam)', [], mism)
    json.dump({'evs': [e for e, _ in evs]}, open('out/pre-restart-events.json', 'w'))
    r.save()
    snap = {'events': sql("select id,status,capacity,price_cents from events where name like 'XF %' order by id"),
            'tickets': sql("select t.id,t.code,t.status,t.checked_in,t.price_cents from tickets t join events e on e.id=t.event_id where e.name like 'XF %' order by t.id"),
            'dash': {eid: cx.dash(sess[em], eid)[1] for eid, em in evs}}
    json.dump(snap, open('out/pre-restart-snapshot.json', 'w'))
    print('PRE DONE', len(snap['tickets']))
else:
    r = Rec('S-7.40', 'Persistência após derrubar e subir de novo (mesmo volume)')
    snap = json.load(open('out/pre-restart-snapshot.json'))
    r.check('login das contas da seed após reinício', (200, 200), (A.call('GET', '/api/auth/me')[0], B.call('GET', '/api/auth/me')[0]))
    P = S('P-post'); c, _ = P.login(cx.PART); r.check('login participante da seed', 200, c)
    r.check('eventos preservados (status, lotação, preço)', snap['events'], sql("select id,status,capacity,price_cents from events where name like 'XF %' order by id"))
    r.check('ingressos preservados (código, status terminal, check-in, preço histórico)', snap['tickets'], sql("select t.id,t.code,t.status,t.checked_in,t.price_cents from tickets t join events e on e.id=t.event_id where e.name like 'XF %' order by t.id"))
    evs = sql("select e.id, u.email from events e join users u on u.id=e.organizer_id where e.name like 'XF %'"); sess = {cx.ORG_A: A, cx.ORG_B: B}
    r.check('painéis idênticos aos de antes do reinício', snap['dash'], {eid: cx.dash(sess[em], eid)[1] for eid, em in evs})
    sample = snap['tickets'][:20]
    r.check('consulta pela API após reinício (20 ingressos)', [(t[1], t[2], t[3] == 't') for t in sample], [(cx.ticket(t[0])[1]['code'], cx.ticket(t[0])[1]['status'], cx.ticket(t[0])[1]['checkedIn']) for t in sample])
    c, mine = P.call('GET', '/api/me/tickets'); r.check('Meus ingressos do participante recarrega', 200, c)
    c, l = cx.vitrine(); r.check('vitrine recarrega', 200, c)
    r.save(); print('POST DONE')
