# ADR-003 — Persistência e modelagem de dados

| Campo | Valor |
|---|---|
| Identificador | ADR-003 |
| Data | 2026-11-28 |
| Status | **Accepted** — aceito pelo mantenedor em 2026-11-29 ([CHG-001](../changes/CHG-001-accept-adrs.md)) |
| Depende de | [ADR-002](ADR-002-technology-stack.md) |
| Relacionados | [ADR-004](ADR-004-concurrency-control.md), [ADR-010](ADR-010-dashboard-consistency.md) |
| Detalhe (fonte de verdade) | [data-model.md](../architecture/data-model.md) |

## Contexto e problema

Representar eventos, ingressos, pagamentos e parceiros de forma que preço histórico, ocupação, receita e check-in sejam corretos por construção, com o menor número de entidades.

## Direcionadores

ASR-001, ASR-007 (preço histórico), ASR-008 (check-in único), ASR-009 (isolamento), ASR-010 (indicadores).

## Requisitos relacionados

R07, R12, R13 (indicados); INV-001..003, INV-008, INV-012, INV-015.

## Alternativas

| Tema | Alternativas | Escolha |
|---|---|---|
| Ocupação | (a) derivada por `count`; (b) contador persistido | **(a)** — uma fonte de verdade; lock já necessário por outros motivos |
| Preço histórico | (a) coluna no ingresso; (b) tabela de versões de preço | **(a)** — simples e imutável |
| Compra | (a) ingresso = compra; (b) tabela `purchases` | **(a)** — 1 ingresso por compra (inferido do fluxo oficial); revisar com OPEN-007 |
| Fila de pagamento | (a) colunas no ingresso; (b) tabela `payment_jobs` | **(b)** — índice parcial da fila, ingresso sem campos técnicos |
| Parceiro | (a) chave em variável de ambiente; (b) tabela `partner_credentials` | **(b)** — identifica o parceiro vendedor; chave com hash |
| Dinheiro | centavos `bigint` × `numeric` × `double` | **centavos `bigint`** |
| Enums | `text + CHECK` × `CREATE TYPE` | **`text + CHECK`** |

## Critérios

Risco de divergência; número de fontes de verdade; facilidade para agentes; aderência ao contrato; custo de evolução de migrations em paralelo.

## Decisão

Cinco tabelas (`users`, `events`, `tickets`, `payment_jobs`, `partner_credentials`), ocupação/receita/indicadores **calculados** a partir de `tickets`, preço histórico gravado no ingresso, `status` e `checked_in` independentes, restrições `CHECK`/`UNIQUE` como última barreira.

## Justificativa

Elimina a classe de bug "contador esquecido" e o bug histórico "estorno como receita" (receita filtra `status='confirmed'` por definição).

## Consequências

- ➕ Invariantes de dados declarados no banco; menos código de sincronização.
- ➖ `count` por compra (desprezível para pequenos eventos); colunas do comprador em vendas por parceiro ficam pendentes do contrato.

## Riscos

Contrato do brief exigir campos não modelados (ex.: dados do comprador, quantidade) → migration aditiva na feature da API.

## Estratégia de validação

Testes de constraint; cenário R$ 350,00; teste de preço histórico; `EXPLAIN` da contagem com índice `(event_id, status)`.

## Referências

PostgreSQL Documentation — *Constraints*, *Partial Indexes*, *Aggregate FILTER*. https://www.postgresql.org/docs/current/ddl-constraints.html

## Condições para revisar

Eventos com dezenas de milhares de ingressos; compra com quantidade > 1; necessidade de histórico de preços.
