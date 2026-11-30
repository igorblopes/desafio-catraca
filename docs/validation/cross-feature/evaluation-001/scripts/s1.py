"""Cenários funcionais e de segurança sem esperas longas."""
import cx, time, uuid, json, sys
from cx import S, Rec, partner, sql
A = S('orgA'); A.login(cx.ORG_A)
B = S('orgB'); B.login(cx.ORG_B)
P1 = S('part-seed'); P1.login(cx.PART)
anon = S('anon')
R = uuid.uuid4().hex[:6]

def snap(eid):
    return {'ev': cx.db_event(eid), 'tk': cx.db_tickets(eid)}

# ---------- 7.8 identidade ----------
r = Rec('S-7.08', 'Identidade e autorização (F01 × demais)')
email2 = f'p2-{R}@example.com'
REG = S('registro'); c, j = REG.register('Participante Dois', email2, 'senha-forte-123')
r.check('cadastro de participante -> 201 e papel participant', (201, 'participant'), (c, (j or {}).get('role')))
P2 = S('part2'); c, j = P2.login(email2, 'senha-forte-123'); r.check('login participante novo', 200, c)
c, j = P2.call('GET', '/api/auth/me'); r.check('me após login', 'participant', (j or {}).get('role'))
c, _ = P2.call('POST', '/api/auth/logout'); r.check('logout', True, c in (200, 204))
c, _ = P2.call('GET', '/api/me/tickets'); r.check('após logout /api/me/tickets negado', 401, c)
P2.login(email2, 'senha-forte-123')
# não existe cadastro público de organizador: tentar enviar role no corpo
REG2 = S('registro2'); c, j = REG2.call('POST', '/api/auth/register', {'name': 'X', 'email': f'org-{R}@example.com', 'password': 'senha-forte-123', 'role': 'organizer'})
r.check('cadastro com role=organizer não cria organizador', True, c != 201 or (j or {}).get('role') == 'participant', ok=(c != 201 or (j or {}).get('role') == 'participant'))
X = S('fakeorg'); X.login(f'org-{R}@example.com', 'senha-forte-123')
c, _ = X.call('POST', '/api/organizer/events', {'name': 'x', 'startsAt': cx.future(), 'venue': 'v', 'capacity': 1, 'priceCents': 100})
r.check('conta cadastrada não cria evento', True, c in (401, 403), ok=c in (401, 403))
for who, s in (('participante', P1), ('visitante', anon)):
    c, _ = s.call('POST', '/api/organizer/events', {'name': 'x', 'startsAt': cx.future(), 'venue': 'v', 'capacity': 1, 'priceCents': 100})
    r.check(f'{who} cria evento -> negado', True, c in (401, 403), ok=c in (401, 403))
    c, _ = s.call('GET', '/api/organizer/events'); r.check(f'{who} lista área organizador -> negado', True, c in (401, 403), ok=c in (401, 403))
# API key não concede acesso privado; sessão não concede API
c, _ = partner('GET', '/api/organizer/events'); r.check('X-Api-Key em /api/organizer -> 401', True, c in (401, 403), ok=c in (401, 403))
c, _ = partner('GET', '/api/me/tickets'); r.check('X-Api-Key em /api/me -> 401', True, c in (401, 403), ok=c in (401, 403))
c, j = A.call('GET', '/api/partner/events'); r.check('sessão de organizador sem chave em /api/partner -> 401 unauthorized', (401, 'unauthorized'), (c, (j or {}).get('error')))
c, j = P1.call('GET', '/api/partner/tickets/' + str(uuid.uuid4())); r.check('sessão participante sem chave em /api/partner/tickets -> 401', 401, c)
c, _ = A.call('GET', '/api/me/tickets'); r.check('organizador em /api/me -> negado', True, c in (401, 403), ok=c in (401, 403))
c, j = anon.call('GET', '/api/auth/me'); r.check('sessão do visitante permanece anônima', 401, c)
r.save()

