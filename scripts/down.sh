#!/usr/bin/env bash
# Encerra tudo o que ./scripts/up.sh iniciou para ESTE ambiente (containers e redes).
#
# Uso:  ./scripts/down.sh          (ou: npm run down)
#
# - Afeta somente o projeto Compose catraca-<CATRACA_ENV>; outros ambientes e projetos não são tocados.
# - Preserva o volume do banco (dados persistentes). Para apagar dados: ./scripts/reset.sh --yes
# - Pode ser executado de novo com o ambiente já encerrado (sai com 0).

set -euo pipefail
# shellcheck source=lib/common.sh
source "$(dirname "$0")/lib/common.sh"

case "${1:-}" in -h|--help) print_usage_and_exit 0 ;; '') ;; *) log_error "Argumento desconhecido: $1 (para apagar dados use ./scripts/reset.sh --yes)"; print_usage_and_exit 2 ;; esac

require_docker
load_dotenv
resolve_environment
apply_defaults
assert_environment_owner

port="$(published_web_port || true)"

if [ -z "$(project_container_ids)" ]; then
  log_info "Ambiente '$CATRACA_ENV' já está encerrado (nenhum container do projeto $CATRACA_PROJECT)."
else
  log_info "Encerrando ambiente '$CATRACA_ENV' (projeto $CATRACA_PROJECT)..."
fi
# Sempre executa o down: remove também redes órfãs de uma subida interrompida.
compose down --remove-orphans --timeout 30

# Verificação: nada do projeto pode continuar existindo (exceto o volume, preservado de propósito).
remaining="$(project_container_ids)"
[ -z "$remaining" ] || die "Containers do projeto ainda existem: $remaining"
networks="$(docker network ls -q --filter "label=com.docker.compose.project=$CATRACA_PROJECT")"
[ -z "$networks" ] || die "Redes do projeto ainda existem: $networks"
if [ -n "$port" ] && tcp_port_open "$CATRACA_PROBE_HOST" "$port"; then
  die "A porta $port ainda responde após o encerramento."
fi

volumes="$(docker volume ls -q --filter "label=com.docker.compose.project=$CATRACA_PROJECT" | tr '\n' ' ')"
log_ok "Ambiente '$CATRACA_ENV' encerrado: 0 containers, 0 redes${port:+, porta $port livre}."
if [ -n "$volumes" ]; then
  log_info "Dados preservados no(s) volume(s): $volumes(apagar: ./scripts/reset.sh --yes)"
fi
