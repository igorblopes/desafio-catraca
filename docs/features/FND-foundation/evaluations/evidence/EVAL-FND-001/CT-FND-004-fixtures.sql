\set VERBOSITY verbose
INSERT INTO events (id,organizer_id,name,venue,starts_at,capacity,price_cents,status) VALUES
 ('00000000-0000-0000-0002-000000000004','00000000-0000-0000-0001-000000000001','EVAL-FND-001-CT004','Local',now()+interval '30 days',10,10000,'published');
INSERT INTO tickets (id,code,event_id,participant_id,channel,price_cents,status)
SELECT ('00000000-0000-0000-0004-00000000000'||n)::uuid, 'CT004-'||s, '00000000-0000-0000-0002-000000000004','00000000-0000-0000-0001-000000000002','storefront',10000,s
  FROM (VALUES (1,'pending'),(2,'confirmed'),(3,'declined'),(4,'cancelled'),(5,'refunded')) v(n,s);
SELECT status, count(*) FROM tickets WHERE event_id='00000000-0000-0000-0002-000000000004' GROUP BY status ORDER BY status;
SELECT count(*) AS ocupacao FROM tickets WHERE event_id='00000000-0000-0000-0002-000000000004' AND status IN ('pending','confirmed');
-- mesma consulta do TicketOccupancyQuery (backend/.../tickets/persistence/TicketOccupancyQuery.java:23)
SELECT count(*) AS ocupacao_sql_do_servico FROM tickets WHERE event_id = '00000000-0000-0000-0002-000000000004' AND status IN ('pending', 'confirmed');
