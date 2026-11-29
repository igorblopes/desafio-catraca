# CHG-004 — Anotação "(Comp)" na tabela de resultados dos relatórios

| Campo | Valor |
|---|---|
| Data (UTC) / autor (papel) | 2026-11-29 · agente integrador (conciliação do estado da F02), a conferir pelo mantenedor no PR |
| Motivação | O [EVAL-F02-001](../features/F02-events/evaluations/EVAL-F02-001-20261129.md) escreve o item complementar como `CT-F02-014 (Comp)` na célula "Item" da tabela "Resultado por item". O `parseReport` (`scripts/governance/lib/governance.mjs`) só reconhecia a célula com o ID puro, então o `state.mjs` recusava o registro (`itens do contrato omitidos: CT-F02-014`). O relatório é imutável (GATE-15) e o item foi executado e aprovado, como o próprio relatório comprova |
| Artefatos afetados e versões | `scripts/governance/lib/governance.mjs` (`parseReport`); `tests/governance/helpers.mjs` (opção `labels`); `tests/governance/validate-state.test.mjs` (3 cenários) |
| Requisitos relacionados | AC-ENG-020/021 (estado e relatórios) |
| Features afetadas | nenhuma em código; destrava o registro da F02 |
| Compatibilidade | aditiva: a célula aceita o ID puro (como antes) **ou** o ID seguido exatamente de `(Comp)`. Qualquer outra anotação continua não reconhecida (item tratado como omitido). O resultado do item continua obrigatório: `(Comp)` em FAIL reprova `APROVADA` |
| Alterações nos critérios e itens de contrato | nenhuma; nenhum critério é reduzido |
| Reavaliação necessária | nenhuma |
| Aprovação necessária | mantenedor (revisão do PR `chore/reconcile-state-f02`) |
| Aprovação registrada | pendente: revisão do PR |

## Testes

`node --test tests/governance/*.test.mjs` → 56/56, incluindo os novos cenários: anotação `(Comp)` reconhecida; `(Comp)` em FAIL continua reprovando; outra anotação (`(opcional)`) continua contando como item omitido.

## Adendo — evidências de avaliação fora do ShellCheck (GATE-02)

O EVAL-F02-001 commitou `docs/features/F02-events/evaluations/evidence/EVAL-F02-001/lib.sh`, um apoio do avaliador sem shebang. Ao entrar na `main`, o GATE-02 passou a reprovar por SC2148/SC2034 nesse arquivo, que é imutável (GATE-15) e não é código do produto. O `shellcheck_run` do `scripts/gates.sh` passa a excluir `docs/features/*/evaluations/evidence/*`; todos os outros `*.sh` versionados continuam analisados com as mesmas opções (`-x -P SCRIPTDIR -S warning`). O GATE-01 (`bash -n`) continua cobrindo todos os `*.sh`, inclusive as evidências. Nenhum critério é reduzido: scripts de evidência não rodam nos gates nem no produto.
