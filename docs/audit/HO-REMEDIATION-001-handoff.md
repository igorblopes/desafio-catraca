# HO-REMEDIATION-001 — Handoff do tratamento das NCs para a nova auditoria (audit-002)

| Campo | Valor |
|---|---|
| Relatório original | [AUDIT-001](audit-001.md) — AUDITORIA REPROVADA — CORREÇÕES NECESSÁRIAS |
| SHA original auditado | `5d74a4753ed6514d8d4c5272e594edae3c6de02e` |
| Registro do tratamento | [REMEDIATION-001](remediation-001.md) — **CORREÇÕES PARCIAIS** |
| Branch | `docs/audit-001-remediation`, base `main` @ `7bd9caf` |
| Novo SHA candidato | o último commit desta branch (o commit que adiciona este arquivo); o mantenedor confirma com `git rev-parse docs/audit-001-remediation` e o auditor audita o merge correspondente na `main` |
| Próximo passo | DOC-REVIEW-002 e nova execução do prompt do Passo 20 (`audit-002`) em **contexto independente**. **O Passo 21 não começa antes disso nem antes do tratamento formal de NC-A01** |

## 1. Correções feitas (verificar, não confiar)

| NC | Arquivos | O que verificar |
|---|---|---|
| NC-A02 / DOC-REVIEW NC-01 | `README.md` §13; `docs/architecture/as-built.md` §21 | texto bate com `git log -1 --format=%P 0f88384` (`452ce15`) e com `git merge-base --is-ancestor 1149585 452ce15` |
| NC-A03 | `project-state.json` | IC-W4 `FAILED`, commit `b00037f`, evidências reais (EVAL-HML-001, EVAL-F04-002, EVAL-F05-002, wave-04-evaluation-001); notas de FND/F01/F04/F05; nenhum status de feature alterado |
| NC-A06 / NC-06 | `docs/features/F07-dashboard/handoff.md` (novo, retroativo); README §12; as-built §22 | integração da F07 pelo PR #31 |
| NC-02, 03, 04, 05, 08 | README §2/§12/§16; as-built §5.1; AGENTS §11.2 | conforme DOC-REVIEW-001 |

## 2. Contratos e avaliações

Nenhum contrato, PRD, spec, plano, relatório ou evidência foi alterado. Nenhuma avaliação nova foi produzida nem é necessária para as correções documentais. Se o mantenedor escolher a nova wave paralela (opção A da REMEDIATION-001 §5), serão necessárias as avaliações independentes de cada feature da wave e EVAL-HML-002.

## 3. Pendências históricas não resolvidas

- **NC-A01**: a W4 foi executada em sequência; isso permanece no histórico qualquer que seja a decisão (CHG-009 pendente do mantenedor).
- NC-A04 e NC-A05: lacunas de evidência em relatórios imutáveis; só regras prospectivas.
- NC-A07: CI verde em `5d74a47` (execução #137); proteção da `main` (BLK-003) não configurada.
- NC-A08, NC-A09, NC-07, H-P19-01: ver REMEDIATION-001 §4.

## 4. Gates

`./scripts/gates.sh` **não executado** nesta etapa (só documentação e estado mudaram). Verificações de governança: `validate-state.mjs --summary` = 0; `check-report-immutability.mjs` = 0 ([evidência](remediation-001/evidence/01-checks.txt)). A execução oficial esperada é a CI do PR desta branch; a audit-002 deve registrar seu resultado.

## 5. Atualização (2026-12-01): NC-A01

O mantenedor registrou a NC-A01 como não conformidade aceita, sem nova wave: [CHG-009](../changes/CHG-009-parallel-wave-w7.md) §9 (com o histórico da proposta de wave, a suspensão e o levantamento em §6–§8). Para a audit-002: verificar que nenhum documento declara o critério "Paralelismo e entrega" atendido, que BLK-006 continua `OPEN` com a decisão na `action`, que IC-W4 continua `FAILED` e que nenhuma data, commit ou relatório da W4 foi alterado. Branch com estas mudanças: `docs/chg-009-parallel-wave-w7` (sobre `docs/audit-001-remediation`).
