# F05 — Check-in de participantes · Plano

## 1–4. Identificação

| Campo | Valor |
|---|---|
| Feature / Wave | F05 / W4 **paralela** com F04 |
| Versão / Status | 0.1.0 / Rascunho |
| Objetivo | Entregar CAP-F05-001, 002 com AC-F05-001..013, XAC-F01-F05-001, XAC-F02-F05-001, XAC-F03-F05-001..005 aprovados; XAC-F04-F05-001 no IC-W4 |
| Spec / Contrato | [spec.md](spec.md) / [contract.md](contract.md) |
| Branch / Worktree | `feature/F05-check-in` / worktree próprio |

## 5–7. Dependências, pré-requisitos e estado

F01, F02, F03 `Concluída`; partida na tag `wave-3-done` (mesmo commit de F04). **Não exige F04.** Ingressos de canal `partner` para testes antes do IC-W4: fixture (o XAC real é no IC-W4).

## 8. Componentes afetados

`backend/.../checkin/`; `frontend/src/features/checkin/`; **uma linha** no agregador de rotas do frontend (registro da seção na página de gestão); a própria entrada em `project-state.json`. Nenhum arquivo de `tickets`, `events` ou `partnerapi`.

## 9. Estratégia

Precedência como função pura com teste de tabela → serviço transacional → concorrência → HTTP → página. Commits pequenos e frequentes (AC-ENG-018).

## 10. Sequência de tarefas

