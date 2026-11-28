#!/usr/bin/env bash
# Reexecuta a seed de desenvolvimento no ambiente em execução (idempotente).
#
# Uso:  ./scripts/seed.sh          (ou: npm run seed)
#
# Roda a mesma imagem do api num container temporário, sem servidor web, com o perfil "seed":
# Flyway (nada a aplicar) → SeedRunner → fim. O código de saída é o do processo da seed.
#
# Situação no Passo 06: o mecanismo existe, mas nenhuma contribuição está registrada. A saída
# informa NO_CONTRIBUTORS. As contas (Organizador A, Organizador B, Participante) chegam com a F01.

set -euo pipefail
# shellcheck source=lib/common.sh
source "$(dirname "$0")/lib/common.sh"

case "${1:-}" in -h|--help) print_usage_and_exit 0 ;; '') ;; *) log_error "Argumento desconhecido: $1"; print_usage_and_exit 2 ;; esac

require_docker
load_dotenv
resolve_environment
apply_defaults
assert_environment_owner

[ "$(service_health db)" = "healthy" ] || die "O banco do ambiente '$CATRACA_ENV' não está saudável. Suba antes com ./scripts/up.sh"

log_info "Executando a seed no ambiente '$CATRACA_ENV'..."
tmp_out="$(mktemp)"
trap 'rm -f "$tmp_out"' EXIT
set +e
compose run --rm --no-deps -T api \
  --spring.main.web-application-type=none \
  --spring.main.banner-mode=off \
  --spring.profiles.include=seed \
  --logging.level.root=WARN \
  --logging.level.br.com.catraca=WARN \
  --logging.level.br.com.catraca.shared.seed=INFO 2>&1 | tee "$tmp_out"
rc=${PIPESTATUS[0]}
set -e

if [ "$rc" -ne 0 ]; then
  die "A seed falhou (código $rc). Veja a saída acima."
fi
result="$(grep 'catraca.seed status=' "$tmp_out" | tail -n1 | sed 's/.*catraca.seed //')"
[ -n "$result" ] || die "A seed terminou sem registrar resultado (catraca.seed status=...)."
log_ok "Seed concluída: $result"
