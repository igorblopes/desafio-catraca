# Catraca — Processamento assíncrono de pagamentos e cancelamento

> Como a compra responde **sem esperar o gateway**, como o resultado simulado é aplicado depois, como respostas tardias são neutralizadas e como o cancelamento convive com pagamentos em andamento. Decisões: [ADR-005](../adrs/ADR-005-async-payments.md) e [ADR-007](../adrs/ADR-007-event-cancellation.md). Ponto de entrada: [architecture.md](../architecture.md).

> [!NOTE]
> **Documento de planejamento (Passo 02), mantido como histórico.** A implementação verificada na `main` (2026-11-30) está em [as-built.md](as-built.md) (§12–§13); a faixa rápida implementada é 2–4 s, dentro dos 2–5 s do brief.

> **Legenda de cores:** 🟦 Entrada · 🟩 Domínio · 🟧 Assíncrono · 🟪 Dados · 🟨 Externo · 🟥 Risco · ⬜ Infraestrutura

---

## 1. Comportamento obrigatório do gateway simulado

Indicado no texto do Passo 02 (confirmar literalmente no brief):

| Final do cartão | Resultado | Intervalo |
|---|---|---|
| `0001` | Aprovado | 2–5 s |
| `0002` | Recusado | 2–5 s |
| `0003` | Aprovado | 30–40 s |
| `0004` | Recusado | 30–40 s |
| Outros | Recusado | 2–5 s |

- **Cartão inválido** é rejeitado **antes** da criação do ingresso (HTTP 422 `invalid_request` na API). A **regra de validade** (quantidade de dígitos, Luhn, só dígitos?) é **PENDENTE (brief)**. Até lá a arquitetura isola a regra em `CardPolicy`, de modo que trocá-la não afeta outro código.
- Garantias **obrigatórias do brief** (indicadas): resposta da compra sem aguardar o gateway; confirmação/recusa posterior; resposta tardia não reativa ingresso cancelado.
- Melhorias **propostas pela arquitetura** (não são requisitos do brief): durabilidade da fila após reinício, idempotência do processamento, observabilidade por `result_note`.

---

## 2. Alternativas comparadas

| Critério | Executor em memória (`@Async`/`ScheduledExecutor` com `sleep`) | Tarefas agendadas em memória (`TaskScheduler.schedule(at)`) | 🟩 Fila persistida no banco (`payment_jobs` + polling) | Transactional Outbox + relay | Broker externo (RabbitMQ/Kafka) |
|---|---|---|---|---|---|
| Durabilidade | ❌ perde tudo no reinício | ❌ idem | ✅ job no banco | ✅ | ✅ |
| Dual write (ingresso × agendamento) | 🟥 existe: commit ok + agendamento falha (ou vice-versa) | 🟥 existe | ✅ eliminado: mesmo commit | ✅ eliminado | 🟥 existe sem outbox |
| Recuperação após falha | Ingressos `pending` para sempre (vaga presa) | Idem | ✅ jobs vencidos são processados na volta | ✅ | ✅ |
| Duplicidade | Baixa | Baixa | Controlada por `SKIP LOCKED` + transição condicional | Exige consumidor idempotente | Exige consumidor idempotente |
| Threads presas | 🟥 uma thread dormindo até 40 s por compra | Não | Não | Não | Não |
| Complexidade | Baixa | Baixa | **Baixa/média** (uma tabela, um `@Scheduled`) | Média (outbox + relay + consumidor) | Alta (container extra, configuração, DLQ) |
| Adequação ao MVP (8–12 h) | ⚠️ simples, mas frágil | ⚠️ | ✅ | ⚠️ excessivo: o "destino" seria o próprio banco | ❌ infraestrutura sem necessidade |

**Decisão:** **fila persistida no banco**. Ela **é** um outbox em que o consumidor está no mesmo processo e o "envio" é a aplicação do resultado. Não há broker porque não há outro serviço para receber mensagens.

---

## 3. Desenho

```mermaid
flowchart LR
    PS["PurchaseService<br/>(tickets)"]:::proc
    CP["CardPolicy<br/>SimulatedGateway"]:::ext
    SCH["PaymentScheduler<br/>(payments)"]:::msg
    DB[("payment_jobs<br/>tickets")]:::dados
    W["PaymentWorker<br/>@Scheduled a cada 500 ms"]:::msg
    PR["PaymentResultProcessor"]:::msg
    TL["TicketLifecycle<br/>confirm / decline"]:::proc

    PS -->|"1 valida cartão, recebe outcome e atraso"| CP
    PS -->|"2 na mesma tx da compra"| SCH
    SCH -->|"INSERT job due_at"| DB
    W -->|"3 busca vencidos SKIP LOCKED"| DB
    W --> PR
    PR -->|"4 transição condicional"| TL
    TL --> DB

    classDef proc fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef msg fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
    classDef dados fill:#F3E8FF,stroke:#9333EA,color:#581C87
    classDef ext fill:#FEF9C3,stroke:#CA8A04,color:#713F12
```

