#!/usr/bin/env bash
# E4/E5 (brief passo 15) = PROC-CONC-OFFICIAL + CT-F07-017: rajada oficial + polling do painel a cada 500 ms por até 10 s.
set -u
EV=/home/user/evalwork/ev; API=${BASE:-http://127.0.0.1:8097}; KEY=catraca-local-partner-key-2026
cd /home/user/evalwork
for R in E4 E5; do
  D=$EV/conc-$R; mkdir -p $D; cd $D
  EVENT_ID=$(node -e "import('/home/user/evalwork/lib.mjs').then(async L=>{const A=await L.orgA();console.log(await L.newEvent(A,'$R EVAL-F07-001',5,1000))})")
  echo "$EVENT_ID" > event-id.txt
  date -u +%FT%T.%3NZ > start.txt
  seq 30 | xargs -P 30 -I{} curl -s -o "out-{}.json" \
    -w "%{http_code}\n" \
    -X POST "$API/api/partner/events/$EVENT_ID/purchases" \
    -H "X-Api-Key: $KEY" \
    -H "Content-Type: application/json" \
    -d '{"buyerEmail":"carga{}@example.com","cardNumber":"4000000000000001"}' \
    | sort | uniq -c > codes.txt
  date -u +%FT%T.%3NZ > end.txt
  node -e "
  import('/home/user/evalwork/lib.mjs').then(async L=>{const A=await L.orgA();const t0=Date.parse(require('fs').readFileSync('end.txt','utf8').trim());const out=[];let first=null;
   while(Date.now()-t0<=10500){const d=await L.dash(A,'$EVENT_ID');out.push({at:d.at,sinceEndMs:Date.parse(d.at)-t0,...d.body});if(!first&&d.body.confirmed===5&&d.body.availableSeats===0)first=out.at(-1);await L.sleep(500)}
   require('fs').writeFileSync('panel-poll.json',JSON.stringify({first,out},null,1));
   const x=await L.apiBuy('$EVENT_ID','0001');require('fs').writeFileSync('extra-purchase.json',JSON.stringify(x));
   const o=L.oracle('$EVENT_ID');require('fs').writeFileSync('oracle.json',JSON.stringify(o,null,1));
   require('fs').writeFileSync('db-status.txt',L.sql(\"select status, count(*) from tickets where event_id='$EVENT_ID' group by status\"));
   const ids=[];for(const f of require('fs').readdirSync('.').filter(f=>/^out-\d+\.json$/.test(f))){try{const j=JSON.parse(require('fs').readFileSync(f,'utf8'));if(j.ticketId)ids.push(j.ticketId)}catch{}}
   const db=L.sql(\"select id from tickets where event_id='$EVENT_ID' order by id\").split('\n').map(s=>s.trim()).filter(s=>/^[0-9a-f-]{36}$/.test(s));
   require('fs').writeFileSync('correspondence.json',JSON.stringify({ids202:ids.sort(),db,equal:JSON.stringify(ids.sort())===JSON.stringify(db)},null,1));
   const errs={};for(const f of require('fs').readdirSync('.').filter(f=>/^out-\d+\.json$/.test(f))){const s=require('fs').readFileSync(f,'utf8');errs[s.includes('sold_out')?'sold_out':s.includes('ticketId')?'accepted':s]=(errs[s.includes('sold_out')?'sold_out':s.includes('ticketId')?'accepted':s]||0)+1}
   require('fs').writeFileSync('bodies-summary.json',JSON.stringify(errs));
  })"
  echo "== $R $EVENT_ID"; cat codes.txt; cat bodies-summary.json; echo; node -e "const p=require('./panel-poll.json');console.log('first',JSON.stringify(p.first),'last',JSON.stringify(p.out.at(-1)))"
  cd /home/user/evalwork
done
