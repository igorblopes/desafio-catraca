# Wave W4 — relatório de prontidão (Passo 12)

> Resultado da preparação da wave paralela F04 ∥ F05. Estratégia e procedimentos: [parallel-wave-04.md](parallel-wave-04.md). Este relatório registra só o que foi **verificado** em 2026-11-29. Primeira rodada (≈20:35 UTC): só documentação, baseline bloqueada. Segunda rodada (20:46–20:55 UTC), depois de o mantenedor aceitar a F03: branches, worktrees, ambientes e gates.

| Campo | Valor |
|---|---|
| Data (UTC) | 2026-11-29 |
| Papel | Coordenação técnica da preparação da wave (Passo 12); não implementa nem avalia |
| Ferramenta | Claude Code (app desktop, Windows 11, Git Bash), Docker 29.9.2 (16 CPUs, ~15 GB) |
| `main` inspecionada | `a55a47352e5203561e63b082a4fd3c132a591b6d` (= `origin/main`) |
| Branch desta preparação | `docs/wave-4-preparation` (só documentação) |
| Baseline | `a55a47352e5203561e63b082a4fd3c132a591b6d` (tag local `wave-3-done`) |
| **Resultado** | **WAVE PARCIALMENTE PREPARADA** — toda a preparação técnica está pronta e validada; falta só o relatório independente da F03 (em andamento) para o estado aceitar F04/F05 em `READY` |

## 1. Estado inicial

