# F04 — API de parceiros · Plano

## 1–4. Identificação

| Campo | Valor |
|---|---|
| Feature / Wave | F04 / W4 **paralela** com F05 |
| Versão / Status | 0.1.0 / Rascunho |
| Objetivo | Entregar CAP-F04-001 com AC-F04-001..016, XAC-F01-F04-001, XAC-F02-F04-001, XAC-F03-F04-001..005, XAC-M-001, 005, 006 aprovados; XAC-F04-F05-002 no IC-W4 |
| Spec / Contrato | [spec.md](spec.md) / [contract.md](contract.md) |
| Branch / Worktree | `feature/F04-partner-api` / worktree próprio (projeto Compose `catraca-<pasta>`) |

## 5–7. Dependências, pré-requisitos e estado

F01, F02, F03 `Concluída`. **Partida comum:** commit marcado com a tag `wave-3-done` (o mesmo de F05). Interfaces congeladas listadas no handoff de F03. **Não** depende de F05.

## 8. Componentes afetados

Só `backend/.../partnerapi/` e testes de contrato; `scripts/eval/official-concurrency.sh` e a entrada `eval:concurrency` no `package.json` (uma linha); seção "API de parceiros" do README; a própria linha no `docs/project-state.md`. Nenhum arquivo do frontend.

## 9. Estratégia

Testes de contrato escritos **primeiro** a partir do §20 da spec (literal), depois controllers finos. Commits pequenos e frequentes (a evidência de paralelismo depende das datas: AC-ENG-018).

## 10. Sequência de tarefas

