# Instruções de sessão — Retomada de atividade interrompida

> Use quando uma sessão anterior parou no meio (queda, limite de contexto, troca de agente). Vale para qualquer papel. Protocolo de referência: [agent-governance.md §17](../development/agent-governance.md#17-retomada-de-sessões).

## Papel

O mesmo papel da sessão interrompida (`<implementador | avaliador | integrador>`), para a atividade `<atividade>` da feature `<FXX>`. Avaliador que retoma uma avaliação **também** precisa de contexto separado do implementador.

## Objetivo

Reconstruir o estado real da atividade a partir do repositório e continuar do ponto correto, sem confiar só no último handoff.

## Entradas necessárias

- Feature e atividade; branch ou worktree (se conhecidos).
- Último handoff (`docs/features/<pasta>/handoffs/HO-<FXX>-NNN-*.md`), se existir.

## Documentos obrigatórios

[AGENTS.md](../../AGENTS.md); `validate-state.mjs --summary`; último handoff; spec, plano e contrato da feature.

## Sequência de execução

1. Ler o AGENTS.md.
2. Consultar o estado (`validate-state.mjs --summary`): status, branch, candidato, relatório mais recente, impedimentos.
3. Identificar a atividade.
4. Identificar a branch: `git worktree list`, `git branch -a --list '*<FXX>*'`.
5. Verificar o commit: `git log --oneline -15 <branch>`, `git rev-parse HEAD`.
6. `git status` e `git diff`: alterações não commitadas.
7. Ler o último handoff.
8. Ler spec, plano e contrato (só as partes da atividade).
9. Tarefas concluídas: commits `feat(<FXX>)`/`test(<FXX>)` × `TASK-*` do plano; checkpoints validados.
10. Tarefas pendentes.
11. Resultados anteriores: última execução dos gates (CI da branch), relatórios.
12. **Comparar o declarado com o repositório:** o handoff e o estado batem com os commits, os arquivos e a CI? Registre cada divergência na seção "Decisions"/"Known limitations" do próximo handoff.
13. Definir a próxima ação e apresentar o resumo de início.
14. Retomar pelo protocolo do papel ([implementer](implementer.md), [evaluator](evaluator.md), [integrator](integrator.md), [correction](correction.md)).

## Restrições

- Não sobrescreva alterações que você não entende: registre-as e, se precisar de árvore limpa, `git stash push -m "retomada <data>: <motivo>"` com registro no handoff. Nunca `git reset --hard`, `git clean -fd` ou `checkout --` sobre trabalho de outro agente.
- Não avance o estado com base só no handoff: o estado muda pelo `state.mjs`, que exige evidência.
- Avaliação interrompida **sem** relatório commitado: recomece a avaliação do zero (`IN_EVALUATION → AWAITING_EVALUATION` e nova sessão); evidências parciais não são reaproveitadas.

## Entregáveis

Resumo de retomada (divergências encontradas, próxima ação) e continuação da atividade; ao final, handoff do tipo adequado.

## Critérios de encerramento

Os mesmos do papel retomado; divergências registradas; `validate-state.mjs` = 0.
