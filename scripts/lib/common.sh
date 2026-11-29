# shellcheck shell=bash
# Funções compartilhadas pelos scripts operacionais do Catraca (Passo 06).
# Uso: source "$(dirname "$0")/lib/common.sh"   (não execute diretamente)
#
# Compatível com Bash 3.2 (macOS padrão), Bash 4/5 (Linux, WSL) e Git Bash.
# Dependências do host: bash, docker (com Compose v2) e, para os testes HTTP, curl OU node.
#
# Precedência da configuração: variável exportada no shell > .env da raiz > padrão.
# É a mesma precedência do Docker Compose, que também lê o .env da raiz.

# ---------------------------------------------------------------- saída
# SC2034: as cores são usadas pelos scripts que fazem "source" desta biblioteca.
# shellcheck disable=SC2034
if [ -t 1 ] && [ -z "${NO_COLOR:-}" ]; then
  C_RED=$'\033[31m'; C_GREEN=$'\033[32m'; C_YELLOW=$'\033[33m'; C_BOLD=$'\033[1m'; C_RESET=$'\033[0m'
else
  C_RED=''; C_GREEN=''; C_YELLOW=''; C_BOLD=''; C_RESET=''
fi

log_info()  { printf '[catraca] %s\n' "$*"; }
log_ok()    { printf '[catraca] %sOK%s %s\n' "$C_GREEN" "$C_RESET" "$*"; }
log_warn()  { printf '[catraca] %sAVISO%s %s\n' "$C_YELLOW" "$C_RESET" "$*" >&2; }
log_error() { printf '[catraca] %sERRO%s %s\n' "$C_RED" "$C_RESET" "$*" >&2; }
die()       { log_error "$*"; exit 1; }

# ---------------------------------------------------------------- raiz do repositório
# Resolve a raiz a partir da localização deste arquivo (funciona com espaços no caminho
# e de qualquer diretório de trabalho).
CATRACA_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd -P)"
export CATRACA_ROOT

# ---------------------------------------------------------------- .env opcional
# Carrega KEY=VALUE do .env da raiz sem sobrescrever variáveis já exportadas.
# Linhas vazias e comentários são ignorados; aspas simples/duplas externas são removidas.
load_dotenv() {
  local file="$CATRACA_ROOT/.env" line key value
  [ -f "$file" ] || return 0
  while IFS= read -r line || [ -n "$line" ]; do
    line="${line%$'\r'}"
    case "$line" in ''|'#'*) continue ;; esac
    key="${line%%=*}"
    value="${line#*=}"
    key="$(printf '%s' "$key" | tr -d '[:space:]')"
    case "$key" in export\ *) key="${key#export }" ;; esac
    if ! printf '%s' "$key" | grep -Eq '^[A-Za-z_][A-Za-z0-9_]*$'; then
      log_warn ".env: linha ignorada (nome de variável inválido): $key"
      continue
    fi
    case "$value" in
      \"*\") value="${value#\"}"; value="${value%\"}" ;;
      \'*\') value="${value#\'}"; value="${value%\'}" ;;
    esac
    if eval "[ -z \"\${$key+x}\" ]"; then
      export "$key=$value"
    fi
  done < "$file"
}

# ---------------------------------------------------------------- identificação do ambiente
# CATRACA_ENV: identificador estável do ambiente. Padrão = nome da pasta do clone/worktree,
# normalizado. Projeto Compose = catraca-<CATRACA_ENV>. Os mesmos valores valem para
# up, down, status, logs, seed, reset e db-sql.
sanitize_env_id() {
  printf '%s' "$1" | tr '[:upper:]' '[:lower:]' | sed -e 's/[^a-z0-9_-]/-/g' -e 's/^[^a-z0-9]*//' | cut -c1-40
}

resolve_environment() {
  if [ -n "${CATRACA_ENV:-}" ]; then
    if ! printf '%s' "$CATRACA_ENV" | grep -Eq '^[a-z0-9][a-z0-9_-]{0,39}$'; then
      die "CATRACA_ENV inválido: '$CATRACA_ENV'. Use 1 a 40 caracteres [a-z0-9_-], começando por letra ou número (ex.: CATRACA_ENV=f04)."
    fi
  else
    CATRACA_ENV="$(sanitize_env_id "$(basename "$CATRACA_ROOT")")"
    [ -n "$CATRACA_ENV" ] || CATRACA_ENV="default"
  fi
  export CATRACA_ENV
  CATRACA_PROJECT="catraca-${CATRACA_ENV}"
  export CATRACA_PROJECT
  # Rótulo gravado nos containers para detectar dois diretórios usando o mesmo CATRACA_ENV.
  # É um checksum do caminho (não o caminho), para não sofrer conversão de caminhos no Git Bash.
  CATRACA_ROOT_ID="root-$(printf '%s' "$CATRACA_ROOT" | cksum | awk '{print $1}')"
  export CATRACA_ROOT_ID
}

