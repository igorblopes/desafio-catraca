#!/bin/bash
. /tmp/claude-0/eval/env.sh; cd $E
EV=$(new_event $J/orgA.jar "CT003-EVAL-F04-001-t2" 5 10000)
O3=CT-F04-003.txt; O4=CT-F04-004.txt
echo "# CT-F04-003 — Compra aceita ($(ts))" > $O3; echo "evento=$EV" >> $O3
echo '$ P -X POST $API/api/partner/events/$EV/purchases -d {"buyerEmail":"ana@example.com","cardNumber":"4000********0001"}' >> $O3
curl -s -D /tmp/claude-0/eval/h3.txt -w "\nHTTP %{http_code}\n" -H "X-Api-Key: $KEY" -H "Content-Type: application/json" -X POST $API/api/partner/events/$EV/purchases -d "{\"buyerEmail\":\"ana@example.com\",\"cardNumber\":\"$C0001\"}" > /tmp/claude-0/eval/r3.txt
TRESP=$(ts)
TID=$(jget ticketId < /tmp/claude-0/eval/r3.txt)
# CT-004 imediatamente
{ echo "# CT-F04-004 — Consulta de ingresso"; echo "ticketId=$TID (compra de CT-F04-003; resposta da compra em $TRESP)"; echo "--- logo após a compra ($(ts))"; P $API/api/partner/tickets/$TID | tee /tmp/claude-0/eval/r4a.txt; } > $O4.part
cat /tmp/claude-0/eval/r3.txt >> $O3
{ echo "--- cabeçalhos"; grep -i "^HTTP\|content-type" /tmp/claude-0/eval/h3.txt; echo "ticketId=$TID";
  echo "--- chaves"; body < /tmp/claude-0/eval/r3.txt | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{const o=JSON.parse(s);const k=Object.keys(o).sort().join(",");console.log(k,"== code,status,ticketId:",k==="code,status,ticketId","status=",o.status)})'
  echo "--- SQL"; sql "select t.id, t.channel, t.participant_id is null as participant_null, t.partner_id, pc.name as partner_name, pc.active, t.buyer_email, t.price_cents, t.status from tickets t left join partner_credentials pc on pc.id=t.partner_id where t.id='$TID'"; sql "select id, name, active from partner_credentials"; } >> $O3 2>&1
sleep 5
{ cat $O4.part; echo "--- 5 s depois ($(ts))"; P $API/api/partner/tickets/$TID | tee /tmp/claude-0/eval/r4b.txt; echo "--- chaves"; for f in r4a r4b; do body < /tmp/claude-0/eval/$f.txt | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{const o=JSON.parse(s);const k=Object.keys(o).sort().join(",");console.log(k,"== checkedIn,code,eventId,status,ticketId:",k==="checkedIn,code,eventId,status,ticketId","status=",o.status,"checkedIn=",o.checkedIn,"eventId==EV:",o.eventId===process.argv[1])})' $EV; done; } > $O4; rm $O4.part
for f in $O3 $O4; do mask < $f > $f.m && mv $f.m $f; done
echo "$TID" > /tmp/claude-0/eval/tid3; echo "$EV" > /tmp/claude-0/eval/ev3