- `main` = `origin/main` = `a55a473` (merge do PR #13); árvore limpa exceto `.catraca-all.bundle` (não rastreado, não tocado).
- Nenhuma worktree além da principal; nenhuma branch `feature/F04-*` ou `feature/F05-*` local ou remota.
- `validate-state.mjs --summary` = 0: FND, F01, F02 `COMPLETED`; F03 `AWAITING_EVALUATION`; F04, F05 `PLANNED`; BLK-003 (proteção da `main`) aberto.
- `gh` não instalado: PRs conferidos pelo histórico de merges da `main`.
- Código: `partnerapi` e `checkin` só com `package-info.java` (nenhuma implementação prematura).

Segunda rodada: o mantenedor escreveu "Eu aprovo a F03. pode seguir" (2026-11-29 20:46 UTC). Nenhum `EVAL-F03-*` existe ainda em nenhuma branch do `origin`; a avaliação independente segue em outra sessão.

## 2. Features predecessoras

| Feature | Estado | Relatório mais recente | Commit integrado | Capacidades disponíveis | Pendências |
|---|---|---|---|---|---|
| F01 | `COMPLETED` | [EVAL-F01-001](../features/F01-identity/evaluations/EVAL-F01-001-20261129.md) APROVADA (`1863881`) | PR #7 → `d3fbdcf` | `CurrentActor`, `SecurityConfiguration` (cadeias `/api/partner/**` e `/api/organizer/**`), `PartnerAuthenticator` + `PartnerKeyFilter`, seed com chave de parceiro | — |
| F02 | `COMPLETED` | [EVAL-F02-001](../features/F02-events/evaluations/EVAL-F02-001-20261129.md) APROVADA (`0ba8a30`) | PR #9 → `c6d1fd7` | `EventQueries` (`listPublished`, `findPublished`, `findOwned`), `EventLocks` (`lockOwnedForShare`), `registerManagementSection` | — |
| F03 | `AWAITING_EVALUATION` (aceita pelo mantenedor) | **nenhum** (pedido [REQ-F03-20261129-a366b93](../features/F03-purchases/evaluations/requests/REQ-F03-20261129-a366b93.md)) | Código na `main` pelos PRs #12 (`49f8e0d`) e #13 (`a55a473`), **sem** registro de integração no estado | `PurchaseService`/`PurchaseCommand.partner`/`PurchaseResult`, `TicketQueries.findById/findByCode/listByEvent`, `TicketView.checkedIn`; `TicketLifecycle.markCheckedIn` (FND) implementado | Avaliação independente; reconciliação do estado; `wave-3-done` |

Aprovação parcial não foi tratada como integral: a F03 conta como **não aprovada** até existir `EVAL-F03-*` com veredito aprovado para o commit avaliado.

## 3. Baseline

| Item | Valor |
|---|---|
| SHA | `a55a47352e5203561e63b082a4fd3c132a591b6d` (= `origin/main`), tag anotada **local** `wave-3-done` (push pelo integrador depois do `EVAL-F03`) |
| Por que este SHA | É a `main` com a F03 integrada; depois do candidato `a366b93` só há docs e estado; aceito pelo mantenedor |
| Gates na `main` | `./scripts/gates.sh` → PASS, saída 0, GATE-01..17 (run local `20261129t203409z-b905a3`) |
| Gates nas worktrees, ao mesmo tempo (20:49:54–20:54:26 UTC) | F04: PASS, saída 0 (`20261129t204954z-a1d38d`); F05: PASS, saída 0 (`20261129t204954z-286c78`). Em cada uma: unit 149, IT 141, ArchUnit 27 (+8 ignorados de propósito, fixtures negativas), CONC/ASYNC 19, Vitest 65, E2E 18, tempos oficiais do gateway OK; nenhuma interferência |
| Evidências | `artifacts/quality-gates/<run>/` de cada pasta (não versionadas) |

## 4. Validações (PAR)

| ID | Validação | Resultado esperado | Resultado real | Evidência |
|---|---|---|---|---|
| PAR-001 | Baseline identificada | SHA da `main` com F03 integrada | PASS — `a55a473` (aceite do mantenedor) | §3 |
| PAR-002 | F01 disponível | Aprovada e integrada | PASS | EVAL-F01-001; PR #7 |
| PAR-003 | F02 disponível | Aprovada e integrada | PASS | EVAL-F02-001; PR #9 |
| PAR-004 | F03 disponível | Aprovada e integrada | **BLOCKED** — integrada e aceita pelo mantenedor; relatório independente pendente | `validate-state`; `git ls-tree` nas branches do `origin` |
| PAR-005 | Gates da baseline | `gates.sh` = 0 no SHA da baseline | PASS — `a55a473` e as duas worktrees | §3 |
| PAR-006 | Dependências da F04 | Interfaces reais existem | PASS | [operacional §5](parallel-wave-04.md#5-provides-e-consumes-interfaces-reais-na-main-a55a473) |
| PAR-007 | Dependências da F05 | Interfaces reais existem | PASS | idem |
| PAR-008 | Sem dependência impeditiva F04 ↔ F05 | Só validação IC-W4 | PASS | [operacional §4](parallel-wave-04.md#4-dependências) |
| PAR-009 | Specs, planos e contratos | Presentes e coerentes | PASS (com divergências documentais §5, nenhuma impeditiva) | `docs/features/F04-*`, `F05-*` |
| PAR-010 | Contratos compartilhados identificados | Lista e política | PASS | operacional §7 |
| PAR-011 | Fronteiras definidas | Por agente | PASS | operacional §6 |
| PAR-012 | Arquivos compartilhados | Matriz | PASS | operacional §8 |
| PAR-013 | Migrations | Estratégia | PASS — nenhuma prevista; faixas `V4_*`/`V5_*` | operacional §9 |
| PAR-014 | Branch F04 | Criada da baseline | PASS — `feature/F04-partner-api` @ `a55a473` (local, sem push) | `git worktree list` |
| PAR-015 | Branch F05 | idem | PASS — `feature/F05-check-in` @ `a55a473` (local, sem push) | idem |
| PAR-016 | Worktree F04 | Disponível | PASS — `D:/Projetos/Fullcycle/catraca-f04`, árvore limpa | `git -C ../catraca-f04 status` |
| PAR-017 | Worktree F05 | Disponível | PASS — `D:/Projetos/Fullcycle/catraca-f05`, árvore limpa | idem |
| PAR-018 | Baseline comum | Mesmo SHA nas duas | PASS — `rev-parse HEAD` = `a55a473…` nas duas; arquivo-sonda criado na F04 só aparece no `status` da F04 (removido) | §6 |
| PAR-019 | Ambientes simultâneos | `up.sh` nas duas worktrees | PASS — subidas paralelas, READY em 25 s cada; health, login, criar e publicar evento, cadastro, compra 0001 → `confirmed` nas duas | §6 |
| PAR-020 | Bancos isolados | Dados não vazam | PASS — cada banco só tem o próprio evento, usuário e ingresso; a vitrine de cada ambiente só lista o próprio evento | §6 |
| PAR-021 | Portas isoladas | 8084 / 8085 | PASS — `127.0.0.1:8084` e `127.0.0.1:8085`; API e banco sem porta no host | `docker ps` |
| PAR-022 | Imagens e recursos isolados | Por projeto | PASS — imagens `catraca-f04-{api,web}` e `catraca-f05-{api,web}`, volumes `catraca-f0X_db-data`, redes `catraca-f0X_{backend,frontend}` | `docker images`, `volume ls`, `network ls` |
| PAR-023 | Encerramento isolado | `down.sh` só no próprio projeto | PASS — ver §6 | §6 |
| PAR-024 | Gates em paralelo | Duas worktrees ao mesmo tempo | PASS — as duas com saída 0 no mesmo intervalo | §3 |
| PAR-025 | Sessões independentes | Planejadas | PASS | operacional §14 |
| PAR-026 | Avaliação independente | Definida | PASS | operacional §18 |
| PAR-027 | Cross-feature | Mapeados | PASS | operacional §19 |
| PAR-028 | Comprovação do paralelismo | Definida | PASS | operacional §20, [evidence](parallel-wave-04-evidence.md) |
| PAR-029 | Integração | Definida | PASS | operacional §21 |
| PAR-030 | Estado concorrente | Definida | PASS | operacional §17 |
| PAR-031 | Handoff F04 | Disponível | PASS — baseline, branch, worktree e `.env` preenchidos | [HO F04](../handoffs/HO-20261129-wave-kickoff-F04.md) |
| PAR-032 | Handoff F05 | Disponível | PASS — idem | [HO F05](../handoffs/HO-20261129-wave-kickoff-F05.md) |
| PAR-033 | DoR da wave | Satisfeita | **BLOCKED** — só por PAR-004: sem `EVAL-F03` o validador não aceita F04/F05 em `READY`/`IN_PROGRESS` | [project-state-guide](project-state-guide.md), regra 15 |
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

## 6. Ambientes e encerramento isolado

| Recurso | F04 | F05 |
|---|---|---|
| Branch | `feature/F04-partner-api` | `feature/F05-check-in` |
| Worktree | `D:/Projetos/Fullcycle/catraca-f04` | `D:/Projetos/Fullcycle/catraca-f05` |
| SHA inicial | `a55a47352e5203561e63b082a4fd3c132a591b6d` | `a55a47352e5203561e63b082a4fd3c132a591b6d` |
| `.env` (ignorado pelo Git) | `CATRACA_ENV=f04`, `CATRACA_HTTP_PORT=8084` | `CATRACA_ENV=f05`, `CATRACA_HTTP_PORT=8085` |
| Compose project | `catraca-f04` | `catraca-f05` |
| Porta web (API same-origin em `/api`) | 8084 | 8085 |
| Banco / volume | `catraca-f04-db-1` / `catraca-f04_db-data` | `catraca-f05-db-1` / `catraca-f05_db-data` |
| Subida / encerramento / gates | `./scripts/up.sh` / `./scripts/down.sh` / `./scripts/gates.sh` | idem |

Exercício (só capacidades da baseline, dados próprios por ambiente): a F04 criou "W4 isolamento f04" e o participante `w4-f04-…@catraca.test`, ingresso `confirmed`; a F05 criou "W4 isolamento f05" e `w4-f05-…`, ingresso `confirmed`. Nos dois: seed com o parceiro ativo; `/api/partner/events` sem chave → 401 `{"error":"unauthorized"}`, com chave → 404 (as rotas da F04 ainda não existem).

Encerramento isolado: (1) as duas no ar (HTTP 200, 3 containers cada); (2) `down.sh` na F04 → F04 sem resposta, 0 containers e 0 redes, volume preservado; F05 com 200 e consultável; (3) `up.sh` na F04 → 200, com o ingresso preservado; (4) `down.sh` na F05 → F05 sem resposta; F04 com 200 e `status.sh` = 0. Nenhuma limpeza global do Docker foi usada. Ao final do Passo 12 os dois ambientes ficam **parados** (dados preservados); para voltar, `./scripts/up.sh` em cada worktree.

## 7. O que falta para "WAVE PREPARADA — APTA A INICIAR"

| # | Ação | Responsável |
|---|---|---|
| 1 | `EVAL-F03-001` aprovado (avaliação em andamento) | Avaliador (outra sessão) |
| 2 | Registrar a F03 no estado (merge já feito pelos PRs #12/#13) e integrar o PR `docs/wave-4-preparation` por merge commit | Integrador |
| 3 | `git push origin wave-3-done`; checkpoint `wave-3-done` e `parallelWave.baseCommit = a55a473…`; F04 e F05 → `READY` | Integrador |
| 4 | Abrir duas sessões novas, uma em cada worktree, ao mesmo tempo, com os handoffs | Mantenedor |

Se a F03 for reprovada: a correção entra na `main` por `fix/F03-…`; as branches da W4 continuam partindo de `a55a473` e recebem a correção por `git merge main` antes do primeiro commit de implementação, com registro nos handoffs.