# ---------------------------------------------------------------- docker
require_docker() {
  command -v docker >/dev/null 2>&1 || die "Docker não encontrado no PATH. Instale o Docker (com Compose v2)."
  docker info >/dev/null 2>&1 || die "O daemon do Docker não está acessível. Inicie o Docker e tente de novo."
  local v
  v="$(docker compose version --short 2>/dev/null)" || die "Docker Compose v2 não encontrado ('docker compose'). Atualize o Docker."
  case "$v" in
    v1.*|1.*) die "Docker Compose $v é antigo; é necessário o Compose v2 ou superior." ;;
  esac
  # Lida pelos scripts que fazem "source" desta biblioteca (up.sh, gates.sh).
  # shellcheck disable=SC2034
  DOCKER_COMPOSE_VERSION="$v"
}

# Argumentos comuns do docker compose: sempre o mesmo projeto, diretório e arquivos.
compose_args() {
  COMPOSE_ARGS=(--project-name "$CATRACA_PROJECT" --project-directory "$CATRACA_ROOT" -f "$CATRACA_ROOT/docker-compose.yml")
  if [ -n "${CATRACA_DB_PORT:-}" ]; then
    COMPOSE_ARGS+=(-f "$CATRACA_ROOT/docker-compose.db-port.yml")
  fi
  if [ "${CATRACA_HTTP_PUBLISH:-yes}" = no ]; then
    COMPOSE_ARGS+=(-f "$CATRACA_ROOT/docker-compose.no-ports.yml")
  fi
}

compose() {
  compose_args
  docker compose "${COMPOSE_ARGS[@]}" "$@"
}

# IDs de todos os containers (inclusive parados) do projeto atual.
project_container_ids() {
  docker ps -aq --filter "label=com.docker.compose.project=$CATRACA_PROJECT"
}

# Impede que um diretório opere o ambiente criado por outro diretório com o mesmo CATRACA_ENV.
assert_environment_owner() {
  local owners other
  owners="$(docker ps -a --filter "label=com.docker.compose.project=$CATRACA_PROJECT" \
            --format '{{.Label "br.com.catraca.root"}}' | sort -u)"
  [ -n "$owners" ] || return 0
  other="$(printf '%s\n' "$owners" | grep -vxF "$CATRACA_ROOT_ID" || true)"
  if [ -n "$other" ]; then
    local dir
    dir="$(docker ps -a --filter "label=com.docker.compose.project=$CATRACA_PROJECT"            --format '{{.Label "com.docker.compose.project.working_dir"}}' | sort -u | head -n1)"
    die "O ambiente '$CATRACA_ENV' (projeto $CATRACA_PROJECT) pertence a outro diretório: ${dir:-desconhecido}
       Este diretório: $CATRACA_ROOT
       Nada foi alterado. Use um identificador próprio, ex.: CATRACA_ENV=<nome> $0"
  fi
}

# ---------------------------------------------------------------- configuração
apply_defaults() {
  : "${CATRACA_HTTP_PORT:=8080}"
  : "${CATRACA_HTTP_BIND:=127.0.0.1}"
  : "${CATRACA_HTTP_PUBLISH:=yes}"
  : "${CATRACA_PROBE_HOST:=127.0.0.1}"
  : "${CATRACA_WAIT_TIMEOUT:=300}"
  : "${POSTGRES_DB:=catraca}"
  : "${POSTGRES_USER:=catraca}"
  : "${POSTGRES_PASSWORD:=catraca-dev-only}"
  : "${SPRING_PROFILES_ACTIVE:=default,seed}"
  : "${CATRACA_PAYMENTS_GATEWAY_MODE:=simulated}"
  : "${CATRACA_LOG_LEVEL:=INFO}"
  export CATRACA_HTTP_PORT CATRACA_HTTP_BIND CATRACA_HTTP_PUBLISH CATRACA_PROBE_HOST CATRACA_WAIT_TIMEOUT \
         POSTGRES_DB POSTGRES_USER POSTGRES_PASSWORD SPRING_PROFILES_ACTIVE \
         CATRACA_PAYMENTS_GATEWAY_MODE CATRACA_LOG_LEVEL
}

