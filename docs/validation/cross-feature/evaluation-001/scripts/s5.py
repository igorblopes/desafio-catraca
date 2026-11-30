"""Execuções literais complementares de critérios XAC (sequências do PRD §26)."""
import cx, time, uuid, hashlib, threading
from cx import S, Rec, sql
R = uuid.uuid4().hex[:6]
def sess(email, tag): s = S(tag); s.login(email); return s
def dsub(d): return {k: d[k] for k in ('confirmed', 'pending', 'checkIns', 'availableSeats', 'revenueCents', 'refunded')}
A = sess(cx.ORG_A, 'A-s5'); P = S('p-s5'); P.register('P s5', f'ps5-{R}@example.com', 'senha-forte-123')

def lit(sid, title, fn):
    r = Rec(sid, title)
    try: fn(r)
    except Exception as e: r.check('execução sem exceção', None, repr(e))
    r.save()

def f01f04(r):
    k = f'xf-inativa-{R}'; h = hashlib.sha256(k.encode()).hexdigest()
    sql(f"insert into partner_credentials (id,name,key_hash,active) values ('{uuid.uuid4()}','XF inativo {R}','{h}',false)")
    e = cx.new_event(A, f'XF Chave {R}', 3, 1000); t = cx.api_buy(e, '0001')[1]
    for name, path, body, ok in (('events', '/api/partner/events', None, 200), ('purchases', f'/api/partner/events/{e}/purchases', {'buyerEmail': 'a@example.com', 'cardNumber': cx.card('0001')}, 202), ('tickets', f"/api/partner/tickets/{t['ticketId']}", None, 200)):
        m = 'POST' if body else 'GET'
        r.check(f'{name}: chave da seed -> {ok}', ok, cx.partner(m, path, body)[0])
        c, j = cx.partner(m, path, body, key=k); r.check(f'{name}: chave desativada -> 401 unauthorized', (401, {'error': 'unauthorized'}), (c, j))
lit('S-XAC-F01-F04-001', 'Chave da seed nas três rotas e chave desativada', f01f04)

def f02f03_002(r):
    e = cx.new_event(A, f'XF Pub {R}', 4, 1000); c, j = cx.web_buy(P, e, '0001')
    r.check('compra vitrine pending', (202, 'pending'), (c, j['status'])); r.check('vitrine 4→3', 3, cx.vit_event(e)['availableSeats'])
lit('S-XAC-F02-F03-002', 'Publicado com vagas aceita; vitrine −1', f02f03_002)

def f02f03_004(r):
    e = cx.new_event(A, f'XF Lot5 {R}', 5, 1000); cx.web_buy(P, e, '0003'); cx.api_buy(e, '0003'); a = cx.api_buy(e, '0001')[1]
    cx.wait_status(a['ticketId'], ('confirmed',), 8)
    c, _ = cx.update(A, e, capacity=2); r.check('lotação 5→2 com 3 ocupadas: rejeitado', True, c in (409, 422), ok=c in (409, 422))
    c, _ = cx.update(A, e, capacity=3); r.check('lotação →3: aceito', 200, c)
    r.check('persistido 3', '3', cx.db_event(e)['capacity'])
lit('S-XAC-F02-F03-004', 'Lotação não cai abaixo das ocupadas (sequência literal)', f02f03_004)

def f02f04(r):
    d = cx.new_event(A, f'XF Set D {R}', 2, 1000, publish=False); p = cx.new_event(A, f'XF Set P {R}', 3, 1000); s = cx.new_event(A, f'XF Set S {R}', 1, 1000); cx.api_buy(s, '0001')
    c, v = cx.vitrine(); c, a = cx.api_events()
    r.check('mesmo conjunto vitrine × API (ids)', sorted(x['id'] for x in v), sorted(x['id'] for x in a))
    r.check('mesmas vagas por evento', {x['id']: x['availableSeats'] for x in v}, {x['id']: x['availableSeats'] for x in a})
    r.check('rascunho ausente, publicado e esgotado presentes', (False, True, True), (d in [x['id'] for x in a], p in [x['id'] for x in a], s in [x['id'] for x in a]))
