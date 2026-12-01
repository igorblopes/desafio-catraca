#!/usr/bin/env bash
# Passo 22 (EVAL-HML-002) — script temporário de avaliação, não faz parte do produto.
# Executa uma fase do hml.mjs no container do Playwright (imagem construída de tests/e2e/Dockerfile do projeto:
#   docker build -t catraca-hml22-runner:local tests/e2e).
# Uso: KEY=<chave do README §5> SEED_PWD=<senha da seed, README §5> NEW_PWD=<senha do participante novo> run.sh <fase> [arg]
set -u
export MSYS_NO_PATHCONV=1
exec docker run --rm --shm-size=1g --add-host=host.docker.internal:host-gateway \
  -v "D:/Projetos/Fullcycle/catraca-p22-hml/work:/work" \
  -v "D:/Projetos/Fullcycle/catraca-p22-hml/runner/hml.mjs:/e2e/hml.mjs:ro" \
  -e WEB=http://host.docker.internal:8080 -e KEY="${KEY:?defina KEY}" \
  -e SEED_PWD="${SEED_PWD:?defina SEED_PWD}" -e NEW_PWD="${NEW_PWD:?defina NEW_PWD}" \
  -w /e2e catraca-hml22-runner:local node hml.mjs "$@"