is_port_number() {
  printf '%s' "$1" | grep -Eq '^[0-9]{1,5}$' && [ "$1" -ge 1 ] && [ "$1" -le 65535 ]
}

# Valida a configuração e acumula todos os erros antes de sair (mensagens acionáveis).
validate_config() {
  local errors=0
  if ! is_port_number "$CATRACA_HTTP_PORT"; then
    log_error "CATRACA_HTTP_PORT='$CATRACA_HTTP_PORT' não é uma porta válida (1-65535)."; errors=$((errors+1))
  fi
  if [ -n "${CATRACA_DB_PORT:-}" ]; then
    if ! is_port_number "$CATRACA_DB_PORT"; then
      log_error "CATRACA_DB_PORT='$CATRACA_DB_PORT' não é uma porta válida (1-65535)."; errors=$((errors+1))
    elif [ "$CATRACA_DB_PORT" = "$CATRACA_HTTP_PORT" ]; then
      log_error "CATRACA_DB_PORT e CATRACA_HTTP_PORT não podem ser iguais ($CATRACA_DB_PORT)."; errors=$((errors+1))
    fi
  fi
  if ! printf '%s' "$CATRACA_HTTP_BIND" | grep -Eq '^[0-9]{1,3}(\.[0-9]{1,3}){3}$'; then
    log_error "CATRACA_HTTP_BIND='$CATRACA_HTTP_BIND' deve ser um IPv4 (ex.: 127.0.0.1 ou 0.0.0.0)."; errors=$((errors+1))
  fi
  case "$CATRACA_HTTP_PUBLISH" in
    yes|no) ;;
    *) log_error "CATRACA_HTTP_PUBLISH='$CATRACA_HTTP_PUBLISH' deve ser yes ou no."; errors=$((errors+1)) ;;
  esac
  if ! printf '%s' "$CATRACA_WAIT_TIMEOUT" | grep -Eq '^[0-9]+$' || [ "$CATRACA_WAIT_TIMEOUT" -lt 1 ]; then
    log_error "CATRACA_WAIT_TIMEOUT='$CATRACA_WAIT_TIMEOUT' deve ser um inteiro de segundos > 0."; errors=$((errors+1))
  fi
  # POSTGRES_* vazias recebem o padrão em apply_defaults (mesma regra do Compose: ${VAR:-padrão}).
  if ! printf '%s' "$POSTGRES_DB$POSTGRES_USER" | grep -Eq '^[A-Za-z0-9_]+$'; then
    log_error "POSTGRES_DB e POSTGRES_USER aceitam só [A-Za-z0-9_]."; errors=$((errors+1))
  fi
  if [ "$CATRACA_PAYMENTS_GATEWAY_MODE" != "simulated" ]; then
    log_error "CATRACA_PAYMENTS_GATEWAY_MODE='$CATRACA_PAYMENTS_GATEWAY_MODE' não suportado: o único modo é 'simulated' (sem credenciais reais)."; errors=$((errors+1))
  fi
  case ",$SPRING_PROFILES_ACTIVE," in
    *,test,*) log_warn "SPRING_PROFILES_ACTIVE inclui 'test': atrasos REDUZIDOS do gateway simulado. Não use no ambiente de avaliação." ;;
  esac
  if [ -n "${CATRACA_GATEWAY_FAST_RANGE:-}${CATRACA_GATEWAY_SLOW_RANGE:-}" ]; then
    log_warn "CATRACA_GATEWAY_FAST_RANGE/SLOW_RANGE são ignoradas pela subida padrão (tempos oficiais 2s..4s / 30s..40s). Atrasos reduzidos só pelo perfil 'test' dos gates."
  fi
  [ "$errors" -eq 0 ] || die "Configuração inválida ($errors erro(s)). Veja .env.example e docs/development/local-environment.md §9."
}

# ---------------------------------------------------------------- rede / HTTP
# Retorna 0 se algo aceita conexão TCP em host:porta.
tcp_port_open() {
  (exec 3<>"/dev/tcp/$1/$2") >/dev/null 2>&1
}

# Base das URLs de verificação. Sem porta publicada, é o endereço do próprio Nginx, acessado de
# dentro do container web.
web_base_url() {
  if [ "${CATRACA_HTTP_PUBLISH:-yes}" = no ]; then
    printf 'http://127.0.0.1:8080'
  else
    local port; port="$(published_web_port || true)"
    printf 'http://%s:%s' "$CATRACA_PROBE_HOST" "${port:-0}"
  fi
}

