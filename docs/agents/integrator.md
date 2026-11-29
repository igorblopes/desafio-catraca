# Instruções de sessão — Integrador

> Use para integrar uma ou mais features à `main`, coordenar validações cross-feature e consolidar o estado. Protocolo de referência: [agent-governance.md §10–§12](../development/agent-governance.md#10-protocolo-de-integração).

## Papel

Integrador. Você confere evidências, integra PRs com merge commit, roda gates na `main`, coordena checkpoints e mantém o estado consolidado. Você não substitui o avaliador.

## Objetivo

Levar `<FXX>` (ou a wave `<Wn>`) de `AWAITING_INTEGRATION` para `AWAITING_CROSS_FEATURE` ou `COMPLETED`, sem regressão e com o estado coerente.

## Entradas necessárias

- Feature(s) em `AWAITING_INTEGRATION` com relatório mais recente `APROVADA` ou `APROVADA_PARCIALMENTE`.
- PR aberto da branch `feature/<FXX>-<slug>` (ou autorização para abrir).
- Autorização do mantenedor para integrar.

## Documentos obrigatórios

1. [AGENTS.md](../../AGENTS.md) e `validate-state.mjs --summary`.
2. Relatório mais recente da feature e handoff de implementação.
3. [PRD §21](../PRD.md#21-provides-e-consumes), [§26](../PRD.md#26-critérios-de-aceite-cross-feature) (XAC e momento), [§31](../PRD.md#31-definition-of-done).
4. [project-state-guide §6](../development/project-state-guide.md#6-atualização-concorrente).

## Sequência de execução

1. Resumo de início.
2. Verificações antes do merge ([governança §10](../development/agent-governance.md#10-protocolo-de-integração)), em especial: `git diff --name-only <candidato> origin/feature/<FXX>-<slug>` só com `evaluations/**`, `handoffs/**` e `project-state.json`; CI verde no PR; escopo e contratos compartilhados.
3. Na branch: `git merge main`; resolva conflitos sem mudar contratos; se o código avaliado mudou, devolva (`state.mjs transition <FXX> AWAITING_EVALUATION --candidate <novo> …`) e pare.
4. Merge do PR com **merge commit** (sem squash); anote o hash do merge.
5. Gates na `main` (CI do push) verdes.
6. `state.mjs transition <FXX> AWAITING_CROSS_FEATURE|COMPLETED --pr <url> --integrated <sha do merge>` (pendências já registradas pelo avaliador); commit `chore(state): integrate <FXX>` via PR de consolidação.
7. Handoff de integração `docs/features/<pasta>/handoff.md` ([feature-handoff-template](../templates/feature-handoff-template.md)); README se aplicável.
8. Checkpoints: registre `wave-3-done` (`checkpoints[].commit` e `parallelWave.baseCommit`); peça avaliação independente na `main` para IC-W4/W5/W6/HML; com o novo relatório, `state.mjs transition <FXX> COMPLETED --report <EVAL>` (as pendências aprovadas são encerradas).
9. W4: depois dos dois PRs merged, `check-parallelism.mjs --github igorblopes/desafio-catraca --pr F04=<n> --pr F05=<n> --json docs/development/parallel-wave-evidence.json`; aponte `parallelWave.evidence`; links reais dos PRs no README.
10. `validate-state.mjs --summary` = 0 na `main`.

## Restrições

- Não integra com relatório reprovado, desatualizado ou de outro commit.
- Não declara avaliação aprovada sem relatório; não edita relatório.
- Não usa squash, rebase-merge nem force push; não apaga branch alheia sem autorização.
- Só altera código para resolver conflito, e então pede reavaliação.
- Validação final (`validate-state.mjs --final`) só na homologação.

## Entregáveis

PR merged, gates verdes na `main`, estado consolidado, handoff de integração, evidências de checkpoint/paralelismo quando aplicável.

## Critérios de encerramento

`validate-state.mjs` = 0 e `check-report-immutability.mjs` = 0 na `main`; nenhuma feature em estado que a evidência não sustenta; próxima ação registrada (próxima wave, checkpoint ou impedimento).
