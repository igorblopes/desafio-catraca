# HO-F06-001 — Handoff de implementação de F06

> Passo 16 (W5). Este handoff **não** é avaliação: tudo abaixo são validações do implementador. A avaliação independente executa o [contrato](../contract.md) 0.2.0 (CT-F06-001..019) em sessão nova, no commit candidato, com os itens `[tempo oficial]` no modo padrão.

## Identification

| Campo | Valor |
|---|---|
| Tipo | `implementation` (implementador → avaliador e integrador) |
| Atividade | Implementação da F06 (Passo 16) |
| Papel do agente | implementador |
| Feature / Wave | F06 — Cancelamento de eventos e estornos / W5 (sequencial; F07 não iniciada) |
| Branch | `feature/F06-cancellation` (publicada desde o primeiro commit) |
| Worktree / ambiente | `D:/Projetos/Fullcycle/catraca-f06`, `.env` `CATRACA_ENV=f06`, porta 8086 |
| Baseline | `f35cb211ce68e8523ec36020b2cb27f86005b888` (`main`, merge do PR #27: F04/F05 `COMPLETED`, F06 `READY`) |
| Commit candidato (hash completo) | `f4735f8f7dd83ade53d03251ec6fce8fd046fde6` |
| Data (UTC) | início 2026-11-30T15:23:03Z (primeiro commit `2eb59a3`, publicado na hora); candidato 2026-11-30T15:41:38Z |
| Ferramenta e modelo da sessão | Claude Code (thread de projeto via Remote Control na máquina do mantenedor, Windows + Git Bash), Claude Opus 5.5 |

## Objective

Entregar CAP-F06-001 (cancelamento irreversível de evento publicado, só pelo dono) e CAP-F06-002 (transição em lote: `confirmed → refunded`, `pending → cancelled`, `declined` intacto), com proteção contra respostas tardias do gateway e consistência com compra (vitrine e API), pagamento, check-in e edição. Fora do escopo (não implementado): painel (F07), cancelamento de ingresso pelo participante, reembolso financeiro real, notificações, cancelar rascunho, descancelar.

## Completed work

| Tarefa | Resultado | Evidência (validação do implementador) |
|---|---|---|
| TASK-F06-001 Dependências | Estado conciliado antes de começar (PR #27); F06 `READY → IN_PROGRESS` às 15:23:08Z | `validate-state.mjs --summary` = 0; commit `2eb59a3` |
| TASK-F06-002 Serviço (CP-F06-01) | `cancellation.application.TransactionalEventCancellationService` (T-11) + `cancellation.domain.CancellationRules` + `cancellation.api.{EventCancellationService,CancellationResult}` | `CancellationRulesTest` (5), `EventCancellationServiceIT` (8), `CancellationRollbackIT` (1) |
| TASK-F06-003 Prazo | 100 ingressos (40/40/20) | `EventCancellationServiceIT.hundredTicketsWithinDeadline`: 0 ativos logo após o retorno; duração muito abaixo de 10 s |
| TASK-F06-004 HTTP | `POST /api/organizer/events/{eventId}/cancel` (`cancellation.web.CancellationController` + `CancellationErrorHandler` restrito ao controller) | `CancellationHttpIT` (6) |
| TASK-F06-005 UI (CP-F06-02) | `frontend/src/features/cancellation/*`, seção registrada por `registerManagementSection` (1 linha em `App.tsx`) | `cancellation.test.tsx` (9 casos) e E2E |
| TASK-F06-006/007 Bateria com F02–F05 reais (CP-F06-03) | vitrine, compras nos dois canais, respostas tardias, API de parceiros, Meus ingressos, check-in | `CancellationHttpIT`; E2E `f06-cancellation.spec.ts` com tempos oficiais |
| TASK-F06-008 Concorrência (CP-F06-04) | CONC-06, CONC-09, CONC-10, edição, cancelamentos simultâneos, ordem controlada | `CancellationConcurrencyIT` (8), tabela abaixo |
| TASK-F06-009 (parte do implementador) | gates completos no candidato; README; handoff; pedido de avaliação; estado | ver "Commands" |

Commits (todos reais, `git log main..feature/F06-cancellation`): `2eb59a3` início · `9ce44f7` serviço, rota e testes de serviço · `e4e20ec` testes HTTP cross-feature · `54f4d74` concorrência · `f2b3407` seção da página · `17a49ab` E2E · `f4735f8` README (candidato); depois dele só handoff, pedido e estado.

Não feitas aqui (outros papéis): avaliação, PR (só preparado), merge, gates na `main`, `COMPLETED`.

## Relevant artifacts

| Artefato | Caminho |
|---|---|
| Contrato público | `backend/src/main/java/br/com/catraca/cancellation/api/{EventCancellationService,CancellationResult}.java` |
| Regra pura | `backend/src/main/java/br/com/catraca/cancellation/domain/CancellationRules.java` |
| Serviço T-11 | `backend/src/main/java/br/com/catraca/cancellation/application/TransactionalEventCancellationService.java` |
| Rota e erros | `backend/src/main/java/br/com/catraca/cancellation/web/{CancellationController,CancellationErrorHandler}.java` |
| Interface | `frontend/src/features/cancellation/{CancelEventSection.tsx,cancellationApi.ts,registerCancellationSection.ts,cancellation.test.tsx}`; 1 linha em `frontend/src/App.tsx`; prop aditiva `onEventChanged` em `organizer-events/managementSections.ts` e `EventManagementPage.tsx` |
| Testes backend | `backend/src/test/java/br/com/catraca/cancellation/{domain/CancellationRulesTest,application/EventCancellationServiceIT,CancellationRollbackIT,CancellationHttpIT,CancellationConcurrencyIT}.java` |
| E2E | `tests/e2e/specs/f06-cancellation.spec.ts` |
| Documentação | README, seção "Cancelamento de eventos e estornos (F06)" |

## Delivered capabilities

| Capacidade | Interface | Entrada / saída | Pré / pós-condições | Transação | Consumidores | Testes |
|---|---|---|---|---|---|---|
| CAP-F06-001 Cancelamento irreversível | `cancellation.api.EventCancellationService.cancel(UUID, Actor)` → `Optional<CancellationResult>`; `POST /api/organizer/events/{eventId}/cancel` | 200 `{"status":"cancelled","pendingCancelled":n,"confirmedRefunded":m}`; vazio = 404 `not_found`; `NotCancellable` = 409 `not_cancellable` | ator ORGANIZER (senão `AccessDeniedException`/403), sem transação externa; pós: evento `cancelled` + `cancelled_at`, vagas 0 | própria (REQUIRES_NEW, READ COMMITTED), lock X com dono | organizador; F02/F03/F04/F05/F07 leem `events.status` | CT-F06-001, 002, 005..007, 009, 010 |
| CAP-F06-002 Transição em lote | `TicketLifecycle.cancelAllForEvent` (FND), chamado dentro de T-11 | `CancelCounts` | nenhum `pending`/`confirmed` no evento após o commit; `declined`/`cancelled`/`refunded`, código, preço, comprador, `checked_in` intactos | dentro de T-11 | F04, F07 (`tickets.status`) | CT-F06-003, 004, 008, 011..016 |

## Dependencies

Consumidas diretamente: `identity.api.CurrentActor` (F01), `events.api.EventLocks.lockOwnedForUpdate` e `events.api.EventCancellation.markCancelled` (FND/F02), `tickets.api.TicketLifecycle.cancelAllForEvent` (FND/F03), `registerManagementSection` (F02). Comportamentos de outras features que o cancelamento **aciona sem código novo** (verificados, não alterados): F02 rejeita `PUT`/`publish` com 409 `event_cancelled` e tira o evento da vitrine; F03 rejeita compra com 404 `event_not_available` (os dois canais, mesmo `PurchaseService`); o worker de pagamento ignora ingresso fora de `pending` (`ignored_not_pending`); F04 lista só publicados e continua devolvendo ingressos `cancelled`/`refunded`; F05 responde "Evento cancelado" (regra 2 da R10). Nenhum contrato compartilhado foi alterado.

## Transaction, authorization and concurrency

- **Ponto lógico do cancelamento = commit de T-11.** Sequência: `lockOwnedForUpdate` (lock X na linha do evento, dono no `WHERE`, `lock_timeout` 5 s) → status lido sob o lock (só `published` segue) → `markCancelled` → `cancelAllForEvent` → commit. Nada é lido antes do lock.
- **Matriz de interação** (operações existentes, sem alteração):

| Operação | Lock no evento | Escrita | Com o cancelamento |
|---|---|---|---|
| Compra (vitrine e API) | X + ocupação na mesma transação | INSERT `pending` + job | antes do commit: o ingresso entra no lote e vira `cancelled`; depois: lê `cancelled`, 404 `event_not_available`, nenhum ingresso |
| Worker de pagamento | S | `UPDATE … WHERE status = 'pending'` | antes: `confirmed` (vira `refunded`) ou `declined` (intacto); depois: 0 linhas, job `ignored_not_pending` |
| Check-in | S com dono | `UPDATE … WHERE status = 'confirmed' AND NOT checked_in` | antes: "Entrada liberada" e o ingresso vira `refunded` com `checked_in = true`; depois: "Evento cancelado" |
| Edição/publicação | X com dono | UPDATE do evento | antes: aplicada; depois: 409 `event_cancelled` |
| Cancelamento repetido | X com dono | — | 409 `not_cancellable`, nada muda |

- Ordem de locks: todas as operações tomam **primeiro** a linha do evento e só depois tocam ingressos, então não há ciclo; nenhum lock é mantido esperando o gateway (o worker só aplica o resultado já vencido). Conflito técnico (lock timeout, deadlock) → rollback total e 503 `service_unavailable`, nunca erro de negócio.
- Autorização: papel pelo prefixo `/api/organizer/**` (401 sem sessão, 403 participante; a chave de parceiro não autentica a rota); posse no `WHERE` do lock (outro organizador = 404, sem revelar existência); a rota não lê corpo.

## Concurrency results (validação do implementador, `CancellationConcurrencyIT`, HTTP real, PostgreSQL `db-test`, perfil `test`)

| Cenário | Rodadas | Observado (uma execução local) | Garantia verificada |
|---|---|---|---|
| CONC-06: 15 compras vitrine + 15 API + cancelamento no meio, lotação 50 | 3 | `{web 202=8, web 404=7, api 404=15}`, `{web 202=15, api 404=15}`, `{web 202=14, web 404=1, api 202=1, api 404=14}` | só 202 ou 404 `event_not_available`; cada 202 é um ingresso; nenhum ativo após o commit nem após os jobs; cada ingresso coerente com o job |
| CONC-09: 10 pagamentos (0001/0002) vencendo durante o cancelamento | 5 | ex.: `pendingCancelled=5, confirmedRefunded=3`, `declined=2` | resposta = contagens do banco; `cancelled` ⇔ job ignorado; `refunded` só de aprovado aplicado antes |
| CONC-10: cancelamento + 5 check-ins simultâneos | 10 | rodada 1 `Evento cancelado=5`; demais `Entrada liberada=5` | "Entrada liberada" ⇒ `refunded` + `checked_in=true`; "Evento cancelado" ⇒ `checked_in=false` |
| Cancelamento + 5 `PUT` (preço/lotação) | 5 | `put 409=5`; `put 200=4, 409=1`; `put 200=5`; … | evento termina `cancelled`; preço final = original ou de um `PUT` aplicado antes |
| 10 cancelamentos simultâneos | 1 | `{200 2/3=1, 409 not_cancellable=9}` | nenhum efeito duplicado |
| Ordem controlada (check-in, pagamento e compra segurando o lock) | 3 | cancelamento bloqueado ≥ 500 ms até o commit da outra transação | serialização pelo lock da linha, não por espera |

## Temporal results

| Cenário | Onde | Medido |
|---|---|---|
| Cenário oficial (API 0003 + 0004, vitrine 0001, cancelar pela página) com **tempos oficiais** | E2E no ambiente efêmero dos gates (perfil padrão) | execução final (`20261130t154143z-cc31e7`): cancelamento 3,38 s após a compra lenta; resposta da página 121 ms; T6 Estornado e T5 cancelado 275 ms após o cancelamento; observação aos 45,05 s (execução anterior: 3,38 s / 143 ms / 297 ms / 45,05 s): T5 e o 0004 continuam `cancelled`, T6 `refunded` |
| 100 ingressos | `EventCancellationServiceIT` (perfil `test`) | 0 ativos na primeira leitura após o retorno; duração ≪ 10 s |

Os ITs usam o perfil `test` (gateway 100–300 ms / 1–2 s) e **não** são evidência dos tempos oficiais; só o E2E roda com os tempos oficiais.

## Commands executed and results

| Comando | Resultado |
|---|---|
| `./scripts/gates.sh` (full) no commit `17a49ab` + README não commitado | 17/17 PASS, execução `20261130t153441z-da4ff5` |
| `./scripts/gates.sh` (full) no candidato `f4735f8`, árvore limpa | 17/17 PASS (`PASS — BASELINE ATUAL`, árvore limpa), execução `20261130t154143z-cc31e7`: GATE-04 270/270, GATE-05 33/35 (2 ignorados pré-existentes), GATE-06 221/221, GATE-09 89/89, GATE-13 25/25, GATE-16 33/33 |
| `npx vitest run`, `npm run lint`, `tsc -b` (host) | 89/89, lint e tipos OK |
| ITs específicos pela imagem de testes (testing-guide §23) | todos PASS (ver commits) |

## Evidence references

`artifacts/quality-gates/20261130t154143z-cc31e7/` (máquina do mantenedor, não versionado): `summary.txt`, relatórios Surefire/Failsafe (`CancellationConcurrencyIT` com as linhas `conc.cancel.*`), Playwright (`f06.timeline` no JUnit do E2E).

## Decisions

- **OPEN-P-12 (ingresso usado):** `confirmed` com check-in também vira `refunded` e **mantém** `checked_in = true` e `checked_in_at` como registro histórico (proposta da spec §14, esquema da FND permite). Não é exigência literal do brief; a F07 deve contar check-ins só com `status = 'confirmed' AND checked_in`.
- **OPEN-P-06:** rascunho não é cancelável (409 `not_cancellable`), como a spec §5 e o CT-F06-007.
- **OPEN-P-07:** a seção de check-in mantém a alternativa da F05 ("Evento cancelado" no lugar do campo); a rota continua aplicando a precedência completa.
- **Repetição:** 409 `not_cancellable` (spec §12), sem regravar `cancelled_at`.
- **Prop aditiva `onEventChanged`** em `ManagementSectionProps` (F02): a seção pede a releitura do evento depois de cancelar, para a página mostrar "Cancelado" sem ações. Opcional; a F05 não usa.
- Seção registrada em `App.tsx` (como a F05), não em `featureRoutes.ts`, porque o teste da F02 compara a lista exata de seções.
- Logs: `event.cancel_requested`, `event.cancelled` (com contagens e `durationMs`, além da linha da FND), `event.cancel_rejected`, `event.cancel_error`; sem dados pessoais.

## Shared files changed (vs. `main`)

`frontend/src/App.tsx` (1 import), `frontend/src/features/organizer-events/{managementSections.ts,EventManagementPage.tsx}` (prop aditiva e releitura), `README.md`, `project-state.json` (só a entrada da F06), `backend/.../cancellation/package-info.java`. Nenhuma migration, nenhum contrato compartilhado do backend.

## Traceability

| Critério | Item | Teste do implementador | Situação |
|---|---|---|---|
| AC-F06-001 | CT-F06-001 | `EventCancellationServiceIT`, `CancellationHttpIT.cancelThenEverythingIsBlocked` | exercitado |
| AC-F06-002, XAC-F02-F06-001/002 | CT-F06-002 | `CancellationHttpIT.cancelThenEverythingIsBlocked`, `CancellationRulesTest` | exercitado |
| AC-F06-003..005 | CT-F06-003 | `EventCancellationServiceIT.ticketsFollowTheirStatusAtTheCommit` | exercitado |
| AC-F06-006 | CT-F06-004 | `EventCancellationServiceIT.hundredTicketsWithinDeadline` | exercitado |
| AC-F06-007, XAC-F02-F06-003 | CT-F06-005 | `CancellationHttpIT`, E2E | exercitado |
| AC-F06-008, XAC-F01-F06-001 | CT-F06-006 | `CancellationHttpIT.authorization`, `EventCancellationServiceIT.ownershipAndRole` | exercitado |
| AC-F06-009 | CT-F06-007 | idem | exercitado |
| AC-F06-010 | CT-F06-008 | `EventCancellationServiceIT.usedTicketIsRefundedAndKeepsCheckIn`, `CancellationHttpIT.checkInAfterCancel` | exercitado |
| AC-F06-011 | CT-F06-009 | `CancellationHttpIT` (vitrine/API sem o evento); fórmula `EventRules.availableSeats` | exercitado |
| XAC-F02-F06-004 | CT-F06-010 | `cancellation.test.tsx`, E2E | exercitado |
| XAC-F03-F06-003, XAC-M-002, XAC-F04-F06-001, XAC-F05-F06-001 | CT-F06-011 | E2E (tempos oficiais), `CancellationHttpIT` | exercitado |
| XAC-F03-F06-004 | CT-F06-012 | E2E (0004, tempos oficiais), `CancellationHttpIT.lateGatewayResponsesAreIgnored` | exercitado |
| XAC-F03-F06-001/002, XAC-FND-F06-001 | CT-F06-013 | `CancellationHttpIT.realTicketsFromBothChannels` | exercitado |
| XAC-F03-F06-006 | CT-F06-014 | idem | exercitado |
| XAC-F03-F06-005 | CT-F06-015 | `CancellationConcurrencyIT.purchasesRaceWithCancel` | exercitado |
| XAC-M-007 | CT-F06-016 | `CancellationConcurrencyIT.checkInsRaceWithCancel`, `paymentsRaceWithCancel` | exercitado |
| INV-006 (Comp) | CT-F06-017 | `CancellationConcurrencyIT.editsRaceWithCancel` | exercitado |
| XAC-F05-F06-002 | CT-F06-018 | `CancellationHttpIT.checkInAfterCancel` | exercitado |
| XAC-F05-F06-003 | CT-F06-019 | `cancellation.test.tsx`, E2E | exercitado |
| XAC-F06-F07-001, XAC-M-004 | contrato F07 (W6) | `CancellationHttpIT.checkInAfterCancel` consulta os dados (0 confirmados, 0 pendentes, 0 check-ins contáveis, receita 0, estornados = 2) | **pendente F07**: comprovação visual do painel não feita |

"Exercitado" = validação do implementador; só o relatório EVAL-F06 aprova.

## Known limitations

- O passo 14 do fluxo oficial (painel) não pode ser concluído antes da F07; só os dados foram verificados.
- Validação operacional no ambiente interativo `f06` (subida, reinício, persistência) não foi feita à parte; a subida do ambiente, seed e o fluxo completo rodaram no ambiente efêmero dos gates (GATE-11, GATE-13).
- As rajadas são evidência empírica (a ordem varia por execução); a garantia vem do lock da linha do evento, mostrada pelos testes de ordem controlada.

## Parallelism

F06 foi implementada sozinha (decisão do mantenedor: "Conciliar, F06 sozinha"); F07 não começou. BLK-006 (W4) segue aberto e não é resolvido por esta feature.

## Blockers

Nenhum.

## Remaining work

Avaliação independente (CT-F06-001..019) em sessão nova; PR com merge commit depois do relatório; gates na `main`; estado `COMPLETED` pelo integrador.

## Next action

Avaliador: seguir o pedido [REQ-F06-20261130-f4735f8](../evaluations/requests/REQ-F06-20261130-f4735f8.md).
