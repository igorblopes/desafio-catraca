# Catraca — Relatório do Passo 07: quality gates e estratégia de testes

> Resultados **reais** da implementação da infraestrutura de testes e dos quality gates. Este relatório **não** é avaliação independente de feature, não aprova nenhuma feature e não homologa o produto. Catálogo: [quality-gates.md](quality-gates.md) · Guia: [testing-guide.md](testing-guide.md) · Matriz: [test-strategy-matrix.md](test-strategy-matrix.md).

| Campo | Valor |
|---|---|
| Data | 2026-11-29 (UTC) |
| Repositório | https://github.com/igorblopes/desafio-catraca |
| Branch de trabalho | `chore/quality-gates` |
| Branch / commit de origem | `chore/local-harness` @ `46bd6de` (Passo 06) |
| Dependência de integração | **`chore/local-harness` ainda não está na `main`**: o PR do Passo 06 precisa ser integrado antes do PR deste passo |
| Commit validado | `6c9b2b638b60bc17d70677fec6f6ea21ac730b18` (código); o commit de documentação seguinte não altera código |
| Máquina | Windows 11 Pro, Git Bash, Docker 29.9.2, Compose 5.6.1, Node v26.13.0 (sem Java/Maven/PostgreSQL no host) |
| Status final | **PARCIALMENTE CONCLUÍDO** (ver §14) |

---

## 1. Resumo executivo

- **Estado inicial:** baseline do Passo 06 íntegra (`up.sh` → `status.sh` → `smoke.sh` 18/18 PASS → `down.sh`, 52 s). Existiam 6 testes Maven (sem banco) e os smoke tests; nenhum teste de frontend, E2E, arquitetura, integração com banco, gate unificado ou CI.
- **Estratégia:** tudo em containers e por execução isolada; o mesmo `./scripts/gates.sh` local e na CI; banco de testes `db-test` (PostgreSQL 17, `tmpfs`, rede interna) conforme ADR-011, sem Testcontainers e sem socket do Docker em container; testes só sobre o que existe; regras e cenários futuros documentados como planejados.
- **Ferramentas:** JUnit 6/AssertJ/Mockito (Spring Boot Test), Surefire/Failsafe, ArchUnit 1.5.1, JaCoCo 0.8.16, Vitest 5.1.2 + Testing Library + jsdom, Playwright 1.65.1 (imagem oficial), ShellCheck 0.11.0, GitHub Actions.
- **Gates:** 14 (GATE-01..14), perfis `full` (oficial) e `fast`.
- **Resultado:** gates completos **PASS** em clone limpo, em duas execuções simultâneas e na CI (GitHub Actions, commit `6c9b2b6`). Falhas provocadas (teste, compilação, configuração, infraestrutura, E2E, interrupção) foram detectadas com o código de saída correto e sem resíduos. A primeira execução da CI e o primeiro clone limpo **encontraram dois defeitos reais**, corrigidos e revalidados (§11.3).

## 2. Inspeção da baseline (Etapa 8.1)

| Item | Resultado |
|---|---|
| Branch / commit | `chore/local-harness` / `46bd6de`; árvore limpa |
| `chore/local-harness` integrada à `main`? | **Não** (`git merge-base --is-ancestor 46bd6de origin/main` → falso; `main` = `2ff08ba`) |
| Backend | Spring Boot 4.1.3, Java 21, Maven Wrapper; JDBC + Flyway (0 migrations) + PostgreSQL; módulos só com `package-info` (+ `shared.seed`) |
| Frontend | React 19.3.1, Vite 8.4.0, TypeScript 7.0.2, oxlint 1.94.0; sem testes |
| Testes existentes | `CatracaApplicationSmokeTest` (3), `SeedRunnerTest` (3), `tests/infrastructure/{smoke,lifecycle,isolation}.sh` |
| `./scripts/up.sh` | 0 (READY) |
| `./scripts/status.sh` | 0 |
| `./tests/infrastructure/smoke.sh` | 18 PASS, 0 FAIL |
| `./scripts/down.sh` | 0 |

## 3. Ferramentas (14.2)

