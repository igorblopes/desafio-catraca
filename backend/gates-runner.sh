#!/usr/bin/env bash
# Executor dos testes do backend DENTRO do container backend-tests (imagem: estágio "test"
# do backend/Dockerfile). Chamado somente por scripts/gates.sh; não rode no host.
#
# Uso:  gates-runner.sh [--with-integration]
#
# Protocolo com o gates.sh:
#   - logs do Maven vão para stderr;
#   - o código de saída de cada nível é gravado em target/gates/<nível>.rc
#     (unit, architecture, integration, coverage);
#   - ao final, stdout recebe um tar com target/gates, os relatórios JUnit (Surefire/Failsafe)
#     e o relatório de cobertura (JaCoCo). Se o tar não chegar, o gates.sh trata todos os
#     níveis como não executados (nunca como aprovados).
# As dependências do projeto já estão na imagem (build do estágio "test"); o Maven só baixa o
# que o Surefire/Failsafe resolvem na hora de executar (partes do provider JUnit).

set -uo pipefail

with_integration=no
case "${1:-}" in
  --with-integration) with_integration=yes ;;
  '') ;;
  *) echo "gates-runner: argumento desconhecido: $1" >&2; exit 2 ;;
esac

mvn_cmd=(./mvnw -B -ntp)
mkdir -p target/gates
rm -f target/jacoco.exec target/gates/*.rc

run_level() { # run_level <nível> <args do maven...>
  local level="$1"; shift
  printf '\n===== [gates-runner] %s: mvn %s =====\n' "$level" "$*" >&2
  "${mvn_cmd[@]}" "$@" 1>&2
  local rc=$?
  printf '%s\n' "$rc" > "target/gates/$level.rc"
  printf '===== [gates-runner] %s: código de saída %s =====\n' "$level" "$rc" >&2
}

# GATE-04: unitários (Surefire, sem a tag architecture, sem *IT).
run_level unit test -DexcludedGroups=architecture
# GATE-05: arquitetura (Surefire, só a tag architecture).
run_level architecture surefire:test -Dgroups=architecture
# GATE-06: integração (Failsafe, *IT, PostgreSQL db-test).
if [ "$with_integration" = yes ]; then
  run_level integration test-compile failsafe:integration-test failsafe:verify -DskipUnitTests=true
fi
# Cobertura (informativa): consolida o que os níveis acima executaram.
if [ -f target/jacoco.exec ]; then
  run_level coverage jacoco:report
else
  echo "[gates-runner] sem target/jacoco.exec: relatório de cobertura não gerado" >&2
  printf '1\n' > target/gates/coverage.rc
fi

# Pacote de evidências para o host (stdout).
items=(gates)
for d in surefire-reports failsafe-reports site/jacoco; do
  [ -e "target/$d" ] && items+=("$d")
done
tar -C target -cf - "${items[@]}"
