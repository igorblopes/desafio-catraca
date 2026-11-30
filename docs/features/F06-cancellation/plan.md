# F06 — Cancelamento de eventos e estornos · Plano

## 1–4. Identificação

| Campo | Valor |
|---|---|
| Feature / Wave | F06 / W5 (sequencial) |
| Versão / Status | 0.1.0 / Rascunho |
| Objetivo | Entregar CAP-F06-001, 002 com AC-F06-001..011 e todos os XAC de F06 aprovados com F03, F04 e F05 reais |
| Spec / Contrato | [spec.md](spec.md) / [contract.md](contract.md) |
| Branch | `feature/F06-cancellation` |

## 5–7. Dependências, pré-requisitos e estado

Técnicas: F01, F02, F03. Planejadas (DEC-06): F04 e F05 `Concluída` e IC-W4 executado, porque os XAC de F06 exigem as duas reais. Partida: `main` após IC-W4. ADR-007 revisado ou assumido; OPEN-P-06/12 decididas ou assumidas.

## 8. Componentes afetados

`backend/.../cancellation/`; `frontend/src/features/cancellation/` (ação e diálogo); uma linha no agregador.

## 9. Estratégia

Serviço transacional com teste de integração por fixture → HTTP → UI → bateria cross-feature com ingressos reais e tempo oficial.

## 10. Sequência de tarefas

| ID | Nome | Dep. | Descrição | Entradas | Componentes | Restrições | Resultado | Validação | Critérios |
|---|---|---|---|---|---|---|---|---|---|
| TASK-F06-001 | Validar dependências | — | Handoffs F01–F05; IC-W4 registrado | estado | — | — | Partida | Inspeção | — |
| TASK-F06-002 | Serviço | 001 | `lockOwnedForUpdate` → `markCancelled` → `cancelAllForEvent` | ADR-007 | `cancellation.application` | Uma transação | IT | TS-F06-001 | AC-F06-001, 003..005, 009, 010 |
| TASK-F06-003 | Prazo | 002 | Teste com 100 ingressos medindo duração | INV-T01 | testes | — | < 10 s | TS-F06-003 | AC-F06-006 |
| TASK-F06-004 | HTTP | 002 | Rota da spec §20 | spec §20 | `cancellation.web` | 404 para alheio | Testes HTTP | TS-F06-006 | AC-F06-008 |
| TASK-F06-005 | UI | 004 | Seção de cancelamento + confirmação; estado cancelado na página | spec §14 | frontend | Registro de seções | E2E | TS-F06-007 | XAC-F02-F06-004 |
| TASK-F06-006 | Bateria com F02/F03 reais | 004 | Irreversibilidade, vitrine, compras, tardias (tempo oficial) | PRD §26.7 | testes | Sem fixture | Verde | TS-F06-002, 004 | XAC-F02-F06-*, XAC-F03-F06-* |
| TASK-F06-007 | Bateria com F04/F05 reais | 004 | API após cancelamento; check-in em cancelado; alternativa na tela | PRD §26.7–26.8 | testes | — | Verde | TS-F06-007 | XAC-F04-F06-001, XAC-F05-F06-*, XAC-M-002 |
| TASK-F06-008 | Concorrência | 006, 007 | CONC-06, 09, 10 | shared-test-procedures §6.1 | testes | N=20 | Verde | TS-F06-005 | XAC-F03-F06-005, XAC-M-007 |
| TASK-F06-009 | Gates, avaliação, PR, handoff | 001–008 | G1–G7; avaliação; PR; gates na `main`; estado | contrato | — | — | F06 `Concluída` | EVAL-F06 | todos |

## 11. Estratégia de testes

Implementador: TS-F06-001..007 (perfil `test` para rapidez). Gates: G1–G5, G7. Avaliador: CT-F06-001..019, com o cenário oficial no **modo padrão**. Homologação: CT-F06-011 reexecutado.

## 12. Checkpoints

| Checkpoint | Resultado | Validação |
|---|---|---|
| CP-F06-01 | Transação única | IT |
| CP-F06-02 | HTTP e UI | HTTP + E2E |
| CP-F06-03 | Integração com F02–F05 reais | bateria cross-feature |
| CP-F06-04 | Concorrência | CONC-06, 09, 10 |
| CP-F06-05 | Candidato | gates verdes |

## 13. Comandos

[PLANEJADO] `npm run gates`, `npm run up`, `npm run db:sql`, `npm run logs`. [EXISTENTE] `curl`.

## 14. Restrições

[spec §28](spec.md#28-restrições-de-implementação).

## 15. Integração

Todos os XAC de F06 executados na própria avaliação (todas as participantes já integradas); estado e handoff.

## 16. Preparação para avaliação

README: como cancelar; aviso de que o cenário oficial leva cerca de 1 minuto no modo padrão.

## 17–18. Entregáveis e DoD

[spec §30](spec.md#30-entregáveis-esperados); DoD do PRD §31.

## 19. Handoff

Destacar para F07: contagens de estornos, `checked_in` preservado em `refunded`, vagas 0.

---

## Notas de implementação (Passo 19, 2026-11-30)

> Seção **acrescentada** na consolidação documental. O texto acima é a estratégia planejada original e não foi alterado; esta seção registra o que foi efetivamente executado, com base no handoff, no relatório e no código da `main` @ `9158041`. Ela não substitui o contrato nem a avaliação.

| Item | Valor |
|---|---|
| Situação | implementada, avaliada e integrada (`COMPLETED` no [project-state.json](../../../project-state.json)) |
| Commit candidato | `f4735f8` |
| Relatório mais recente | [EVAL-F06-001-20261130.md](evaluations/EVAL-F06-001-20261130.md) |
| Integração | PR [#28](https://github.com/igorblopes/desafio-catraca/pull/28), merge `4e13171` |
| Handoff de implementação | [HO-F06-001-implementation.md](handoffs/HO-F06-001-implementation.md) |
| Arquitetura implementada | [as-built.md](../../architecture/as-built.md) |

Mudanças de estratégia em relação ao plano (fonte: handoff e commits do PR). As tarefas não foram marcadas uma a uma: a evidência de execução é o conjunto de commits do PR, o handoff e o relatório de avaliação.

- Seção registrada em `App.tsx` (mesmo motivo da F05); prop aditiva `onEventChanged` em `ManagementSectionProps`. Implementada sozinha na W5 (sem paralelismo).