| ID | Nome | Dep. | Descrição | Entradas | Componentes | Restrições | Resultado | Validação | Critérios |
|---|---|---|---|---|---|---|---|---|---|
| TASK-F05-001 | Validar dependências e partida | — | Branch a partir de `wave-3-done`; handoffs | handoff F03 | — | Mesmo commit de F04 | Partida registrada | `git log -1` | AC-ENG-017 |
| TASK-F05-002 | Precedência pura | 001 | `CheckInRules.decide(ticket?, eventId, eventStatus)` + constantes | spec §8 | `checkin.domain` | Mensagens literais | UT verdes | TS-F05-001 | AC-F05-002..008 |
| TASK-F05-003 | Serviço transacional | 002 | `lockOwnedForShare` → regras → `markCheckedIn` → releitura | architecture §17 | `checkin.application` | Só `markCheckedIn` escreve | IT verdes | TS-F05-002 | AC-F05-001, 012 |
| TASK-F05-004 | Concorrência | 003 | CONC-05 com N=20 | concurrency §8 | testes | PostgreSQL real | Verde | TS-F05-003 | AC-F05-009 |
| TASK-F05-005 | HTTP | 003 | Rota da [spec §20](spec.md#20-contratos-http) | spec §20 | `checkin.web` | 404 antes da precedência | Testes HTTP | TS-F05-004 | AC-F05-010, 011 |
| TASK-F05-006 | Seção de check-in | 005 | Seção na página de gestão; alternativa "Evento cancelado"; `registerManagementSection` | spec §14 | `features/checkin`, agregador | Uma linha fora da pasta | E2E | TS-F05-005 | AC-F05-013 |
| TASK-F05-007 | Validações com F01–F03 reais | 005 | Pendente (0003), recusado (0002), confirmado duas vezes, outro evento, concorrência com ingresso real, isolamento | PRD §26.5 | testes | Sem fixture | Verdes | TS-F05-002..004 | XAC-F01-F05-001, XAC-F02-F05-001, XAC-F03-F05-* |
| TASK-F05-008 | Gates e avaliação individual | 001–007 | Gates no worktree; avaliação (CT-F05-012 BLOCKED até IC-W4) | contrato | — | — | Aprovada parcialmente | EVAL-F05 | todos exceto IC-W4 |
| TASK-F05-009 | Integração e IC-W4 | 008 | PR; rebase se F04 entrou antes; gates na `main`; IC-W4; handoff; estado | PRD §24.4 | — | Sem squash | F05 `Concluída` | EVAL-F05 (IC-W4) | XAC-F04-F05-001 |

## 11. Estratégia de testes

Implementador: TS-F05-001..005. Gates: G1–G5, G7. Avaliador: CT-F05-001..012. Homologação: CT-F05-001 e CT-F05-008 reexecutados na `main`.

## 12. Checkpoints

| Checkpoint | Resultado | Validação |
|---|---|---|
| CP-F05-01 | Precedência | UT de tabela |
| CP-F05-02 | Registro atômico | IT |
| CP-F05-03 | Concorrência | CONC-05 |
| CP-F05-04 | HTTP e página | HTTP + E2E |
| CP-F05-05 | Candidato | gates verdes |
| CP-F05-06 | IC-W4 | CT-F05-012 PASS na `main` |

## 13. Comandos

[PLANEJADO] `npm run gates`, `npm run up`, `npm run db:sql`. [EXISTENTE] `curl`, `xargs`.

## 14. Restrições

[spec §28](spec.md#28-restrições-de-implementação); coordenação com F04 em [contract-traceability.md §6](../../product/contract-traceability.md#6-wave-paralela-f04--f05).

## 15. Integração

Igual a F04: avaliação individual → PR → rebase do segundo PR → IC-W4 → novo relatório → `Concluída`.

## 16. Preparação para avaliação

README: onde fica o check-in (página de gestão); lista das cinco mensagens.

## 17–18. Entregáveis e DoD

[spec §30](spec.md#30-entregáveis-esperados); DoD do PRD §31 + IC-W4 executado.

## 19. Handoff

Destacar: constantes de mensagens, rota, como F06 e F07 podem verificar check-ins (`checked_in`), local da alternativa "Evento cancelado".

---

## Notas de implementação (Passo 19, 2026-11-30)

> Seção **acrescentada** na consolidação documental. O texto acima é a estratégia planejada original e não foi alterado; esta seção registra o que foi efetivamente executado, com base no handoff, no relatório e no código da `main` @ `9158041`. Ela não substitui o contrato nem a avaliação.

| Item | Valor |
|---|---|
| Situação | implementada, avaliada e integrada (`COMPLETED` no [project-state.json](../../../project-state.json)) |
| Commit candidato | `12a191f` (reavaliado na `main` @ `b00037f`) |
| Relatório mais recente | [EVAL-F05-002-20261130.md](evaluations/EVAL-F05-002-20261130.md) (anterior: EVAL-F05-001) |
| Integração | PR [#21](https://github.com/igorblopes/desafio-catraca/pull/21), merge `3a3efe6` |
| Handoff de implementação | [HO-F05-001-implementation.md](handoffs/HO-F05-001-implementation.md) |
| Arquitetura implementada | [as-built.md](../../architecture/as-built.md) |

Mudanças de estratégia em relação ao plano (fonte: handoff e commits do PR). As tarefas não foram marcadas uma a uma: a evidência de execução é o conjunto de commits do PR, o handoff e o relatório de avaliação.

- A seção da página de gestão foi registrada em `frontend/src/App.tsx`, não no agregador `featureRoutes.ts` previsto, porque o teste da F02 compara a lista exata de seções do agregador.
- Paralelismo: o primeiro commit da F05 é posterior ao último da F04 (BLK-006).


## Alteração W7 ([CHG-012](../../changes/CHG-012-parallel-wave-w7.md), 2026-12-08)

> Seção **acrescentada**; o plano original acima não foi alterado.

| Tarefa | Entrega | Verificação |
|---|---|---|
| TASK-F05-W7-1 Reabrir | `state.mjs transition F05 IN_PROGRESS --branch feature/F05-checkin-feedback --reason "CHG-012"` | `validate-state.mjs --summary` = 0 |
| TASK-F05-W7-2 Teste primeiro | casos CT-F05-013 em `checkin.test.tsx`, falhando | `npm test` no frontend |
| TASK-F05-W7-3 Tela | `CheckInSection`: código verificado normalizado e foco de volta ao campo | Vitest verde; E2E de check-in sem regressão |
| TASK-F05-W7-4 Handoff | HO-F05-002, pedido de avaliação, estado | `./scripts/gates.sh` = 0 |

Branch/worktree: `feature/F05-checkin-feedback` / `../catraca-w7-f05` (`CATRACA_ENV=w7f05`), criada junto com a da F04 a partir de `wave-7-start`.
