#!/usr/bin/env bash
# Teste oficial de concorrência pela API de parceiros (PROC-CONC-OFFICIAL; CT-F04-019; XAC-M-005).
#
# Uso:  ./scripts/eval/official-concurrency.sh [opções]      (ou: npm run eval:concurrency -- [opções])
#   --base <url>        URL do ambiente (padrão: http://localhost:$CATRACA_HTTP_PORT, ou 8080)
#   --env <id>          com --base: lê banco e log, SOMENTE LEITURA, do ambiente local catraca-<id>
#                       (o CATRACA_ENV com que ele foi subido, de qualquer pasta). CT-F04-022
#   --key <chave>       X-Api-Key (padrão: $KEY, ou a chave do Parceiro Demo da seed)
#   --org-email <email> organizador que cria os eventos (padrão: Organizador A da seed)
#   --password <senha>  senha do organizador (padrão: $CATRACA_SEED_PASSWORD, ou a da seed)
#   --out <pasta>       pasta das evidências (padrão: artifacts/eval-concurrency/<data>-<id>)
#   --rounds <n>        rodadas, cada uma num evento novo de lotação 5 (padrão e mínimo oficial: 2)
#   -h, --help          esta ajuda
#
# Por rodada: cria e publica um evento NOVO (lotação 5, R$ 100,00) pela rota do organizador, dispara
# o comando oficial do brief (30 compras simultâneas por xargs -P 30) na forma 3b, que só troca
# "-o /dev/null" por "-o out-{}.json" para guardar os corpos, e confere: exatamente 5 x 202 e
# 25 x 409; os 25 corpos 409 = {"error":"sold_out"}; os 202 com status "pending"; 5 ingressos no
# banco, um para cada 202; 25 "purchase.rejected ... reason=sold_out" no log do api; uma compra
# extra = 409 sold_out; em até 10 s, os 5 "confirmed" e availableSeats = 0 (polling a cada 500 ms).
#
# Requer o ambiente no ar (./scripts/up.sh), no modo padrão para tempos oficiais. Banco e logs são
# lidos do ambiente desta pasta (scripts/db-sql.sh e scripts/logs.sh). Com --base apontando para
# outro ambiente, use --env <id> para lê-los desse ambiente (scripts/eval/lib/target-env.sh, só
# consultas); sem --env, essas duas verificações ficam como NOT_RUN e o resultado final não é PASS.
#
# Evidências: <out>/conc-R<n>-codes.txt, <out>/R<n>/out-<i>.json (30 por rodada), SQL, log e
# leituras com horário. Nenhum número de cartão completo é gravado.
#
# Saída: 0 = todas as rodadas PASS · 1 = alguma verificação falhou · 2 = uso · 3 = impedimento.

set -uo pipefail
# shellcheck source=../lib/common.sh
source "$(dirname "$0")/../lib/common.sh"
# shellcheck source=lib/target-env.sh
source "$(dirname "$0")/lib/target-env.sh"

load_dotenv
apply_defaults

BASE="http://localhost:${CATRACA_HTTP_PORT}"
API_KEY="${KEY:-catraca-local-partner-key-2026}"
ORG_EMAIL="organizador.a@catraca.test"
ORG_PASSWORD="${CATRACA_SEED_PASSWORD:-catraca-local-123}"
ROUNDS=2
RUN_ID="$(date -u +%Y%m%dT%H%M%SZ)-$RANDOM"
OUT=""
LOCAL_ENV=yes
TARGET_ID=""

while [ $# -gt 0 ]; do
  case "$1" in
    -h|--help) print_usage_and_exit 0 ;;
    --base) BASE="${2:?}"; LOCAL_ENV=no; shift 2 ;;
    --env) TARGET_ID="${2:?}"; shift 2 ;;
    --key) API_KEY="${2:?}"; shift 2 ;;
    --org-email) ORG_EMAIL="${2:?}"; shift 2 ;;
    --password) ORG_PASSWORD="${2:?}"; shift 2 ;;
    --out) OUT="${2:?}"; shift 2 ;;
    --rounds) ROUNDS="${2:?}"; shift 2 ;;
    *) log_error "Argumento inválido: $1"; print_usage_and_exit 2 ;;
  esac