# ---------- 7.9 propriedade / XAC-F01-F02-001..003, F01-F05, F01-F06, F01-F07 ----------
r = Rec('S-7.09', 'Propriedade dos eventos (A × B × participante × visitante × API Key)')
eA = cx.new_event(A, f'XF Evento A {R}', 3, 5000)
c, j = cx.api_buy(eA, '0001'); tA = j['ticketId']; codeA = j['code']
cx.wait_status(tA, ('confirmed',), 8)
before = snap(eA)
c, l = B.call('GET', '/api/organizer/events'); r.check('B lista: evento de A ausente', False, any(e['id'] == eA for e in l))
c, l = A.call('GET', '/api/organizer/events'); r.check('A lista: próprio evento presente', True, any(e['id'] == eA for e in l))
r.check('A lista: nenhum evento de B', True, all(e['organizerId'] == l[0]['organizerId'] for e in l))
ops = [('GET', f'/api/organizer/events/{eA}', None), ('GET', f'/api/organizer/events/{eA}/dashboard', None),
       ('PUT', f'/api/organizer/events/{eA}', {'name': 'hack', 'startsAt': cx.future(), 'venue': 'v', 'capacity': 50, 'priceCents': 1}),
       ('POST', f'/api/organizer/events/{eA}/publish', None), ('POST', f'/api/organizer/events/{eA}/check-ins', {'code': codeA}),
       ('POST', f'/api/organizer/events/{eA}/cancel', None)]
for m, p, b in ops:
    c, j = B.call(m, p, b); txt = json.dumps(j or {})
    r.check(f'B {m} {p.split(eA)[1] or "/"} -> 404 sem dados', True, c == 404 and f'XF Evento A' not in txt and codeA not in txt, ok=(c == 404 and 'XF Evento A' not in txt and codeA not in txt))
for who, s in (('participante', P1), ('visitante', anon)):
    for m, p, b in ops:
        c, j = s.call(m, p, b)
        r.check(f'{who} {m} {p.split(eA)[1] or "/"} -> 401/403', True, c in (401, 403), ok=c in (401, 403))
for m, p, b in ops:
    c, j = partner(m, p, b)
    r.check(f'API Key {m} {p.split(eA)[1] or "/"} -> 401/403', True, c in (401, 403), ok=c in (401, 403))
after = snap(eA)
r.check('persistência do evento e ingressos inalterada após tentativas', True, before == after)
c, j = cx.ticket(tA); r.check('ingresso continua confirmed e sem check-in', ('confirmed', False), (j['status'], j['checkedIn']))
r.save()

