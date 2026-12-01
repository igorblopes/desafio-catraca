# Manifesto da entrega — Catraca

> **Situação: ENTREGA NÃO APTA (versão candidata reprovada).** Este manifesto consolida as referências da entrega como estão na `main` publicada. Ele **não** declara aprovação: a última homologação independente ([EVAL-HML-003](../features/HML-homologation/evaluations/EVAL-HML-003-20261201.md)) e a regressão final ([final-regression-001](../homologation/final-regression-001.md)) reprovaram a versão candidata por critérios obrigatórios de engenharia, sem falha de produto. Processo e evidências desta consolidação: [consolidation-001.md](consolidation-001.md). O [README](../../README.md) continua sendo a porta de entrada do avaliador.

## 1. Identificação

| Campo | Valor |
|---|---|
| Projeto | Catraca — venda de ingressos para pequenos eventos (vitrine web, API de parceiros, pagamento assíncrono simulado, check-in de uso único, cancelamento com estornos, painel) |
| Repositório | <https://github.com/igorblopes/desafio-catraca> (público, verificado sem autenticação em 2026-12-01) |
| Branch de entrega | `main` |
| SHA de referência (base desta consolidação) | `f2356c20059bc072c4ab7f3531befc9b8b046e1f` — merge do PR #42, 2026-12-01T16:05:26Z ([commit](https://github.com/igorblopes/desafio-catraca/commit/f2356c20059bc072c4ab7f3531befc9b8b046e1f)) |
| Último SHA homologado | `1690765a267037550c89bb1a44980b08cce449ff` (EVAL-HML-003, **REPROVADA**: passos 1–17 PASS, passo 18 FAIL) |
| Diferença `1690765..f2356c2` | só documentação, evidências e `project-state.json` (relatórios EVAL-FND-002, EVAL-HML-003, harness evaluation-002, final-regression-001); nenhum código, configuração, script ou migration |
| SHA final após esta consolidação | não registrado aqui de propósito: é o merge do PR desta consolidação, a conferir no GitHub depois da integração |
| Tag | nenhuma (só depois de aprovação independente da baseline) |

## 2. Features

