# F06 — Handoff

> Handoff de integração ([PRD §28](../../PRD.md#28-estratégia-de-handoff), [integrator.md](../../agents/integrator.md) passo 7). Atualizações posteriores **acrescentam** uma seção datada; o conteúdo anterior não é apagado.

## 2026-11-30 — Integração na W5 (registro do integrador antes do Passo 17)

A F06 entrou na `main` pelo PR #28 (merge `4e13171`, 2026-11-30T15:57:57Z) **antes** da avaliação independente; o EVAL-F06-001 avaliou depois o candidato `f4735f8` e aprovou 19/19, e o PR #29 (merge `9ef137b`) trouxe o relatório. O desvio de ordem já está registrado no próprio relatório ([EVAL-F06-001 §10](evaluations/EVAL-F06-001-20261130.md)). O integrador conferiu que o código integrado é o avaliado: `git diff 07afc76 4e13171` é vazio e `git diff --name-only f4735f8 9ef137b` só lista `docs/features/F06-cancellation/{evaluations,handoffs}/**` e `project-state.json`. O contrato da F06 não tem item que dependa de feature futura (os indicadores após o cancelamento são CT-F07-011/012 no contrato da F07), então a transição é direta: `AWAITING_INTEGRATION → COMPLETED`.

| Campo | Valor |
|---|---|
| Feature | F06 — Cancelamento de eventos e estornos (W5, sequencial) |
| Versão da spec, do plano e do contrato | contrato 0.2.0 (CHG-002); spec e plano do commit avaliado |
| Branch e commit candidato | `feature/F06-cancellation` @ `f4735f8f7dd83ade53d03251ec6fce8fd046fde6` (HEAD do PR `07afc76`: só handoff, pedido de avaliação e estado depois do candidato) |
| Commit de merge na `main` e link do PR | `4e1317101376ce620311a5f7640631c2e06d1353` — https://github.com/igorblopes/desafio-catraca/pull/28 (relatório: PR #29, merge `9ef137bfb4a69f781b41e9146b2e55d23bcfee98`) |
| Capacidades entregues (CAP-*) e o item de contrato que comprova cada uma | CAP-F06-001 (cancelamento irreversível, só pelo dono): CT-F06-001, 002, 005..007, 009, 010; CAP-F06-002 (transição em lote `confirmed → refunded`, `pending → cancelled`, `declined` intacto): CT-F06-003, 004, 008, 011..016 — todos PASS no EVAL-F06-001 |
| Interfaces disponibilizadas (assinaturas) | `cancellation.api.EventCancellationService.cancel(UUID eventId, Actor actor) → Optional<CancellationResult>` (`Cancelled{pendingCancelled, confirmedRefunded}` \| `NotCancellable{current}`); rota `POST /api/organizer/events/{eventId}/cancel` (200 / 401 / 403 / 404 `not_found` / 409 `not_cancellable` / 503); seção da página de gestão registrada por `registerCancellationSection` (linha em `frontend/src/App.tsx`); prop aditiva `onEventChanged` em `ManagementSectionProps` |
| Dependências satisfeitas (DEP-*) | FND, F01, F02, F03 `COMPLETED`; validação com F04 e F05 `COMPLETED` |
| Comandos de execução usados | `./scripts/gates.sh` na `main` `9ef137b`; `node scripts/governance/state.mjs transition F06 COMPLETED --pr https://github.com/igorblopes/desafio-catraca/pull/28 --integrated 4e1317101376ce620311a5f7640631c2e06d1353`; `node scripts/governance/validate-state.mjs --summary` (= 0) |
| Resultado dos gates (com caminhos dos relatórios) | candidato `f4735f8`: `20261130t154143z-cc31e7` (implementador) e a execução do avaliador no EVAL-F06-001 (17/17 PASS); `main` `9ef137b`: `artifacts/quality-gates/20261130t165043z-d10342` (worktree `catraca-int-f06` na máquina do mantenedor), **17/17 PASS**, G1–G7 PASS, Vitest 89/89, E2E 25/25, CONC/ASYNC 33/33, GATE-17 10/10 |
| Avaliações (EVAL-*, a mais recente primeiro) | [EVAL-F06-001](evaluations/EVAL-F06-001-20261130.md) — APROVADA (19/19), commit `f4735f8` |
| Limitações conhecidas | Sem cancelamento de rascunho nem de ingresso individual; reembolso é só o status `refunded` (sem gateway de estorno), conforme o escopo do brief |
| Decisões tomadas (locais e ADRs novos) | nenhum ADR novo; a seção de cancelamento é registrada em `App.tsx` (mesmo padrão da F05); ingresso estornado preserva `checked_in` como histórico (a F07 conta Check-ins só de `confirmed`) |
| Itens pendentes por dependência e momento que os fecha | nenhum no contrato da F06. Em outros contratos: XAC-F06-F07-001 e XAC-M-004 (painel após o cancelamento) → CT-F07-011, CT-F07-012 (W6); reexecução de CT-F06-011 na HML |
| Riscos de integração | merge antes da avaliação (desvio registrado no EVAL-F06-001, sem efeito no código); paralelismo da W4 ainda não comprovado (BLK-006, crítico para HML e entrega, não para a W6) |
| Alterações em contratos compartilhados (só aditivas; consumidores afetados) | `ManagementSectionProps.onEventChanged` (aditiva, frontend; seções antigas ignoram). Nenhuma alteração em `EventLocks`, `EventCancellation`, `TicketLifecycle` |
| Migrations criadas (faixa `V<n>_*`) | nenhuma |

Estado após este registro: F06 `COMPLETED` e W5 concluída; F07 `PLANNED → READY` (dependências F01–F03 integradas, validação com F04–F06 concluídas), pronta para o Passo 17.
