\set VERBOSITY verbose
\echo '== Fixtures (organizador, participante, evento EVAL-FND-001-CT001)'
INSERT INTO users (id,email,password_hash,name,role) VALUES
 ('00000000-0000-0000-0001-000000000001','org.ct001@eval.test','x','Org CT001','organizer'),
 ('00000000-0000-0000-0001-000000000002','part.ct001@eval.test','x','Part CT001','participant');
INSERT INTO events (id,organizer_id,name,venue,starts_at,capacity,price_cents,status) VALUES
 ('00000000-0000-0000-0002-000000000001','00000000-0000-0000-0001-000000000001','EVAL-FND-001-CT001','Local',now()+interval '30 days',10,10000,'published');
\echo '== Passo 2: status approved (esperado 23514)'
INSERT INTO tickets (id,code,event_id,participant_id,channel,price_cents,status) VALUES
 ('00000000-0000-0000-0003-000000000002','CT001-S2','00000000-0000-0000-0002-000000000001','00000000-0000-0000-0001-000000000002','storefront',10000,'approved');
\echo '== Passo 3: code duplicado (esperado 23505 no segundo INSERT)'
INSERT INTO tickets (id,code,event_id,participant_id,channel,price_cents,status) VALUES
 ('00000000-0000-0000-0003-000000000031','CT001-DUP','00000000-0000-0000-0002-000000000001','00000000-0000-0000-0001-000000000002','storefront',10000,'pending');
INSERT INTO tickets (id,code,event_id,participant_id,channel,price_cents,status) VALUES
 ('00000000-0000-0000-0003-000000000032','CT001-DUP','00000000-0000-0000-0002-000000000001','00000000-0000-0000-0001-000000000002','storefront',10000,'pending');
\echo '== Passo 4: channel=partner sem partner_id (esperado 23514)'
INSERT INTO tickets (id,code,event_id,channel,buyer_email,price_cents,status) VALUES
 ('00000000-0000-0000-0003-000000000004','CT001-S4','00000000-0000-0000-0002-000000000001','partner','buyer@eval.test',10000,'pending');
\echo '== Passo 5: checked_in=true com checked_in_at nulo (esperado 23514)'
INSERT INTO tickets (id,code,event_id,participant_id,channel,price_cents,status,checked_in,checked_in_at) VALUES
 ('00000000-0000-0000-0003-000000000005','CT001-S5','00000000-0000-0000-0002-000000000001','00000000-0000-0000-0001-000000000002','storefront',10000,'confirmed',true,NULL);
\echo '== Passo 6a: evento capacity=0 (esperado 23514)'
INSERT INTO events (id,organizer_id,name,venue,starts_at,capacity,price_cents) VALUES
 ('00000000-0000-0000-0002-000000000061','00000000-0000-0000-0001-000000000001','EVAL-FND-001-CT001-cap0','Local',now()+interval '30 days',0,10000);
\echo '== Passo 6b: evento price_cents=0 (esperado 23514)'
INSERT INTO events (id,organizer_id,name,venue,starts_at,capacity,price_cents) VALUES
 ('00000000-0000-0000-0002-000000000062','00000000-0000-0000-0001-000000000001','EVAL-FND-001-CT001-price0','Local',now()+interval '30 days',10,0);
\echo '== Passo 7: pending, storefront, buyer_email nulo (esperado INSERT 0 1)'
INSERT INTO tickets (id,code,event_id,participant_id,channel,price_cents,status,buyer_email) VALUES
 ('00000000-0000-0000-0003-000000000007','CT001-S7','00000000-0000-0000-0002-000000000001','00000000-0000-0000-0001-000000000002','storefront',10000,'pending',NULL);
\echo '== Conferência final'
SELECT code,status,channel,buyer_email FROM tickets WHERE event_id='00000000-0000-0000-0002-000000000001' ORDER BY code;
SELECT count(*) AS eventos_invalidos FROM events WHERE id IN ('00000000-0000-0000-0002-000000000061','00000000-0000-0000-0002-000000000062');
\echo '== Status aceitos: tentativa com cada literal fora dos 5 (PENDING maiúsculo)'
INSERT INTO tickets (id,code,event_id,participant_id,channel,price_cents,status) VALUES
 ('00000000-0000-0000-0003-000000000008','CT001-S8','00000000-0000-0000-0002-000000000001','00000000-0000-0000-0001-000000000002','storefront',10000,'PENDING');
