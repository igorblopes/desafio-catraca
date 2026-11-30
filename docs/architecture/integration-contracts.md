# Catraca — Contratos de integração

> Princípios dos contratos **internos** entre módulos do backend, o catálogo conceitual das operações compartilhadas e os **limites** do contrato externo obrigatório da API de parceiros. Não são as specs nem os contratos de avaliação das features (Passo 03 em diante). Decisão: [ADR-009](../adrs/ADR-009-module-integration.md). Ponto de entrada: [architecture.md](../architecture.md).

> [!NOTE]
> **Documento de planejamento (Passo 02), mantido como histórico.** A implementação verificada na `main` (2026-11-30) está em [as-built.md](as-built.md) (§17–§18), com as interfaces reais e o contrato da API de parceiros.

> **Legenda de cores:** 🟦 Entrada · 🟩 Domínio · 🟧 Assíncrono · 🟪 Dados · 🟨 Externo · 🟥 Risco · ⬜ Infraestrutura

---

## 1. Princípios dos contratos internos

1. **API pública por módulo:** cada módulo expõe apenas o pacote `<modulo>.api` (interfaces Java + records imutáveis). Tudo fora dele é interno.
2. **Sem acesso a tabelas alheias:** um módulo só lê/escreve suas tabelas. Exceção única e somente leitura: `dashboard` ([ADR-010](../adrs/ADR-010-dashboard-consistency.md)).
3. **Chamadas síncronas em processo**, participando da transação do chamador (propagação `REQUIRED`). Sem eventos de domínio assíncronos no MVP: não há consumidor que justifique.
4. **Resultados de negócio são tipos** (`sealed interface PurchaseResult permits Accepted, SoldOut, EventNotAvailable`), não exceções.
5. **Inversão de dependência para evitar ciclos:** quem precisa de uma capacidade de um módulo "acima" declara uma porta (`spi`) que o outro implementa.
6. **Mudanças em contratos compartilhados** seguem a regra de [architecture.md §25](../architecture.md#25-desenvolvimento-paralelo-por-agentes): só aditivas durante uma wave; quebras exigem ADR e atualização de todos os consumidores no mesmo PR.

---

## 2. Catálogo de contratos internos

| # | Contrato | Provedor | Consumidores | Entrada | Saída | Erros esperados | Pré-condições | Pós-condições | Invariantes | Transação |
|---|---|---|---|---|---|---|---|---|---|---|
| C-01 | `CurrentActor` | identity | todos os adaptadores HTTP | sessão | `Actor{id, role}` | não autenticado, papel errado | — | — | ator nunca vem do corpo | — |
| C-02 | `PartnerAuthenticator` | identity | partnerapi (filtro) | chave | `Partner{id}` | inválida → 401 | — | — | 401 precede tudo | — |
| C-03 | `EventQueries` | events | events.web, partnerapi, tickets.web | `eventId` / filtros | `EventView` (sem dados internos), lista de publicados com vagas disponíveis | não encontrado | — | somente leitura | vitrine e API listam o mesmo conjunto | leitura |
| C-04 | `EventLocks` | events | tickets, payments, checkin, cancellation | `eventId` (+ `actorId` para dono) | `EventSnapshot{id, organizerId, status, capacity, priceCents, startsAt}` | ausente / não é dono | transação ativa (obrigatório) | lock X ou S mantido até o commit | protocolo P1–P9 | **exige** transação do chamador |
| C-05 | `OccupancyQuery` (spi) | **declarado** em events, **implementado** em tickets | events (lotação), tickets (compra), dashboard | `eventId` | `int occupied` | — | chamar após `EventLocks` | — | INV-001 | dentro da tx do chamador |
| C-06 | `PurchaseService` | tickets | tickets.web (vitrine), partnerapi | `PurchaseCommand{eventId, channel, participantId?, partnerId?, card, buyer?}` | `PurchaseResult` = `Accepted(TicketView)` \| `InvalidRequest` \| `EventNotAvailable` \| `SoldOut` | os da coluna Saída | corpo validado no adaptador | `pending` + job criados atomicamente | INV-001/002/005/008/013 | abre a própria transação |
| C-07 | `CardPolicy` (spi) | declarado em tickets, implementado em payments | tickets | número do cartão | `CardDecision{valid, last4, outcome, delay}` | — | — | sem efeito colateral | número completo não sai do método | fora da tx |
| C-08 | `PaymentScheduler` (spi) | declarado em tickets, implementado em payments | tickets | `ticketId`, `CardDecision` | — | — | ingresso inserido na mesma tx | 1 job por ingresso | sem dual write | dentro da tx de compra |
| C-09 | `TicketQueries` | tickets | tickets.web, partnerapi, checkin | `ticketId` / `code` / `participantId` | `TicketView{id, code, eventId, status, checkedIn, priceCents, channel}` | não encontrado | — | somente leitura | participante só vê os seus (filtro no adaptador) | leitura |
| C-10 | `TicketLifecycle` | tickets | payments, cancellation, checkin | ver ADR-006 | nº de linhas / resultado | transição inválida | lock do evento já obtido (S ou X) | transição registrada com `status_changed_at` | **única** porta de escrita de `tickets` | dentro da tx do chamador |
| C-11 | `PaymentResultProcessor` | payments | PaymentWorker | job | `Applied` \| `IgnoredNotPending` | técnico | job reivindicado | job `done` | INV-007 | abre a própria transação |
| C-12 | `CheckInService` | checkin | checkin.web | `eventId`, `code`, ator | `CheckInResult` (5 resultados da R10) | — | ator dono do evento | `checked_in=true` só em `EntryAllowed` | INV-009/010/015 | abre a própria transação |
| C-13 | `EventCancellationService` | cancellation | cancellation.web | `eventId`, ator | `Cancelled{pendingCancelled, confirmedRefunded}` \| `NotCancellable` | — | dono, `published` | evento e ingressos transicionados no mesmo commit | INV-004..007, 012 | abre a própria transação |
| C-14 | `DashboardQuery` | dashboard | dashboard.web | `eventId`, ator | `EventMetrics{confirmed, pending, checkIns, available, revenueCents, refunded}` | não é dono → 404 | — | uma única instrução SQL | R12 coerente | leitura (`READ ONLY`) |

### 2.1 Operações compartilhadas por vitrine e API de parceiros

Para não duplicar regras (RISK-004 do Passo 01):

| Regra | Implementação única | Vitrine | API |
|---|---|---|---|
| Listar eventos publicados e vagas | `EventQueries.listPublished()` + `OccupancyQuery` | ✅ | ✅ |
| Compra (validação de cartão, disponibilidade, lotação, preço, job) | `PurchaseService` | ✅ | ✅ |
| Consulta de ingresso | `TicketQueries` | ✅ (só dono) | ✅ (qualquer canal) |

Os adaptadores HTTP diferem **apenas** em autenticação, formato de entrada/saída e mapeamento de `PurchaseResult` para status HTTP.

---

## 3. Fronteira Events × Tickets (gestão antes da compra)

A gestão de eventos precisa saber a ocupação para rejeitar redução de lotação, mas a compra (F03) vem depois. Solução:

```mermaid
flowchart LR
    subgraph EV["events (F02)"]
        ES["EventService.changeCapacity"]:::proc
        OQ["OccupancyQuery<br/>porta declarada aqui"]:::proc
    end
    subgraph TK["tickets"]
        IMPL["TicketOccupancyQuery<br/>SELECT count pending+confirmed"]:::proc
        PS["PurchaseService (F03)"]:::proc
    end
    TB[("tabela tickets<br/>criada na fundação")]:::dados

    ES --> OQ
    IMPL -.->|implementa| OQ
    IMPL --> TB
    PS --> TB

    classDef proc fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef dados fill:#F3E8FF,stroke:#9333EA,color:#581C87
```

- A **tabela `tickets`**, a enum de status, `TicketOccupancyQuery` e `EventLocks` são entregues numa **fundação compartilhada** antes de F02 e F03 (recomendação para o PRD; a formalização de waves é do Passo 03).
- Antes de F03, a contagem retorna 0 (nenhum ingresso), e F02 já é testável inserindo ingressos por fixture SQL.
- O critério cross-feature "redução de lotação abaixo das ocupadas é rejeitada **com compras reais**" só pode ser verificado integralmente depois de F03.

---

## 4. Mapeamento de resultados para HTTP

| Resultado interno | Vitrine (rotas internas, proposta) | API de parceiros (contrato do brief) |
|---|---|---|
| sem autenticação | 401 | **401 `unauthorized`** |
| `InvalidRequest` (corpo, cartão inválido) | 422 | **422 `invalid_request`** |
| `EventNotAvailable` (inexistente, rascunho, cancelado) | 404 | **404 `event_not_available`** |
| `SoldOut` | 409 | **409 `sold_out`** |
| `Accepted` | 202 | **202** |
| ingresso inexistente | 404 | **404 `ticket_not_found`** |

---

## 5. Contrato externo obrigatório: API de parceiros

> [!CAUTION]
> Contrato **fixo**. As rotas, status e códigos abaixo vêm do texto do Passo 02 (que os atribui ao brief). **Campos, tipos, valores, cabeçalhos, formato do corpo de erro e exemplos são PENDENTES (brief indisponível)** e **não foram inventados**. Nenhuma decisão desta arquitetura pode alterar o contrato.

| Método | Rota | Sucesso | Erros |
|---|---|---|---|
| `GET` | `/api/partner/events` | 200 (formato PENDENTE) | 401 `unauthorized` |
| `POST` | `/api/partner/events/{eventId}/purchases` | **202** | 401 `unauthorized` → 422 `invalid_request` → 404 `event_not_available` → 409 `sold_out` (nesta precedência) |
| `GET` | `/api/partner/tickets/{ticketId}` | 200 (formato PENDENTE) | 401 `unauthorized`, 404 `ticket_not_found` |

### 5.1 Precedência na compra

```mermaid
flowchart TD
    R["POST /api/partner/events/eventId/purchases"]:::entrada --> A{"chave válida?"}:::proc
    A -->|não| E401["401 unauthorized"]:::risco
    A -->|sim| B{"corpo válido e cartão válido?"}:::proc
    B -->|não| E422["422 invalid_request"]:::risco
    B -->|sim| C{"evento existe e está publicado?<br/>sob lock"}:::dados
    C -->|não| E404["404 event_not_available"]:::risco
    C -->|sim| D{"ocupadas menor que lotação?<br/>sob lock"}:::dados
    D -->|não| E409["409 sold_out"]:::risco
    D -->|sim| OK["202 ingresso pending"]:::proc

    classDef entrada fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
    classDef proc fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef dados fill:#F3E8FF,stroke:#9333EA,color:#581C87
    classDef risco fill:#FEE2E2,stroke:#DC2626,color:#7F1D1D
```

- A validação de corpo (422) acontece **antes** de consultar o evento. Consequência: corpo inválido para evento inexistente → 422 (é o que a precedência manda).
- `{eventId}` malformado (não UUID): **decisão pendente** entre 404 `event_not_available` (evento "indisponível") e 422. Proposta: 404, porque o identificador faz parte da rota, não do corpo. Confirmar no brief.

### 5.2 Limites arquiteturais do contrato

| Elemento | Situação | Regra arquitetural |
|---|---|---|
| Nome do cabeçalho de autenticação | PENDENTE | Configurável em um único ponto (`PartnerAuthFilter`) |
| Campos do corpo da compra | PENDENTE | DTO próprio do `partnerapi`, separado do DTO da vitrine |
| Campos da resposta (ingresso, evento) | PENDENTE | DTO próprio; status com os valores literais `pending`, `confirmed`, `declined`, `cancelled`, `refunded` |
| Formato do corpo de erro | PENDENTE | `PartnerErrorMapper` único |
| Representação de valores monetários e datas | PENDENTE | Conversão só no DTO; domínio usa centavos e `Instant` |
| Visibilidade de ingressos | Qualquer canal (texto do Passo 02) | Sem filtro por `partner_id` |

**Proteção contra alteração acidental:** testes de contrato literais (status, códigos, nomes de campos) gerados a partir do texto do brief quando disponível ([testing-strategy.md](testing-strategy.md#4-testes-de-integração)).
