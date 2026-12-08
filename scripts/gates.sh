#!/usr/bin/env bash
# Quality gates do Catraca: um único comando que valida a baseline atual (Passo 07).
#
# Uso:  ./scripts/gates.sh                 (ou: npm run gates)       perfil "full" (oficial)
#       ./scripts/gates.sh --profile fast  (ou: npm run gates:fast)  só verificações sem banco/ambiente
#       ./scripts/gates.sh --only=G2,G3    (ou: npm run gates -- --only=G2,G3)  só os grupos pedidos
#
# Grupos do ADR-011 (testing-strategy §9): G1 build (GATE-03, 07, 10) · G2 unitários e arquitetura
# (04, 05) · G3 integração (06) · G4 concorrência e assíncrono (16, 17) · G5 E2E (13) ·
# G6 ambiente: subida, smoke e seed 2x (11) · G7 higiene (14). Com --only, as dependências
# necessárias também são executadas (ex.: G2 compila o backend) e o resultado diz que é parcial.
#
# O perfil "full" é o ÚNICO aceito antes de PR, avaliação independente e merge. O "fast" serve
# para feedback rápido durante o desenvolvimento e sempre termina dizendo que não substitui o
# completo. Nenhuma variável de ambiente desliga um gate.
#
# Requisitos do host: bash, Docker (Compose v2), Git e Node.js LTS. Java, Maven, PostgreSQL e
# navegadores rodam em containers. Não é preciso subir o ambiente antes: os gates criam e
# removem a própria infraestrutura, isolada por execução (não tocam o ambiente do ./scripts/up.sh).
#
# Variáveis opcionais (só ajustam limites de espera; nunca pulam verificações):
#   CATRACA_GATES_DB_WAIT=<s>     espera máxima pelo PostgreSQL de testes (padrão: 120)
#   CATRACA_GATES_STACK_WAIT=<s>  espera máxima pela saúde do ambiente efêmero (padrão: 300)
#
# Evidências: artifacts/quality-gates/<id-da-execução>/ (summary.txt, summary.json, logs/,
# backend/, frontend/, e2e/, concurrency/, infrastructure/). Fora do Git.
#
# Códigos de saída:
#   0    todos os gates obrigatórios do perfil foram executados e aprovados
#   1    pelo menos um gate falhou (ou o cleanup não removeu os recursos da execução)
#   2    uso incorreto (argumento inválido)
#   3    impedimento: um gate não pôde ser executado (Docker indisponível, dependência ausente)
#   130  interrompido (Ctrl+C / SIGTERM); os recursos da execução são removidos mesmo assim
# Governança (GATE-15): docs/development/agent-governance.md §23.
# Documentação: docs/development/quality-gates.md

set -uo pipefail
# Cada comando em segundo plano ganha o próprio grupo de processos, para que timeout e
# interrupção encerrem também os filhos (docker build/run) e não só o subshell.
set -m
# shellcheck source=lib/common.sh
source "$(dirname "$0")/lib/common.sh"

PROFILE=full
ONLY=""
while [ $# -gt 0 ]; do
  case "$1" in
    -h|--help) print_usage_and_exit 0 ;;
    --profile) [ $# -ge 2 ] || { log_error "--profile exige um valor (full|fast)"; exit 2; }; PROFILE="$2"; shift 2 ;;
    --profile=*) PROFILE="${1#--profile=}"; shift ;;
    --only) [ $# -ge 2 ] || { log_error "--only exige uma lista (ex.: G2,G3)"; exit 2; }; ONLY="$2"; shift 2 ;;
    --only=*) ONLY="${1#--only=}"; [ -n "$ONLY" ] || { log_error "--only exige uma lista (ex.: G2,G3)"; exit 2; }; shift ;;
    *) log_error "Argumento desconhecido: $1"; print_usage_and_exit 2 ;;
  esac
done
case "$PROFILE" in full|fast) ;; *) log_error "Perfil inválido: '$PROFILE' (use full ou fast)"; exit 2 ;; esac

group_gates() { # grupo do ADR-011 -> gates
  case "$1" in
    G1) echo "GATE-03 GATE-07 GATE-10" ;;
    G2) echo "GATE-04 GATE-05" ;;
    G3) echo "GATE-06" ;;
    G4) echo "GATE-16 GATE-17" ;;
    G5) echo "GATE-11 GATE-13" ;;
    G6) echo "GATE-11" ;;
    G7) echo "GATE-14" ;;
    *) return 1 ;;
  esac
}
SELECTED=""
if [ -n "$ONLY" ]; then
  [ "$PROFILE" = full ] || { log_error "--only não combina com --profile fast"; exit 2; }
  for g in $(printf '%s' "$ONLY" | tr ',' ' '); do
    ids="$(group_gates "$g")" || { log_error "Grupo desconhecido: '$g' (use G1 a G7)"; exit 2; }
    SELECTED="$SELECTED $ids"
  done
  # Dependências: testes do backend precisam do build; o E2E precisa do ambiente.
  case "$SELECTED" in *GATE-04*|*GATE-06*) SELECTED="$SELECTED GATE-03" ;; esac
  # G4: CONC/ASYNC vêm da suíte de integração (GATE-06 no db-test) e do ambiente efêmero (GATE-11).
  case "$SELECTED" in *GATE-16*) SELECTED="$SELECTED GATE-03 GATE-06" ;; esac
  case "$SELECTED" in *GATE-17*) SELECTED="$SELECTED GATE-11" ;; esac
  [ -n "$(printf '%s' "$SELECTED" | tr -d ' ')" ] || { log_error "Os grupos pedidos ($ONLY) ainda não têm suíte para executar."; exit 2; }
fi

DB_WAIT="${CATRACA_GATES_DB_WAIT:-120}"
STACK_WAIT="${CATRACA_GATES_STACK_WAIT:-300}"
for v in "$DB_WAIT" "$STACK_WAIT"; do
  printf '%s' "$v" | grep -Eq '^[1-9][0-9]{0,3}$' || { log_error "CATRACA_GATES_DB_WAIT/STACK_WAIT devem ser inteiros de 1 a 9999 segundos."; exit 2; }
done

cd "$CATRACA_ROOT" || exit 3

# ---------------------------------------------------------------- identificação da execução
RAND="$(od -An -N3 -tx1 /dev/urandom | tr -d ' \n')"
RUN_ID="$(date -u +%Y%m%dT%H%M%SZ | tr '[:upper:]' '[:lower:]')-${RAND}"
export CATRACA_GATES_RUN_ID="$RUN_ID"
TESTS_PROJECT="catraca-gates-${RAND}-t"     # db-test + backend-tests
STACK_ENV="gates-${RAND}"                    # ambiente completo (scripts/up.sh) → projeto catraca-gates-<rand>
STACK_PROJECT="catraca-${STACK_ENV}"
RUN_LABEL="br.com.catraca.gates.run=${RUN_ID}"
IMG_BACKEND="catraca-gates/backend-tests:${RUN_ID}"
IMG_FRONTEND="catraca-gates/frontend-tests:${RUN_ID}"
IMG_E2E="catraca-gates/e2e:${RUN_ID}"
ART="artifacts/quality-gates/${RUN_ID}"      # relativo à raiz (evita conversão de caminhos no Git Bash)
LOGS="$ART/logs"
mkdir -p "$LOGS" "$ART/backend" "$ART/frontend" "$ART/e2e" "$ART/concurrency" "$ART/infrastructure"
STARTED_AT="$(date -u +%Y-%m-%dT%H:%M:%SZ)"
STACK_STARTED=no
TESTS_STARTED=no
INTERRUPTED=no
CURRENT_PID=""
CLEANED=no
CLEANUP_STATE="NOT_RUN"

