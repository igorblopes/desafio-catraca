# HO-F05-002 — Handoff de avaliação de F05

## Identification

| Campo | Valor |
|---|---|
| Tipo | `evaluation` (avaliador → integrador/mantenedor) |
| Atividade | Avaliação independente da F05 (Passo 14.2) |
| Papel do agente | avaliador |
| Feature / Wave | F05 / W4 |
| Branch | avaliada: `feature/F05-check-in`; relatório: `docs/f05-eval-001` (a partir da `main` @ `3a3efe6`) |
| Commit (hash completo) | avaliado: `12a191fb51745980125764a13dcfd48718b9b4f1` |
| Data (UTC) | 2026-11-30 |
| Ferramenta e modelo da sessão | Claude Code, `claude-opus-5-5`, sessão `cse_01F7PWCTDJxfHZNNVevZCcUV` |

## Objective

Executar o contrato da F05 (0.2.0) no commit candidato, em contexto e ambiente isolados, e produzir um relatório novo.

## Completed work

- Relatório [EVAL-F05-001-20261130.md](../evaluations/EVAL-F05-001-20261130.md): **APROVADA**, CT-F05-001..012 em PASS (12/12), sem FAIL, BLOCKED ou NOT_RUN.
- Evidências em [evaluations/evidence/EVAL-F05-001/](../evaluations/evidence/EVAL-F05-001/).
- Estado: F05 `AWAITING_EVALUATION` → `IN_EVALUATION` → `AWAITING_INTEGRATION` pelo `state.mjs`, com `latestReport`, `evaluatedCommit = candidateCommit` e veredito lidos do relatório.

## Relevant artifacts

Contrato, spec e plano da F05 no commit avaliado; [features/README §4–§6](../../README.md#4-regras-comuns-de-avaliação); [shared-test-procedures.md](../../shared-test-procedures.md); pedido [REQ-F05-20261130-12a191f.md](../evaluations/requests/REQ-F05-20261130-12a191f.md).

## Delivered capabilities

Nenhuma (o avaliador não altera código).

## Dependencies

FND, F01, F02, F03 `COMPLETED`; F04 `AWAITING_INTEGRATION` com PR #18 já integrado e contido no candidato.

## Commands executed and results

| Comando | Resultado | Código |
|---|---|---|
| `./scripts/up.sh` (`CATRACA_ENV=eval-f05`, porta 8095) | READY | 0 |
| `./scripts/gates.sh` no commit avaliado | PASS — BASELINE ATUAL, 17/17 (execução `20261130t102716z-395d2e`) | 0 |
| Itens CT-F05-001..012 (HTTP, SQL, Playwright do avaliador) | 12 PASS | — |
| `./scripts/down.sh` + `./scripts/up.sh` (reinício) | dados e `checked_in` preservados | 0 |
| `node scripts/governance/validate-state.mjs --summary` | consistente | 0 |

## Evidence references

Ver §8 do relatório.

## Decisions

- CT-F05-012 executado agora: o candidato já contém a F04 integrada e seu código é idêntico ao da `main` (`git diff b98a07b 3a3efe6` vazio). Não substitui o checkpoint IC-W4.

## Known limitations

Relatório §7: evento cancelado só por fixture (cancelamento real é da F06); concorrência é evidência empírica; corrida confirmação × check-in só pelo teste do G4.

## Blockers

Nenhum novo. Fatos de processo para o mantenedor (relatório §10): a F05 foi integrada à `main` (PR #21, merge `3a3efe6`) **antes** desta avaliação, contra o [integrator.md](../../../agents/integrator.md); a branch da F05 parte de `452ce15` (depois da F04), não de `wave-3-done`.

## Remaining work

- Integração formal da F05 pelo integrador (o código já está na `main`; falta regularizar o estado: PR e commit integrado) e checkpoint IC-W4 (Passo 15), que reexecuta o contrato inteiro da F05 e inclui XAC-F04-F05-002.
- F06 (W5): XAC-F05-F06-001..003, XAC-M-007. F07 (W6): XAC-F05-F07-001, XAC-M-004.

## Next action

Integrador da W4: levar este relatório à `main` pelo PR de `docs/f05-eval-001` e conduzir o Passo 15 (IC-W4). A F05 **não** deve ser marcada `COMPLETED` por esta avaliação individual.
