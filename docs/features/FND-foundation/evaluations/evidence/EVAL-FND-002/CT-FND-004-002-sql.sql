\set VERBOSITY verbose
-- CT-FND-004: evento com 1 ingresso de cada status
INSERT INTO events(id,organizer_id,name,venue,starts_at,capacity,price_cents,status,published_at) VALUES ('00000000-0000-0000-0000-00000000e204','00000000-0000-0000-0000-00000000f201','Eval FND2 occ','Sala',now()+interval '30 days',10,10000,'published',now());
INSERT INTO tickets(id,code,event_id,participant_id,channel,price_cents,status) SELECT gen_random_uuid(),'EVALFND2-OCC-'||s,'00000000-0000-0000-0000-00000000e204','00000000-0000-0000-0000-00000000f202','storefront',10000,s FROM unnest(ARRAY['pending','confirmed','declined','cancelled','refunded']) s;
SELECT status,count(*) FROM tickets WHERE event_id='00000000-0000-0000-0000-00000000e204' GROUP BY status ORDER BY status;
SELECT count(*) AS occupied FROM tickets WHERE event_id='00000000-0000-0000-0000-00000000e204' AND status IN ('pending','confirmed');
-- CT-FND-002 passo 4: aprovação condicional sobre cancelled; check-in condicional em confirmed
UPDATE tickets SET status='confirmed', status_changed_at=now() WHERE code='EVALFND2-OCC-cancelled' AND status='pending';
UPDATE tickets SET checked_in=true, checked_in_at=now() WHERE code='EVALFND2-OCC-confirmed' AND status='confirmed' AND checked_in=false;
UPDATE tickets SET checked_in=true, checked_in_at=now() WHERE code='EVALFND2-OCC-confirmed' AND status='confirmed' AND checked_in=false;
SELECT code,status,checked_in FROM tickets WHERE code IN ('EVALFND2-OCC-cancelled','EVALFND2-OCC-confirmed');
