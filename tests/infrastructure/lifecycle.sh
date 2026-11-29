#!/usr/bin/env bash
# Valida o ciclo de vida completo de UM ambiente: up → status → smoke → down → up → down,
# com reexecução de up (ambiente ativo), de down (ambiente encerrado) e da seed, e
# persistência de dados entre subidas.
#
# Uso:  CATRACA_ENV=inf-lifecycle CATRACA_HTTP_PORT=18080 ./tests/infrastructure/lifecycle.sh [--reset]
#   --reset  ao final, apaga o volume deste ambiente de validação (reset.sh --yes)
#
# Marcador de persistência: um COMMENT ON DATABASE com um token aleatório (não cria tabela
# nem dado de negócio); é removido antes do encerramento final.

set -uo pipefail
here="$(cd "$(dirname "$0")" && pwd -P)"
root="$(cd "$here/../.." && pwd -P)"
# shellcheck source=../../scripts/lib/common.sh
source "$root/scripts/lib/common.sh"

reset_at_end=no
case "${1:-}" in -h|--help) print_usage_and_exit 0 ;; --reset) reset_at_end=yes ;; '') ;; *) die "Argumento desconhecido: $1" ;; esac

require_docker
load_dotenv
resolve_environment
apply_defaults

pass=0; fail=0
step() { # step <id> <descrição> <comando...>
  local id="$1" desc="$2"; shift 2
  printf '\n%s== %s %s%s\n' "$C_BOLD" "$id" "$desc" "$C_RESET"
  if "$@"; then printf '%sPASS%s %s\n' "$C_GREEN" "$C_RESET" "$id"; pass=$((pass+1)); return 0
  else printf '%sFAIL%s %s\n' "$C_RED" "$C_RESET" "$id"; fail=$((fail+1)); return 1; fi
}

count_containers() { project_container_ids | wc -l | tr -d ' '; }
count_networks()   { docker network ls -q --filter "label=com.docker.compose.project=$CATRACA_PROJECT" | wc -l | tr -d ' '; }
count_volumes()    { docker volume ls -q --filter "label=com.docker.compose.project=$CATRACA_PROJECT" | wc -l | tr -d ' '; }
marker()           { db_query "select coalesce(shobj_description(oid, 'pg_database'), '') from pg_database where datname = current_database()"; }
table_counts()     { db_query "select string_agg(table_name || '=' || (xpath('/row/c/text()', query_to_xml('select count(*) as c from public.' || quote_ident(table_name), false, true, '')))[1]::text, ',' order by table_name) from information_schema.tables where table_schema = 'public'"; }

token="lifecycle-$(date +%s)-$$"
port=""

s_up1()      { "$root/scripts/up.sh"; }
s_status()   { "$root/scripts/status.sh"; }
s_smoke()    { "$here/smoke.sh"; }
s_marker()   { db_query "comment on database \"$POSTGRES_DB\" is '$token'" && [ "$(marker)" = "$token" ] && echo "marcador gravado: $token"; }
s_up_again() {
  local before after
  before="$(project_container_ids | sort | tr '\n' ' ')"
  "$root/scripts/up.sh" || return 1
  after="$(project_container_ids | sort | tr '\n' ' ')"
  echo "containers antes: $before"; echo "containers depois: $after"
  [ "$before" = "$after" ] && [ "$(count_containers)" = 3 ]
}
s_down1() {
  port="$(published_web_port)"
  "$root/scripts/down.sh" || return 1
  local c n v
  c="$(count_containers)"; n="$(count_networks)"; v="$(count_volumes)"
  echo "após down: containers=$c redes=$n volumes=$v porta=$port"
  [ "$c" = 0 ] && [ "$n" = 0 ] && [ "$v" = 1 ] && ! tcp_port_open "$CATRACA_PROBE_HOST" "$port"
}
s_down_again() { "$root/scripts/down.sh" && [ "$(count_containers)" = 0 ]; }
s_up2() {
  "$root/scripts/up.sh" || return 1
  local m c n v
  m="$(marker)"; c="$(count_containers)"; n="$(count_networks)"; v="$(count_volumes)"
  echo "após 2ª subida: marcador='$m' containers=$c redes=$n volumes=$v"
  [ "$m" = "$token" ] && [ "$c" = 3 ] && [ "$n" = 2 ] && [ "$v" = 1 ]
}
s_migrations_stable() { local m; m="$(migration_state)" || return 1; echo "$m"; }
s_seed_twice() {
  local a b c
  a="$(table_counts)"; "$root/scripts/seed.sh" >/dev/null || return 1
  b="$(table_counts)"; "$root/scripts/seed.sh" >/dev/null || return 1
  c="$(table_counts)"
  echo "contagens: antes=[$a] após 1ª=[$b] após 2ª=[$c]"
  [ "$a" = "$b" ] && [ "$b" = "$c" ]
}
s_final_down() {
  db_query "comment on database \"$POSTGRES_DB\" is null" >/dev/null
  "$root/scripts/down.sh" && [ "$(count_containers)" = 0 ] && [ "$(count_networks)" = 0 ]
}
s_reset() { "$root/scripts/reset.sh" --yes && [ "$(count_volumes)" = 0 ]; }

printf '%sCiclo de vida — ambiente %s (%s), porta %s%s\n' "$C_BOLD" "$CATRACA_ENV" "$CATRACA_PROJECT" "$CATRACA_HTTP_PORT" "$C_RESET"
step LC-01 "primeira subida (up.sh)" s_up1 || { printf '\nAbortado: a primeira subida falhou.\n'; exit 1; }
step LC-02 "status.sh com o ambiente ativo" s_status
step LC-03 "smoke tests" s_smoke
step LC-04 "gravar marcador de persistência no banco" s_marker
step LC-05 "up.sh com o ambiente já ativo (sem duplicar/recriar)" s_up_again
step LC-06 "primeiro encerramento (down.sh)" s_down1
step LC-07 "down.sh com o ambiente já encerrado" s_down_again
step LC-08 "segunda subida reaproveita o volume" s_up2
step LC-09 "status.sh após a segunda subida" s_status
step LC-10 "migrações previsíveis na segunda subida" s_migrations_stable
step LC-11 "seed executada 2× sem alterar dados" s_seed_twice
step LC-12 "encerramento final" s_final_down
if [ "$reset_at_end" = yes ]; then step LC-13 "reset.sh --yes remove o volume deste ambiente" s_reset; fi

printf '\nResultado do ciclo de vida: %s PASS, %s FAIL\n' "$pass" "$fail"
exit "$fail"