# ---------------------------------------------------------------- catálogo dos gates
# id | nome | obrigatório | perfis
GATE_CATALOG="GATE-01|Configuração, scripts e Compose|yes|full fast
GATE-02|Análise estática dos shell scripts (ShellCheck)|yes|full fast
GATE-03|Build do backend (compilação + javac -Xlint -Werror)|yes|full fast
GATE-04|Testes unitários do backend|yes|full fast
GATE-05|Testes de arquitetura (ArchUnit)|yes|full fast
GATE-06|Testes de integração do backend (PostgreSQL db-test)|yes|full
GATE-07|Type checking do frontend (tsc)|yes|full fast
GATE-08|Lint do frontend (oxlint)|yes|full fast
GATE-09|Testes do frontend (Vitest + Testing Library)|yes|full fast
GATE-10|Build do frontend (Vite)|yes|full fast
GATE-11|Ambiente efêmero + smoke tests de infraestrutura|yes|full
GATE-12|Autoteste do utilitário de concorrência HTTP|yes|full
GATE-13|E2E smoke (Playwright)|yes|full
GATE-14|Higiene: segredos versionados e dados sensíveis em logs|yes|full fast
GATE-15|Governança: estado do projeto e imutabilidade dos relatórios|yes|full fast
GATE-16|Concorrência e assíncrono do backend (CONC/ASYNC no db-test)|yes|full
GATE-17|Tempos oficiais do gateway no ambiente efêmero (ASYNC-07)|yes|full"

PLANNED="Regras de negócio R01–R13 (unitários e integração, F01–F07)|API de parceiros: contrato HTTP das 3 rotas (F04)|Compras simultâneas pela API de parceiros CONC-01/02 e canais misturados (F04)|Segurança e isolamento AUTHZ (F01, F02)|Cenários cross-feature XAC (W2–W6)|Jornadas E2E de negócio (F01–F07)|Seed idempotente com dados (F01)|Fluxo oficial do avaliador (homologação, main final)"

G_IDS=(); G_NAMES=(); G_MAND=(); G_PROF=(); G_STATUS=(); G_SECS=(); G_EVID=(); G_DETAIL=(); G_TESTS=()
while IFS='|' read -r id name mand prof; do
  G_IDS+=("$id"); G_NAMES+=("$name"); G_MAND+=("$mand"); G_PROF+=("$prof")
  G_STATUS+=("PENDING"); G_SECS+=("0"); G_EVID+=(""); G_DETAIL+=(""); G_TESTS+=("")
done <<EOF
$GATE_CATALOG
EOF

gate_idx() { local i; for i in "${!G_IDS[@]}"; do [ "${G_IDS[$i]}" = "$1" ] && { echo "$i"; return; }; done; echo -1; }
in_profile() {
  if [ -n "$ONLY" ]; then case " $SELECTED " in *" $1 "*) return 0 ;; *) return 1 ;; esac; fi
  local i; i="$(gate_idx "$1")"; case " ${G_PROF[$i]} " in *" $PROFILE "*) return 0 ;; esac; return 1
}
# Algum dos gates informados foi pedido nesta execução?
wants() { local id; for id in "$@"; do in_profile "$id" && return 0; done; return 1; }
# gate_set <id> <status> <detalhe> [evidência] [segundos] [contagem de testes "t f e s"]
gate_set() {
  local i; i="$(gate_idx "$1")"
  G_STATUS[i]="$2"; G_DETAIL[i]="$3"; G_EVID[i]="${4:-${G_EVID[i]}}"; G_SECS[i]="${5:-${G_SECS[i]}}"; G_TESTS[i]="${6:-${G_TESTS[i]}}"
  local color="$C_RED"; case "$2" in PASS) color="$C_GREEN" ;; NOT_RUN) color="$C_YELLOW" ;; esac
  printf '%s[%s]%s %s %s%s\n' "$color" "$2" "$C_RESET" "$1" "${G_NAMES[i]}" "${3:+ — $3}"
}
gate_status() { local i; i="$(gate_idx "$1")"; printf '%s' "${G_STATUS[i]}"; }
# Marca como BLOCKED os gates ainda pendentes da lista, com o motivo.
block_gates() { local reason="$1" id; shift; for id in "$@"; do [ "$(gate_status "$id")" = PENDING ] && in_profile "$id" && gate_set "$id" BLOCKED "$reason"; done; return 0; }

section() { printf '\n%s== %s ==%s\n' "$C_BOLD" "$*" "$C_RESET"; }
now() { date +%s; }

# run_with_timeout <segundos> <log> <comando...>: executa em segundo plano (grupo próprio),
# grava stdout+stderr no log e encerra o grupo inteiro se o prazo acabar. Retorna 124 em timeout.
run_with_timeout() {
  local secs="$1" log="$2"; shift 2
  "$@" >>"$log" 2>&1 &
  local pid=$!; CURRENT_PID=$pid
  local deadline=$(( $(now) + secs ))
  while kill -0 "$pid" 2>/dev/null; do
    if [ "$(now)" -ge "$deadline" ]; then
      printf '\n[gates] TIMEOUT após %ss: encerrando o processo.\n' "$secs" >>"$log"
      kill -TERM -- "-$pid" 2>/dev/null || kill -TERM "$pid" 2>/dev/null
      sleep 3
      kill -KILL -- "-$pid" 2>/dev/null || kill -KILL "$pid" 2>/dev/null
      wait "$pid" 2>/dev/null
      CURRENT_PID=""
      remove_run_containers
      return 124
    fi
    sleep 1
  done
  wait "$pid"; local rc=$?
  CURRENT_PID=""
  return "$rc"
}

compose_tests() { docker compose --project-name "$TESTS_PROJECT" --project-directory "$CATRACA_ROOT" -f "$CATRACA_ROOT/docker-compose.gates.yml" "$@"; }

# Variáveis do ambiente efêmero: fixadas aqui para que um .env local não mude o que é validado
# (shell > .env > padrão). Tempos do gateway: OFICIAIS (perfil default,seed), como o avaliador.
stack_env() {
  env CATRACA_ENV="$STACK_ENV" CATRACA_HTTP_PUBLISH=no CATRACA_HTTP_PORT=8080 CATRACA_HTTP_BIND=127.0.0.1 \
      CATRACA_PROBE_HOST=127.0.0.1 CATRACA_DB_PORT= CATRACA_WAIT_TIMEOUT="$STACK_WAIT" CATRACA_BUILD_NO_CACHE=0 \
      POSTGRES_DB=catraca POSTGRES_USER=catraca POSTGRES_PASSWORD=catraca-dev-only \
      SPRING_PROFILES_ACTIVE=default,seed CATRACA_PAYMENTS_GATEWAY_MODE=simulated CATRACA_LOG_LEVEL=INFO \
      CATRACA_GATEWAY_FAST_RANGE= CATRACA_GATEWAY_SLOW_RANGE= CATRACA_SEED_PASSWORD= CATRACA_SEED_PARTNER_KEY=       NO_COLOR=1 "$@"
}