| Ferramenta | Versão | Responsabilidade | Situação |
|---|---|---|---|
| JUnit Jupiter/Platform | 6.0.3 (BOM Boot 4.1.3) | testes Java | configurada, em uso |
| AssertJ, Mockito | BOM Boot | assertions, mocks | disponíveis (AssertJ em uso) |
| Spring Boot Test | 4.1.3 | contexto real, `RANDOM_PORT` | em uso (`@IntegrationTest`) |
| Maven Surefire / Failsafe | 3.5.6 | unitários+arquitetura / integração | configurados |
| `junit-platform-launcher` | BOM | dependência explícita do provider | adicionada |
| ArchUnit | 1.5.1 | testes de arquitetura | configurado (+ autotestes) |
| JaCoCo | 0.8.16 | cobertura backend | configurado (informativo) |
| PostgreSQL (`db-test`) | 17.12-alpine | banco de testes | em uso |
| Vitest / @vitest/coverage-v8 | 5.1.2 | testes e cobertura frontend | configurado |
| @testing-library/react · jest-dom · dom | 16.3.3 · 8.0.0 · 10.4.2 | testes por comportamento | configurado |
| jsdom | 31.0.1 | DOM de teste | configurado |
| Playwright (`@playwright/test` + imagem) | 1.65.1 / `v1.65.1-noble` | E2E | configurado |
| ShellCheck | 0.11.0 | análise de scripts | configurado (container) |
| `javac -Xlint:all,-processing -Werror` | JDK 21.0.13 | análise estática backend | configurado |
| tsc / oxlint | 7.0.2 / 1.94.0 | typecheck / lint | scripts adicionados |
| GitHub Actions (`checkout`, `setup-node`, `upload-artifact`) | v7 | CI | configurada e executada |
| Awaitility, REST Assured, Testcontainers, ESLint | — | — | **não adotadas** (justificativa em testing-guide.md §3) |

## 4. Quality gates (14.3)

Execução de referência: clone limpo do GitHub, commit `6c9b2b6`, execução `20261129t011312z-b31f34`, 173 s, **código 0**, `Cleanup: OK`.

| Gate | Comando | Obrigatório | Resultado | Evidência |
|---|---|---|---|---|
| GATE-01 | 12 verificações de configuração | Sim | PASS (4 s) | `logs/gate-01-config.log` |
| GATE-02 | ShellCheck `-S warning` | Sim | PASS (3 s) | `logs/gate-02-shellcheck.log` |
| GATE-03 | build `backend-tests` (`test-compile`, `-Werror`) | Sim | PASS (50 s, cache frio do clone) | `logs/gate-03-backend-build.log` |
| GATE-04 | `mvn test -DexcludedGroups=architecture` | Sim | PASS — 11 testes, 11 aprovados | `backend/surefire-reports/` |
| GATE-05 | `mvn surefire:test -Dgroups=architecture` | Sim | PASS — 27 casos: 9 aprovados, 0 falhas, 18 *skipped* PLANNED | idem |
| GATE-06 | `db-test` + Failsafe | Sim | PASS — 9 testes, 9 aprovados | `backend/failsafe-reports/` |
| GATE-07 | `npm run typecheck` | Sim | PASS (2 s) | `logs/gate-07-typecheck.log` |
| GATE-08 | `npm run lint` | Sim | PASS (1 s) | `logs/gate-08-lint.log` |
| GATE-09 | `npm run test:ci` | Sim | PASS — 2 testes, 2 aprovados | `frontend/reports/junit.xml` |
| GATE-10 | `npm run build` | Sim | PASS (2 s) | `logs/gate-10-frontend-build.log` |
| GATE-11 | `up.sh` efêmero + `smoke.sh` | Sim | PASS — 18 PASS, 0 FAIL (42 s) | `infrastructure/smoke.txt` |
| GATE-12 | `http-burst.mjs` 30 × liveness | Sim | PASS — 30 × 200 | `concurrency/http-burst-selftest.json` |
| GATE-13 | Playwright no container | Sim | PASS — 3 testes, 3 aprovados (21 s) | `e2e/reports/` |
| GATE-14 | higiene | Sim | PASS — 0 segredos versionados; 17 logs sem cartão/senha | `logs/gate-14-hygiene.log` |

Cobertura informativa: backend linhas 84,6 %, branches 100 % (JaCoCo; código de produção = `CatracaApplication`, `SeedRunner`); frontend linhas 50 % (o `main.tsx` não é exercitado pelo Vitest).

## 5. Testes automatizados (14.4)

Valores dos relatórios JUnit da execução de referência (planejados não entram):

| Conjunto | Existentes | Executados | Aprovados | Reprovados | Ignorados (*skipped*) | Bloqueados |
|---|---|---|---|---|---|---|
| Backend unitários (GATE-04) | 11 | 11 | 11 | 0 | 0 | 0 |
| Backend arquitetura (GATE-05) | 27 casos | 27 | 9 | 0 | 18 (PLANNED: módulos sem código) | 0 |
| Backend integração (GATE-06) | 9 | 9 | 9 | 0 | 0 | 0 |
| Frontend (GATE-09) | 2 | 2 | 2 | 0 | 0 | 0 |
| E2E (GATE-13) | 3 | 3 | 3 | 0 | 0 | 0 |
| **Total JUnit** | **52** | **52** | **34** | **0** | **18** | **0** |
| Smoke de infraestrutura (GATE-11) | 18 verificações | 18 | 18 | 0 | — | — |
| Rajada HTTP (GATE-12) | 30 requisições | 30 | 30 × 200 | 0 | — | — |

