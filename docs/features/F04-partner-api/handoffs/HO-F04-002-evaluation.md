# HO-F04-002 — Handoff de avaliação de F04

| Campo | Valor |
|---|---|
| Tipo | `evaluation` (avaliador → integrador) |
| Papel | avaliador independente (sessão nova, `session_01F7PWCQqeu5gU7fxYG2e4dU`, Claude Code, `claude-opus-5-5`) |
| Feature / Wave | F04 / W4 (avaliação individual) |
| Commit avaliado | `33094de4e3e5c518936d951341c53df28df70aab` (código idêntico ao da `main` `1149585`, que só acrescenta pedido, handoff e estado) |
| Contrato | 0.2.0 |
| Relatório | [EVAL-F04-001-20261129.md](../evaluations/EVAL-F04-001-20261129.md) |
| Veredito | **APROVADA_PARCIALMENTE** — CT-F04-001..020 PASS (20), 0 FAIL, CT-F04-021 BLOCKED (aguarda F05, IC-W4) |
| Gates | `./scripts/gates.sh` completo no candidato, execução `20261129t225251z-d3fb7f`, 17/17 PASS, código 0 |
| Branch deste registro | `docs/f04-eval-001` (a partir da `main` `1149585`) |

## Estado

`project-state.json`: F04 `AWAITING_EVALUATION` → `IN_EVALUATION` → `AWAITING_INTEGRATION` pelo `state.mjs`, com `latestReport`, `evaluatedCommit` e `verdict`; pendência `CT-F04-021` (`closesAt: IC-W4`). `validate-state.mjs --summary` = 0.

## Observação

O PR #18 já integrou a F04 à `main` antes desta avaliação. O código integrado é idêntico ao avaliado, então o relatório vale para a `main`, mas o registro da integração no estado (`integration.pullRequest`, `integratedCommit`) e a nota sobre a ordem ficam com o integrador.

## Próxima ação

Integrador: integrar este registro à `main` por PR (`docs/f04-eval-001`), registrar a integração da F04 (PR #18, `1149585`) no estado e seguir para `AWAITING_CROSS_FEATURE`. IC-W4: depois da F05 integrada, nova avaliação na `main` reexecutando o contrato inteiro, incluindo CT-F04-021.