lit('S-XAC-F02-F04-001', 'API lista o mesmo que a vitrine', f02f04)

def f03f04_001(r):
    e = cx.new_event(A, f'XF 2canais {R}', 3, 1000); cx.web_buy(P, e, '0001'); cx.web_buy(P, e, '0001')
    r.check('API mostra 1 vaga após 2 compras web', 1, cx.api_event(e)['availableSeats'])
    r.check('3ª compra (API) 202', 202, cx.api_buy(e, '0001')[0])
    c, j = cx.api_buy(e, '0001'); r.check('4ª compra (API) 409 sold_out', (409, 'sold_out'), (c, j['error']))
lit('S-XAC-F03-F04-001', 'Dois canais, mesma disponibilidade', f03f04_001)

def f03f04_004(r):
    e = cx.new_event(A, f'XF EsgAPI {R}', 2, 1000); cx.api_buy(e, '0001'); cx.api_buy(e, '0001')
    r.check('vitrine 0 vagas (Ingressos esgotados)', 0, cx.vit_event(e)['availableSeats'])
    c, j = cx.web_buy(P, e, '0001'); r.check('compra vitrine rejeitada sold_out', (409, 'sold_out'), (c, j['error']))
lit('S-XAC-F03-F04-004', 'Esgotamento pela API aparece na vitrine', f03f04_004)

def m003(r):
    e = cx.new_event(A, f'XF M003 {R}', 5, 1234); a = cx.web_buy(P, e, '0001')[1]; b = cx.api_buy(e, '0001')[1]
    cx.wait_status(a['ticketId'], ('confirmed',), 8); cx.wait_status(b['ticketId'], ('confirmed',), 8)
    c, d = cx.dash(A, e); r.check('confirmados 2, receita 2468', (2, 2468), (d['confirmed'], d['revenueCents']))
lit('S-XAC-M-003', 'Painel considera os dois canais', m003)

def f05f07(r):
    e = cx.new_event(A, f'XF F05F07 {R}', 5, 1000); a = cx.api_buy(e, '0001')[1]; b = cx.web_buy(P, e, '0001')[1]
    cx.wait_status(a['ticketId'], ('confirmed',), 8); cx.wait_status(b['ticketId'], ('confirmed',), 8)
    r.check('check-in válido', 'Entrada liberada', cx.checkin(A, e, a['code'])[1]['message'])
    r.check('check-in rejeitado', 'Ingresso já utilizado', cx.checkin(A, e, a['code'])[1]['message'])
    c, d = cx.dash(A, e); r.check('Check-ins = 1; confirmados 2 (inclui utilizado)', (1, 2), (d['checkIns'], d['confirmed']))
lit('S-XAC-F05-F07-001', 'Check-in altera o indicador', f05f07)

def m004(r):
    e = cx.new_event(A, f'XF M004 {R}', 5, 4000); a = cx.api_buy(e, '0001')[1]; cx.wait_status(a['ticketId'], ('confirmed',), 8)
    cx.checkin(A, e, a['code']); c, d = cx.dash(A, e); r.check('antes: conf 1, chk 1, receita 4000', (1, 1, 4000), (d['confirmed'], d['checkIns'], d['revenueCents']))
    cx.cancel(A, e); c, t = cx.ticket(a['ticketId']); r.check('ingresso refunded (checkedIn preservado)', ('refunded', True), (t['status'], t['checkedIn']))
    c, d = cx.dash(A, e); r.check('painel: check-ins 0, receita 0, estornados 1, confirmados 0, vagas 0', {'confirmed': 0, 'pending': 0, 'checkIns': 0, 'availableSeats': 0, 'revenueCents': 0, 'refunded': 1}, dsub(d))
lit('S-XAC-M-004', 'Estornado com check-in não conta (7.26)', m004)
print('S5 DONE')
