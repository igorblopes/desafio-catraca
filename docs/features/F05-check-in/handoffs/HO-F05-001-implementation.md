# HO-F05-001 — Handoff de implementação de F05

> Passo 14 (W4). Este handoff **não** é avaliação: tudo abaixo são validações do implementador. A avaliação independente executa o [contrato](../contract.md) 0.2.0 (CT-F05-001..012) em sessão nova, no commit candidato. Como a F04 já está integrada na `main` que esta branch contém, o CT-F05-012 (XAC-F04-F05-001) **pode** ser executado já na avaliação individual; ver "Decisions".

## Identification

| Campo | Valor |
|---|---|
| Tipo | `implementation` (implementador → avaliador e integrador da wave) |
| Atividade | Implementação da F05 (Passo 14) |
| Papel do agente | implementador (sessão B da W4) |
| Feature / Wave | F05 — Check-in de participantes / W4 |
| Branch | `feature/F05-check-in` (publicada no primeiro commit real) |
| Worktree / ambiente | `D:/Projetos/Fullcycle/catraca-f05`, `CATRACA_ENV=f05`, porta 8085 |
| Baseline (`wave-3-done`) | `a55a47352e5203561e63b082a4fd3c132a591b6d` |
| Commit de partida da sessão | `452ce151c1f84c6212ababb4d06bc3c06c3cf81c` (`main`, merge do PR #20), alcançado por `git merge main` em **fast-forward** a partir de `a55a473` (a branch não tinha commits próprios); traz a F04 integrada (PR #18), EVAL-F04-001 (PR #19) e o fix do teste instável (PR #20) |
| Commit candidato (hash completo) | `12a191fb51745980125764a13dcfd48718b9b4f1` |
| Data (UTC) | início 2026-11-29T23:54Z; candidato 2026-11-30 |
| Ferramenta e modelo da sessão | Claude Code (thread de projeto via Remote Control na máquina do mantenedor, Windows + Git Bash), Claude Opus 5.5 |

## Objective

Entregar CAP-F05-001 (check-in autorizado, com a precedência R10 e as cinco mensagens literais, atômico e de uso único) e CAP-F05-002 (`tickets.checked_in` atualizado, lido por F04 e F07), na página de gestão do evento, para ingressos de qualquer canal. Fora do escopo (não implementado): cancelamento (F06), estornos, painel (F07), API de parceiros (F04), desfazer check-in, QR code, status `used`.

## Completed work

| Tarefa | Resultado | Evidência (validação do implementador) |
|---|---|---|
| TASK-F05-001 Partida | `git merge main` (fast-forward até `452ce15`); só a entrada da F05 mudou: `READY → IN_PROGRESS` às 23:56:26Z | `validate-state.mjs --summary` = 0; commit `0f88384` |
| TASK-F05-002 Precedência pura (CP-F05-01) | `checkin.domain.CheckInRules.decide` + `normalizeCode`; mensagens num único lugar: `checkin.api.CheckInOutcome` | `CheckInRulesTest`: 114 casos, incluindo as 90 combinações (código ausente/de outro evento/deste evento × draft/published/cancelled × 5 status × checkedIn) contra um oráculo independente e a tabela da etapa 8.29 |
| TASK-F05-003 Serviço transacional (CP-F05-02) | `checkin.application.TransactionalCheckInService` (T-10) | `CheckInServiceIT` (25): entrada única, preservação de todas as colunas exceto `checked_in`/`checked_in_at`, ocupação, minúsculas/espaços, outro evento do mesmo dono, 6 status não confirmados, 6 combinações de evento cancelado (fixture), canal `partner`, 404, participante, código inválido, transação externa recusada, **rollback** depois do UPDATE, **releitura com 0 linhas**, espera pelo cancelamento em curso |
| TASK-F05-004 Concorrência (CP-F05-03) | CONC-05 por HTTP real, uma sessão autenticada por requisição | `CheckInConcurrencyIT` (4), tabela em "Concurrency results" |
| TASK-F05-005 HTTP | `POST /api/organizer/events/{eventId}/check-ins` (`checkin.web.CheckInController` + `CheckInErrorHandler` com `assignableTypes`) | `CheckInHttpIT` (8) |
| TASK-F05-006 Seção de check-in (CP-F05-04) | `frontend/src/features/checkin/*`, registrada por `registerManagementSection` (uma linha em `App.tsx`, ver "Decisions") | `checkin.test.tsx` (15 casos) e `f05-checkin.spec.ts` (6 jornadas E2E) |
| TASK-F05-007 Validações com F01–F03 reais | compras reais 0001/0002/0003/0004 pela vitrine | `CheckInHttpIT`, `CheckInConcurrencyIT`, E2E |
| TASK-F05-008 (parte do implementador) | gates completos no candidato; handoff; pedido de avaliação | ver "Commands" |

Commits (todos reais, `git log main..feature/F05-check-in`): `0f88384` precedência · `2e20319` seção da página · `f8a4f3f` serviço e rota · `6994c41` testes de integração e concorrência · `9a57b68` E2E · `12a191f` README e evidência da wave · candidato; depois dele só o commit de handoff, pedido e estado.

Não feitas aqui (outros papéis): avaliação, PR (só preparado), merge, gates na `main`, IC-W4, `COMPLETED`.

## Relevant artifacts

| Artefato | Caminho |
|---|---|
| Contrato público | `backend/src/main/java/br/com/catraca/checkin/api/{CheckInService,CheckInResult,CheckInOutcome}.java` |
| Regras puras | `backend/src/main/java/br/com/catraca/checkin/domain/CheckInRules.java` |
| Serviço T-10 | `backend/src/main/java/br/com/catraca/checkin/application/TransactionalCheckInService.java` |
| Rota e erros | `backend/src/main/java/br/com/catraca/checkin/web/{CheckInController,CheckInErrorHandler}.java` |
| Interface | `frontend/src/features/checkin/{CheckInSection.tsx,checkinApi.ts,registerCheckInSection.ts,checkin.test.tsx}`; 1 linha em `frontend/src/App.tsx` |
| Testes backend | `backend/src/test/java/br/com/catraca/checkin/{domain/CheckInRulesTest,application/CheckInServiceIT,CheckInHttpIT,CheckInConcurrencyIT}.java` |
| E2E | `tests/e2e/specs/f05-checkin.spec.ts` |
| Documentação | README, seção "Check-in (F05)"; `docs/development/parallel-wave-04-evidence.md` §1, §2, §4 |
| Guiaram o trabalho | spec 0.2.0, plano 0.1.0, contrato 0.2.0, architecture §17, concurrency §8, ADR-004/006/007/008, parallel-wave-04 §5–§9, HO-20261129-wave-kickoff-F05 |

## Delivered capabilities

| Capacidade | Interface | Entrada / saída | Pré / pós-condições | Transação | Consumidores | Testes |
|---|---|---|---|---|---|---|
| CAP-F05-001 Registro de check-in | `checkin.api.CheckInService.checkIn(UUID eventId, String code, Actor actor)` → `Optional<CheckInResult>`; `POST /api/organizer/events/{eventId}/check-ins` | `{code}` → 200 `{outcome, message}`; vazio = 404 | ator ORGANIZER (senão `AccessDeniedException`/403), código 1–32 após `strip` (senão `IllegalArgumentException`/422), sem transação externa; pós: `checked_in=true` só em `ENTRY_ALLOWED`, status nunca muda, rejeição sem efeito | própria (REQUIRES_NEW, READ COMMITTED), lock S no evento | organizador (página de gestão) | CT-F05-001..011 → `CheckInRulesTest`, `CheckInServiceIT`, `CheckInHttpIT`, `CheckInConcurrencyIT`, `checkin.test.tsx`, E2E |
| CAP-F05-002 `checkedIn` atualizado | `tickets.checked_in` / `TicketView.checkedIn` via `TicketQueries` (já existente na FND/F03; a F05 não criou leitura nova) | — / `boolean` | muda no máximo uma vez, só de `false` para `true` | — | F04 (`GET /api/partner/tickets/{id}` mostra `checkedIn`), F07 (`status='confirmed' and checked_in` = check-ins) | `confirmedEntersOnce` (via `TicketQueries`), `realConfirmedTicketEntersOnce` (via `/api/me/tickets`), E2E CT-F05-012 (via API de parceiros) |

## Dependencies

| Consome | Interface usada | Estado |
|---|---|---|
| CAP-F01-001/002 | `CurrentActor.require(Role.ORGANIZER)` + prefixo `/api/organizer/**` (sem edição da `SecurityConfiguration`) | F01 `COMPLETED` |
| CAP-F02-003 | `EventLocks.lockOwnedForShare(eventId, organizerId)` | F02 `COMPLETED` |
| CAP-F02-005 | `registerManagementSection({ id: 'checkin', … })` | F02 `COMPLETED` |
| CAP-F03-002 | `TicketQueries.findByCode`, `findById` | F03 `COMPLETED` |
| CAP-FND-004 | `TicketLifecycle.markCheckedIn` (única escrita) | FND `COMPLETED` |
| (teste) `EventLocks.lockForUpdate`, `EventCancellation.markCancelled`, `TicketLifecycle.cancelAllForEvent/confirm/createPending` | só em testes, para reproduzir o protocolo de cancelamento e de pagamento sem implementar F06 | — |

Nenhum contrato compartilhado foi alterado; nenhuma migration (o `V1_001` já tem `checked_in`, `checked_in_at` e as constraints).

## Transaction, authorization and concurrency

- **Autorização (R13, INV-011):** prefixo `/api/organizer/**` (401 visitante, 403 participante) → `CurrentActor` (ator da sessão; `organizerId`, `status`, `checkedIn` do corpo são ignorados) → posse no `WHERE` do `lockOwnedForShare`: evento alheio, inexistente ou id malformado = 404 `not_found` **antes** de ler o ingresso, com a mesma resposta para código existente ou não.
- **T-10:** `BEGIN` (READ COMMITTED) → `SELECT … FROM events WHERE id AND organizer_id FOR SHARE` (timeout 5 s) → `findByCode(normalizado)` → precedência sobre o ingresso lido e `events.status` lido sob o lock → `UPDATE tickets SET checked_in = true, checked_in_at = now() WHERE id AND status = 'confirmed' AND NOT checked_in` → se 0 linhas, `findById` e precedência de novo (estado incoerente vira `IllegalStateException`, nunca rejeição de negócio) → `COMMIT` → só então a resposta.
- **Ordem de locks:** linha do evento (S) e depois linha do ingresso (X do UPDATE). Compra e cancelamento pegam X no evento; pagamento pega S no evento e depois X no ingresso: mesma ordem, sem ciclo.
- **Duplicidade:** o lock S é compatível entre check-ins; quem serializa é o lock da linha do ingresso. O segundo UPDATE espera o commit do primeiro e, em READ COMMITTED, reavalia o `WHERE` na versão nova (0 linhas). Nenhum lock em memória.
- **Cancelamento (R11, RISK-005):** o cancelamento da F06 (ADR-007) pega X no evento: com check-in em curso, espera; com cancelamento em curso, o check-in espera o commit e lê `cancelled` (regra 2). Provado só com as primitivas da FND em `waitsForCancellationInProgress`; a operação real é da F06 (XAC-F05-F06-001..003, XAC-M-007). Check-in feito antes do cancelamento continua registrado (`refunded` com `checked_in=true` é permitido pela constraint); não há regra nova sobre isso (OPEN-P-12 é da F06).
- **Pagamento:** o check-in não espera o gateway; se a confirmação ainda não foi commitada quando o ingresso é lido, a resposta é "Ingresso não confirmado" (ordem serial: check-in antes da confirmação). Provado em `paymentConfirmationRacesWithCheckIns` e em `pendingAndDeclined` (0003 pendente rejeitado, depois confirmado entra).
- **Observabilidade:** `checkin.result eventId ticketId organizerId outcome`, `checkin.conflict` (releitura), `authz.denied`, `checkin.error … lock_conflict` (503). O **código do ingresso nunca é logado** (libera entrada); `ticketId` só quando o ingresso é deste evento.

## Concurrency results (validação do implementador, `CheckInConcurrencyIT`, HTTP real, PostgreSQL `db-test`)

| Cenário | Operações | Entradas liberadas | Rejeições | Erros inesperados | `checked_in` final |
|---|---|---|---|---|---|
| 2 simultâneos, 1 ingresso real | 2 | 1 | 1 "Ingresso já utilizado" | 0 | true, status `confirmed`, preço e ocupação iguais |
| 10 simultâneos × 5 ingressos reais | 50 | 5 (1 por ingresso) | 45 "Ingresso já utilizado" | 0 | true nos 5 |
| 20 simultâneos (N do plano) | 20 | 1 | 19 | 0 | true |
| confirmação de pagamento + 10 check-ins, 5 rodadas | 55 | 5 (1 por rodada) | 45 "já utilizado" (em todas as rodadas a confirmação venceu a corrida) | 0 | true |

Execução local do implementador em 2026-11-30 ~10:02Z (log `conc.checkin …`), repetida no GATE-16 das execuções de gates abaixo.

## Commands executed and results

| Comando | Resultado | Código |
|---|---|---|
| `node scripts/governance/validate-state.mjs --summary` | OK, 8 features | 0 |
| `docker compose … run backend-tests ./mvnw test -Dtest=CheckInRulesTest` | 114 testes, 0 falhas | 0 |
| `docker compose … failsafe:integration-test -Dit.test="CheckIn*IT"` | 37 testes, 0 falhas (8 HTTP, 25 serviço, 4 concorrência) | 0 |
| `npx vitest run` / `npm run lint` / `npm run typecheck` (frontend) | 80/80; sem avisos; sem erros | 0 |
| `./scripts/gates.sh` em `9a57b68` | execução `20261130t100339z-a91d76`: 17/17 PASS (`PASS — BASELINE ATUAL`) — GATE-04 265/265, GATE-05 31 + 4 ignorados (PLANNED), GATE-06 198/198, GATE-09 80/80, GATE-13 24/24, GATE-16 25/25 | 0 |
| `./scripts/gates.sh` no candidato | execução `20261130t100918z-515125` (árvore limpa em `12a191f`): 17/17 PASS (`PASS — BASELINE ATUAL`) — mesmas contagens: GATE-04 265/265, GATE-05 31 + 4 ignorados, GATE-06 198/198, GATE-09 80/80, GATE-13 24/24, GATE-16 25/25 | 0 |
| Validação operacional no ambiente `f05` | `up.sh` (READY, porta 8085) → login do Organizador A e do participante da seed → evento criado e publicado → compra 0001 → `confirmed` → check-in "Entrada liberada" → repetição "Ingresso já utilizado" → `down.sh` + `up.sh` → `checked_in = t`, `checked_in_at` preenchido, `confirmed`, preço 11000 preservados → `down.sh` (0 containers do projeto `catraca-f05`; volume preservado; ambiente da F04 não tocado) | — |

## Evidence references

`artifacts/quality-gates/20261130t100339z-a91d76/` e `artifacts/quality-gates/20261130t100918z-515125/` (worktree `catraca-f05`, máquina do mantenedor; fora do Git).

## Decisions

1. **Registro da seção em `App.tsx`, não em `featureRoutes.ts`.** O plano previa "uma linha no agregador de rotas". Ao importar o registro no `featureRoutes.ts`, o teste da F02 `organizerEvents.test.tsx` ("[TS-F02-007][CT-F02-014] seção registrada aparece…") falha, porque importa o agregador e compara a lista **exata** de seções registradas. A F05 não pode editar `features/organizer-events/*` (parallel-wave-04 §8), então a linha foi para `App.tsx`, a raiz de composição usada pela aplicação real (E2E verdes). Continua sendo uma linha fora da pasta da feature. **Aviso para F06/F07:** o mesmo vale para as próximas seções; o ideal é o dono da F02 tornar aquele teste tolerante a seções de features (coordenador).
2. **Resposta HTTP só com `outcome` e `message`** (spec §20); `ticketId` fica no `CheckInResult` interno e nos logs.
3. **Ordem 422 → 404 na rota:** o código é validado antes de olhar o evento (não revela nada; mesma ordem da compra da F03).
4. **Rascunho não mostra a seção** (não vende ingressos); publicado mostra o campo; cancelado mostra "Evento cancelado" no lugar do campo (alternativa do brief, `checkin-event-cancelled`).
5. **CT-F05-012 já executável.** A F04 está na `main` contida nesta branch; o E2E `[CT-F05-012]` compra pela API de parceiros, faz o check-in pela página e lê `checkedIn=true` pela API. É validação do implementador; o contrato diz que o momento é o IC-W4, e cabe ao avaliador decidir se executa o item já na avaliação individual.
6. **Evento cancelado no E2E** é simulado só na resposta do GET do evento (`page.route`), porque não existe F06 e o container do Playwright não acessa o banco. A regra no backend é provada com fixture SQL em `CheckInServiceIT`/`CheckInHttpIT`; o avaliador usa a fixture SQL do contrato.

## Shared files changed (vs. `main`)

`frontend/src/App.tsx` (1 linha de import), `README.md` (nova seção "Check-in (F05)"), `project-state.json` (só a entrada F05, via `state.mjs`), `docs/development/parallel-wave-04-evidence.md` (fatos da F05 e do paralelismo, a pedido do coordenador). Nada em `tickets.*`, `events.*`, `identity.*`, `SecurityConfiguration`, migrations, gates, `features/organizer-events/*` ou arquivos da F04.

## Traceability

| Regra | Critério | Item | Teste do implementador | Situação |
|---|---|---|---|---|
| R10 | AC-F05-001, XAC-F03-F05-003 | CT-F05-001 | `confirmedEntersOnce`, `realConfirmedTicketEntersOnce`, E2E CT-F05-001 | verde (implementador) |
| R10 | AC-F05-002 | CT-F05-002 | `unknownCode` (IT e HTTP), `normalizesCode`, E2E | verde |
| R10 | AC-F05-003, XAC-F02-F05-001, XAC-F03-F05-004 | CT-F05-003 | `ticketOfAnotherEvent*`, E2E CT-F05-003 | verde |
| R10, R11 | AC-F05-004 | CT-F05-004 | `cancelledEvent` (6), `cancelledEventFixture` | verde (fixture) |
| R10 | AC-F05-005/006, XAC-F03-F05-001/002 | CT-F05-005 | `notConfirmed` (6), `pendingAndDeclined`, E2E | verde |
| R10 | AC-F05-007 | CT-F05-006 | 2ª chamada dos testes de entrada; concorrência | verde |
| R10 | AC-F05-008 | CT-F05-007 | `CheckInRulesTest` (90 + 13), `cancelledEventStillChecksMembershipFirst` | verde |
| R10 | AC-F05-009, XAC-F03-F05-005, XAC-FND-F05-001 | CT-F05-008 | `CheckInConcurrencyIT` | verde |
| R13 | AC-F05-010/011, XAC-F01-F05-001 | CT-F05-009 | `isolation`, `bodyCannotChooseTheActor`, `foreignOrMissingEventIsEmpty`, `participantIsDenied`, E2E | verde |
| R10 | AC-F05-012 | CT-F05-010 | comparação de linha antes/depois em todos os ITs de rejeição; `rollbackOnFailureAfterTheUpdate` | verde |
| R10 | AC-F05-013 | CT-F05-011 | `checkin.test.tsx`, E2E | verde (cancelado: rede simulada) |
| R10 | XAC-F04-F05-001 | CT-F05-012 | E2E CT-F05-012 | verde no implementador; momento oficial IC-W4 |
| — | XAC-F05-F06-001..003, XAC-M-007 | contrato da F06 | preparação: `waitsForCancellationInProgress` | **pendente F06 (W5)** |
| R12 | XAC-F05-F07-001, XAC-M-004 | contrato da F07 | dados prontos: `status='confirmed' and checked_in` | **pendente F07 (W6)** |

## Known limitations

- Evento cancelado só existe por fixture até a F06; a interface do evento cancelado foi verificada no E2E com o status trocado na rede.
- Na corrida pagamento × check-in, as 5 rodadas terminaram com a confirmação primeiro; o caminho "check-in antes da confirmação" é coberto de forma determinística (`pendingAndDeclined`, `paymentConfirmationRacesWithCheckIns` verifica que qualquer ordem observada é serial válida).
- Rate limiting do check-in e máscara de código em logs de outras features não estão no escopo.

## Parallelism (W4)

A condição `first(F05) < last(F04)` **não se cumpre**: o primeiro commit da F05 (`0f88384`, 23:58:23Z de 2026-11-29) é posterior ao último commit da branch da F04 (`78d5cd3`, 22:19:25Z) e ao merge do PR #18 (22:31:52Z). Fatos e alerta sobre o `check-parallelism --range` em `docs/development/parallel-wave-04-evidence.md` §4. Nenhuma data foi alterada e nenhum commit artificial foi criado. Decisão do mantenedor/integrador.

## Blockers

Nenhum `BLK-*` novo. BLK-003 (proteção da `main`) é do projeto.

## Remaining work

Avaliação independente (CT-F05-001..011; CT-F05-012 conforme decisão do avaliador), PR da F05 (a abrir com autorização do mantenedor), integração, IC-W4, tratamento da prova de paralelismo.

## Next action

Avaliador em sessão nova (≠ esta): avaliar a F05 no commit `12a191fb51745980125764a13dcfd48718b9b4f1` pelo pacote `docs/features/F05-check-in/evaluations/requests/REQ-F05-20261130-12a191f.md`, em worktree detached com `CATRACA_ENV=eval-f05`.
