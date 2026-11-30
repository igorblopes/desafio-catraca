# F06 — Cancelamento de eventos e estornos · Spec

> F06 encerra um evento publicado de forma **irreversível**: numa única transação o evento vira `cancelled`, os ingressos `confirmed` viram `refunded` e os `pending` viram `cancelled`. A partir do commit, vitrine, API, compra, edição, republicação e check-in enxergam o evento cancelado, e respostas tardias do gateway não alteram nada.

> **Legenda de cores:** ⬜ Fundação · 🟩 Feature sequencial · 🟦 Feature paralela · 🟧 Assíncrono e checkpoint · 🟥 Risco

## 1. Identificação

| Campo | Valor |
|---|---|
| Feature / Wave | F06 / W5 |
| Versão / Status | 0.2.0 / Rascunho |
| Fontes | [PRD §19, §25.6, §26.7–26.8](../../PRD.md#19-f06--cancelamento-de-eventos-e-estornos); [async-processing.md §4.4–§5](../../architecture/async-processing.md); C-10, C-13; ADR-005, 006, 007 (**Proposed**); [P04] 7.27 |
| Plano / Contrato | [plan.md](plan.md) / [contract.md](contract.md) |

## 2. Objetivo

Cancelar sem deixar ingressos válidos nem receita indevida, com todas as transições concluídas muito antes do limite de 10 s.

## 3. Contexto de negócio

Falhas F2 (check-in em cancelado) e F3 (estorno contado como receita) nascem de cancelamentos parciais. A transação única elimina estados intermediários.

## 4. Escopo

Cancelamento de evento publicado pela página de gestão; irreversibilidade; remoção da vitrine e da API; bloqueio de compras, edição, republicação e check-in (garantidos pelo estado `cancelled`, verificados aqui); `confirmed→refunded`; `pending→cancelled`; proteção contra respostas tardias; transições em ≤ 10 s; garantias transacionais.

## 5. Fora de escopo

Cancelamento de ingresso pelo participante; reembolso financeiro real; notificações; cancelar rascunho (R11: só evento publicado; tentativa rejeitada); descancelar.

## 6. Atores

Organizador dono; Gateway simulado (respostas tardias, indireto).

## 7. Requisitos associados

RF-019, RF-025, RF-026; RNF-009, RNF-010.

## 8. Regras de negócio

| Regra | Texto | Uso |
|---|---|---|
| R11 | [P02][P03] cancelamento irreversível; transições em ≤ 10 s | Central |
| R10 | [P03] "Evento cancelado" na precedência | Verificado com F05 real |
| R02, R05, R08 | Texto no [brief](../../brief.md) | Ver [PRD §32.1](../../PRD.md#321-regras-de-negócio) |
| R13 | [P02] | Só o dono cancela |

## 9. Invariantes

INV-004, 005, 006, 007, 012, INV-T01.

## 10. Referências arquiteturais

T-11..T-13; P2 (lock X); C-10 `cancelAllForEvent`; `EventCancellation.markCancelled` (FND); C-13 `EventCancellationService`; ADR-007 (transação única) **Proposed**.

## 11. Dependências

DEP-010 (F01), DEP-011 (F02: CAP-F02-003, 005), DEP-012 (F03: CAP-F03-002, 004); FND (CAP-FND-002, 004). Validação: VAL-003 (F03), VAL-004 (F04), VAL-005 (F05), VAL-008 (F07).

## 12. Provides

| Campo | CAP-F06-001 Cancelamento irreversível | CAP-F06-002 Transição em lote |
|---|---|---|
| Responsabilidade | `published → cancelled` terminal | `confirmed→refunded`, `pending→cancelled`, `declined` intacto |
| Consumidores | F03, F04, F05, F07 (leem `events.status`) | F04, F07 (leem `tickets.status`) |
| Interface | `cancellation.api.EventCancellationService.cancel(eventId, actor)`; `POST /api/organizer/events/{id}/cancel` | `TicketLifecycle.cancelAllForEvent` (FND) chamado por F06 |
| Entrada | `eventId`, ator | `eventId` |
| Saída | `Cancelled{pendingCancelled, confirmedRefunded}` ou `NotCancellable` | `CancelCounts` |
| Pré-condições | dono; `status='published'` | lock X já obtido |
| Pós-condições | no commit: evento `cancelled`, `cancelled_at`, ingressos transicionados, vagas 0 | nenhum `pending`/`confirmed` no evento |
| Erros | alheio/inexistente → 404; rascunho ou já cancelado → 409 `not_cancellable` | — |
| Invariantes | INV-004..006, T01 | INV-007, 012 |
| Transação | própria, única (T-11) | dentro de T-11 |
| Aceite | AC-F06-001, 002, 007, 009, 011 | AC-F06-003..006, 010 |

## 13. Consumes

| Capacidade | Provedor | Finalidade | Interface | Indisponibilidade | XAC |
|---|---|---|---|---|---|
| CAP-F01-001, 002 | F01 | Dono | `CurrentActor` | sem isolamento | XAC-F01-F06-001 |
| CAP-F02-003, 005 | F02 | Evento próprio e ação na página | `lockOwnedForUpdate`, `registerManagementSection` | sem alvo | XAC-F02-F06-001..004 |
| CAP-F03-002, 004 | F03 | Ingressos reais; worker condicional | `TicketQueries`; comportamento do worker | proteção contra tardias não comprovável | XAC-F03-F06-*, XAC-M-002, 007 |
| CAP-FND-002, 004 | FND | Lock X, lote, `markCancelled` | FND §19 | — | — |

## 14. Comportamentos esperados

| ID | Sequência | Resultado | Erros | Critérios |
|---|---|---|---|---|
| B-F06-01 Cancelar | `BEGIN` → `lockOwnedForUpdate` (404) → status ≠ `published` → `NotCancellable` → `markCancelled` → `cancelAllForEvent` → `COMMIT` → log `event.cancelled` com contagens e duração | 200 `{"status":"cancelled","pendingCancelled":n,"confirmedRefunded":m}` | 404 `not_found`; 409 `not_cancellable` | AC-F06-001..006, 008, 009 |
| B-F06-02 Efeitos lidos por outras features | Sem código em F06: F02 rejeita edição/publicação (`event_cancelled`), F02 exclui da vitrine e da API, F03 rejeita compra (`event_not_available`), F05 responde "Evento cancelado", worker ignora (0 linhas) | — | — | AC-F06-002, 007, 011; XAC |
| B-F06-03 UI | Botão "Cancelar evento" na página de gestão (seção registrada) com confirmação; após cancelar, página mostra status cancelado e nenhuma ação de editar, publicar ou cancelar | — | — | XAC-F02-F06-004 |

Ingresso `confirmed` já com check-in também vira `refunded` e **mantém** `checked_in=true` (OPEN-P-12, proposta).

```mermaid
sequenceDiagram
    autonumber
    participant O as Organizador
    participant X as EventCancellationService
    participant W as PaymentWorker
    participant DB as PostgreSQL
    O->>X: cancelar(E)
    X->>DB: tx: E FOR UPDATE
    X->>DB: E published para cancelled
    X->>DB: tickets pending para cancelled, confirmed para refunded
    X->>DB: COMMIT
    X-->>O: 200 cancelado
    W->>DB: tx: job vencido, E FOR SHARE
    rect rgb(254,226,226)
    W->>DB: UPDATE WHERE status pending: 0 linhas, job ignored_not_pending
    end
```

## 15. Fluxos principais

Página de gestão → "Cancelar evento" → confirmar → evento cancelado.

## 16. Fluxos alternativos

Cancelamento com pagamento lento em andamento: ingresso `pending` vira `cancelled`; o job vence depois e é ignorado.

## 17. Cenários de exceção

Cancelamento concorrente com compras, confirmação, check-in ou edição: serializados pelo lock X ([concurrency.md §7](../../architecture/concurrency.md#7-análise-de-interleavings-críticos) I6–I11). Falha técnica no meio: ROLLBACK total, evento continua `published`.

## 18. Modelo de dados relevante

| Aspecto | Valor |
|---|---|
| Modifica | `events.status`, `cancelled_at` (via `EventCancellation`); `tickets.status` (via `cancelAllForEvent`) |
| Proibido | `checked_in`, `price_cents`, `payment_jobs`, qualquer outro campo |
| Fonte de verdade | `events.status` |
| Migrations | Nenhuma; faixa `V6_*` |

## 19. Interfaces de integração

```text
cancellation.api
  sealed interface CancellationResult permits Cancelled, NotCancellable
    record Cancelled(int pendingCancelled, int confirmedRefunded)
    record NotCancellable(EventStatus current)
  interface EventCancellationService { Optional<CancellationResult> cancel(UUID eventId, Actor actor); } // vazio = 404
```

## 20. Contratos HTTP

| Método e rota | Sucesso | Erros |
|---|---|---|
| `POST /api/organizer/events/{eventId}/cancel` | 200 `{"status":"cancelled","pendingCancelled":0,"confirmedRefunded":0}` | 401, 403, 404 `not_found`, 409 `not_cancellable` |

`data-testid`: `management-action-cancel`, `cancel-confirm`, `management-status` (texto "Cancelado").

## 21. Fronteiras transacionais

T-11 (com T-12 e T-13 dentro). O evento é considerado cancelado **no commit**.

## 22. Controle de concorrência

Lock X (P2) exclui compras, edições e o lock S do worker e do check-in. Testes CONC-06, CONC-09, CONC-10.

## 23. Segurança

Dono no `WHERE`; alheio → 404; participante 403; visitante 401. Log `event.cancelled` sem dados pessoais.

## 24. Observabilidade

`event.cancelled` (`eventId`, `cancelledPending`, `refundedConfirmed`, `durationMs`); `payment.late_response_ignored` comprova a proteção.

## 25. Estratégia de testes

| ID | Objetivo | Critério | Ação | Esperado | Tipo |
|---|---|---|---|---|---|
| TS-F06-001 | Transação única | AC-F06-001, 003..005 | fixture mista | mesmo commit | IT |
| TS-F06-002 | Irreversível | AC-F06-002 | rotas de F02 após cancelar | 409 | IT |
| TS-F06-003 | Prazo | AC-F06-006 | 100 ingressos | < 10 s (esperado ms) | IT |
| TS-F06-004 | Tardias | XAC-F03-F06-003, 004 | 0003, 0004 + cancelar | continua `cancelled` | ASYNC-04 |
| TS-F06-005 | Concorrência | XAC-F03-F06-005, XAC-M-007 | rajadas | nenhum ativo após commit | CONC-06, 09 |
| TS-F06-006 | Isolamento | AC-F06-008 | B, participante | negado | IT |
| TS-F06-007 | UI | XAC-F02-F06-004, XAC-F05-F06-003 | cancelar pela página | estado e alternativa | E2E |

## 26. Critérios de aceite individuais

AC-F06-001..011 (AC-F06-010 confirmado pelo brief: todo confirmado vira estornado).

## 27. Critérios cross-feature

Todos com responsável **F06**, momento W5: XAC-F01-F06-001; XAC-F02-F06-001..004; XAC-F03-F06-001..006; XAC-F04-F06-001; XAC-F05-F06-001..003; XAC-M-002; XAC-M-007. Fornece para XAC-F06-F07-001 e XAC-M-004 (F07, W6).

## 28. Restrições de implementação

Nada de job assíncrono para os ingressos; nenhum `UPDATE` fora de `EventCancellation` e `TicketLifecycle`; não adicionar bloqueios redundantes em F03/F05 (eles já leem `events.status` sob lock); não tocar `checked_in`.

## 29. Riscos e decisões em aberto

RISK-003 (corrida com o worker) mitigado pelo lock; OPEN-P-06 (rascunho), OPEN-P-12 (ingresso usado), OPEN-P-07 (tela da alternativa).

## 30. Entregáveis esperados

`cancellation/{application,web}`, seção de cancelamento na página de gestão, testes TS-F06-*, handoff.

---

## Notas de implementação (Passo 19, 2026-11-30)

> Seção **acrescentada** na consolidação documental. O texto acima é a especificação original e não foi alterado; esta seção registra o que foi efetivamente implementado, com base no handoff, no relatório e no código da `main` @ `9158041`. Ela não substitui o contrato nem a avaliação.

| Item | Valor |
|---|---|
| Situação | implementada, avaliada e integrada (`COMPLETED` no [project-state.json](../../../project-state.json)) |
| Commit candidato | `f4735f8` |
| Relatório mais recente | [EVAL-F06-001-20261130.md](evaluations/EVAL-F06-001-20261130.md) |
| Integração | PR [#28](https://github.com/igorblopes/desafio-catraca/pull/28), merge `4e13171` |
| Handoff de implementação | [HO-F06-001-implementation.md](handoffs/HO-F06-001-implementation.md) |
| Arquitetura implementada | [as-built.md](../../architecture/as-built.md) |

Diferenças entre esta spec e a implementação (registradas no handoff; nenhuma reduz critério de aceite):

- Ingresso `confirmed` com check-in vira `refunded` e **mantém** `checked_in` como histórico (OPEN-P-12); o painel conta check-ins só de `confirmed`.
- Rascunho não é cancelável e repetir o cancelamento responde 409 `not_cancellable`.
- Cancelamento e transição dos ingressos numa única transação (observado em milissegundos).
