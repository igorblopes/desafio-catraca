#!/bin/bash
# PROC-CONC-OFFICIAL (CT-F04-019), forma 3b; uma rodada por chamada: conc.sh <R>
. /tmp/claude-0/eval/env.sh; R=$1; D=$E/conc/R$R; mkdir -p $D; cd $D
EVENT_ID=$(new_event $J/orgA.jar "CONC-R$R-EVAL-F04-001" 5 10000)
LOG=$D/run.txt; T0=$(ts)
echo "# Rodada R=$R — evento novo $EVENT_ID (lotação 5, 10000 centavos), início $T0" > $LOG
echo '$ seq 30 | xargs -P 30 -I{} curl -s -o "out-{}.json" -w "%{http_code}\n" -X POST "$API/api/partner/events/$EVENT_ID/purchases" -H "X-Api-Key: $KEY" -H "Content-Type: application/json" -d '"'"'{"buyerEmail":"carga{}@example.com","cardNumber":"4000********0001"}'"'"' | sort | uniq -c' >> $LOG
export API EVENT_ID KEY
seq 30 | xargs -P 30 -I{} curl -s -o "out-{}.json" \
  -w "%{http_code}\n" \
  -X POST "$API/api/partner/events/$EVENT_ID/purchases" \
  -H "X-Api-Key: $KEY" \
  -H "Content-Type: application/json" \
  -d '{"buyerEmail":"carga{}@example.com","cardNumber":"4000********0001"}' \
  | sort | uniq -c | tee $E/conc-R$R-codes.txt >> $LOG
T1=$(ts); echo "fim do disparo: $T1" >> $LOG
echo "--- compra extra imediata" >> $LOG; pbuy $EVENT_ID "extra@example.com" $C0001 >> $LOG
echo "--- corpos (node)" >> $LOG
node -e '
const fs=require("fs");let acc=[],sold=0,other=[];for(let i=1;i<=30;i++){const s=fs.readFileSync(`out-${i}.json`,"utf8");let o;try{o=JSON.parse(s)}catch{other.push([i,s]);continue}
if(s==="{\"error\":\"sold_out\"}")sold++;else if(o.ticketId&&o.code&&o.status==="pending"&&Object.keys(o).sort().join()==="code,status,ticketId")acc.push(o.ticketId);else other.push([i,s]);}
console.log("aceitos (ticketId,code,status=pending):",acc.length,"| corpos byte a byte {\"error\":\"sold_out\"}:",sold,"| outros:",JSON.stringify(other));fs.writeFileSync("accepted-ids.txt",acc.sort().join("\n")+"\n");' >> $LOG
echo "--- log: purchase.rejected reason=sold_out para o evento" >> $LOG
(cd $WT && ./scripts/logs.sh api 2>/dev/null) | grep "purchase.rejected" | grep "$EVENT_ID" > log-rejected.txt
echo "linhas purchase.rejected com reason=sold_out: $(grep -c 'reason=sold_out' log-rejected.txt) (total purchase.rejected do evento: $(wc -l < log-rejected.txt); inclui a compra extra)" >> $LOG
echo "--- SQL" >> $LOG
sql "select status, count(*) from tickets where event_id='$EVENT_ID' group by status" >> $LOG
sql "select id from tickets where event_id='$EVENT_ID' order by id" | sed -n '3,7p' | tr -d ' ' | sort > db-ids.txt
echo "ids do banco == ids dos 202: $(diff -q db-ids.txt accepted-ids.txt >/dev/null && echo sim || echo NAO) ($(wc -l < db-ids.txt) x $(wc -l < accepted-ids.txt))" >> $LOG
echo "--- pós-processamento (polling 500 ms, limite 10 s a partir do fim do disparo $T1)" >> $LOG
node -e '
const [base,key,ev,t1]=process.argv.slice(1);const H={"X-Api-Key":key};const ids=require("fs").readFileSync("accepted-ids.txt","utf8").trim().split("\n");const start=Date.parse(t1);
(async()=>{while(true){const t=new Date();const seats=(await (await fetch(base+"/api/partner/events",{headers:H})).json()).find(e=>e.id===ev).availableSeats;const st=[];for(const id of ids)st.push((await (await fetch(base+"/api/partner/tickets/"+id,{headers:H})).json()).status);
const c=st.filter(s=>s==="confirmed").length;console.log(t.toISOString(),"t+"+((t-start)/1000).toFixed(2)+"s","availableSeats="+seats,"confirmed="+c+"/5",JSON.stringify(st));
if(c===5&&seats===0){console.log("OK: 5 confirmed e availableSeats=0 em",((t-start)/1000).toFixed(2),"s");break}if(t-start>10000){console.log("FALHA: limite de 10 s");break}await new Promise(r=>setTimeout(r,500))}})()' $BASE $KEY $EVENT_ID $T1 >> $LOG
sql "select status, count(*) from tickets where event_id='$EVENT_ID' group by status" >> $LOG
for f in $LOG log-rejected.txt; do mask < $f > $f.m && mv $f.m $f; done
