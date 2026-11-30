# Catraca — Controle de concorrência

> Como o Catraca garante que **vagas ocupadas (`pending` + `confirmed`) nunca ultrapassem a lotação** (R07, INV-001) e que um ingresso libere a entrada **uma única vez** (INV-010), mesmo com compras simultâneas pela vitrine e pela API, alteração de lotação, cancelamento e respostas do gateway concorrendo. Decisão: [ADR-004](../adrs/ADR-004-concurrency-control.md). Fronteiras transacionais: [transaction-boundaries.md](transaction-boundaries.md).

> [!NOTE]
> **Documento de planejamento (Passo 02), mantido como histórico.** A implementação verificada na `main` (2026-11-30) está em [as-built.md](as-built.md) (§10–§11); as provas empíricas citadas como futuras existem hoje (GATE-16, XFV-001 §13).

> **Legenda de cores:** 🟦 Entrada · 🟩 Domínio · 🟧 Assíncrono · 🟪 Dados · 🟨 Externo · 🟥 Risco · ⬜ Infraestrutura

> [!IMPORTANT]
> Este documento é uma **argumentação arquitetural**, não uma prova empírica. A evidência virá dos testes de concorrência descritos em [testing-strategy.md](testing-strategy.md#5-testes-de-concorrência), executados contra PostgreSQL real.

---

## 1. O problema

O fluxo oficial (indicado no texto do Passo 02) exige, em **duas rodadas independentes**: evento novo com lotação 5, **30 compras simultâneas pela API**, exatamente **5 × HTTP 202** e **25 × HTTP 409**, e nenhuma venda acima da lotação.

A versão ingênua falha assim:

```mermaid
sequenceDiagram
    participant A as Compra A
    participant B as Compra B
    participant DB as PostgreSQL
    A->>DB: count ocupadas = 4
    B->>DB: count ocupadas = 4
    A->>DB: INSERT ticket (5/5)
    B->>DB: INSERT ticket (6/5)
    rect rgb(254,226,226)
    Note over A,DB: check-then-act sem serialização = overbooking
    end
```

O `count` e o `INSERT` são dois passos; entre eles outra transação pode inserir. Precisamos de um **ponto de serialização** por evento.

---

## 2. Alternativas comparadas

| Critério | 1. Lock pessimista na linha do evento | 2. Lock otimista (`version`) | 3. UPDATE condicional atômico (contador) | 4. Isolamento `SERIALIZABLE` | 5. Serialização na aplicação (fila/mutex por evento) |
|---|---|---|---|---|---|
| Funcionamento | `SELECT ... FOR UPDATE` no evento; conta; insere | Lê `version`; insere; `UPDATE events SET version=v+1 WHERE version=v` | `UPDATE events SET occupied=occupied+1 WHERE id=? AND occupied<capacity` | SSI do PostgreSQL detecta dependência leitura-escrita e aborta | Um executor por evento processa compras em fila |
| Garante INV-001? | ✅ sim, em `READ COMMITTED` | ✅ se toda compra incrementar `version` | ✅ para a compra; ❌ se algum caminho esquecer de decrementar | ✅ | ✅ só com uma instância |
| Race condition | Não, se **todas** as operações seguirem o protocolo | Não | Não na compra | Não | Não (mesmo processo) |
| Lost update | Não | Não (detectado) | Não | Não | Não |
| Deadlock | Possível só se a ordem de locks variar → ordem fixa (§5) | Não | Não | Não (aborta com 40001) | Não |
| Retries | Não | **Sim**: 25 de 30 conflitam; sem retry viram erro, com retry viram latência | Não | **Sim**: abortos 40001 precisam de retry | Não |
| Complexidade | Baixa | Média (retry + tradução de conflito × esgotado) | Baixa na compra, alta no total (contador em 4 módulos) | Média (retry em toda transação; falsos positivos) | Alta (estado em memória, não sobrevive a 2 instâncias) |
| Performance | Serializa compras **do mesmo evento**; eventos diferentes não se bloqueiam | Boa sem contenção; ruim com 30 simultâneas | Ótima | Boa; abortos sob contenção | Boa |
| Compatível com PostgreSQL | Nativo | Nativo | Nativo | Nativo (SSI) | Independe |
| Facilidade de prova por teste | Alta: resultado determinístico (5/25) | Média: depende do retry | Alta para compra; baixa para divergência | Média | Média |

**Decisão:** **alternativa 1**, lock pessimista na linha do evento, com ocupação **derivada** (`count`) e isolamento `READ COMMITTED`. É a de menor complexidade que preserva os invariantes **e** cobre as outras operações (lotação, preço, cancelamento) com o **mesmo** mecanismo.

---

## 3. Protocolo único de lock por evento

> [!CAUTION]
> Usar `SELECT ... FOR UPDATE` ou `@Transactional` em **uma** operação não basta. O invariante só vale se **toda** operação que lê ou altera lotação, estado do evento ou status de ingresso seguir o mesmo protocolo. O protocolo abaixo é **obrigatório** para todos os módulos.

| Regra | Conteúdo |
|---|---|
| P1 — Ponto de serialização | A linha `events(id)` é o lock do evento. |
| P2 — Modo exclusivo | `FOR UPDATE` para operações que mudam ocupação ou estado do evento: **compra, alteração de lotação, alteração de preço, edição, publicação, cancelamento**. |
| P3 — Modo compartilhado | `FOR SHARE` para operações que só mudam o ingresso mas dependem do estado do evento: **aplicar resultado de pagamento, check-in**. Bloqueiam e são bloqueadas por P2, mas não entre si. |
| P4 — Ordem fixa | `events` → `tickets` → `payment_jobs` (insert). Nenhuma transação trava `tickets` antes de `events`. O worker trava o próprio `payment_jobs` antes do evento, mas **nenhuma outra transação espera por linhas de `payment_jobs`** (só inserem linhas novas), então não há ciclo. |
| P5 — Isolamento | `READ COMMITTED` (padrão do PostgreSQL), **fixado explicitamente**. Ver §4. |
| P6 — Transação curta | Nenhuma chamada lenta (gateway, I/O externo) dentro da transação. |
| P7 — Ponto único de acesso | O lock só é obtido via `events.api.EventLocks` (`lockForUpdate`, `lockForShare`), que devolve um `EventSnapshot` lido **com** o lock. |
| P8 — Transições condicionais | Toda mudança de status de ingresso é `UPDATE ... WHERE status = <esperado>` e verifica o número de linhas afetadas ([ADR-006](../adrs/ADR-006-state-machine.md)). |
| P9 — `lock_timeout` | `SET LOCAL lock_timeout = '5s'` nas transações com lock; estouro vira erro técnico logado, nunca uma venda indevida. |

### 3.1 Por que `READ COMMITTED` e não `REPEATABLE READ`

No PostgreSQL, em `READ COMMITTED` **cada comando** usa um snapshot novo. Assim, o `count` executado **depois** de obter o lock enxerga os ingressos inseridos e confirmados pela transação que segurava o lock antes. Em `REPEATABLE READ`, o snapshot é fixado no primeiro comando da transação (o próprio `SELECT ... FOR UPDATE`, antes da espera terminar): o `count` não veria os inserts das compras que estavam na frente na fila, e **o lock não impediria overbooking**. Esse é o motivo pelo qual "usar FOR UPDATE" não é suficiente sem fixar o isolamento. Referência: documentação do PostgreSQL, *Transaction Isolation* (§13.2) e *Explicit Locking* (§13.3).

---

## 4. Pseudocódigo da compra (solução escolhida)

Executado por `tickets.PurchaseService` — **o mesmo** para vitrine e API de parceiros.

```text
purchase(cmd: PurchaseCommand{eventId, channel, participantId?, partnerId?, cardNumber, buyer?}):
    # 0. Fora da transação (barato, sem I/O lento)
    validação de formato do corpo                       -> 422 invalid_request
    decision = CardPolicy.evaluate(cardNumber)            # gateway simulado
    se decision.invalid                                 -> 422 invalid_request   (nenhum ingresso criado)

    BEGIN  (READ COMMITTED, lock_timeout 5s)
        ev = EventLocks.lockForUpdate(eventId)          # SELECT ... FROM events WHERE id=? FOR UPDATE
        se ev ausente ou ev.status != 'published'       -> ROLLBACK; 404 event_not_available
        occupied = OccupancyQuery.countOccupied(eventId)  # count(*) status IN (pending, confirmed)
        se occupied >= ev.capacity                      -> ROLLBACK; 409 sold_out
        ticket = TicketLifecycle.createPending(ev.id, channel, owner, price = ev.priceCents, code = novoCodigo())
        PaymentScheduler.schedule(ticket.id, decision.last4, decision.outcome, due_at = now() + decision.delay)
    COMMIT
    log purchase.accepted
    -> 202 {ticket}
```

Pontos importantes:

- **Captura do preço** ocorre sob o lock exclusivo: o preço gravado é exatamente um dos valores que o evento tinha entre duas alterações, nunca um valor intermediário.
- **Esgotado não é exceção técnica**: é um resultado de negócio (`PurchaseResult.SoldOut`) mapeado para 409. Exceções técnicas (lock timeout, banco fora) viram 5xx e são logadas como `purchase.error`, nunca como 409 silencioso.
- **Colisão de `code`** (improvável): `UNIQUE` dispara; o serviço gera outro código e repete **somente o INSERT** dentro da mesma transação (savepoint), sem soltar o lock.
- **Precedência de erros da API** (401 → 422 → 404 → 409) é preservada pela ordem acima; a autenticação (401) acontece antes, no filtro de segurança.

---

## 5. Diagrama de sequência — compras concorrentes

Três compras chegam ao mesmo tempo para um evento com 1 vaga restante. O lock enfileira as transações; cada uma conta **depois** de obter o lock.

```mermaid
sequenceDiagram
    autonumber
    box rgb(219,234,254) Entrada
    participant V as Vitrine (participante)
    participant P as API de parceiros
    end
    box rgb(220,252,231) Domínio
    participant S as PurchaseService
    end
    box rgb(243,232,255) Dados
    participant DB as PostgreSQL
    end

    par Vitrine
        V->>S: comprar(evento E)
    and Parceiro 1
        P->>S: comprar(evento E)
    and Parceiro 2
        P->>S: comprar(evento E)
    end
    S->>DB: T1: SELECT E FOR UPDATE (obtém)
    S->>DB: T2: SELECT E FOR UPDATE (espera)
    S->>DB: T3: SELECT E FOR UPDATE (espera)
    S->>DB: T1: count = 4 de 5, INSERT ticket pending, INSERT payment_job
    S->>DB: T1: COMMIT (libera lock)
    S-->>V: 202 pending
    S->>DB: T2: obtém lock, count = 5 de 5
    rect rgb(254,226,226)
    S->>DB: T2: ROLLBACK
    S-->>P: 409 sold_out
    end
    S->>DB: T3: obtém lock, count = 5 de 5
    rect rgb(254,226,226)
    S->>DB: T3: ROLLBACK
    S-->>P: 409 sold_out
    end
```

Com 30 compras e lotação 5, as cinco primeiras a obter o lock recebem 202 e as 25 seguintes, 409. **Qual** compra ganha é indeterminado; **quantas** ganham é determinado.

---

## 6. Como cada cenário concorrente é protegido

| Cenário | Operações | Mecanismo | Resultado garantido |
|---|---|---|---|
| Compras simultâneas | compra × compra | P2 (ambas `FOR UPDATE`) | Serializadas; `count` sempre atualizado (P5) |
| Vitrine × API | compra(storefront) × compra(partner) | Mesmo `PurchaseService`, mesmo lock | Canal não muda o protocolo (INV-013) |
| Alteração de lotação durante compras | `changeCapacity` × compra | Ambas `FOR UPDATE`; `changeCapacity` conta ocupadas sob lock e rejeita `nova < ocupadas` | Nenhuma redução abaixo das ocupadas; compras seguintes usam a lotação nova |
| Alteração de preço durante compras | `changePrice` × compra | Ambas `FOR UPDATE` | Cada ingresso grava o preço antigo **ou** o novo, conforme a ordem de commit; nunca muda depois |
| Cancelamento durante compras | `cancel` × compra | Ambas `FOR UPDATE` | Compra antes do cancelamento: ingresso criado e depois transicionado na mesma transação do cancelamento. Compra depois: vê `cancelled` → 404 `event_not_available` |
| Cancelamento durante confirmação de pagamento | `cancel` (`FOR UPDATE`) × worker (`FOR SHARE`) | P2 × P3 se excluem | Worker antes: `confirmed` → depois vira `refunded`. Worker depois: ingresso já `cancelled`, `UPDATE ... WHERE status='pending'` afeta 0 linhas → ignorado |
| Check-ins simultâneos do mesmo ingresso | check-in × check-in | P3 (`FOR SHARE`, compatíveis) + `UPDATE tickets SET checked_in=true WHERE id=? AND status='confirmed' AND NOT checked_in` | O PostgreSQL trava a linha do ingresso no primeiro UPDATE; o segundo reavalia o `WHERE` na versão nova e afeta 0 linhas → "já utilizado" |
| Liberação de vaga após recusa | worker(declined) × compra | Worker `FOR SHARE` espera compras em curso; `pending → declined` sai do `count` | Compra seguinte enxerga a vaga liberada. Se a compra contar antes do commit da recusa, vê ocupação **maior** (conservador): nunca causa overbooking |

---

## 7. Análise de interleavings críticos

A tabela usa `X ≺ Y` para "X fez commit antes de Y obter o lock".

| # | Interleaving | Estado final | Invariante |
|---|---|---|---|
| I1 | Compra₁ ≺ Compra₂, lotação 1 | 1 `pending`, Compra₂ → 409 | INV-001 ✅ |
| I2 | ReduzLotação(5→3) com 4 ocupadas ≺ Compra | Redução rejeitada (3 < 4); compra avalia com lotação 5 | INV-001 ✅ |
| I3 | Compra ≺ ReduzLotação(5→4) com 4 ocupadas antes | Compra → 5 ocupadas; redução 5→4 rejeitada (4 < 5) | INV-001 ✅ |
| I4 | AlteraPreço(100→150) ≺ Compra | Ingresso com 15000 | INV-008 ✅ |
| I5 | Compra ≺ AlteraPreço | Ingresso com 10000; não muda após alteração | INV-008 ✅ |
| I6 | Cancelamento ≺ Compra | Compra → 404 `event_not_available` | INV-005 ✅ |
| I7 | Compra ≺ Cancelamento | Ingresso `pending` → `cancelled` dentro da transação do cancelamento | INV-T01 ✅ |
| I8 | Worker(approve) ≺ Cancelamento | `confirmed` → `refunded` | INV-007, INV-012 ✅ |
| I9 | Cancelamento ≺ Worker(approve) | Worker: `UPDATE ... WHERE status='pending'` = 0 linhas; job `done` com `ignored_not_pending` | INV-007 ✅ |
| I10 | Cancelamento ≺ Check-in | Check-in lê evento `cancelled` sob `FOR SHARE` → "Evento cancelado" | INV-009 ✅ |
| I11 | Check-in ≺ Cancelamento | Entrada liberada antes do instante de cancelamento; depois o ingresso vira `refunded` com `checked_in=true` (OPEN-012) | INV-009 ✅ (check-in ocorreu com evento ativo) |
| I12 | Check-in₁ ∥ Check-in₂ (mesmo ingresso) | Um afeta 1 linha (liberado), outro 0 (já utilizado) | INV-010 ✅ |
| I13 | Worker(decline) ∥ Compra (evento lotado) | Se o decline confirmar antes do lock da compra, a vaga é reaproveitada; senão a compra recebe 409 | INV-001 ✅ (nunca excede) |
| I14 | Worker processa o mesmo job duas vezes (reinício) | Segunda execução: ingresso não está `pending` → no-op; job já `done` | Idempotência ✅ |

### 7.1 Ausência de deadlock

Todas as transações que travam mais de um tipo de linha seguem `events → tickets`. O cancelamento trava `events` e depois os `tickets` do evento; o worker trava `payment_jobs` (linha própria, via `SKIP LOCKED`), depois `events` (`FOR SHARE`), depois o ingresso. Como **nenhuma** transação espera por linhas de `payment_jobs` além do próprio worker, o grafo de espera não fecha ciclo. Se mesmo assim o PostgreSQL detectar deadlock (`40P01`), a transação é desfeita, o erro é logado (`tx.deadlock`) e: na compra → 503 sem efeito parcial; no worker → job permanece `scheduled` e é reprocessado.

---

## 8. Check-in concorrente

```mermaid
sequenceDiagram
    autonumber
    participant O1 as Operador 1
    participant O2 as Operador 2
    participant C as CheckInService
    participant DB as PostgreSQL
    O1->>C: check-in(E, código X)
    O2->>C: check-in(E, código X)
    C->>DB: T1: SELECT E FOR SHARE
    C->>DB: T2: SELECT E FOR SHARE (compatível)
    C->>DB: T1: UPDATE tickets SET checked_in=true WHERE code=X AND event_id=E AND status='confirmed' AND NOT checked_in
    C->>DB: T2: mesmo UPDATE (espera o lock da linha X)
    C->>DB: T1: COMMIT (1 linha)
    C-->>O1: Entrada liberada
    rect rgb(254,226,226)
    C->>DB: T2: reavalia WHERE na versão nova: 0 linhas
    C->>DB: T2: relê o ingresso para escolher a mensagem
    C-->>O2: Ingresso já utilizado
    end
```

A precedência das mensagens (R10) é aplicada **antes** do UPDATE usando os dados lidos sob o lock do evento, e **reaplicada** sobre a releitura quando o UPDATE afeta 0 linhas. Detalhes: [architecture.md §17](../architecture.md#17-check-in).

---

## 9. Estratégia de validação automatizada

| Teste | Como | Esperado |
|---|---|---|
| CONC-01 | 30 threads/requests simultâneos via HTTP na API de parceiros, lotação 5, barreira de largada (`CountDownLatch`/`Promise.all`) | 5 × 202, 25 × 409, `count(pending+confirmed) = 5` |
| CONC-02 | Repetir CONC-01 em **evento novo**, segunda rodada no mesmo ambiente | Mesmo resultado (sem estado residual) |
| CONC-03 | 15 vitrine + 15 API simultâneas | Total aceito = lotação |
| CONC-04 | Rajada de compras + redução de lotação concorrente | Nunca `ocupadas > lotação` em nenhum instante amostrado e no final |
| CONC-05 | 10 check-ins simultâneos do mesmo código | 1 liberado, 9 "já utilizado" |
| CONC-06 | Cancelamento concorrente com jobs vencendo | Nenhum ingresso `confirmed`/`pending` após o commit do cancelamento; nenhum `cancelled` volta a `confirmed` |
| CONC-07 | Teste de regressão do isolamento: forçar `REPEATABLE READ` em um teste negativo e mostrar overbooking | Documenta por que P5 é obrigatório (teste marcado como "demonstração") |

Rodam **contra PostgreSQL real** (serviço `db-test` do Compose), repetidos N vezes (proposta: 20) no gate de concorrência para reduzir a chance de passar por sorte. **Demonstração arquitetural** (este documento) ≠ **evidência empírica** (relatório do gate).

## 10. Referências técnicas

Consultadas a partir de conhecimento prévio da documentação oficial; **não foram acessadas em tempo real nesta sessão** (ver limitação em [architecture.md §27](../architecture.md#27-riscos-e-limitações)).

- PostgreSQL Documentation — *Chapter 13. Concurrency Control*: §13.2 Transaction Isolation (Read Committed: snapshot por comando e reavaliação de linhas atualizadas concorrentemente), §13.3 Explicit Locking (row-level locks `FOR UPDATE`/`FOR SHARE`, deadlocks). https://www.postgresql.org/docs/current/mvcc.html
- PostgreSQL Documentation — *SELECT, The Locking Clause* (`NOWAIT`, `SKIP LOCKED`). https://www.postgresql.org/docs/current/sql-select.html#SQL-FOR-UPDATE-SHARE
- PostgreSQL Documentation — *Runtime config: lock_timeout*. https://www.postgresql.org/docs/current/runtime-config-client.html
- Spring Framework Reference — *Transaction Management* (`@Transactional`, `isolation`, propagação). https://docs.spring.io/spring-framework/reference/data-access/transaction.html