### 3.1 Responsabilidades

| Item | Responsável | Regra |
|---|---|---|
| Decidir resultado e atraso | 🟨 `SimulatedGateway` (implementa `CardPolicy`) | Função do final do cartão + sorteio uniforme no intervalo. Sem estado |
| Agendar | 🟧 `PaymentScheduler` | INSERT em `payment_jobs` **dentro** da transação da compra |
| Executar em background | 🟧 `PaymentWorker` (`@Scheduled(fixedDelay=500ms)` no processo do backend) | Busca até N jobs com `due_at <= now()` e processa **um por transação** |
| Aplicar o resultado | 🟧 `PaymentResultProcessor` → 🟩 `TicketLifecycle` | `FOR SHARE` no evento; `UPDATE ... WHERE status='pending'` |

### 3.2 Pseudocódigo do worker

```text
every 500ms:
    repeat até 20 vezes ou fila vazia:
        BEGIN (READ COMMITTED)
            job = SELECT * FROM payment_jobs
                  WHERE state='scheduled' AND due_at <= now()
                  ORDER BY due_at
                  LIMIT 1
                  FOR UPDATE SKIP LOCKED
            se job vazio: COMMIT; sair
            ev = EventLocks.lockForShare(ticket.eventId)
            changed = TicketLifecycle.applyPaymentResult(job.ticketId, job.outcome)
                       # UPDATE tickets SET status = :novo, status_changed_at = now()
                       # WHERE id = :id AND status = 'pending'
            job.state = 'done'; job.processed_at = now()
            job.result_note = changed ? 'applied_' + outcome : 'ignored_not_pending'
        COMMIT
        log payment.result_applied | payment.late_response_ignored
    em exceção: ROLLBACK; UPDATE payment_jobs SET attempts = attempts+1 (tx separada); log payment.error
```

### 3.3 Duplicidade, falhas e retry

| Situação | Tratamento |
|---|---|
| Duas instâncias/threads do worker | `FOR UPDATE SKIP LOCKED`: cada job é pego por uma só |
| Reinício no meio do processamento | Transação desfeita; job continua `scheduled` e é retomado (recuperação de tarefas interrompidas ✅) |
| Mesmo job aplicado duas vezes | Segunda vez: ingresso não está `pending` → 0 linhas; job já `done` → nem é selecionado |
| Erro técnico (banco indisponível) | Retry no próximo ciclo; `attempts` registra; após 10 tentativas o log sobe para `ERROR` (sem desistir: um `pending` eterno prenderia vaga) |
| Job para ingresso já cancelado | `ignored_not_pending` (resposta tardia) |

### 3.4 Atrasos configuráveis

| Propriedade | Padrão (modo oficial) | Testes | Observação |
|---|---|---|---|
| `catraca.gateway.fast-range` | `2s..4s` | `100ms..300ms` | Finais `0001`, `0002`, outros |
| `catraca.gateway.slow-range` | `30s..40s` | `1s..1500ms` | Finais `0003`, `0004` |
| `catraca.payments.poll-interval` | `500ms` | `100ms` | — |

- O **modo padrão** (Compose do avaliador) usa os intervalos oficiais. O modo reduzido só é ativado por **perfil de teste** explícito (`SPRING_PROFILES_ACTIVE=test`), nunca por padrão.
- **Margem operacional:** latência máxima até o status mudar = atraso sorteado + intervalo de polling (≤ 0,5 s) + tempo de transação (ms). O brief exige o cartão `0001` **confirmado em até 5 s** e o gateway respondendo "entre 2 e 5 segundos": por isso a faixa rápida é sorteada em **2–4 s** ([BRF-02](../product/brief-reconciliation.md)). Pagamento lento: ≤ ~40,6 s (o fluxo do avaliador observa aos 45 s).
- Sorteio: intervalo fechado, resolução de milissegundos; semente fixável em teste (`catraca.gateway.seed`) para reprodutibilidade.

---

## 4. Diagramas de sequência

### 4.1 Pagamento aprovado (final 0001)

