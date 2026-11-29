# Wave W4 — relatório de prontidão (Passo 12)

> Resultado da preparação da wave paralela F04 ∥ F05. Estratégia e procedimentos: [parallel-wave-04.md](parallel-wave-04.md). Este relatório registra só o que foi **verificado** em 2026-11-29; o que depende da baseline ficou BLOCKED de propósito.

| Campo | Valor |
|---|---|
| Data (UTC) | 2026-11-29 |
| Papel | Coordenação técnica da preparação da wave (Passo 12); não implementa nem avalia |
| Ferramenta | Claude Code (app desktop, Windows 11, Git Bash), Docker 29.9.2 (16 CPUs, ~15 GB) |
| `main` inspecionada | `a55a47352e5203561e63b082a4fd3c132a591b6d` (= `origin/main`) |
| Branch desta preparação | `docs/wave-4-preparation` (só documentação) |
| **Resultado** | **WAVE PARCIALMENTE PREPARADA** — aguardando a aprovação e a reconciliação da F03 para fixar a baseline |

## 1. Estado inicial

- `main` = `origin/main` = `a55a473` (merge do PR #13); árvore limpa exceto `.catraca-all.bundle` (não rastreado, não tocado).
- Nenhuma worktree além da principal; nenhuma branch `feature/F04-*` ou `feature/F05-*` local ou remota.
- `validate-state.mjs --summary` = 0: FND, F01, F02 `COMPLETED`; F03 `AWAITING_EVALUATION`; F04, F05 `PLANNED`; BLK-003 (proteção da `main`) aberto.
- `gh` não instalado: PRs conferidos pelo histórico de merges da `main`.
- Código: `partnerapi` e `checkin` só com `package-info.java` (nenhuma implementação prematura).

## 2. Features predecessoras

| Feature | Estado | Relatório mais recente | Commit integrado | Capacidades disponíveis | Pendências |
|---|---|---|---|---|---|
| F01 | `COMPLETED` | [EVAL-F01-001](../features/F01-identity/evaluations/EVAL-F01-001-20261129.md) APROVADA (`1863881`) | PR #7 → `d3fbdcf` | `CurrentActor`, `SecurityConfiguration` (cadeias `/api/partner/**` e `/api/organizer/**`), `PartnerAuthenticator` + `PartnerKeyFilter`, seed com chave de parceiro | — |
| F02 | `COMPLETED` | [EVAL-F02-001](../features/F02-events/evaluations/EVAL-F02-001-20261129.md) APROVADA (`0ba8a30`) | PR #9 → `c6d1fd7` | `EventQueries` (`listPublished`, `findPublished`, `findOwned`), `EventLocks` (`lockOwnedForShare`), `registerManagementSection` | — |
| F03 | `AWAITING_EVALUATION` | **nenhum** (pedido [REQ-F03-20261129-a366b93](../features/F03-purchases/evaluations/requests/REQ-F03-20261129-a366b93.md)) | Código na `main` pelos PRs #12 (`49f8e0d`) e #13 (`a55a473`), **sem** registro de integração no estado | `PurchaseService`/`PurchaseCommand.partner`/`PurchaseResult`, `TicketQueries.findById/findByCode/listByEvent`, `TicketView.checkedIn`; `TicketLifecycle.markCheckedIn` (FND) implementado | Avaliação independente; reconciliação do estado; `wave-3-done` |

Aprovação parcial não foi tratada como integral: a F03 conta como **não aprovada** até existir `EVAL-F03-*` com veredito aprovado para o commit avaliado.

## 3. Baseline

| Item | Valor |
|---|---|
| Candidata verificada | `a55a47352e5203561e63b082a4fd3c132a591b6d` |
| Gates completos nesse SHA | `./scripts/gates.sh` → **PASS, saída 0**, GATE-01..17 PASS (G1–G7 PASS): backend unit/IT/ArchUnit, frontend 65 testes, E2E 18, CONC/ASYNC 19 testes (GATE-16), tempos oficiais do gateway 10/10 (GATE-17), estado e imutabilidade (GATE-15). Evidência local: `artifacts/quality-gates/20261129t203409z-b905a3/` (não versionada) |
| Baseline definitiva | **Não fixada.** Falta a avaliação aprovada da F03; o SHA final mudará ao menos pelo commit de reconciliação do estado e pelo merge desta preparação, e os gates serão repetidos nele |

## 4. Validações (PAR)

| ID | Validação | Resultado esperado | Resultado real | Evidência |
|---|---|---|---|---|
| PAR-001 | Baseline identificada | SHA da `main` com F03 aprovada e integrada | **BLOCKED** — candidata `a55a473` identificada, mas F03 sem avaliação | §2, §3 |
| PAR-002 | F01 disponível | Aprovada e integrada | PASS | EVAL-F01-001; PR #7 |
| PAR-003 | F02 disponível | Aprovada e integrada | PASS | EVAL-F02-001; PR #9 |
| PAR-004 | F03 disponível | Aprovada e integrada | **BLOCKED** — código integrado, avaliação pendente | `validate-state` |
| PAR-005 | Gates da baseline | `gates.sh` = 0 no SHA da baseline | **BLOCKED** — PASS em `a55a473`, a repetir no SHA definitivo | §3 |
| PAR-006 | Dependências da F04 | Interfaces reais existem | PASS | [operacional §5](parallel-wave-04.md#5-provides-e-consumes-interfaces-reais-na-main-a55a473) |
| PAR-007 | Dependências da F05 | Interfaces reais existem | PASS | idem |
| PAR-008 | Sem dependência impeditiva F04 ↔ F05 | Só validação IC-W4 | PASS | [operacional §4](parallel-wave-04.md#4-dependências) |
| PAR-009 | Specs, planos e contratos | Presentes e coerentes | PASS (com divergências documentais §5, nenhuma impeditiva) | `docs/features/F04-*`, `F05-*` |
| PAR-010 | Contratos compartilhados identificados | Lista e política | PASS | operacional §7 |
| PAR-011 | Fronteiras definidas | Por agente | PASS | operacional §6 |
| PAR-012 | Arquivos compartilhados | Matriz | PASS | operacional §8 |
| PAR-013 | Migrations | Estratégia | PASS — nenhuma prevista; faixas `V4_*`/`V5_*` | operacional §9 |
| PAR-014 | Branch F04 | Criada da baseline | **BLOCKED** — não criada de propósito (baseline inexistente) | `git branch -a` |
| PAR-015 | Branch F05 | idem | **BLOCKED** | idem |
| PAR-016 | Worktree F04 | Disponível | **BLOCKED** | `git worktree list` |
| PAR-017 | Worktree F05 | Disponível | **BLOCKED** | idem |
| PAR-018 | Baseline comum | Mesmo SHA nas duas | **BLOCKED** | — |
| PAR-019 | Ambientes simultâneos | `up.sh` nas duas worktrees | **BLOCKED** (sem worktrees) | — |
| PAR-020 | Bancos isolados | Dados não vazam | **BLOCKED** | — |
| PAR-021 | Portas isoladas | 8084 / 8085 | **BLOCKED** — portas 8080–8099 livres em 2026-11-29 | `Get-NetTCPConnection` |
| PAR-022 | Imagens e recursos isolados | `catraca-f04-*`, `catraca-f05-*` | **BLOCKED** — mecanismo conferido no `docker-compose.yml` e `scripts/lib/common.sh` | operacional §12 |
| PAR-023 | Encerramento isolado | `down.sh` só no próprio projeto | **BLOCKED** | — |
| PAR-024 | Gates em paralelo | Duas worktrees ao mesmo tempo | **BLOCKED** | — |
| PAR-025 | Sessões independentes | Planejadas | PASS | operacional §14 |
| PAR-026 | Avaliação independente | Definida | PASS | operacional §18 |
| PAR-027 | Cross-feature | Mapeados | PASS | operacional §19 |
| PAR-028 | Comprovação do paralelismo | Definida | PASS | operacional §20, [evidence](parallel-wave-04-evidence.md) |
| PAR-029 | Integração | Definida | PASS | operacional §21 |
| PAR-030 | Estado concorrente | Definida | PASS | operacional §17 |
| PAR-031 | Handoff F04 | Disponível | PASS (rascunho; campos da baseline pendentes) | [HO F04](../handoffs/HO-20261129-wave-kickoff-F04.md) |
| PAR-032 | Handoff F05 | Disponível | PASS (rascunho; idem) | [HO F05](../handoffs/HO-20261129-wave-kickoff-F05.md) |
| PAR-033 | DoR da wave | Satisfeita | **BLOCKED** — depende de PAR-001, 004, 005, 014–024 | — |
| PAR-034 | Nenhuma implementação prematura | `partnerapi`/`checkin` vazios | PASS | só `package-info.java` |

Nenhum item foi marcado NOT_APPLICABLE. O paralelismo **não** está comprovado (só será com os PRs).

## 5. Divergências e ambiguidades encontradas

Registradas, **não** corrigidas em silêncio. Nenhuma impede o paralelismo.

| ID | Onde | Observação | Proposta |
|---|---|---|---|
| DIV-W4-01 | Integração da F03 | PRs #12 e #13 levaram o candidato `a366b93` à `main` **antes** da avaliação independente, contra [integrator.md](../agents/integrator.md). Mesmo padrão já registrado na F01 (EVAL-F01-001 §9, item 2) | Mantenedor decide como registrar o merge prévio; se EVAL-F03 reprovar, a correção entra por `fix/F03-…` e a baseline muda |
| DIV-W4-02 | Planos F04/F05 §15, PRD §24.4 | Falam em "rebase" do segundo PR; [governança §11](agent-governance.md#11-desenvolvimento-paralelo) passo 15 e [project-state-guide §6](project-state-guide.md#6-atualização-concorrente) mandam `git merge main`, e AGENTS §23 proíbe rebase de branch publicada | Seguir a governança (merge). Ajuste dos planos pela gestão de alterações, fora da wave |
| DIV-W4-03 | Plano F04 §8 | Cita `docs/project-state.md`; o estado é `project-state.json` | Idem (cosmético) |
| DIV-W4-04 | Specs F04/F05 §1 | Listam ADRs como **Proposed**; aceitos por [CHG-001](../changes/CHG-001-accept-adrs.md) | Idem (cosmético) |
| DIV-W4-05 | Spec F04 §28, [contract-traceability §6.2](../product/contract-traceability.md#62-recursos-compartilhados) | Chamam de `SecurityConfig` a classe `identity.web.SecurityConfiguration` | Idem (cosmético) |
| AMB-W4-01 | F04 `startsAt` | `PublicEventView.startsAt` é `Instant` (serializa com `Z`); CT-F04-011 exige ISO-8601 "com deslocamento explícito e igual ao `starts_at` do banco", e o brief mostra `-03:00` | Implementador da F04 decide e registra no handoff se `Z` atende; o avaliador julga pelo contrato |
| AMB-W4-02 | F04 erro 500 | `DataErrorHandler` global responde `{"error":"internal_error","message":…}`; a spec F04 §17 propõe `{"error":"internal_error"}` (fora do contrato fixo, "Sup") | Implementador da F04 decide no próprio advice; não editar o handler global |

## 6. O que falta para "WAVE PREPARADA — APTA A INICIAR"

| # | Ação | Responsável |
|---|---|---|
| 1 | Avaliação independente da F03 (`EVAL-F03-001`) aprovada para o commit avaliado | Avaliador (outra sessão) |
| 2 | Reconciliar a entrada da F03 no estado (merge já feito pelos PRs #12/#13), por PR `chore/state-…` | Integrador |
| 3 | Integrar o PR desta preparação (`docs/wave-4-preparation`) por merge commit | Integrador |
| 4 | `./scripts/gates.sh` = 0 no `HEAD` resultante `B`; tag `wave-3-done` em `B`; registrar checkpoint e `parallelWave.baseCommit`; F04 e F05 → `READY` | Integrador |
| 5 | Criar branches e worktrees a partir de `B` ([operacional §11](parallel-wave-04.md#11-worktrees)), `.env` de cada uma, subir os dois ambientes juntos, validar isolamento e encerramento isolado, rodar gates nas duas; completar PAR-014..024 e PAR-033 neste mesmo formato (relatório novo ou seção de atualização) | Coordenação da wave (retomada do Passo 12) |
| 6 | Preencher `Baseline` nos dois handoffs e atribuir F04 e F05 a sessões novas, iniciadas juntas | Mantenedor |
