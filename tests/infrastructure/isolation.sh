#!/usr/bin/env bash
# Valida o isolamento entre DOIS ambientes simultâneos, de preferência em diretórios
# (clones ou worktrees) diferentes.
#
# Uso:  ./tests/infrastructure/isolation.sh <dirA> <envA> <portaA> <dirB> <envB> <portaB> [--reset]
#   ex.: ./tests/infrastructure/isolation.sh ../wt-f04 iso-f04 18101 ../wt-f05 iso-f05 18102 --reset
#   --reset  ao final, apaga os volumes SOMENTE destes dois ambientes de validação
#
# Procedimento: sobe A, sobe B, compara containers/redes/volumes/dados, derruba A, confirma que
# B continua pronto, derruba B e confirma que não sobrou nada ativo dos dois.

set -uo pipefail
here="$(cd "$(dirname "$0")" && pwd -P)"
# shellcheck source=../../scripts/lib/common.sh
source "$here/../../scripts/lib/common.sh"

[ "$#" -ge 6 ] || print_usage_and_exit 2
dir_a="$(cd "$1" && pwd -P)"; env_a="$2"; port_a="$3"
dir_b="$(cd "$4" && pwd -P)"; env_b="$5"; port_b="$6"
reset_at_end="${7:-}"
[ "$env_a" != "$env_b" ] || die "Use identificadores diferentes."
[ "$port_a" != "$port_b" ] || die "Use portas diferentes."
require_docker
: "${CATRACA_PROBE_HOST:=127.0.0.1}"

proj_a="catraca-$env_a"; proj_b="catraca-$env_b"
pass=0; fail=0
step() {
  local id="$1" desc="$2"; shift 2
  printf '\n%s== %s %s%s\n' "$C_BOLD" "$id" "$desc" "$C_RESET"
  if "$@"; then printf '%sPASS%s %s\n' "$C_GREEN" "$C_RESET" "$id"; pass=$((pass+1)); return 0
  else printf '%sFAIL%s %s\n' "$C_RED" "$C_RESET" "$id"; fail=$((fail+1)); return 1; fi
}

run_in() { # run_in <dir> <env> <porta> <script> [args]
  local d="$1" e="$2" p="$3" s="$4"; shift 4
  CATRACA_ENV="$e" CATRACA_HTTP_PORT="$p" "$d/scripts/$s" "$@"
}
containers() { docker ps -a --filter "label=com.docker.compose.project=$1" --format '{{.Names}}' | sort | tr '\n' ' '; }
networks()   { docker network ls --filter "label=com.docker.compose.project=$1" --format '{{.Name}}' | sort | tr '\n' ' '; }
volumes()    { docker volume ls -q --filter "label=com.docker.compose.project=$1" | sort | tr '\n' ' '; }
sql()        { local d="$1" e="$2" p="$3"; shift 3; CATRACA_ENV="$e" CATRACA_HTTP_PORT="$p" "$d/scripts/db-sql.sh" "$@"; }
marker()     { sql "$1" "$2" "$3" "select coalesce(shobj_description(oid, 'pg_database'), '<vazio>') as marcador from pg_database where datname = current_database()" | sed -n 3p | tr -d ' '; }
web_code()   { http_status "http://${CATRACA_PROBE_HOST}:$1/actuator/health/readiness"; }

