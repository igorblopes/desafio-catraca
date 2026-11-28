#!/usr/bin/env bash
# Sobe o ambiente local do Catraca com um único comando (build + start + espera + verificação).
#
# Uso:  ./scripts/up.sh            (ou: npm run up)
#
# Variáveis úteis (todas opcionais; ver .env.example):
#   CATRACA_ENV=<id>          identificador do ambiente (padrão: nome da pasta)
#   CATRACA_HTTP_PORT=<porta> porta publicada no host (padrão: 8080)
#   CATRACA_WAIT_TIMEOUT=<s>  tempo máximo de espera pela saúde dos serviços (padrão: 300)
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
if [ "$current_port" != "$CATRACA_HTTP_PORT" ] && tcp_port_open "$CATRACA_PROBE_HOST" "$CATRACA_HTTP_PORT"; then
  die "A porta $CATRACA_HTTP_PORT já está em uso por outro processo. Nada foi encerrado.
       Escolha outra porta: CATRACA_HTTP_PORT=<livre> $0   (ou defina-a no .env)"
fi

# 3) Build + subida + espera pelos health checks (db → api → web).
log_info "Construindo imagens e iniciando serviços (timeout de saúde: ${CATRACA_WAIT_TIMEOUT}s)..."
started_at=$(date +%s)
set +e
compose up --build --detach --remove-orphans --wait --wait-timeout "$CATRACA_WAIT_TIMEOUT"
up_rc=$?
set -e

diagnose_failure() {
  log_error "O ambiente NÃO ficou pronto (docker compose up saiu com código $up_rc)."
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

# 4) Verificações independentes do Compose (estado real, não só "processo iniciado").
failures=0
port="$(published_web_port)"
base="http://${CATRACA_PROBE_HOST}:${port}"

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
