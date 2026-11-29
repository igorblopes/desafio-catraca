-- CT-FND-002 passo 4: ingresso cancelled por fixture e a mesma UPDATE condicional usada por TicketLifecycle.confirm
-- (TicketWriteRepository.java:52-53: update tickets set status = :to, status_changed_at = now() where id = :id and status = :from)
INSERT INTO tickets (id,code,event_id,participant_id,channel,price_cents,status) VALUES
 ('00000000-0000-0000-0005-000000000001','CT002-CANC','00000000-0000-0000-0002-000000000001','00000000-0000-0000-0001-000000000002','storefront',10000,'cancelled'),
 ('00000000-0000-0000-0005-000000000002','CT002-CONF','00000000-0000-0000-0002-000000000001','00000000-0000-0000-0001-000000000002','storefront',10000,'confirmed');
-- aprovação sobre cancelled (célula proibida): 0 linhas
UPDATE tickets SET status='confirmed', status_changed_at=now() WHERE id='00000000-0000-0000-0005-000000000001' AND status='pending';
-- check-in sobre confirmed (permitido): 1 linha, status inalterado (TicketWriteRepository.java:83-84)
UPDATE tickets SET checked_in=true, checked_in_at=now() WHERE id='00000000-0000-0000-0005-000000000002' AND status='confirmed' AND NOT checked_in;
-- segundo check-in: 0 linhas
UPDATE tickets SET checked_in=true, checked_in_at=now() WHERE id='00000000-0000-0000-0005-000000000002' AND status='confirmed' AND NOT checked_in;
SELECT code,status,checked_in,(checked_in_at IS NOT NULL) AS tem_horario FROM tickets WHERE code LIKE 'CT002-%' ORDER BY code;
