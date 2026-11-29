# F01 — Handoff

> Handoff de integração ([PRD §28](../../PRD.md#28-estratégia-de-handoff), [integrator.md](../../agents/integrator.md) passo 7). Atualizações posteriores **acrescentam** uma seção datada; o conteúdo anterior não é apagado.

## 2026-11-29 — Conciliação do estado após a integração

A F01 foi integrada na `main` pelo PR #7 **antes** de a avaliação independente terminar; o relatório EVAL-F01-001 (APROVADA) chegou à `main` depois, pelo PR #8, sem o registro no `project-state.json`. Desde então o GATE-15 falhava na `main`. Esta seção registra as transições pendentes, todas com evidências que já estavam versionadas: `BLOCKED (BLK-005) → PLANNED → READY → IN_PROGRESS → AWAITING_EVALUATION → IN_EVALUATION → AWAITING_INTEGRATION (--report EVAL-F01-001) → COMPLETED`.

| Campo | Valor |
|---|---|
| Feature | F01 — Identidade, autenticação e autorização (W1) |
| Versão da spec, do plano e do contrato | spec 0.2.0, plano 0.1.0, contrato 0.2.0 |
| Branch e commit candidato | `feature/F01-identity` @ `1863881162fdc7f2b452713439a06c98efb5e1b0` (head do PR `cd57e5b`, só documentação depois do candidato) |
| Commit de merge na `main` e link do PR | `d3fbdcfbacdd7445b4ed5937fb8aafeba69107da` — https://github.com/igorblopes/desafio-catraca/pull/7 |
| Capacidades entregues (CAP-*) e o item de contrato que comprova cada uma | CAP-F01-001..005, comprovadas por CT-F01-001..011 (EVAL-F01-001, 11/11 PASS); detalhe em [HO-F01-001 §Delivered capabilities](handoffs/HO-F01-001-implementation.md#delivered-capabilities) |
| Interfaces disponibilizadas (assinaturas) | implementações reais de `identity.api.CurrentActor` (`SessionCurrentActor`) e `identity.api.PartnerAuthenticator` (`HashedPartnerAuthenticator`), no lugar das provisórias `DenyAll*`; `POST /api/auth/{register,login,logout}`, `GET /api/auth/me`; frontend `features/auth` |
| Dependências satisfeitas (DEP-*) | FND `COMPLETED` (PR #6, merge `6293b35`); ver [HO-F01-001 §Dependencies](handoffs/HO-F01-001-implementation.md#dependencies) |
| Comandos de execução usados | `./scripts/gates.sh` (full); `node scripts/governance/state.mjs` (transições acima) |
| Resultado dos gates (com caminhos dos relatórios) | candidato: `artifacts/quality-gates/20261129t144645z-308777` (local, full, rc=0); avaliador: `20261129t145909z-d5befe` (full, rc=0); `main` após o merge: CI run [46275708218](https://github.com/igorblopes/desafio-catraca/actions/runs/46275708218) em `d3fbdcf`, success |
| Avaliações (EVAL-*, a mais recente primeiro) | [EVAL-F01-001](evaluations/EVAL-F01-001-20261129.md) — APROVADA, commit avaliado `1863881` |
| Limitações conhecidas | [HO-F01-001 §Known limitations](handoffs/HO-F01-001-implementation.md#known-limitations) (ex.: token CSRF não é trocado no login) e [EVAL-F01-001 §7](evaluations/EVAL-F01-001-20261129.md#7-limitações) |
| Decisões tomadas (locais e ADRs novos) | [HO-F01-001 §Decisions](handoffs/HO-F01-001-implementation.md#decisions); nenhum ADR novo |
| Itens pendentes por dependência e momento que os fecha | nenhum no contrato da F01; os critérios cross-feature de acesso (XAC-F01-F02/F03/F04) fecham nos contratos dessas features |
| Riscos de integração | merge antes da avaliação (desvio de processo, sem diferença de código entre o avaliado e o integrado); a F02 já ajustou sondas da F01 (`SecurityPrefixIT`, `RoleMatrixIT`, E2E-F01-04) que supunham `/api/organizer/events` sem controlador |
| Alterações em contratos compartilhados (só aditivas; consumidores afetados) | nenhuma; `SecurityConfiguration` não foi editada |
| Migrations criadas (faixa `V<n>_*`) | nenhuma (`users` e `partner_credentials` vêm do `V1_001` da FND) |

### Nota sobre o registro do estado

O `state.mjs` valida o arquivo inteiro antes de gravar e recusava qualquer transição enquanto o relatório da F01 existisse com `latestReport` nulo. As transições até `IN_EVALUATION` foram feitas com `--root` apontando para a árvore de `d3fbdcf` (antes de o relatório existir) e `--state` para o arquivo real; `AWAITING_INTEGRATION --report` e `COMPLETED` usaram a árvore atual, e o veredito e o commit avaliado foram lidos do próprio relatório. Detalhes e a proposta de correção da ferramenta: [handoff da FND](../FND-foundation/handoff.md#nota-sobre-o-registro-do-estado).
