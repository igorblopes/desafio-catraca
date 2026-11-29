#!/usr/bin/env bash
# Smoke tests OPERACIONAIS do ambiente em execução (Passo 06). Não testam regra de negócio
# e não substituem os quality gates do Passo 07.
#
# Uso:  ./tests/infrastructure/smoke.sh     (ou: npm run test:infra)
#       Respeita CATRACA_ENV / CATRACA_HTTP_PORT como os demais scripts.
#
# Pré-condição: ambiente no ar (./scripts/up.sh). Saída: uma linha PASS/FAIL por verificação;
# código de saída = número de falhas (0 = todas passaram).

set -uo pipefail
# shellcheck source=../../scripts/lib/common.sh
source "$(dirname "$0")/../../scripts/lib/common.sh"

case "${1:-}" in -h|--help) print_usage_and_exit 0 ;; esac

require_docker
load_dotenv
resolve_environment
apply_defaults

pass=0; fail=0
check() { # check <id> <descrição> <comando...>
  local id="$1" desc="$2"; shift 2
  local out
  if out="$("$@" 2>&1)"; then
    printf '%sPASS%s %s %s%s\n' "$C_GREEN" "$C_RESET" "$id" "$desc" "${out:+ — $out}"; pass=$((pass+1))
  else
    printf '%sFAIL%s %s %s%s\n' "$C_RED" "$C_RESET" "$id" "$desc" "${out:+ — $out}"; fail=$((fail+1))
  fi
}

port="$(published_web_port || true)"
base="$(web_base_url)"
tmp="$(mktemp)"; trap 'rm -f "$tmp"' EXIT

t_config()     { compose config --quiet; }
t_services()   { local s; s="$(compose ps --status running --format '{{.Service}}' | sort | tr '\n' ' ')"; echo "$s"; [ "$s" = "api db web " ]; }
t_health()     { local s h r=0; for s in db api web; do h="$(service_health "$s")"; printf '%s=%s ' "$s" "$h"; [ "$h" = healthy ] || r=1; done; return $r; }
t_pg_ready()   { compose exec -T db pg_isready -h 127.0.0.1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"; }
t_api_db()     { local n; n="$(db_query "select count(*) from pg_stat_activity where datname = current_database() and application_name = 'PostgreSQL JDBC Driver'")"; echo "conexões JDBC do api no banco: $n"; [ "${n:-0}" -gt 0 ]; }
t_flyway()     { migration_state; }
t_web_root()   { local c; c="$(http_status "$base/" "$tmp")"; echo "GET / -> $c"; [ "$c" = 200 ] && grep -q 'id="root"' "$tmp"; }
t_spa()        { local c; c="$(http_status "$base/qualquer/rota/da/spa" "$tmp")"; echo "-> $c"; [ "$c" = 200 ] && grep -q 'id="root"' "$tmp"; }
t_proxy()      { local c; c="$(http_status "$base/api/__infra_probe" "$tmp")"; echo "GET /api/__infra_probe -> $c (resposta do Spring)"; [ "$c" = 404 ] && grep -q '"path":"/api/__infra_probe"' "$tmp"; }
t_readiness()  { local c; c="$(http_status "$base/actuator/health/readiness" "$tmp")"; echo "-> $c $(cat "$tmp")"; [ "$c" = 200 ] && grep -q '"status":"UP"' "$tmp"; }
t_liveness()   { local c; c="$(http_status "$base/actuator/health/liveness" "$tmp")"; echo "-> $c"; [ "$c" = 200 ]; }
t_api_health() { local c; c="$(http_status "$base/api/health" "$tmp")"; echo "GET /api/health -> $c"; [ "$c" = 200 ] && grep -q '"status":"UP"' "$tmp"; }
t_actuator()   { local c; c="$(http_status "$base/actuator/env")"; echo "GET /actuator/env -> $c"; [ "$c" = 404 ]; }
t_ports()      {
  local api_p db_p
  # "docker compose port" imprime ":0" quando a porta não está publicada.
  api_p="$(compose port api 8080 2>/dev/null | grep -v ':0$' || true)"; db_p="$(compose port db 5432 2>/dev/null | grep -v ':0$' || true)"
  echo "web=${port:-nenhuma} api=${api_p:-não publicada} db=${db_p:-não publicada}"
  if [ "$CATRACA_HTTP_PUBLISH" = no ]; then [ -z "$port$api_p$db_p" ]; return; fi
  [ -n "$port" ] && [ -z "$api_p" ] && { [ -z "$db_p" ] || [ -n "${CATRACA_DB_PORT:-}" ]; }
}
t_nonroot()    { local a w; a="$(compose exec -T api id -u | tr -d '\r')"; w="$(compose exec -T web id -u | tr -d '\r')"; echo "uid api=$a web=$w"; [ "$a" != 0 ] && [ "$w" != 0 ]; }
t_db_isolated(){ local n; n="$(docker inspect -f '{{range $k, $v := .NetworkSettings.Networks}}{{$k}} {{end}}' "$(compose ps -q db)")"; echo "redes do db: $n"; case "$n" in *frontend*) return 1 ;; esac; }
t_seed()       { seed_state; }
t_gateway()    { local m p; m="$(compose exec -T api printenv CATRACA_PAYMENTS_GATEWAY_MODE | tr -d '\r')"; p="$(compose exec -T api printenv SPRING_PROFILES_ACTIVE | tr -d '\r')"; echo "modo=$m perfis=$p"; [ "$m" = simulated ] && case ",$p," in *,test,*) false ;; *) true ;; esac; }
t_no_secret()  { if compose logs --no-color 2>/dev/null | grep -qF "$POSTGRES_PASSWORD"; then echo "senha do banco encontrada nos logs"; return 1; fi; echo "senha do banco ausente dos logs"; }

printf '%sSmoke tests de infraestrutura — ambiente %s (%s)%s\n' "$C_BOLD" "$CATRACA_ENV" "$CATRACA_PROJECT" "$C_RESET"
check SMK-01 "configuração do Compose válida"                  t_config
check SMK-02 "serviços db, api e web em execução"             t_services
check SMK-03 "health checks dos três serviços = healthy"      t_health
check SMK-04 "banco aceita conexões (pg_isready)"             t_pg_ready
check SMK-05 "api conectado ao banco"                          t_api_db
check SMK-06 "Flyway executado sem falhas"                     t_flyway
check SMK-07 "frontend serve a SPA"                            t_web_root
check SMK-08 "fallback de rotas da SPA"                        t_spa
check SMK-09 "proxy same-origin /api -> api"                   t_proxy
check SMK-10 "readiness do backend via proxy = UP"             t_readiness
check SMK-11 "liveness do backend via proxy"                   t_liveness
check SMK-12 "Actuator expõe só health"                        t_actuator
check SMK-13 "só o web publica porta (ou nenhuma, nos gates)"   t_ports
check SMK-14 "containers da aplicação sem root"                t_nonroot
check SMK-15 "banco fora da rede do proxy"                     t_db_isolated
check SMK-16 "seed executada (resultado registrado)"           t_seed
check SMK-17 "gateway simulado com tempos oficiais"            t_gateway
check SMK-18 "senha do banco não aparece nos logs"             t_no_secret
check SMK-19 "rota de saúde /api/health = UP"                  t_api_health

printf '\nResultado: %s PASS, %s FAIL\n' "$pass" "$fail"
exit "$fail"