```mermaid
sequenceDiagram
    autonumber
    box rgb(219,234,254) Entrada
    participant C as Cliente (vitrine ou parceiro)
    end
    box rgb(220,252,231) Domínio
    participant PS as PurchaseService
    end
    box rgb(254,249,195) Externo
    participant GW as SimulatedGateway
    end
    box rgb(255,237,213) Assíncrono
    participant W as PaymentWorker
    end
    box rgb(243,232,255) Dados
    participant DB as PostgreSQL
    end

    C->>PS: comprar(evento, cartão ...0001)
    PS->>GW: evaluate(cartão)
    GW-->>PS: approved, atraso 3,2 s
    PS->>DB: tx: lock evento, conta, INSERT ticket pending, INSERT job due_at = agora + 3,2 s
    PS-->>C: 202 status pending
    Note over C,DB: Nenhuma transação aberta durante a espera
    W->>DB: tx: job vencido SKIP LOCKED, evento FOR SHARE
    W->>DB: UPDATE ticket pending para confirmed (1 linha), job done
    C->>PS: recarrega / GET ingresso
    PS-->>C: status confirmed
```

### 4.2 Pagamento recusado (final 0002 ou outro)

```mermaid
sequenceDiagram
    autonumber
    participant C as Cliente
    participant PS as PurchaseService
    participant GW as SimulatedGateway
    participant W as PaymentWorker
    participant DB as PostgreSQL

    C->>PS: comprar(cartão ...0002)
    PS->>GW: evaluate
    GW-->>PS: declined, atraso 2,5 s
    PS->>DB: tx: INSERT ticket pending (ocupa vaga), INSERT job
    PS-->>C: 202 pending
    W->>DB: tx: UPDATE ticket pending para declined, job done
    rect rgb(220,252,231)
    Note over DB: A vaga deixa de contar: count considera só pending e confirmed
    end
    C->>PS: GET ingresso
    PS-->>C: status declined
```

### 4.3 Pagamento lento (final 0003)

```mermaid
sequenceDiagram
    autonumber
    participant C as Cliente
    participant PS as PurchaseService
    participant W as PaymentWorker
    participant DB as PostgreSQL

    C->>PS: comprar(cartão ...0003)
    PS->>DB: tx: ticket pending, job due_at = agora + 35 s
    PS-->>C: 202 pending (em milissegundos)
    loop a cada 500 ms durante cerca de 35 s
        W->>DB: busca jobs vencidos (nenhum deste ingresso)
    end
    Note over C,DB: Durante a espera a vaga continua ocupada e o painel mostra 1 pendente
    W->>DB: tx: pending para confirmed
    C->>PS: GET ingresso
    PS-->>C: confirmed
```

### 4.4 Cancelamento antes da resposta do gateway

```mermaid
sequenceDiagram
    autonumber
    box rgb(219,234,254) Entrada
    participant O as Organizador
    end
    box rgb(220,252,231) Domínio
    participant X as EventCancellationService
    end
    box rgb(255,237,213) Assíncrono
    participant W as PaymentWorker
    end
    box rgb(243,232,255) Dados
    participant DB as PostgreSQL
    end

    Note over DB: ticket T pending, job vence em 30 s
    O->>X: cancelar evento E
    X->>DB: tx: SELECT E FOR UPDATE
    X->>DB: UPDATE events SET status cancelled
    X->>DB: UPDATE tickets: pending para cancelled, confirmed para refunded
    X->>DB: COMMIT (instante do cancelamento)
    X-->>O: 200 evento cancelado
    Note over W,DB: job de T continua scheduled
    W->>DB: tx: job vencido, E FOR SHARE
    rect rgb(254,226,226)
    W->>DB: UPDATE ticket WHERE status pending: 0 linhas
    W->>DB: job done, ignored_not_pending
    end
```

### 4.5 Resposta tardia após o cancelamento já concluído (e corrida com o cancelamento)

```mermaid
sequenceDiagram
    autonumber
    participant X as EventCancellationService
    participant W as PaymentWorker
    participant DB as PostgreSQL

    X->>DB: T1: SELECT E FOR UPDATE (obtém)
    W->>DB: T2: claim job de T, SELECT E FOR SHARE (espera T1)
    X->>DB: T1: E cancelled, T pending para cancelled
    X->>DB: T1: COMMIT
    W->>DB: T2: obtém lock S, vê E cancelled
    rect rgb(254,226,226)
    W->>DB: T2: UPDATE ticket WHERE status pending: 0 linhas
    end
    W->>DB: T2: job done, ignored_not_pending, COMMIT
    Note over X,DB: T nunca volta a confirmed: a transição cancelled para confirmed não existe e o UPDATE é condicional
```