Tipos exercitados: unitário, componente, integração com PostgreSQL real, HTTP real (servidor em porta aleatória e via proxy Nginx), arquitetura (com prova negativa), concorrência técnica (30 transações reais disputando 5 vagas técnicas, 2 rodadas; 30 requisições HTTP simultâneas), E2E em navegador, smoke operacional. Nenhum teste de regra de negócio (não há regra implementada).

## 6. Matriz de validação dos gates (§11 do prompt)

| ID | Validação | Procedimento | Resultado esperado | Resultado real | Evidência |
|---|---|---|---|---|---|
| QG-001 | Build do backend | GATE-03 no clone limpo | imagem `test` construída, 0 avisos | **PASS** | execução `…b31f34` |
| QG-002 | Análise estática do backend | `javac -Xlint:all -Werror` no GATE-03; cenário B | aviso/erro reprova | **PASS** (B reprovou com `incompatible types`) | `scnB` `gate-03-backend-build.log` |
| QG-003 | Testes unitários existentes | GATE-04 | 11/11 | **PASS** | surefire-reports |
| QG-004 | Inicialização do contexto | `ApplicationInfrastructureIT` (contexto completo + HTTP) | sobe com banco real | **PASS** | failsafe-reports |
| QG-005 | Integração real com o banco | INFRA-IT-01..04 (PostgreSQL 17, Flyway, `READ COMMITTED`) | aprovados | **PASS** | idem |
| QG-006 | Isolamento dos dados | ISO-IT-01, `TestDatabaseGuard`, banco `tmpfs` por execução | schemas isolados; banco de dev recusado | **PASS** | idem |
| QG-007 | Testes arquiteturais aplicáveis | GATE-05 + ARCH-SELF-01..06 | regras ativas passam; violações detectadas; vazio não passa | **PASS** (18 casos PLANNED visíveis como *skipped*) | surefire-reports |
| QG-008 | Type checking do frontend | GATE-07 | 0 erros | **PASS** | log |
| QG-009 | Lint do frontend | GATE-08 | 0 achados | **PASS** | log |
| QG-010 | Testes do frontend | GATE-09 | 2/2 | **PASS** | junit.xml |
| QG-011 | Build do frontend | GATE-10 | dist gerado | **PASS** | log |
| QG-012 | Smoke tests operacionais | GATE-11 | 18 PASS | **PASS** | smoke.txt |
| QG-013 | Smoke test E2E | GATE-13 | 3/3 | **PASS** | e2e/reports |
| QG-014 | Comando único | `./scripts/gates.sh` | executa os 14 gates | **PASS** | summary.txt |
| QG-015 | Código de saída em sucesso | clone limpo, `parA`, `parB`, CI | 0 | **PASS** (0 nos quatro) | results |
| QG-016 | Código de saída em falha | cenários A, B, C, E | ≠ 0 | **PASS** (1) | §7 |
| QG-017 | Detecção de teste reprovado | cenário A | GATE-04 FAIL | **PASS** | §7 |
| QG-018 | Detecção de build inválido | cenário B | GATE-03 FAIL, 04/05 BLOCKED | **PASS** | §7 |
| QG-019 | Tratamento de impedimentos | cenários C2, D1, D2 | 2 / 3 / 3, sem espera indefinida | **PASS** | §7 |
| QG-020 | Produção de evidências | todas as execuções | summary.txt/json, logs, JUnit, cobertura, traces | **PASS** (E: screenshot, trace, vídeo e `error-context.md` por teste falho) | artifacts |
| QG-021 | Encerramento dos recursos | sucesso, A, B, C, D2, E, interrupção, paralelas | 0 containers/redes/volumes/imagens da execução | **PASS** (`Cleanup: OK` e contagem externa = 0 em todas) | §8 |
| QG-022 | Isolamento entre execuções | `parA` ∥ `parB` + ambiente interativo ativo | ambos PASS; interativo intacto | **PASS** | §8 |
| QG-023 | Execução a partir de clone limpo | `git clone` do GitHub → `gates.sh` | 0 | **PASS** | §9 |
| QG-024 | Sem runtimes adicionais no host | host sem Java/Maven/PostgreSQL/navegador | gates completos | **PASS** | §9 |
| QG-025 | Pipeline de CI | push → GitHub Actions | workflow verde com artefatos | **PASS** em `6c9b2b6` (a 1ª execução, `14b1bec`, falhou por defeito real) | §10 |
| QG-026 | Documentação operacional | README, testing-guide, quality-gates | presentes | **PASS** | docs |
| QG-027 | Matriz de testes futuros | test-strategy-matrix.md | 144 itens, 101+6+26 AC, 58 XAC | **PASS** (verificação por script) | matriz §6 |