| ID | Nome | Dep. | Descrição | Entradas | Componentes | Restrições | Resultado | Validação | Critérios |
|---|---|---|---|---|---|---|---|---|---|
| TASK-F04-001 | Validar dependências e partida | — | `git checkout -b feature/F04-partner-api wave-3-done`; ler handoffs; registrar hash de partida | handoff F03 | — | Mesmo commit de F05 | Branch criada | `git log -1` | AC-ENG-017 |
| TASK-F04-002 | Testes de contrato literais | 001 | Codificar o §20 como testes (status, campos, tipos, códigos, corpo de erro) | spec §20 | testes | Nenhum campo inventado | Testes vermelhos | G3 | AC-F04-001..015 |
| TASK-F04-003 | Listagem | 002 | DTO e controller sobre `listPublished` | C-03 | `partnerapi.web` | Sem filtro próprio | Testes da listagem verdes | TS-F04-001 | AC-F04-001, 002 |
| TASK-F04-004 | Compra | 002 | Validação de corpo; `PurchaseService` com `channel=PARTNER`, `partnerId`, `buyerEmail`; mapper | C-06 | `partnerapi.web` | Sem regra de vagas | Testes verdes | TS-F04-001, 002 | AC-F04-003, 008..013 |
| TASK-F04-005 | Consulta | 002 | `findById` sem filtro de canal | C-09 | `partnerapi.web` | — | Verde | TS-F04-001 | AC-F04-004, 005, 015 |
| TASK-F04-006 | Fronteira | 003–005 | Regra ArchUnit específica (já na FND) verde | AC-FND-005 | testes | — | G2 verde | TS-F04-003 | AC-F04-016 |
| TASK-F04-007 | Script oficial de concorrência | 004 | `official-concurrency.sh` implementando [PROC-CONC-OFFICIAL](../shared-test-procedures.md#6-proc-conc-official--teste-oficial-de-concorrência-r07) (duas rodadas, eventos novos, saída salva) | P04 7.32 | `scripts/eval` | Comando oficial literal | Script roda | TS-F04-005 | XAC-M-005 |
| TASK-F04-008 | Validações cross-feature | 004–007 | Dois canais, vitrine × API, compra de parceiro fora de "Meus ingressos" | PRD §26.4 | testes | F01–F03 reais | Verdes | TS-F04-004, 006 | XAC-F02-F04-001, XAC-F03-F04-*, XAC-M-001, 006 |
| TASK-F04-009 | Gates, avaliação, integração, IC-W4 | 001–008 | Gates no worktree; avaliação individual (XAC-F04-F05-002 BLOCKED); PR; rebase se F05 entrou antes; gates na `main`; IC-W4; handoff | contrato | — | Sem squash | F04 `Concluída` após IC-W4 | EVAL-F04 | todos |

## 11. Estratégia de testes

Implementador: TS-F04-001..006. Gates: G1–G5, G7 no worktree. Avaliador: CT-F04-001..021 (CT-F04-021 só no IC-W4). Homologação: CT-F04-019 reexecutado na `main` (CT-HML-011).

## 12. Checkpoints

| Checkpoint | Resultado | Validação |
|---|---|---|
| CP-F04-01 | Testes de contrato escritos | compilam, falham pelo motivo certo |
| CP-F04-02 | Três rotas verdes | TS-F04-001, 002 |
| CP-F04-03 | Fronteira | ArchUnit |
| CP-F04-04 | Concorrência oficial | duas rodadas 5/25 |
| CP-F04-05 | Candidato | gates verdes |
| CP-F04-06 | IC-W4 | CT-F04-021 PASS na `main` com F05 |

## 13. Comandos

[PLANEJADO] `npm run gates`, `npm run up`, `npm run eval:concurrency` (criado aqui). [EXISTENTE] `curl`, `xargs`, `seq`, `sort`, `uniq`.

## 14. Restrições

[spec §28](spec.md#28-restrições-de-implementação). Conflitos e coordenação com F05: [contract-traceability.md §6](../../product/contract-traceability.md#6-wave-paralela-f04--f05).

## 15. Integração

1. Avaliação individual no worktree. 2. Primeiro PR aprovado entra; o segundo faz rebase/merge da `main` **sem** mudar contratos compartilhados e reexecuta gates (reavaliação se o código mudou). 3. IC-W4 na `main` com as duas. 4. Merge sem squash. 5. Links dos PRs no README.

## 16. Preparação para avaliação

README com a chave, exemplos `curl` das três rotas e instrução de `npm run eval:concurrency`.

## 17–18. Entregáveis e DoD

[spec §30](spec.md#30-entregáveis-esperados); DoD do PRD §31 + IC-W4 executado + AC-ENG-018 verificável no histórico.

## 19. Handoff

Destacar: decisões sobre OPEN-P-04/10 adotadas, script de concorrência, nenhuma mudança em contratos compartilhados (ou a mudança aditiva feita).

---

## Notas de implementação (Passo 19, 2026-11-30)

> Seção **acrescentada** na consolidação documental. O texto acima é a estratégia planejada original e não foi alterado; esta seção registra o que foi efetivamente executado, com base no handoff, no relatório e no código da `main` @ `9158041`. Ela não substitui o contrato nem a avaliação.

| Item | Valor |
|---|---|
| Situação | implementada, avaliada e integrada (`COMPLETED` no [project-state.json](../../../project-state.json)) |
| Commit candidato | `33094de` (reavaliado na `main` @ `b00037f`) |
| Relatório mais recente | [EVAL-F04-002-20261130.md](evaluations/EVAL-F04-002-20261130.md) (anterior: EVAL-F04-001, APROVADA_PARCIALMENTE) |
| Integração | PR [#18](https://github.com/igorblopes/desafio-catraca/pull/18), merge `1149585` |
| Handoff de implementação | [HO-F04-001-implementation.md](handoffs/HO-F04-001-implementation.md) |
| Arquitetura implementada | [as-built.md](../../architecture/as-built.md) |

Mudanças de estratégia em relação ao plano (fonte: handoff e commits do PR). As tarefas não foram marcadas uma a uma: a evidência de execução é o conjunto de commits do PR, o handoff e o relatório de avaliação.

- O script `scripts/eval/official-concurrency.sh` (`npm run eval:concurrency`) foi entregue nesta feature (`582f9d5`).
- Wave paralela W4: a lista de commits do PR #18 terminou antes do primeiro commit da F05; o paralelismo **não** foi comprovado (BLK-006).


## Alteração W7 ([CHG-012](../../changes/CHG-012-parallel-wave-w7.md), 2026-12-08)

> Seção **acrescentada**; o plano original acima não foi alterado.

| Tarefa | Entrega | Verificação |
|---|---|---|
| TASK-F04-W7-1 Reabrir | `state.mjs transition F04 IN_PROGRESS --branch feature/F04-eval-env --reason "CHG-012"` | `validate-state.mjs --summary` = 0 |
| TASK-F04-W7-2 Teste primeiro | `tests/concurrency/official-concurrency-env.test.mjs` (CT-F04-022) falhando | `node --test tests/concurrency/` |
| TASK-F04-W7-3 `--env` | leitura somente leitura de banco e log do projeto `catraca-<id>` em `scripts/eval/official-concurrency.sh` | teste verde; execução real com outro ambiente |
| TASK-F04-W7-4 Gate | GATE-12 executa `node --test tests/concurrency/` | `./scripts/gates.sh` = 0 |
| TASK-F04-W7-5 Handoff | HO-F04-002, pedido de avaliação, estado | — |

Branch/worktree: `feature/F04-eval-env` / `../catraca-w7-f04` (`CATRACA_ENV=w7f04`), criada junto com a da F05 a partir de `wave-7-start`.
