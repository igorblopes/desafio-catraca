# Catraca — Revisão de prontidão da fundação (início da F01)

> Revisão do Passo 08 (Etapa 7.44): a fundação está pronta para iniciar a primeira feature de negócio (F01, W1)? Base: [PRD §23](../PRD.md#23-waves-de-implementação), [§30 (DoR)](../PRD.md#30-definition-of-ready), [FND plan](../features/FND-foundation/plan.md), [project-state.json](../../project-state.json). Data: 2026-11-29, commit de referência `75684cda6072ffb1a2cea2dac32df387240b1d0b` (`main`) + branch `chore/agent-governance`.

> [!NOTE]
> **Atualização de 2026-11-29 ([CHG-001](../changes/CHG-001-accept-adrs.md)):** o mantenedor aceitou ADR-001..012; **BLK-002 está resolvido** e o item "decisões arquiteturais aprovadas" da DoR passa a ✅. A conclusão não muda: a F01 continua **não apta** porque a FND não está integrada nem avaliada e BLK-001 (brief) segue aberto. O texto abaixo é o registro da revisão do Passo 08.

> [!NOTE]
> **Segunda atualização de 2026-11-29:** o brief chegou ([docs/brief.md](../brief.md)) e **BLK-001 está resolvido**. A comparação abriu **BLK-004** ([reconciliação](../product/brief-reconciliation.md)). A F01 continua não apta.

## Conclusão

> **Terceira atualização de 2026-11-29:** reconciliação aprovada e aplicada (CHG-002); BLK-004 resolvido. Restam, para a F01: concluir TASK-FND-003..007, 011 (frontend) e 012, avaliar a FND em sessão separada e integrar o PR. Sem impedimentos críticos registrados. Recomendações abertas: WSL 2 (o brief pede), Docker Desktop ligado e proteção da `main` (BLK-003).

**A F01 não está apta a iniciar.** Ela permanece `PLANNED`. A Definition of Ready não é atendida porque:

1. **A FND (W0), dependência direta da F01, não está integrada nem avaliada** (`BLOCKED`, `blockedFrom: IN_PROGRESS`). Faltam TASK-FND-003 a 007 (migrations de negócio, `Money`/`Clock`/`ApiError`, `EventLocks`, `TicketLifecycle`, `SecurityConfig` e interfaces de `identity`), a parte de frontend da TASK-FND-011 e a TASK-FND-012 (avaliação independente, PR, handoff). A F01 consome CAP-FND-001 e CAP-FND-006 ([PRD §23](../PRD.md#23-waves-de-implementação)), que ainda não existem.
2. **BLK-002 — ADRs `Proposed`.** O critério de entrada da W0 exige ADR-003/004/006/009/012 aceitos ou explicitamente assumidos; a DoR de toda feature exige "decisões arquiteturais relevantes aprovadas".
3. **BLK-001 — brief ausente.** R01, R03–R06, R08, R09 (sem texto) e os 18 passos do avaliador seguem PENDENTES; a F01 implementa autorização e isolamento, cujas regras completas dependem do brief.

O validador impede marcar a F01 como `READY` nessas condições (dependência não integrada e impedimento crítico aberto).

## Situação por área

| Área | Situação | Evidência | Pendência |
|---|---|---|---|
| Requisitos | ⚠️ Parcial | [requirements.md](../requirements.md) v0.1.0-parcial | Brief (BLK-001): texto de 7 regras, critérios oficiais, 18 passos |
| Arquitetura | ⚠️ Definida, não aprovada | [architecture.md](../architecture.md), [docs/architecture/](../architecture/) | Revisão humana |
| ADRs | ❌ Todos `Proposed` | [adrs/README.md](../adrs/README.md) | BLK-002 |
| PRD | ✅ Disponível (rascunho) | [PRD.md](../PRD.md), grafo em [dependency-graph.md](../product/dependency-graph.md), waves §23 | Revisão humana; texto do brief |
| Specs | ✅ Disponíveis (0.1.0) | `docs/features/*/spec.md` (FND, F01–F07) | Reconciliar com o brief |
| Planos | ✅ Disponíveis (0.1.0) | `docs/features/*/plan.md` | — |
| Contratos | ✅ Disponíveis (0.1.0) | `docs/features/*/contract.md` + HML | Itens que dependem do brief |
| Repositório | ✅ | Público, [github.com/igorblopes/desafio-catraca](https://github.com/igorblopes/desafio-catraca); PR #1 e #2 merged (2026-11-29) | Proteção da `main` (BLK-003) |
| Backend | ✅ Inicializado | Spring Boot 4.1.3, módulos com `package-info`, `CatracaApplication` | Código de domínio da FND (TASK-FND-003..007) |
| Frontend | ⚠️ Scaffold | React + Vite, `App.tsx` com teste | Cliente HTTP, agregador de rotas, `RequireRole` (TASK-FND-011) |
| Infraestrutura | ✅ | `docker-compose.yml` (db, api, web), [local-environment.md](local-environment.md) | — |
| Banco operacional | ✅ (validado no Passo 06/07) | GATE-06/GATE-11 verdes na CI da `main` | Não reexecutado localmente neste passo (Docker parado na máquina) |
| Migrações | ⚠️ Configuradas, vazias | Flyway ativo, `db/migration/README.md` | Migrations `V1_0NN` (TASK-FND-003) |
| Seed | ⚠️ Mecanismo pronto | `SeedRunner`/`SeedContributor` (`NO_CONTRIBUTORS`), `./scripts/seed.sh` | Dados reais da F01 (2 organizadores, 1 participante, chave) |
| Harness e comandos | ✅ | `./scripts/up.sh`, `down.sh`, `status.sh`, `logs.sh`, `seed.sh`, `reset.sh`, `db-sql.sh` | — |
| Quality gates | ✅ | `./scripts/gates.sh` GATE-01..15; [CI da `main` verde](https://github.com/igorblopes/desafio-catraca/actions/runs/46213123926/job/141191059027) em `75684cd` (GATE-01..14) | GATE-15 roda pela primeira vez na CI desta branch |
| Testes automatizados | ✅ Baseline | 52 casos JUnit (34 executados, 18 planejados), Vitest, Playwright smoke, 18 smoke de infraestrutura; 52 testes de governança | Testes de negócio entram com as features |
| Estratégia de testes | ✅ | [testing-guide.md](testing-guide.md), [test-strategy-matrix.md](test-strategy-matrix.md) | — |
| Isolamento de ambientes | ✅ | `CATRACA_ENV`, projetos efêmeros nos gates ([local-environment §17](local-environment.md#17-isolamento-de-worktrees)) | — |
| CI | ✅ | [.github/workflows/ci.yml](../../.github/workflows/ci.yml), `fetch-depth: 0` (Passo 08) | Check obrigatório na proteção da `main` (BLK-003) |
| Governança | ✅ | [AGENTS.md](../../AGENTS.md), [agent-governance.md](agent-governance.md), [project-state.json](../../project-state.json), [docs/agents/](../agents/), templates, GATE-15 | Validação real só na primeira avaliação (FND) |

## DoR da F01, item a item

| Item ([PRD §30](../PRD.md#30-definition-of-ready)) | Situação |
|---|---|
| Feature descrita, requisitos, invariantes, Provides/Consumes, dependências | ✅ |
| Regras de negócio identificadas | ⚠️ só R07, R10–R13 com texto |
| Spec, plano, contrato disponíveis | ✅ (0.1.0) |
| Critérios individuais e cross-feature definidos | ✅ |
| Decisões arquiteturais aprovadas | ❌ BLK-002 |
| Dependências obrigatórias disponíveis (FND integrada) | ❌ FND `BLOCKED` |
| Ambiente de desenvolvimento utilizável | ✅ harness e gates |
| Branch/worktree preparado | ❌ (criado só ao iniciar, por regra) |
| Ausência de impedimentos críticos | ❌ BLK-001, BLK-002 |

## O que destrava a F01

1. Mantenedor: aceitar ou assumir explicitamente os ADRs (resolve BLK-002) e decidir como seguir sem o brief ou fornecê-lo (BLK-001).
2. `state.mjs unblock FND` → `IN_PROGRESS`; concluir TASK-FND-003..007, 011 (frontend) e 012 numa branch `feature/FND-foundation`.
3. Avaliação independente da FND (CT-FND-001..014), PR, merge, `FND → COMPLETED` (ou `AWAITING_CROSS_FEATURE`).
4. `state.mjs transition F01 READY` (o validador confirma dependência integrada e ausência de impedimento crítico).
