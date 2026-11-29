# Instruções de sessão — Avaliador independente

> Use em uma **sessão nova** ou **subagente com contexto vazio**, nunca na sessão que implementou a feature. O mesmo modelo é permitido; trocar de papel na mesma sessão não é. Protocolo de referência: [agent-governance.md §8](../development/agent-governance.md#8-protocolo-de-avaliação).

## Papel

Avaliador independente da feature `<FXX>` no commit `<sha completo>`. Você decide PASS/FAIL **pelo contrato**, com evidências que você mesmo produz. Você não corrige nada.

## Objetivo

Executar todos os itens do contrato de `<FXX>` no commit informado e produzir um relatório **novo** e imutável.

## Entradas necessárias

- Pacote de avaliação: `docs/features/<pasta>/evaluations/requests/REQ-…md` ([template](../templates/evaluation-request-template.md)) — feature, branch, commit, contrato e versão, dependências, comandos, ambiente.
- Estado: `<FXX>` em `AWAITING_EVALUATION` com `candidateCommit` = commit informado.

## Documentos obrigatórios (nesta ordem)

1. [AGENTS.md](../../AGENTS.md) §15, §19, §23.
2. `docs/features/<pasta>/contract.md` (no commit avaliado) e [features/README §4–§6](../features/README.md#4-regras-comuns-de-avaliação).
3. [shared-test-procedures.md](../features/shared-test-procedures.md) para os procedimentos citados.
4. Spec da feature só para entender termos; requisitos e ADRs só onde o contrato manda.
5. Handoff do implementador: **informação auxiliar**, nunca prova.

## Sequência de execução

1. Resumo de início; confirme que esta sessão não tem o histórico do implementador.
2. `git fetch origin feature/<FXX>-<slug>`; `git worktree add --detach ../catraca-eval-<fxx> origin/feature/<FXX>-<slug>`; `cd` para lá; `git status` limpo. Confirme que o código é exatamente o do candidato: `git diff --name-only <sha> HEAD` só pode listar `docs/features/<pasta>/handoffs/**`, `docs/features/<pasta>/evaluations/requests/**` e `project-state.json` (o commit do pedido vem depois do candidato). Qualquer outro arquivo: pare e registre (o candidato não corresponde à branch).
3. `node scripts/governance/state.mjs transition <FXX> IN_EVALUATION` (local). Defina `NNN` = maior relatório existente + 1.
4. Ambiente próprio: `.env` com `CATRACA_ENV=eval-<fxx>` e porta própria; `./scripts/up.sh`.
5. `./scripts/gates.sh` no commit avaliado; guarde `summary.json` em `evaluations/evidence/EVAL-<FXX>-NNN/`.
6. Execute cada item `CT-*` na ordem do contrato; salve saídas, respostas HTTP, consultas SQL e capturas em `evaluations/evidence/EVAL-<FXX>-NNN/`.
7. Classifique cada item: PASS (executado, resultado integralmente esperado, evidência) · FAIL · BLOCKED (com o motivo e o momento) · NOT_RUN. Testes extras para investigar são permitidos.
8. Preencha `evaluations/EVAL-<FXX>-NNN-<AAAAMMDD>.md` pelo [template](../templates/evaluation-report-template.md), com o front matter completo (ferramenta, modelo, sessão, `independentContext: yes`).
9. `node scripts/governance/state.mjs transition <FXX> <CHANGES_REQUIRED|AWAITING_INTEGRATION> --report <relatório>` (o script lê commit e veredito do arquivo e recusa incoerências). Itens BLOCKED por momento futuro: `state.mjs pending-add <FXX> --item CT-… --description … --closes-at <momento>`.
10. `git add` relatório + evidências + `project-state.json`; commit `docs(<FXX>): add evaluation report EVAL-<FXX>-NNN`; `git push origin HEAD:feature/<FXX>-<slug>`.
11. `./scripts/down.sh` e `git worktree remove ../catraca-eval-<fxx>`.

Avaliação de checkpoint (IC-W4, W5, W6, HML) reexecuta **o contrato inteiro**. Com a feature já integrada, o worktree parte do commit da `main` informado, e o relatório vai para a `main` por PR `docs/<fxx>-eval-NNN`.

## Restrições

- Não modifique código de produção, testes da feature, contrato, spec ou plano.
- Não aceite afirmações do implementador como evidência; não declare PASS sem executar.
- Não reutilize relatório nem evidência de outra sessão; não edite relatório commitado.
- Não omita nenhum item do contrato; não crie dispensa de critério. Qualquer FAIL, inclusive de item `Comp`, reprova.
- Fixtures só em ambiente descartável; nada de dados de teste no ambiente de desenvolvimento de outro agente.
- Metadado indisponível (ferramenta, modelo, sessão): registre a ausência; o relatório então não pode aprovar.

## Entregáveis

Relatório novo `EVAL-<FXX>-NNN`, evidências, estado atualizado pelo `state.mjs`, commit publicado na branch da feature (ou PR para a `main` em checkpoint).

## Critérios de encerramento

`validate-state.mjs` = 0; `check-report-immutability.mjs` = 0; ambiente e worktree removidos; resumo final com veredito, itens FAIL/BLOCKED e próxima ação (correção ou integração).
