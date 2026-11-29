#!/usr/bin/env bash
# Mostra os logs do ambiente (todos os serviços ou os indicados).
#
# Uso:  ./scripts/logs.sh [-f] [db|api|web ...]      (ou: npm run logs -- -f api)
#   -f / --follow   acompanha em tempo real (Ctrl+C para sair)
#   CATRACA_LOG_TAIL=<n>  linhas por serviço (padrão: 200; "all" para tudo)
#
# Os logs não contêm senhas: o banco e o api não registram credenciais.

set -euo pipefail
# shellcheck source=lib/common.sh
source "$(dirname "$0")/lib/common.sh"

follow=()
services=()
for arg in "$@"; do
  case "$arg" in
    -h|--help) print_usage_and_exit 0 ;;
    -f|--follow) follow=(--follow) ;;
    db|api|web) services+=("$arg") ;;
    *) log_error "Argumento inválido: $arg (serviços: db, api, web)"; print_usage_and_exit 2 ;;
  esac
done

require_docker
load_dotenv
resolve_environment
apply_defaults

[ -n "$(project_container_ids)" ] || die "Nenhum container do ambiente '$CATRACA_ENV' (projeto $CATRACA_PROJECT)."

compose logs --no-color --timestamps --tail "${CATRACA_LOG_TAIL:-200}" ${follow[@]+"${follow[@]}"} ${services[@]+"${services[@]}"}
