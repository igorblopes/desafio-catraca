# F02 — Gestão de eventos e vitrine · Plano

## 1–4. Identificação

| Campo | Valor |
|---|---|
| Feature / Wave | F02 / W2 (sequencial) |
| Versão / Status | 0.1.0 / Rascunho |
| Objetivo | Entregar CAP-F02-001..005 com AC-F02-001..016 e XAC-F01-F02-001..003 aprovados, deixando prontas as interfaces que F03–F07 consomem, sem implementar nada delas |
| Spec / Contrato | [spec.md](spec.md) / [contract.md](contract.md) |
| Branch | `feature/F02-events` |

## 5–7. Dependências, pré-requisitos e estado

F01 `Concluída` (CAP-F01-001, 002, 005); FND (CAP-FND-002, 003). Partida: `main` com F01 integrada. DoR do [PRD §30](../../PRD.md#30-definition-of-ready).

## 8. Componentes afetados

`events/{application,domain,persistence,web}`; `frontend/src/features/{storefront,organizer-events}`; uma linha no agregador de rotas.

## 9. Estratégia

Domínio (`EventRules` com `Clock`) → persistência com `lockOwnedForUpdate` → serviços → HTTP → vitrine e telas → registro de seções. Testes de cada camada junto da camada.

## 10. Sequência de tarefas

| ID | Nome | Dep. | Descrição | Entradas | Componentes | Restrições | Resultado | Validação | Critérios |
|---|---|---|---|---|---|---|---|---|---|
| TASK-F02-001 | Validar dependências | — | Handoffs de FND e F01 | handoffs | — | — | Partida registrada | Inspeção | — |
| TASK-F02-002 | Regras de domínio | 001 | `EventRules`: validações e transições `draft→published`; `canChangeCapacity(nova, ocupadas)` | spec §14 | `events.domain` | `Clock` injetado | UT verdes | TS-F02-001 | AC-F02-003..006 |
| TASK-F02-003 | Persistência | 002 | INSERT, UPDATE condicional, `findOwned`, `listOwned`, `listPublished` | data-model | `events.persistence` | Dono no `WHERE` | IT verdes | TS-F02-002, 005 | AC-F02-002, 013 |
| TASK-F02-004 | Serviços de gestão | 003 | Criar, editar (com ocupação sob lock), publicar | T-08, T-09, T-14 | `events.application` | Lock antes da contagem | IT verdes | TS-F02-004 | AC-F02-010..012 |
| TASK-F02-005 | `EventQueries` | 003 | Lista e detalhe públicos com `availableSeats` | C-03 + DIV-03 | `events.api` | Inclui esgotados | IT verdes | TS-F02-003 | AC-F02-001, 007, 008, 016 |
| TASK-F02-006 | HTTP | 004, 005 | Rotas da [spec §20](spec.md#20-contratos-http); erros | spec §20 | `events.web` | 404 para alheio | Testes HTTP | TS-F02-005 | AC-F02-014, 015, XAC-F01-F02-* |
| TASK-F02-007 | Vitrine | 006 | `/` e `/events/:id`; "Ingressos esgotados" | architecture §21 | `features/storefront` | Botão de compra é placeholder desabilitado até F03 | E2E | TS-F02-003 | AC-F02-001, 008 |
| TASK-F02-008 | Telas do organizador e página de gestão | 006 | Lista, criar, editar, gestão por URL; `registerManagementSection`; edição na própria página de gestão | spec §19 | `features/organizer-events` | Sem código de F05–F07 | E2E | TS-F02-006, 007 | AC-F02-009 |
| TASK-F02-009 | Testes de isolamento completos | 006 | Matriz A × B × participante × visitante em todas as rotas | security §4.3 | testes | — | IT verdes | TS-F02-005 | XAC-F01-F02-001..003 |
| TASK-F02-010 | Gates, candidato, avaliação, PR, handoff | 001–009 | G1–G3, G5, G7; avaliação; PR; gates na `main`; estado | contrato | — | — | F02 `Concluída` | EVAL-F02 | todos |

## 11. Estratégia de testes

Implementador: TS-F02-001..007 (ocupação por fixture). Gates: G1–G3, G5, G7. Avaliador: CT-F02-001..014. Integração real de lotação com compras: contrato de F03 (CT-F03-021, 022).

## 12. Checkpoints

| Checkpoint | Resultado | Validação |
|---|---|---|
| CP-F02-01 | Regras de domínio | UT |
| CP-F02-02 | Persistência com posse | IT |
| CP-F02-03 | Serviços com lock | IT de lotação |
| CP-F02-04 | Interfaces HTTP | testes HTTP + isolamento |
| CP-F02-05 | Telas | E2E |
| CP-F02-06 | Candidato | gates verdes |

## 13. Comandos

[PLANEJADO] `npm run gates`, `npm run up`, `npm run db:sql`. [EXISTENTE] `curl`.

## 14. Restrições

[spec §28](spec.md#28-restrições-de-implementação).

## 15. Integração

Provides revisados; `EventQueries` e o registro de seções documentados no handoff (são consumidos por F03–F07); XAC-F01-F02-* executados na própria avaliação (F01 já integrada); estado atualizado.

## 16. Preparação para avaliação

README: como criar evento pela UI; fixture SQL de ocupação documentada no handoff.

## 17–18. Entregáveis e DoD

[spec §30](spec.md#30-entregáveis-esperados); DoD do PRD §31 + registro de seções demonstrado por teste.

## 19. Handoff

Destacar: `EventQueries`, códigos de erro 409, `registerManagementSection`, como os consumidores obtêm `EventSnapshot` (só pela FND).

---

## Notas de implementação (Passo 19, 2026-11-30)

> Seção **acrescentada** na consolidação documental. O texto acima é a estratégia planejada original e não foi alterado; esta seção registra o que foi efetivamente executado, com base no handoff, no relatório e no código da `main` @ `9158041`. Ela não substitui o contrato nem a avaliação.

| Item | Valor |
|---|---|
| Situação | implementada, avaliada e integrada (`COMPLETED` no [project-state.json](../../../project-state.json)) |
| Commit candidato | `0ba8a30` |
| Relatório mais recente | [EVAL-F02-001-20261129.md](evaluations/EVAL-F02-001-20261129.md) |
| Integração | PR [#9](https://github.com/igorblopes/desafio-catraca/pull/9), merge `c6d1fd7` |
| Handoff de implementação | [HO-F02-002-implementation.md](handoffs/HO-F02-002-implementation.md) |
| Arquitetura implementada | [as-built.md](../../architecture/as-built.md) |

Mudanças de estratégia em relação ao plano (fonte: handoff e commits do PR). As tarefas não foram marcadas uma a uma: a evidência de execução é o conjunto de commits do PR, o handoff e o relatório de avaliação.

- O placeholder desabilitado de compra na vitrine, previsto no plano, não foi criado (o pedido do Passo 10 proibia botões de operação indisponível); a F03 acrescentou a compra.
