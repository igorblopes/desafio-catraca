BASE=http://127.0.0.1:8103
WT=/d/Projetos/Fullcycle/catraca-eval-f02
EV=/d/Projetos/Fullcycle/eval-f02-evidence
PW="$SEED_PASSWORD"   # README, seção Credenciais
sql(){ (cd $WT && ./scripts/db-sql.sh "$1"); }
login(){ curl -s -c "$1" -b "$1" "$BASE/api/auth/me" -o /dev/null
  XSRF=$(awk '$6=="XSRF-TOKEN"{print $7}' "$1")
  curl -s -w "\nHTTP %{http_code}\n" -c "$1" -b "$1" -H "X-XSRF-TOKEN: $XSRF" -H "Content-Type: application/json" \
       -d "{\"email\":\"$2\",\"password\":\"$3\"}" "$BASE/api/auth/login"; }
call(){ XSRF=$(awk '$6=="XSRF-TOKEN"{print $7}' "$1" 2>/dev/null)
  curl -s -w "\nHTTP %{http_code}\n" -c "$1" -b "$1" -X "$2" -H "X-XSRF-TOKEN: $XSRF" \
       -H "Content-Type: application/json" ${4:+-d "$4"} "$BASE$3"; }
fut(){ node -e "console.log(new Date(Date.now()+${1:-30}*864e5).toISOString())"; }
past(){ node -e "console.log(new Date(Date.now()-${1:-86400000}).toISOString())"; }
jid(){ node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>console.log(JSON.parse(s.split("\nHTTP")[0]).id))'; }