---

## 5. Cancelamento de evento

### 5.1 Alternativas

| Critério | 🟩 1. Tudo numa transação | 2. Evento cancelado + transição assíncrona dos ingressos |
|---|---|---|
| Consistência | Total no commit: nenhum estado intermediário visível | Janela de até 10 s com evento `cancelled` e ingressos ainda `confirmed`/`pending` |
| Indicadores na janela | Sem janela | Precisa de regra extra (ex.: tratar `confirmed` de evento cancelado como receita 0) |
| Duração da transação | Proporcional ao nº de ingressos do evento: um `UPDATE` em lote; pequenos eventos ⇒ milissegundos | Curta |
| Complexidade | Baixa | Média: job de cancelamento, retry, monitoramento do prazo de 10 s |
| Risco com respostas tardias | Nenhum (L=X bloqueia o worker) | Worker pode confirmar `pending` entre os dois passos se não checar o evento |
| Observabilidade | Um log `event.cancelled` com contagens | Dois logs + acompanhamento do prazo |

**Decisão:** **alternativa 1**. A janela de 10 s do brief é um **limite**, não um requisito de assincronia; cumprir em uma transação de milissegundos atende e elimina estados intermediários ([ADR-007](../adrs/ADR-007-event-cancellation.md)).

### 5.2 Instante do cancelamento

O evento é considerado cancelado **no commit** da transação T-11. Antes do commit ninguém vê nada; depois, tudo é visível ao mesmo tempo: status do evento, ingressos transicionados, vagas = 0, remoção da vitrine e da API.

### 5.3 Pseudocódigo

```text
cancel(eventId, actor):
    BEGIN
        ev = EventLocks.lockForUpdate(eventId)
        se ev ausente ou ev.organizerId != actor.id     -> 404 (não revela existência)
        se ev.status != 'published'                     -> rejeição de negócio (mensagem PENDENTE)
        EventCancellation.markCancelled(eventId)         # UPDATE events SET status='cancelled', cancelled_at=now() WHERE id=? AND status='published'
        counts = TicketLifecycle.cancelAllForEvent(eventId)
            # UPDATE tickets SET status = CASE status WHEN 'pending' THEN 'cancelled' WHEN 'confirmed' THEN 'refunded' END,
            #        status_changed_at = now()
            # WHERE event_id = ? AND status IN ('pending','confirmed')
    COMMIT
    log event.cancelled {eventId, cancelledPending, refundedConfirmed}
```

### 5.4 Cenários concorrentes

| Cenário | Resultado |
|---|---|
| Compra iniciada durante o cancelamento | Espera o lock X; depois vê `cancelled` → 404 `event_not_available` (ou ganhou o lock antes e seu ingresso foi transicionado no lote) |
| Gateway aprovando durante o cancelamento | Worker espera o lock S; aplica antes (`confirmed` → `refunded` no lote) ou depois (0 linhas, ignorado) |
| Gateway recusando durante o cancelamento | Antes: `declined` (não entra no lote, já não ocupa vaga). Depois: ingresso já `cancelled`, recusa ignorada |
| Check-in durante o cancelamento | Espera o lock S; depois → "Evento cancelado" |
| Edição durante o cancelamento | Ambos X; edição depois → rejeitada (INV-006) |
| Resposta do gateway após a conclusão | 0 linhas afetadas; `ignored_not_pending` ([§4.5](#45-resposta-tardia-após-o-cancelamento-já-concluído-e-corrida-com-o-cancelamento)) |

### 5.5 Indicadores

Como não há janela assíncrona, o painel lido depois do commit mostra imediatamente receita sem os estornados, `Estornados` = antigos confirmados, `Pendentes` = 0 e vagas disponíveis = 0.

---

## 6. Referências técnicas

Não acessadas em tempo real nesta sessão (ver [architecture.md §27](../architecture.md#27-riscos-e-limitações)).

- PostgreSQL Documentation — *SELECT, The Locking Clause* (`SKIP LOCKED` para filas). https://www.postgresql.org/docs/current/sql-select.html#SQL-FOR-UPDATE-SHARE
- Spring Framework Reference — *Task Execution and Scheduling* (`@Scheduled`, `fixedDelay`). https://docs.spring.io/spring-framework/reference/integration/scheduling.html
- Chris Richardson — *Pattern: Transactional outbox*. https://microservices.io/patterns/data/transactional-outbox.html
