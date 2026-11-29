# Biblioteca do avaliador EVAL-F04-001 (PROC-SESSION, PROC-EVENT, atalho P do contrato).
# Requer: BASE, KEY, SEED_PASSWORD, WT (worktree), J (pasta de cookies). Cartões: montados aqui.
: "${BASE:?}" "${KEY:?}" "${WT:?}" "${J:?}"
API=$BASE
C0001="4000********0001"; C0002="4000********0002"; C0003="4000********0003"; C0004="4000********0004"
mask() { sed -E "s/\b(4000)[0-9]{8}([0-9]{4})\b/\1********\2/g; s/$SEED_PASSWORD/<SEED_PASSWORD>/g"; }
P() { curl -s -w "\nHTTP %{http_code}\n" -H "X-Api-Key: $KEY" -H "Content-Type: application/json" "$@"; }
login() {
  curl -s -c "$1" -b "$1" "$BASE/api/auth/me" -o /dev/null
  XSRF=$(awk '$6=="XSRF-TOKEN"{print $7}' "$1")
  curl -s -c "$1" -b "$1" -H "X-XSRF-TOKEN: $XSRF" -H "Content-Type: application/json" \
       -d "{\"email\":\"$2\",\"password\":\"$3\"}" "$BASE/api/auth/login"
}
call() {
  XSRF=$(awk '$6=="XSRF-TOKEN"{print $7}' "$1")
  curl -s -w "\nHTTP %{http_code}\n" -c "$1" -b "$1" -X "$2" -H "X-XSRF-TOKEN: $XSRF" \
       -H "Content-Type: application/json" ${4:+-d "$4"} "$BASE$3"
}
body() { sed '$d'; }   # remove a linha "HTTP nnn"
jget() { node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{const o=JSON.parse(s.split("\nHTTP")[0]);console.log(process.argv[1].split(".").reduce((a,k)=>a?.[k],o))})' "$1"; }
new_draft() { # <jar> <nome> <cap> <preco>
  STARTS=$(node -e 'console.log(new Date(Date.now()+30*864e5).toISOString())')
  call "$1" POST /api/organizer/events \
     "{\"name\":\"$2\",\"startsAt\":\"$STARTS\",\"venue\":\"Local de teste\",\"capacity\":$3,\"priceCents\":$4}" | jget id
}
new_event() { local id; id=$(new_draft "$@"); call "$1" POST "/api/organizer/events/$id/publish" > /dev/null; echo "$id"; }
sql() { (cd "$WT" && ./scripts/db-sql.sh "$1"); }
pbuy() { # <ev> <email> <card> -> resposta completa
  P -X POST "$API/api/partner/events/$1/purchases" -d "{\"buyerEmail\":\"$2\",\"cardNumber\":\"$3\"}"; }
sbuy() { # <jar> <ev> <card> (vitrine)
  call "$1" POST "/api/me/events/$2/purchases" "{\"cardNumber\":\"$3\"}"; }
ts() { date -u +%FT%T.%3NZ; }
