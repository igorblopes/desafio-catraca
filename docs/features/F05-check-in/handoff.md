# F05 — Handoff

> Handoff de integração ([PRD §28](../../PRD.md#28-estratégia-de-handoff), [integrator.md](../../agents/integrator.md) passo 7). Atualizações posteriores **acrescentam** uma seção datada; o conteúdo anterior não é apagado.

## 2026-11-30 — Integração na W4 (Passo 15)

A F05 entrou na `main` pelo PR #21 (merge `3a3efe6`, 2026-11-30T10:25:03Z) **antes** da avaliação independente; o EVAL-F05-001 (10:26–10:36Z) avaliou o candidato `12a191f` e o integrador conferiu que a `main` difere dele só no `backend/Dockerfile` (PR #23, novas tentativas de download) ([relatório de integração §9](../../development/parallel-wave-04-integration.md#9-commits-avaliados-e-correspondência-com-o-código)). Estado: `AWAITING_INTEGRATION → AWAITING_CROSS_FEATURE`, com CT-F05-012 pendente do IC-W4 (PRD §24.4 exige a reexecução na `main`; o EVAL-F05-001 o executou no candidato).

| Campo | Valor |
|---|---|
| Feature | F05 — Check-in de participantes (W4, paralela com F04) |
| Versão da spec, do plano e do contrato | contrato 0.2.0 (CHG-002); spec e plano do commit avaliado |
| Branch e commit candidato | `feature/F05-check-in` @ `12a191fb51745980125764a13dcfd48718b9b4f1` (HEAD do PR `b98a07b`: só pedido de avaliação e estado depois do candidato) |
| Commit de merge na `main` e link do PR | `3a3efe659dca2155e3696503fcf985eed816b527` — https://github.com/igorblopes/desafio-catraca/pull/21 |
| Capacidades entregues (CAP-*) e o item de contrato que comprova cada uma | CAP-F05-001 (registro de check-in) e CAP-F05-002 (`checkedIn` atualizado): CT-F05-001..012 PASS no EVAL-F05-001 |
| Interfaces disponibilizadas (assinaturas) | `checkin.api.CheckInService.checkIn(UUID eventId, String code, Actor actor) → Optional<CheckInResult>`; `CheckInOutcome` (5 saídas R10); rota `POST /api/organizer/events/{eventId}/check-ins`; seção da página de gestão registrada por `registerCheckInSection` (linha em `frontend/src/App.tsx`) |
| Dependências satisfeitas (DEP-*) | FND, F01, F02, F03 `COMPLETED` |
| Comandos de execução usados | `state.mjs pending-add F05 --item CT-F05-012 … --closes-at IC-W4`; `state.mjs transition F05 AWAITING_CROSS_FEATURE --pr …/pull/21 --integrated 3a3efe6…`; `./scripts/gates.sh` |
| Resultado dos gates (com caminhos dos relatórios) | candidato: `20261130t100918z-515125` (implementador) e `20261130t102716z-395d2e` (avaliador), 17/17 PASS; `main` `eb3ab42`: `20261130t110939z-21ea4e` 17/17 PASS |
| Avaliações (EVAL-*, a mais recente primeiro) | [EVAL-F05-001](evaluations/EVAL-F05-001-20261130.md) — APROVADA (12/12), commit `12a191f` |
| Limitações conhecidas | "Evento cancelado" só por fixture até a F06 (a regra 2 da R10 já está no código, sob lock compartilhado do evento) |
| Decisões tomadas (locais e ADRs novos) | nenhum ADR novo; a seção de check-in é registrada em `App.tsx` e não em `featureRoutes.ts` (a lista de seções da F02 é verificada por teste); F06/F07 devem seguir o mesmo padrão |
| Itens pendentes por dependência e momento que os fecha | CT-F05-012 (XAC-F04-F05-001) → IC-W4, pacote [REQ-F05-20261130-eb3ab42](evaluations/requests/REQ-F05-20261130-eb3ab42.md). Futuros em outros contratos: XAC-F05-F06-001..003, XAC-M-007 (F06); XAC-F05-F07-001, XAC-M-004 (F07) |
| Riscos de integração | merge antes da avaliação (desvio registrado); paralelismo da W4 não comprovado (BLK-006) |
| Alterações em contratos compartilhados (só aditivas; consumidores afetados) | nenhuma (usa `EventLocks.lockOwnedForShare`, `TicketQueries.findByCode/findById`, `TicketLifecycle.markCheckedIn` existentes) |
| Migrations criadas (faixa `V<n>_*`) | nenhuma |