s_up_a()    { run_in "$dir_a" "$env_a" "$port_a" up.sh; }
s_ready_a() { local c; c="$(web_code "$port_a")"; echo "A readiness -> $c"; [ "$c" = 200 ]; }
s_up_b()    { run_in "$dir_b" "$env_b" "$port_b" up.sh; }
s_ready_b() { local a b; a="$(web_code "$port_a")"; b="$(web_code "$port_b")"; echo "A -> $a, B -> $b"; [ "$a" = 200 ] && [ "$b" = 200 ]; }
s_containers() {
  local a b; a="$(containers "$proj_a")"; b="$(containers "$proj_b")"
  echo "A: $a"; echo "B: $b"
  [ "$(echo $a | wc -w)" = 3 ] && [ "$(echo $b | wc -w)" = 3 ] && ! printf '%s\n' $a | grep -qxF -f <(printf '%s\n' $b)
}
s_networks() {
  local a b ida idb; a="$(networks "$proj_a")"; b="$(networks "$proj_b")"
  echo "A: $a"; echo "B: $b"
  ida="$(docker inspect -f '{{range $k, $v := .NetworkSettings.Networks}}{{$k}} {{end}}' "$(docker ps -q --filter "label=com.docker.compose.project=$proj_a" --filter label=com.docker.compose.service=api)")"
  echo "redes do api de A: $ida"
  [ "$(echo $a | wc -w)" = 2 ] && [ "$(echo $b | wc -w)" = 2 ] && case "$ida" in *"$proj_b"*) false ;; *) true ;; esac
}
s_volumes() {
  local a b; a="$(volumes "$proj_a")"; b="$(volumes "$proj_b")"
  echo "A: $a"; echo "B: $b"
  [ -n "$a" ] && [ -n "$b" ] && [ "$a" != "$b" ]
}
s_data() {
  sql "$dir_a" "$env_a" "$port_a" "comment on database catraca is 'marker-A-$$'" >/dev/null || return 1
  sql "$dir_b" "$env_b" "$port_b" "comment on database catraca is 'marker-B-$$'" >/dev/null || return 1
  local ma mb; ma="$(marker "$dir_a" "$env_a" "$port_a")"; mb="$(marker "$dir_b" "$env_b" "$port_b")"
  echo "marcador no banco A: $ma"; echo "marcador no banco B: $mb"
  [ "$ma" = "marker-A-$$" ] && [ "$mb" = "marker-B-$$" ]
}
s_down_a() {
  run_in "$dir_a" "$env_a" "$port_a" down.sh || return 1
  local c; c="$(containers "$proj_a")"; echo "containers de A após down: ${c:-nenhum}"
  [ -z "$c" ] && ! tcp_port_open "$CATRACA_PROBE_HOST" "$port_a"
}
s_b_alive() {
  local c; c="$(web_code "$port_b")"; echo "B readiness -> $c"
  run_in "$dir_b" "$env_b" "$port_b" status.sh >/dev/null && [ "$c" = 200 ] && [ "$(marker "$dir_b" "$env_b" "$port_b")" = "marker-B-$$" ]
}
s_down_b() {
  sql "$dir_b" "$env_b" "$port_b" "comment on database catraca is null" >/dev/null
  run_in "$dir_b" "$env_b" "$port_b" down.sh
}
s_nothing_left() {
  local a b na nb; a="$(containers "$proj_a")"; b="$(containers "$proj_b")"; na="$(networks "$proj_a")"; nb="$(networks "$proj_b")"
  echo "containers A='${a}' B='${b}' redes A='${na}' B='${nb}'"
  [ -z "$a$b$na$nb" ] && ! tcp_port_open "$CATRACA_PROBE_HOST" "$port_a" && ! tcp_port_open "$CATRACA_PROBE_HOST" "$port_b"
}
s_reset() {
  run_in "$dir_a" "$env_a" "$port_a" reset.sh --yes && run_in "$dir_b" "$env_b" "$port_b" reset.sh --yes \
    && [ -z "$(volumes "$proj_a")$(volumes "$proj_b")" ]
}

printf '%sIsolamento — A=%s (%s, porta %s) × B=%s (%s, porta %s)%s\n' "$C_BOLD" "$env_a" "$dir_a" "$port_a" "$env_b" "$dir_b" "$port_b" "$C_RESET"
step ISO-01 "subir ambiente A" s_up_a || exit 1
step ISO-02 "A disponível" s_ready_a
step ISO-03 "subir ambiente B (A ativo)" s_up_b || exit 1
step ISO-04 "A e B disponíveis ao mesmo tempo" s_ready_b
step ISO-05 "containers distintos" s_containers
step ISO-06 "redes distintas" s_networks
step ISO-07 "volumes distintos" s_volumes
step ISO-08 "dados separados (marcador por banco)" s_data
step ISO-09 "encerrar A" s_down_a
step ISO-10 "B continua disponível e com seus dados" s_b_alive
step ISO-11 "encerrar B" s_down_b
step ISO-12 "nenhum recurso ativo dos dois ambientes" s_nothing_left
if [ "$reset_at_end" = "--reset" ]; then step ISO-13 "remover volumes dos ambientes de validação" s_reset; fi

printf '\nResultado do isolamento: %s PASS, %s FAIL\n' "$pass" "$fail"
exit "$fail"
