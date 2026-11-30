# Catraca — Quality gates

> Catálogo e regras dos gates automatizados do Catraca. Comando oficial: **`./scripts/gates.sh`** (ou `npm run gates`). Implementação: [`scripts/gates.sh`](../../scripts/gates.sh). Estratégia e convenções de teste: [testing-guide.md](testing-guide.md). Resultados da implementação: [quality-gates-report.md](quality-gates-report.md).

| Campo | Valor |
|---|---|
| Versão | 0.1.0 (Passo 07, 2026-11-29) |
| Decisão de origem | [ADR-011](../adrs/ADR-011-testing-strategy.md) (`Proposed`), gates G1–G7 de [testing-strategy.md §9](../architecture/testing-strategy.md#9-quality-gates) |

---

## 1. Objetivos

1. Dar a qualquer agente um resultado **objetivo** (código de saída + evidência) sobre o estado do repositório, igual na máquina local e na CI.
2. Detectar regressões entre features antes da avaliação independente e do merge.
3. Rodar com o mínimo do ambiente oficial (Linux/macOS, Docker, Git, Node LTS), sem Java, Maven, PostgreSQL nem navegadores no host.
4. Nunca tocar o ambiente interativo do desenvolvedor nem o de outra worktree.

### 1.1 Três condições que não se confundem

| Condição | Significa | Quem comprova |
|---|---|---|
| **Gate aprovado** | As verificações automatizadas obrigatórias **executadas** obtiveram sucesso | `./scripts/gates.sh` (código 0) |
| **Feature aprovada** | O avaliador independente comprovou **todos** os itens obrigatórios do contrato da feature | relatório `EVAL-*` imutável |
| **Produto homologado** | O fluxo oficial do avaliador foi aprovado **integralmente na `main`** | contrato HML |

Gate verde é condição para pedir a avaliação, não a substitui.

## 2. Catálogo dos gates

Estados usados nesta tabela: **implementado** (existe no `gates.sh`), **validado** (executado com sucesso e com falha provocada, ver relatório), **planejado** (depende de feature), **não aplicável**.

| ID | Objetivo | Comando executado | Pré-requisitos | Depende de | Resultado esperado | Falha quando | Evidência | Tempo limite | Obrigatório | Perfis | Estado |
|---|---|---|---|---|---|---|---|---|---|---|---|
| GATE-01 | Integridade de configuração, scripts e Compose | 13 verificações no host: arquivos obrigatórios; `docker compose config` (principal, `db-port`, gates) **ignorando `.env` local**; subida padrão com `default,seed` e gateway `simulated`; só `web` publica porta, em 127.0.0.1; tempos oficiais no `application.yml`; `bash -n` (exceto evidências commitadas de avaliação, [CHG-006](../changes/CHG-006-gate01-evidence-syntax.md)); modo 100755 no Git para scripts com shebang; LF; `node --check`; nenhum código-fonte escondido pelo `.gitignore` | Docker, Git, Node | — | todas OK | qualquer verificação falha | `logs/gate-01-config.log` | — (comandos curtos) | Sim | full, fast | validado |
| GATE-02 | Análise estática dos shell scripts | ShellCheck 0.11.0 em container sem rede, `-x -S warning`, sobre todos os `*.sh` do repositório | Docker | — | 0 achados de severidade ≥ warning | achado ou erro | `logs/gate-02-shellcheck.log` | 300 s | Sim | full, fast | validado |
| GATE-03 | Build e análise estática do backend | `docker compose -f docker-compose.gates.yml build backend-tests` (estágio `test`: dependências + `mvn test-compile` com `-Xlint:all,-processing` e `failOnWarning`) | Docker | — | imagem construída | erro de compilação, aviso do `javac`, dependência | `logs/gate-03-backend-build.log` | 1200 s | Sim | full, fast | validado |
| GATE-04 | Testes unitários do backend | `gates-runner.sh` → `mvn test -DexcludedGroups=architecture` | GATE-03 | GATE-03 | ≥ 1 teste, 0 falhas | falha, erro, **zero testes** ou timeout | `backend/surefire-reports/` | 1800 s (backend inteiro) | Sim | full, fast | validado |
| GATE-05 | Testes de arquitetura | `mvn surefire:test -Dgroups=architecture` (ArchUnit) | GATE-03 | GATE-03 | ≥ 1 teste, 0 falhas | idem | `backend/surefire-reports/TEST-*architecture*` | idem | Sim | full, fast | validado |
| GATE-06 | Integração com PostgreSQL real | `db-test` saudável (`up --wait`, limite `CATRACA_GATES_DB_WAIT`) + `mvn test-compile failsafe:integration-test failsafe:verify` | GATE-03, `db-test` | GATE-03 | ≥ 1 teste, 0 falhas | falha, zero testes; `db-test` indisponível = **BLOCKED** | `backend/failsafe-reports/`, `logs/gate-06-db-test.log` | 120 s (banco) + backend | Sim | full | validado |
| GATE-07 | Type checking do frontend | `npm run typecheck` (`tsc -b`) em container sem rede | imagem `frontend-tests` | — | 0 erros | erro de tipo | `logs/gate-07-typecheck.log` | 600 s | Sim | full, fast | validado |
| GATE-08 | Lint do frontend | `npm run lint` (`oxlint --deny-warnings`) | idem | — | 0 erros e 0 avisos | qualquer achado | `logs/gate-08-lint.log` | 600 s | Sim | full, fast | validado |
| GATE-09 | Testes do frontend | `npm run test:ci` (Vitest + RTL + cobertura v8 + JUnit) | idem | — | ≥ 1 teste, 0 falhas | falha, zero testes | `frontend/reports/` | 600 s | Sim | full, fast | validado |
| GATE-10 | Build do frontend | `npm run build` (`tsc -b && vite build`) | idem | — | `dist/` gerado | erro | `logs/gate-10-frontend-build.log` | 600 s | Sim | full, fast | validado |
| GATE-11 | Ambiente efêmero + smoke + seed 2× | `scripts/up.sh` com `CATRACA_ENV=gates-<id>` e `CATRACA_HTTP_PUBLISH=no` (**nenhuma porta publicada**), **tempos oficiais**; `tests/infrastructure/smoke.sh` (19 verificações, de dentro da rede); `scripts/seed.sh` duas vezes comparando contagens | Docker | — | `up.sh` = 0, 19 PASS, contagens iguais | `up.sh` ≠ 0, qualquer FAIL ou linhas novas na 2ª seed | `infrastructure/smoke.txt`, `infrastructure/seed-twice.txt`, `logs/gate-11-stack-up.log` | `CATRACA_GATES_STACK_WAIT` (300 s) + 1200 s de build | Sim | full | validado |
| GATE-12 | Autoteste do utilitário de concorrência HTTP | `tests/concurrency/http-burst.mjs` num container na rede do ambiente efêmero: 30 GET simultâneos em `/actuator/health/liveness`, `--expect 200=30` | GATE-11, imagem `frontend-tests` | GATE-11 | 30 × 200 | divergência ou erro de rede | `concurrency/http-burst-selftest.json` | 120 s | Sim | full | validado |
| GATE-13 | E2E | imagem oficial do Playwright na rede `frontend` do ambiente efêmero (`E2E_BASE_URL=http://web:8080`) | GATE-11 | GATE-11 | ≥ 1 teste, 0 falhas | falha, zero testes | `e2e/reports/` (JUnit, HTML, trace/screenshot/vídeo de falha) | 1200 s (imagem) + 900 s | Sim | full | validado |
| GATE-14 | Higiene (G7) | nenhum `.env`, `*.pem`, `*.key`... versionado; logs da execução sem sequência de 16 dígitos (ids de requisição de 32 hexadecimais são neutralizados antes da busca, [CHG-005](../changes/CHG-005-hygiene-request-id.md)) nem senha de banco local; o achado traz arquivo, linha e só os 4 últimos dígitos | Git | — | 0 achados | qualquer achado | `logs/gate-14-hygiene.log` | — | Sim | full, fast | validado |
| GATE-15 | Governança (Passo 08) | `node --test tests/governance/*.test.mjs` (casos com fixtures e repositórios Git temporários); `node scripts/governance/validate-state.mjs --summary`; `node scripts/governance/check-report-immutability.mjs` (todo o histórico do HEAD) | Git, Node; **histórico completo** (CI com `fetch-depth: 0`) | — | 3 verificações OK | teste falha, estado inconsistente ou relatório commitado alterado/removido/renomeado; clone raso = **BLOCKED** | `logs/gate-15-governance.log` | 300 s por verificação | Sim | full, fast | implementado ([agent-governance.md §23](agent-governance.md#23-quality-gates)) |
| GATE-16 | Concorrência e assíncrono (G4; F03) | classes `*ConcurrencyIT` e `*AsyncIT` da mesma execução do Failsafe do GATE-06 (PostgreSQL `db-test`, threads e conexões independentes, worker real no perfil `test`), avaliadas à parte | GATE-03, db-test | GATE-06 | as duas suítes presentes, ≥ 1 teste, 0 falhas | suíte ausente, falha, zero testes | `backend/failsafe-reports/TEST-*ConcurrencyIT.xml`, `*AsyncIT.xml` | o do GATE-06 | Sim | full | implementado (F03) |
| GATE-17 | Tempos oficiais do gateway (G4; ASYNC-07; F03) | `tests/async/official-timings.mjs` na imagem de testes do frontend, na rede do ambiente efêmero (perfil padrão, sem faixas reduzidas): organizador A cria e publica um evento; o participante compra com os finais 0001, 0002, 0003, 0004, 0099 e mais cinco 0001 simultâneos e consulta cada ingresso a cada 250 ms | GATE-11 | GATE-11 | 0001/0002/outro final no estado final em 1,9–5 s; 0003/0004 em 29,9–41,5 s; resposta da compra < 1 s | qualquer limite violado, erro HTTP | `concurrency/async-07-official-timings.json` (cartões mascarados), `logs/gate-17-official-timings.log` | 180 s | Sim | full | implementado (F03) |

### 2.1 Verificações planejadas (ainda sem gate)

| Futuro gate | Conteúdo | Ativado por | Por que não existe hoje |
|---|---|---|---|
| Concorrência (G4 / CONC) | CONC-01/02 pela API de parceiros e canais misturados | F04 | não há API de parceiros (núcleo e vitrine: GATE-16 desde a F03) |
| Seed com dados (G6) | clone → `up` → `seed` 2× → contagens iguais → `down` | F01 | a seed ainda não tem contribuidores (`NO_CONTRIBUTORS`) |
| Cross-feature | XAC por wave ([matriz](test-strategy-matrix.md#5-matriz-cross-feature)) | W2–W6 | features não implementadas |
| Regras ArchUnit adicionais | escrita de `tickets` só via `TicketLifecycle*`; `FOR UPDATE` só em `events`; `web` sem `persistence` | FND/F03 | pacotes não existem |
| Harness completo (`lifecycle.sh`, `isolation.sh`) | ciclo up/down/reset e dois ambientes simultâneos | homologação (G6) | demoram vários minutos e testam o harness do Passo 06, já validado; continuam disponíveis como comandos |

**Não aplicável nesta stack:** Gradle; ESLint/Prettier (o scaffold usa oxlint e a formatação obrigatória não foi aprovada); Testcontainers (substituído por `db-test`, ADR-011); análise de Dockerfile (hadolint não aprovado nos ADRs).

## 3. Verificações obrigatórias e complementares

- **Obrigatórias:** todos os gates da tabela §2 no perfil `full`. Uma verificação obrigatória disponível nunca é pulada: só aparece como `NOT_RUN` se estiver fora do perfil pedido (`fast`) ou se a execução for interrompida.
- **Complementares (não bloqueiam):** cobertura de código (JaCoCo e v8, sem limite mínimo); `tests/infrastructure/lifecycle.sh` e `isolation.sh` (comandos do harness); casos de arquitetura `PLANNED` (aparecem como *skipped* com o motivo).
- **Avisos:** o GATE-01 registra como aviso scripts ainda não versionados (modo executável não verificável). Nenhuma outra verificação é rebaixada a aviso.

## 4. Ordem de execução

```mermaid
flowchart LR
    P[Pré-requisitos<br/>git, node, tar, docker] --> G1[GATE-01<br/>config] --> G2[GATE-02<br/>ShellCheck] --> G3[GATE-03<br/>build backend]
    G3 --> DB[(db-test)] --> G456[GATE-04/05/06<br/>backend-tests]
    G3 -. falha .-> B1[04/05/06 BLOCKED]
    G456 --> FE[imagem frontend] --> G710[GATE-07..10]
    G710 --> UP[GATE-11<br/>up.sh + smoke] --> G12[GATE-12<br/>rajada HTTP] --> G17[GATE-17<br/>tempos oficiais] --> G13[GATE-13<br/>E2E]
    UP -. falha .-> B2[12/13 BLOCKED]
    G13 --> G15[GATE-15<br/>governança] --> G14[GATE-14<br/>higiene] --> C[cleanup + resumo]

    classDef gate fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef infra fill:#F3F4F6,stroke:#6B7280,color:#1F2937
    classDef risco fill:#FEE2E2,stroke:#DC2626,color:#7F1D1D
    class G1,G2,G3,G456,G710,UP,G12,G17,G13,G14,G15 gate
    class P,DB,FE,C infra
    class B1,B2 risco
```

Gates independentes continuam rodando depois de uma falha (o resumo mostra **todas** as falhas de uma vez); só os dependentes ficam `BLOCKED`.

## 5. Comandos

| Comando | O que faz |
|---|---|
| `./scripts/gates.sh` / `npm run gates` | perfil `full` (oficial) |
| `./scripts/gates.sh --profile fast` / `npm run gates:fast` | só GATE-01..05, 07..10, 14 e 15 (sem banco, sem ambiente); o resultado diz que não substitui o `full` |
| `./scripts/gates.sh --only=G2,G3` / `npm run gates -- --only=G2,G3` | só os grupos do ADR-011 pedidos e as dependências deles (G1 = GATE-03, 07, 10; G2 = 04, 05; G3 = 06; G4 = 16, 17; G5 = 13; G6 = 11; G7 = 14); resultado marcado como parcial |
| `./scripts/gates.sh --help` | ajuda |
| `CATRACA_GATES_DB_WAIT=<s>` | espera máxima pelo `db-test` (padrão 120) |
| `CATRACA_GATES_STACK_WAIT=<s>` | espera máxima pela saúde do ambiente efêmero (padrão 300) |

Não é preciso rodar `up.sh` antes, criar `.env` nem ter credenciais.

## 6. Códigos de saída

| Código | Significado |
|---|---|
| 0 | todos os gates obrigatórios do perfil executados e aprovados, e cleanup completo |
| 1 | pelo menos um gate falhou (inclui timeout), ou o cleanup não removeu os recursos da execução |
| 2 | uso incorreto (argumento ou variável inválidos) |
| 3 | impedimento: algum gate não pôde ser executado (Docker inacessível, ferramenta ausente, `db-test` indisponível) e nenhum falhou |
| 130 | interrompido (Ctrl+C/SIGTERM); recursos da execução removidos mesmo assim |

Um gate de testes só é `PASS` com código 0 **e** pelo menos 1 teste executado **e** 0 falhas nos relatórios JUnit. Não há `|| true` em verificação obrigatória; falhas dentro de pipelines são propagadas (`set -o pipefail` e código de cada etapa).

## 7. Evidências

A última execução é copiada para `reports/latest/` (resumo por gate, grupos G1–G7 e relatórios JUnit; fora do Git).

```text
artifacts/quality-gates/<AAAAMMDDtHHMMSSz-xxxxxx>/
├── summary.txt                  # resumo legível (o mesmo impresso no terminal)
├── summary.json                 # máquina: commit, perfil, gates, contagens, cobertura, resultado, exitCode
├── logs/                        # um log por gate/etapa + cleanup.log + stack-services.log
├── backend/                     # surefire-reports/, failsafe-reports/, site/jacoco/, gates/*.rc
├── frontend/reports/            # junit.xml, coverage/
├── e2e/reports/                 # junit.xml, html/, test-results/ (trace, screenshot, vídeo de falhas)
├── concurrency/                 # http-burst-selftest.json
└── infrastructure/smoke.txt
```

`artifacts/` é ignorado pelo Git; a CI publica a pasta como artefato. Relatórios formais de avaliação (`docs/features/*/evaluations/`) são outra coisa: versionados e imutáveis, escritos pelo avaliador.

## 8. Tratamento de falhas e cleanup

| Situação | Comportamento |
|---|---|
| Gate falha | `FAIL` com motivo e evidência; os gates independentes continuam; os dependentes ficam `BLOCKED` |
| Pré-requisito ausente | todos `BLOCKED`, saída 3, sem espera |
| `db-test` não fica saudável | GATE-06 `BLOCKED` após `CATRACA_GATES_DB_WAIT` (sem espera indefinida) |
| Timeout de uma etapa | o grupo de processos da etapa é encerrado, os containers da execução são removidos e o gate é `FAIL (TIMEOUT)` |
| Ctrl+C / SIGTERM | encerra a etapa atual, faz o cleanup, marca o resto `NOT_RUN`, saída 130 |
| Sempre, no fim | `trap`: remove containers (rótulo `br.com.catraca.gates.run=<id>`), o projeto `catraca-gates-<id>-t` (`down --volumes`), o ambiente efêmero (`reset.sh --yes` com `CATRACA_ENV=gates-<id>`) e as imagens com a tag da execução; depois **confere** que não sobrou container, rede nem volume desses projetos (`Cleanup: OK/FAILED`) |

O cleanup só atua sobre recursos desta execução. Nunca roda `docker system prune`, nunca toca `catraca-<pasta>` (ambiente interativo) nem outra execução. Camadas de build e imagens base ficam no cache do Docker de propósito.

## 9. Configuração da CI

| Item | Valor |
|---|---|
| Arquivo | [`.github/workflows/ci.yml`](../../.github/workflows/ci.yml) |
| Eventos | `pull_request` para `main`; `push` em qualquer branch (inclui `main`); `workflow_dispatch` |
| Runner | `ubuntu-24.04` (Docker e Compose já instalados) + `actions/setup-node@v7` (Node 24) |
| Passo principal | `./scripts/gates.sh` (perfil `full`), **o mesmo comando local** |
| Evidências | `actions/upload-artifact@v7` com `artifacts/quality-gates/` (sempre, mesmo em falha), retenção 30 dias |
| Permissões | `contents: read`; `persist-credentials: false`; nenhum segredo |
| Concorrência | uma execução por PR/branch; push novo cancela a anterior |
| Timeout | 60 min |
| Falhas | o job falha se o `gates.sh` sair ≠ 0; não há `continue-on-error` |

Diferenças inevitáveis em relação ao local: a CI não reaproveita cache de camadas entre execuções (primeira execução mais lenta) e roda só em Linux. PRs de forks não recebem segredos (não há nenhum).

### 9.1 Proteção da `main`

| Nível | Situação |
|---|---|
| Documentada | [git-workflow.md](git-workflow.md) (Passo 05): merge por PR, sem force push, merge commit |
| Configurada | **Não.** Exige acesso administrativo ao GitHub (sem `gh` e sem sessão no navegador nesta etapa) → pendência humana |
| Recomendação | depois que o workflow `ci` tiver passado na `main`: exigir PR, exigir o status check **`quality gates (full)`**, bloquear force push e exclusão; **sem** exigência de aprovação de revisor (projeto individual) |
| Validada | Não |

## 10. Condições de aprovação

- **Antes de pedir avaliação independente:** `./scripts/gates.sh` = 0 no commit candidato, com árvore limpa (o resumo avisa quando há alterações não commitadas).
- **Antes do merge na `main`:** CI verde no PR.
- **Depois do merge:** CI verde na `main` (push).
- **Homologação:** fluxo oficial completo, independente dos gates.

## 11. Evolução por feature

1. Os testes entram nos gates **por convenção**: `*Test` (GATE-04), tag `architecture` (GATE-05), `*IT` (GATE-06), `src/**/*.test.tsx` (GATE-09), `tests/e2e/specs/*.spec.ts` (GATE-13). Não é preciso editar o `gates.sh` para isso.
2. Um tipo novo de verificação (CONC, ASYNC, seed G6) vira um gate novo no `gates.sh`, com ID sequencial, documentado aqui no mesmo PR.
3. Nenhuma feature desabilita, apaga ou marca como ignorado um teste de outra feature para integrar. Mudança legítima de comportamento exige justificativa rastreável ao PRD e ao contrato, no PR.
4. Regras ArchUnit `PLANNED` passam a valer sozinhas quando o módulo ganha código; uma feature não pode impedir isso (nada de `allowEmptyShould`).
5. Gates aprovados preparam a avaliação; não a substituem.

## 12. Limitações

> [!NOTE]
> **Passo 19 (2026-11-30):** itens abaixo escritos antes das features. Hoje existem regras de negócio testadas, CONC pela API de parceiros (`PartnerApiConcurrencyIT`, GATE-16) e o GATE-11 sobe o ambiente efêmero **sem portas publicadas** (saída do GATE-11 na execução do Passo 19). Situação atual: [as-built §20](../architecture/as-built.md#20-quality-gates).

- Cobre só a baseline: não existe regra de negócio para testar.
- CONC pela API de parceiros (F04) ainda não existe (§2.1); CONC do núcleo/vitrine e ASYNC entram com a F03 (GATE-16, GATE-17).
- Validado em Windows 11 + Git Bash (Docker Desktop) e Ubuntu (CI). macOS e WSL não foram executados nesta etapa.
- O GATE-11 publica a porta do ambiente efêmero em 127.0.0.1 (aleatória, 20000–29999) porque reutiliza o `up.sh` e o `smoke.sh` do Passo 06 sem alterá-los; há uma janela pequena entre escolher a porta e subir (o `up.sh` recusa porta ocupada).
- O container `backend-tests` acessa o Maven Central durante a execução; o `db-test` fica numa rede interna.
- ADR-011 segue `Proposed`.
