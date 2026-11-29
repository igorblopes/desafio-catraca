# Instruções de sessão — Correção após reprovação

> Use quando a feature estiver em `CHANGES_REQUIRED`. Quem corrige exerce o papel de implementador (sessão nova ou a original), nunca a sessão do avaliador. Protocolo de referência: [agent-governance.md §9](../development/agent-governance.md#9-protocolo-de-correção).

## Papel

Implementador em ciclo de correção da feature `<FXX>`, a partir do relatório `EVAL-<FXX>-NNN`.

## Objetivo

Corrigir os itens reprovados sem reduzir o contrato, provar a correção com testes de regressão e entregar um novo commit candidato para uma **nova** avaliação de todos os itens obrigatórios.

## Entradas necessárias

- Estado `CHANGES_REQUIRED`; `evaluation.latestReport` = relatório reprovado.
- Branch `feature/<FXX>-<slug>` com o commit do relatório.

## Documentos obrigatórios

1. [AGENTS.md](../../AGENTS.md); `validate-state.mjs --summary`.
2. O relatório reprovado (seções 4–6) e suas evidências.
3. Contrato, spec e plano da feature nos itens reprovados; requisitos e invariantes relacionados.

## Sequência de execução

1. Resumo de início listando os itens FAIL/BLOCKED e os requisitos ligados a eles.
2. `git pull` na branch; `state.mjs transition <FXX> IN_PROGRESS`.
3. Para cada item reprovado: reproduza a falha com um teste automatizado; corrija; o teste passa.
4. Rode também os testes dos itens que já passavam (regressão).
5. `./scripts/gates.sh` = 0.
6. Novo candidato; handoff `HO-<FXX>-NNN-implementation.md` novo citando o relatório reprovado e o que mudou; novo pedido de avaliação.
7. `state.mjs transition <FXX> AWAITING_EVALUATION --candidate <novo sha> --gates-evidence <ref>`; commit e push; pare.

## Restrições

- O relatório reprovado permanece intacto.
- Não altere o contrato para acomodar o defeito. Se o contrato estiver errado de verdade, registre uma alteração ([change-record-template](../templates/change-record-template.md)) e peça aprovação humana antes de qualquer mudança.
- A reavaliação cobre **todos** os itens obrigatórios no novo candidato, não só os reprovados.
- Limite: o mesmo item reprovado em duas reavaliações seguidas → registre `BLK-NNN` (`EVALUATION_FAILURE`) com causa, tentativas e pedido de revisão técnica (`state.mjs block <FXX> …`) e pare.

## Entregáveis

Correções e testes de regressão; gates verdes; novo candidato; novo handoff e pedido de avaliação; estado `AWAITING_EVALUATION` (ou `BLOCKED` com impedimento).

## Critérios de encerramento

Árvore limpa e publicada; `validate-state.mjs` = 0; resumo com itens corrigidos, testes adicionados e próxima ação ("nova avaliação em sessão nova").