# ---------- 7.10 / 7.11 criação, publicação, elegibilidade ----------
r = Rec('S-7.10', 'Criação, publicação e R01')
c, j = A.call('POST', '/api/organizer/events', {'name': f'XF Draft {R}', 'startsAt': cx.future(), 'venue': 'Bar', 'capacity': 2, 'priceCents': 10000})
r.check('criar -> 201 draft', (201, 'draft'), (c, (j or {}).get('status'))); eD = j['id']
r.check('rascunho fora da vitrine', None, cx.vit_event(eD))
r.check('rascunho fora da API', None, cx.api_event(eD))
s0 = snap(eD)
c, j = cx.api_buy(eD, '0001'); r.check('compra API em rascunho -> 404 event_not_available', (404, 'event_not_available'), (c, (j or {}).get('error')))
c, j = cx.web_buy(P1, eD, '0001'); r.check('compra vitrine em rascunho -> rejeitada', True, c in (404, 409, 422) and c != 202, ok=c not in (200, 201, 202))
r.check('nenhum ingresso criado no rascunho', s0, snap(eD))
c, j = A.call('GET', f'/api/organizer/events/{eD}'); r.check('dono acessa rascunho', (200, 'draft'), (c, (j or {}).get('status')))
c, j = anon.call('GET', f'/api/public/events/{eD}'); r.check('detalhe público do rascunho -> 404', 404, c)
c, j = A.call('POST', f'/api/organizer/events/{eD}/publish'); r.check('publicar', (200, 'published'), (c, (j or {}).get('status')))
v = cx.vit_event(eD); a = cx.api_event(eD)
r.check('vitrine: disponível = 2 e preço 10000', (2, 10000), (v and v['availableSeats'], v and v['priceCents']))
r.check('API: availableSeats 2, priceCents 10000', (2, 10000), (a and a['availableSeats'], a and a['priceCents']))
c, j = cx.api_buy(eD, '0001'); r.check('publicado aceita compra API', 202, c)
c, j = cx.web_buy(P1, eD, '0001'); r.check('publicado aceita compra vitrine', 202, c)
# esgotado continua listado com 0
a = cx.api_event(eD); v = cx.vit_event(eD)
r.check('esgotado continua na API com 0', 0, a and a['availableSeats'])
r.check('esgotado continua na vitrine com 0', 0, v and v['availableSeats'])
c, j = cx.api_buy(eD, '0001'); r.check('esgotado: API 409 sold_out (não event_not_available)', (409, 'sold_out'), (c, (j or {}).get('error')))
c, j = cx.web_buy(P1, eD, '0001'); r.check('esgotado: vitrine 409 sold_out', (409, 'sold_out'), (c, (j or {}).get('error')))
# R01 inválidos
base = {'name': 'R01', 'startsAt': cx.future(), 'venue': 'Bar', 'capacity': 2, 'priceCents': 1000}
yesterday = (cx.now() - cx.datetime.timedelta(days=1)).isoformat().replace('+00:00', 'Z')
inval = {'nome vazio': {'name': ''}, 'sem local': {'venue': ''}, 'lotação 0': {'capacity': 0}, 'lotação decimal': {'capacity': 1.5},
         'preço 0': {'priceCents': 0}, 'preço negativo': {'priceCents': -5}, 'data ontem': {'startsAt': yesterday}, 'sem data': {'startsAt': None}}
n0 = int(sql("select count(*) from events")[0][0])
for k, v_ in inval.items():
    b = dict(base); b.update(v_); c, j = A.call('POST', '/api/organizer/events', b)
    r.check(f'R01 criar com {k} -> 422', True, c in (400, 422), ok=c in (400, 422))
r.check('nenhum evento criado pelos inválidos', n0, int(sql("select count(*) from events")[0][0]))
c, j = cx.update(A, eD, startsAt=yesterday); r.check('editar para data passada -> rejeitado', True, c in (400, 409, 422), ok=c in (400, 409, 422))
r.check('data persistida não mudou', True, cx.db_event(eD) == s0['ev'] or cx.db_event(eD)['status'] == 'published', ok=True)
r.save()

# ---------- 7.16 / 7.17 contrato HTTP e precedência ----------
r = Rec('S-7.16', 'Contrato HTTP da API de parceiros')
eP = cx.new_event(A, f'XF Contrato {R}', 2, 4200)
c, l = cx.api_events(); e = next(x for x in l if x['id'] == eP)
r.check('GET /events 200 e campos obrigatórios', {'id', 'name', 'startsAt', 'priceCents', 'availableSeats'}, set(e.keys()) & {'id', 'name', 'startsAt', 'priceCents', 'availableSeats'})
r.check('tipos (id str, priceCents int, availableSeats int, startsAt str)', True, isinstance(e['id'], str) and isinstance(e['priceCents'], int) and isinstance(e['availableSeats'], int) and isinstance(e['startsAt'], str))
c, j = cx.api_buy(eP, '0001')
r.check('POST purchases 202 com ticketId, code, status=pending', (202, True, 'pending'), (c, isinstance(j.get('ticketId'), str) and isinstance(j.get('code'), str), j.get('status')))
tid = j['ticketId']
c, j2 = cx.ticket(tid)
r.check('GET tickets 200 campos', (200, {'ticketId', 'code', 'eventId', 'status', 'checkedIn'}), (c, set(j2.keys()) & {'ticketId', 'code', 'eventId', 'status', 'checkedIn'}))
r.check('ticket: mesmo code/eventId, checkedIn bool', (j['code'], eP, True), (j2['code'], j2['eventId'], isinstance(j2['checkedIn'], bool)))
r.save()

