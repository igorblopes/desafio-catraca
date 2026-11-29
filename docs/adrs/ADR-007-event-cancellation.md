# ADR-007 — Cancelamento de eventos e estornos

| Campo | Valor |
|---|---|
| Identificador | ADR-007 |
| Data | 2026-11-28 |
| Status | **Accepted** — aceito pelo mantenedor em 2026-11-29 ([CHG-001](../changes/CHG-001-accept-adrs.md)) |
| Depende de | [ADR-004](ADR-004-concurrency-control.md), [ADR-006](ADR-006-state-machine.md) |
| Relacionados | [ADR-005](ADR-005-async-payments.md), [ADR-010](ADR-010-dashboard-consistency.md) |
| Detalhe (fonte de verdade) | [async-processing.md §5](../architecture/async-processing.md#5-cancelamento-de-evento) |

## Contexto

R11 (indicada no Passo 02): cancelamento permitido para eventos publicados, irreversível; remove o evento da vitrine e da API; impede compras, edições, republicação e check-in; `confirmed → refunded` e `pending → cancelled` em até 10 s; respostas tardias não alteram status.

## Problema

Definir quando o evento passa a ser cancelado e como os ingressos transitam sem janelas de inconsistência e sem corrida com o gateway.

## Direcionadores

ASR-005, ASR-006, ASR-010.

## Requisitos relacionados

R10, R11, R12; INV-004..007, INV-009, INV-012, INV-T01.

## Alternativas

1. Cancelamento integral em uma única transação.
2. Evento cancelado primeiro; ingressos processados de forma assíncrona.

Comparação: [async-processing.md §5.1](../architecture/async-processing.md#51-alternativas).

## Critérios

Consistência, duração da transação, complexidade, risco de corrida, comportamento dos indicadores, observabilidade.

## Decisão

**Alternativa 1.** `EventCancellationService` (módulo `cancellation`) abre uma transação, trava o evento (`FOR UPDATE`), verifica dono e `published`, grava `cancelled` via `events` e transiciona todos os ingressos com um único `UPDATE ... CASE` via `TicketLifecycle.cancelAllForEvent`. **O evento é considerado cancelado no commit.**

## Justificativa

Pequenos eventos → transação de milissegundos, muito abaixo do limite de 10 s. Não existe estado intermediário que o painel, a vitrine, a API ou o check-in precisem tratar.

## Consequências

- ➕ Indicadores corretos imediatamente; nenhuma regra especial para a janela.
- ➖ Transação proporcional ao número de ingressos do evento.

## Riscos

Eventos muito grandes → transação longa segurando o lock. Fora do perfil "pequenos eventos"; condição de revisão abaixo.

## Estratégia de validação

Integração (pending+confirmed → cancelled+refunded no mesmo commit), ASYNC-04, CONC-06, E2E de cancelamento, medição do tempo da transação no log `event.cancelled`.

## Referências

PostgreSQL *UPDATE*, *Explicit Locking*.

## Condições para revisar

Eventos com dezenas de milhares de ingressos; estorno real em gateway externo (exigiria job por ingresso, mantendo o status `refunded` como intenção registrada).
