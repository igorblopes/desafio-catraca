#!/usr/bin/env bash
# Sobe o ambiente local do Catraca com um único comando (build + start + espera + verificação).
#
# Uso:  ./scripts/up.sh            (ou: npm run up)
#
# Variáveis úteis (todas opcionais; ver .env.example):
#   CATRACA_ENV=<id>          identificador do ambiente (padrão: nome da pasta)
#   CATRACA_HTTP_PORT=<porta> porta publicada no host (padrão: 8080)
#   CATRACA_WAIT_TIMEOUT=<s>  tempo máximo de espera pela saúde dos serviços (padrão: 300)
#   CATRACA_BUILD_NO_CACHE=1  reconstrói as imagens sem cache de camadas
#
# Código de saída: 0 somente quando db, api e web estão saudáveis e as verificações passaram.
# Executar de novo com o ambiente ativo não duplica nada (reaproveita containers e volume).

set -euo pipefail
# shellcheck source=lib/common.sh
source "$(dirname "$0")/lib/common.sh"

case "${1:-}" in -h|--help) print_usage_and_exit 0 ;; '') ;; *) log_error "Argumento desconhecido: $1"; print_usage_and_exit 2 ;; esac

require_docker
load_dotenv
resolve_environment
apply_defaults
validate_config
assert_environment_owner

log_info "Ambiente: $CATRACA_ENV (projeto Compose: $CATRACA_PROJECT) — Docker Compose $DOCKER_COMPOSE_VERSION"

# 1) Configuração efetiva do Compose.
if ! compose config --quiet; then
  die "docker compose config falhou: verifique docker-compose.yml e as variáveis acima."
fi

# 2) Porta ocupada por outro processo? (ignora se já é a porta deste mesmo ambiente)
current_port="$(published_web_port || true)"
if [ "$CATRACA_HTTP_PUBLISH" = yes ] && [ "$current_port" != "$CATRACA_HTTP_PORT" ] && tcp_port_open "$CATRACA_PROBE_HOST" "$CATRACA_HTTP_PORT"; then
  die "A porta $CATRACA_HTTP_PORT já está em uso por outro processo. Nada foi encerrado.
       Escolha outra porta: CATRACA_HTTP_PORT=<livre> $0   (ou defina-a no .env)"
fi

started_at=$(date +%s)

# 3) Build das imagens a partir dos arquivos versionados (sem limite de tempo: o primeiro
#    build baixa dependências). Falha aqui = falha de build, com a saída do BuildKit acima.
build_flags=()
if [ "${CATRACA_BUILD_NO_CACHE:-0}" = "1" ]; then
  build_flags=(--no-cache)
  log_info "CATRACA_BUILD_NO_CACHE=1: build sem reaproveitar camadas em cache."
fi
log_info "Construindo imagens (api, web)..."
if ! compose build ${build_flags[@]+"${build_flags[@]}"}; then
  die "Falha no build das imagens (saída acima). Nenhum serviço foi iniciado/alterado por esta execução."
fi

# 4) Subida + espera pelos health checks (db → api → web), limitada por CATRACA_WAIT_TIMEOUT.
#    O "docker compose up" também espera as dependências (depends_on: service_healthy); o
#    limite abaixo cobre todo esse tempo.
log_info "Iniciando serviços e aguardando saúde (limite: ${CATRACA_WAIT_TIMEOUT}s)..."
compose_args
set +e
docker compose "${COMPOSE_ARGS[@]}" up --no-build --detach --remove-orphans --wait --wait-timeout "$CATRACA_WAIT_TIMEOUT" &
up_pid=$!
# Interrupção (Ctrl+C/SIGTERM): para o cliente do Compose também; recursos parciais são
# removidos depois com ./scripts/down.sh.
trap 'kill "$up_pid" 2>/dev/null; log_error "Subida interrompida. Remova o que foi criado com ./scripts/down.sh"; exit 130' INT TERM
deadline=$(( $(date +%s) + CATRACA_WAIT_TIMEOUT ))
timed_out=no
while kill -0 "$up_pid" 2>/dev/null; do
  if [ "$(date +%s)" -ge "$deadline" ]; then
    timed_out=yes
    kill "$up_pid" 2>/dev/null
    break
  fi
  sleep 2