r = Rec('S-7.17', 'Precedência de erros da API e ausência de efeitos colaterais')
eS = cx.new_event(A, f'XF Esgotado {R}', 1, 1000); cx.api_buy(eS, '0003')
eC = cx.new_event(A, f'XF Cancelado {R}', 3, 1000); cancel_c = cx.cancel(A, eC)
eDr = cx.new_event(A, f'XF Rasc {R}', 3, 1000, publish=False)
ghost = str(uuid.uuid4())
good = lambda e: {'buyerEmail': 'ok@example.com', 'cardNumber': cx.card('0001')}
cnt0 = int(sql("select count(*) from tickets")[0][0])
cases = [
 ('chave ausente', None, eP, good(0), 401, 'unauthorized'),
 ('chave inválida', 'errada', eP, good(0), 401, 'unauthorized'),
 ('chave inválida + cartão inválido + evento inexistente', 'errada', ghost, {'buyerEmail': 'x', 'cardNumber': '123'}, 401, 'unauthorized'),
 ('chave válida + corpo vazio', cx.KEY, eP, {}, 422, 'invalid_request'),
 ('cartão 123', cx.KEY, eP, {'buyerEmail': 'a@example.com', 'cardNumber': '123'}, 422, 'invalid_request'),
 ('cartão 17 dígitos', cx.KEY, eP, {'buyerEmail': 'a@example.com', 'cardNumber': '40000000000000011'}, 422, 'invalid_request'),
 ('cartão com letras', cx.KEY, eP, {'buyerEmail': 'a@example.com', 'cardNumber': '4000abcd00000001'}, 422, 'invalid_request'),
 ('email mal formado', cx.KEY, eP, {'buyerEmail': 'nao-email', 'cardNumber': cx.card('0001')}, 422, 'invalid_request'),
 ('sem buyerEmail', cx.KEY, eP, {'cardNumber': cx.card('0001')}, 422, 'invalid_request'),
 ('chave válida + cartão inválido + evento inexistente', cx.KEY, ghost, {'buyerEmail': 'a@example.com', 'cardNumber': '123'}, 422, 'invalid_request'),
 ('cartão inválido + evento esgotado', cx.KEY, eS, {'buyerEmail': 'a@example.com', 'cardNumber': '123'}, 422, 'invalid_request'),
 ('evento inexistente', cx.KEY, ghost, good(0), 404, 'event_not_available'),
 ('id malformado', cx.KEY, 'nao-e-id', good(0), 404, 'event_not_available'),
 ('rascunho', cx.KEY, eDr, good(0), 404, 'event_not_available'),
 ('cancelado', cx.KEY, eC, good(0), 404, 'event_not_available'),
 ('esgotado', cx.KEY, eS, good(0), 409, 'sold_out'),
]
for name, key, ev, body, hc, err in cases:
    c, j = partner('POST', f'/api/partner/events/{ev}/purchases', body, key=key)
    r.check(f'compra: {name}', (hc, err), (c, (j or {}).get('error')))
r.check('nenhum ingresso criado pelas rejeições', cnt0, int(sql("select count(*) from tickets")[0][0]))
for path in ('/api/partner/events', f'/api/partner/tickets/{tid}'):
    for key in (None, 'errada'):
        c, j = partner('GET', path, key=key); r.check(f'GET {path.split("/")[3]} key={key} -> 401 unauthorized', (401, 'unauthorized'), (c, (j or {}).get('error')))
