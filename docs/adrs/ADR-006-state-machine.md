# ADR-006 — Máquinas de estados e transições centralizadas

| Campo | Valor |
|---|---|
| Identificador | ADR-006 |
| Data | 2026-11-28 |
| Status | **Accepted** — aceito pelo mantenedor em 2026-11-29 ([CHG-001](../changes/CHG-001-accept-adrs.md)) |
| Depende de | [ADR-004](ADR-004-concurrency-control.md) |
| Relacionados | [ADR-005](ADR-005-async-payments.md), [ADR-007](ADR-007-event-cancellation.md), [ADR-009](ADR-009-module-integration.md) |
| Detalhe (fonte de verdade) | [architecture.md §15](../architecture.md#15-máquinas-de-estados) |

## Contexto

Ingressos têm os estados literais `pending`, `confirmed`, `declined`, `cancelled`, `refunded`, com check-in independente. Eventos usam a representação interna proposta `draft`, `published`, `cancelled`. Quatro módulos provocam transições de ingresso (tickets, payments, cancellation, checkin).

## Problema

Impedir que qualquer módulo altere o status arbitrariamente, garantir atomicidade das transições sob concorrência e neutralizar eventos duplicados e respostas tardias.

## Direcionadores

ASR-005, ASR-006, ASR-008.

## Requisitos relacionados

R10, R11 (indicados); INV-007, INV-009, INV-010, INV-015.

## Alternativas

| Critério | Setter livre + validação no chamador | Biblioteca de state machine (Spring Statemachine) | 🟩 Tabela de transições + UPDATE condicional em um único componente |
|---|---|---|---|
| Garante transições válidas sob concorrência | ❌ (read-modify-write) | ⚠️ em memória; precisa de persistência e lock | ✅ o `WHERE status = origem` é atômico no banco |
| Complexidade | Baixa | Alta | Baixa |
| Ponto único de mudança | ❌ | ✅ | ✅ |

## Decisão

- `tickets.domain.TicketTransitions`: tabela imutável `(origem, gatilho) → destino`: `pending→confirmed` (aprovação), `pending→declined` (recusa), `pending→cancelled` (cancelamento do evento), `confirmed→refunded` (cancelamento do evento). Qualquer outra combinação é proibida.
- `tickets.application.TicketLifecycle` é a **única** classe que emite `UPDATE tickets`. Cada método traduz uma linha da tabela em `UPDATE ... SET status = :destino WHERE id = :id AND status = :origem` (ou o `CASE` em lote do cancelamento) e retorna linhas afetadas.
- Check-in: `markCheckedIn` = `UPDATE ... SET checked_in = true WHERE ... AND status = 'confirmed' AND NOT checked_in`; **não toca em `status`**.
- Eventos: transições em `events.domain.EventTransitions` (`draft→published`, `published→cancelled`); escrita condicional `WHERE status = origem`.
- `CHECK` no banco como última barreira contra valores inválidos.

## Justificativa

A atomicidade da transição fica no banco (onde está a concorrência), e a regra fica num lugar só (onde agentes a encontram).

## Consequências

- ➕ Duplicados e tardios viram "0 linhas afetadas", tratados como no-op registrado.
- ➖ Transições exigem SQL específico por gatilho (pequeno e explícito).

## Riscos

Novo gatilho adicionado sem atualizar a tabela → testes da matriz completa de transições (unitários) falham.

## Estratégia de validação

Teste unitário de todas as células da matriz; ArchUnit para "só `TicketLifecycle` escreve `tickets`"; ASYNC-04/05.

## Referências

PostgreSQL *UPDATE* (row count) e *Read Committed* (reavaliação do `WHERE` em linhas atualizadas concorrentemente). https://www.postgresql.org/docs/current/transaction-iso.html

## Condições para revisar

Brief definir transições adicionais (ex.: estorno individual, cancelamento de rascunho, despublicação).
