# F04 — Handoff

> Handoff de integração ([PRD §28](../../PRD.md#28-estratégia-de-handoff), [integrator.md](../../agents/integrator.md) passo 7). Atualizações posteriores **acrescentam** uma seção datada; o conteúdo anterior não é apagado.

## 2026-11-30 — Integração na W4 (Passo 15)

A F04 entrou na `main` pelo PR #18 (merge `1149585`, 2026-11-29T22:31:52Z) **antes** da avaliação independente; o EVAL-F04-001 (22:33–23:05Z) avaliou o candidato `33094de` e o integrador conferiu que a `main` tem o mesmo código de produção da F04 ([relatório de integração §9](../../development/parallel-wave-04-integration.md#9-commits-avaliados-e-correspondência-com-o-código)). Estado: `AWAITING_INTEGRATION → AWAITING_CROSS_FEATURE`, pendente o IC-W4.

| Campo | Valor |
|---|---|
| Feature | F04 — API de parceiros (W4, paralela com F05) |
| Versão da spec, do plano e do contrato | contrato 0.2.0 (CHG-002); spec e plano do commit avaliado |
| Branch e commit candidato | `feature/F04-partner-api` @ `33094de4e3e5c518936d951341c53df28df70aab` (HEAD do PR `78d5cd3`: só pedido de avaliação, handoff e estado depois do candidato) |
| Commit de merge na `main` e link do PR | `114958542163726e9e4de31f7db0bbd461d62d8e` — https://github.com/igorblopes/desafio-catraca/pull/18 |
| Capacidades entregues (CAP-*) e o item de contrato que comprova cada uma | CAP-F04-001 (contrato HTTP de parceiros): CT-F04-001..020 PASS no EVAL-F04-001; CT-F04-021 (`checkedIn` refletindo o check-in) aguarda o IC-W4 |
| Interfaces disponibilizadas (assinaturas) | só HTTP: `GET /api/partner/events`, `POST /api/partner/events/{eventId}/purchases`, `GET /api/partner/tickets/{ticketId}` com `X-Api-Key` ([spec §20](spec.md#20-contratos-http)); nenhuma interface Java nova (só `partnerapi.web`) |
| Dependências satisfeitas (DEP-*) | FND, F01, F02, F03 `COMPLETED` |
| Comandos de execução usados | `node scripts/governance/state.mjs transition F04 AWAITING_CROSS_FEATURE --pr …/pull/18 --integrated 1149585…`; `./scripts/gates.sh`; `check-parallelism.mjs --github …` |
| Resultado dos gates (com caminhos dos relatórios) | candidato: `20261129t221345z-d78805` 17/17 PASS (HO-F04-001); `main` `eb3ab42` (F04 + F05): `20261130t110939z-21ea4e` 17/17 PASS ([resumo](../../development/evidence/wave-04-integration/gates-main-eb3ab42-summary.txt)) |
| Avaliações (EVAL-*, a mais recente primeiro) | [EVAL-F04-001](evaluations/EVAL-F04-001-20261129.md) — APROVADA_PARCIALMENTE (20 PASS, CT-F04-021 BLOCKED), commit `33094de` |
| Limitações conhecidas | evento cancelado real só com a F06 (CT-F04-008 cobre rascunho/inexistente) |
| Decisões tomadas (locais e ADRs novos) | nenhum ADR novo |
| Itens pendentes por dependência e momento que os fecha | CT-F04-021 (XAC-F04-F05-002) → IC-W4, pacote [REQ-F04-20261130-eb3ab42](evaluations/requests/REQ-F04-20261130-eb3ab42.md). Futuros em outros contratos: XAC-F04-F06-001, XAC-M-002 (F06); XAC-M-003, XAC-M-008 (F07) |
| Riscos de integração | merge antes da avaliação (desvio registrado); paralelismo da W4 não comprovado (BLK-006) |
| Alterações em contratos compartilhados (só aditivas; consumidores afetados) | nenhuma |
| Migrations criadas (faixa `V<n>_*`) | nenhuma |

Verificações cross-feature do integrador na `main` (não substituem o IC-W4): [parallel-wave-04-integration.md §16–§17](../../development/parallel-wave-04-integration.md#16-resultados-dos-testes-cross-feature).
