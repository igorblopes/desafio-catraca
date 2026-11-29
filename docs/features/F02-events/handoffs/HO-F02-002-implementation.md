# HO-F02-002 — Handoff de implementação de F02

> Passo 10 (segunda execução). A primeira execução terminou em impedimento ([HO-F02-001](https://github.com/igorblopes/desafio-catraca/blob/docs/f02-blocked/docs/features/F02-events/handoffs/HO-F02-001-blocker.md), branch `docs/f02-blocked`) porque a F01 não existia. Este handoff **não** é avaliação: tudo abaixo são validações do implementador. A avaliação independente executa o [contrato](../contract.md) em sessão nova.

## Identification

| Campo | Valor |
|---|---|
| Tipo | `implementation` (implementador → avaliador) |
| Atividade | Implementação da F02 (Passo 10) |
| Papel do agente | implementador |
| Feature / Wave | F02 / W2 |
| Branch | `feature/F02-events` |
| Commit base | `187dabc0` (`main`: merge do PR #8, com F01 + EVAL-F01-001 + EVAL-FND-001) |
| Commit candidato (hash completo) | `0ba8a30ae6c5ab777dc35bb49fba467cf3a6b048` |
| Data (UTC) | 2026-11-29 |
| Ferramenta e modelo da sessão | Claude Code (desktop, Remote Control) · Claude Opus 5.5 |

## Objective

Implementar CAP-F02-001..005 (spec 0.2.0, plano 0.1.0, contrato 0.2.0) consumindo a identidade da F01 e as primitivas da FND, sem implementar compra, check-in, cancelamento nem painel.

## Completed work

| Tarefa | Resultado | Evidência |
|---|---|---|
| TASK-F02-001 Validar dependências | FND e F01 na `main` com relatórios aprovados; estado ainda não conciliado (ver Blockers) | `validate-state.mjs --summary`; `git log origin/main` |
| TASK-F02-002 Regras de domínio | `events.domain.EventRules` (validação com `Clock`, publicação, `canChangeCapacity`, `availableSeats`) | `EventRulesTest` (CP-F02-01) |
| TASK-F02-003 Persistência | `events.persistence.EventRepository`: INSERT `draft`, UPDATE condicional (`organizer_id` e `status <> 'cancelled'` no `WHERE`), publicação `WHERE status='draft'`, `findOwned`, `listOwned`, `listPublished`, `findPublished` | `EventManagementIT` (CP-F02-02) |
| TASK-F02-004 Serviços de gestão | `events.application.EventManagementService`: criar, editar e publicar com `EventLocks.lockOwnedForUpdate` antes da contagem e do UPDATE | `EventManagementIT`, `EventCapacityLockIT` (CP-F02-03) |
| TASK-F02-005 `EventQueries` | `events.api.EventQueries` + `EventQueryService` (vagas via `OccupancyQuery`, esgotados incluídos) | `EventManagementIT` |
| TASK-F02-006 HTTP | `OrganizerEventController`, `PublicEventController`, `EventErrorHandler` (rotas da spec §20) | `EventManagementIT` (CP-F02-04) |
| TASK-F02-007 Vitrine | `frontend/src/features/storefront` (`/`, `/events/:eventId`, "Ingressos esgotados") | `storefront.test.tsx`, E2E-F02-01/03/04 |
| TASK-F02-008 Telas do organizador | `frontend/src/features/organizer-events` (lista, criação, gestão por URL com edição e publicação na própria página, `managementSections.ts`) | `organizerEvents.test.tsx`, E2E-F02-01..05 (CP-F02-05) |
| TASK-F02-009 Isolamento | Matriz A × B × participante × visitante em todas as rotas (HTTP e E2E) | `EventManagementIT` CT-F02-011..013, E2E-F02-05 |
| TASK-F02-010 Gates e candidato | Candidato `0ba8a30` com árvore limpa; gates full: GATE-01..14 PASS, GATE-15 FAIL por inconsistência de estado da F01 herdada da `main` (ver Blockers) | `artifacts/quality-gates/20261129t152759z-88eaf5/` |

Não feitas aqui (são de outros papéis): avaliação, PR, merge, gates na `main`, transição para `COMPLETED`.

## Relevant artifacts

Backend (`backend/src/main/java/br/com/catraca/events/`):

| Pacote | Arquivos |
|---|---|
| `api` (novo, aditivo) | `EventQueries`, `EventView`, `PublicEventView` |
| `domain` | `EventRules`, `EventInput`, `EventDetails`, `InvalidEventException`, `EventRejectedException` |
| `application` | `EventManagementService`, `EventQueryService` |
| `persistence` | `EventRepository` (novo; `JdbcEventLocks` e `JdbcEventCancellation` da FND **inalterados**) |
| `web` | `OrganizerEventController`, `PublicEventController`, `EventErrorHandler`, `EventResponses`, `EventIds` |

Frontend: `src/features/storefront/*`, `src/features/organizer-events/*`, `src/shared/format/{money,dateTime}.ts`; uma linha por feature no agregador `shared/routing/featureRoutes.ts`; `features/home` virou a página de "não encontrado" (a raiz agora é a vitrine); link "Meus eventos" no `AuthHeader` (só organizador).

Testes: `EventRulesTest`, `EventManagementIT`, `EventCapacityLockIT`, `money.test.ts`, `storefront.test.tsx`, `organizerEvents.test.tsx`, `tests/e2e/specs/f02-events.spec.ts`.

Migrations: **nenhuma**. O esquema de `events` (constraints `capacity >= 1`, `price_cents > 0`, status válidos, FK para `users`, índices por organizador e por `(status, starts_at)`) já é da FND (`V1_001`), como prevê a spec §18. Não há constraint temporal (data futura é regra de criação/edição, não da linha).

Testes existentes ajustados (intenção mantida; nenhum desabilitado):

| Teste | Antes | Agora | Motivo |
|---|---|---|---|
| `SecurityPrefixIT` | sondas "papel certo, rota sem controlador = 404" em `/api/organizer/events` e `/api/public/events` | mesmas sondas em `/api/organizer/sonda-sem-controlador` e `/api/public/sonda-sem-controlador` | essas rotas passaram a ter controlador |
| `RoleMatrixIT` | organizador em `GET /api/organizer/events` = 404 | = 200 | idem |
| `f01-identity.spec.ts` (E2E-F01-04) | organizador em `/api/organizer/events` = 404 | = 200 | idem |
| `App.test.tsx`, `foundation.smoke.spec.ts` | raiz = página neutra "Nenhuma funcionalidade disponível" | raiz = vitrine; rota desconhecida = "Página não encontrada" | a vitrine ocupa `/` (spec §20) |
| `BrowserSession` (suporte) | GET e POST | + `put` (aditivo) | edição de evento |

## Delivered capabilities

| Provide | Interface | Entrada → saída | Pré / pós-condições | Erros | Consumidores | Situação | Testes |
|---|---|---|---|---|---|---|---|
| CAP-F02-001 Eventos publicados | `EventQueries.listPublished()`, `findPublished(id)` | — / `UUID` → `List`/`Optional<PublicEventView{id,name,startsAt,venue,priceCents,availableSeats}>` | leitura sem lock; só `status='published'`; ordenado por `startsAt`; `availableSeats = max(0, capacity − (pending+confirmed))`, 0 se cancelado; esgotado continua listado | ausente/rascunho/cancelado → vazio | vitrine (F02, F03), F04 | **implementado**; uso pela F04 é futuro | CT-F02-005..007, `EventRulesTest` |
| CAP-F02-002 Condições comerciais | `EventLocks` (FND) → `EventSnapshot` | `eventId` → snapshot sob lock | transação ativa do chamador | sem transação → `IllegalStateException` | F03 | **FND, inalterado**; a F02 só o usa | `EventLocksIT` (FND), `EventCapacityLockIT` |
| CAP-F02-003 Evento com posse | `EventQueries.findOwned(id, organizerId)`, `listOwned(organizerId)`; `EventLocks.lockOwned*` (FND) | → `Optional<EventView>` / `List<EventView>` | dono no `WHERE` | alheio/inexistente → vazio (404 no HTTP) | F05, F06, F07 | **implementado** | CT-F02-011, 012 |
| CAP-F02-004 Gestão | `/api/organizer/events/**` (`EventManagementService`) | JSON `{name,startsAt,venue,capacity,priceCents}` → `EventView` | ORGANIZER; dono; P2 em toda escrita | 422 `invalid_request` (+`fields`), 404 `not_found`, 409 `event_cancelled` / `capacity_below_occupied` / `invalid_transition` | F06 (bloqueios pós-cancelamento) | **implementado** | CT-F02-001..004, 006, 009, 010, 012, 013 |
| CAP-F02-005 Página de gestão | `frontend/src/features/organizer-events/managementSections.ts`: `registerManagementSection({id, order, visibleWhen(status), Component({eventId, status})})` | seção → `<section data-testid="management-section-<id>">` na página `/organizer/events/:eventId` | sem editar a página; id `[a-z][a-z0-9-]*` | id inválido → erro | F05, F06, F07 | **implementado**, sem seções de features futuras | TS-F02-007 / CT-F02-014 |

## Dependencies

| Consome | De | Como | Situação |
|---|---|---|---|
| CAP-F01-001 `CurrentActor.require(Role.ORGANIZER)` | F01 | id do ator vem só da sessão; nada do corpo | na `main` (PR #7), EVAL-F01-001 aprovada; estado `BLOCKED` (BLK-005) |
| CAP-F01-002 prefixo `/api/organizer/**` = ORGANIZER | F01/FND `SecurityConfiguration` | sem edição da classe | idem |
| CAP-FND-002 `EventLocks.lockOwnedForUpdate` | FND | toda edição e publicação | na `main` (PR #6), EVAL-FND-001 aprovada; estado `AWAITING_INTEGRATION` |
| CAP-FND-003 `OccupancyQuery` | FND (`tickets.persistence.TicketOccupancyQuery`) | redução de lotação e vagas da vitrine | idem; já conta ingressos reais `pending`+`confirmed` |

## Commands executed and results

| Comando | Resultado | Código |
|---|---|---|
| `./scripts/gates.sh` (full, árvore limpa no candidato `0ba8a30`) | GATE-01..14 **PASS** (backend: 114 unitários, 35 ArchUnit com 10 ignorados herdados da FND, 110 integração; frontend: 54 Vitest; E2E: 13 Playwright, 5 da F02; ambiente efêmero e seed 2x OK). **GATE-15 FAIL**, causa única e anterior à F02: `validate-state.mjs` acusa "F01: existe relatório EVAL-F01-001 mas evaluation.latestReport é null" (também o teste `o project-state.json real do repositório é válido`). O `project-state.json` e as pastas de FND/F01 não foram alterados por esta branch (`git diff 187dabc HEAD -- project-state.json` vazio): a falha existe igual na `main` em `187dabc` desde o merge do PR #8 | 1 |
| `node scripts/governance/state.mjs block F02 --id BLK-006 … --dry-run` | RECUSADO: o validador rejeita qualquer gravação enquanto a entrada da F01 estiver inconsistente | 1 |
| `npx vitest run` (frontend, durante o trabalho) | 7 arquivos, 54 testes, todos aprovados | 0 |
| `node scripts/governance/validate-state.mjs --summary` | 1 inconsistência (F01, acima); F02 `PLANNED` | 0 (resumo) |

## Evidence references

`artifacts/quality-gates/20261129t152759z-88eaf5/summary.txt` (local, fora do Git) e cópia em `reports/latest/`.

## Decisions

1. **Sem migration** (spec §18: esquema na FND). Índices existentes cobrem "por organizador" e "por status/data"; nenhum índice especulativo.
2. **Ocupação**: nenhuma implementação transitória. `OccupancyQuery` já é implementada pela FND a partir de `tickets` (`pending` + `confirmed`); hoje devolve 0 porque não existem ingressos, e passa a refletir compras reais sem troca de código quando a F03 criar ingressos. Nada de contador nem segunda fonte de verdade.
3. **Ordem na edição**: lock do dono → recusa se cancelado → validação → contagem de ocupadas → UPDATE condicional. Lock antes da validação faz evento alheio responder 404 mesmo com corpo inválido (nada vaza). Qualquer recusa desfaz a transação: sem alteração parcial.
4. **Tipos estritos no JSON**: o corpo é lido como mapa e cada campo é conferido pelo tipo JSON recebido; `2.5`, `"5"`, `10.5` e números acima do limite são 422, nunca convertidos (o Jackson converteria em silêncio).
5. **`startsAt`**: ISO-8601 **com fuso** obrigatório; precisa ser estritamente posterior a `Clock.instant()`; truncado a microssegundos (precisão do `timestamptz`). Sem antecedência mínima nem filtro temporal na vitrine.
6. **Dinheiro**: centavos inteiros ponta a ponta. O frontend converte "100,00"/"99.90" em centavos por texto (sem `float`) e recusa mais de 2 casas ou separador de milhar em vez de arredondar; exibe no formato `R$ 1.234,50`, igual ao `Money.format()`.
7. **Id malformado** na URL (inclusive forma abreviada aceita por `UUID.fromString`) = 404 `not_found`.
8. **Respostas**: `EventView` (privada) e `PublicEventView` (pública) são tipos distintos; a vitrine nunca recebe dono, lotação nem status. Datas em ISO-8601 UTC, status em minúsculas.
9. **Página de gestão**: sem lotação ocupada/disponível (indicadores são da F07); mostra lotação, preço vigente e status. Sem botão de compra na vitrine: o plano previa um placeholder desabilitado, mas o pedido do Passo 10 proíbe botões que aparentem operações indisponíveis; a F03 acrescenta a compra no card/detalhe.
10. **Logs**: `event.created`, `event.updated`, `event.published`, `event.capacity_rejected` e `authz.denied resource=event` (404 por posse), só com ids.

## Known limitations

- R03/R05/R07 com **ingressos reais** não estão comprovados: a ocupação nos testes vem de fixture SQL (PRISK-05). A prova é do contrato da F03 (VAL-001, CT-F03-021/022, XAC-F02-F03-*).
- Preço histórico (INV-008) só é verificável quando a F03 gravar o preço no ingresso (CT-F03-014).
- CT-F02-007 (esgotado) e CT-F02-010 (lotação com ocupação) têm E2E apenas na vitrine/gestão sem fixture; a ocupação é exercitada em `EventManagementIT`. O avaliador usa PROC-FIXTURE (`./scripts/db-sql.sh`), por exemplo: `insert into tickets (id, code, event_id, participant_id, channel, price_cents, status) values (gen_random_uuid(), 'FX' || substr(md5(random()::text), 1, 20), '<evento>', '<id do participante da seed>', 'storefront', 10000, 'pending');`.
- Leitura da vitrine sem lock: o número de vagas exibido é informativo; quem decide é a compra sob lock (F03).

## Blockers

Pendência de estado, a cargo do **integrador** (não é impedimento de código):

1. Desde o merge do PR #8 (`187dabc`), o `project-state.json` da `main` é inválido: o relatório EVAL-F01-001 existe, mas a entrada da F01 continua `BLOCKED` (BLK-005) com `evaluation.latestReport = null`. Por isso o GATE-15 falha em qualquer branch que parta da `main`, inclusive esta.
2. O `state.mjs` valida o arquivo inteiro antes de gravar, então **nenhuma** mudança de estado é aceita hoje, nem a da F02 (`IN_PROGRESS`, `AWAITING_EVALUATION`) nem o registro de um impedimento (`block F02 --id BLK-006` foi recusado em dry-run).
3. Este implementador não altera entradas de FND/F01 (AGENTS.md §19, §23) e não edita o arquivo à mão. A F02 fica `PLANNED` no arquivo até a conciliação; o candidato, a evidência dos gates e esta pendência ficam registrados aqui e no pedido de avaliação.

## Remaining work

| Item | Responsável | Quando |
|---|---|---|
| Conciliar o estado: FND `COMPLETED` (PR #6), F01 → `AWAITING_INTEGRATION` → `COMPLETED` (PR #7, EVAL-F01-001) | integrador | antes da avaliação da F02 |
| Registrar F02 `READY` → `IN_PROGRESS --branch feature/F02-events` → `AWAITING_EVALUATION --candidate 0ba8a30ae6c5ab777dc35bb49fba467cf3a6b048 --gates-evidence <execução dos gates com GATE-15 verde>` (os gates precisam ser reexecutados com o estado conciliado para que o GATE-15 passe; nenhum código muda) | integrador | depois do item acima |
| Avaliação independente CT-F02-001..014 | avaliador, sessão nova | depois do registro |
| XAC-F02-F03-001..007 (ocupação, lotação e preço com compras reais; mesmo lock) | F03 | W3 |
| XAC-F02-F04-001 (`GET /api/partner/events` usa `EventQueries.listPublished()`) | F04 | W4 |
| XAC-F02-F05-001, XAC-F02-F06-001..004, XAC-F02-F07-001 (seções na página de gestão; bloqueios pós-cancelamento) | F05, F06, F07 | W4–W6 |

### Para a F03 (obrigatório)

- **Ocupação**: use `OccupancyQuery.countOccupied` **depois** de `EventLocks.lockForUpdate` na mesma transação (P2). Não crie contador.
- **Lotação**: a edição da F02 já pega o mesmo lock exclusivo (`lockOwnedForUpdate`) antes de contar; compra e edição ficam serializadas por evento. `EventCapacityLockIT` mostra a edição esperando quem segura o lock.
- **Disponibilidade**: a vitrine e a futura API já leem `availableSeats` de `EventQueries`; não recalcule no frontend nem no `partnerapi`.
- **Preço histórico**: copie `EventSnapshot.priceCents` (lido sob lock) para `tickets.price_cents` na criação do ingresso; nunca leia `events.price_cents` depois para ingresso existente.
- **Vitrine**: o botão de compra entra em `features/storefront` (card e detalhe), desabilitado quando `availableSeats = 0`.

### Matriz de integração futura

| Feature consumidora | Capacidade | Situação | Pendência |
|---|---|---|---|
| F03 | `EventLocks`, `OccupancyQuery`, `EventQueries.findPublished`, `EventSnapshot.priceCents` | disponíveis | compra e ingresso reais; XAC-F02-F03-* |
| F04 | `EventQueries.listPublished()` (mesmos campos do contrato externo) | disponível | adaptador `partnerapi`; XAC-F02-F04-001 |
| F05 | página de gestão + `registerManagementSection`; `EventLocks.lockOwnedForShare` | disponível | seção de check-in |
| F06 | `EventCancellation` (FND), `WHERE status <> 'cancelled'` na edição, `event_cancelled` na publicação | disponível | seção de cancelamento; XAC-F02-F06-* |
| F07 | `EventQueries.findOwned`, página de gestão | disponível | seção de painel; XAC-F02-F07-001 |

## Next action

Integrador: conciliar FND/F01 no estado e registrar F02 `AWAITING_EVALUATION` com o candidato `0ba8a30ae6c5ab777dc35bb49fba467cf3a6b048`. Depois, avaliador em sessão nova: avaliar F02 no commit `0ba8a30ae6c5ab777dc35bb49fba467cf3a6b048` pelo pacote `evaluations/requests/REQ-F02-20261129-0ba8a30.md`.
