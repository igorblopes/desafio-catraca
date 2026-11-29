# HO-20261129 — Handoff de partida da W4 para o implementador da F04

> Handoff de atividade fora de feature ([template](../templates/handoff-template.md)): coordenação da wave paralela (Passo 12) → implementador da F04 (Passo 13). Baseline, branch e worktree já criadas em 2026-11-29; F03 aceita pelo mantenedor com o relatório independente ainda pendente ([readiness](../development/parallel-wave-04-readiness.md)). Não substitui spec, plano nem contrato.

## Identification

| Campo | Valor |
|---|---|
| Tipo | `blocker` → implementação (partida da wave) |
| Atividade | Preparação da wave paralela W4 (Passo 12) |
| Papel de quem recebe | Implementador (sessão A) |
| Feature / Wave | F04 — API de parceiros / W4, **simultânea** com F05 |
| Branch | `feature/F04-partner-api` (criada localmente a partir da baseline; ainda sem push) |
| Worktree | `D:/Projetos/Fullcycle/catraca-f04` (criada, com `.env` pronto) |
| Baseline (`wave-3-done`, tag local) | `a55a47352e5203561e63b082a4fd3c132a591b6d` — mesmo SHA da F05 |
| Data (UTC) | 2026-11-29 |

## Objective

Implementar a CAP-F04-001 (três rotas fixas `/api/partner/*`) como **adaptador** do núcleo de compra da F03, até um commit candidato com gates verdes e pedido de avaliação. Não começar antes de a baseline existir e de o mantenedor atribuir a feature.

## Documents (ler nesta ordem, nada além)

1. [AGENTS.md](../../AGENTS.md) e [implementer.md](../agents/implementer.md)
2. [spec](../features/F04-partner-api/spec.md) (§12–§30), [plan](../features/F04-partner-api/plan.md), [contract](../features/F04-partner-api/contract.md) 0.2.0
3. [parallel-wave-04.md](../development/parallel-wave-04.md) §5–§9, §12–§16, §20
4. [HO-F03-001](../features/F03-purchases/handoffs/HO-F03-001-implementation.md) §"Para W4 e seguintes" e o relatório `EVAL-F03-*` mais recente (pendente)
5. [shared-test-procedures.md](../features/shared-test-procedures.md) §6 (PROC-CONC-OFFICIAL)

## Environment

| Item | Valor |
|---|---|
| `.env` da worktree (não versionado) | `CATRACA_ENV=f04` e `CATRACA_HTTP_PORT=8084` |
| Projeto Compose / volume / imagens | `catraca-f04` / `catraca-f04_db-data` / `catraca-f04-{api,web}` |
| URL | http://localhost:8084 (API em `/api`, same-origin) |
| Subir / derrubar | `./scripts/up.sh` / `./scripts/down.sh` (só este ambiente) |
| Gates | `./scripts/gates.sh` (oficial) · `--profile fast` durante o trabalho |
| Chave de parceiro da seed | `KEY=catraca-local-partner-key-2026` (README, contas de desenvolvimento) |

## Consumes (interfaces reais)

| Capacidade | Interface | Regra de uso |
|---|---|---|
| CAP-F01-003 | `PartnerKeyFilter` + `PartnerAuthenticator` já protegem `/api/partner/**` (401 `{"error":"unauthorized"}`) | Ler o `Partner` autenticado do contexto; **não** reimplementar autenticação |
| CAP-F02-001 | `EventQueries.listPublished()` → `PublicEventView` | DTO próprio com exatamente `id, name, startsAt, priceCents, availableSeats` (sem `venue`); sem filtro próprio |
| CAP-F03-001 | `PurchaseService.purchase(PurchaseCommand.partner(eventId, partnerId, buyerEmail, cardNumber))` | Chamar **fora** de transação; mapear `Accepted`→202, `InvalidRequest`→422, `EventNotAvailable`→404, `SoldOut`→409 |
| CAP-F03-002 | `TicketQueries.findById` → `TicketView` | Sem filtro de canal nem de parceiro |

> [!CAUTION]
> A API **não** tem mecanismo próprio de reserva de vagas, lock, contagem ou validação de cartão: tudo isso é do `PurchaseService` (INV-001, INV-013). `partnerapi` não acessa persistência nem `payments` (CT-F04-013).

## Mandatory external contract

[spec §20](../features/F04-partner-api/spec.md#20-contratos-http), literal: `GET /api/partner/events` 200 (array na raiz, inclusive esgotados), `POST /api/partner/events/{eventId}/purchases` 202 `{ticketId, code, status:"pending"}`, `GET /api/partner/tickets/{ticketId}` 200 `{ticketId, code, eventId, status, checkedIn}`. Erros `{"error":"<código>"}`; precedência 401 → 422 → 404 `event_not_available` → 409 `sold_out`; 404 `ticket_not_found`. Compra pela API nunca vinculada a conta de participante.

## Shared files and restrictions

Ver [parallel-wave-04 §8](../development/parallel-wave-04.md#8-arquivos-compartilhados). Pode editar: `partnerapi/**`, testes próprios, `scripts/eval/official-concurrency.sh`, uma linha `eval:concurrency` no `package.json`, seção "API de parceiros" do README, a própria entrada do estado. Não edita: `SecurityConfiguration`, `tickets.*`, `events.*`, `identity.*`, migrations, frontend, arquivos da F05. Advice de erro com `assignableTypes` dos controllers de `partnerapi`. Mudança em contrato compartilhado: [§7](../development/parallel-wave-04.md#7-contratos-compartilhados-e-política-de-estabilidade).

## Checkpoints

CP-F04-01 testes de contrato → CP-F04-02 três rotas → CP-F04-03 ArchUnit → CP-F04-04 concorrência oficial (2 × 30, 5/25) → CP-F04-05 candidato → avaliação individual (CT-F04-021 BLOCKED) → PR → CP-F04-06 IC-W4.

## Commits

Primeiro commit real logo no início (ex.: testes de contrato) e `git push -u origin feature/F04-partner-api`; depois commits pequenos e frequentes (`feat(F04): …`, `test(F04): …`). Nada de commit vazio, data alterada ou concentração num commit final. A sobreposição com a F05 é verificada pelas datas reais (`check-parallelism.mjs`).

## Evaluation and cross-feature

Avaliador independente (sessão nova) executa CT-F04-001..020 no candidato; CT-F04-021 (XAC-F04-F05-002) fica BLOCKED até o IC-W4. XAC sob responsabilidade da F04 na W4: XAC-F01-F04-001, XAC-F02-F04-001, XAC-F03-F04-001..005, XAC-M-001, XAC-M-005, XAC-M-006, XAC-FND-F04-001.

## Blockers

| Impedimento | Ação | Responsável |
|---|---|---|
| `EVAL-F03` ainda não publicado (F03 aceita pelo mantenedor) | Conferir o relatório antes de pedir `IN_PROGRESS`; se a F03 for reprovada, receber a correção por `git merge main` | Integrador / mantenedor |
| Atribuição explícita da F04 | Mantenedor atribui | Mantenedor |

## Next action

Abrir uma sessão nova na worktree já criada, conferir `git rev-parse HEAD` = baseline, com a F04 em `READY` (transição do integrador), `state.mjs transition F04 IN_PROGRESS --branch feature/F04-partner-api`, e começar pela TASK-F04-002 **ao mesmo tempo** que a sessão da F05.
