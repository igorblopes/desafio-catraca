\set VERBOSITY verbose
\set ON_ERROR_STOP 0
-- fixtures (avaliação EVAL-FND-002)
INSERT INTO users(id,email,password_hash,name,role) VALUES ('00000000-0000-0000-0000-00000000f201','eval-org@fnd2.test','x','Eval Org','organizer'),('00000000-0000-0000-0000-00000000f202','eval-part@fnd2.test','x','Eval Part','participant');
INSERT INTO events(id,organizer_id,name,venue,starts_at,capacity,price_cents,status,published_at) VALUES ('00000000-0000-0000-0000-00000000e201','00000000-0000-0000-0000-00000000f201','Eval FND2','Sala',now()+interval '30 days',10,10000,'published',now());
INSERT INTO tickets(id,code,event_id,participant_id,channel,price_cents,status) VALUES ('00000000-0000-0000-0000-00000000a201','EVALFND2-001','00000000-0000-0000-0000-00000000e201','00000000-0000-0000-0000-00000000f202','storefront',10000,'pending');
-- passo 2: status fora dos 5 literais
INSERT INTO tickets(id,code,event_id,participant_id,channel,price_cents,status) VALUES (gen_random_uuid(),'EVALFND2-002','00000000-0000-0000-0000-00000000e201','00000000-0000-0000-0000-00000000f202','storefront',10000,'approved');
-- passo 3: code duplicado
INSERT INTO tickets(id,code,event_id,participant_id,channel,price_cents,status) VALUES (gen_random_uuid(),'EVALFND2-001','00000000-0000-0000-0000-00000000e201','00000000-0000-0000-0000-00000000f202','storefront',10000,'pending');
-- passo 4: channel partner sem partner_id
INSERT INTO tickets(id,code,event_id,channel,price_cents,status,buyer_email) VALUES (gen_random_uuid(),'EVALFND2-004','00000000-0000-0000-0000-00000000e201','partner',10000,'pending','b@x.test');
-- passo 5: checked_in=true com checked_in_at nulo
INSERT INTO tickets(id,code,event_id,participant_id,channel,price_cents,status,checked_in) VALUES (gen_random_uuid(),'EVALFND2-005','00000000-0000-0000-0000-00000000e201','00000000-0000-0000-0000-00000000f202','storefront',10000,'confirmed',true);
-- passo 6a: capacity=0 ; 6b: price_cents=0
INSERT INTO events(id,organizer_id,name,venue,starts_at,capacity,price_cents) VALUES (gen_random_uuid(),'00000000-0000-0000-0000-00000000f201','Cap0','Sala',now()+interval '30 days',0,10000);
INSERT INTO events(id,organizer_id,name,venue,starts_at,capacity,price_cents) VALUES (gen_random_uuid(),'00000000-0000-0000-0000-00000000f201','Price0','Sala',now()+interval '30 days',10,0);
-- extra: status maiúsculo
INSERT INTO tickets(id,code,event_id,participant_id,channel,price_cents,status) VALUES (gen_random_uuid(),'EVALFND2-0X','00000000-0000-0000-0000-00000000e201','00000000-0000-0000-0000-00000000f202','storefront',10000,'PENDING');
-- passo 7: válido, pending, buyer_email nulo, storefront
INSERT INTO tickets(id,code,event_id,participant_id,channel,price_cents,status,buyer_email) VALUES (gen_random_uuid(),'EVALFND2-007','00000000-0000-0000-0000-00000000e201','00000000-0000-0000-0000-00000000f202','storefront',10000,'pending',NULL);
SELECT code,status,channel,buyer_email FROM tickets WHERE event_id='00000000-0000-0000-0000-00000000e201' ORDER BY code;
