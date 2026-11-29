#!/bin/bash
. /tmp/claude-0/eval/env.sh; cd $E
row() { local r; r=$("$@" 2>&1); printf '%s | %s\n' "$(printf %s "$r" | tail -1)" "$(printf %s "$r" | sed '$d' | tr -d '\n')"; }
TID=$(cat /tmp/claude-0/eval/tid3)
# ---------- CT-005
{ echo "# CT-F04-005 — Ingresso inexistente ($(ts))"; U=$(cat /proc/sys/kernel/random/uuid)
  for id in $U abc; do echo "--- GET /api/partner/tickets/$id"; P $API/api/partner/tickets/$id | tee /tmp/claude-0/eval/r5; printf 'corpo byte a byte == {"error":"ticket_not_found"}: '; [ "$(sed '$d' /tmp/claude-0/eval/r5)" = '{"error":"ticket_not_found"}' ] && echo sim || echo NAO; done; } > CT-F04-005.txt
# ---------- CT-006
EV6=$(new_event $J/orgA.jar "CT006-EVAL-F04-001" 20 10000)
INKEY=chave-inativa-eval-f04-001; INHASH=$(printf %s "$INKEY" | sha256sum | cut -d' ' -f1)
{ echo "# CT-F04-006 — Autenticação nas três rotas ($(ts))"; echo "evento=$EV6 ticket(existente)=$TID"
  echo "--- fixture (PROC-FIXTURE): chave inativa"; FX="INSERT INTO partner_credentials (id, name, key_hash, active) VALUES (gen_random_uuid(), 'Parceiro Inativo EVAL-F04-001', '$INHASH', false)"; echo "SQL: $FX"; sql "$FX"
  echo; echo "| Chave | GET /events | POST /events/{id}/purchases | GET /tickets/{id} |"; echo "|---|---|---|---|"
  BODY="{\"buyerEmail\":\"auth@example.com\",\"cardNumber\":\"$C0001\"}"
  for mode in ausente invalida-eval inativa valida; do
    case $mode in ausente) H=();; invalida-eval) H=(-H "X-Api-Key: invalida-eval");; inativa) H=(-H "X-Api-Key: $INKEY");; valida) H=(-H "X-Api-Key: $KEY");; esac
    a=$(curl -s -w ' HTTP %{http_code}' "${H[@]}" $API/api/partner/events | sed -E 's/^\[.*\] HTTP/[lista…] HTTP/')
    b=$(curl -s -w ' HTTP %{http_code}' "${H[@]}" -H "Content-Type: application/json" -X POST $API/api/partner/events/$EV6/purchases -d "$BODY")
    c=$(curl -s -w ' HTTP %{http_code}' "${H[@]}" $API/api/partner/tickets/$TID)
    echo "| $mode | \`$a\` | \`$b\` | \`$c\` |"
  done
  echo; echo "--- ingressos do evento (só a chamada válida deve criar):"; sql "select channel, buyer_email, status from tickets where event_id='$EV6'"; } > CT-F04-006.txt
# ---------- CT-007
EV7=$(new_event $J/orgA.jar "CT007-EVAL-F04-001" 5 10000)
{ echo "# CT-F04-007 — Corpo inválido ($(ts))"; echo "evento=$EV7 (5 vagas)"; echo; echo "| Entrada | HTTP | Corpo |"; echo "|---|---|---|"
  inv() { local label=$1; shift; local r; r=$(curl -s -w '\n%{http_code}' -H "X-Api-Key: $KEY" "$@" -X POST $API/api/partner/events/$EV7/purchases); echo "| $label | $(echo "$r"|tail -1) | \`$(echo "$r"|sed '$d')\` |"; }
  J_=( -H "Content-Type: application/json" )
  inv "sem buyerEmail" "${J_[@]}" -d "{\"cardNumber\":\"$C0001\"}"
  inv "sem cardNumber" "${J_[@]}" -d '{"buyerEmail":"ana@example.com"}'
  inv 'buyerEmail "ana"' "${J_[@]}" -d "{\"buyerEmail\":\"ana\",\"cardNumber\":\"$C0001\"}"
  inv "cartão 15 dígitos" "${J_[@]}" -d '{"buyerEmail":"ana@example.com","cardNumber":"400000000000001"}'
  inv "cartão 17 dígitos" "${J_[@]}" -d '{"buyerEmail":"ana@example.com","cardNumber":"40000000000000011"}'
  inv "cartão com letra" "${J_[@]}" -d '{"buyerEmail":"ana@example.com","cardNumber":"400000000000000A"}'
  inv "JSON malformado {" "${J_[@]}" -d '{'
  inv "corpo vazio" "${J_[@]}"
  echo; echo "--- ingressos no evento"; sql "select count(*) from tickets where event_id='$EV7'"; } > CT-F04-007.txt
# ---------- CT-008
EV8D=$(new_draft $J/orgA.jar "CT008-rascunho-EVAL-F04-001" 5 10000)
{ echo "# CT-F04-008 — Evento indisponível ($(ts))"; echo "rascunho=$EV8D"; U=$(cat /proc/sys/kernel/random/uuid)
  for id in $U abc $EV8D; do echo "--- POST /api/partner/events/$id/purchases (corpo válido)"; pbuy $id "ana@example.com" $C0001; done
  echo "--- ingressos"; sql "select count(*) from tickets where event_id in ('$U','$EV8D')"; } > CT-F04-008.txt