done
case "$ROUNDS" in ''|*[!0-9]*) log_error "--rounds precisa ser inteiro"; exit 2 ;; esac
[ "$ROUNDS" -ge 2 ] || log_warn "Menos de 2 rodadas: o contrato exige duas (CT-F04-019); resultado não oficial."
# --env: valida o ambiente alvo antes de qualquer requisição (2 = id inválido, 3 = ambiente ausente).
ENV_MODE=local
if [ -n "$TARGET_ID" ]; then
  target_env_check "$TARGET_ID"; rc=$?
  [ "$rc" -eq 0 ] || exit "$rc"
  ENV_MODE=target
elif [ "$LOCAL_ENV" = no ]; then
  ENV_MODE=none
fi
[ -n "$OUT" ] || OUT="$CATRACA_ROOT/artifacts/eval-concurrency/$RUN_ID"
mkdir -p "$OUT" || exit 3

for tool in curl xargs seq sort uniq node; do
  command -v "$tool" >/dev/null 2>&1 || { log_error "Ferramenta ausente: $tool"; exit 3; }
done

# Cartão de teste oficial do brief (aprovação rápida). Montado aqui e nunca impresso por inteiro.
CARD="400000000000""0001"
CARD_MASKED="************0001"
REPORT="$OUT/summary.txt"
JAR="$OUT/org.jar"
now() { date -u +%Y-%m-%dT%H:%M:%S.%3NZ; }
say() { printf '%s\n' "$*" | tee -a "$REPORT"; }
json() { node -e "let s='';process.stdin.on('data',d=>s+=d).on('end',()=>{try{const v=JSON.parse(s);console.log(($1)(v))}catch(e){console.log('')}})"; }

say "Catraca — teste oficial de concorrência (PROC-CONC-OFFICIAL / CT-F04-019)"
say "Início: $(now) · base: $BASE · rodadas: $ROUNDS · evidências: $OUT"
say "Banco e log: $(case "$ENV_MODE" in local) echo "ambiente desta pasta" ;; target) echo "ambiente $TARGET_PROJECT (--env, somente leitura)" ;; *) echo "NOT_RUN (use --env <id>)" ;; esac)"
say "Commit: $(git -C "$CATRACA_ROOT" rev-parse HEAD 2>/dev/null || echo desconhecido)"

health="$(curl -s -m 5 "$BASE/api/health" || true)"
case "$health" in *'"UP"'*) ;; *) log_error "Ambiente indisponível em $BASE (/api/health: ${health:-sem resposta}). Suba com ./scripts/up.sh"; exit 3 ;; esac

# ---------------------------------------------------------------- sessão do organizador (PROC-SESSION)
curl -s -c "$JAR" -b "$JAR" "$BASE/api/auth/me" -o /dev/null
xsrf() { awk '$6=="XSRF-TOKEN"{print $7}' "$JAR"; }
login_code="$(curl -s -o /dev/null -w '%{http_code}' -c "$JAR" -b "$JAR" -H "X-XSRF-TOKEN: $(xsrf)" \
  -H 'Content-Type: application/json' -d "{\"email\":\"$ORG_EMAIL\",\"password\":\"$ORG_PASSWORD\"}" \
  "$BASE/api/auth/login")"
[ "$login_code" = 200 ] || { log_error "Login do organizador falhou (HTTP $login_code)"; exit 3; }

new_event() {  # PROC-EVENT: cria e publica; imprime o id
  local starts id
  starts="$(node -e 'console.log(new Date(Date.now()+30*864e5).toISOString())')"
  id="$(curl -s -c "$JAR" -b "$JAR" -X POST -H "X-XSRF-TOKEN: $(xsrf)" -H 'Content-Type: application/json' \
    -d "{\"name\":\"$1\",\"startsAt\":\"$starts\",\"venue\":\"Local de teste\",\"capacity\":5,\"priceCents\":10000}" \
    "$BASE/api/organizer/events" | json 'v=>v.id||""')"
  [ -n "$id" ] || return 1
  curl -s -o /dev/null -c "$JAR" -b "$JAR" -X POST -H "X-XSRF-TOKEN: $(xsrf)" \
    "$BASE/api/organizer/events/$id/publish"
  printf '%s' "$id"
}