remove_run_containers() {
  local ids
  ids="$(docker ps -aq --filter "label=$RUN_LABEL" 2>/dev/null)"
  [ -n "$ids" ] && docker rm -f $ids >/dev/null 2>&1
  return 0
}

# ---------------------------------------------------------------- cleanup (sempre)
cleanup() {
  [ "$CLEANED" = yes ] && return 0
  CLEANED=yes
  if [ -n "$CURRENT_PID" ]; then
    kill -TERM -- "-$CURRENT_PID" 2>/dev/null || kill -TERM "$CURRENT_PID" 2>/dev/null
    sleep 2
    kill -KILL -- "-$CURRENT_PID" 2>/dev/null
  fi
  section "Encerrando recursos da execução $RUN_ID"
  local log="$LOGS/cleanup.log"
  remove_run_containers
  if [ "$TESTS_STARTED" = yes ]; then
    compose_tests down --volumes --remove-orphans --timeout 10 >>"$log" 2>&1
  fi
  if [ "$STACK_STARTED" = yes ]; then
    stack_env bash scripts/reset.sh --yes >>"$log" 2>&1
  fi
  docker image rm "$IMG_BACKEND" "$IMG_FRONTEND" "$IMG_E2E" "${STACK_PROJECT}-api" "${STACK_PROJECT}-web" >>"$log" 2>&1
  # Verificação: nada desta execução pode sobrar (containers, redes, volumes).
  local left=""
  left="$left$(docker ps -aq --filter "label=$RUN_LABEL")"
  local p
  for p in "$TESTS_PROJECT" "$STACK_PROJECT"; do
    left="$left$(docker ps -aq --filter "label=com.docker.compose.project=$p")"
    left="$left$(docker network ls -q --filter "label=com.docker.compose.project=$p")"
    left="$left$(docker volume ls -q --filter "label=com.docker.compose.project=$p")"
  done
  if [ -z "$left" ]; then
    CLEANUP_STATE="OK"
    log_ok "Containers, redes, volumes e imagens desta execução removidos (outros ambientes não foram tocados)."
  else
    CLEANUP_STATE="FAILED"
    log_error "Recursos desta execução continuam existindo: $(printf '%s' "$left" | tr '\n' ' ')"
  fi
}

on_signal() {
  INTERRUPTED=yes
  printf '\n' >&2
  log_error "Interrompido: encerrando os recursos desta execução..."
  finish
}
trap on_signal INT TERM

# ---------------------------------------------------------------- resumo e saída
finish() {
  trap - INT TERM
  cleanup
  local i
  for i in "${!G_IDS[@]}"; do
    if [ "${G_STATUS[i]}" = PENDING ]; then
      if ! in_profile "${G_IDS[i]}"; then G_STATUS[i]="NOT_RUN"; G_DETAIL[i]="$( [ -n "$ONLY" ] && echo "fora da seleção $ONLY" || echo "fora do perfil $PROFILE")"
      elif [ "$INTERRUPTED" = yes ]; then G_STATUS[i]="NOT_RUN"; G_DETAIL[i]="execução interrompida"
      else G_STATUS[i]="BLOCKED"; G_DETAIL[i]="não executado"; fi
    fi
  done
  local fails=0 blocked=0
  for i in "${!G_IDS[@]}"; do
    case "${G_STATUS[i]}" in FAIL) fails=$((fails+1)) ;; BLOCKED) blocked=$((blocked+1)) ;; esac
  done
  local code result
  if [ "$INTERRUPTED" = yes ]; then code=130; result="INTERRUPTED — execução incompleta"
  elif [ "$fails" -gt 0 ]; then code=1; result="FAIL — $fails gate(s) reprovado(s)"; [ "$blocked" -gt 0 ] && result="$result, $blocked bloqueado(s) por dependência"
  elif [ "$blocked" -gt 0 ]; then code=3; result="BLOCKED — $blocked gate(s) não puderam ser executados"
  elif [ "$CLEANUP_STATE" != OK ]; then code=1; result="FAIL — cleanup incompleto"
  elif [ -n "$ONLY" ]; then code=0; result="PASS — SELEÇÃO PARCIAL $ONLY (não substitui o gate completo: rode ./scripts/gates.sh)"
  elif [ "$PROFILE" = fast ]; then code=0; result="PASS — PERFIL FAST (não substitui o gate completo: rode ./scripts/gates.sh)"
  else code=0; result="PASS — BASELINE ATUAL"; fi
  [ "$code" -ne 0 ] && [ "$CLEANUP_STATE" != OK ] && [ "$CLEANUP_STATE" != NOT_RUN ] && result="$result; cleanup incompleto"

  local cov_be cov_fe
  cov_be="$(node scripts/lib/gates-report.mjs coverage-jacoco "$ART/backend/site/jacoco/jacoco.csv" 2>/dev/null || echo 'n/a n/a')"
  cov_fe="$(node scripts/lib/gates-report.mjs coverage-vitest "$ART/frontend/reports/coverage/coverage-summary.json" 2>/dev/null || echo 'n/a n/a')"

  local summary="$ART/summary.txt"
  {
    printf 'CATRACA — QUALITY GATES\n\n'
    printf 'Execução: %s   Perfil: %s\n' "$RUN_ID" "$PROFILE"
    printf 'Commit:   %s (%s, árvore %s)\n' "$GIT_COMMIT" "$GIT_BRANCH" "$( [ "$GIT_DIRTY" = yes ] && echo 'COM alterações não commitadas' || echo limpa)"
    printf 'Início:   %s   Fim: %s\n\n' "$STARTED_AT" "$(date -u +%Y-%m-%dT%H:%M:%SZ)"
    for i in "${!G_IDS[@]}"; do
      local t="${G_TESTS[i]}" extra=""
      if [ -n "$t" ]; then
        set -- $t
        extra=" [testes: $1, aprovados: $(( $1 - $2 - $3 - $4 )), falhas: $(( $2 + $3 )), ignorados: $4]"
      fi
      printf '[%s] %s %s (%ss)%s%s\n' "${G_STATUS[i]}" "${G_IDS[i]}" "${G_NAMES[i]}" "${G_SECS[i]}" "$extra" "${G_DETAIL[i]:+ — ${G_DETAIL[i]}}"
    done
    printf '\nGrupos do ADR-011:\n'
    local g ids id st
    for g in G1 G2 G3 G4 G5 G6 G7; do
      ids="$(group_gates "$g")"
      [ "$g" = G5 ] && ids="GATE-13"
      if [ -z "$ids" ]; then st="PLANNED (sem suíte)"; else
        st=PASS
        for id in $ids; do
          case "$(gate_status "$id")" in
            FAIL) st=FAIL; break ;;
            BLOCKED) st=BLOCKED ;;
            NOT_RUN) [ "$st" = PASS ] && st=NOT_RUN ;;
          esac
        done
      fi
      printf '%s %s %s\n' "$g" "$st" "$ids"
    done
    set -- $cov_be; local be_l="$1" be_b="$2"
    set -- $cov_fe
    printf '\nCobertura (informativa, sem limite mínimo): backend linhas %s, branches %s | frontend linhas %s, branches %s\n' "$be_l" "$be_b" "$1" "$2"
    printf 'Cleanup: %s\n' "$CLEANUP_STATE"
    printf '\nValidações planejadas (ainda sem implementação a testar; ver docs/development/test-strategy-matrix.md):\n'
    printf '%s\n' "$PLANNED" | tr '|' '\n' | sed 's/^/- /'
    printf '\nEvidências: %s/\n' "$ART"
    printf '\nResultado: %s\n' "$result"
    printf 'Gate aprovado ≠ feature aprovada (avaliação independente) ≠ produto homologado (fluxo oficial na main).\n'
  } > "$summary"
  printf '\n'; cat "$summary"

  # summary.json (via Node, a partir de TSVs simples).
  local gt="$ART/.gates.tsv" mt="$ART/.meta.tsv"
  : > "$gt"
  for i in "${!G_IDS[@]}"; do
    printf '%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\n' "${G_IDS[i]}" "${G_NAMES[i]}" "${G_MAND[i]}" "${G_STATUS[i]}" "${G_SECS[i]}" "${G_EVID[i]}" "$(printf '%s' "${G_DETAIL[i]}" | tr '\t\n' '  ')" "${G_TESTS[i]}" >> "$gt"
  done
  {
    printf 'runId\t%s\nprofile\t%s\nstartedAt\t%s\nfinishedAt\t%s\n' "$RUN_ID" "$PROFILE" "$STARTED_AT" "$(date -u +%Y-%m-%dT%H:%M:%SZ)"
    printf 'commit\t%s\nbranch\t%s\ndirty\t%s\nos\t%s\n' "$GIT_COMMIT" "$GIT_BRANCH" "$GIT_DIRTY" "$(uname -s 2>/dev/null)"
    printf 'docker\t%s\ncompose\t%s\nresult\t%s\nexitCode\t%s\ncleanup\t%s\n' "${DOCKER_SERVER_VERSION:-unknown}" "${DOCKER_COMPOSE_VERSION:-unknown}" "$result" "$code" "$CLEANUP_STATE"
    printf 'coverageBackend\t%s\ncoverageFrontend\t%s\nplanned\t%s\n' "lines $(echo "$cov_be" | cut -d' ' -f1), branches $(echo "$cov_be" | cut -d' ' -f2)" "lines $(echo "$cov_fe" | cut -d' ' -f1), branches $(echo "$cov_fe" | cut -d' ' -f2)" "$PLANNED"
  } > "$mt"
  if ! node scripts/lib/gates-report.mjs summary "$gt" "$mt" "$ART/summary.json"; then
    log_error "Falha ao gravar $ART/summary.json"
    [ "$code" -eq 0 ] && code=1
  fi
  rm -f "$gt" "$mt"
  # Cópia da última execução em reports/ (resumo por gate e JUnit XML; fora do Git).
  rm -rf reports/latest
  if mkdir -p reports && cp -R "$ART" reports/latest; then log_info "Relatórios copiados para reports/latest/"; fi
  exit "$code"
}

