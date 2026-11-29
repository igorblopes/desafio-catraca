# HO-F03-001 — Handoff de implementação de F03

> Passo 11. Este handoff **não** é avaliação: tudo abaixo são validações do implementador. A avaliação independente executa o [contrato](../contract.md) (CT-F03-001..022) em sessão nova, no commit candidato.

## Identification

| Campo | Valor |
|---|---|
| Tipo | `implementation` (implementador → avaliador) |
| Atividade | Implementação da F03 (Passo 11) |
| Papel do agente | implementador |
| Feature / Wave | F03 / W3 |
| Branch | `feature/F03-purchases` |
| Commit base | `c6d1fd7` (`main`: merge do PR #9, F02) + branch `chore/reconcile-state-f02` (conciliação do estado da F02 e correção do GATE-02), integrada por merge commit |
| Commit candidato (hash completo) | `a366b935178df336b810aef64d4449bde4fa4e1d` (substitui `799f5a0`, ver Commands) |
| Data (UTC) | 2026-11-29 |
| Ferramenta da sessão | Claude Code (sessão na nuvem, sem acesso de push ao GitHub) |

## Objective

Implementar CAP-F03-001..005 (spec, plano 0.1.0, contrato 0.2.0): compra transacional de **um** ingresso sem overselling, preço histórico, gateway simulado com os finais oficiais, processamento assíncrono idempotente, telas de compra e "Meus ingressos", e as interfaces que F04, F05, F06 e F07 consomem. Fora do escopo (não implementado): rotas da API de parceiros, autenticação por chave, check-in, cancelamento, estornos, painel, gateway real, carrinho, vários ingressos por compra, tempo real, Kafka/Redis.

## Completed work

| Tarefa | Resultado | Evidência (validação do implementador) |
|---|---|---|
| TASK-F03-001 Dependências | FND, F01, F02 `COMPLETED` após a conciliação (branch `chore/reconcile-state-f02`) | `validate-state.mjs --summary` |
| TASK-F03-002 Gateway simulado | `payments.domain.SimulatedGatewayRules` (16 dígitos; 0001 aprovado rápido, 0002 recusado rápido, 0003 aprovado lento, 0004 recusado lento, outro final recusado rápido), `DelayRange` (sorteio uniforme em ms), `payments.application.SimulatedCardPolicy` (só modo `simulated`; semente opcional) | `SimulatedGatewayRulesTest`, `DelayRangeTest`, `SimulatedCardPolicyTest` (CP-F03-01) |
| TASK-F03-003 `PurchaseService` | `tickets.application.TicketPurchaseService`: validação (canal, e-mail do parceiro, cartão) **antes** da transação; transação `REQUIRES_NEW` + `READ_COMMITTED`: `EventLocks.lockForUpdate` → evento publicado? → `OccupancyQuery.countOccupied` ≥ lotação? → `TicketLifecycle.createPending` com o preço lido sob lock → `PaymentScheduler.schedule` (insere `payment_jobs`) → commit. Recusa chamada dentro de transação existente | `PurchaseIT`, `PurchaseRollbackIT` (CP-F03-02) |
| TASK-F03-004 Concorrência do núcleo | 30 threads × lotação 5 em **20 eventos novos**: sempre 5 aceitas e 25 esgotadas; 100 aceitas confirmadas depois | `PurchaseConcurrencyIT` (CP-F03-03) |
| TASK-F03-005 Worker | `PaymentWorker` (`@Scheduled`, polling 500 ms, lote de 20, **uma transação por job**), `PaymentResultProcessor` (job `FOR UPDATE SKIP LOCKED` → `lockForShare` do evento → `confirm`/`decline` condicional → `result_note` `applied_<resultado>` ou `ignored_not_pending`), `PaymentJobRepository`, `JobPaymentScheduler` (exige a transação da compra); falha técnica soma `attempts` em transação separada e o job é tentado de novo | `PaymentAsyncIT` (CP-F03-04) |
| TASK-F03-006 Perfis de tempo | Padrão oficial: rápido `2s..4s`, lento `30s..40s`, polling `500ms` (`application.yml`); só o perfil `test` reduz (`100ms..300ms`, `1s..2s`, `100ms`) | GATE-01 (`cfg_test_profile`), GATE-17 (ASYNC-07) |
| TASK-F03-007 HTTP | `tickets.web.ParticipantTicketController`, `TicketErrorHandler`, `Ids` (rotas da spec §20) | `PurchaseIT` |
| TASK-F03-008 Telas | `frontend/src/features/storefront/PurchaseForm.tsx` (no detalhe do evento), `frontend/src/features/tickets/*` (`/me/tickets`), link "Meus ingressos" no cabeçalho do participante | `tickets.test.tsx`, `f03-purchases.spec.ts` (CP-F03-05) |
| TASK-F03-009 Validações com F02 real | Rascunho/cancelado → 404; esgotado; recusa devolve vaga; preço novo só para compras futuras; redução de lotação concorrente com compras reais | `PurchaseIT`, `PurchaseConcurrencyIT`, `PaymentAsyncIT` (CP-F03-06) |
| TASK-F03-010 Interfaces | `PurchaseService`, `PurchaseCommand`, `PurchaseResult`, `tickets.api.spi.*` com Javadoc; adições só aditivas em `TicketQueries` e `EventQueries` | compilação + ArchUnit |
| TASK-F03-011 Gates e candidato | GATE-16 e GATE-17 novos; gates completos no candidato (ver Commands) | `artifacts/quality-gates/20261129t200356z-f832ba/` |

Não feitas aqui (outros papéis): avaliação, PR, merge, gates na `main`, tag `wave-3-done`, `COMPLETED`.

## Relevant artifacts

Backend (`backend/src/main/java/br/com/catraca/`):

| Pacote | Arquivos |
|---|---|
| `tickets.api` (novo, congelável) | `PurchaseService`, `PurchaseCommand` (`toString` mascara cartão e e-mail), `PurchaseResult` (`Accepted`, `InvalidRequest`, `EventNotAvailable`, `SoldOut`); aditivo: `TicketQueries.listByEvent` |
| `tickets.api.spi` (novo) | `CardPolicy`, `CardDecision`, `PaymentOutcome`, `PaymentScheduler` (implementados em `payments`) |
| `tickets.application` | `TicketPurchaseService` |
| `tickets.web` (novo) | `ParticipantTicketController`, `TicketErrorHandler`, `Ids` |
| `events.api` (aditivo) | `EventSummary`, `EventQueries.findSummaries` (nome do evento em "Meus ingressos") |
| `payments.domain` / `application` / `persistence` (novos) | `SimulatedGatewayRules`, `DelayRange` / `SimulatedCardPolicy`, `JobPaymentScheduler`, `PaymentResultProcessor`, `PaymentWorker`, `PaymentsSchedulingConfiguration` / `PaymentJobRepository` |

Migrations: **nenhuma**. `tickets` e `payment_jobs` já existem na `V1_001` (FND), inclusive `UNIQUE(code)`, `price_cents`, checks de status e `card_last4 ~ '^[0-9]{4}$'`.

Frontend: `features/storefront/PurchaseForm.tsx`, `features/tickets/{ticketsApi.ts, MyTicketsPage.tsx, routes.tsx, tickets.test.tsx}`; uma linha no agregador `featureRoutes.ts`; link no `AuthHeader`.

Gates: `scripts/gates.sh` (GATE-16, GATE-17, grupo G4), `tests/async/official-timings.mjs`, `docs/development/quality-gates.md`. README: seção "Compras e pagamentos (F03)", com cartões de teste e "Por que o lock impede o overselling".

Testes existentes ajustados (intenção mantida; nenhum desabilitado):

| Teste | Antes | Agora | Motivo |
|---|---|---|---|
| `AuthFlowIT`, `RoleMatrixIT` | participante em `GET /api/me/tickets` = 404 (sem controlador) | = 200 | a rota passou a existir |
| `SecurityPrefixIT` | sonda "papel certo, rota sem controlador = 404" em `/api/me/tickets` | mesma sonda em `/api/me/sonda-sem-controlador` | idem |
| `f01-identity.spec.ts` | participante em `/api/me/tickets` ∈ {403, 404} | ∈ {403, 200} | idem |
| `auth.test.tsx` (CT-F01-004) | volta do login para `/me/tickets` mostrava o curinga da área privada | mostra a página "Meus ingressos" | rota da F03 tem precedência sobre o curinga, como previsto no `PrivateAreaPage` |
| `CatracaApplicationSmokeTest` | contexto sem `DataSource` | + `catraca.payments.worker.enabled=false` e `PlatformTransactionManager` simulado | o núcleo de compra e o worker exigem gerenciador de transações |

## Delivered capabilities

| Provide | Interface | Contrato | Consumidores | Testes |
|---|---|---|---|---|
| CAP-F03-001 Compra | `PurchaseService.purchase(PurchaseCommand) → PurchaseResult` | precedência: comando inválido (`InvalidRequest("buyerEmail")` só parceiro; `InvalidRequest("cardNumber")`) → evento ausente/não publicado (`EventNotAvailable`) → sem vaga (`SoldOut`) → `Accepted(TicketView pending)`. Nunca chamar dentro de transação existente (lança `IllegalStateException`). Ator vem do chamador autenticado; preço nunca vem do comando | F04 (`partnerapi`, `PurchaseCommand.partner`) | `PurchaseIT`, `PurchaseConcurrencyIT` |
| CAP-F03-002 Ingressos | `TicketQueries.findById/listByParticipant/listByEvent`, `TicketView` (FND + aditivo) | leitura sem lock | F05, F06, F07 | `PurchaseIT` |
| CAP-F03-003 Status de pagamento | worker: só `pending` muda; `result_note` = `applied_approved`, `applied_declined` ou `ignored_not_pending` | ingresso `cancelled`/`refunded`/`confirmed`/`declined` nunca é alterado pelo worker | F06 (cancela `pending`/`confirmed` sob o lock do evento; o worker espera o `FOR SHARE`) | `PaymentAsyncIT` |
| CAP-F03-004 Rotas da vitrine | `POST /api/me/events/{id}/purchases`, `GET /api/me/tickets`, `GET /api/me/tickets/{id}` | spec §20 | — | `PurchaseIT` |
| CAP-F03-005 Vagas | `availableSeats = max(0, capacity − (pending + confirmed))`, 0 se cancelado (`EventQueries`, F02) | ocupação derivada de `tickets` | F04, F07 | `PurchaseConcurrencyIT` |

## Dependencies

| Consome | De | Situação |
|---|---|---|
| `CurrentActor.require(PARTICIPANT)`, prefixo `/api/me/**` | F01 | `COMPLETED` |
| `EventLocks.lockForUpdate/lockForShare`, `OccupancyQuery`, `TicketLifecycle` (`createPending`, `confirm`, `decline`) | FND | `COMPLETED`, sem alteração |
| `EventQueries`, edição de lotação/preço sob o mesmo lock | F02 | `COMPLETED` |

## Commands executed and results

| Comando | Resultado | Código |
|---|---|---|
| `./scripts/gates.sh` (full) no candidato `a366b93` + commit de estado `eb50887` (só `project-state.json`), **na máquina do mantenedor**, execução `20261129t200356z-f832ba` | **GATE-01..17 PASS** (17/17; resultado `PASS — BASELINE ATUAL`): 149 unitários, 35 ArchUnit (8 ignorados herdados), 141 integração, GATE-16 19/19, 65 Vitest, 18 Playwright, GATE-14 sem achados em 19 logs, GATE-17 10/10. Árvore marcada como alterada só por um arquivo não versionado (`.catraca-all.bundle`, cópia de transferência deixada por esta sessão) | 0 |
| GATE-14 em `b1cd4da` (CI do PR da F03, antes da correção) | todos os gates passaram exceto GATE-14 com 1 achado: falso positivo provável do `requestId` (32 hexadecimais aleatórios com 16 dígitos seguidos). Corrigido em `a366b93` sem afrouxar a busca ([CHG-005](../../../changes/CHG-005-hygiene-request-id.md)) | 1 |
| `./scripts/gates.sh` (full) no commit `799f5a0`, sessão na nuvem, execução `20261129t193706z-96d6ae` | 17/17 PASS com ajustes de ambiente fora do commit (ver Known limitations) | 0 |
| GATE-17, medições (resposta da compra / estado final a partir do 202) | 0001 confirmado em 2,9 s; 0002 recusado em 2,4 s; 0099 recusado em 3,4 s; 0003 confirmado em 39,6 s; 0004 recusado em 35,0 s; cinco 0001 simultâneos confirmados em 2,4–3,9 s; todas as respostas de compra entre 9 e 38 ms | 0 |
| Execução anterior no commit `c0b17f7` | 16/17: GATE-13 falhou em 2 jornadas da F03 (compra da última vaga: o resultado sumia da tela ao recarregar o evento esgotado). Corrigido em `799f5a0` com teste Vitest de regressão; nenhum teste foi alterado para passar | 1 |
| `PurchaseConcurrencyIT` (local, PostgreSQL 17.12) | 8/8: 20 rodadas de 30 × 5 sempre 5 aceitas e 25 esgotadas; 2 rodadas pela vitrine 5 × 202 e 25 × 409 | 0 |
| `node scripts/governance/validate-state.mjs --summary` | consistente; F03 `AWAITING_EVALUATION` | 0 |

## Evidence references

`artifacts/quality-gates/20261129t200356z-f832ba/summary.txt` (fora do Git, na máquina do mantenedor), com `concurrency/async-07-official-timings.json` (GATE-17) e `backend/failsafe-reports/TEST-*ConcurrencyIT.xml`, `TEST-*AsyncIT.xml` (GATE-16).

## Decisions

1. **Garantia contra overselling**: lock pessimista na linha `events` + contagem na mesma transação curta (`READ COMMITTED`), igual para os dois canais. Nenhum lock em memória, nenhum contador; ocupação derivada de `tickets` (`pending` + `confirmed`). Explicação no README ("Por que o lock impede o overselling").
2. **Gateway fora da transação**: o atraso simulado é só o `due_at` do job (`now() + atraso`); nenhuma transação, thread ou conexão espera o gateway. O job é inserido na transação da compra (outbox): sem job órfão e sem ingresso sem job (`PurchaseRollbackIT`).
3. **Faixa rápida 2–4 s** (não 2–5 s): o brief exige o 0001 confirmado em até 5 s; com polling de 500 ms o pior caso fica em ~4,5 s (BRF-02). O GATE-17 mede no ambiente real.
4. **Precedência**: o cartão é validado antes do evento, então um id de evento malformado com cartão inválido responde 422 (o controlador passa `eventId` nulo em vez de 404 imediato).
5. **Resposta 202** (aceito para processamento) com `status: "pending"`; erros `event_not_available` (404), `sold_out` (409, mensagem "Ingressos esgotados"), `invalid_request` (422), `ticket_not_found` (404 para ingresso alheio ou inexistente, com `authz.denied` no log).
6. **Visitante**: a página do evento mostra "Entre como participante para comprar", com link para o login que volta ao evento (OPEN-P-11). Organizador não recebe formulário (e o backend responde 403).
7. **Cartão**: só `card_last4` é gravado; `PurchaseCommand.toString` mascara; logs têm só ids, canal, preço e atraso. Testes e nomes de teste não contêm número completo (GATE-14).
8. **Propriedades**: os nomes já existentes da FND foram mantidos (`catraca.payments.gateway.fast-range/slow-range`, `catraca.payments.worker.poll-interval`); a spec §19 os cita abreviados (`catraca.gateway.*`). Os valores são os da spec.
9. **Shutdown**: `spring.task.scheduling.shutdown.await-termination` (10 s) para não interromper um job no meio; se interromper, a transação é desfeita e o job continua `scheduled`.

## Known limitations

- **Gates na nuvem**: a execução `20261129t193706z-96d6ae` (sessão na nuvem) precisou de imagens-base locais ajustadas, de um espelho local do Maven Central e das três linhas `# syntax=` removidas fora do commit. A evidência oficial do candidato é a execução `20261129t200356z-f832ba`, feita na máquina do mantenedor com a árvore versionada intacta.
- CT-F03-020 (reinício) foi validado com job vencido há 10 min sendo processado no ciclo seguinte (`PaymentAsyncIT`), não com reinício real do container; o avaliador executa o reinício.
- CT-F03-003 (unicidade do código) se apoia na constraint `UNIQUE(code)` e no gerador com nova tentativa da FND; os testes conferem formato e ausência de duplicatas nos ids aceitos, não colisões forçadas.
- O fluxo HTTP oficial de concorrência pela API de parceiros (CONC-01/02) é da F04; aqui a concorrência é provada no serviço e pela vitrine.

## Blockers

Nenhum de código. Dependência de integração: o PR `chore/reconcile-state-f02` (conciliação da F02 e correção do GATE-02) precisa entrar na `main` antes do PR da F03; a branch da F03 já o contém por merge commit.

## Remaining work

| Item | Responsável | Quando |
|---|---|---|
| Avaliação independente CT-F03-001..022 (itens `[tempo oficial]` no modo padrão) | avaliador, sessão nova | agora |
| PR, gates na `main`, tag `wave-3-done`, `COMPLETED` | integrador | depois da aprovação |
| CONC-01/02 pela API de parceiros, XAC-F03-F04-* | F04 | W4 |
| Check-in (`markCheckedIn`), XAC-F03-F05-* | F05 | W4 |
| Cancelamento (`cancelAllForEvent`), XAC-F03-F06-* | F06 | W5 |

### Para W4 e seguintes

- **F04**: chame `PurchaseService.purchase(PurchaseCommand.partner(eventId, partnerId, email, card))` fora de qualquer transação e mapeie `PurchaseResult` para o contrato fixo; não reimplemente validação, lock nem contagem.
- **F05**: `TicketLifecycle.markCheckedIn` (FND) continua sendo a única escrita de check-in; leia o ingresso por `TicketQueries`.
- **F06**: cancele sob `EventLocks.lockForUpdate`; o worker trava o evento com `FOR SHARE` antes de aplicar o resultado e só muda `pending`, então resposta tardia nunca reativa `cancelled`/`refunded` (`PaymentAsyncIT`).
- **F07**: receita só de `confirmed`; vagas pela fórmula de CAP-F03-005.

## Next action

Avaliador em sessão nova: avaliar F03 no commit `a366b935178df336b810aef64d4449bde4fa4e1d` pelo pacote [`evaluations/requests/REQ-F03-20261129-a366b93.md`](../evaluations/requests/REQ-F03-20261129-a366b93.md).