| Feature | Status no estado | Relatório mais recente | SHA avaliado | PR / merge | Veredito |
|---|---|---|---|---|---|
| FND — Fundação e harness | `COMPLETED` (nesta consolidação) | [EVAL-FND-002](../features/FND-foundation/evaluations/EVAL-FND-002-20261201.md) | `8035afa` | [#39](https://github.com/igorblopes/desafio-catraca/pull/39) / `8022823` | APROVADA |
| F01 — Identidade | `COMPLETED` | [EVAL-F01-001](../features/F01-identity/evaluations/EVAL-F01-001-20261129.md) | `1863881` | [#7](https://github.com/igorblopes/desafio-catraca/pull/7) / `d3fbdcf` | APROVADA |
| F02 — Eventos e vitrine | `COMPLETED` | [EVAL-F02-001](../features/F02-events/evaluations/EVAL-F02-001-20261129.md) | `0ba8a30` | [#9](https://github.com/igorblopes/desafio-catraca/pull/9) / `c6d1fd7` | APROVADA |
| F03 — Compras e pagamentos | `COMPLETED` | [EVAL-F03-001](../features/F03-purchases/evaluations/EVAL-F03-001-20261129.md) | `a366b93` | [#13](https://github.com/igorblopes/desafio-catraca/pull/13) / `a55a473` | APROVADA |
| F04 — API de parceiros | `COMPLETED` | [EVAL-F04-002](../features/F04-partner-api/evaluations/EVAL-F04-002-20261130.md) | `b00037f` | [#18](https://github.com/igorblopes/desafio-catraca/pull/18) / `1149585` | APROVADA (evidência citada ausente: [CHG-011](../changes/CHG-011-f04-missing-gates-console-evidence.md)) |
| F05 — Check-in | `COMPLETED` | [EVAL-F05-002](../features/F05-check-in/evaluations/EVAL-F05-002-20261130.md) | `b00037f` | [#21](https://github.com/igorblopes/desafio-catraca/pull/21) / `3a3efe6` | APROVADA |
| F06 — Cancelamento e estornos | `COMPLETED` | [EVAL-F06-001](../features/F06-cancellation/evaluations/EVAL-F06-001-20261130.md) | `f4735f8` | [#28](https://github.com/igorblopes/desafio-catraca/pull/28) / `4e13171` | APROVADA |
| F07 — Painel | `COMPLETED` | [EVAL-F07-001](../features/F07-dashboard/evaluations/EVAL-F07-001-20261130.md) | `cf98056` | [#31](https://github.com/igorblopes/desafio-catraca/pull/31) / `a8c3c0f` | APROVADA |

Commits avaliados e de integração de cada feature: [project-state.json](../../project-state.json) (`node scripts/governance/validate-state.mjs --summary`).

## 3. Mapa dos artefatos

| Artefato | Caminho |
|---|---|
| Brief | [docs/brief.md](../brief.md) |
| Requisitos | [docs/requirements.md](../requirements.md) |
| PRD (features, Provides/Consumes §21, grafo §22, waves §23–§24, critérios §25–§26, fora de escopo §8) | [docs/PRD.md](../PRD.md) |
| Grafo de dependências | [docs/product/dependency-graph.md](../product/dependency-graph.md) |
| Arquitetura implementada / planejada, ADRs | [as-built.md](../architecture/as-built.md), [architecture.md](../architecture.md), [adrs/](../adrs/README.md) |
| Specs, planos e contratos | [docs/features/README.md](../features/README.md) (`<F>/spec.md`, `plan.md`, `contract.md`) |
| Relatórios independentes | `docs/features/<F>/evaluations/EVAL-*.md` (14 relatórios) |
| Estado | [project-state.json](../../project-state.json) |
| Instruções dos agentes | [AGENTS.md](../../AGENTS.md), [CLAUDE.md](../../CLAUDE.md) (aponta para o AGENTS.md) |
| Harness | `scripts/up.sh`, `down.sh`, `status.sh`, `logs.sh`, `seed.sh`, `reset.sh`, `db-sql.sh`, `gates.sh` |
| Seed | `backend/src/main/java/br/com/catraca/shared/seed/`, `identity/seed/` (roda em toda subida; `scripts/seed.sh`) |
| Gateway simulado | `backend/src/main/java/br/com/catraca/payments/domain/SimulatedGatewayRules.java` ([README §8](../../README.md#8-gateway-simulado)) |
| Testes | `backend/src/test/`, `frontend/src/**/*.test.tsx`, `tests/{infrastructure,concurrency,async,e2e,governance}` |
| Validação integrada (Passo 18) | [XFV-001](../validation/cross-feature/evaluation-001.md) — 65/65 na `main` `a8c3c0f` |
| Consolidação documental (Passo 19) | [documentation-consolidation.md](../validation/documentation-consolidation.md) |
| Auditoria (Passo 20) | [audit-001.md](../audit/audit-001.md) — **REPROVADA** (NC-A01 paralelismo); [remediation-001.md](../audit/remediation-001.md) — correções parciais |
| Harness em clone limpo (Passo 21) | [evaluation-001](../validation/harness/evaluation-001.md) — reprovada; [evaluation-002](../validation/harness/evaluation-002.md) — **aprovado com ressalva de plataforma** (HARNESS-015 BLOCKED: sem máquina Linux/macOS) |
| Homologação (Passo 22) | [EVAL-HML-002](../features/HML-homologation/evaluations/EVAL-HML-002-20261201.md) — REPROVADA |
| Hardening (Passo 23.1) | [hardening-report.md](../homologation/hardening-report.md) — estabilização parcial |
| Regressão final (Passo 23.2) | [final-regression-001.md](../homologation/final-regression-001.md), [EVAL-HML-003](../features/HML-homologation/evaluations/EVAL-HML-003-20261201.md) — **RC REPROVADA** |
| Handoff do Passo 23 | [HO-P232-001-handoff.md](../homologation/HO-P232-001-handoff.md) |

## 4. Wave paralela (W4)

| Feature | PR | Branch → destino | Primeiro commit | Último commit | Merge |
|---|---|---|---|---|---|
| F04 | [#18](https://github.com/igorblopes/desafio-catraca/pull/18) | `feature/F04-partner-api` → `main` | `7a2ff75` 2026-11-29T22:01:23Z | `78d5cd3` 2026-11-29T22:19:25Z | `1149585` (2026-11-29T22:31:52Z) |
| F05 | [#21](https://github.com/igorblopes/desafio-catraca/pull/21) | `feature/F05-check-in` → `main` | `0f88384` 2026-11-29T23:58:23Z | `b98a07b` 2026-11-30T10:16:28Z | `3a3efe6` (2026-11-30T10:25:04Z) |

`first(F04) < last(F05)`: verdadeiro. `first(F05) < last(F04)`: **falso**. Paralelismo **não comprovado** (BLK-006). Fonte: API pública do GitHub, consultada em 2026-12-01.

## 5. Comandos operacionais

| Operação | Comando |
|---|---|
| Subir | `./scripts/up.sh` |
| Derrubar | `./scripts/down.sh` |
| Gates (oficial) | `./scripts/gates.sh` |
| Estado | `node scripts/governance/validate-state.mjs --summary` (e `--final` para a entrega) |
| Paralelismo | `node scripts/governance/check-parallelism.mjs --github igorblopes/desafio-catraca --pr F04=18 --pr F05=21` |
| Imutabilidade | `node scripts/governance/check-report-immutability.mjs` |

Endereços e credenciais de demonstração: [README §4–§5](../../README.md#4-endereços).

## 6. Limitações e não conformidades

| Item | Classe | Situação |
|---|---|---|
| Paralelismo da W4 (BLK-006, NC-A01, CT-HML-006) | **não conformidade obrigatória** | não corrigível retroativamente; aceita pelo mantenedor em [CHG-009](../changes/CHG-009-parallel-wave-w7.md) §9; critério do brief continua não atendido |
| `validate-state.mjs --final` = 1 | consequência | checkpoints IC-W4 e HML `FAILED`; BLK-003 e BLK-006 abertos |
| Proteção da `main` (BLK-003) | governança | não configurada (verificado pela API em 2026-12-01: `protected: false`); só o mantenedor configura |
| NC-P232-01 (CT-HML-003) | não conformidade de evidência | [CHG-011](../changes/CHG-011-f04-missing-gates-console-evidence.md), proposta |
| CT-HML-002 (separação de contexto) | não verificável | handoffs de implementação sem ID de sessão; depende de declaração do mantenedor |
| HARNESS-015 (Linux/macOS) | ressalva de plataforma | scripts executados só no Windows (Git Bash) e no Linux da CI |
| Fora de escopo do brief | aprovado | deploy, pagamento real, e-mail, mobile, cadastro de organizador, mais de um ingresso por compra, mapa de assentos, transferência/cancelamento pelo participante, tempo real ([README §15](../../README.md#15-fora-de-escopo)) |
| Trade-offs do MVP | dívida aceitável | [README §16](../../README.md#16-limitações-conhecidas), [as-built §23](../architecture/as-built.md#23-limitações-e-dívida-técnica) |