# junit_counts <arquivos ou diretórios...> → "t f e s"
junit_counts() { node scripts/lib/gates-report.mjs junit "$@" 2>/dev/null || echo "0 0 0 0"; }

# grade_tests <gate> <rc> <segundos> <evidência> <contagem>: PASS só com rc 0, ≥1 teste e 0 falhas.
grade_tests() {
  local id="$1" rc="$2" secs="$3" evid="$4" counts="$5"
  set -- $counts
  local total="$1" failed=$(( $2 + $3 ))
  if [ "$rc" = 124 ]; then gate_set "$id" FAIL "TIMEOUT" "$evid" "$secs" "$counts"
  elif [ "$rc" != 0 ]; then gate_set "$id" FAIL "código de saída $rc; $failed teste(s) com falha" "$evid" "$secs" "$counts"
  elif [ "$total" -eq 0 ]; then gate_set "$id" FAIL "nenhum teste executado (um gate de testes sem testes não é aprovado)" "$evid" "$secs" "$counts"
  elif [ "$failed" -gt 0 ]; then gate_set "$id" FAIL "$failed teste(s) com falha" "$evid" "$secs" "$counts"
  else gate_set "$id" PASS "" "$evid" "$secs" "$counts"; fi
}

# ================================================================ 1. pré-requisitos
section "Catraca — quality gates (perfil $PROFILE, execução $RUN_ID)"
GIT_COMMIT="unknown"; GIT_BRANCH="unknown"; GIT_DIRTY="unknown"
prereq_errors=""
command -v git >/dev/null 2>&1 || prereq_errors="$prereq_errors git"
command -v node >/dev/null 2>&1 || prereq_errors="$prereq_errors node"
command -v tar >/dev/null 2>&1 || prereq_errors="$prereq_errors tar"
command -v docker >/dev/null 2>&1 || prereq_errors="$prereq_errors docker"
if [ -z "$prereq_errors" ]; then
  if ! run_with_timeout 30 "$LOGS/prereq.log" docker info; then
    prereq_errors="$prereq_errors docker-daemon(inacessível)"
  else
    DOCKER_SERVER_VERSION="$(docker version --format '{{.Server.Version}}' 2>/dev/null)"
    DOCKER_COMPOSE_VERSION="$(docker compose version --short 2>/dev/null)" || prereq_errors="$prereq_errors docker-compose-v2"
  fi
fi
if git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  GIT_COMMIT="$(git rev-parse HEAD 2>/dev/null || echo unknown)"
  GIT_BRANCH="$(git rev-parse --abbrev-ref HEAD 2>/dev/null || echo unknown)"
  if [ -n "$(git status --porcelain --untracked-files=normal 2>/dev/null)" ]; then GIT_DIRTY=yes; else GIT_DIRTY=no; fi
else
  prereq_errors="$prereq_errors repositório-git"
fi
if [ -n "$prereq_errors" ]; then
  log_error "Pré-requisitos ausentes:$prereq_errors (log: $LOGS/prereq.log). Nenhum gate pode ser executado."
  for id in "${G_IDS[@]}"; do in_profile "$id" && gate_set "$id" BLOCKED "pré-requisito ausente:$prereq_errors"; done
  finish
fi
log_info "Commit $GIT_COMMIT ($GIT_BRANCH)$( [ "$GIT_DIRTY" = yes ] && printf ' — ATENÇÃO: árvore com alterações não commitadas')"
log_info "Docker $DOCKER_SERVER_VERSION, Compose $DOCKER_COMPOSE_VERSION, Node $(node -v). Evidências: $ART/"