overall=0
for R in $(seq 1 "$ROUNDS"); do
  say ""
  say "===== Rodada R=$R ====="
  EVENT_ID="$(new_event "CONC-R$R-EVAL-$RUN_ID")" || { log_error "Não foi possível criar o evento da rodada $R"; exit 3; }
  DIR="$OUT/R$R"; mkdir -p "$DIR"
  CODES="$OUT/conc-R$R-codes.txt"
  say "EVENT_ID=$EVENT_ID · lotação 5 · início $(now)"
  say "Comando oficial ([P04] 7.32), cartão mascarado na evidência:"
  say "  seq 30 | xargs -P 30 -I{} curl -s -o /dev/null -w \"%{http_code}\\n\" -X POST \"$BASE/api/partner/events/$EVENT_ID/purchases\" -H \"X-Api-Key: \$KEY\" -H \"Content-Type: application/json\" -d '{\"buyerEmail\":\"carga{}@example.com\",\"cardNumber\":\"$CARD_MASKED\"}' | sort | uniq -c"
  say "Forma executada (3b): a mesma, com -o \"$DIR/out-{}.json\" no lugar de -o /dev/null."

  started="$(now)"
  seq 30 | xargs -P 30 -I{} curl -s -o "$DIR/out-{}.json" \
    -w "%{http_code}\n" \
    -X POST "$BASE/api/partner/events/$EVENT_ID/purchases" \
    -H "X-Api-Key: $API_KEY" \
    -H "Content-Type: application/json" \
    -d "{\"buyerEmail\":\"carga{}@example.com\",\"cardNumber\":\"$CARD\"}" \
    | sort | uniq -c | tee "$CODES" | tee -a "$REPORT"
  dispatched_epoch=$(date +%s)
  say "Disparo: $started → $(now)"

  fails=0
  check() {  # check <descrição> <ok:0|1>
    if [ "$2" = 0 ]; then say "  PASS $1"; else say "  FAIL $1"; fails=$((fails+1)); fi
  }
  n202="$(awk '$2=="202"{print $1}' "$CODES")"; n409="$(awk '$2=="409"{print $1}' "$CODES")"
  others="$(awk '$2!="202" && $2!="409"' "$CODES")"
  if [ "${n202:-0}" = 5 ] && [ "${n409:-0}" = 25 ] && [ -z "$others" ]; then ok=0; else ok=1; fi
  check "códigos HTTP: 5 x 202 e 25 x 409, nada além" "$ok"

  # Corpos: classifica cada out-*.json (os -w não dizem qual arquivo é qual código).
  node -e '
    const fs=require("fs"),path=require("path");const dir=process.argv[1];
    let accepted=[],soldOut=0,bad=[];
    for(const f of fs.readdirSync(dir).filter(f=>/^out-\d+\.json$/.test(f))){
      const raw=fs.readFileSync(path.join(dir,f),"utf8");
      if(raw==="{\"error\":\"sold_out\"}"){soldOut++;continue;}
      try{const v=JSON.parse(raw);const k=Object.keys(v).sort().join(",");
        if(k==="code,status,ticketId"&&v.status==="pending"){accepted.push(v.ticketId);continue;}}catch(e){}
      bad.push(f);
    }
    fs.writeFileSync(path.join(dir,"ticket-ids.txt"),accepted.join("\n")+(accepted.length?"\n":""));
    console.log(`${accepted.length} ${soldOut} ${bad.length} ${bad.join(" ")}`);' "$DIR" > "$DIR/bodies.txt"
  read -r b202 b409 bbad _ < "$DIR/bodies.txt"
  if [ "$b202" = 5 ] && [ "$b409" = 25 ] && [ "$bbad" = 0 ]; then ok=0; else ok=1; fi
  check "corpos: 5 x {ticketId, code, status=pending} e 25 x {\"error\":\"sold_out\"} (outros: $bbad)" "$ok"

  if [ "$ENV_MODE" != none ]; then
    if [ "$ENV_MODE" = target ]; then target_api_logs > "$DIR/api.log"
    else CATRACA_LOG_TAIL=all bash "$CATRACA_ROOT/scripts/logs.sh" api > "$DIR/api.log" 2>/dev/null; fi
    nlog="$(grep -F "purchase.rejected eventId=$EVENT_ID" "$DIR/api.log" | grep -c 'reason=sold_out')"
    if [ "$nlog" = 25 ]; then ok=0; else ok=1; fi
    check "log do api: $nlog x purchase.rejected reason=sold_out para o evento (esperado 25)" "$ok"
  else
    say "  NOT_RUN log do api (ambiente fora desta pasta; use --env <id>)"; fails=$((fails+1))
  fi

  extra="$(curl -s -w ' %{http_code}' -X POST "$BASE/api/partner/events/$EVENT_ID/purchases" \
    -H "X-Api-Key: $API_KEY" -H 'Content-Type: application/json' \
    -d "{\"buyerEmail\":\"extra@example.com\",\"cardNumber\":\"$CARD\"}")"
  printf '%s\n' "$extra" > "$DIR/extra-purchase.txt"
  if [ "$extra" = '{"error":"sold_out"} 409' ]; then ok=0; else ok=1; fi
  check "compra extra: 409 {\"error\":\"sold_out\"}" "$ok"

  if [ "$ENV_MODE" != none ]; then
    db_sql() { if [ "$ENV_MODE" = target ]; then target_db_sql "$1"; else bash "$CATRACA_ROOT/scripts/db-sql.sh" "$1"; fi; }
    db_sql "select status, count(*) from tickets where event_id='$EVENT_ID' group by status order by status" \
      > "$DIR/sql-status.txt" 2>&1
    tee -a "$REPORT" < "$DIR/sql-status.txt" >/dev/null
    db_sql "copy (select id from tickets where event_id='$EVENT_ID' order by id) to stdout" \
      2>/dev/null | tr -d '\r' | sort > "$DIR/db-ticket-ids.txt"
    sort "$DIR/ticket-ids.txt" | diff -q - "$DIR/db-ticket-ids.txt" >/dev/null && [ "$(wc -l < "$DIR/db-ticket-ids.txt")" -eq 5 ]
    ok=$?
    check "banco: 5 ingressos, exatamente os ticketId dos 202" "$ok"
  else
    say "  NOT_RUN banco (ambiente fora desta pasta; use --env <id>)"; fails=$((fails+1))
  fi

  # Pós-processamento: polling a cada 500 ms; prazo de 10 s contado a partir do fim do disparo
  # (as verificações de log e banco acima já consomem parte dele).
  deadline=$(( dispatched_epoch + 10 )); done_ok=1; : > "$DIR/polling.txt"
  while :; do
    seats="$(curl -s -H "X-Api-Key: $API_KEY" "$BASE/api/partner/events" | json "v=>{const e=v.find(x=>x.id==='$EVENT_ID');return e?e.availableSeats:'ausente'}")"
    confirmed=0
    while read -r t; do
      [ -n "$t" ] || continue
      s="$(curl -s -H "X-Api-Key: $API_KEY" "$BASE/api/partner/tickets/$t" | json 'v=>v.status')"
      [ "$s" = confirmed ] && confirmed=$((confirmed+1))
    done < "$DIR/ticket-ids.txt"
    printf '%s availableSeats=%s confirmed=%s\n' "$(now)" "$seats" "$confirmed" >> "$DIR/polling.txt"
    if [ "$seats" = 0 ] && [ "$confirmed" = 5 ]; then done_ok=0; break; fi
    [ "$(date +%s)" -lt "$deadline" ] || break
    sleep 0.5
  done
  tail -n 1 "$DIR/polling.txt" | tee -a "$REPORT" >/dev/null
  check "em até 10 s: 5 confirmed e availableSeats = 0 ($(tail -n 1 "$DIR/polling.txt"))" "$done_ok"

  if [ "$fails" -eq 0 ]; then say "Rodada R=$R: PASS"; else say "Rodada R=$R: FAIL ($fails verificação(ões))"; overall=1; fi
done

say ""
rm -f "$JAR"
if [ "$overall" -eq 0 ]; then say "RESULTADO: PASS ($ROUNDS rodadas) · fim $(now)"; else say "RESULTADO: FAIL · fim $(now)"; fi
exit "$overall"
