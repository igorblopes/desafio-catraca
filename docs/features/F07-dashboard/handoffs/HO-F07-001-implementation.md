# HO-F07-001 — Handoff de implementação de F07

> Passo 17 (W6). Este handoff **não** é avaliação: tudo abaixo são validações do implementador. A avaliação independente executa o [contrato](../contract.md) 0.2.0 (CT-F07-001..017) em sessão nova, no commit candidato, conferindo cada valor **na API e na página**.

## Identification

| Campo | Valor |
|---|---|
| Tipo | `implementation` (implementador → avaliador e integrador) |
| Atividade | Implementação da F07 (Passo 17) |
| Papel do agente | implementador (a mesma sessão registrou antes, como integrador, a integração da F06: `chore/integrate-f06`, commit `e519f33`) |
| Feature / Wave | F07 — Painel de gestão e indicadores / W6 (sequencial, última feature funcional) |
| Branch | `feature/F07-dashboard` (publicada desde o primeiro commit) |
| Worktree / ambiente | `D:/Projetos/Fullcycle/catraca-f07`, `.env` `CATRACA_ENV=f07`, porta 8087 |
| Baseline | `e519f33c` (`chore/integrate-f06`: F06 `COMPLETED`, F07 `READY`) sobre a `main` `9ef137bfb4a69f781b41e9146b2e55d23bcfee98` (merge do PR #29). **O PR de `chore/integrate-f06` precisa ser mergeado antes do PR da F07** (ou junto, pela mesma branch) |
| Commit candidato (hash completo) | `cf98056da5b98aa3e4e0af6b3eb9b2e1ef0ef812` |
| Data (UTC) | início 2026-11-30T16:58Z (`436f10d`, F07 `IN_PROGRESS`); candidato 2026-11-30T17:03Z |
| Ferramenta e modelo da sessão | Claude Code (thread de projeto via Remote Control na máquina do mantenedor, Windows + Git Bash), Claude Opus 5.5 |

## Objective

Entregar CAP-F07-001: os seis indicadores R12 de um evento (Confirmados, Pendentes, Check-ins, Vagas disponíveis, Receita, Estornados), calculados sobre os ingressos reais dos dois canais com o preço histórico, só para o organizador dono, exibidos como seção da página de gestão `/organizer/events/:eventId`. Fora do escopo (não implementado): tabela de agregados, tempo real, gráficos, exportação, indicadores por canal, painel de vários eventos.

## Completed work

| Tarefa | Resultado | Evidência (validação do implementador) |
|---|---|---|
| TASK-F07-001 Dependências | F06 integrada no estado antes de começar (`e519f33`, gates 17/17 na `main` `9ef137b`: `20261130t165043z-d10342`); F07 `READY → IN_PROGRESS` | `validate-state.mjs --summary` = 0; commit `436f10d` |
| TASK-F07-002 Consulta única (CP-F07-01) | `dashboard.persistence.JdbcDashboardMetrics` (uma instrução, posse no `WHERE`), `dashboard.application.DashboardService` (`READ ONLY`, `READ COMMITTED`), `dashboard.api.{DashboardQuery,EventMetrics}` | `DashboardMetricsIT` (15), `DashboardServiceTest` (3) |
| TASK-F07-003 Somente leitura (CP-F07-02) | regra ArchUnit + varredura de SQL + ausência de migration `V7_*` | `DashboardReadOnlyTest` (4); ARCH-02/04 agora aplicadas ao módulo `dashboard` (GATE-05 35/35, antes 33/35 com 2 "PLANNED") |
| TASK-F07-004 HTTP | `GET /api/organizer/events/{eventId}/dashboard` (`dashboard.web.DashboardController`) | `DashboardHttpIT.onlyTheOwnerReadsTheDashboard`, `responseIsNotCached` |
| TASK-F07-005 Seção (CP-F07-03) | `frontend/src/features/dashboard/*`, seção `dashboard` (ordem 5) registrada por `registerManagementSection` (1 linha em `App.tsx`) | `dashboard.test.tsx` (10), E2E `f07-dashboard.spec.ts` (4) |
| TASK-F07-006 Concorrência de leitura | amostras contínuas durante rajada de compras/pagamentos e durante check-ins × cancelamento | `DashboardConcurrencyIT` (2) |
| TASK-F07-007 Cenários reais (CP-F07-04) | R$ 350,00, check-in, lotação, dois canais, cancelamento, respostas tardias, fluxo oficial E1/E3/E4/E5 | `DashboardHttpIT` (8 fluxos), E2E, validação operacional (abaixo) |
| TASK-F07-008 (parte do implementador) | gates completos no candidato, README, handoff, pedido de avaliação, estado | ver "Commands" |

Commits (todos reais, `git log e519f33..feature/F07-dashboard`): `436f10d` início · `a7665a2` consulta e serviço · `bc65eba` rota HTTP e ITs de fluxo · `291b4b5` somente leitura e concorrência · `43f66a3` seção da página · `cf98056` E2E e README (**candidato**); depois dele só este handoff, evidências, pedido de avaliação e estado.

Não feitas aqui (outros papéis): avaliação, PR (só preparado), merge, gates na `main`, `COMPLETED`, homologação (Passo 18).

## Relevant artifacts

| Artefato | Caminho |
|---|---|
| Contrato público (C-14) | `backend/src/main/java/br/com/catraca/dashboard/api/{DashboardQuery,EventMetrics}.java` |
| Consulta única | `backend/src/main/java/br/com/catraca/dashboard/persistence/JdbcDashboardMetrics.java` |
| Serviço `READ ONLY` | `backend/src/main/java/br/com/catraca/dashboard/application/DashboardService.java` |
| Rota | `backend/src/main/java/br/com/catraca/dashboard/web/DashboardController.java` |
| Interface | `frontend/src/features/dashboard/{DashboardSection.tsx,dashboardApi.ts,registerDashboardSection.ts,dashboard.test.tsx}`; 1 import em `frontend/src/App.tsx`; regra `.dashboard-metrics` em `frontend/src/index.css` |
| Testes backend | `backend/src/test/java/br/com/catraca/dashboard/{DashboardHttpIT,DashboardConcurrencyIT,DashboardReadOnlyTest}.java`, `.../dashboard/application/{DashboardMetricsIT,DashboardServiceTest}.java` |
| E2E | `tests/e2e/specs/f07-dashboard.spec.ts` |
| Documentação | README, seção "Painel de gestão e indicadores (F07)" |
| Evidências do implementador | [`evidence/HO-F07-001/`](evidence/HO-F07-001/) (fluxo oficial, rodada `curl`, reinício, resumo e JUnit dos gates, screenshots do E2E) |

## Delivered capabilities

| Capacidade | Interface | Entrada / saída | Pré / pós-condições | Transação | Consumidores | Testes |
|---|---|---|---|---|---|---|
| CAP-F07-001 Indicadores do evento | `dashboard.api.DashboardQuery.metrics(UUID eventId, UUID organizerId) → Optional<EventMetrics>`; `GET /api/organizer/events/{eventId}/dashboard` | `EventMetrics(int confirmed, int pending, int checkIns, int availableSeats, long revenueCents, int refunded)`; HTTP 200 `{"confirmed","pending","checkIns","availableSeats","revenueCents","refunded"}`; vazio = 404 `not_found` | ator ORGANIZER (prefixo `/api/organizer/**`: 401 sem sessão ou só com chave de parceiro, 403 participante); pós: **nenhuma escrita** | uma instrução SQL numa transação própria `READ ONLY` / `READ COMMITTED`; sem lock | organizador (seção "Painel" da página de gestão); HML (Passo 18) | CT-F07-001..017 (ver "Traceability") |

## Dependencies (Consumes)

| Capacidade | Provedor | Tipo | Como é usada |
|---|---|---|---|
| CAP-F01-001, 002 (`CurrentActor`) | F01 | código | `currentActor.require(Role.ORGANIZER)`; o id do dono vem sempre da sessão |
| CAP-F02-003, 005 | F02 | código + dados | `events.capacity`, `events.status`, `events.organizer_id` (dono no `WHERE`); `registerManagementSection`; `EventStatus` |
| CAP-F03-003, 005 | F03 | dados | `tickets.status`, `tickets.price_cents` (preço histórico), ocupação = `pending` + `confirmed` |
| F04 | F04 | comportamental | ingressos de parceiro na mesma tabela (`channel = 'partner'`): entram em todos os indicadores sem filtro por canal; nenhum código da F04 é chamado |
| CAP-F05-002 | F05 | dados | `tickets.checked_in` (só conta com `status = 'confirmed'`) |
| CAP-F06-001, 002 | F06 | dados | `events.status = 'cancelled'` (vagas 0) e `refunded`/`cancelled` gravados no commit do cancelamento |

O módulo `dashboard` só depende de `events.api`, `identity.api` e `shared` (ARCH-02); lê `events` e `tickets` pela exceção somente leitura de [integration-contracts.md §1](../../../architecture/integration-contracts.md#1-princípios-dos-contratos-internos). Nenhum ciclo novo.

## Read model, formulas and consistency

```sql
select e.status, e.capacity,
       count(t.id) filter (where t.status = 'confirmed')                      as confirmed,
       count(t.id) filter (where t.status = 'pending')                        as pending,
       count(t.id) filter (where t.status = 'confirmed' and t.checked_in)     as check_ins,
       count(t.id) filter (where t.status in ('pending', 'confirmed'))        as occupied,
       case when e.status = 'cancelled' then 0
            else greatest(e.capacity - count(t.id) filter (where t.status in ('pending','confirmed')), 0) end as available,
       coalesce(sum(t.price_cents) filter (where t.status = 'confirmed'), 0)  as revenue_cents,
       count(t.id) filter (where t.status = 'refunded')                       as refunded
  from events e left join tickets t on t.event_id = e.id
 where e.id = :eventId and e.organizer_id = :organizerId
 group by e.id, e.status, e.capacity
```

| Indicador | Fórmula | Fonte | Teste |
|---|---|---|---|
| Confirmados | `count(status='confirmed')`, com ou sem check-in | `tickets.status` | `DashboardMetricsIT.contributionOfEachStatus`, `contractFixtureA` |
| Pendentes | `count(status='pending')` | `tickets.status` | idem; `DashboardHttpIT.pendingConfirmationAndDecline` |
| Check-ins | `count(status='confirmed' and checked_in)` | `tickets.status`, `checked_in` | matriz (inclui `refunded` com `checked_in`); `refundedCheckInDoesNotCount` |
| Vagas disponíveis | cancelado → 0; senão `max(0, capacity − (pending+confirmed))` | `events.capacity`, `events.status`, `tickets.status` | `cancelledEventHasNoSeats`, `capacityEditMovesOnlySeats`, `sameSeatsEverywhere` |
| Receita | `sum(price_cents) where confirmed`, em centavos (`long`; `sum(bigint)` no banco) | `tickets.price_cents` (nunca `events.price_cents`) | `revenueUsesHistoricalPrice`, `exactCents`, `officialFlowE1` |
| Estornados | `count(status='refunded')` | `tickets.status` | matriz; `cancellationOfTheR350Scenario` |

- **Uma instrução = um snapshot.** No PostgreSQL, cada instrução vê um único snapshot mesmo em `READ COMMITTED`; como os seis números saem da mesma instrução, nunca misturam o antes e o depois de uma transação concorrente (compra, pagamento, check-in, edição, cancelamento). Não há segunda consulta que precise compartilhar snapshot. A leitura não toma lock: não bloqueia e não é bloqueada pelas escritas.
- **`LEFT JOIN` + `GROUP BY e.id`**: evento sem ingressos devolve uma linha com zeros (nunca "nenhuma linha" confundida com 404); o join é 1:N pela chave do evento, então nenhum ingresso é contado duas vezes. Índice usado: `tickets_event_status_idx (event_id, status)` já existente; `events` pela PK. Nenhum índice novo.
- **Somente leitura**: transação `READ ONLY` (o PostgreSQL recusaria escrita), nenhum SQL de escrita no módulo, nenhuma porta de escrita/lock (ArchUnit), nenhuma migration.
- **Sem cache**: nada guardado no backend; resposta com `Cache-Control: no-store`; a página lê de novo ao carregar, quando o status do evento muda (cancelamento) e no botão "Atualizar indicadores".
- **Dinheiro**: centavos inteiros fim a fim (`bigint` → `long` → JSON inteiro); a tela só formata com `formatCents` (`R$ 1.250,50`), nunca calcula a partir do preço atual.
- **Falha ≠ zero**: erro HTTP mostra "Não foi possível carregar os indicadores." e nenhum número; 404 mostra "Evento não encontrado.".

## Official flow results (validação operacional, ambiente `f07`, modo padrão, tempos oficiais)

Script: [`official.mjs.txt`](evidence/HO-F07-001/official.mjs.txt) → [`official-flow.txt`](evidence/HO-F07-001/official-flow.txt) (0 falhas, 102 s); rodada extra com o comando `curl | xargs -P 30` do brief: [`curl-round.txt`](evidence/HO-F07-001/curl-round.txt). Valores lidos de `GET /api/organizer/events/{id}/dashboard`; a página mostra os mesmos valores (E2E, screenshots em [`screens/`](evidence/HO-F07-001/screens/)).

| Evento | Momento | Confirmados | Pendentes | Check-ins | Vagas | Receita | Estornados |
|---|---|---|---|---|---|---|---|
| E1 `b435523a…` | T2 (0004) pendente na última vaga | 1 | 1 | 0 | 0 | R$ 100,00 | 0 |
| E1 | após a recusa de T2 (37,7 s) | 1 | 0 | 0 | 1 | R$ 100,00 | 0 |
| E1 | **passo 9** (lotação 1 rejeitada; R$ 150,00, lotação 3; T4) | **3** | **0** | **0** | **0** | **R$ 350,00** | **0** |
| E1 | **passo 10** (C1 liberada, C1 já utilizado, C2 não confirmado, ZZZZZZZZ inválido) | 3 | 0 | **1** | 0 | R$ 350,00 | 0 |
| E3 `2926b0e9…` | antes do cancelamento (T5 0003 pendente, T6 0001 confirmado) | 1 | 1 | 0 | 3 | R$ 50,00 | 0 |
| E3 | **passo 14** (cancelado a +3,4 s de T5; T5 `cancelled`/T6 `refunded` 4 ms depois; aos 45,0 s T5 `cancelled`; C6 "Evento cancelado") | **0** | **0** | **0** | **0** | **R$ 0,00** | **1** |
| E1, E3 | depois de `down.sh` + `up.sh` ([`restart.txt`](evidence/HO-F07-001/restart.txt)) | iguais aos acima (dados persistidos) | | | | | |

Passo 11: B não vê E1 na lista; `GET` do evento e do painel como B → 404 `not_found`; participante 403; visitante 401; chave de parceiro 401; nenhuma resposta negada contém números.

## Concurrency results

| Evento | Solicitações | HTTP 202 | HTTP 409 | Convergência do painel (5 confirmados) | Painel final |
|---|---|---|---|---|---|
| E4 `0c16372c…` (R$ 10,00, `Promise.all`) | 30 | 5 | 25 | 4,10 s | 5 / 0 / 0 / 0 / R$ 50,00 / 0 |
| E5 `f8b9d7d5…` (evento novo) | 30 | 5 | 25 | 4,08 s | 5 / 0 / 0 / 0 / R$ 50,00 / 0 |
| E6 `ae31855e…` (comando `curl` do brief) | 30 | 5 | 25 | 3,74 s (leituras intermediárias: `0/5`, `1/4`, coerentes) | 5 / 0 / 0 / 0 / R$ 50,00 / 0 |
| E2E, 2 rodadas (gates, R$ 10,00, painel lido na página) | 30 cada | 5 | 25 | 4,40 s e 4,39 s | `5 / 0 / 0 / 0 / R$ 50,00 / 0` |
| `DashboardConcurrencyIT` (perfil `test`) | 30 × 2 rodadas | 5 | 25 | — | 2.383 e 2.592 amostras, todas com vagas ≥ 0, P+C ≤ 5, vagas = 5 − P − C, receita = 10000 × C, check-ins ≤ C |
| `DashboardConcurrencyIT` check-ins × cancelamento | 5 check-ins + 1 cancelamento | — | — | — | 27 amostras, cada uma **inteira antes** (5 conf., R$ 500,00) **ou inteira depois** (5 estornados, R$ 0,00, check-ins 0) |

## Security

Posse no `WHERE` da própria consulta (manipular o `eventId` só leva a 404); papel pelo prefixo da `SecurityConfiguration` (não editada). Testes negativos: `DashboardHttpIT.onlyTheOwnerReadsTheDashboard` (B 404, participante 403, visitante 401, chave 401, ids malformados/abreviados/inexistentes 404, resposta sem `@`, `email`, `code`, `buyer`), `DashboardMetricsIT.scopedToEventAndOwner`, `dashboard.test.tsx` (404 sem números; evento alheio nem consulta o painel), E2E CT-F07-006 (página e rota como B, participante, visitante e chave).

## Commands executed and results

| Comando | Resultado |
|---|---|
| `./scripts/gates.sh` (full) na `main` `9ef137b` (integração da F06) | 17/17 PASS, `20261130t165043z-d10342` |
| `./scripts/gates.sh` (full) no candidato `cf98056`, árvore limpa | **17/17 PASS** (`PASS — BASELINE ATUAL`), `artifacts/quality-gates/20261130t170347z-5b4a21` ([summary](evidence/HO-F07-001/gates/summary.txt)): GATE-04 277/277, GATE-05 35/35 (0 ignorados), GATE-06 248/248, GATE-09 99/99, GATE-13 29/29, GATE-16 35/35, GATE-17 10/10; exit 0 |
| ITs e unitários da F07 pela imagem de testes (testing-guide §23) | `DashboardMetricsIT` 15, `DashboardHttpIT` 10, `DashboardConcurrencyIT` 2, `DashboardServiceTest` 3, `DashboardReadOnlyTest` 4: todos PASS |
| `npx vitest run`, `npm run lint`, `npm run typecheck` (host) | 99/99, lint sem avisos, tipos OK |
| `./scripts/up.sh` (`f07`, 8087) → `official.mjs` → `curl-round.sh` → `down.sh` → `up.sh` | READY; 0 falhas; dados preservados após o reinício |

Regressão F01–F06: todos os testes existentes rodaram nos mesmos gates sem alteração (nenhum teste desabilitado, nenhum gate alterado).

## Critical review (passo 17 §9.40)

| # | Risco | Proteção | Teste | Limitação |
|---|---|---|---|---|
| 1 | Receita pelo preço atual | soma de `tickets.price_cents` | `revenueUsesHistoricalPrice`, `officialFlowE1` (preço alterado depois), E1 oficial | — |
| 2–3 | Receita com pendentes/estornados | `FILTER (status='confirmed')` | matriz, `contractFixtureA/B` | — |
| 4–5 | Recusados/cancelados como estornos | `FILTER (status='refunded')` | matriz, `cancellationOfTheR350Scenario` | — |
| 6–7 | Check-ins de não confirmados; usados fora de Confirmados | `confirmed AND checked_in`; Confirmados ignora `checked_in` | matriz (7 linhas), `refundedCheckInDoesNotCount` | — |
| 8 | Check-in liberando vaga | ocupação = `pending`+`confirmed` | `officialFlowE1`, E2E | — |
| 9 | Compras externas fora | sem filtro de canal | `sameSeatsEverywhere`, `officialFlowE1`, E4/E5 | — |
| 10 | Duplicação por join | 1:N + `GROUP BY e.id` | `contractFixtureA` (12 ingressos) | — |
| 11 | Vagas > 0 em cancelado | `CASE` no SQL | `cancelledEventHasNoSeats`, E3 | — |
| 12 | Eventos misturados | `WHERE e.id = ?` | `scopedToEventAndOwner`, `officialFlowE1` (outro evento) | — |
| 13 | Leitura inconsistente | uma instrução | `DashboardConcurrencyIT` | empírico; a garantia é do snapshot por instrução do PostgreSQL |
| 14 | Cache | nenhum cache; `no-store` | `responseIsNotCached`, E2E de recarga | — |
| 15 | Precisão | centavos `long` | `exactCents` (4.000.000.000) | — |
| 16 | Falha como zeros | estado de erro sem números | `dashboard.test.tsx` (500, 503, 404) | — |
| 17 | Exposição a outro organizador | posse no `WHERE` | `onlyTheOwnerReadsTheDashboard`, E2E | — |
| 18 | Painel ≠ API/vitrine | mesma ocupação e regra R05 | `sameSeatsEverywhere`, `officialFlowE1` | regra replicada em SQL (ver Decisions) |
| 19 | Resposta tardia restaurando receita | F06 (UPDATE condicional); painel só lê | `cancellationWithLateApproval/Decline`, E3 aos 45 s | — |
| 20 | Leitura que escreve | `READ ONLY`, ArchUnit, varredura | `DashboardServiceTest`, `DashboardReadOnlyTest`, `readDoesNotWrite` | — |

## Decisions

- **Estratégia**: agregação sob demanda (ADR-010), sem contadores persistidos nem projeção; nenhum ADR novo.
- **Vagas com `greatest(…, 0)`**: segue o SQL do ADR-010 e a regra canônica `EventRules.availableSeats` (`max(0, …)`) usada pela vitrine e pela API, para que os três números sejam sempre iguais (CT-F07-015). O pedido do Passo 17 sugeria não limitar a zero; como ADR e regra da F02 estão acima na hierarquia e a INV-001 impede ocupação acima da lotação, mantive o limite e acrescentei a detecção: a consulta devolve `occupied` e `capacity` e o serviço registra `dashboard.occupancy_exceeds_capacity` (ERROR) se ocorrer, sem alterar os números. `EventRules` é `events.domain` (inacessível ao `dashboard` por ARCH-04), por isso a regra está no SQL, como o ADR prevê.
- **Seção em todos os status** (rascunho mostra zeros e vagas = lotação; cancelado continua com o painel), ordem 5 (antes do check-in), registrada em `App.tsx` como F05/F06 (o teste da F02 compara a lista exata de seções do agregador).
- **Atualização**: recarregar é o mecanismo do brief; como complemento, o painel relê quando o status do evento muda (cancelamento pela página) e pelo botão "Atualizar indicadores". Check-in e edição na mesma página não disparam releitura automática (exigiria alterar `ManagementSectionProps`, contrato compartilhado; não alterado).
- Logs: `dashboard.viewed` (DEBUG), `authz.denied resource=dashboard` (INFO), `dashboard.occupancy_exceeds_capacity` (ERROR); sem dados pessoais.
- Preço do CT-F07-017: o brief usa R$ 10,00 (E4/E5, receita R$ 50,00); o PROC-CONC-OFFICIAL usa 10000 (R$ 500,00). As duas leituras são "5 × preço"; não há divergência de regra.

## Shared files changed (vs. `main`)

`frontend/src/App.tsx` (1 import), `frontend/src/index.css` (regra `.dashboard-metrics`), `README.md`, `project-state.json` (F06 pela integração; F07 pela própria transição), `backend/.../dashboard/package-info.java`. Nenhuma migration, nenhum contrato compartilhado, `SecurityConfiguration` intacta, nenhum teste ou gate existente alterado.

## Traceability

| Regra | Critério | Item | Teste do implementador | Situação |
|---|---|---|---|---|
| R04, R12 | AC-F07-001 | CT-F07-001 | `dashboard.test.tsx`, E2E | exercitado |
| R12 | AC-F07-002..004, 006, 008, 009, 012 | CT-F07-002 | `DashboardMetricsIT` (matriz e fixtures a/b) | exercitado |
| R12 | AC-F07-005 | CT-F07-003 | `officialFlowE1`, `refundedCheckInDoesNotCount`, E2E | exercitado |
| R12 | AC-F07-007 | CT-F07-004 | `cancelledEventHasNoSeats` | exercitado |
| R12 | AC-F07-010, 011 | CT-F07-005 | `contractFixtureA`, `exactCents`, `dashboard.test.tsx`, E2E | exercitado |
| R13 | AC-F07-013, XAC-F01-F07-001 | CT-F07-006 | `onlyTheOwnerReadsTheDashboard`, E2E, passo 11 | exercitado |
| — | AC-F07-014 | CT-F07-007 | `DashboardReadOnlyTest`, `DashboardServiceTest`, `readDoesNotWrite` | exercitado |
| R12 | AC-F07-015 | CT-F07-008 | `DashboardConcurrencyIT` | exercitado |
| — | AC-F07-016 | CT-F07-009 | E2E (recarga), `dashboard.test.tsx` | exercitado |
| R12 | XAC-F03-F07-001, XAC-F05-F07-001 | CT-F07-010 | `officialFlowE1`, E2E, E1 oficial | exercitado |
| R11, R12 | XAC-F06-F07-001 | CT-F07-011 | `cancellationWithLateApproval` (a), `cancellationOfTheR350Scenario` (b), E3 oficial | exercitado |
| R12 | XAC-M-004 | CT-F07-012 | `refundedCheckInDoesNotCount`, E2E | exercitado |
| R12 | XAC-F02-F07-001 | CT-F07-013 | `capacityEditMovesOnlySeats` | exercitado (pela rota; a edição pela página é do avaliador) |
| R12 | XAC-F03-F07-002 | CT-F07-014 | `pendingConfirmationAndDecline` (perfil `test`) | exercitado parcialmente: a sequência 0001/0002/0003 com leituras aos 5 s e 41 s nos tempos oficiais é do avaliador |
| R12 | XAC-F03-F07-003 | CT-F07-015 | `sameSeatsEverywhere`, `officialFlowE1` | exercitado |
| R12 | XAC-M-003, XAC-FND-F07-001 | CT-F07-016 | `officialFlowE1`, `sameSeatsEverywhere`, E2E | exercitado |
| R07, R12 | XAC-M-008 | CT-F07-017 | E2E (2 rodadas), E4/E5/E6 oficiais, `DashboardConcurrencyIT` | exercitado |

"Exercitado" = validação do implementador; só o relatório EVAL-F07 aprova. Critérios postergados para esta etapa por outros contratos: XAC-F06-F07-001 e XAC-M-004 (do EVAL-F06-001 §10) e o passo 14 do fluxo oficial (painel de E3): todos exercitados acima.

## Known limitations

- O E3 oficial foi reproduzido pela rota e pelo script (com o screenshot do painel cancelado vindo do E2E, outro evento); o avaliador deve conferir também a página de E3.
- CT-F07-014 nos tempos oficiais (leituras aos 5 s e 41 s) não foi executado pelo implementador.
- As rajadas são evidência empírica; a garantia de coerência é o snapshot por instrução.
- Sem releitura automática após check-in/edição na mesma página (recarregar ou "Atualizar indicadores").

## Parallelism

F07 foi implementada sozinha (W6 sequencial). BLK-006 (W4) segue aberto e não é resolvido por esta feature.

## Blockers

Nenhum para a avaliação. Ordem de merge: `chore/integrate-f06` antes (ou junto) de `feature/F07-dashboard`.

## Remaining work

Avaliação independente (CT-F07-001..017) em sessão nova; PR com merge commit depois do relatório; gates na `main`; estado pelo integrador; Passo 18 (homologação) só depois.

## Next action

Avaliador: seguir o pedido [REQ-F07-20261130-cf98056](../evaluations/requests/REQ-F07-20261130-cf98056.md).