# ================================================================ GATE-01 configuração
if wants GATE-01; then
section "GATE-01 Configuração, scripts e Compose"
t0=$(now); log="$LOGS/gate-01-config.log"; problems=0
check_cfg() { # check_cfg <descrição> <comando...>
  local desc="$1"; shift
  if "$@" >>"$log" 2>&1; then printf 'OK   %s\n' "$desc" >>"$log"; else printf 'FAIL %s\n' "$desc" >>"$log"; problems=$((problems+1)); log_error "GATE-01: $desc"; fi
}
empty_env="$ART/.empty.env"; : > "$empty_env"
cfg_main()    { docker compose --env-file "$empty_env" -p catraca-gates-cfg -f docker-compose.yml config --quiet; }
cfg_dbport()  { CATRACA_DB_PORT=15432 docker compose --env-file "$empty_env" -p catraca-gates-cfg -f docker-compose.yml -f docker-compose.db-port.yml config --quiet; }
cfg_gates()   { docker compose --env-file "$empty_env" -p catraca-gates-cfg -f docker-compose.gates.yml config --quiet; }
cfg_noports() { # o ambiente dos gates não publica nenhuma porta
  local out; out="$(docker compose --env-file "$empty_env" -p catraca-gates-cfg -f docker-compose.yml -f docker-compose.no-ports.yml config --format json 2>&1)" || return 1
  printf '%s' "$out" | node -e '
    const c = JSON.parse(require("fs").readFileSync(0, "utf8"));
    process.exit(Object.values(c.services).every((s) => (s.ports || []).length === 0) ? 0 : 1);'
}
cfg_profile() { # a subida padrão usa os tempos oficiais do gateway (perfil sem "test")
  local out; out="$(docker compose --env-file "$empty_env" -p catraca-gates-cfg -f docker-compose.yml config 2>&1)" || return 1
  printf '%s\n' "$out" | grep -E 'SPRING_PROFILES_ACTIVE: default,seed$' && printf '%s\n' "$out" | grep -E 'CATRACA_PAYMENTS_GATEWAY_MODE: simulated$'
}
cfg_ports()   { # só o web publica porta, e em 127.0.0.1 por padrão
  local out; out="$(docker compose --env-file "$empty_env" -p catraca-gates-cfg -f docker-compose.yml config --format json 2>&1)" || return 1
  printf '%s' "$out" | node -e '
    const c = JSON.parse(require("fs").readFileSync(0, "utf8"));
    const pub = Object.entries(c.services).filter(([, s]) => (s.ports || []).length).map(([n, s]) => [n, s.ports.map(p => p.host_ip + ":" + p.published)]);
    console.log(JSON.stringify(pub));
    process.exit(pub.length === 1 && pub[0][0] === "web" && pub[0][1].every(p => p.startsWith("127.0.0.1:")) ? 0 : 1);'
}
cfg_test_profile() { grep -q 'fast-range: ${CATRACA_GATEWAY_FAST_RANGE:2s..4s}' backend/src/main/resources/application.yml && grep -q 'slow-range: ${CATRACA_GATEWAY_SLOW_RANGE:30s..40s}' backend/src/main/resources/application.yml; }
cfg_files() {
  local f missing=0
  for f in docker-compose.yml docker-compose.db-port.yml docker-compose.gates.yml docker-compose.no-ports.yml .env.example backend/Dockerfile frontend/Dockerfile tests/e2e/Dockerfile \
           backend/mvnw backend/gates-runner.sh frontend/package-lock.json tests/e2e/package-lock.json .github/workflows/ci.yml; do
    [ -f "$f" ] || { echo "ausente: $f"; missing=1; }
  done
  return $missing
}
# Evidências commitadas de avaliações ficam fora do bash -n pelo mesmo motivo do GATE-02 (CHG-006).
cfg_sh_syntax() { local f r=0; while IFS= read -r f; do bash -n "$f" || { echo "sintaxe: $f"; r=1; }; done < <(git ls-files -co --exclude-standard -- '*.sh' ':(exclude)docs/features/*/evaluations/evidence/*'); return $r; }
cfg_sh_mode()   { # scripts com shebang são executáveis no índice do Git (Windows não guarda o bit
  # no disco). Bibliotecas usadas só via "source" (sem shebang, ex.: scripts/lib/common.sh) não.
  local bad="" mode f
  while read -r mode _ _ f; do
    if head -c 2 "$f" | grep -q '^#!' && [ "$mode" != 100755 ]; then bad="$bad $f"; fi
  done < <(git ls-files -s -- '*.sh' '*.mjs' backend/mvnw)
  [ -z "$bad" ] || { echo "sem modo 100755 no Git: $bad"; return 1; }
  local untracked; untracked="$(git ls-files -o --exclude-standard -- '*.sh')"
  [ -z "$untracked" ] || echo "AVISO: scripts ainda não versionados (modo não verificável): $untracked"
}
cfg_sh_lf()     { local f r=0; while IFS= read -r f; do if grep -q $'\r' "$f"; then echo "CRLF: $f"; r=1; fi; done < <(git ls-files -co --exclude-standard -- '*.sh' '*.mjs' backend/mvnw docker-compose*.yml); return $r; }
cfg_ignored_src() { # código-fonte que o .gitignore esconderia (some num clone limpo)
  local bad; bad="$(git ls-files -o -i --exclude-standard -- backend/src frontend/src tests scripts .github | grep -vE '(^|/)(node_modules|reports|test-results|playwright-report)/' || true)"
  [ -z "$bad" ] || { echo "arquivos de código ignorados pelo Git (não iriam para o clone): $bad"; return 1; }
}
cfg_node()      { local f r=0; while IFS= read -r f; do node --check "$f" || r=1; done < <(git ls-files -co --exclude-standard -- '*.mjs'); return $r; }
check_cfg "arquivos obrigatórios presentes"                       cfg_files
check_cfg "docker-compose.yml válido (sem .env local)"            cfg_main
check_cfg "docker-compose.yml + db-port válido"                   cfg_dbport
check_cfg "docker-compose.gates.yml válido"                       cfg_gates
check_cfg "ambiente dos gates sem portas publicadas"              cfg_noports
check_cfg "subida padrão: perfil default,seed e gateway simulado" cfg_profile
check_cfg "subida padrão: só o web publica porta, em 127.0.0.1"   cfg_ports
check_cfg "tempos oficiais do gateway no application.yml"         cfg_test_profile
check_cfg "sintaxe Bash (bash -n) dos scripts"                    cfg_sh_syntax
check_cfg "scripts com modo executável no Git"                    cfg_sh_mode
check_cfg "finais de linha LF em scripts e Compose"               cfg_sh_lf
check_cfg "sintaxe dos scripts Node (.mjs)"                       cfg_node
check_cfg "nenhum código-fonte ignorado pelo .gitignore"           cfg_ignored_src
rm -f "$empty_env"
if [ "$problems" -eq 0 ]; then gate_set GATE-01 PASS "13 verificações" "$log" "$(( $(now) - t0 ))"
else gate_set GATE-01 FAIL "$problems verificação(ões) com falha" "$log" "$(( $(now) - t0 ))"; fi
fi

