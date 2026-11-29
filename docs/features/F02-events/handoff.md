# F02 — Handoff

> Handoff de integração ([PRD §28](../../PRD.md#28-estratégia-de-handoff), [integrator.md](../../agents/integrator.md) passo 7). Atualizações posteriores **acrescentam** uma seção datada; o conteúdo anterior não é apagado.

## 2026-11-29 — Conciliação do estado após a integração

A F02 foi integrada na `main` pelo PR #9 (merge `c6d1fd7`) **antes** de a avaliação independente terminar. O relatório [EVAL-F02-001](evaluations/EVAL-F02-001-20261129.md) (APROVADA, 14/14 PASS, commit avaliado `0ba8a30`) ficou na branch `docs/f02-eval-001`, e o `project-state.json` da `main` manteve a F02 em `PLANNED`. Esta conciliação integra aquela branch (merge commit) e registra as transições, todas com evidências já versionadas: `PLANNED → READY → IN_PROGRESS → AWAITING_EVALUATION (candidato 0ba8a30) → IN_EVALUATION → AWAITING_INTEGRATION (--report EVAL-F02-001) → COMPLETED (PR #9, merge c6d1fd7)`.

| Campo | Valor |
|---|---|
| Feature | F02 — Gestão de eventos e vitrine (W2) |
| Versão da spec, do plano e do contrato | spec 0.2.0, plano 0.1.0, contrato 0.2.0 |
| Branch e commit candidato | `feature/F02-events` @ `0ba8a30ae6c5ab777dc35bb49fba467cf3a6b048` (head do PR `0dc4b57`, só documentação depois do candidato) |
| Commit de merge na `main` e link do PR | `c6d1fd7b3f798c310f03898c4686cc9edf527f0b` — https://github.com/igorblopes/desafio-catraca/pull/9 |
| Capacidades entregues (CAP-*) e o item de contrato que comprova cada uma | CAP-F02-001..005, comprovadas por CT-F02-001..014 (EVAL-F02-001, 14/14 PASS); `EventQueries`, `EventLocks` (variantes com dono), `EventSnapshot`, SPI `OccupancyQuery` implementada em `tickets` |
| Interfaces disponibilizadas (assinaturas) | ver [HO-F02-002](handoffs/HO-F02-002-implementation.md) e [EVAL-F02-001 §4.1](evaluations/EVAL-F02-001-20261129.md) |
| Dependências satisfeitas (DEP-*) | FND e F01 `COMPLETED` |
| Comandos de execução usados | `node scripts/governance/state.mjs` (transições acima); `node scripts/governance/validate-state.mjs --summary`; `node --test tests/governance/*.test.mjs`; `./scripts/gates.sh` |
| Resultado dos gates (com caminhos dos relatórios) | candidato: `20261129t165733z-aaea55` (GATE-01..14 PASS, GATE-15 FAIL por estado da F01 não conciliado no candidato); `main` `c6d1fd7` (mesmo código): `20261129t170115z-8e1e14` (full, rc=0). Cópias em `evaluations/evidence/EVAL-F02-001/gates/` |
| Avaliações (EVAL-*, a mais recente primeiro) | [EVAL-F02-001](evaluations/EVAL-F02-001-20261129.md) — APROVADA, commit avaliado `0ba8a30` |
| Limitações conhecidas | [EVAL-F02-001 §7](evaluations/EVAL-F02-001-20261129.md#7-limitações): fixtures de ingresso (CT-F02-007/010) não provam consistência com compras reais nem concorrência lotação × compra |
| Decisões tomadas (locais e ADRs novos) | nenhum ADR novo; [CHG-004](../../changes/CHG-004-report-item-comp-label.md) (o validador aceita `CT-… (Comp)` na tabela do relatório) |
| Itens pendentes por dependência e momento que os fecha | nenhum no contrato da F02. Cross-feature em contratos de outras features: XAC-F02-F03-003/004/007 (F03, W3), XAC-F02-F04-001 (F04, W4), XAC-F02-F05-001 (F05, W4), XAC-F02-F06-001/002 (F06, W5), XAC-F02-F07-001 (F07, W6) |
| Riscos de integração | merge antes da avaliação (desvio de processo; código avaliado e integrado idênticos, conforme EVAL-F02-001 §1) |
| Alterações em contratos compartilhados (só aditivas; consumidores afetados) | nenhuma pela conciliação |
| Migrations criadas (faixa `V<n>_*`) | nenhuma |

### Nota sobre o registro do estado

Como na conciliação da F01, as transições até `IN_EVALUATION` usaram `--root` apontando para a árvore da `main` `c6d1fd7` (sem o relatório) e `--state` para o arquivo real; `AWAITING_INTEGRATION --report` e `COMPLETED` usaram a árvore atual, com veredito e commit avaliado lidos do relatório. A evidência de gates registrada é a execução da `main` com o mesmo código, porque a do candidato falhou só no GATE-15 de estado (EVAL-F02-001 §7).
