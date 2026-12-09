# HO-HML-004 — Handoff da homologação EVAL-HML-004 (`main` 886db84)

> Handoff do avaliador de homologação para o mantenedor e o coordenador. Não substitui o relatório: a fonte é [EVAL-HML-004](../evaluations/EVAL-HML-004-20261209.md) e as evidências em [`evidence/EVAL-HML-004/`](../evaluations/evidence/EVAL-HML-004/). Este handoff não altera estado, contrato nem relatório anterior.

## Identification

| Campo | Valor |
|---|---|
| Tipo | `evaluation` (avaliador → mantenedor / coordenador) |
| Atividade | homologação integral (contrato HML 0.2.0, CT-HML-001..014, e os 18 passos do brief) |
| Papel do agente | avaliador independente de homologação (subagente de contexto vazio) |
| Repositório / branch | https://github.com/igorblopes/desafio-catraca · `main` |
| Commit homologado | `886db842d6337cd3c847cd349586ce35831789a8` (merge do PR #50) |
| Data (UTC) | 2026-12-09, 15:06–15:26 |
| Ferramenta e modelo | Claude Code (subagente, nuvem Linux, thread de projeto do claude.ai) / `claude-opus-5-5`; identificador de sessão não exposto ao subagente |

## Result in one table

| Bloco | Resultado |
|---|---|
| Passos 1–18 do brief | PASS (gates 17/17; passo 15 com 5×202/25×409 em E4 e E5, mais 2 rodadas do `eval:concurrency`) |
| CT-HML-004, 005, 006, 007, 009, 010, 011, 012, 013, 014 | PASS (005–007 avaliados sobre a W7; ver D-1 do relatório) |
| CT-HML-001 | FAIL — matriz de rastreabilidade sem AC-F04-017 e AC-F05-014 (CHG-012) |
| CT-HML-003 | FAIL — `evidence/EVAL-F04-002/gates/gates-console.log` citado e inexistente (NC-P232-01, CHG-011 proposto) |
| CT-HML-008 | FAIL — `validate-state.mjs --final` = 1 (IC-W4 e HML `FAILED`, BLK-003 aberto) |
| CT-HML-002 | BLOCKED — handoffs sem a sessão do implementador |
| **Veredito** | **REPROVADA** |

## Next actions (decisão do mantenedor; nada disso foi feito aqui)

1. Decidir o CHG-011 (evidência inexistente no EVAL-F04-002).
2. CHG para atualizar a matriz de rastreabilidade (AC-F04-017, AC-F05-014) e o contrato HML (CT-HML-005..007 com a W7 / `wave-7-start`).
3. Resolver ou decidir o BLK-003 e definir como os checkpoints `IC-W4` e `HML` são fechados (CHG-012 §4 × `validate-state --final`).
4. Registrar a sessão do implementador nos handoffs (ou decidir outra prova para o CT-HML-002).
5. Nova homologação `EVAL-HML-005` do contrato inteiro depois disso.

## Environment notes

Adaptação de ambiente desta nuvem (fora do repositório): imagens base recriadas localmente com o CA do proxy, mirror Maven local e navegador Playwright em container `run-server`. Detalhes no relatório §2. O commit do relatório ficou só na branch local `docs/hml-004-evaluation` do clone (sessão sem credencial de push).
