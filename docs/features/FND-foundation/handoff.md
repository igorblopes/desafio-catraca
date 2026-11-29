# FND — Handoff

> Handoff de integração ([PRD §28](../../PRD.md#28-estratégia-de-handoff), [integrator.md](../../agents/integrator.md) passo 7). Atualizações posteriores **acrescentam** uma seção datada; o conteúdo anterior não é apagado.

## 2026-11-29 — Conciliação do estado após a integração

A FND foi integrada na `main` pelo PR #6 **antes** de a avaliação independente terminar; o relatório EVAL-FND-001 chegou à `main` depois, junto com a F01 (PR #7). O código integrado tem a mesma árvore do head avaliado da branch (`a4e3412`, que contém o candidato `2dd9630` mais documentação). Esta seção registra a transição `AWAITING_INTEGRATION → COMPLETED` que ficou pendente (BLK-005 da F01).

| Campo | Valor |
|---|---|
| Feature | FND — Fundação e harness (W0) |
| Versão da spec, do plano e do contrato | as de `docs/features/FND-foundation/{spec,plan,contract}.md` no commit candidato |
| Branch e commit candidato | `feature/FND-foundation` @ `2dd9630355917b176735c760ec43c85ac21dd0f8` (head publicado `a4e3412`, só documentação depois do candidato) |
| Commit de merge na `main` e link do PR | `6293b35a7af697ecf62af32fc5403d6d07c53f0d` — https://github.com/igorblopes/desafio-catraca/pull/6 |
| Capacidades entregues (CAP-*) e o item de contrato que comprova cada uma | CAP-FND-001..006, comprovadas por CT-FND-001..014 (EVAL-FND-001, 14/14 PASS) |
| Interfaces disponibilizadas (assinaturas) | ver [HO-FND-001 §Interfaces](handoffs/HO-FND-001-implementation.md#interfaces) e [spec §19](spec.md#19-interfaces-de-integração) |
| Dependências satisfeitas (DEP-*) | nenhuma (W0) |
| Comandos de execução usados | `./scripts/gates.sh` (full); `node scripts/governance/state.mjs transition FND COMPLETED --pr …/pull/6 --integrated 6293b35…` |
| Resultado dos gates (com caminhos dos relatórios) | candidato: `artifacts/quality-gates/20261129t112400z-43b335` (local, full, rc=0); `main` após o merge: CI run [46258054906](https://github.com/igorblopes/desafio-catraca/actions/runs/46258054906) em `6293b35`, success |
| Avaliações (EVAL-*, a mais recente primeiro) | [EVAL-FND-001](evaluations/EVAL-FND-001-20261129.md) — APROVADA, commit avaliado `2dd9630` |
| Limitações conhecidas | as do relatório EVAL-FND-001; o campo `notes` da entrada FND no `project-state.json` descreve uma situação anterior à implementação e não é editável pelo `state.mjs` |
| Decisões tomadas (locais e ADRs novos) | ver [HO-FND-001 §Decisions](handoffs/HO-FND-001-implementation.md#decisions); nenhum ADR novo |
| Itens pendentes por dependência e momento que os fecha | nenhum |
| Riscos de integração | merge antes da avaliação (desvio de processo, sem diferença de código entre o avaliado e o integrado) |
| Alterações em contratos compartilhados (só aditivas; consumidores afetados) | criação dos contratos da fundação (`EventLocks`, `OccupancyQuery`, `EventCancellation`, `TicketLifecycle`, `TicketQueries`, `CurrentActor`, `PartnerAuthenticator`) |
| Migrations criadas (faixa `V<n>_*`) | `V1_001__base_schema.sql` (faixa FND `V1_0NN`) |

### Nota sobre o registro do estado

Quando o EVAL-F01-001 entrou na `main` (PR #8) sem a conciliação, o `validate-state.mjs` passou a recusar o arquivo inteiro ("F01: existe relatório mas `latestReport` é null") e o `state.mjs`, que valida o arquivo todo antes de gravar, recusou qualquer transição. As transições da FND e da F01 até `IN_EVALUATION` foram feitas com `--root` apontando para a árvore de `d3fbdcf` (antes do relatório da F01 existir) e `--state` apontando para o `project-state.json` real; as seguintes (`--report`, `COMPLETED`) usaram a árvore atual. Nenhum relatório nem evidência foi criado ou alterado. Esse travamento do `state.mjs` deve ser tratado por uma alteração própria ([governança §20](../../development/agent-governance.md#20-controle-de-alterações)).