## 7. Comportamento diante de falhas (14.5)

Cada cenário rodou num **clone descartável** do commit `6c9b2b6` (alteração não commitada), fora da pasta de trabalho; nenhuma alteração intencional chegou ao repositório.

| Cenário | Falha introduzida | Resultado do gate | Código de saída | Evidência |
|---|---|---|---|---|
| A — teste reprovado | `DeliberateFailureTest` com `assertThat(1+1).isEqualTo(3)` (perfil fast) | GATE-04 **FAIL** "12 testes, 11 aprovados, 1 falha"; demais PASS | **1** | surefire `DeliberateFailureTest.txt` |
| B — erro de compilação | `int value = "não é um número";` em `shared/Broken.java` | GATE-03 **FAIL** (`incompatible types`); GATE-04/05 **BLOCKED** | **1** | `gate-03-backend-build.log` |
| C — configuração inválida | `image: [quebrado` no `docker-compose.yml` | GATE-01 **FAIL** (4 verificações: config, db-port, perfil, portas) | **1** | `gate-01-config.log` |
| C2 — parâmetro inválido | `CATRACA_GATES_DB_WAIT=abc` | rejeitado antes de criar recursos | **2** | `scnC2.log` |
| D1 — Docker indisponível | `DOCKER_HOST=tcp://127.0.0.1:9` | todos **BLOCKED** "docker-daemon(inacessível)" em 4 s | **3** | `prereq.log` |
| D2 — banco de testes indisponível | health check do `db-test` sempre falha; `CATRACA_GATES_DB_WAIT=20` (perfil full) | GATE-06 **BLOCKED** após 21 s; os outros 13 PASS; nada "aprovado" sem rodar | **3** | `gate-06-db-test.log` |
| E — E2E reprovado | título esperado alterado para "Catraca (falha proposital E)" | GATE-13 **FAIL** "3 testes, 1 aprovado, 2 falhas" | **1** | `e2e/reports/test-results/*/{test-failed-1.png,trace.zip,video.webm}` |
| Interrupção | `SIGTERM` 70 s após o início, durante a subida do ambiente efêmero (containers `starting`) | GATE-01..10 PASS, GATE-11..14 **NOT_RUN** "execução interrompida" | **130** | `scnI.log`, `Cleanup: OK` |
| Timeout | coberto por D2 (prazo do `db-test`) | sem espera indefinida | 3 | idem |

Depois dos cenários, os gates completos foram reexecutados sobre a baseline válida (`parA`, `parB`: PASS) e `git status` da pasta de trabalho não contém nenhum arquivo de falha proposital.

## 8. Infraestrutura de testes (14.6)

| Item | Resultado |
|---|---|
| Ambiente | Windows 11 + Git Bash + Docker Desktop (local); Ubuntu 24.04 (CI) |
| Banco de testes | `db-test` PostgreSQL 17.12, `tmpfs`, rede `internal`, sem porta, credenciais locais descartáveis; `TestDatabaseGuard` recusa outro host |
| Isolamento | projetos `catraca-gates-<id>-t` e `catraca-gates-<id>`, imagens `catraca-gates/*:<execução>`, rótulo `br.com.catraca.gates.run`, porta aleatória em 127.0.0.1 |
| Execução paralela | `parA` (`gates-c1be0e`, porta 21440) e `parB` (`gates-49abde`, porta 26952) simultâneas, 136 s, **ambas 0** |
| Ambiente interativo | `catraca-desafio-catraca` ficou `healthy` durante as 10 execuções da rodada 2 (~20 min) e `status.sh` = 0 no fim |
| Encerramento | após **todas** as execuções: 0 containers com o rótulo, 0 containers/redes/volumes `catraca-gates-*`, 0 imagens `catraca-gates*` |
| Clone limpo | §9 |

## 9. Clone limpo (Etapa 8.30)

