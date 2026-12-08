# HO-F05-004 — Handoff de implementação: correção da corrida de foco do CT-F05-013

> Este handoff **não** é avaliação: tudo abaixo são validações do implementador. A avaliação independente executa o [contrato](../contract.md) 0.3.0 inteiro (CT-F05-001..013) em contexto novo, no commit candidato. O [EVAL-F05-003](../evaluations/EVAL-F05-003-20261208.md) continua no histórico sem alteração.

## Identification

| Campo | Valor |
|---|---|
| Tipo | `implementation` (correção; implementador → avaliador) |
| Atividade | Correção pós-integração da W7 ([CHG-012](../../../changes/CHG-012-parallel-wave-w7.md)): CT-F05-013 instável na CI |
| Papel do agente | implementador |
| Feature | F05 (reaberta: `COMPLETED → IN_PROGRESS`, motivo registrado no estado) |
| Branch | `fix/F05-checkin-focus-race` (worktree `../catraca-fix-f05`), criada da `main` `84ff50f` (merge do PR #48) |
| Commit candidato | `ad2c92724478e0d53e466aae04b7b1f0bcf950ed`; depois dele só este handoff, evidências, o pedido de avaliação e estado |
| Data (UTC) | 2026-12-08 |
| Ferramenta | Claude Code (desktop), mesma sessão que implementou a W7 |

## Problem

A CI do PR #48 (run [48185486778](https://github.com/igorblopes/desafio-catraca/actions/runs/48185486778), commit `11390bc`, que não altera código) reprovou o GATE-09 em 1 de 105 testes: `[CT-F05-013] ENTRY_ALLOWED: mensagem literal intacta, código verificado à parte e foco no campo` — `expect(element).toHaveFocus()` recebeu o `<body>` ([log do GATE-09 do artefato](evidence/HO-F05-004/ci-run-48185486778-gate-09.txt)). A mesma árvore de frontend tinha passado na CI da `main` `9eccdff` (run 196): o teste era instável.

**Causa:** `CheckInSection` devolvia o foco num `useEffect` disparado por `focusTick`. O React aplica a mensagem no commit e roda efeitos passivos depois, num agendamento próprio; entre os dois há um intervalo em que a mensagem já está na tela e o foco ainda está na página. Num runner lento a asserção caía nesse intervalo. Para o usuário o efeito é o mesmo intervalo (curto) sem foco; para o critério AC-F05-014 o foco deve voltar junto com a resposta.

(A falha anterior do mesmo commit, run 48185305947, foi no GATE-03/GATE-11 por infraestrutura da CI: no run 48185486778 o GATE-03 passou em 43 s; dependências baixadas do zero num container limpo compilam.)

## Completed work

| Commit | Conteúdo |
|---|---|
| `4499c25` | `test(F05)`: teste de regressão determinístico `[CT-F05-013] o foco já está no campo quando a mensagem aparece (mesmo commit)`: um `MutationObserver` registra `document.activeElement` no instante em que `checkin-message` entra no DOM. Falhou 3/3 antes da correção. F05 reaberta no estado |
| `ad2c927` | `fix(F05)`: `useLayoutEffect` no lugar de `useEffect` para devolver o foco: o foco é aplicado no mesmo commit que mostra a mensagem. Nenhum teste existente foi alterado ou afrouxado |

## Validations (do implementador)

| Verificação | Resultado |
|---|---|
| Teste de regressão antes da correção (`4499c25`) | FAIL 3/3 (`Tests 1 failed \| 21 passed`) |
| Vitest completo depois (`ad2c927`) | 106/106, 3 execuções |
| Carga: 20 execuções de `src/features/checkin` (4 simultâneas × 5 rodadas) | 20/20 `22 passed` |
| `./scripts/gates.sh` completo em `ad2c927` | **PASS** GATE-01..17, execução `20261208t233639z-6ad926` ([console](evidence/HO-F05-004/gates-ad2c927-console.txt)) |

## Contract impact

Nenhum item novo; CT-F05-013 passa a ser verificado também pelo teste de regressão. Contratos compartilhados, backend, rotas, mensagens e `data-testid` inalterados.

## Next step

Avaliação independente (contexto novo) de todos os itens do contrato 0.3.0 em `ad2c927`: [REQ-F05-20261208-ad2c927](../evaluations/requests/REQ-F05-20261208-ad2c927.md). Depois, PR com merge commit.