# Imprime o status HTTP (ou 000) de uma URL; corpo salvo em $2 se informado.
http_status() {
  local url="$1" out="${2:-/dev/null}"
  local code
  if [ "${CATRACA_HTTP_PUBLISH:-yes}" = no ]; then
    local response
    response="$(compose exec -T web curl -s --max-time 10 -w '\n%{http_code}' "$url" 2>/dev/null || true)"
    code="${response##*$'\n'}"
    [ "$out" = /dev/null ] || printf '%s' "${response%$'\n'*}" > "$out"
    code="$(printf '%s' "$code" | tr -d '\r')"
    printf '%s' "${code:-000}"
  elif command -v curl >/dev/null 2>&1; then
    code="$(curl -s -o "$out" -w '%{http_code}' --max-time 10 "$url" 2>/dev/null || true)"
    printf '%s' "${code:-000}"
  elif command -v node >/dev/null 2>&1; then
    node -e '
      const [url, out] = process.argv.slice(1);
      fetch(url, { signal: AbortSignal.timeout(10000) })
        .then(async r => { require("fs").writeFileSync(out, await r.text()); process.stdout.write(String(r.status)); })
        .catch(() => process.stdout.write("000"));' "$url" "$out"
  else
    die "É necessário curl ou Node.js para as verificações HTTP."
  fi
}

# Porta publicada do web para este projeto (vazio se não estiver rodando).
published_web_port() {
  # "docker compose port" imprime ":0" quando o serviço não publica a porta.
  compose port web 8080 2>/dev/null | head -n1 | sed 's/.*://' | grep -v '^0$' || true
}

# Estado de saúde de um serviço: healthy | unhealthy | starting | running | exited | missing
service_health() {
  local id
  id="$(compose ps -aq "$1" 2>/dev/null | head -n1)"
  [ -n "$id" ] || { printf 'missing'; return; }
  docker inspect -f '{{if ne .State.Status "running"}}{{.State.Status}}{{else if .State.Health}}{{.State.Health.Status}}{{else}}running{{end}}' "$id" 2>/dev/null || printf 'missing'
}

# psql dentro do container do banco (sem expor porta, sem senha no host).
db_query() {
  compose exec -T db psql -v ON_ERROR_STOP=1 -X -q -t -A -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "$1"
}

# Estado das migrações a partir do banco (fonte de verdade: flyway_schema_history).
migration_state() {
  local exists applied failed
  exists="$(db_query "select to_regclass('public.flyway_schema_history') is not null" 2>/dev/null)" || { printf 'UNKNOWN (banco inacessível)'; return 1; }
  if [ "$exists" != "t" ]; then
    printf 'UNKNOWN (flyway_schema_history ausente)'; return 1
  fi
  applied="$(db_query "select count(*) from flyway_schema_history where success and type <> 'SCHEMA'")"
  failed="$(db_query "select count(*) from flyway_schema_history where not success")"
  if [ "$failed" != "0" ]; then
    printf 'FAILED (%s migration(s) com falha)' "$failed"; return 1
  fi
  if [ "$applied" = "0" ]; then
    printf 'OK — Flyway executado; 0 migrations (esquema de negócio pendente: TASK-FND-003)'
  else
    printf 'OK — %s migration(s) aplicada(s)' "$applied"
  fi
}

# Extrai o resultado de uma linha "catraca.seed ..." (log JSON ou texto).
seed_message() {
  sed -e 's/.*catraca\.seed //' -e 's/","logger_name".*//' -e 's/\\"/"/g'
}

# Último resultado da seed registrado nos logs do api.
seed_state() {
  local line
  line="$(compose logs --no-color api 2>/dev/null | grep 'catraca.seed status=' | tail -n1)"
  case "$line" in
    *status=NO_CONTRIBUTORS*) printf 'NO_CONTRIBUTORS — mecanismo executado; sem dados de negócio (contas da seed: F01)' ;;
    *status=OK*)              printf 'OK — %s' "$(printf '%s' "$line" | seed_message)" ;;
    *status=FAILED*)          printf 'FAILED'; return 1 ;;
    *)                        printf 'UNKNOWN (sem registro nos logs; perfil seed ativo?)'; return 1 ;;
  esac
}

print_usage_and_exit() {
  sed -n '2,/^$/p' "$0" | sed 's/^# \{0,1\}//'
  exit "${1:-0}"
}