| Campo | Valor |
|---|---|
| Origem | `git clone --branch chore/quality-gates https://github.com/igorblopes/desafio-catraca.git` (diretório temporário novo) |
| Commit | `6c9b2b638b60bc17d70677fec6f6ea21ac730b18` |
| Copiado da pasta de trabalho | nada (sem `.env`, `node_modules`, `target`, `dist`) |
| Comando | `bash scripts/gates.sh` |
| Resultado | **PASS — BASELINE ATUAL**, código **0**, 173 s, `Cleanup: OK` |
| Evidências | `artifacts/quality-gates/20261129t011312z-b31f34/` (no clone) |
| Limitações | **não** é máquina nova: imagens base (Temurin, Node, PostgreSQL, Playwright, ShellCheck) e camadas de build já estavam no cache do Docker desta máquina; nenhuma limpeza global foi feita. A CI (máquina nova a cada execução) cobre o caso de cache vazio |

## 10. Integração contínua (14.7)

| Item | Valor |
|---|---|
| Workflow | `.github/workflows/ci.yml`, job `quality gates (full)` |
| Eventos | `pull_request` → `main`; `push` em todas as branches; `workflow_dispatch` |
| Execução 1 | https://github.com/igorblopes/desafio-catraca/actions/runs/46209566529 — commit `14b1bec` — **failure** (passo "Quality gates" ≠ 0; defeito real, §11.3) |
| Execução 2 | https://github.com/igorblopes/desafio-catraca/actions/runs/46210104938 — commit `6c9b2b6` — **success** (~3 min); artefato `quality-gates-46210104938-1` (522 KB) publicado |
| Falha obrigatória bloqueia? | Sim: a execução 1 terminou em `failure` |
| Pendências | proteção da `main` com o check obrigatório (exige acesso administrativo, §12); o resultado da CI do commit de documentação fica registrado no PR |

Os resultados acima foram lidos pela API pública do GitHub (`/actions/runs`, `/jobs`, `/artifacts`); os logs detalhados da CI exigem login e não foram lidos.

## 11. Decisões, divergências e achados (14.11)

### 11.1 Decisões complementares

| ID | Decisão | Justificativa |
|---|---|---|
| DEC-P07-01 | Banco de testes = serviço `db-test` do Compose, não Testcontainers | ADR-011; sem socket do Docker em container; funciona igual no Windows, Linux e CI |
| DEC-P07-02 | Testes do backend no estágio `test` do `backend/Dockerfile`, executados por `gates-runner.sh`; container com rede `egress` só para o Maven | sem Java no host; `go-offline` não baixa o provider JUnit (testado: modo offline falhou) |
| DEC-P07-03 | 14 gates numerados (GATE-01..14) mapeados para G1–G7 do ADR-011 (§11.2) | granularidade para diagnóstico |
| DEC-P07-04 | Cobertura sem limite mínimo | o desafio não define; scaffold sem regras |
| DEC-P07-05 | Análise estática do backend = `javac -Xlint:all,-processing -Werror` | nenhuma ferramenta extra aprovada nos ADRs |
| DEC-P07-06 | ArchUnit como biblioteca + JUnit; regras sem escopo abortadas como PLANNED; `package-info` não conta | evita regra "aprovada" sem classes |
| DEC-P07-07 | CI também em `push` de qualquer branch | feedback para implementador e avaliador antes do PR |
| DEC-P07-08 | `oxlint --deny-warnings` | lint verificativo sem rebaixar avisos |
| DEC-P07-09 | `lifecycle.sh` e `isolation.sh` fora dos gates (complementares) | testam o harness do P06, já validado, e são lentos |
| DEC-P07-10 | Testes HTTP com `java.net.http.HttpClient` | evita dependência (REST Assured) |
| DEC-P07-11 | E2E em `tests/e2e` com `package.json` próprio | versão do pacote = versão da imagem Playwright |
| DEC-P07-12 | Ambiente efêmero dos E2E sobe com o próprio `up.sh` (tempos oficiais) | mesmo caminho do avaliador; sem segunda definição do ambiente |

### 11.2 Divergências registradas (documentos anteriores não foram alterados)

| ID | Divergência | Documentos | Impacto | Resolução proposta |
|---|---|---|---|---|
| DIV-P07-01 | ADR-011/testing-strategy chamam os gates de G1–G7; a implementação usa GATE-01..14 | ADR-011, testing-strategy §9 | nomenclatura | mapa: G1 = 03, 07, 10; G2 = 04, 05; G3 = 06; G4 = planejado; G5 = 13; G6 = 11 (+ seed com F01); G7 = 14 (+ 01, 02). Atualizar o ADR quando for aceito |
| DIV-P07-02 | infrastructure-report §14.2 pedia projeto de gates "sem portas publicadas"; o GATE-11 publica uma porta aleatória em 127.0.0.1 | infrastructure-report | mínimo (só loopback, porta única por execução) | manter: reutiliza `up.sh`/`smoke.sh` sem alterá-los |
| DIV-P07-03 | O prompt cita ESLint e `compose.yaml`; o repositório usa oxlint (P05) e `docker-compose.yml` | conventions.md | nenhum | mantidos os do repositório |
| DIV-P07-04 | testing-strategy §6.1 cita Awaitility | testing-strategy | nenhum | entra com o primeiro teste assíncrono (F03) |
| DIV-P07-05 | FND plan prevê `npm run gates -- --only=G2,G3` | FND plan §13 | nome de opção | substituído por `--profile fast`; testes específicos pelo comando do testing-guide §23 |
| DIV-P07-06 | Brief original indisponível; ADRs `Proposed` | todos | literais e tempos podem mudar | já registrado nos passos anteriores |

