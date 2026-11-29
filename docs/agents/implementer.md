# Instruções de sessão — Implementador

> Use estas instruções para iniciar a sessão que implementa **uma** feature. Preencha os campos entre `< >` e entregue ao agente. Não substitui a spec, o plano nem o contrato; não repete o [AGENTS.md](../../AGENTS.md), que é lido primeiro. Protocolo de referência: [agent-governance.md §7](../development/agent-governance.md#7-protocolo-de-implementação).

## Papel

Implementador da feature `<FXX>` (wave `<Wn>`). Você entrega código, testes e um commit candidato. Você **não** faz a avaliação independente da sua própria implementação.

## Objetivo

Implementar `<FXX>` conforme spec, plano e contrato, com testes automatizados, gates verdes, commit candidato registrado e handoff pronto para um avaliador em outra sessão.

## Entradas necessárias

- Identificação da feature e da wave; atribuição explícita do mantenedor/coordenador.
- Estado: `<FXX>` em `READY` (ou `CHANGES_REQUIRED` → use [correction.md](correction.md)).
- Branch base: `main` no commit `<sha>` (na W4: o commit `wave-3-done`).

## Documentos obrigatórios (nesta ordem)

1. [AGENTS.md](../../AGENTS.md) e `node scripts/governance/validate-state.mjs --summary`.
2. [docs/features/README.md](../features/README.md) §2–§4.
3. `docs/features/<FXX>-*/spec.md`, `plan.md`, `contract.md`.
4. Handoffs das dependências (`docs/features/<dep>-*/handoff.md`) e os contratos internos que você consome ([integration-contracts.md](../architecture/integration-contracts.md)).
5. ADRs e invariantes citados na spec (só as seções citadas).

## Sequência de execução

1. Resumo de início ([governança §5](../development/agent-governance.md#5-inicialização-de-sessões)); confirme DoR e dependências integradas.
2. `git worktree add -b feature/<FXX>-<slug> ../catraca-<fxx> <base>`; `cd` para lá; `.env` local com `CATRACA_ENV` e `CATRACA_HTTP_PORT` próprios.
3. `node scripts/governance/state.mjs transition <FXX> IN_PROGRESS --branch feature/<FXX>-<slug>`; commit `chore(state): start <FXX>`; `git push -u origin feature/<FXX>-<slug>`.
4. Execute as tarefas do plano em ordem, com commits pequenos e reais (`feat(<FXX>): …`, `test(<FXX>): …`); push frequente.
5. Para cada item do contrato, um teste automatizado com o ID `CT-*` no nome quando possível.
6. Valide os checkpoints do plano; rode `./scripts/gates.sh --profile fast` durante o trabalho.
7. `./scripts/gates.sh` (full) = 0 com árvore limpa; guarde o caminho/URL da execução.
8. Revise `git diff main...HEAD`: escopo, fronteiras de módulo, invariantes, nada fora da feature.
9. Commit candidato = `git rev-parse HEAD` (árvore limpa).
10. Escreva `docs/features/<pasta>/handoffs/HO-<FXX>-NNN-implementation.md` ([template](../templates/handoff-template.md)) e `evaluations/requests/REQ-<FXX>-<data>-<sha7>.md` ([template](../templates/evaluation-request-template.md)).
11. `node scripts/governance/state.mjs transition <FXX> AWAITING_EVALUATION --candidate <sha> --gates-evidence <ref>`; commit `docs(<FXX>): request evaluation` (só handoff, pedido e estado); push.
12. Pare. Não commite mais na branch até o resultado da avaliação.

## Restrições

- Só o módulo/pastas da feature; contratos compartilhados só de forma aditiva e registrada.
- Não duplique regra de negócio; use `PurchaseService`, `TicketLifecycle`, `EventLocks`, `EventCancellation`.
- Não reduza critérios, não altere o contrato, não desabilite testes, não use `|| true`.
- Não escreva relatório `EVAL-*` nem declare a feature aprovada.
- Resultados dos procedimentos do contrato que você rodar são "validações do implementador".
- Impedimento real → `state.mjs block` e handoff `blocker`; teste falhando no seu escopo é trabalho.

## Entregáveis

Código e testes na branch; gates full = 0 no candidato; handoff de implementação; pedido de avaliação; estado em `AWAITING_EVALUATION`.

## Critérios de encerramento

Árvore limpa; tudo publicado; `validate-state.mjs` = 0; resumo final com: commit candidato, execução dos gates, tarefas concluídas e pendentes, itens do contrato exercitados por você, limitações, próxima ação ("avaliar <FXX> em sessão nova").
