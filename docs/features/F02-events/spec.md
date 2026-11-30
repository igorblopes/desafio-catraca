# F02 — Gestão de eventos e vitrine · Spec

> F02 permite que o organizador crie, edite e publique eventos válidos e que qualquer pessoa veja na vitrine apenas o que está à venda ou esgotado. Também fornece a consulta compartilhada de eventos publicados (usada pela API de parceiros), a página de gestão com URL própria (que reúne edição, check-in, cancelamento e painel) e a regra de lotação que nunca cai abaixo das vagas ocupadas.

> **Legenda de cores:** ⬜ Fundação · 🟩 Feature sequencial · 🟦 Feature paralela · 🟧 Checkpoint · 🟥 Risco

## 1. Identificação

| Campo | Valor |
|---|---|
| Feature / Wave | F02 / W2 |
| Versão / Status | 0.2.0 / Rascunho |
| Fontes | [PRD §15, §25.2, §26.1](../../PRD.md#15-f02--gestão-de-eventos-e-vitrine); [architecture.md §15.1, §21](../../architecture.md); C-03, C-04, C-05; ADR-004, 008, 009 (**Proposed**); [P04] 7.23 |
| Plano / Contrato | [plan.md](plan.md) / [contract.md](contract.md) |

## 2. Objetivo

Dar ao organizador o ciclo de vida `draft → published` com dados válidos e ao público uma vitrine coerente com a ocupação real.

## 3. Contexto de negócio

Evento em rascunho visível, data no passado ou lotação reduzida abaixo das vagas vendidas geram vendas impossíveis. A falha F1 (venda acima da lotação) também nasce aqui quando a lotação é editada sem considerar os ingressos.

## 4. Escopo

Criar (nasce `draft`), editar (nome, data e hora de início, local, lotação, preço), publicar; validações (data futura na criação e na edição, lotação inteira ≥ 1, preço > 0); rejeitar redução de lotação abaixo das ocupadas (via `OccupancyQuery`); lista "meus eventos"; página de gestão única `/organizer/events/{id}` (edição, publicação e **seções** registradas por F05, F06 e F07); vitrine `/` e detalhe `/events/{id}`; "Ingressos esgotados" quando vagas = 0; `EventQueries` compartilhada.

## 5. Fora de escopo

Compra e contagem de ocupação (F03, via FND); transição para `cancelled` (F06); check-in (F05); indicadores (F07); despublicação; exclusão de evento; descrição longa, imagens, categorias.

## 6. Atores

Organizador (gestão), Visitante e Participante (vitrine).

## 7. Requisitos associados

RF-003..RF-011; RNF-001, RNF-004.

## 8. Regras de negócio

| Regra | Texto | Uso em F02 |
|---|---|---|
| R01, R03, R04, R05 | Texto no [brief](../../brief.md) | Ver [PRD §32.1](../../PRD.md#321-regras-de-negócio) |
| R02 | Indício [P03]: rascunho não aparece na vitrine | AC-F02-001 |
| R07 | [P02]: lotação nunca ultrapassada | Redução de lotação |
| R11 | [P02][P03]: cancelado não edita nem republica | Garantido pelo `WHERE status <> 'cancelled'` |
| R13 | [P02]: isolamento | Dono no `WHERE` |

## 9. Invariantes

INV-001 (lado da lotação), INV-006, INV-008 (preço novo só para compras futuras), INV-011.

## 10. Referências arquiteturais

T-08, T-09, T-14; P2 (todas as escritas com `lockOwnedForUpdate`); C-03 `EventQueries` **com a correção DIV-03** (esgotados incluídos); ADR-008 (404 para alheio).

## 11. Dependências

DEP-001 (F01: CAP-F01-001, 002); FND (CAP-FND-002, 003). Validação com F03: VAL-001.

## 12. Provides

| Campo | CAP-F02-001 Eventos publicados | CAP-F02-002 Condições comerciais | CAP-F02-003 Evento com posse | CAP-F02-004 Gestão | CAP-F02-005 Página de gestão |
|---|---|---|---|---|---|
| Responsabilidade | Listar e detalhar publicados não cancelados com vagas disponíveis (inclusive 0) | Status, preço vigente, lotação e data sob lock | Achar evento só se o ator for dono | Criar, editar, publicar | URL própria + pontos de extensão |
| Consumidores | F03 (vitrine), F04 | F03 | F05, F06, F07 | F06 (bloqueios verificados aqui) | F05, F06, F07 |
| Interface | `events.api.EventQueries.listPublished()`, `findPublished(id)` | `EventLocks` (FND) → `EventSnapshot` | `EventQueries.findOwned(id, organizerId)`; `EventLocks.lockOwned*` | rotas `/api/organizer/events/**` | registro de seções `managementSections` no frontend |
| Entrada | — / `eventId` | `eventId` | `eventId`, `organizerId` | JSON | `{id, order, visibleWhen(status), Component}` |
| Saída | `PublicEventView{id, name, startsAt, venue, priceCents, availableSeats}` | `EventSnapshot` | `Optional<EventView>` | `EventView` | seção dentro da página |
| Pré-condições | — | transação ativa | — | ator ORGANIZER | — |
| Pós-condições | somente leitura | lock até o commit | — | ver §14 | — |
| Erros | ausente → vazio | — | ausente ou alheio → vazio (404 no HTTP) | 422, 409, 404 | — |
| Invariantes | mesma lista para vitrine e API; `availableSeats = max(0, capacity − occupied)`, `0` se cancelado | P1–P9 | INV-011 | INV-001, 006, 008 | — |
| Transação | leitura | do chamador | leitura | T-08, T-09, T-14 | — |
| Aceite | AC-F02-001, 007, 008 | AC-F02-002, 010, 011 | AC-F02-013, 014 | AC-F02-002..012 | AC-F02-009 |

## 13. Consumes

| Capacidade | Provedor | Finalidade | Interface | Indisponibilidade | XAC |
|---|---|---|---|---|---|
| CAP-F01-001, 002 | F01 | Organizador e papel | `CurrentActor`, prefixo `/api/organizer/**` | F02 bloqueada | XAC-F01-F02-001..003 |
| CAP-FND-002 | FND | Lock em toda escrita | `EventLocks.lockOwnedForUpdate` | sem garantia de lotação | XAC-F02-F03-007 |
| CAP-FND-003 | FND | Ocupadas na redução e na vitrine | `OccupancyQuery` | regra impossível | XAC-F02-F03-003, 004 |

Antes de F03 a ocupação é 0 ou vem de fixture; a validação com compras reais é do contrato de F03 (VAL-001).

## 14. Comportamentos esperados

| ID | Pré | Entrada e validações | Sequência | Resultado / pós | Erros | Critérios |
|---|---|---|---|---|---|---|
| B-F02-01 Criar | ORGANIZER | `name` 1–120, `startsAt` instante ISO-8601 > agora (`Clock`), `venue` 1–200, `capacity` inteiro ≥ 1, `priceCents` inteiro > 0 | validar → INSERT `draft` com `organizer_id` = ator | 201 `EventView` `status="draft"` | 422 `invalid_request` com `fields` | AC-F02-002, 003, 005, 006 |
| B-F02-02 Editar | dono; não cancelado | mesmos campos | `lockOwnedForUpdate` → status ≠ `cancelled` → se `capacity` < ocupadas, rejeitar → UPDATE | 200 `EventView` | 404 `not_found`; 409 `event_cancelled`; 409 `capacity_below_occupied`; 422 | AC-F02-004, 010, 011, 012, 015 |
| B-F02-03 Publicar | dono; `draft` | — | `lockOwnedForUpdate` → `UPDATE ... WHERE status='draft'` | 200 `status="published"`; aparece na vitrine e na API | 404; 409 `invalid_transition` (já publicado); 409 `event_cancelled` | AC-F02-007, 015 |
| B-F02-04 Meus eventos | ORGANIZER | — | `WHERE organizer_id = ator` | lista própria, todos os status | — | AC-F02-013 |
| B-F02-05 Gestão por URL | dono | `eventId` | `findOwned` | dados + status + formulário de edição + seções registradas | 404 | AC-F02-009, 014 |
| B-F02-06 Vitrine | qualquer | — | `listPublished` | publicados não cancelados, ordenados por `startsAt`; `availableSeats`; "Ingressos esgotados" quando 0 | — | AC-F02-001, 007, 008 |
| B-F02-07 Detalhe público | qualquer | `eventId` | `findPublished` | 200 se `published` | 404 `not_found` (rascunho, cancelado, inexistente, id malformado) | AC-F02-016 |

Preço alterado afeta só compras futuras (o ingresso copia o preço na compra — F03). Editar data de evento publicado é permitido, desde que futura.

```mermaid
stateDiagram-v2
    [*] --> draft: criar
    draft --> draft: editar
    draft --> published: publicar
    published --> published: editar, preço, lotação
    published --> cancelled: cancelar (F06)
    cancelled --> [*]
    classDef ok fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef bad fill:#FEE2E2,stroke:#DC2626,color:#7F1D1D
    class draft,published ok
    class cancelled bad
```

## 15. Fluxos principais

Criar → editar → publicar → vitrine; organizador abre `/organizer/events/{id}` diretamente pela URL.

## 16. Fluxos alternativos

Evento esgotado continua na vitrine com "Ingressos esgotados" e botão de compra desabilitado (a compra continua protegida no backend por F03).

## 17. Cenários de exceção

Lotação reduzida concorrendo com compras: ambas pegam `FOR UPDATE`; quem chega depois enxerga o estado novo ([concurrency.md I2, I3](../../architecture/concurrency.md#7-análise-de-interleavings-críticos)). `eventId` malformado → 404.

## 18. Modelo de dados relevante

| Aspecto | Valor |
|---|---|
| Cria / modifica | `events` (exceto `status='cancelled'`, só via `EventCancellation`) |
| Consulta | `events`; ocupação via `OccupancyQuery` |
| Proibido modificar | `tickets`, `payment_jobs`, `users` |
| Fonte de verdade | `events.capacity`, `events.price_cents` (vigente), `events.status` |
| Migrations | Nenhuma prevista (esquema na FND); faixa `V2_*` |
| Integridade | `CHECK (capacity >= 1)`, `CHECK (price_cents > 0)` (FND) |

## 19. Interfaces de integração

```text
events.api
  record PublicEventView(UUID id, String name, Instant startsAt, String venue, long priceCents, int availableSeats)
  record EventView(UUID id, UUID organizerId, String name, Instant startsAt, String venue,
                   int capacity, long priceCents, EventStatus status)
  interface EventQueries {
    List<PublicEventView> listPublished();               // published, inclusive availableSeats = 0
    Optional<PublicEventView> findPublished(UUID eventId);
    Optional<EventView> findOwned(UUID eventId, UUID organizerId);
    List<EventView> listOwned(UUID organizerId);
  }
frontend: src/features/organizer-events/managementSections.ts
  registerManagementSection({ id, order, visibleWhen: (status) => boolean, Component: ({ eventId, status }) => JSX })
```

## 20. Contratos HTTP

| Método e rota | Corpo | Sucesso | Erros |
|---|---|---|---|
| `GET /api/public/events` | — | 200 `[{"id","name","startsAt","venue","priceCents","availableSeats"}]` | — |
| `GET /api/public/events/{id}` | — | 200 mesmo objeto | 404 `not_found` |
| `GET /api/organizer/events` | — | 200 lista de `EventView` | 401, 403 |
| `POST /api/organizer/events` | `{"name","startsAt","venue","capacity","priceCents"}` | 201 `EventView` com `"status":"draft"` | 422 `invalid_request` |
| `GET /api/organizer/events/{id}` | — | 200 `EventView` | 404 `not_found` |
| `PUT /api/organizer/events/{id}` | mesmo corpo da criação | 200 `EventView` | 404, 409 `event_cancelled`, 409 `capacity_below_occupied`, 422 |
| `POST /api/organizer/events/{id}/publish` | — | 200 `EventView` | 404, 409 `invalid_transition`, 409 `event_cancelled` |

Páginas: `/`, `/events/:eventId`, `/organizer/events`, `/organizer/events/new`, `/organizer/events/:eventId` (gestão: edição, check-in, cancelamento e painel na própria página). `data-testid` estáveis: `event-card`, `sold-out-badge`, `available-seats`, `management-status`, `management-section-<id>`.

## 21. Fronteiras transacionais

T-08 (lotação), T-09 (preço), T-14 (criação, edição, publicação), todas com `lockOwnedForUpdate` exceto a criação.

## 22. Controle de concorrência

P2 para toda escrita; contagem **depois** do lock. Prova integrada: XAC-F02-F03-007 (contrato F03).

## 23. Segurança

| Tema | Regra |
|---|---|
| Atores | Organizador (gestão); público (vitrine) |
| Autorização | Prefixo `/api/organizer/**` (F01) + `organizer_id = ator` em toda consulta e escrita |
| Acesso alheio | 404 `not_found`, sem dados (proposta OPEN-P-03) |
| Validação | Bean Validation + regras de domínio com `Clock` |
| Logging | `event.created`, `event.published`, `event.updated` com `eventId`, sem dados pessoais |

## 24. Observabilidade

Eventos de log acima; `authz.denied` em 404 por posse.

## 25. Estratégia de testes

| ID | Objetivo | Critério | Ação | Esperado | Tipo |
|---|---|---|---|---|---|
| TS-F02-001 | Validações | AC-F02-003..006 | tabela de valores inválidos | 422, nada muda | UT, IT |
| TS-F02-002 | Nasce rascunho | AC-F02-002 | criar | `draft`, dono = ator | IT |
| TS-F02-003 | Vitrine | AC-F02-001, 007, 008, 016 | rascunho, publicado, esgotado por fixture | conjunto correto | IT, E2E |
| TS-F02-004 | Lotação | AC-F02-011, 012 | ocupação 3 por fixture | 8 e 3 aceitos; 2 rejeitado | IT |
| TS-F02-005 | Isolamento | AC-F02-013..015, XAC-F01-F02-* | A × B em todas as rotas | 404 | IT, E2E |
| TS-F02-006 | URL própria | AC-F02-009 | abrir URL direto | página carrega | E2E |
| TS-F02-007 | Pontos de extensão | CAP-F02-005 | registrar seção de teste | aparece na página sem editá-la | UT (frontend) |

## 26. Critérios de aceite individuais

AC-F02-001..016.

## 27. Critérios cross-feature

| Critério | Responsável | Momento |
|---|---|---|
| XAC-F01-F02-001..003 | **F02** | W2 |
| XAC-F02-F03-001..007 | F03 | W3 |
| XAC-F02-F04-001 | F04 | W4 |
| XAC-F02-F05-001 | F05 | W4 |
| XAC-F02-F06-001..004 | F06 | W5 |
| XAC-F02-F07-001 | F07 | W6 |

## 28. Restrições de implementação

Não contar ingressos diretamente (só `OccupancyQuery`); não escrever `status='cancelled'`; não implementar compra, check-in, cancelamento ou painel; a página de gestão não importa código de F05–F07 (elas registram as próprias seções).

## 29. Riscos e decisões em aberto

PRISK-05 (lotação só com fixture até W3), PRISK-07 (página de gestão compartilhada → registro de seções), DIV-03 (esgotados incluídos), DIV-P04-05 (`name`, preço > 0), OPEN-P-03 (404), OPEN-P-14 (eventos de exemplo na seed: nenhum previsto).

## 30. Entregáveis esperados

`events/{application,domain,persistence,web}`, `EventQueries`, telas da vitrine e do organizador, registro de seções, testes TS-F02-*, handoff.

---

## Notas de implementação (Passo 19, 2026-11-30)

> Seção **acrescentada** na consolidação documental. O texto acima é a especificação original e não foi alterado; esta seção registra o que foi efetivamente implementado, com base no handoff, no relatório e no código da `main` @ `9158041`. Ela não substitui o contrato nem a avaliação.

| Item | Valor |
|---|---|
| Situação | implementada, avaliada e integrada (`COMPLETED` no [project-state.json](../../../project-state.json)) |
| Commit candidato | `0ba8a30` |
| Relatório mais recente | [EVAL-F02-001-20261129.md](evaluations/EVAL-F02-001-20261129.md) |
| Integração | PR [#9](https://github.com/igorblopes/desafio-catraca/pull/9), merge `c6d1fd7` |
| Handoff de implementação | [HO-F02-002-implementation.md](handoffs/HO-F02-002-implementation.md) |
| Arquitetura implementada | [as-built.md](../../architecture/as-built.md) |

Diferenças entre esta spec e a implementação (registradas no handoff; nenhuma reduz critério de aceite):

- Sem migration própria (esquema da FND).
- Edição: lock do dono → recusa se cancelado → validação → contagem de ocupadas → UPDATE condicional; JSON com tipos estritos (sem conversão silenciosa).
