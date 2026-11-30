# F03 — Compra de ingressos e pagamentos · Spec

> F03 é o **núcleo transacional** do Catraca: vende um ingresso por operação sem jamais exceder a lotação, responde na hora com o ingresso `pending` e aplica depois, de forma assíncrona, o resultado do gateway simulado. O mesmo `PurchaseService` atende a vitrine (aqui) e a API de parceiros (F04). Também entrega "Meus ingressos" do participante.

> **Legenda de cores:** ⬜ Fundação · 🟩 Feature sequencial · 🟦 Feature paralela · 🟧 Assíncrono e checkpoint · 🟨 Externo simulado · 🟥 Risco

## 1. Identificação

| Campo | Valor |
|---|---|
| Feature / Wave | F03 / W3 |
| Versão / Status | 0.2.0 / Rascunho |
| Fontes | [PRD §16, §25.3, §26.2–26.3](../../PRD.md#16-f03--compra-de-ingressos-e-pagamentos); [concurrency.md](../../architecture/concurrency.md); [async-processing.md](../../architecture/async-processing.md); C-05..C-11; ADR-003..006 (**Proposed**); [P04] 7.24 |
| Plano / Contrato | [plan.md](plan.md) / [contract.md](contract.md) |

## 2. Objetivo

Criar ingressos `pending` que ocupam vaga no mesmo commit em que o pagamento é agendado, e levá-los a `confirmed` ou `declined` sem nenhuma transação esperando o gateway.

## 3. Contexto de negócio

Falha F1 (overbooking) e o risco de canais com regras diferentes (INV-013). Um único núcleo, um único lock e uma única máquina de estados para os dois canais.

## 4. Escopo

Compra pela vitrine (participante logado, um ingresso por operação); validação do cartão (exatamente 16 dígitos, [P04]) antes de criar o ingresso; reserva imediata (ingresso `pending` ocupa vaga); resposta sem aguardar o gateway; código único; preço histórico; associação ao participante; suporte ao canal `partner` sem participante (`partnerId`, `buyerEmail`); gateway simulado com a tabela oficial; worker com aplicação condicional; liberação de vaga na recusa; "Meus ingressos" e detalhe; controle de concorrência; proteção contra transições inválidas.

## 5. Fora de escopo

Contrato HTTP de parceiros (F04); check-in (F05); cancelamento de evento (F06); quantidade > 1; cancelamento pelo participante; gateway real; e-mail; atualização em tempo real (recarregar a página atualiza).

## 6. Atores

Participante; Gateway simulado (adaptador interno); Parceiro (indireto, por F04).

## 7. Requisitos associados

RF-012..RF-019, RF-021; RNF-002, RNF-004, RNF-006, RNF-007, RNF-009, RNF-011; AC-ENG-007.

## 8. Regras de negócio

| Regra | Texto | Uso em F03 |
|---|---|---|
| R03, R05, R06, R08, R09 | Texto no [brief](../../brief.md) | Ver [PRD §32.1](../../PRD.md#321-regras-de-negócio) |
| R07 | [P02] lotação | Lock + contagem + insert |
| R11 | [P02][P03] resposta tardia não reativa | UPDATE condicional (lado do pagamento) |
| R13 | [P02] isolamento | Ingressos só do dono |

**Gateway simulado** ([P04], preservado):

| Final do cartão | Resultado | Intervalo padrão |
|---|---|---|
| 0001 | Aprovado | 2–5 s |
| 0002 | Recusado | 2–5 s |
| 0003 | Aprovado | 30–40 s |
| 0004 | Recusado | 30–40 s |
| Outros | Recusado | 2–5 s |

Cartão válido = string com **exatamente 16 dígitos** `^[0-9]{16}$` ([P04]); espaços, hífens, letras, 15 ou 17 dígitos → inválido. Luhn **não** é exigido (o exemplo `4000000000000001` é aceito). Status públicos literais: `pending`, `confirmed`, `declined`, `cancelled`, `refunded`.

## 9. Invariantes

INV-001, 002, 003, 005, 007 (lado do worker), 008, 013, 014.

## 10. Referências arquiteturais

T-01..T-07; P1–P9; C-05..C-11; ADR-004 (lock pessimista, `READ COMMITTED`), ADR-005 (`payment_jobs` + worker), ADR-006 (transições condicionais). Todos **Proposed**.

## 11. Dependências

DEP-002 (F01: CAP-F01-001, 002, 004); DEP-003 (F02: CAP-F02-001, 002); FND (CAP-FND-002..005). Validação: VAL-001 (F02 × F03, executada aqui).

## 12. Provides

| Campo | CAP-F03-001 Compra | CAP-F03-002 Ingressos consultáveis | CAP-F03-003 Ocupação real | CAP-F03-004 Pagamento assíncrono | CAP-F03-005 Preço histórico |
|---|---|---|---|---|---|
| Responsabilidade | Um ingresso `pending` + job no mesmo commit | Ingressos reais com código único, consultáveis por id/código | Vagas = lotação − (pending+confirmed), 0 se cancelado | Gateway + worker com aplicação condicional | `price_cents` gravado na compra |
| Consumidores | F04 | F04, F05, F06 | F04, F07 | F06 | F07 |
| Interface | `tickets.api.PurchaseService.purchase(PurchaseCommand)` | `TicketQueries` (FND) sobre ingressos reais | `EventQueries.availableSeats` via `OccupancyQuery` | `CardPolicy`, `PaymentScheduler`, `PaymentWorker`, `PaymentResultProcessor` | coluna `tickets.price_cents` |
| Entrada | `PurchaseCommand{eventId, channel, participantId?, partnerId?, buyerEmail?, cardNumber}` | `ticketId` / `code` | `eventId` | job vencido | — |
| Saída | `PurchaseResult` = `Accepted(TicketView)` · `InvalidRequest(field)` · `EventNotAvailable` · `SoldOut` | `TicketView` | `int` | `Applied` · `IgnoredNotPending` | `long` |
| Pré-condições | corpo já validado pelo adaptador (formato); ator resolvido | — | — | job `scheduled` e `due_at <= now()` | — |
| Pós-condições | `Accepted` ⇒ ingresso `pending`, job agendado, vaga ocupada | — | — | ingresso `confirmed`/`declined` só se ainda `pending`; job `done` | nunca muda |
| Erros | resultados de negócio, não exceções; técnicos → 5xx | ausente → vazio | — | técnico → retry, `attempts+1` | — |
| Invariantes | INV-001, 002, 005, 008, 013 | INV-014 (filtro no adaptador) | INV-001..004 | INV-007 | INV-008 |
| Transação | abre a própria (T-01) | leitura | do chamador ou leitura | uma por job (T-05, T-06) | dentro de T-01 |
| Aceite | AC-F03-001..005, 012, 013, 018 | AC-F03-003, 015, 016 | AC-F03-001, 007, 018 | AC-F03-006..011, 017, 020 | AC-F03-014 |

**Precedência no núcleo** (mesma para os dois canais): cartão inválido (`InvalidRequest`) → evento inexistente ou ≠ `published` (`EventNotAvailable`, sob lock) → ocupadas ≥ lotação (`SoldOut`, sob lock) → `Accepted`. A autenticação e o formato do corpo são verificados antes, pelo adaptador.

## 13. Consumes

| Capacidade | Provedor | Finalidade | Interface | Indisponibilidade | XAC |
|---|---|---|---|---|---|
| CAP-F01-001, 002, 004 | F01 | Participante comprador | `CurrentActor`, prefixo `/api/me/**` | sem compra pela vitrine | XAC-F01-F03-001, 002 |
| CAP-F02-001, 002 | F02 | Evento publicado, preço e lotação sob lock | `EventQueries`, `EventLocks` | nada a vender | XAC-F02-F03-001..007 |
| CAP-FND-002..005 | FND | Lock, ocupação, transições, leitura | FND §19 | F03 não começa | — |

## 14. Comportamentos esperados

| ID | Pré | Sequência | Resultado / pós | Erros | Critérios |
|---|---|---|---|---|---|
| B-F03-01 Comprar (vitrine) | participante logado | (fora da tx) `CardPolicy.evaluate` → (tx) `lockForUpdate` → status → `countOccupied` → `createPending(price = evento.priceCents)` → `schedule(due_at = now + atraso sorteado)` → commit | 202 `{ticketId, code, status:"pending", eventId, priceCents}` em < 1 s | 422 `invalid_request`, 404 `event_not_available`, 409 `sold_out` | AC-F03-001..005, 012, 013 |
| B-F03-02 Aplicar resultado | job vencido | `SKIP LOCKED` → `lockForShare` → `confirm`/`decline` → job `done` com nota | `confirmed`/`declined`; vaga liberada na recusa | 0 linhas → `ignored_not_pending` | AC-F03-006..010, 017 |
| B-F03-03 Meus ingressos | participante | `listByParticipant(ator)` | lista com status (valor na API, rótulo na tela), evento, código, preço, `checkedIn` | — | AC-F03-015 |
| B-F03-04 Detalhe | participante | `findById` e conferência `participantId == ator` | 200 | 404 `ticket_not_found` (alheio ou inexistente) | AC-F03-016 |
| B-F03-05 Recuperação | reinício | worker retoma jobs `scheduled` vencidos | um único resultado por ingresso | — | AC-F03-020 |

## 15. Fluxos principais

```mermaid
sequenceDiagram
    autonumber
    box rgb(219,234,254) Entrada
    participant P as Participante ou F04
    end
    box rgb(220,252,231) Domínio
    participant S as PurchaseService
    end
    box rgb(254,249,195) Externo simulado
    participant G as SimulatedGateway
    end
    box rgb(255,237,213) Assíncrono
    participant W as PaymentWorker
    end
    participant DB as PostgreSQL
    P->>S: purchase(cmd)
    S->>G: evaluate(cartão)
    G-->>S: válido, resultado, atraso
    S->>DB: tx: evento FOR UPDATE, conta, INSERT ticket pending, INSERT job
    S-->>P: Accepted (pending) em milissegundos
    W->>DB: tx: job vencido SKIP LOCKED, evento FOR SHARE
    W->>DB: UPDATE ticket WHERE status pending, job done
```

Nenhuma transação fica aberta durante o atraso do gateway ([transaction-boundaries.md §1](../../architecture/transaction-boundaries.md#1-visão-geral)).

## 16. Fluxos alternativos

Recusa (`0002`, `0004`, outros) → `declined`, vaga volta. Lento (`0003`, `0004`) → `pending` por 30–40 s, vaga ocupada nesse período.

## 17. Cenários de exceção

| Cenário | Comportamento |
|---|---|
| Cartão inválido | 422; nenhum ingresso; nenhum job; vagas inalteradas |
| Evento rascunho, cancelado, inexistente ou id malformado | 404 `event_not_available` |
| Sem vagas | 409 `sold_out`; nunca 500 |
| Lock timeout / deadlock | 503 genérico; log; nenhum efeito parcial |
| Job processado duas vezes | segunda vez no-op |
| Ingresso já `cancelled`/`refunded` quando o job vence | `ignored_not_pending` (prova integrada em F06) |

## 18. Modelo de dados relevante

| Aspecto | Valor |
|---|---|
| Cria | `tickets` (via `TicketLifecycle.createPending`), `payment_jobs` |
| Modifica | `tickets.status` `pending→confirmed/declined` (via `TicketLifecycle`); `payment_jobs.state` |
| Consulta | `events` (sob lock), `tickets` |
| Proibido | `UPDATE tickets` fora de `TicketLifecycle`; atualizar `price_cents`; persistir o número completo do cartão (só `card_last4`) |
| Fonte de verdade | ingresso: `tickets`; pagamento: `payment_jobs` |
| Migrations | nenhuma prevista; faixa `V3_*` |
| Integridade | `payment_jobs.ticket_id` PK (um job por ingresso); `UNIQUE(code)` |

## 19. Interfaces de integração

```text
tickets.api
  record PurchaseCommand(UUID eventId, Channel channel, UUID participantId, UUID partnerId,
                         String buyerEmail, String cardNumber)
  sealed interface PurchaseResult permits Accepted, InvalidRequest, EventNotAvailable, SoldOut
    record Accepted(TicketView ticket)
    record InvalidRequest(String field)          // "cardNumber" no núcleo
    record EventNotAvailable()
    record SoldOut()
  interface PurchaseService { PurchaseResult purchase(PurchaseCommand cmd); }
tickets.api.spi (implementados em payments)
  record CardDecision(boolean valid, String last4, Outcome outcome, Duration delay)
  interface CardPolicy { CardDecision evaluate(String cardNumber); }
  interface PaymentScheduler { void schedule(UUID ticketId, CardDecision d); }   // na tx da compra
configuração
  catraca.gateway.fast-range = 2s..4s     (perfil test: 100ms..300ms)  # brief: entre 2 e 5 s; confirmado em até 5 s
  catraca.gateway.slow-range = 30s..40s   (perfil test: 1s..1500ms)
  catraca.payments.poll-interval = 500ms  (perfil test: 100ms)
```

**Congelamento:** `PurchaseService`, `PurchaseCommand`, `PurchaseResult`, `TicketView`, `TicketQueries`, `TicketLifecycle.markCheckedIn`, `EventLocks`, `PartnerAuthenticator` ficam congelados no merge de F03 (tag `wave-3-done`). Durante W4 só mudanças aditivas.

## 20. Contratos HTTP

| Método e rota | Corpo | Sucesso | Erros |
|---|---|---|---|
| `POST /api/me/events/{eventId}/purchases` | `{"cardNumber":"4000000000000001"}` | 202 `{"ticketId","code","status":"pending","eventId","priceCents"}` | 401, 403, 422 `invalid_request`, 404 `event_not_available`, 409 `sold_out` |
| `GET /api/me/tickets` | — | 200 `[{"ticketId","code","eventId","eventName","status","priceCents","checkedIn","createdAt"}]` | 401, 403 |
| `GET /api/me/tickets/{ticketId}` | — | 200 mesmo objeto | 404 `ticket_not_found` |

Telas: formulário de compra em `/events/:eventId` (campo `data-testid="card-number"`, botão `buy-button`, resultado `purchase-status`); `/me/tickets` mostra, para cada ingresso, o evento, o **rótulo** do status (pendente, confirmado, recusado, cancelado, estornado; `data-testid="ticket-status"`) e o código (R09). Visitante que tenta comprar é levado ao login (Sup, OPEN-P-11).

## 21. Fronteiras transacionais

T-01 (lock + contagem + ingresso + job), T-03 (preço dentro de T-01), T-04 (job dentro de T-01), T-05/T-06 (uma transação por job), T-07 (liberação implícita).

## 22. Controle de concorrência

Protocolo P1–P9 sem exceção. Compras do mesmo evento serializam; eventos diferentes não se bloqueiam. Testes: CONC (nível de serviço, AC-F03-018), CONC-04 (XAC-F02-F03-007); o fluxo HTTP oficial é de F04.

## 23. Segurança

| Tema | Regra |
|---|---|
| Atores | Participante (vitrine); organizador e visitante negados em `/api/me/**` |
| Posse | `participant_id = ator` em lista e detalhe; alheio → 404 |
| Ator | Sempre `CurrentActor`; ids no corpo ignorados |
| Dados sensíveis | Cartão completo nunca persistido nem logado (`last4` apenas) |
| Logging | `purchase.accepted`, `purchase.rejected` (com `reason`), `payment.result_applied`, `payment.late_response_ignored` |

## 24. Observabilidade

Logs acima com `eventId`, `ticketId`, `channel`, `delayMs`; `payment_jobs.result_note` como trilha.

## 25. Estratégia de testes

| ID | Objetivo | Critério | Ação | Esperado | Tipo |
|---|---|---|---|---|---|
| TS-F03-001 | Compra básica | AC-F03-001, 004 | comprar | 1 `pending`; vagas −1 | IT, E2E |
| TS-F03-002 | Sem espera | AC-F03-002 | `0003` | resposta < 1 s | IT |
| TS-F03-003 | Cartão | AC-F03-005 | 15, 17 dígitos, letras, espaços, vazio | 422; nada criado | UT, IT |
| TS-F03-004 | Gateway | AC-F03-006..010 | 5 classes de final | resultado e faixa (perfil test) | ASYNC-01..03 |
| TS-F03-005 | Modo oficial | AC-F03-011 | gate completo | faixas oficiais | ASYNC-07 |
| TS-F03-006 | Rejeições | AC-F03-012, 013 | esgotado, rascunho, cancelado (fixture), inexistente | 409, 404 | IT |
| TS-F03-007 | Preço histórico | AC-F03-014 | compra, muda preço | 10000 mantido | IT |
| TS-F03-008 | Condicional | AC-F03-017 | reprocessar job; job para `cancelled` (fixture) | sem mudança | ASYNC-04, 05 |
| TS-F03-009 | Concorrência | AC-F03-018 | 30 threads, lotação 5, N=20 | 5/25 em todas | CONC |
| TS-F03-010 | Isolamento | AC-F03-016, XAC-F01-F03-001 | P1 × P2 | 404 | IT |
| TS-F03-011 | Reinício | AC-F03-020 | reiniciar `api` com job agendado | processado uma vez | ASYNC-05 |
| TS-F03-012 | Lotação × compras | XAC-F02-F03-004, 007 | reduções com compras reais e concorrentes | nunca ocupadas > lotação | IT, CONC-04 |

## 26. Critérios de aceite individuais

AC-F03-001..020 (AC-F03-019 é Sup; AC-F03-020 é Comp).

## 27. Critérios cross-feature

| Critério | Responsável | Momento |
|---|---|---|
| XAC-F01-F03-001, 002 | **F03** | W3 |
| XAC-F02-F03-001..007 | **F03** | W3 |
| XAC-F03-F04-*, XAC-M-001, 005, 006 | F04 | W4 |
| XAC-F03-F05-* | F05 | W4 |
| XAC-F03-F06-*, XAC-M-002, 007 | F06 | W5 |
| XAC-F03-F07-*, XAC-M-003 | F07 | W6 |

A validação integrada de cancelamento e respostas tardias é do contrato de F06.

## 28. Restrições de implementação

Nenhuma transação aberta durante o atraso; tempos oficiais por padrão e reduzidos **só** com `SPRING_PROFILES_ACTIVE=test`; nenhum caminho de compra fora de `PurchaseService`; nenhum `UPDATE tickets` fora de `TicketLifecycle`; nada de `@Async` com `sleep`.

## 29. Riscos e decisões em aberto

RISK-002 (overbooking), PRISK-09 (modo rápido vazar), OPEN-P-05 resolvido provisoriamente pelo [P04] (16 dígitos; Luhn não exigido: Sup), OPEN-P-08 (ticketId ≠ code, coerente com o exemplo do [P04]), OPEN-P-11 (visitante não compra), DIV-P04-06 (código de 8 caracteres).

## 30. Entregáveis esperados

`tickets.application.PurchaseService`, `payments` (gateway, scheduler, worker, processor), rotas e telas de compra e "Meus ingressos", testes TS-F03-*, interfaces congeladas, tag `wave-3-done`, handoff.

---

## Notas de implementação (Passo 19, 2026-11-30)

> Seção **acrescentada** na consolidação documental. O texto acima é a especificação original e não foi alterado; esta seção registra o que foi efetivamente implementado, com base no handoff, no relatório e no código da `main` @ `9158041`. Ela não substitui o contrato nem a avaliação.

| Item | Valor |
|---|---|
| Situação | implementada, avaliada e integrada (`COMPLETED` no [project-state.json](../../../project-state.json)) |
| Commit candidato | `a366b93` |
| Relatório mais recente | [EVAL-F03-001-20261129.md](evaluations/EVAL-F03-001-20261129.md) |
| Integração | PR [#13](https://github.com/igorblopes/desafio-catraca/pull/13), merge `a55a473` |
| Handoff de implementação | [HO-F03-001-implementation.md](handoffs/HO-F03-001-implementation.md) |
| Arquitetura implementada | [as-built.md](../../architecture/as-built.md) |

Diferenças entre esta spec e a implementação (registradas no handoff; nenhuma reduz critério de aceite):

- Faixa rápida do gateway configurada em **2–4 s** (subconjunto dos 2–5 s do brief), para o `0001` confirmar em até 5 s com o poll de 500 ms (BRF-02).
- Propriedades mantidas com os nomes da FND (`catraca.payments.gateway.fast-range/slow-range`, `catraca.payments.worker.poll-interval`); esta spec as cita abreviadas (`catraca.gateway.*`).
- O cartão é validado antes do evento: id de evento malformado com cartão inválido responde 422.