done
wait "$up_pid"
up_rc=$?
trap - INT TERM
set -e
if [ "$timed_out" = yes ]; then up_rc=124; fi

diagnose_failure() {
  if [ "$timed_out" = yes ]; then
    log_error "Tempo esgotado: os serviços não ficaram saudáveis em ${CATRACA_WAIT_TIMEOUT}s (CATRACA_WAIT_TIMEOUT)."
  else
    log_error "O ambiente NÃO ficou pronto (docker compose up saiu com código $up_rc)."
  fi
  printf '\n%s--- Estado dos serviços ---%s\n' "$C_BOLD" "$C_RESET" >&2
  compose ps -a >&2 || true
  local svc health
  for svc in db api web; do
    health="$(service_health "$svc")"
    case "$health" in
      healthy) ;;
      *)
        printf '\n%s--- %s: %s (últimas 40 linhas de log) ---%s\n' "$C_BOLD" "$svc" "$health" "$C_RESET" >&2
        compose logs --no-color --tail 40 "$svc" >&2 2>/dev/null || true
        ;;
    esac
  done
  printf '\n' >&2
  log_error "Serviços não saudáveis acima. Investigue com ./scripts/logs.sh <serviço>; encerre com ./scripts/down.sh."
  exit 1
}

[ "$up_rc" -eq 0 ] || diagnose_failure

# 5) Verificações independentes do Compose (estado real, não só "processo iniciado").
failures=0
base="$(web_base_url)"

if db_ready="$(compose exec -T db pg_isready -h 127.0.0.1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" 2>&1)"; then
  db_state="READY ($(printf '%s' "$db_ready" | sed 's/.*- //'))"
else
  db_state="NOT READY ($db_ready)"; failures=$((failures+1))
fi

if mig="$(migration_state)"; then :; else failures=$((failures+1)); fi
if seed="$(seed_state)"; then :; else failures=$((failures+1)); fi

readiness_code="$(http_status "$base/actuator/health/readiness")"
if [ "$readiness_code" = "200" ]; then api_state="READY (readiness 200 via proxy)"; else api_state="NOT READY (readiness HTTP $readiness_code)"; failures=$((failures+1)); fi

tmp_body="$(mktemp)"
web_code="$(http_status "$base/" "$tmp_body")"
if [ "$web_code" = "200" ] && grep -q 'id="root"' "$tmp_body"; then web_state="READY (HTTP 200, SPA servida)"; else web_state="NOT READY (HTTP $web_code)"; failures=$((failures+1)); fi
rm -f "$tmp_body"

elapsed=$(( $(date +%s) - started_at ))

printf '\n%sCatraca — ambiente local%s\n\n' "$C_BOLD" "$C_RESET"
printf 'Environment:  %s (projeto %s)\n' "$CATRACA_ENV" "$CATRACA_PROJECT"
[ "$CATRACA_HTTP_PUBLISH" = yes ] || printf 'Portas:       nenhuma publicada (endereços abaixo valem dentro do container web)\n'
printf 'Frontend:     %s/  — %s\n' "$base" "$web_state"
printf 'Backend/API:  %s/api  — %s\n' "$base" "$api_state"
printf 'Health:       %s/actuator/health/readiness\n' "$base"
printf 'Database:     %s (rede interna, %s)\n' "$db_state" "$( [ -n "${CATRACA_DB_PORT:-}" ] && printf 'publicado em 127.0.0.1:%s' "$CATRACA_DB_PORT" || printf 'porta não publicada')"
printf 'Migrations:   %s\n' "$mig"
printf 'Seed:         %s\n' "$seed"
printf 'Gateway:      %s (tempos oficiais; perfis: %s)\n' "$CATRACA_PAYMENTS_GATEWAY_MODE" "$SPRING_PROFILES_ACTIVE"
printf 'Tempo:        %ss\n\n' "$elapsed"

if [ "$failures" -gt 0 ]; then
  printf 'Environment status: %sNOT READY%s (%s verificação(ões) falharam)\n' "$C_RED" "$C_RESET" "$failures"
  exit 1
fi
printf 'Environment status: %sREADY%s\n' "$C_GREEN" "$C_RESET"
