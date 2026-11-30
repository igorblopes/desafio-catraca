# Catraca — Fronteiras transacionais

> Para cada operação que altera estado: pré-condições, dados lidos e alterados, o que precisa ser atômico, conflitos possíveis, comportamento em falha e invariantes preservados. O protocolo de locks referenciado (P1–P9) está em [concurrency.md §3](concurrency.md#3-protocolo-único-de-lock-por-evento). Ponto de entrada: [architecture.md](../architecture.md).

> [!NOTE]
> **Documento de planejamento (Passo 02), mantido como histórico.** A implementação verificada na `main` (2026-11-30) está em [as-built.md](as-built.md) (§11), com as fronteiras conferidas no código.

> **Legenda de cores:** 🟦 Entrada · 🟩 Domínio · 🟧 Assíncrono · 🟪 Dados · 🟨 Externo · 🟥 Risco · ⬜ Infraestrutura

---

## 1. Visão geral

O diagrama mostra a regra central: **nenhuma transação espera o gateway**. A compra fecha em milissegundos; o "tempo do gateway" é um `due_at` gravado no banco e consumido depois por outra transação curta.

```mermaid
flowchart LR
    subgraph T1["Transação 1: compra (ms)"]
        A["lock evento"]:::dados --> B["conta ocupadas"]:::proc --> C["INSERT ticket pending"]:::dados --> D["INSERT payment_job due_at"]:::msg
    end
    R["HTTP 202"]:::entrada
    W["espera 2 a 40 s<br/>fora de qualquer transação"]:::risco
    subgraph T2["Transação 2: resultado (ms)"]
        E["claim job SKIP LOCKED"]:::msg --> F["lock evento FOR SHARE"]:::dados --> G["UPDATE ticket WHERE status pending"]:::proc --> H["job done"]:::msg
    end
    T1 --> R
    T1 --> W --> T2

    classDef entrada fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
    classDef proc fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef msg fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
    classDef dados fill:#F3E8FF,stroke:#9333EA,color:#581C87
    classDef risco fill:#FEE2E2,stroke:#DC2626,color:#7F1D1D
```

---

## 2. Operações

Convenções: **L=X** lock exclusivo no evento (`FOR UPDATE`), **L=S** lock compartilhado (`FOR SHARE`), **—** sem lock de evento.

| # | Operação | Pré-condições | Dados lidos | Dados alterados | Limite transacional (atômico) | Concorrência | Falha | Invariantes |
|---|---|---|---|---|---|---|---|---|
| T-01 | **Compra de ingresso** (vitrine e API) | Corpo válido; cartão válido; evento `published`; ocupadas < lotação | `events` (L=X), `count tickets` | INSERT `tickets` (`pending`), INSERT `payment_jobs` | Lock + contagem + insert do ingresso + insert do job, numa transação | Outras compras, alteração de lotação/preço, cancelamento | Qualquer erro → ROLLBACK total: nenhum ingresso, nenhum job | INV-001, 002, 005, 008, 013 |
| T-02 | **Reserva de vaga** | — | — | — | É **a mesma** transação T-01: a vaga é "reservada" pelo ingresso `pending`, não por registro separado | — | — | INV-002 |
| T-03 | **Captura do preço vigente** | — | `events.price_cents` sob L=X | `tickets.price_cents` | Dentro de T-01 | Alteração de preço (L=X) | — | INV-008 |
| T-04 | **Criação da tarefa de pagamento** | Ingresso criado em T-01 | Decisão do `CardPolicy` (fora da tx) | INSERT `payment_jobs` | Dentro de T-01 (sem dual write) | `PK = ticket_id` impede job duplicado | ROLLBACK de T-01 | Todo `pending` tem exatamente um job |
| T-05 | **Confirmação de pagamento** | Job `scheduled` com `due_at <= now()`, outcome `approved` | job (`FOR UPDATE SKIP LOCKED`), `events` (L=S), ingresso | `tickets.status: pending→confirmed`; job `done` | Claim + lock + UPDATE condicional + job `done` | Cancelamento (L=X), outra instância do worker (SKIP LOCKED) | ROLLBACK → job continua `scheduled`, `attempts+1`; reprocessado | INV-007, transição válida |
| T-06 | **Recusa de pagamento** | Idem, outcome `declined` | Idem | `pending→declined`; job `done` | Idem | Idem | Idem | INV-003 |
| T-07 | **Liberação de vaga** | — | — | — | **Implícita** em T-06 e T-11/T-13: a vaga deixa de contar quando o status sai de `pending`/`confirmed`. Não há operação separada | — | — | INV-003 (sem contador que possa divergir) |
| T-08 | **Alteração de lotação** | Dono; evento não `cancelled`; nova lotação > 0 e ≥ ocupadas | `events` (L=X), `count` via `OccupancyQuery` | `events.capacity` | Lock + contagem + UPDATE | Compras, cancelamento | Rejeição de negócio (código/mensagem PENDENTE) ou ROLLBACK | INV-001 |
| T-09 | **Alteração de preço** | Dono; evento não `cancelled`; preço > 0 | `events` (L=X) | `events.price_cents` | Lock + UPDATE | Compras | ROLLBACK | INV-008 (ingressos não são tocados) |
| T-10 | **Check-in** | Organizador dono; código informado | `events` (L=S), ingresso | `tickets.checked_in=true`, `checked_in_at` | Lock S + precedência + UPDATE condicional | Outro check-in do mesmo ingresso, cancelamento | 0 linhas → mensagem pela precedência; erro técnico → ROLLBACK | INV-009, 010, 015 |
| T-11 | **Cancelamento de evento** | Dono; evento `published` | `events` (L=X) | `events.status='cancelled'`, `cancelled_at`; ingressos `pending→cancelled` e `confirmed→refunded` em lote | **Tudo numa transação** ([ADR-007](../adrs/ADR-007-event-cancellation.md)) | Compras, worker, check-in, edição | ROLLBACK total: evento continua `published`, nenhum ingresso muda | INV-004..007, 012, T01 |
| T-12 | **Estorno de ingresso** | Ingresso `confirmed` de evento que está sendo cancelado | — | `confirmed→refunded` | Parte de T-11 | — | — | INV-012 |
| T-13 | **Cancelamento de ingresso pendente** | Ingresso `pending` de evento que está sendo cancelado | — | `pending→cancelled` | Parte de T-11 | Worker tentando aplicar resultado (bloqueado por L=X) | — | INV-007 |
| T-14 | Criação, edição e publicação de evento | Dono (edição/publicação); `draft` para publicar; não `cancelled` para editar | `events` (L=X em edição/publicação) | `events` | UPDATE condicional (`WHERE status <> 'cancelled'`) | Cancelamento | Rejeição se `cancelled` | INV-006 |
| T-15 | Cadastro de participante | E-mail único | `users` | INSERT `users` | Uma instrução | Cadastro duplicado concorrente | `UNIQUE` → erro de negócio "e-mail já cadastrado" (mensagem PENDENTE) | — |

**O que pode ocorrer depois (fora da transação):** a resposta do gateway (T-05/T-06), os logs e a atualização da tela (recarregar a página). **O que nunca pode ocorrer depois:** a transição de ingressos no cancelamento (T-11), a captura do preço (T-03) e a criação do job (T-04).

---

## 3. Rollback

- Toda transação usa `@Transactional` (Spring) com `rollbackFor = Exception.class`. Resultados de negócio (esgotado, indisponível, já utilizado) são **valores de retorno**, não exceções, para que o caminho feliz e as rejeições não dependam de rollback implícito.
- Rejeições de negócio ainda fazem ROLLBACK explícito (nada foi escrito) e liberam o lock imediatamente.
- Nenhuma transação faz efeitos fora do banco (HTTP, e-mail, fila externa). Por isso rollback é sempre completo.

## 4. Prevenção de deadlocks

1. Ordem fixa `events → tickets` (P4).
2. Cancelamento atualiza ingressos com **um único** `UPDATE ... WHERE event_id = ?` (não linha a linha em ordem arbitrária).
3. O worker trava apenas **um** job por transação.
4. `lock_timeout` de 5 s (P9) transforma espera anômala em erro observável.
5. Teste de integração dedicado (CONC-06) roda cancelamento × worker × check-in em paralelo.

## 5. Tratamento de conflitos transacionais

| Erro PostgreSQL | Origem provável | Tratamento |
|---|---|---|
| `55P03` lock_not_available (timeout) | Contenção anormal | Compra/escrita do organizador: HTTP 503 genérico, log `tx.lock_timeout`; worker: retry no próximo ciclo |
| `40P01` deadlock_detected | Violação do protocolo (bug) | Igual ao anterior + alerta no log; deve aparecer **zero** vezes nos gates |
| `23505` unique_violation em `tickets.code` | Colisão de código | Gera novo código e repete o INSERT (savepoint) |
| `23505` em `users.email` | Cadastro duplicado | Erro de validação para o usuário |
| `23514` check_violation | Bug (transição/valor inválido) | 500 + log `tx.constraint_violation`; o banco é a última barreira |
