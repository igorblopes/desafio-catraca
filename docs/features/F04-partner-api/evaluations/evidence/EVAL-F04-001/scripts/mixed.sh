#!/bin/bash
# CT-F04-020: 15 vitrine (p01..p15) + 15 API disparadas juntas (xargs -P 30); conc-mixed.sh <n>
. /tmp/claude-0/eval/env.sh; N=$1; D=$E/mixed/M$N; mkdir -p $D; cd $D
EV=$(new_event $J/orgA.jar "MIX-$N-EVAL-F04-001" 5 10000)
# pré-calcula o XSRF de cada participante
for i in $(seq -w 1 15); do echo "s $i $(awk '$6=="XSRF-TOKEN"{print $7}' $J/p$i.jar)"; echo "a $i -"; done > jobs.txt
export BASE KEY EV J C0001
one() { set -- $1 $2 $3; if [ "$1" = s ]; then curl -s -o "out-s$2.json" -w "storefront %{http_code}\n" -b $J/p$2.jar -H "X-XSRF-TOKEN: $3" -H "Content-Type: application/json" -X POST "$BASE/api/me/events/$EV/purchases" -d "{\"cardNumber\":\"$C0001\"}";
  else curl -s -o "out-a$2.json" -w "partner %{http_code}\n" -H "X-Api-Key: $KEY" -H "Content-Type: application/json" -X POST "$BASE/api/partner/events/$EV/purchases" -d "{\"buyerEmail\":\"mix$2@example.com\",\"cardNumber\":\"$C0001\"}"; fi; }
export -f one
T0=$(ts); cat jobs.txt | xargs -P 30 -I{} bash -c 'one {}' | sort | uniq -c > codes.txt; T1=$(ts)
{ echo "# Evento $N: $EV (lotação 5) — disparo $T0 → $T1"; echo "--- códigos por canal"; cat codes.txt
  echo "--- corpos 409"; cat out-*.json | grep -o '"error":"[a-z_]*"' | sort | uniq -c
  echo "--- SQL (ocupadas = pending+confirmed)"; sql "select channel, status, count(*) from tickets where event_id='$EV' group by 1,2 order by 1"; sql "select count(*) filter (where status in ('pending','confirmed')) as ocupadas, count(*) as total from tickets where event_id='$EV'"; } > summary.txt
