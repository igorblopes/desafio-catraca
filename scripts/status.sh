#!/usr/bin/env bash
# Mostra o estado do ambiente: containers, saúde, portas, migrações, seed e disponibilidade HTTP.
#
# Uso:  ./scripts/status.sh        (ou: npm run status)
#
# Código de saída: 0 = ambiente pronto; 1 = parado, incompleto ou não saudável.

set -euo pipefail
# shellcheck source=lib/common.sh
source "$(dirname "$0")/lib/common.sh"

case "${1:-}" in -h|--help) print_usage_and_exit 0 ;; '') ;; *) log_error "Argumento desconhecido: $1"; print_usage_and_exit 2 ;; esac

require_docker
load_dotenv
resolve_environment
apply_defaults

printf '%sCatraca — status do ambiente%s\n\n' "$C_BOLD" "$C_RESET"
printf 'Environment: %s (projeto %s)\nDiretório:   %s\n\n' "$CATRACA_ENV" "$CATRACA_PROJECT" "$CATRACA_ROOT"

if [ -z "$(project_container_ids)" ]; then
  printf 'Nenhum container deste ambiente. Suba com ./scripts/up.sh\n\n'
  printf 'Environment status: %sSTOPPED%s\n' "$C_YELLOW" "$C_RESET"
  exit 1
fi

compose ps -a --format 'table {{.Service}}\t{{.State}}\t{{.Status}}\t{{.Ports}}'
printf '\n'

failures=0
for svc in db api web; do
  h="$(service_health "$svc")"
  printf 'Health %-4s %s\n' "$svc:" "$h"
  [ "$h" = "healthy" ] || failures=$((failures+1))
done

port="$(published_web_port || true)"
if [ -n "$port" ]; then
  base="http://${CATRACA_PROBE_HOST}:${port}"
  code="$(http_status "$base/")";                        printf 'HTTP  web   %s/ -> %s\n' "$base" "$code"; [ "$code" = "200" ] || failures=$((failures+1))
  code="$(http_status "$base/actuator/health/liveness")";  printf 'HTTP  api   %s/actuator/health/liveness -> %s\n' "$base" "$code"; [ "$code" = "200" ] || failures=$((failures+1))
  code="$(http_status "$base/actuator/health/readiness")"; printf 'HTTP  api   %s/actuator/health/readiness -> %s\n' "$base" "$code"; [ "$code" = "200" ] || failures=$((failures+1))
else
  printf 'HTTP  web   porta não publicada\n'; failures=$((failures+1))
fi

if [ "$(service_health db)" = "healthy" ]; then
  mig="$(migration_state || true)"; printf 'Migrations: %s\n' "$mig"
fi
seed="$(seed_state || true)"; printf 'Seed:       %s\n' "$seed"
vols="$(docker volume ls -q --filter "label=com.docker.compose.project=$CATRACA_PROJECT" | tr '\n' ' ')"
printf 'Volumes:    %s\n\n' "${vols:-nenhum}"

if [ "$failures" -gt 0 ]; then
  printf 'Environment status: %sNOT READY%s (%s problema(s))\n' "$C_RED" "$C_RESET" "$failures"
  exit 1
fi
printf 'Environment status: %sREADY%s\n' "$C_GREEN" "$C_RESET"