# ---------- CT-009
EV9=$(new_event $J/orgA.jar "CT009-EVAL-F04-001" 1 10000)
{ echo "# CT-F04-009 — Evento esgotado ($(ts))"; echo "evento=$EV9 (lotação 1)"; echo "--- 1ª compra"; pbuy $EV9 "c1@example.com" $C0001; echo "--- 2ª compra"; pbuy $EV9 "c2@example.com" $C0001; echo "--- SQL"; sql "select count(*), string_agg(buyer_email, ',') from tickets where event_id='$EV9'"; } > CT-F04-009.txt
# ---------- CT-010
EVSO=$(new_event $J/orgA.jar "CT010-esgotado-EVAL-F04-001" 1 10000); pbuy $EVSO "fill@example.com" $C0001 > /tmp/claude-0/eval/r10fill
EVDR=$(new_draft $J/orgA.jar "CT010-rascunho-cheio-EVAL-F04-001" 1 10000)
PARTID=$(sql "select id from users where email='$PART_EMAIL'" | sed -n 3p | tr -d ' ')
FX10="INSERT INTO tickets (id, code, event_id, participant_id, channel, price_cents, status, checked_in, created_at, status_changed_at) VALUES (gen_random_uuid(), 'FX10' || upper(substr(md5(random()::text),1,4)), '$EVDR', '$PARTID', 'storefront', 10000, 'confirmed', false, now(), now())"
{ echo "# CT-F04-010 — Precedência ($(ts))"; echo "esgotado=$EVSO (lotação 1; compra real: $(head -1 /tmp/claude-0/eval/r10fill)) rascunho=$EVDR"; echo "fixture rascunho cheio: $FX10"; sql "$FX10"; sql "select status, capacity from events where id='$EVDR'"
  U=$(cat /proc/sys/kernel/random/uuid); VB="{\"buyerEmail\":\"prec@example.com\",\"cardNumber\":\"$C0001\"}"; IB='{"buyerEmail":"ana","cardNumber":"x"}'; B15='{"buyerEmail":"prec@example.com","cardNumber":"400000000000001"}'
  echo; echo "| Caso | Chave | Corpo | Evento | Esperado | HTTP | Corpo |"; echo "|---|---|---|---|---|---|---|"
  cs() { local c=$1 k=$2 kd=$3 bd=$4 b=$5 ed=$6 e=$7 exp=$8; local H=(); [ -n "$k" ] && H=(-H "X-Api-Key: $k"); local r; r=$(curl -s -w '\n%{http_code}' "${H[@]}" -H "Content-Type: application/json" -X POST $API/api/partner/events/$e/purchases -d "$b"); echo "| $c | $kd | $bd | $ed | $exp | $(echo "$r"|tail -1) | \`$(echo "$r"|sed '$d')\` |"; }
  cs a "" ausente inválido "$IB" "inexistente ($U)" $U "401 unauthorized"
  cs b invalida-eval inválida válido "$VB" esgotado $EVSO "401 unauthorized"
  cs c "$KEY" válida inválido "$IB" inexistente $U "422 invalid_request"
  cs d "$KEY" válida "inválido (15 dígitos)" "$B15" esgotado $EVSO "422 invalid_request"
  cs e "$KEY" válida válido "$VB" "rascunho cheio (fixture)" $EVDR "404 event_not_available"
  cs f "$KEY" válida válido "$VB" esgotado $EVSO "409 sold_out"
  echo; sql "select event_id, count(*) from tickets where event_id in ('$EVSO','$EVDR') group by 1"; } > CT-F04-010.txt
# ---------- CT-012
EV12=$(new_event $J/orgA.jar "CT012-EVAL-F04-001" 10 10000)
{ echo "# CT-F04-012 — Status literais ($(ts))"; echo "evento=$EV12"
  for st in pending confirmed declined cancelled refunded; do
    FX="INSERT INTO tickets (id, code, event_id, participant_id, channel, price_cents, status, checked_in, created_at, status_changed_at) VALUES (gen_random_uuid(), 'FX12' || upper(substr(md5(random()::text),1,4)), '$EV12', '$PARTID', 'storefront', 10000, '$st', false, now(), now()) RETURNING id"
    echo "--- fixture: $FX"; id=$(sql "$FX" | sed -n 3p | tr -d ' ')
    r=$(P $API/api/partner/tickets/$id); echo "$r"; dbst=$(sql "select status from tickets where id='$id'" | sed -n 3p | tr -d ' ')
    apist=$(echo "$r" | sed '$d' | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>console.log(JSON.parse(s).status))')
    echo "banco=$dbst api=$apist iguais=$([ "$dbst" = "$apist" ] && echo sim || echo NAO)"
  done; } > CT-F04-012.txt
for f in CT-F04-00[5-9].txt CT-F04-010.txt CT-F04-012.txt; do mask < $f > $f.m && mv $f.m $f; done