# ================================================================ GATE-02 ShellCheck
if wants GATE-02; then
section "GATE-02 ShellCheck"
t0=$(now); log="$LOGS/gate-02-shellcheck.log"
# Evidências commitadas de avaliações (docs/features/*/evaluations/evidence/) são imutáveis
# (GATE-15) e não são código do produto: ficam fora do ShellCheck (CHG-004).
shellcheck_run() {
  git ls-files -co --exclude-standard -- '*.sh' ':(exclude)docs/features/*/evaluations/evidence/*' | tar -cf - -T - | \
    docker run --rm -i --network none --label "$RUN_LABEL" --entrypoint sh koalaman/shellcheck-alpine:v0.11.0 -c \
      'mkdir -p /w && tar -xf - -C /w && cd /w && find . -name "*.sh" | sort | xargs shellcheck --version >/dev/null && find . -name "*.sh" | sort | tee /dev/stderr | xargs shellcheck -x -P SCRIPTDIR -S warning'
}
run_with_timeout 300 "$log" shellcheck_run; rc=$?
if [ "$rc" -eq 0 ]; then gate_set GATE-02 PASS "severidade mínima: warning" "$log" "$(( $(now) - t0 ))"
elif [ "$rc" -eq 124 ]; then gate_set GATE-02 FAIL "TIMEOUT" "$log" "$(( $(now) - t0 ))"
else gate_set GATE-02 FAIL "achados do ShellCheck ou falha ao executar (código $rc)" "$log" "$(( $(now) - t0 ))"; fi
fi

# ================================================================ GATE-03..06 backend
if wants GATE-03 GATE-04 GATE-05 GATE-06 GATE-16; then
section "GATE-03..06 Backend (+ GATE-16 CONC/ASYNC)"
TESTS_STARTED=yes
t0=$(now); log="$LOGS/gate-03-backend-build.log"
run_with_timeout 1200 "$log" compose_tests build backend-tests; rc=$?
if [ "$rc" -eq 0 ]; then
  gate_set GATE-03 PASS "" "$log" "$(( $(now) - t0 ))"
  db_ok=no
  if in_profile GATE-06; then
    t1=$(now); dblog="$LOGS/gate-06-db-test.log"
    if run_with_timeout $((DB_WAIT + 30)) "$dblog" compose_tests up -d --wait --wait-timeout "$DB_WAIT" db-test; then
      db_ok=yes
    else
      gate_set GATE-06 BLOCKED "PostgreSQL de testes (db-test) indisponível após ${DB_WAIT}s: integração não executada" "$dblog" "$(( $(now) - t1 ))"
    fi
  fi
  runner_args=""; [ "$db_ok" = yes ] && runner_args="--with-integration"
  t1=$(now); log="$LOGS/backend-tests.log"
  backend_tests_run() { compose_tests run --rm --no-deps -T backend-tests ./gates-runner.sh $runner_args | tar -xf - -C "$ART/backend"; }
  run_with_timeout 1800 "$log" backend_tests_run; rc=$?
  secs=$(( $(now) - t1 ))
  rcfile() { if [ -f "$ART/backend/gates/$1.rc" ]; then tr -d '[:space:]' < "$ART/backend/gates/$1.rc"; else echo "sem-resultado"; fi; }
  arch_files=(); unit_files=()
  for f in "$ART"/backend/surefire-reports/TEST-*.xml; do
    [ -e "$f" ] || continue
    case "$f" in *TEST-br.com.catraca.architecture.*) arch_files+=("$f") ;; *) unit_files+=("$f") ;; esac
  done
  [ "$rc" = 124 ] && note=124 || note=""
  in_profile GATE-04 && grade_tests GATE-04 "${note:-$(rcfile unit)}" "$secs" "$ART/backend/surefire-reports" "$(junit_counts ${unit_files[@]+"${unit_files[@]}"})"
  in_profile GATE-05 && grade_tests GATE-05 "${note:-$(rcfile architecture)}" "$secs" "$ART/backend/surefire-reports" "$(junit_counts ${arch_files[@]+"${arch_files[@]}"})"
  if [ "$db_ok" = yes ]; then
    grade_tests GATE-06 "${note:-$(rcfile integration)}" "$secs" "$ART/backend/failsafe-reports" "$(junit_counts "$ART/backend/failsafe-reports")"
    # GATE-16 (G4): suítes de concorrência (*ConcurrencyIT, PostgreSQL real, threads e conexões
    # independentes) e assíncronas (*AsyncIT, worker real) da mesma execução do Failsafe, avaliadas
    # à parte. As duas precisam existir; zero testes ou qualquer falha reprova.
    if in_profile GATE-16; then
      conc_files=(); async_files=()
      for f in "$ART"/backend/failsafe-reports/TEST-*.xml; do
        [ -e "$f" ] || continue
        case "$f" in *ConcurrencyIT.xml) conc_files+=("$f") ;; *AsyncIT.xml) async_files+=("$f") ;; esac
      done
      if [ "$note" = 124 ]; then gate_set GATE-16 FAIL "TIMEOUT da suíte de integração" "$ART/backend/failsafe-reports" "$secs"
      elif [ "${#conc_files[@]}" -eq 0 ] || [ "${#async_files[@]}" -eq 0 ]; then
        gate_set GATE-16 FAIL "suíte ausente: ${#conc_files[@]} relatório(s) *ConcurrencyIT e ${#async_files[@]} *AsyncIT" "$ART/backend/failsafe-reports" "$secs"
      else
        grade_tests GATE-16 0 "$secs" "$ART/backend/failsafe-reports" "$(junit_counts "${conc_files[@]}" "${async_files[@]}")"
      fi
    fi
  else
    block_gates "depende do GATE-06 (PostgreSQL de testes)" GATE-16
  fi
  [ "$(rcfile coverage)" = 0 ] || log_warn "Relatório de cobertura do backend não gerado (informativo; não é gate)."
  compose_tests down --volumes --remove-orphans --timeout 10 >>"$LOGS/cleanup.log" 2>&1
else
  gate_set GATE-03 FAIL "$( [ "$rc" = 124 ] && echo TIMEOUT || echo "falha de compilação, aviso do javac ou de dependências (código $rc)")" "$log" "$(( $(now) - t0 ))"
  block_gates "depende do GATE-03 (build do backend)" GATE-04 GATE-05 GATE-06 GATE-16
fi
fi

# ================================================================ GATE-07..10 frontend
# A imagem de testes do frontend (com Node) também executa a rajada HTTP do GATE-12 e a medição
# dos tempos oficiais do GATE-17.
if wants GATE-07 GATE-08 GATE-09 GATE-10 GATE-12 GATE-17; then
section "GATE-07..10 Frontend"
t0=$(now); log="$LOGS/frontend-image.log"
if run_with_timeout 900 "$log" docker build --target test --label "$RUN_LABEL" -t "$IMG_FRONTEND" frontend; then
  fe_run() { # fe_run <gate> <log> <script npm> [exportar reports=yes]
    local id="$1" flog="$2" script="$3" export_reports="${4:-no}" t rc
    in_profile "$id" || return 0
    t=$(now)
    if [ "$export_reports" = yes ]; then
      fe_cmd() { docker run --rm --network none --label "$RUN_LABEL" "$IMG_FRONTEND" sh -c "npm run -s $script >&2; rc=\$?; tar -cf - reports 2>/dev/null; exit \$rc" | tar -xf - -C "$ART/frontend"; }
    else
      fe_cmd() { docker run --rm --network none --label "$RUN_LABEL" "$IMG_FRONTEND" npm run -s "$script"; }
    fi
    run_with_timeout 600 "$flog" fe_cmd; rc=$?
    if [ "$export_reports" = yes ]; then
      grade_tests "$id" "$rc" "$(( $(now) - t ))" "$ART/frontend/reports" "$(junit_counts "$ART/frontend/reports/junit.xml")"
    elif [ "$rc" -eq 0 ]; then gate_set "$id" PASS "" "$flog" "$(( $(now) - t ))"
    else gate_set "$id" FAIL "$( [ "$rc" = 124 ] && echo TIMEOUT || echo "código de saída $rc")" "$flog" "$(( $(now) - t ))"; fi
  }
  fe_run GATE-07 "$LOGS/gate-07-typecheck.log" typecheck
  fe_run GATE-08 "$LOGS/gate-08-lint.log" lint
  fe_run GATE-09 "$LOGS/gate-09-frontend-tests.log" test:ci yes
  fe_run GATE-10 "$LOGS/gate-10-frontend-build.log" build
