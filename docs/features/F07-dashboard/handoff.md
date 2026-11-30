# F07 — Handoff

> Handoff de integração ([PRD §28](../../PRD.md#28-estratégia-de-handoff), [integrator.md](../../agents/integrator.md) passo 7). Atualizações posteriores **acrescentam** uma seção datada; o conteúdo anterior não é apagado.

## 2026-11-30 — Registro de integração na W6 (Passo 20.2, retroativo)

Este handoff **não existia** quando a F07 foi integrada (lacuna G-1 da [XFV-001](../../validation/cross-feature/evaluation-001.md), NC-06 da [DOC-REVIEW-001](../../validation/documentation-review-001.md) e NC-A06 da [AUDIT-001](../../audit/audit-001.md)). Ele foi escrito no Passo 20.2 (tratamento das não conformidades), **depois** da integração, só com fatos verificáveis no Git e nos relatórios já commitados. Nenhuma execução nova de gates ou de testes é declarada aqui; os resultados citados são dos relatórios de origem.

**Como a F07 entrou na `main`.** Não houve PR próprio da branch `feature/F07-dashboard` (tip `d5a9744`; `git ls-remote origin 'refs/pull/*/head'` não lista esse commit). Os commits da feature entraram pelo [PR #31](https://github.com/igorblopes/desafio-catraca/pull/31), cuja branch `docs/f07-eval-001` (`019a0a1`) é a branch da feature acrescida de um único commit com o relatório EVAL-F07-001 (merge `a8c3c0f`, 2026-11-30T20:02:35Z). `git diff --name-only cf98056 019a0a1` lista só `docs/features/F07-dashboard/{evaluations,handoffs}/**` e `project-state.json`: o código integrado é o avaliado.

| Campo | Valor |
|---|---|
| Feature | F07 — Painel de indicadores do evento (W6, sequencial) |
| Versão da spec, do plano e do contrato | contrato 0.2.0; spec e plano do commit avaliado |
| Branch e commit candidato | `feature/F07-dashboard` @ `cf98056da5b98aa3e4e0af6b3eb9b2e1ef0ef812`, partindo de `e519f33` (`main` com a F06 integrada, PR #30); depois do candidato, só o handoff de implementação, o pedido de avaliação e o estado (`d5a9744`) |
| Commit de merge na `main` e link do PR | `a8c3c0fd8812a8dfdcb7f0db2b81fd7dd90e69cb` — https://github.com/igorblopes/desafio-catraca/pull/31 (branch `docs/f07-eval-001`, ver acima) |
| Capacidades entregues (CAP-*) e o item de contrato que comprova cada uma | CAP-F07-001 (seis indicadores R12 de um evento, só para o organizador dono): CT-F07-001..017, todos PASS no EVAL-F07-001 |
| Interfaces disponibilizadas (assinaturas) | `dashboard.api.DashboardQuery.metrics(UUID eventId, UUID organizerId) → Optional<EventMetrics>`; `GET /api/organizer/events/{eventId}/dashboard` (200 com `confirmed`, `pending`, `checkIns`, `availableSeats`, `revenueCents`, `refunded`; 404 `not_found` para evento inexistente ou alheio); seção "Painel" na página de gestão (fonte: [HO-F07-001](handoffs/HO-F07-001-implementation.md)) |
| Dependências satisfeitas (DEP-*) | FND, F01, F02, F03 `COMPLETED`; validação com F04, F05 e F06 `COMPLETED` |
| Resultado dos gates (com caminhos dos relatórios) | candidato `cf98056`: implementador `20261130t170347z-5b4a21` ([resumo](handoffs/evidence/HO-F07-001/gates/)); avaliador `20261130t193135z-b5b047`, 17/17 PASS ([EVAL-F07-001](evaluations/EVAL-F07-001-20261130.md)); `main` `a8c3c0f`: `20261130t201116z-327db6`, 17/17 PASS na [XFV-001](../../validation/cross-feature/evaluation-001.md). A CI do GitHub no merge `a8c3c0f` ficou vermelha (AUDIT-001 §26, NC-A07) |
| Avaliações (EVAL-*, a mais recente primeiro) | [EVAL-F07-001](evaluations/EVAL-F07-001-20261130.md) — APROVADA (17/17), commit `cf98056` |
| Estado | `F07` `COMPLETED` com PR #31 e `integratedCommit` `a8c3c0f` (transição registrada em 2026-11-30T20:38:18Z) |
| Limitações conhecidas | "Vagas disponíveis" com `greatest(…, 0)` (ADR-010; observação O-1 do EVAL-F07-001); sem tempo real, gráficos ou exportação (fora do escopo) |
| Decisões tomadas (locais e ADRs novos) | agregação sob demanda (ADR-010), nenhum ADR novo |
| Itens pendentes por dependência e momento que os fecha | nenhum no contrato da F07; reexecução no fluxo do avaliador na HML |
| Riscos de integração | integração por uma branch de avaliação, sem PR da branch da feature (desvio de processo registrado aqui, sem efeito no código); paralelismo da W4 não comprovado (BLK-006), sem relação com a F07 |
| Alterações em contratos compartilhados | nenhuma (fonte: HO-F07-001) |
| Migrations criadas | nenhuma (CT-F07-007) |
