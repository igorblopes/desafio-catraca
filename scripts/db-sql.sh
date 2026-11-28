#!/usr/bin/env bash
# Executa SQL no banco do ambiente via psql DENTRO do container (a porta não é publicada).
#
# Uso:  ./scripts/db-sql.sh "select now()"        (ou: npm run db:sql -- "select now()")
#       echo "select 1" | ./scripts/db-sql.sh -
#
# Destinado a diagnóstico e verificação de migrations. Não use para alterar dados de negócio.

set -euo pipefail
# shellcheck source=lib/common.sh
source "$(dirname "$0")/lib/common.sh"

case "${1:-}" in -h|--help|'') print_usage_and_exit 0 ;; esac

require_docker
load_dotenv
resolve_environment
apply_defaults

[ "$(service_health db)" = "healthy" ] || die "O banco do ambiente '$CATRACA_ENV' não está saudável. Suba antes com ./scripts/up.sh"

if [ "$1" = "-" ]; then
  compose exec -T db psql -v ON_ERROR_STOP=1 -X -U "$POSTGRES_USER" -d "$POSTGRES_DB"
else
  compose exec -T db psql -v ON_ERROR_STOP=1 -X -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "$1"
fi