else
  for id in GATE-07 GATE-08 GATE-09 GATE-10; do
    in_profile "$id" && gate_set "$id" FAIL "imagem de testes do frontend não foi construída (npm ci/Dockerfile; ver $log)" "$log" "$(( $(now) - t0 ))"
  done
fi
fi

# ================================================================ GATE-11..13 ambiente efêmero
if wants GATE-11 GATE-12 GATE-13 GATE-17; then
  section "GATE-11 Ambiente efêmero ($STACK_PROJECT) + smoke tests"
  if true; then
    STACK_STARTED=yes
    t0=$(now); log="$LOGS/gate-11-stack-up.log"
    log_info "Subindo o ambiente efêmero com o próprio ./scripts/up.sh (sem portas publicadas, tempos oficiais do gateway)..."
    run_with_timeout $((STACK_WAIT + 1200)) "$log" stack_env bash scripts/up.sh; up_rc=$?
    if [ "$up_rc" -ne 0 ]; then
      gate_set GATE-11 FAIL "scripts/up.sh falhou no ambiente efêmero (código $up_rc)" "$log" "$(( $(now) - t0 ))"
      block_gates "depende do GATE-11 (ambiente efêmero)" GATE-12 GATE-13 GATE-17
    else
      smoke_log="$ART/infrastructure/smoke.txt"
      run_with_timeout 300 "$smoke_log" stack_env bash tests/infrastructure/smoke.sh; smoke_rc=$?
      smoke_line="$(grep -E '^Resultado:' "$smoke_log" | tail -n1)"
      # G6: a seed roda duas vezes sem erro e sem criar linhas (RE-011).
      seed_log="$ART/infrastructure/seed-twice.txt"
      seed_twice() {
        local q="select (select count(*) from users), (select count(*) from events), (select count(*) from tickets), (select count(*) from payment_jobs), (select count(*) from partner_credentials)"
        local before middle after
        before="$(stack_env bash scripts/db-sql.sh "$q")" || return 1
        stack_env bash scripts/seed.sh || return 1
        middle="$(stack_env bash scripts/db-sql.sh "$q")" || return 1
        stack_env bash scripts/seed.sh || return 1
        after="$(stack_env bash scripts/db-sql.sh "$q")" || return 1
        printf 'contagens antes/1a/2a:\n%s\n%s\n%s\n' "$before" "$middle" "$after"
        [ "$middle" = "$after" ]
      }
      run_with_timeout 300 "$seed_log" seed_twice; seed_rc=$?
      if [ "$smoke_rc" -eq 0 ] && [ -n "$smoke_line" ] && [ "$seed_rc" -eq 0 ]; then gate_set GATE-11 PASS "up.sh OK; smoke ${smoke_line#Resultado: }; seed 2x sem linhas novas; sem portas publicadas" "$smoke_log" "$(( $(now) - t0 ))"
      else gate_set GATE-11 FAIL "smoke tests: ${smoke_line:-sem resultado} (código $smoke_rc); seed 2x (código $seed_rc, ver $seed_log)" "$smoke_log" "$(( $(now) - t0 ))"; fi

      # GATE-12: o utilitário de rajada HTTP (base do CONC-01/02 futuro) contra um endpoint real.
      if in_profile GATE-12; then
      section "GATE-12 Autoteste do utilitário de concorrência HTTP"
      t0=$(now); log="$LOGS/gate-12-http-burst.log"; out="$ART/concurrency/http-burst-selftest.json"
      # Sem porta publicada: a rajada roda num container na rede do ambiente (script pela entrada
      # padrão; o JSON volta pela saída padrão).
      burst_run() {
        docker run --rm -i --label "$RUN_LABEL" --network "${STACK_PROJECT}_frontend" "$IMG_FRONTEND" \
          sh -c 'cat > /tmp/http-burst.mjs && node /tmp/http-burst.mjs --url http://web:8080/actuator/health/liveness --count 30 --expect 200=30 --timeout-ms 20000 --label harness-selftest --output /tmp/burst.json >&2; rc=$?; cat /tmp/burst.json; exit $rc' \
          < tests/concurrency/http-burst.mjs > "$out"
      }
      run_with_timeout 120 "$log" burst_run; rc=$?
      # CT-F04-022 (CHG-012): testes do eval:concurrency --env (docker e curl simulados; no host).
      env_log="$LOGS/gate-12-eval-concurrency-env.log"
      run_with_timeout 120 "$env_log" node --test tests/concurrency/*.test.mjs; env_rc=$?
      if [ "$rc" -eq 0 ] && [ "$env_rc" -eq 0 ]; then gate_set GATE-12 PASS "30 requisições simultâneas → $(grep -E '^ *[0-9]+ [0-9]{3}$' "$log" | sed 's/^ *//' | tr '\n' ' ')(não é evidência da R07); testes do eval:concurrency --env OK" "$out" "$(( $(now) - t0 ))"
      elif [ "$rc" -ne 0 ]; then gate_set GATE-12 FAIL "rajada HTTP não bateu com o esperado (código $rc)" "$log" "$(( $(now) - t0 ))"
      else gate_set GATE-12 FAIL "testes do eval:concurrency --env falharam (código $env_rc)" "$env_log" "$(( $(now) - t0 ))"; fi
      fi

      # GATE-17 (G4, ASYNC-07): tempos OFICIAIS do gateway no ambiente subido pelo up.sh (perfil
      # padrão, sem faixas reduzidas). Compras reais pela vitrine; cartões só mascarados na evidência.
      if in_profile GATE-17; then
      section "GATE-17 Tempos oficiais do gateway (ASYNC-07)"
      t0=$(now); log="$LOGS/gate-17-official-timings.log"; out="$ART/concurrency/async-07-official-timings.json"
      timings_run() {
        docker run --rm -i --label "$RUN_LABEL" --network "${STACK_PROJECT}_frontend" "$IMG_FRONTEND" \
          sh -c 'cat > /tmp/official-timings.mjs && node /tmp/official-timings.mjs --base-url http://web:8080 --output /tmp/timings.json >&2; rc=$?; cat /tmp/timings.json 2>/dev/null; exit $rc' \
          < tests/async/official-timings.mjs > "$out"
      }
      run_with_timeout 180 "$log" timings_run; rc=$?
      timings_line="$(grep -E '^Resultado:' "$log" | tail -n1)"
      if [ "$rc" -eq 0 ] && [ -n "$timings_line" ]; then gate_set GATE-17 PASS "${timings_line#Resultado: }" "$out" "$(( $(now) - t0 ))"
      else gate_set GATE-17 FAIL "${timings_line:-sem resultado} (código $rc)" "$log" "$(( $(now) - t0 ))"; fi
      fi

      # GATE-13: E2E no navegador, dentro do container oficial do Playwright, pela rede interna.
      if in_profile GATE-13; then
      section "GATE-13 E2E smoke (Playwright)"
      t0=$(now); log="$LOGS/gate-13-e2e.log"
      if run_with_timeout 1200 "$LOGS/e2e-image.log" docker build --label "$RUN_LABEL" -t "$IMG_E2E" tests/e2e; then
        e2e_run() {
          docker run --rm --label "$RUN_LABEL" --network "${STACK_PROJECT}_frontend" --shm-size=1g \
            -e E2E_BASE_URL=http://web:8080 -e CI=1 "$IMG_E2E" \
            sh -c 'npx playwright test >&2; rc=$?; tar -cf - reports 2>/dev/null; exit $rc' | tar -xf - -C "$ART/e2e"
        }
        run_with_timeout 900 "$log" e2e_run; rc=$?
        grade_tests GATE-13 "$rc" "$(( $(now) - t0 ))" "$ART/e2e/reports" "$(junit_counts "$ART/e2e/reports/junit.xml")"
      else
        gate_set GATE-13 FAIL "imagem do Playwright não foi construída (ver $LOGS/e2e-image.log)" "$LOGS/e2e-image.log" "$(( $(now) - t0 ))"
      fi
      fi
      # Logs do ambiente para a higiene (GATE-14) e para diagnóstico.
      CATRACA_LOG_TAIL=all stack_env bash scripts/logs.sh > "$LOGS/stack-services.log" 2>&1
    fi
  fi