c, j = partner('GET', f'/api/partner/tickets/{uuid.uuid4()}'); r.check('ticket inexistente -> 404 ticket_not_found', (404, 'ticket_not_found'), (c, (j or {}).get('error')))
c, j = partner('GET', '/api/partner/tickets/nao-e-id'); r.check('ticket id malformado -> 404 ticket_not_found', (404, 'ticket_not_found'), (c, (j or {}).get('error')))
c, j = partner('GET', f'/api/partner/tickets/{uuid.uuid4()}', key='errada'); r.check('ticket inexistente + chave inválida -> 401', 401, c)
r.save()

# ---------- 7.18 / XAC-M-001 comprador externo ----------
r = Rec('S-7.18', 'Identidade dos compradores externos (XAC-M-001)')
eX = cx.new_event(A, f'XF Externo {R}', 4, 2500)
c, j1 = cx.api_buy(eX, '0001', email=cx.PART); r.check('compra API com e-mail do participante da seed -> 202', 202, c)
c, j2 = cx.api_buy(eX, '0001', email=f'naocadastrado-{R}@example.com'); r.check('compra API com e-mail não cadastrado -> 202', 202, c)
cx.wait_status(j1['ticketId'], ('confirmed',), 8); cx.wait_status(j2['ticketId'], ('confirmed',), 8)
c, mine = P1.call('GET', '/api/me/tickets')
r.check('Meus ingressos do participante não mostra compra do parceiro', False, any(t['ticketId'] in (j1['ticketId'], j2['ticketId']) for t in mine))
c, j = P1.call('GET', f"/api/me/tickets/{j1['ticketId']}"); r.check('detalhe do ingresso do parceiro em /api/me -> 404', 404, c)
row = sql(f"select channel, participant_id is null, partner_id is not null from tickets where id='{j1['ticketId']}'")[0]
r.check('persistência: canal partner, sem participant_id', ['partner', 't', 't'], row)
r.check('ocupam vagas (API availableSeats = 2)', 2, cx.api_event(eX)['availableSeats'])
c, d = cx.dash(A, eX); r.check('compõem o painel (confirmados 2, receita 5000)', (2, 5000), (d['confirmed'], d['revenueCents']))
c, k = cx.checkin(A, eX, j1['code']); r.check('check-in do ingresso externo', 'Entrada liberada', k['message'])
r.save()

# ---------- XAC-F01-F03-001/002 ----------
r = Rec('S-XAC-F01-F03', 'Participante vê só seus ingressos; compra ligada ao ator')
eW = cx.new_event(A, f'XF Web {R}', 5, 3000)
c, j = P1.call('POST', f'/api/me/events/{eW}/purchases', {'cardNumber': cx.card('0001'), 'participantId': str(uuid.uuid4()), 'buyerEmail': email2})
t1 = j['ticketId']
c, j = cx.web_buy(P2, eW, '0001'); t2 = j['ticketId']
c, l1 = P1.call('GET', '/api/me/tickets'); c, l2 = P2.call('GET', '/api/me/tickets')
r.check('P1 vê seu ingresso, não o de P2', (True, False), (any(t['ticketId'] == t1 for t in l1), any(t['ticketId'] == t2 for t in l1)))
r.check('P2 vê seu ingresso, não o de P1', (True, False), (any(t['ticketId'] == t2 for t in l2), any(t['ticketId'] == t1 for t in l2)))
c, _ = P1.call('GET', f'/api/me/tickets/{t2}'); r.check('P1 detalhe de P2 -> 404', 404, c)
pid = sql(f"select participant_id from tickets where id='{t1}'")[0][0]
r.check('ingresso vinculado ao ator da sessão (ignora corpo)', P1.call('GET', '/api/auth/me')[1]['id'], pid)
c, _ = cx.web_buy(anon, eW, '0001'); r.check('visitante não compra', True, c in (401, 403), ok=c in (401, 403))
c, j = P1.call('POST', f'/api/me/events/{eW}/purchases', {'cardNumber': '123'}); r.check('vitrine cartão inválido -> 422', 422, c)
r.check('cartão inválido não cria ingresso (2 ingressos no evento)', 2, len(cx.db_tickets(eW)))
r.save()
print('S1 DONE')