### 11.3 Achados durante a validação

| Achado | Como apareceu | Correção | Verificação |
|---|---|---|---|
| Fixture `architecture/fixtures/unknown/reports/` ignorada pelo `.gitignore` (`reports/`) → ausente em clones; ARCH-SELF-04 falhava | CI execução 1 e primeiro clone limpo (GATE-05 FAIL) | fixture movida para `billing/`; **GATE-01 passou a reprovar código-fonte ignorado pelo Git** | clone limpo e CI execução 2 PASS |
| `skipTests` do Surefire configurado por propriedade anulava `-DskipTests` → o build da imagem `api` rodava a suíte de testes | GATE-11 FAIL no clone (build do `api` falhou junto com o achado acima) | propriedades removidas; integração usa os goals do Failsafe direto | idem |
| `package-info.class` dos módulos vazios fazia as regras ArchUnit "passarem" sem código | inspeção do primeiro relatório (21 casos aprovados, 0 *skipped*) | filtro de `package-info` + autoteste ARCH-SELF-06 | 18 casos agora PLANNED |
| ShellCheck: variável morta `idb` em `tests/infrastructure/isolation.sh`; variáveis de biblioteca em `common.sh` | GATE-02 na primeira execução | variável removida; `disable=SC2034` comentado nas variáveis lidas por quem faz `source` | GATE-02 PASS |
| Modo executável: `scripts/lib/common.sh` é biblioteca (sem shebang) | GATE-01 na primeira execução | a regra passou a exigir 100755 só de arquivos com shebang | GATE-01 PASS |

### 11.4 Suposições, riscos e limitações

- **Suposições:** Node LTS no host é permitido para relatórios e `http-burst.mjs` (requisito explícito do ambiente oficial); acesso ao Maven Central durante os gates é aceitável.
- **Riscos:** imagem do Playwright grande no primeiro uso (CI ~3 min com cache vazio); flakiness futura dos testes de concorrência (mitigação ADR-011: barreira de largada e repetição); corrida pequena na escolha da porta do GATE-11.
- **Limitações:** sem macOS nem WSL testados; gates CONC/ASYNC/G6-com-dados não existem; ADR-011 `Proposed`; proteção da `main` não configurada.
- **Impedimentos:** sem `gh` e sem sessão do GitHub no navegador do app → PR não aberto e proteção da `main` não configurada.

## 12. Proteção da `main` (Etapa 8.26)

