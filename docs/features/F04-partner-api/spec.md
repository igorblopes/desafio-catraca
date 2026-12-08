# F04 — API de parceiros · Spec

> F04 é um **adaptador HTTP** do contrato fixo `/api/partner/*`: autentica por `X-Api-Key`, valida o corpo, delega a compra ao mesmo `PurchaseService` da vitrine e traduz resultados para status e códigos literais. Não tem regra própria de compra, vagas ou filtro de eventos. Roda em paralelo com F05 (W4).

> **Legenda de cores:** ⬜ Fundação · 🟩 Feature sequencial · 🟦 Feature paralela · 🟧 Checkpoint · 🟨 Parceiro externo · 🟥 Risco

## 1. Identificação

| Campo | Valor |
|---|---|
| Feature / Wave | F04 / W4 (paralela com F05) |
| Versão / Status | 0.2.0 / Rascunho |
| Fontes | [PRD §17, §24, §25.4, §26.4](../../PRD.md#17-f04--api-de-parceiros); [integration-contracts.md §4–5](../../architecture/integration-contracts.md#5-contrato-externo-obrigatório-api-de-parceiros); ADR-008, 009 (**Proposed**); **[P04] 7.25 (contrato completo)** |
| Plano / Contrato | [plan.md](plan.md) / [contract.md](contract.md) |

## 2. Objetivo

Permitir que parceiros listem eventos, comprem e consultem ingressos pelo contrato fixo, com exatamente as mesmas regras da vitrine.

## 3. Contexto de negócio

Canais com regras diferentes foram uma das causas da falha anterior (INV-013). A API só pode **adaptar**: qualquer regra própria é uma segunda fonte de verdade.

## 4. Escopo

As três rotas do contrato, autenticação, validação do corpo, precedência de erros, mapeamento de `PurchaseResult`, DTOs próprios, consulta de ingressos de qualquer canal, prova de concorrência oficial (duas rodadas) e preparação do comando `npm run eval:concurrency`.

## 5. Fora de escopo

Lógica de compra, pagamento, lotação ou filtro de eventos; vínculo da compra com conta de participante; gestão de parceiros; rate limiting; envio de e-mail ao `buyerEmail`; frontend.

## 6. Atores

Parceiro (sistema externo com chave).

## 7. Requisitos associados

RF-002, RF-020, RF-021, RF-022; RNF-003, RNF-005, RNF-006.

## 8. Regras de negócio

| Regra | Texto | Uso em F04 |
|---|---|---|
| R02, R05, R06, R08, R09 | Texto no [brief](../../brief.md) | Ver [PRD §32.1](../../PRD.md#321-regras-de-negócio) |
| R07 | [P02] | Via `PurchaseService` |
| R11 | [P02][P03] | Cancelado não listado nem vendido (via F02/F03); prova em F06 |

## 9. Invariantes

INV-013 (mesmas regras), INV-001 (via F03). O contrato **não pode** ser alterado.

## 10. Referências arquiteturais

C-02, C-03 (com DIV-03), C-06, C-09; ADR-009 (sem acesso a persistência); integration-contracts §5.1 (precedência).

## 11. Dependências

DEP-004 (F01: CAP-F01-003), DEP-005 (F02: CAP-F02-001), DEP-006 (F03: CAP-F03-001..003). Validação: VAL-002 (com F05, IC-W4), VAL-004 (F06), VAL-006 (F07), VAL-009 (vitrine × API).

## 12. Provides

| Campo | CAP-F04-001 Contrato HTTP de parceiros |
|---|---|
| Responsabilidade | Expor as 3 rotas fixas com campos, status, códigos e precedência literais |
| Provedor / Consumidores | F04 / parceiro externo (e, por leitura de estado, os XAC de F05, F06, F07) |
| Interface | HTTP (§20) |
| Entrada / Saída | §20 |
| Pré-condições | `X-Api-Key` válida |
| Pós-condições | Compra 202 ⇒ ingresso `pending` canal `partner`, `participant_id` nulo, `buyer_email` gravado |
| Erros | 401 `unauthorized`, 422 `invalid_request`, 404 `event_not_available`, 409 `sold_out`, 404 `ticket_not_found` |
| Invariantes | INV-013; corpo de erro `{"error": "<codigo>"}` |
| Transação | Nenhuma própria; a compra usa T-01 |
| Aceite | AC-F04-001..016 |

## 13. Consumes

| Capacidade | Provedor | Finalidade | Interface | Comportamento esperado | Indisponibilidade | XAC |
|---|---|---|---|---|---|---|
| CAP-F01-003 | F01 | Autenticar | filtro de `/api/partner/**` + `PartnerAuthenticator` | 401 antes de tudo; `partnerId` no contexto | 401 impossível | XAC-F01-F04-001 |
| CAP-F02-001 | F02 | Listar eventos | `EventQueries.listPublished()` | mesmo conjunto da vitrine, inclusive esgotados | `GET /events` sem fonte | XAC-F02-F04-001 |
| CAP-F03-001 | F03 | Comprar | `PurchaseService.purchase` com `channel=PARTNER` | `PurchaseResult` tipado | proibido criar compra própria | XAC-F03-F04-001..005, XAC-M-005, 006 |
| CAP-F03-002 | F03 | Consultar ingresso | `TicketQueries.findById` | qualquer canal | sem consulta | XAC-F03-F04-002 |
| CAP-F03-003 | F03 | Vagas | `availableSeats` de `PublicEventView` | mesma fórmula | números divergentes | XAC-F03-F07-003 |

## 14. Comportamentos esperados

| ID | Sequência | Resultado | Erros | Critérios |
|---|---|---|---|---|
| B-F04-01 Listar | autenticar → `listPublished` → DTO | 200 lista | 401 | AC-F04-001, 002, 014 |
| B-F04-02 Comprar | (1) autenticar → (2) corpo: JSON válido, `buyerEmail` string com formato de e-mail, `cardNumber` string → (3) `PurchaseService` (cartão 16 dígitos → evento publicado → vagas) → DTO | 202 `{ticketId, code, status:"pending"}` | 401, 422, 404 `event_not_available`, 409 `sold_out` | AC-F04-003, 008..013 |
| B-F04-03 Consultar | autenticar → `findById` (sem filtro de canal ou parceiro) | 200 `{ticketId, code, eventId, status, checkedIn}` | 401, 404 `ticket_not_found` | AC-F04-004, 005 |

**Precedência da compra** ([P04], preservada): 1. autenticação; 2. validação do corpo (inclui cartão); 3. disponibilidade do evento; 4. disponibilidade de vagas.

```mermaid
flowchart TD
    R["POST purchases"]:::par --> A{"chave válida?"}:::chk
    A -->|não| E1["401 unauthorized"]:::risk
    A -->|sim| B{"corpo válido e cartão com 16 dígitos?"}:::chk
    B -->|não| E2["422 invalid_request"]:::risk
    B -->|sim| C{"evento existe e está published? sob lock"}:::chk
    C -->|não| E3["404 event_not_available"]:::risk
    C -->|sim| D{"ocupadas menor que lotação? sob lock"}:::chk
    D -->|não| E4["409 sold_out"]:::risk
    D -->|sim| OK["202 pending"]:::seq
    classDef par fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
    classDef chk fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
    classDef seq fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef risk fill:#FEE2E2,stroke:#DC2626,color:#7F1D1D
```

## 15. Fluxos principais

Parceiro: `GET /events` → `POST purchases` (202 `pending`) → `GET /tickets/{id}` até `confirmed`. O pagamento segue a mesma tabela do gateway da vitrine.

## 16. Fluxos alternativos

Evento esgotado continua listado com `availableSeats: 0` e compra → 409. Ingresso vendido pela vitrine é consultável pela API.

## 17. Cenários de exceção

JSON malformado ou `Content-Type` ausente → 422 `invalid_request`. `eventId` malformado → 404 `event_not_available` (OPEN-P-10, proposta). `ticketId` malformado → 404 `ticket_not_found`. Campos extras no corpo → ignorados. Erro técnico → 500 com corpo `{"error":"internal_error"}` (Sup; fora do contrato fixo).

## 18. Modelo de dados relevante

| Aspecto | Valor |
|---|---|
| Cria / modifica | Nada diretamente (ingresso criado por `PurchaseService`) |
| Consulta | Via `EventQueries` e `TicketQueries` |
| Proibido | Acessar persistência de qualquer módulo; acessar `payments` |
| Migrations | **Nenhuma** (`buyer_email` já na FND, DEC-05); faixa `V4_*` reservada |
| Mapeamento | `id`←`events.id`; `name`←`events.name`; `startsAt`←`events.starts_at`; `priceCents`←`events.price_cents`; `availableSeats`←fórmula única; `ticketId`←`tickets.id`; `code`←`tickets.code`; `eventId`←`tickets.event_id`; `status`←`tickets.status`; `checkedIn`←`tickets.checked_in` |

## 19. Interfaces de integração

Somente consumo (§13). DTOs próprios em `partnerapi.web`; um único `PartnerErrorMapper`.

## 20. Contratos HTTP

> [!CAUTION]
> Contrato **fixo** ([P04] 7.25). Nenhum nome, status, código ou formato abaixo pode ser alterado pela implementação nem por "melhorias" do framework (ex.: envelopes, `snake_case`, `problem+json`).

Todas as rotas exigem o cabeçalho `X-Api-Key`.

**`GET /api/partner/events`** → 200, lista de eventos publicados e não cancelados, **inclusive esgotados**:

```json
[
  { "id": "evt_8f2k", "name": "Meetup", "startsAt": "2026-12-10T20:00:00Z", "priceCents": 10000, "availableSeats": 0 }
]
```

**`POST /api/partner/events/{eventId}/purchases`**

```json
{ "buyerEmail": "ana@example.com", "cardNumber": "4000000000000001" }
```

→ 202:

```json
{ "ticketId": "tkt_51xq", "code": "K7Q2M9XA", "status": "pending" }
```

**`GET /api/partner/tickets/{ticketId}`** → 200 (qualquer canal):

```json
{ "ticketId": "tkt_51xq", "code": "K7Q2M9XA", "eventId": "evt_8f2k", "status": "confirmed", "checkedIn": false }
```

| Condição | HTTP | Código |
|---|---|---|
| Chave ausente ou inválida | 401 | `unauthorized` |
| Corpo inválido | 422 | `invalid_request` |
| Evento indisponível | 404 | `event_not_available` |
| Evento esgotado | 409 | `sold_out` |
| Ingresso inexistente | 404 | `ticket_not_found` |

Corpo de erro: `{"error": "sold_out"}`.

Os identificadores dos exemplos são ilustrativos ([P04]); a implementação usa UUID em texto (Sup). `startsAt` em ISO-8601 com deslocamento explícito, como no exemplo do [brief](../../brief.md); a lista é um array na raiz.

## 21. Fronteiras transacionais

Nenhuma própria; T-01 dentro de `PurchaseService`.

## 22. Controle de concorrência

Herdado de F03. F04 **prova** o comportamento por HTTP: duas rodadas oficiais (XAC-M-005) e disputa vitrine × API (XAC-M-006).

## 23. Segurança

| Tema | Regra |
|---|---|
| Autenticação | `X-Api-Key` comparada por hash; sem sessão, sem CSRF |
| Autorização | Qualquer parceiro válido vê eventos publicados e ingressos de qualquer canal ([P02] "qualquer canal") |
| Validação | Corpo estrito; e-mail com formato válido; cartão 16 dígitos |
| Logging | `partnerId`, nunca a chave; cartão só `last4` |

## 24. Observabilidade

`purchase.accepted` / `purchase.rejected` com `channel=partner` e `reason`; usados como evidência da natureza dos 409 no teste oficial.

## 25. Estratégia de testes

| ID | Objetivo | Critério | Ação | Esperado | Tipo |
|---|---|---|---|---|---|
| TS-F04-001 | Contrato literal | AC-F04-001..007, 014, 015 | rotas, campos, tipos, erros | idêntico ao §20 | CT |
| TS-F04-002 | Precedência | AC-F04-011..013 | combinações de condições inválidas | ordem 401 → 422 → 404 → 409 | CT |
| TS-F04-003 | Fronteira | AC-F04-016 | ArchUnit | `partnerapi` sem persistência nem `payments` | ARCH |
| TS-F04-004 | Dois canais | XAC-F03-F04-* | vitrine e API no mesmo evento | mesma disponibilidade e estados | CT, IT |
| TS-F04-005 | Concorrência oficial | XAC-M-005 | script de duas rodadas | 5/25 por rodada | CONC-01, 02 |
| TS-F04-006 | Vitrine × API | XAC-M-006 | 15 + 15 | 5 aceitas | CONC-03 |

## 26. Critérios de aceite individuais

AC-F04-001..016 .

## 27. Critérios cross-feature

| Critério | Responsável | Momento |
|---|---|---|
| XAC-F01-F04-001, XAC-M-001 | **F04** | W4 |
| XAC-F02-F04-001 | **F04** | W4 |
| XAC-F03-F04-001..005 | **F04** | W4 |
| XAC-M-005, XAC-M-006 | **F04** | W4 (e HML) |
| XAC-F04-F05-002 | **F04** | IC-W4 |
| XAC-F04-F05-001 | F05 | IC-W4 |
| XAC-F04-F06-001, XAC-M-002 | F06 | W5 |
| XAC-M-003, XAC-M-008, XAC-F03-F07-003 | F07 | W6 |

## 28. Restrições de implementação

Não duplicar compra nem controle de vagas; não alterar `tickets`, `events` ou interfaces congeladas (só aditivo, registrado); não editar `SecurityConfig`; não criar migration; não tocar arquivos de F05. F04 pode iniciar sem F05.

## 29. Riscos e decisões em aberto

RISK-007 (contrato "melhorado"), OPEN-P-04 (`startsAt`, array na raiz), OPEN-P-10 (`eventId` malformado), PRISK-06/08 (wave paralela), OPEN-P-08 (ids distintos, coerente com o exemplo).

## 30. Entregáveis esperados

`partnerapi.web` (controllers, DTOs, mapper), testes de contrato, script `scripts/eval/official-concurrency.sh` exposto como `npm run eval:concurrency`, README com chave e exemplos `curl`, handoff.

---

## Notas de implementação (Passo 19, 2026-11-30)

> Seção **acrescentada** na consolidação documental. O texto acima é a especificação original e não foi alterado; esta seção registra o que foi efetivamente implementado, com base no handoff, no relatório e no código da `main` @ `9158041`. Ela não substitui o contrato nem a avaliação.

| Item | Valor |
|---|---|
| Situação | implementada, avaliada e integrada (`COMPLETED` no [project-state.json](../../../project-state.json)) |
| Commit candidato | `33094de` (reavaliado na `main` @ `b00037f`) |
| Relatório mais recente | [EVAL-F04-002-20261130.md](evaluations/EVAL-F04-002-20261130.md) (anterior: EVAL-F04-001, APROVADA_PARCIALMENTE) |
| Integração | PR [#18](https://github.com/igorblopes/desafio-catraca/pull/18), merge `1149585` |
| Handoff de implementação | [HO-F04-001-implementation.md](handoffs/HO-F04-001-implementation.md) |
| Arquitetura implementada | [as-built.md](../../architecture/as-built.md) |

Diferenças entre esta spec e a implementação (registradas no handoff; nenhuma reduz critério de aceite):

- `startsAt` emitido como `Instant.toString()` (ISO-8601 em UTC, `Z`); array na raiz (OPEN-P-04).
- Erro técnico, inclusive lock timeout, responde 500 `{"error":"internal_error"}` (a vitrine responde 503).
- `eventId` malformado é tratado como inexistente (404), depois da validação do corpo.


## Alteração W7 ([CHG-012](../../changes/CHG-012-parallel-wave-w7.md), 2026-12-08)

> Seção **acrescentada**; o texto acima não foi alterado. Versão da spec: 0.3.0.

- **AC-F04-017.** `npm run eval:concurrency` aceita `--env <id>`: com `--base` apontando para outro ambiente local, banco e log do api são lidos **somente leitura** do projeto Compose `catraca-<id>` (`psql` de consulta dentro do container `db`; `docker logs` do `api`), e as verificações deixam de ser `NOT_RUN`. Identificador inválido → saída 2; ambiente inexistente ou banco não saudável → saída 3, antes de qualquer compra. Sem `--env`, o comportamento é o anterior. Item de contrato: CT-F04-022.
- Fora do escopo: ambientes remotos (outra máquina), escrita no ambiente alvo, mudança nas rotas `/api/partner/*`.
