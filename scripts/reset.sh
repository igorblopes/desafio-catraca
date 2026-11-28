#!/usr/bin/env bash
# Reinicialização limpa de UM ambiente: remove containers, redes E o volume do banco.
#
# Uso:  ./scripts/reset.sh --yes   (ou: npm run down:clean)
#
# Sem --yes, só mostra o que seria apagado e sai com código 2.
# Afeta exclusivamente o projeto catraca-<CATRACA_ENV>. Depois, suba de novo com ./scripts/up.sh.

set -euo pipefail
# shellcheck source=lib/common.sh
source "$(dirname "$0")/lib/common.sh"

confirm=no
case "${1:-}" in
  -h|--help) print_usage_and_exit 0 ;;
  --yes) confirm=yes ;;
  '') ;;
  *) log_error "Argumento desconhecido: $1"; print_usage_and_exit 2 ;;
esac

require_docker
load_dotenv
resolve_environment
apply_defaults
assert_environment_owner

volumes="$(docker volume ls -q --filter "label=com.docker.compose.project=$CATRACA_PROJECT" | tr '\n' ' ')"
containers="$(project_container_ids | wc -l | tr -d ' ')"

if [ "$confirm" != "yes" ]; then
  log_warn "Isto APAGA os dados do ambiente '$CATRACA_ENV' (projeto $CATRACA_PROJECT):"
  log_warn "  containers: $containers; volumes: ${volumes:-nenhum}"
  log_warn "Confirme com: $0 --yes"
  exit 2
fi

log_info "Removendo ambiente '$CATRACA_ENV' (containers, redes e volumes: ${volumes:-nenhum})..."
compose down --remove-orphans --volumes --timeout 30

left="$(docker volume ls -q --filter "label=com.docker.compose.project=$CATRACA_PROJECT")"
[ -z "$left" ] || die "Volumes ainda existem: $left"
[ -z "$(project_container_ids)" ] || die "Containers do projeto ainda existem."
log_ok "Ambiente '$CATRACA_ENV' removido por completo. Suba de novo com ./scripts/up.sh"
