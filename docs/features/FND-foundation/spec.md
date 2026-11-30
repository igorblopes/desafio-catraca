# FND — Fundação e harness · Spec

> A FND é a **entrega transversal da wave W0**. Ela não tem tela nem regra de produto exposta ao usuário: entrega o esquema do banco, os contratos internos que todas as features compartilham (lock do evento, contagem de ocupação, transições de ingresso, leitura de ingressos), as convenções (erro, rotas, segurança por prefixo, dinheiro, relógio) e o harness (subir, encerrar, gates, seed). Existe para quebrar o ciclo F02↔F03 e para **congelar** as interfaces que a wave paralela W4 usa.

> **Legenda de cores:** ⬜ Fundação e harness · 🟩 Feature sequencial · 🟦 Feature paralela · 🟧 Checkpoint · 🟥 Risco

## 1. Identificação

| Campo | Valor |
|---|---|
| ID / Nome | FND — Fundação e harness |
| Wave | W0 (sequencial) |
| Versão / Status | 0.2.0 / Rascunho para revisão humana |
| Fontes | [PRD §13.1, §27.1, §27.2](../../PRD.md#131-fnd--fundação-e-harness-entrega-transversal); [architecture.md §10, §15, §24, §25](../../architecture.md); [data-model.md](../../architecture/data-model.md); [integration-contracts.md](../../architecture/integration-contracts.md); ADR-003, 004, 006, 009, 011, 012 (**Proposed**) |
| Plano / Contrato | [plan.md](plan.md) / [contract.md](contract.md) |

## 2. Objetivo

Dar a todas as features um **chão comum verificável**: um único esquema, um único protocolo de lock, uma única porta de escrita de ingressos e um ambiente que sobe, testa e desce com um comando cada.

## 3. Contexto de negócio

A versão anterior falhou porque cada funcionalidade tinha sua própria forma de contar vagas e de mudar status ([PRD §4](../../PRD.md#4-problema-de-negócio)). A FND concentra esses pontos antes que qualquer feature exista: se compra, cancelamento e check-in só conseguem mudar ingressos por `TicketLifecycle` e só conseguem travar eventos por `EventLocks`, as falhas F1–F3 não têm por onde voltar.

## 4. Escopo

| Área | Conteúdo |
|---|---|
| Esquema (`V1_0NN`) | `users`, `events`, `tickets` (com `buyer_email`, DEC-05), `payment_jobs`, `partner_credentials`; `CHECK` dos status literais, canal, `checked_in`; `UNIQUE(code)`; índices |
| Tipos compartilhados (`shared`) | `Money` (centavos), `Clock` injetável, modelo de erro, ids |
| `events` (parcial) | `EventStatus`, `EventSnapshot`, `EventLocks` (C-04), porta `OccupancyQuery` (C-05), `EventCancellation` (só a transição condicional `published→cancelled`, chamada apenas por F06) |
| `tickets` (parcial) | `TicketStatus`, `Channel`, `TicketTransitions`, `TicketLifecycle` com **todas** as transições (C-10), `TicketQueries` (C-09), `TicketOccupancyQuery` (implementa C-05), gerador de código |
| Segurança | `SecurityConfig` por prefixo de rota ([README §3.4](../README.md#34-rotas)); porta `PartnerAuthenticator` declarada (implementação em F01) |
| Harness | Compose (`db`, `api`, `web`, perfil `test`), comandos `up`, `down`, `down:clean`, `gates`, `seed`, `logs`, `db:sql`; gates G1–G7 com relatórios em `reports/`; ArchUnit; seed vazia idempotente com `SeedContributor` |
| Frontend | Esqueleto React + Vite, cliente HTTP único (cookies, CSRF, `{error,message}`), agregador de rotas por feature, `RequireRole` vazio |
| Governança | `AGENTS.md` inicial, `docs/project-state.md` (template), `.env.example`, `.gitignore` |

## 5. Fora de escopo

Qualquer rota de negócio, tela de produto, compra, pagamento, check-in, cancelamento, indicador, contas da seed (F01) e a página de gestão (F02). A FND **não** implementa `PurchaseService` (F03) nem o worker de pagamentos (F03).

## 6. Atores

Nenhum ator de negócio. Consumidores: agentes implementadores (todas as features), avaliadores (harness).

## 7. Requisitos associados

RE-008, RE-009, RE-010, RE-011 (mecanismo), RE-012; RNF-012, RNF-014; suporte estrutural a RNF-005, RNF-006, RNF-007, RNF-008.

## 8. Regras de negócio

A FND não decide regra de produto. Ela **materializa estruturalmente**: R07 (lotação, pelo protocolo de lock e pela ocupação derivada), R10/R11 (pela matriz de transições), R12 (pelos campos de que os indicadores dependem). Texto literal de R01–R13: **PENDENTE** (brief).

## 9. Invariantes

| Invariante | Como a FND o sustenta |
|---|---|
| INV-001, 002, 003 | `EventLocks` + `OccupancyQuery` contando só `pending`+`confirmed` |
| INV-007 | `confirm`/`decline` com `WHERE status='pending'` |
| INV-010, INV-015 | `markCheckedIn` com `WHERE status='confirmed' AND NOT checked_in`, sem tocar `status` |
| INV-008 | `price_cents` do ingresso sem operação de atualização |
| INV-006 | `EventCancellation` só sai de `published`; nada sai de `cancelled` (as transições de edição pertencem a F02) |

## 10. Referências arquiteturais

| Referência | Uso | Status |
|---|---|---|
| ADR-003, data-model.md | Esquema | Proposed (ajustes DIV-P04-05, 06) |
| ADR-004, concurrency.md P1–P9 | `EventLocks`, `READ COMMITTED`, `lock_timeout` 5 s | Proposed |
| ADR-006, architecture.md §15.3 | Matriz de transições | Proposed |
| ADR-009, integration-contracts.md C-04, C-05, C-09, C-10 | Interfaces | Proposed |
| ADR-011, testing-strategy.md §9 | Gates G1–G7 | Proposed |
| ADR-012, architecture.md §24 | Compose, isolamento por worktree | Proposed |

## 11. Dependências

Nenhuma feature. Pré-requisito humano: revisão (ou aceite explícito "assumido") de ADR-003, 004, 006, 009, 011, 012 ([PRD §23 W0](../../PRD.md#23-waves-de-implementação)).

## 12. Provides

| Campo | CAP-FND-001 Esquema | CAP-FND-002 Lock do evento | CAP-FND-003 Ocupação | CAP-FND-004 Transições | CAP-FND-005 Leitura de ingressos | CAP-FND-006 Harness e convenções |
|---|---|---|---|---|---|---|
| Responsabilidade | Tabelas e restrições | Serializar operações por evento | Contar vagas ocupadas | Única escrita de `tickets` | Ler ingressos sem dados internos | Ambiente, gates, erro, rotas, `Money`, `Clock` |
| Consumidores | todas | F02, F03, F05, F06 | F02, F03 | F03, F05, F06 | F03, F04, F05 | todas |
| Interface | Migrations `V1_0NN` | `events.api.EventLocks` | `events.api.spi.OccupancyQuery` | `tickets.api.TicketLifecycle` | `tickets.api.TicketQueries` | scripts `npm`, `shared`, `SecurityConfig` |
| Entrada | — | `eventId` (+ `organizerId`) | `eventId` | ver §19 | `ticketId`, `code`, `participantId` | — |
| Saída | — | `Optional<EventSnapshot>` | `int` | linhas afetadas / `TicketView` | `Optional<TicketView>`, lista | — |
| Pré-condições | — | transação ativa (senão `IllegalStateException`) | chamada **após** `EventLocks` na mesma transação | lock do evento já obtido (S ou X) | — | Docker, Node LTS |
| Pós-condições | — | lock mantido até o commit | — | transição registrada com `status_changed_at` | somente leitura | — |
| Erros | violação de `CHECK` = bug (500) | evento ausente → `Optional.empty()`; timeout → erro técnico | — | transição inválida → 0 linhas (não lança) | ausente → `Optional.empty()` | — |
| Invariantes | status literais | P1–P9 | INV-001..003 | INV-007, 010, 015 | dono filtrado pelo adaptador | — |
| Transação | — | **exige** a do chamador | do chamador | do chamador (`REQUIRED`) | leitura | — |
| Aceite | AC-FND-001 (CT-FND-001) | AC-FND-003 (CT-FND-003) | AC-FND-004 (CT-FND-004) | AC-FND-002 (CT-FND-002) | AC-FND-001 (CT-FND-014) | AC-FND-005, 006, AC-ENG-001..005, 008, 009 |

## 13. Consumes

Nenhuma capacidade de feature. Consome apenas as ferramentas do ambiente (Docker, Node, Maven em container).

## 14. Comportamentos esperados

| Comportamento | Pré-condições | Sequência | Resultado / pós-condições | Erros | Critérios |
|---|---|---|---|---|---|
| B-FND-01 Travar evento | transação ativa | `SELECT ... FROM events WHERE id=? [AND organizer_id=?] FOR UPDATE` (ou `FOR SHARE`) com `SET LOCAL lock_timeout='5s'` | `EventSnapshot` lido sob lock | sem transação → `IllegalStateException`; timeout → erro técnico (`tx.lock_timeout`) | AC-FND-003 |
| B-FND-02 Contar ocupação | lock obtido | `count(*) WHERE event_id=? AND status IN ('pending','confirmed')` | inteiro ≥ 0 | — | AC-FND-004 |
| B-FND-03 Criar ingresso `pending` | lock X | INSERT com `status='pending'`, `checked_in=false`, preço e código informados; colisão de código → novo código e repete só o INSERT (savepoint) | `TicketView` | `CHECK` de canal | AC-FND-002 |
| B-FND-04 Aplicar pagamento | lock S | `UPDATE ... SET status=:destino WHERE id=? AND status='pending'` | `true` se 1 linha | 0 linhas → `false` (tardia/duplicada) | AC-FND-002 |
| B-FND-05 Cancelar em lote | lock X | um `UPDATE ... SET status = CASE status WHEN 'pending' THEN 'cancelled' WHEN 'confirmed' THEN 'refunded' END WHERE event_id=? AND status IN ('pending','confirmed')` | contagens `{pendingCancelled, confirmedRefunded}` | — | AC-FND-002 |
| B-FND-06 Marcar check-in | lock S | `UPDATE ... SET checked_in=true, checked_in_at=now() WHERE id=? AND status='confirmed' AND NOT checked_in` | `true` se 1 linha; `status` inalterado | 0 linhas → `false` | AC-FND-002 |
| B-FND-07 Cancelar evento (`EventCancellation`) | lock X | `UPDATE events SET status='cancelled', cancelled_at=now() WHERE id=? AND status='published'` | `true` se 1 linha | — | AC-FND-002 (célula de evento) |

```mermaid
stateDiagram-v2
    [*] --> pending: createPending
    pending --> confirmed: confirm
    pending --> declined: decline
    pending --> cancelled: cancelAllForEvent
    confirmed --> refunded: cancelAllForEvent
    declined --> [*]
    cancelled --> [*]
    refunded --> [*]
    classDef ok fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef bad fill:#FEE2E2,stroke:#DC2626,color:#7F1D1D
    class pending,confirmed ok
    class declined,cancelled,refunded bad
```

Toda célula fora do diagrama (ex.: `cancelled → confirmed`, `confirmed → confirmed`, check-in em não `confirmed`) afeta **0 linhas**. Check-in é atributo, não estado.

## 15. Fluxos principais

Não aplicável como fluxo de usuário. O fluxo técnico relevante é o da subida: `npm run up` → Compose → `db` saudável → `api` aplica Flyway → seed (contribuições registradas) → `web` saudável.

## 16. Fluxos alternativos

`npm run up` com porta ocupada → falha com mensagem clara e instrução de `CATRACA_HTTP_PORT`. Seed reexecutada → nenhuma linha nova.

## 17. Cenários de exceção

| Cenário | Comportamento |
|---|---|
| `EventLocks` chamado fora de transação | `IllegalStateException` (detectado em teste) |
| Valor de status inválido | `CHECK` rejeita (`23514`) → 500 + log `tx.constraint_violation` |
| Colisão de `code` | Novo código, até 5 tentativas; depois erro técnico |
| Deadlock / lock timeout | Erro técnico logado; nunca resultado de negócio |

## 18. Modelo de dados relevante

Fonte de verdade: [data-model.md](../../architecture/data-model.md), com os ajustes abaixo (propostos, ver [DIV-P04-05/06](../../product/specification-review.md#3-divergências-e-pendências)).

| Tabela | Ajuste em relação ao data-model | Motivo |
|---|---|---|
| `events` | `name` (no lugar de `title`), `venue`, `starts_at`; `description` não entra no MVP; `CHECK (capacity >= 1)`; `CHECK (price_cents > 0)` | [P04] 7.23: nome, data/hora, local, lotação inteira ≥ 1, preço > 0; o campo do contrato de parceiros é `name` |
| `tickets` | `buyer_email text NULL` (obrigatório quando `channel='partner'`, por `CHECK`); `code` alfanumérico maiúsculo de **8** caracteres (Crockford base32) | DEC-05; exemplo `K7Q2M9XA` do [P04] (o data-model propunha 10; Sup) |
| demais | sem mudança | — |

| Aspecto | Regra |
|---|---|
| Cria | Todas as tabelas e índices |
| Escrita futura | `users`/`partner_credentials`: F01; `events`: F02 (status `cancelled` só via `EventCancellation`); `tickets`: só `TicketLifecycle`; `payment_jobs`: F03 |
| Proibido | Qualquer `UPDATE tickets` fora de `TicketLifecycle`; qualquer `FOR UPDATE/SHARE` em `events` fora de `EventLocks` |
| Migrations | `V1_0NN__*.sql`. Faixas das features: F01 `V1_1NN` (reservada; nenhuma prevista), F02 `V2_*`, F03 `V3_*`, F04 `V4_*`, F05 `V5_*`, F06 `V6_*`, F07 `V7_*` |

## 19. Interfaces de integração

Assinaturas conceituais (Java), a serem congeladas no fim de W3 ([PRD §24.1](../../PRD.md#241-partida-comum)):

```text
events.api
  enum EventStatus { DRAFT("draft"), PUBLISHED("published"), CANCELLED("cancelled") }
  record EventSnapshot(UUID id, UUID organizerId, EventStatus status, int capacity, long priceCents, Instant startsAt)
  interface EventLocks {
    Optional<EventSnapshot> lockForUpdate(UUID eventId);
    Optional<EventSnapshot> lockForShare(UUID eventId);
    Optional<EventSnapshot> lockOwnedForUpdate(UUID eventId, UUID organizerId);
    Optional<EventSnapshot> lockOwnedForShare(UUID eventId, UUID organizerId);
  }
  interface EventCancellation { boolean markCancelled(UUID eventId); }      // exige lockForUpdate prévio
events.api.spi
  interface OccupancyQuery { int countOccupied(UUID eventId); }

tickets.api
  enum TicketStatus { PENDING("pending"), CONFIRMED("confirmed"), DECLINED("declined"), CANCELLED("cancelled"), REFUNDED("refunded") }
  enum Channel { STOREFRONT("storefront"), PARTNER("partner") }
  record NewTicket(UUID eventId, Channel channel, UUID participantId, UUID partnerId, String buyerEmail, long priceCents)
  record TicketView(UUID id, String code, UUID eventId, TicketStatus status, boolean checkedIn,
                    long priceCents, Channel channel, UUID participantId, Instant createdAt)
  record CancelCounts(int pendingCancelled, int confirmedRefunded)
  interface TicketLifecycle {
    TicketView createPending(NewTicket t);          // gera code único
    boolean confirm(UUID ticketId);                  // pending -> confirmed
    boolean decline(UUID ticketId);                  // pending -> declined
    CancelCounts cancelAllForEvent(UUID eventId);    // pending -> cancelled, confirmed -> refunded
    boolean markCheckedIn(UUID ticketId);            // checked_in false -> true se confirmed
  }
  interface TicketQueries {
    Optional<TicketView> findById(UUID ticketId);
    Optional<TicketView> findByCode(String code);
    List<TicketView> listByParticipant(UUID participantId);   // ordem created_at desc
  }

identity.api
  record Actor(UUID id, Role role)           // implementação em F01
  interface CurrentActor { Optional<Actor> current(); Actor require(Role role); }
  record Partner(UUID id)
  interface PartnerAuthenticator { Optional<Partner> authenticate(String rawKey); }

shared
  record Money(long cents)  // soma exata, formata "R$ 350,00"
  java.time.Clock como bean
  record ApiError(String error, String message)
```

## 20. Contratos HTTP

Nenhuma rota de negócio. A FND fixa as **regras por prefixo** ([README §3.4](../README.md#34-rotas)) e o formato de erro interno; rotas sem controlador devolvem 404 depois de passar pelas regras de papel.

## 21. Fronteiras transacionais

`EventLocks` e `TicketLifecycle` participam da transação do chamador (`REQUIRED`); nenhum abre transação própria. Isolamento `READ COMMITTED` fixado na configuração do pool/`@Transactional`.

## 22. Controle de concorrência

Protocolo P1–P9 de [concurrency.md §3](../../architecture/concurrency.md#3-protocolo-único-de-lock-por-evento), sem alteração. A FND entrega o mecanismo; a prova empírica (CONC-01..06) acontece nas features.

## 23. Segurança

| Tema | Regra |
|---|---|
| Rotas | Cadeia 1 `/api/partner/**` (filtro de chave, sem sessão, sem CSRF); cadeia 2 `/api/**` (sessão + CSRF); `/api/organizer/**` → ORGANIZER; `/api/me/**` → PARTICIPANT; `/api/public/**` e `/api/auth/**` abertas (exceto `me`/`logout`) |
| Segredos | `.env` fora do Git; `.env.example` só com valores de desenvolvimento |
| Logs | Filtro de mascaramento para cartão (16 dígitos), chave de parceiro, senha, sessão e CSRF |
| Erros | `@RestControllerAdvice` sem stack trace nem mensagem do banco |

## 24. Observabilidade

Logs JSON no stdout com `requestId`; eventos `ticket.transition`, `tx.lock_timeout`, `tx.deadlock`, `tx.constraint_violation` ([architecture.md §23](../../architecture.md#23-observabilidade)). Health em rota de saúde do backend exposta pelo Nginx (proposta: `/api/health`, mapeada para o Actuator).

## 25. Estratégia de testes

| ID | Objetivo | Critério | Dados / ação | Esperado | Tipo |
|---|---|---|---|---|---|
| TS-FND-001 | Constraints | AC-FND-001 | INSERT com status, canal e combinações inválidas | `23514`/`23505` | IT |
| TS-FND-002 | Matriz completa | AC-FND-002 | 5 estados × 4 gatilhos | permitidas 1 linha; demais 0 | UT + IT |
| TS-FND-003 | Lock exige transação | AC-FND-003 | chamar fora de `@Transactional` | exceção | IT |
| TS-FND-004 | Lock serializa | AC-FND-003 | duas transações `lockForUpdate` no mesmo evento | a segunda espera o commit da primeira | IT |
| TS-FND-005 | Ocupação | AC-FND-004 | fixture com os 5 status | conta só pending+confirmed | IT |
| TS-FND-006 | Fronteiras | AC-FND-005 | ArchUnit | sem violações | ARCH |
| TS-FND-007 | Dinheiro e relógio | AC-FND-006 | 10000+10000+15000; `Clock` fixo | 35000; "R$ 350,00" | UT |
| TS-FND-008 | Seed idempotente | AC-ENG-005 | rodar seed 2× | contagens iguais | IT |
| TS-FND-009 | Logs sem segredos | AC-ENG-008 | gerar log com cartão e chave fictícios | mascarados | IT (G7) |

## 26. Critérios de aceite individuais

AC-FND-001..006 ([PRD §27.1](../../PRD.md#271-fundação-w0)). Na W0 também: AC-ENG-001, 002, 003, 004, 005 (mecanismo), 008 (parte de higiene), 009.

## 27. Critérios cross-feature

Não aplicável: a FND não é feature de produto; todos os XAC exigem features reais.

## 28. Restrições de implementação

- Não criar rota, tela nem regra de produto.
- Não implementar `PurchaseService`, worker, check-in ou cancelamento (só as primitivas).
- Todos os tempos do gateway configuráveis desde já, com padrão **oficial** (`2s..4s`, `30s..40s`) e redução só no perfil `test`.
- Nada de container extra (broker, cache).

## 29. Riscos e decisões em aberto

| ID | Item | Proposta |
|---|---|---|
| PRISK-02 | FND crescer e carregar regra de negócio sem avaliação | Escopo fechado nesta spec; contrato próprio |
| DIV-P04-05/06 | Ajustes no esquema (`name`, preço > 0, `buyer_email`, código de 8) | Exigem atualizar ADR-003/data-model na revisão humana |
| DIV-P04-07 | Faixa de migrations (FND `V1_0NN`, F01 `V1_1NN`) | Adotar |
| OPEN-P-13 | Nomes dos comandos | `npm run ...` |
| OPEN-P-02 | ADRs `Proposed` | Revisão antes de iniciar W0 |

## 30. Entregáveis esperados

Migrations `V1_0NN`; módulos `shared`, `events.api`, `tickets.api`/`application` (primitivas), `identity.api` (interfaces); `SecurityConfig`; Compose e scripts; gates G1–G7; ArchUnit; esqueleto do frontend; `AGENTS.md`; `docs/project-state.md`; `.env.example`; README inicial (como subir); handoff da FND.

---

## Notas de implementação (Passo 19, 2026-11-30)

> Seção **acrescentada** na consolidação documental. O texto acima é a especificação original e não foi alterado; esta seção registra o que foi efetivamente implementado, com base no handoff, no relatório e no código da `main` @ `9158041`. Ela não substitui o contrato nem a avaliação.

| Item | Valor |
|---|---|
| Situação | implementada, avaliada e integrada (`COMPLETED` no [project-state.json](../../../project-state.json)) |
| Commit candidato | `2dd9630` |
| Relatório mais recente | [EVAL-FND-001-20261129.md](evaluations/EVAL-FND-001-20261129.md) |
| Integração | PR [#6](https://github.com/igorblopes/desafio-catraca/pull/6), merge `6293b35` |
| Handoff de implementação | [HO-FND-001-implementation.md](handoffs/HO-FND-001-implementation.md) |
| Arquitetura implementada | [as-built.md](../../architecture/as-built.md) |

Diferenças entre esta spec e a implementação (registradas no handoff; nenhuma reduz critério de aceite):

- Esquema completo (5 tabelas) entregue em uma única migration `V1_001__base_schema.sql`; nenhuma feature posterior precisou de migration (as faixas `V1_1NN`/`V<n>_*` não foram usadas).
- Contratos compartilhados (`EventLocks`, `OccupancyQuery`, `EventCancellation`, `TicketLifecycle`, `TicketQueries`, `CurrentActor`, `PartnerAuthenticator`) existem com esses nomes na `main` ([as-built §18](../../architecture/as-built.md#18-provides-e-consumes-interfaces-reais)).
- Gates: o harness tem GATE-01..17; GATE-16 e GATE-17 foram acrescentados em `9432069` (W3).
