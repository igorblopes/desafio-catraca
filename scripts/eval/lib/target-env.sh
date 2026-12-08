# shellcheck shell=bash
# Leitura SOMENTE LEITURA de banco e log de outro ambiente local do Catraca (CT-F04-022, CHG-012).
#
# Usado por scripts/eval/official-concurrency.sh com --env <id>: o ambiente alvo é o projeto Compose
# "catraca-<id>" (o mesmo identificador do CATRACA_ENV), subido a partir de qualquer pasta. Nada aqui
# sobe, derruba, reinicia ou escreve no ambiente alvo: só `docker ps`, `docker inspect`, `psql` de
# consulta dentro do container db e `docker logs` do api.
#
# Funções:
#   target_env_check <id>   valida o id (saída 2) e acha db/api saudáveis (saída 3); define TARGET_*
#   target_db_sql <sql>     executa uma consulta no banco do alvo
#   target_api_logs         imprime o log completo do api do alvo

TARGET_ENV=""; TARGET_PROJECT=""; TARGET_DB=""; TARGET_API=""

_target_container() {  # _target_container <serviço>
  docker ps -q --filter "label=com.docker.compose.project=$TARGET_PROJECT" \
    --filter "label=com.docker.compose.service=$1" 2>/dev/null | head -n 1
}

target_env_check() {
  local id="${1:-}" health
  if ! printf '%s' "$id" | grep -Eq '^[a-z0-9][a-z0-9_-]{0,39}$'; then
    echo "--env inválido: '$id'. Use o identificador do ambiente (CATRACA_ENV): 1 a 40 caracteres [a-z0-9_-]." >&2
    return 2
  fi
  TARGET_ENV="$id"; TARGET_PROJECT="catraca-$id"
  TARGET_DB="$(_target_container db)"; TARGET_API="$(_target_container api)"
  if [ -z "$TARGET_DB" ] || [ -z "$TARGET_API" ]; then
    echo "Ambiente '$id' (projeto $TARGET_PROJECT) não encontrado: suba-o antes (CATRACA_ENV=$id ./scripts/up.sh)." >&2
    return 3
  fi
  health="$(docker inspect -f '{{if .State.Health}}{{.State.Health.Status}}{{else}}none{{end}}' "$TARGET_DB" 2>/dev/null)"
  if [ "$health" != healthy ]; then
    echo "O banco do ambiente '$id' (projeto $TARGET_PROJECT) não está saudável (${health:-desconhecido})." >&2
    return 3
  fi
  return 0
}

target_db_sql() {
  # A consulta vai como argumento posicional para o sh do container (sem interpolação no host).
  # shellcheck disable=SC2016
  docker exec -i "$TARGET_DB" sh -c 'psql -v ON_ERROR_STOP=1 -X -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "$1"' sh "$1"
}

target_api_logs() {
  docker logs "$TARGET_API" 2>&1
}
