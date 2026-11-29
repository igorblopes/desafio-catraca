# ADR-004 — Controle de concorrência e reserva de vagas

| Campo | Valor |
|---|---|
| Identificador | ADR-004 |
| Data | 2026-11-28 |
| Status | **Accepted** — aceito pelo mantenedor em 2026-11-29 ([CHG-001](../changes/CHG-001-accept-adrs.md)) |
| Depende de | [ADR-003](ADR-003-data-persistence.md) |
| Relacionados | [ADR-005](ADR-005-async-payments.md), [ADR-006](ADR-006-state-machine.md), [ADR-007](ADR-007-event-cancellation.md) |
| Detalhe (fonte de verdade) | [concurrency.md](../architecture/concurrency.md), [transaction-boundaries.md](../architecture/transaction-boundaries.md) |

## Contexto

R07 (indicada no Passo 02): ingressos `pending` + `confirmed` nunca ultrapassam a lotação, mesmo com compras simultâneas. Fluxo oficial: duas rodadas de 30 compras simultâneas pela API com lotação 5 → exatamente 5 × 202 e 25 × 409.

## Problema

Serializar a decisão "há vaga?" + "reservar" entre compras concorrentes (vitrine e API) e mantê-la coerente com alteração de lotação, alteração de preço, cancelamento, respostas do gateway e check-in.

## Direcionadores

ASR-001, ASR-002, ASR-003, ASR-006, ASR-008.

## Requisitos relacionados

R07, R10, R11; INV-001, INV-005, INV-007, INV-008, INV-010, INV-013.

## Alternativas consideradas

Lock pessimista na linha do evento; lock otimista; UPDATE condicional sobre contador; isolamento `SERIALIZABLE`; serialização na aplicação. Comparação completa: [concurrency.md §2](../architecture/concurrency.md#2-alternativas-comparadas).

## Critérios

Garantia do invariante; ausência de retries; risco de deadlock; complexidade; determinismo do resultado do teste oficial; cobertura das demais operações pelo mesmo mecanismo.

## Decisão

1. **A linha do evento é o ponto de serialização.** `FOR UPDATE` para compra, lotação, preço, edição, publicação e cancelamento; `FOR SHARE` para aplicar resultado de pagamento e check-in.
2. **Ocupação derivada** (`count` de `pending`+`confirmed`) lida **depois** do lock.
3. **Isolamento `READ COMMITTED` fixado explicitamente** (em `REPEATABLE READ` o lock não basta: ver [concurrency.md §3.1](../architecture/concurrency.md#31-por-que-read-committed-e-não-repeatable-read)).
4. **Ordem de locks** `events → tickets`; `lock_timeout` de 5 s.
5. **Transições de ingresso condicionais** (`WHERE status = esperado`), verificando linhas afetadas.
6. **Esgotado é resultado de negócio** (`SoldOut` → 409), nunca exceção que vire 500.
7. Lock obtido **somente** por `events.api.EventLocks`.

## Justificativa

É a opção mais simples que dá resultado determinístico (5/25) sem retries e que protege, com o mesmo protocolo, todas as operações concorrentes listadas no Passo 02.

## Consequências positivas

Argumentação de corretude curta; teste oficial determinístico; nenhuma infraestrutura extra.

## Consequências negativas

Compras do mesmo evento são serializadas (throughput por evento limitado à duração de uma transação curta, na casa de milissegundos).

## Riscos

- 🟥 Um agente implementar uma operação fora do protocolo (ex.: UPDATE de ingresso sem lock do evento). Mitigação: `TicketLifecycle` exige transação e é a única porta; ArchUnit; revisão.
- Alguém alterar o isolamento padrão. Mitigação: isolamento explícito na anotação + teste CONC-07.

## Estratégia de validação

CONC-01..07 contra PostgreSQL real, repetidos; a argumentação deste ADR **não** é evidência empírica.

## Referências

PostgreSQL Documentation — *Transaction Isolation*, *Explicit Locking*, *The Locking Clause*. https://www.postgresql.org/docs/current/mvcc.html

## Condições para revisar

Eventos com milhares de compras por segundo; necessidade de múltiplos bancos/shards; troca de banco.
