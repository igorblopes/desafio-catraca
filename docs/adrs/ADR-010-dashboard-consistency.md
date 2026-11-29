# ADR-010 — Consistência dos indicadores do painel

| Campo | Valor |
|---|---|
| Identificador | ADR-010 |
| Data | 2026-11-28 |
| Status | **Accepted** — aceito pelo mantenedor em 2026-11-29 ([CHG-001](../changes/CHG-001-accept-adrs.md)) |
| Depende de | [ADR-003](ADR-003-data-persistence.md), [ADR-007](ADR-007-event-cancellation.md) |
| Detalhe | [architecture.md §18](../architecture.md#18-painel-e-indicadores) |

## Contexto

R12 (indicada no Passo 02) define: Confirmados (`confirmed`), Pendentes (`pending`), Check-ins (`confirmed` com check-in), Vagas disponíveis (lotação − pendentes − confirmados; 0 se cancelado), Receita (Σ preço histórico dos `confirmed`), Estornados (`refunded`). A versão anterior contava estornos como receita.

## Problema

Garantir indicadores corretos, coerentes entre si numa mesma consulta, multicanal e isolados por organizador.

## Direcionadores

ASR-010, ASR-009.

## Requisitos relacionados

R12, R13; INV-008, INV-012.

## Alternativas

| Critério | 🟩 Consulta calculada sobre dados transacionais | Indicadores persistidos | Materialized view | Projeção por eventos |
|---|---|---|---|---|
| Fonte de verdade | Única (`tickets`) | Duplicada | Duplicada (defasada até `REFRESH`) | Duplicada |
| Risco de inconsistência | Nenhum | Alto (cada transição atualiza contadores) | Defasagem | Eventual + bugs de projeção |
| Coerência entre indicadores | ✅ uma instrução = um snapshot | ⚠️ | ✅ após refresh | ⚠️ |
| Custo | Agregação por evento com índice | O(1) | O(1) leitura | O(1) leitura |
| Complexidade | Baixa | Média | Média | Alta |

## Decisão

Indicadores **calculados na leitura**, por **uma única instrução SQL** com agregados `FILTER`, numa transação `READ ONLY`, filtrando `organizer_id = ator`:

```sql
-- conceitual, não executável como migration
SELECT
  count(*) FILTER (WHERE t.status = 'confirmed')                        AS confirmed,
  count(*) FILTER (WHERE t.status = 'pending')                          AS pending,
  count(*) FILTER (WHERE t.status = 'confirmed' AND t.checked_in)       AS check_ins,
  CASE WHEN e.status = 'cancelled' THEN 0
       ELSE GREATEST(e.capacity - count(*) FILTER (WHERE t.status IN ('pending','confirmed')), 0)
  END                                                                   AS available,
  COALESCE(sum(t.price_cents) FILTER (WHERE t.status = 'confirmed'), 0) AS revenue_cents,
  count(*) FILTER (WHERE t.status = 'refunded')                         AS refunded
FROM events e
LEFT JOIN tickets t ON t.event_id = e.id
WHERE e.id = :eventId AND e.organizer_id = :actorId
GROUP BY e.id, e.status, e.capacity;
```

Fonte de verdade de cada indicador: `tickets.status`, `tickets.checked_in`, `tickets.price_cents`, `events.capacity`, `events.status`.

## Justificativa

Elimina por construção as falhas históricas: receita só soma `confirmed` com preço histórico; ambos os canais estão na mesma tabela; um snapshot por instrução garante coerência.

## Consequências

- ➕ Nenhum código de sincronização; ➖ custo de agregação por consulta (irrelevante para pequenos eventos).

## Riscos

Agente "otimizar" usando `events.price_cents` → teste de preço histórico; painel agregado de vários eventos (se exigido) → mesma consulta agrupada.

## Estratégia de validação

Cenário R$ 100 + R$ 100 + R$ 150 = R$ 350,00; após cancelamento receita 0 e estornados 3; recusados fora da receita; check-in de ingresso depois estornado não conta como check-in ativo; organizador B recebe 404.

## Referências

PostgreSQL *Aggregate Expressions* (`FILTER`). https://www.postgresql.org/docs/current/sql-expressions.html#SYNTAX-AGGREGATES

## Condições para revisar

Painéis com muitos eventos e volume alto → materialized view com refresh controlado.