| Nível | Situação |
|---|---|
| Documentada | Sim ([git-workflow.md](git-workflow.md); recomendação em [quality-gates.md §9.1](quality-gates.md#91-proteção-da-main)) |
| Configurada | **Não** — pendência humana (acesso administrativo ao repositório) |
| Validada | Não |

Recomendação para o Igor, **depois** que o workflow `ci` passar na `main`: Settings → Branches → regra para `main`: exigir PR, exigir o status check `quality gates (full)`, bloquear force push e exclusão; sem aprovação obrigatória de revisor.

## 13. Versionamento (14.10)

| Commit | Mensagem |
|---|---|
| `ee8ce5d` | test: configure backend unit, architecture and integration testing |
| `9a3c137` | test: configure frontend testing infrastructure |
| `99b3676` | test: configure end-to-end testing with Playwright in a container |
| `f260f90` | test: add HTTP burst utility for concurrency scenarios |
| `ec9bdaf` | chore: implement unified quality gates command |
| `14b1bec` | ci: run the quality gates on GitHub Actions |
| `6c9b2b6` | fix: keep architecture fixtures versioned and -DskipTests effective |
| (seguinte) | docs: document testing strategy, quality gates and Passo 07 report |

Branch publicada: `origin/chore/quality-gates`. PR: **não aberto** (sem `gh`); corpo preparado fora do repositório. Situação da `main`: `2ff08ba` (Passo 05); **integrar primeiro `chore/local-harness` (Passo 06) e depois `chore/quality-gates`**, ambos por merge commit. Este PR não é entrega de wave de features.

## 14. Resultado final (14.12)

### 14.1 Critérios de aceite desta tarefa

| Grupo | Critério | Resultado |
|---|---|---|
| Estratégia | estratégia global documentada | ✅ testing-guide §2 |
| | ferramentas respeitam a arquitetura | ✅ ADR-002/011 (DIV-P07-03/04) |
| | organização dos testes definida | ✅ §4 |
| | convenções documentadas | ✅ §5 |
| | estratégia de fixtures definida | ✅ §16 |
| | testes futuros mapeados por feature | ✅ matriz (144 itens) |
| Backend | testes unitários configurados | ✅ |
| | integração configurada | ✅ |
| | build validado | ✅ |
| | testes reais existentes executados | ✅ 47 casos |
| | banco de testes com a tecnologia adequada | ✅ PostgreSQL 17 |
| | conectividade real comprovada | ✅ INFRA-IT-01..05 |
| | verificações arquiteturais configuradas | ✅ (4 regras; 3 com escopo PLANNED) |
| Frontend | infraestrutura de testes | ✅ |
| | type checking | ✅ |
| | lint | ✅ |
| | testes reais executados | ✅ 2 |
| | build validado | ✅ |
| | infraestrutura E2E | ✅ |
| | smoke E2E real executado | ✅ 3 |
| Concorrência e assíncrono | estratégia de concorrência documentada | ✅ §12 |
| | cenário oficial 30 × 5 preservado | ✅ |
| | repetição em dois eventos novos prevista | ✅ |
| | persistência real | ✅ (utilitário validado contra PostgreSQL) |
| | estratégia assíncrona documentada | ✅ §13 |
| | intervalos oficiais preservados | ✅ (GATE-01 confere) |
| | rápido × padrão separados | ✅ |
| | respostas tardias (45 s) previstas | ✅ |
| | nada futuro declarado aprovado | ✅ |
| Integração e rastreabilidade | cross-feature analisado | ✅ 58 XAC |
| | testes futuros associados ao PRD | ✅ |
| | itens de contrato com cenários | ✅ 144/144 |
| | momento de implementação/avaliação | ✅ |
| | nenhum critério descartado | ✅ |
| Quality gates | comando unificado | ✅ |
| | testes reais | ✅ |
| | todas as verificações obrigatórias disponíveis | ✅ |
| | aprovação = 0 | ✅ |
| | falhas ≠ 0 | ✅ |
| | impedimentos ≠ sucesso | ✅ (3) |
| | ignorados não aparecem como aprovados | ✅ (contados como *skipped*) |
| | resultados registrados | ✅ |
| | evidências produzidas | ✅ |
| | comportamento em falha comprovado | ✅ |
| Isolamento | ambientes isolados | ✅ |
| | ambiente de dev intacto | ✅ |
| | cleanup implementado | ✅ |
| | execuções paralelas verificadas | ✅ |
| | clone limpo | ✅ |
| | sem runtime adicional no host | ✅ |
| | sem credencial real | ✅ |
| CI | pipeline configurada | ✅ |
| | reutiliza o comando oficial | ✅ |
| | falha obrigatória reprova o workflow | ✅ (execução 1) |
| | resultados disponibilizados | ✅ artefato |
| | execução remota validada | ✅ execução 2 |
| Documentação e entrega | README atualizado | ✅ |
| | guia de testes | ✅ |
| | catálogo de gates | ✅ |
| | matriz de testes | ✅ |
| | relatório | ✅ |
| | commits registrados | ✅ |
| | situação da integração documentada | ✅ §13 |
| | handoff do Passo 08 | ✅ §15 |
| Escopo | nenhuma funcionalidade de negócio | ✅ |
| | nenhum requisito alterado | ✅ |
| | nenhum teste fictício como evidência | ✅ |
| | nenhuma avaliação simulada | ✅ |
| | nenhuma feature concluída | ✅ |
| | nenhuma falha mascarada | ✅ |

### 14.2 Classificação

**PARCIALMENTE CONCLUÍDO.** Todos os critérios desta etapa foram atendidos e validados dentro da baseline, mas a entrega depende de ações fora do alcance desta execução: (1) o PR do Passo 06 ainda não foi integrado e é pré-requisito deste; (2) o PR deste passo não foi aberto (sem `gh`/sessão no GitHub); (3) a proteção da `main` com o check obrigatório não foi configurada; (4) os ADRs seguem `Proposed` e o brief original nunca esteve disponível. Conclusão desta etapa **não** significa regras de negócio implementadas, avaliações independentes realizadas nem produto homologado.

## 15. Handoff para o Passo 08 — Governança dos agentes e estado do projeto

> Autossuficiente: com este bloco, [quality-gates.md](quality-gates.md), [testing-guide.md](testing-guide.md), [test-strategy-matrix.md](test-strategy-matrix.md), [local-environment.md](local-environment.md) e [git-workflow.md](git-workflow.md), o Passo 08 não depende do histórico desta sessão.

| Item | Valor |
|---|---|
| Repositório | https://github.com/igorblopes/desafio-catraca |
| Branch / commit de referência | `chore/quality-gates` @ `6c9b2b6` (código) + commit de documentação; depende de `chore/local-harness` (P06) |
| Stack | Java 21, Spring Boot 4.1.3 (JDBC, Flyway, Actuator), Maven Wrapper; React 19.3.1, TS 7.0.2, Vite 8.4.0, oxlint; PostgreSQL 17.12; Docker Compose |
| Ferramentas de teste | JUnit 6, AssertJ, Mockito, Spring Boot Test, ArchUnit 1.5.1, JaCoCo, Vitest 5.1.2 + RTL, Playwright 1.65.1, ShellCheck, `http-burst.mjs` |
| Subida / encerramento | `./scripts/up.sh` / `./scripts/down.sh` (`reset.sh --yes` apaga dados) |
| Gates | `./scripts/gates.sh` (full, oficial) · `npm run gates:fast` |
| Perfis | full, fast (homologação = contrato HML, independente) |
| Gates disponíveis | GATE-01..14 ([quality-gates.md §2](quality-gates.md#2-catálogo-dos-gates)); planejados: CONC, ASYNC, G6 com seed |
| Testes existentes | 52 casos JUnit (34 aprovados, 18 PLANNED *skipped*), 18 smoke, 1 rajada HTTP |
| Testes planejados | 144 itens de contrato e 58 XAC na [matriz](test-strategy-matrix.md), todos PLANNED |
| Isolamento | por execução (projetos, imagens, rótulo, porta aleatória); `TestDatabaseGuard`; `IsolatedSchema` |
| Fixtures | seed ≠ fixture; sufixo único; datas relativas; centavos ([testing-guide §16](testing-guide.md#16-estratégia-de-fixtures)) |
| Concorrência | `ConcurrentExecution` (Java), `http-burst.mjs` (HTTP); oficial 30 × 5 em 2 eventos novos + verificação no banco |
| Assíncrono | polling com prazo; perfil `test` só para testes rápidos; tempos oficiais na homologação |
| Cross-feature | só com features reais integradas; contrato responsável do PRD §26 |
| Evidências | `artifacts/quality-gates/<execução>/` (não versionado; artefato da CI); avaliações formais em `docs/features/*/evaluations/` (versionadas, imutáveis) |
| Códigos de saída | 0 PASS · 1 FAIL · 2 uso · 3 impedimento · 130 interrompido |
| CI | `.github/workflows/ci.yml`; check `quality gates (full)` |
| ADRs relevantes | 001, 002, 009, 011, 012 (todos `Proposed`) |
| Riscos / impedimentos / pendências | §11.4, §12, §14.2 |

**Para o `AGENTS.md`:**

| Tema | Regra operacional |
|---|---|
| Iniciar o ambiente | `./scripts/up.sh` (em worktree: `CATRACA_ENV=<id> CATRACA_HTTP_PORT=<porta>`) |
| Encerrar | `./scripts/down.sh`; dados: `./scripts/reset.sh --yes` |
| Executar os gates | `./scripts/gates.sh` antes de pedir avaliação, abrir PR e fazer merge; `gates:fast` só durante o trabalho |
| Testes específicos | [testing-guide §23](testing-guide.md#23-diagnóstico) (Maven pela imagem `backend-tests`; Vitest no host ou container) |
| Ambientes isolados | nada a configurar para gates; ambiente interativo por `CATRACA_ENV` |
| Investigar falhas | `artifacts/quality-gates/<execução>/summary.txt` → evidência do gate |
| Produzir evidências | os gates produzem; anexar `summary.json` e relatórios ao pedido de avaliação; nunca editar relatórios gerados |
| Incorporar testes | nomes `*Test`/`*IT`/`*.test.tsx`/`specs/*.spec.ts`, ID do item `CT-*` no nome; novo tipo de verificação = novo gate no mesmo PR |
| Respeitar contratos | não alterar critérios para facilitar testes; mudança só pela gestão de alterações (features/README §7) |
| Preparar a avaliação | árvore limpa, `gates.sh` = 0 no commit candidato, matriz atualizada para `IMPLEMENTED`, pedido ao avaliador em sessão separada; `VERIFIED` só pelo avaliador |
| Proibições | desabilitar/ignorar teste de outra feature; `allowEmptyShould`; `|| true` em verificação obrigatória; dados de teste no banco de desenvolvimento |