fi

# ================================================================ GATE-15 governança
# Roda antes da higiene para que o log também seja inspecionado pelo GATE-14. Só usa Node e Git.
# Uma feature planejada sem relatório não reprova; uma feature declarada aprovada sem evidência,
# sim. A validação de ENTREGA (--final) não roda aqui: é da homologação (agent-governance.md §23).
if wants GATE-15; then
section "GATE-15 Governança (estado do projeto e relatórios imutáveis)"
t0=$(now); log="$LOGS/gate-15-governance.log"; problems=0; gov_blocked=""
gov_step() { # gov_step <descrição> <comando...>
  local desc="$1" rc; shift
  printf '
### %s
' "$desc" >>"$log"
  run_with_timeout 300 "$log" "$@"; rc=$?
  case "$rc" in
    0) printf 'OK   %s
' "$desc" >>"$log" ;;
    3) printf 'BLOCKED %s
' "$desc" >>"$log"; gov_blocked="${gov_blocked:+$gov_blocked; }$desc" ;;
    *) printf 'FAIL %s (código %s)
' "$desc" "$rc" >>"$log"; problems=$((problems+1)); log_error "GATE-15: $desc" ;;
  esac
}
gov_step "testes dos mecanismos de governança (node --test)" node --test tests/governance/*.test.mjs
gov_step "project-state.json válido (validate-state.mjs)" node scripts/governance/validate-state.mjs --summary
gov_step "relatórios de avaliação imutáveis no histórico (check-report-immutability.mjs)" node scripts/governance/check-report-immutability.mjs
if [ "$problems" -gt 0 ]; then gate_set GATE-15 FAIL "$problems verificação(ões) com falha" "$log" "$(( $(now) - t0 ))"
elif [ -n "$gov_blocked" ]; then gate_set GATE-15 BLOCKED "não executado: $gov_blocked (ver log)" "$log" "$(( $(now) - t0 ))"
else gate_set GATE-15 PASS "3 verificações (testes, estado, imutabilidade)" "$log" "$(( $(now) - t0 ))"; fi
fi

# ================================================================ GATE-14 higiene
if wants GATE-14; then
section "GATE-14 Higiene"
t0=$(now); log="$LOGS/gate-14-hygiene.log"; problems=0
tracked_secrets="$(git ls-files | grep -E '(^|/)\.env(\..+)?$|\.(pem|key|p12|jks|keystore)$' | grep -vE '(^|/)\.env\.example$' || true)"
if [ -n "$tracked_secrets" ]; then echo "Arquivos de segredo versionados: $tracked_secrets" >>"$log"; problems=$((problems+1)); else echo "OK nenhum arquivo de segredo versionado" >>"$log"; fi
scanned=0
for f in "$LOGS"/*.log; do
  [ -f "$f" ] || continue
  case "$f" in *gate-14-hygiene.log) continue ;; esac
  scanned=$((scanned+1))
  # Identificadores de requisição (32 hexadecimais, $request_id do Nginx/X-Request-Id) podem conter
  # por acaso 16 dígitos seguidos (~0,15% de cada id); são trocados por <request-id> antes da busca
  # (CHG-005). Qualquer outra sequência de 16 dígitos continua reprovando. O achado é registrado
  # com arquivo, linha e só os 4 últimos dígitos.
  card_hits="$(sed -E 's/(^|[^0-9a-fA-F])[0-9a-f]{32}([^0-9a-fA-F]|$)/\1<request-id>\2/g' "$f" \
    | grep -nE '(^|[^0-9])[0-9]{16}([^0-9]|$)' | grep -vE '[0-9a-f]{64}|sha256')"
  if [ -n "$card_hits" ]; then
    echo "Sequência de 16 dígitos (possível cartão) em $f" >>"$log"; problems=$((problems+1))
    printf '%s\n' "$card_hits" | sed -E 's/^([0-9]+):.*$/\1/' | head -n 20 | while read -r n; do
      sed -n "${n}p" "$f" | grep -oE '(^|[^0-9])[0-9]{16}([^0-9]|$)' | grep -oE '[0-9]{16}' \
        | sed -E "s/^[0-9]{12}/  linha ${n}: ************/" >>"$log"
    done
  fi
  if grep -qF -e 'catraca-dev-only' -e 'catraca-test-only' "$f"; then
    echo "Senha de banco local em $f" >>"$log"; problems=$((problems+1))
  fi
done
# F01 (TS-F01-007): a senha das contas da seed e a chave do parceiro nunca aparecem nos logs dos
# serviços do ambiente efêmero (que usa os valores padrão: stack_env zera CATRACA_SEED_*).
if [ -f "$LOGS/stack-services.log" ]; then
  if grep -qF -e 'catraca-local-123' -e 'catraca-local-partner-key-2026' "$LOGS/stack-services.log"; then
    echo "Senha ou chave da seed nos logs dos serviços" >>"$log"; problems=$((problems+1))
  else
    echo "OK senha e chave da seed ausentes dos logs dos serviços" >>"$log"
  fi
fi
echo "Logs verificados: $scanned (inclui os logs dos serviços do ambiente efêmero quando o perfil é full)" >>"$log"
if [ "$problems" -eq 0 ]; then gate_set GATE-14 PASS "0 segredos versionados; $scanned log(s) sem cartão/senha" "$log" "$(( $(now) - t0 ))"
else gate_set GATE-14 FAIL "$problems achado(s)" "$log" "$(( $(now) - t0 ))"; fi
fi

finish
