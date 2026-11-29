# EVAL-F03-001 — helpers (PROC-SESSION, PROC-EVENT, db-sql). Uso: source lib.sh
export CATRACA_ENV=eval-f03 CATRACA_HTTP_PORT=8104
BASE=http://localhost:8104
REPO=$HOME/eval/repo
EV=/tmp/claude-0/-home-user/23783414-6d4e-5194-9dd8-9b56f8a9004e/scratchpad/ev
J=$EV/jars
PW=${CATRACA_SEED_PASSWORD:?defina a senha da seed (README, Credenciais)}
sql() { (cd $REPO && ./scripts/db-sql.sh "$1"); }
sqlt() { (cd $REPO && ./scripts/db-sql.sh "copy ($1) to stdout"); }   # valor(es) cru(s)
login() { rm -f "$1"; curl -s -c "$1" -b "$1" "$BASE/api/auth/me" -o /dev/null
  XSRF=$(awk '$6=="XSRF-TOKEN"{print $7}' "$1")
  curl -s -c "$1" -b "$1" -H "X-XSRF-TOKEN: $XSRF" -H "Content-Type: application/json" \
       -d "{\"email\":\"$2\",\"password\":\"$3\"}" "$BASE/api/auth/login" -o /dev/null -w "login $2 HTTP %{http_code}\n"; }
register() { rm -f "$1"; curl -s -c "$1" -b "$1" "$BASE/api/auth/me" -o /dev/null
  XSRF=$(awk '$6=="XSRF-TOKEN"{print $7}' "$1")
  curl -s -c "$1" -b "$1" -H "X-XSRF-TOKEN: $XSRF" -H "Content-Type: application/json" \
       -d "{\"name\":\"$3\",\"email\":\"$2\",\"password\":\"$PW\"}" "$BASE/api/auth/register" -o /dev/null -w "register $2 HTTP %{http_code}\n"; }
call() { XSRF=$(awk '$6=="XSRF-TOKEN"{print $7}' "$1")
  curl -s -w "\nHTTP %{http_code}\n" -c "$1" -b "$1" -X "$2" -H "X-XSRF-TOKEN: $XSRF" \
       -H "Content-Type: application/json" ${4:+-d "$4"} "$BASE$3"; }
body() { sed '/^HTTP [0-9]*$/d'; }
jget() { node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{const j=JSON.parse(s.split("\nHTTP")[0]);console.log(process.argv[1].split(".").reduce((o,k)=>o?.[k],j))})' "$1"; }
new_event() { # jar nome cap preco [publish=1]
  STARTS=$(node -e 'const d=new Date();d.setUTCMonth(d.getUTCMonth()+1);console.log(d.toISOString())')
  ID=$(call "$1" POST /api/organizer/events "{\"name\":\"$2\",\"startsAt\":\"$STARTS\",\"venue\":\"Local de teste\",\"capacity\":$3,\"priceCents\":$4}" | jget id)
  [ "${5:-1}" = 1 ] && call "$1" POST "/api/organizer/events/$ID/publish" > /dev/null
  echo "$ID"; }
buy() { call "$1" POST "/api/me/events/$2/purchases" "{\"cardNumber\":\"$3\"}"; }
seats() { curl -s "$BASE/api/public/events/$1" | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>console.log(JSON.parse(s).availableSeats))'; }
now() { date -u +%s.%3N; }
