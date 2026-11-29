#!/bin/bash
. /tmp/claude-0/eval/env.sh; cd $E
seats() { P $API/api/partner/events | body | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{const e=JSON.parse(s).find(x=>x.id===process.argv[1]);console.log(e?e.availableSeats:"ausente")})' "$1"; }
# ---------- CT-014
EVA=$(new_event $J/orgA.jar "CT014a-EVAL-F04-001" 3 10000)
EVB=$(new_event $J/orgA.jar "CT014b-EVAL-F04-001" 2 10000)
{ echo "# CT-F04-014 — Dois canais, mesma disponibilidade ($(ts))"
  echo "## (a) lotação 3 — evento $EVA"
  echo "--- vitrine: compra 1 (participante da seed)"; sbuy $J/part.jar $EVA $C0001
  echo "--- vitrine: compra 2 (p01)"; sbuy $J/p01.jar $EVA $C0001
  echo "--- GET /api/partner/events → availableSeats do evento: $(seats $EVA)"
  echo "--- API: 3ª compra"; pbuy $EVA "a3@example.com" $C0001
  echo "--- API: 4ª compra"; pbuy $EVA "a4@example.com" $C0001
  sql "select channel, count(*) from tickets where event_id='$EVA' group by 1 order by 1"
  echo "## (b) lotação 2 — evento $EVB"
  echo "--- API: compra 1"; pbuy $EVB "b1@example.com" $C0001
  echo "--- API: compra 2"; pbuy $EVB "b2@example.com" $C0001
  echo "--- GET /api/public/events (visitante, sem sessão) → evento:"; curl -s $API/api/public/events | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>console.log(JSON.stringify(JSON.parse(s).find(x=>x.id===process.argv[1]))))' $EVB
  echo "--- participante (p02) tenta comprar pela vitrine"; sbuy $J/p02.jar $EVB $C0001
  sql "select channel, count(*) from tickets where event_id='$EVB' group by 1"
  echo "(screenshot do visitante em / : ui/ct014b-vitrine-esgotado.png; log em ui/ui-log.txt)"; } > CT-F04-014.txt
echo "$EVB" > /tmp/claude-0/eval/ev14b
# ---------- CT-015
EV15=$(new_event $J/orgA.jar "CT015-EVAL-F04-001" 5 10000)
{ echo "# CT-F04-015 — Ingresso da vitrine consultável pela API ($(ts))"; echo "evento=$EV15"
  echo "--- compra pela vitrine (p03)"; R=$(sbuy $J/p03.jar $EV15 $C0001); echo "$R"; TID=$(echo "$R" | jget ticketId)
  echo "--- GET /api/partner/tickets/$TID"; A=$(P $API/api/partner/tickets/$TID); echo "$A"
  echo "--- GET /api/me/tickets/$TID (p03)"; B=$(call $J/p03.jar GET /api/me/tickets/$TID); echo "$B"
  echo "--- comparação"; node -e 'const a=JSON.parse(process.argv[1].split("\nHTTP")[0]),b=JSON.parse(process.argv[2].split("\nHTTP")[0]);for(const k of ["code","eventId","status"])console.log(k,a[k],b[k],a[k]===b[k]?"iguais":"DIFERENTES")' "$A" "$B"
  sleep 4; echo "--- após 4 s"; A=$(P $API/api/partner/tickets/$TID); B=$(call $J/p03.jar GET /api/me/tickets/$TID); echo "$A"; echo "$B"
  node -e 'const a=JSON.parse(process.argv[1].split("\nHTTP")[0]),b=JSON.parse(process.argv[2].split("\nHTTP")[0]);for(const k of ["code","eventId","status"])console.log(k,a[k],b[k],a[k]===b[k]?"iguais":"DIFERENTES")' "$A" "$B"; } > CT-F04-015.txt
# ---------- CT-017
EV17=$(new_event $J/orgA.jar "CT017-EVAL-F04-001" 5 10000)
{ echo "# CT-F04-017 — Mesma regra de cartão nos dois canais ($(ts))"; echo "evento=$EV17"
  for card in 400000000000001 400000000000000A; do
    echo "--- vitrine (p04), cartão $card"; sbuy $J/p04.jar $EV17 $card
    echo "--- API, cartão $card"; pbuy $EV17 "card@example.com" $card; done
  echo "--- ingressos"; sql "select count(*) from tickets where event_id='$EV17'"; } > CT-F04-017.txt
# ---------- CT-018
EV18=$(new_event $J/orgA.jar "CT018-EVAL-F04-001" 5 10000)
{ echo "# CT-F04-018 — Compra de parceiro não vai para conta de participante ($(ts))"; echo "evento=$EV18 PART_EMAIL=$PART_EMAIL"
  echo "--- parceiro compra com buyerEmail = PART_EMAIL"; R=$(pbuy $EV18 "$PART_EMAIL" $C0001); echo "$R"; TID=$(echo "$R" | jget ticketId)
  echo "--- participante da seed: GET /api/me/tickets"; L=$(call $J/part.jar GET /api/me/tickets); echo "$L"
  echo "ingresso $TID aparece na lista? $(echo "$L" | grep -c "$TID") ocorrência(s); evento $EV18 aparece? $(echo "$L" | grep -c "$EV18")"
  echo "--- participante: GET /api/me/tickets/$TID"; call $J/part.jar GET /api/me/tickets/$TID
  echo "--- parceiro: GET /api/partner/tickets/$TID"; P $API/api/partner/tickets/$TID
  echo "--- SQL"; sql "select id, channel, participant_id, participant_id is null as participant_null, buyer_email from tickets where id='$TID'"; } > CT-F04-018.txt
for f in CT-F04-014.txt CT-F04-015.txt CT-F04-017.txt CT-F04-018.txt; do mask < $f > $f.m && mv $f.m $f; done
