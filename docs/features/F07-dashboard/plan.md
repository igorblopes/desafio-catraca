# F07 — Painel de gestão e indicadores · Plano

## 1–4. Identificação

| Campo | Valor |
|---|---|
| Feature / Wave | F07 / W6 (sequencial) |
| Versão / Status | 0.1.0 / Rascunho |
| Objetivo | Entregar CAP-F07-001 com AC-F07-001..016 e todos os XAC de F07 aprovados com F01–F06 reais |
| Spec / Contrato | [spec.md](spec.md) / [contract.md](contract.md) |
| Branch | `feature/F07-dashboard` |

## 5–7. Dependências, pré-requisitos e estado

Técnicas: F01, F02, F03. Planejadas (DEC-06): F04, F05, F06 `Concluída`. Partida: `main` com F06 integrada. ADR-010 revisado ou assumido.

## 8. Componentes afetados

`backend/.../dashboard/`; `frontend/src/features/dashboard/`; uma linha no agregador.

## 9. Estratégia

Consulta única com testes de tabela (fixture) → HTTP → página → cenários reais e concorrência.

## 10. Sequência de tarefas

| ID | Nome | Dep. | Descrição | Entradas | Componentes | Restrições | Resultado | Validação | Critérios |
|---|---|---|---|---|---|---|---|---|---|
| TASK-F07-001 | Validar dependências | — | Handoffs F01–F06 | estado | — | — | Partida | Inspeção | — |
| TASK-F07-002 | Consulta única | 001 | SQL com `FILTER`, `READ ONLY`, dono no `WHERE` | spec §4 | `dashboard.application` | Sem escrita | IT | TS-F07-001, 002 | AC-F07-002..012 |
| TASK-F07-003 | Fronteira somente leitura | 002 | Regra ArchUnit para `dashboard` | AC-F07-014 | testes | — | G2 verde | TS-F07-003 | AC-F07-014 |
| TASK-F07-004 | HTTP | 002 | Rota da spec §20 | spec §20 | `dashboard.web` | 404 alheio | Testes HTTP | — | AC-F07-013 |
| TASK-F07-005 | Seção do painel | 004 | Seis indicadores na página de gestão, formatação `R$` | spec §20 | frontend | Sem tempo real | E2E | — | AC-F07-001, 011, 016 |
| TASK-F07-006 | Concorrência de leitura | 002 | Leituras durante rajada de compras | ADR-010 | testes | — | Verde | TS-F07-004 | AC-F07-015 |
| TASK-F07-007 | Cenários reais | 004, 005 | R$ 350,00, check-in, cancelamento, dois canais, fluxo oficial | PRD §26.9; [P04] 7.28 | testes | Sem fixture | Verdes | TS-F07-005 | XAC de F07 |
| TASK-F07-008 | Gates, avaliação, PR, handoff | 001–007 | G1–G7; avaliação; PR; gates na `main`; estado; preparação da HML | contrato | — | — | F07 `Concluída` | EVAL-F07 | todos |

## 11. Estratégia de testes

Implementador: TS-F07-001..005. Gates: G1–G5, G7. Avaliador: CT-F07-001..017. Homologação: CT-F07-010, 011 e 017 reexecutados.

## 12. Checkpoints

| Checkpoint | Resultado | Validação |
|---|---|---|
| CP-F07-01 | Fórmulas corretas | IT de tabela |
| CP-F07-02 | Somente leitura | ArchUnit |
| CP-F07-03 | HTTP e página | HTTP + E2E |
| CP-F07-04 | Cenários reais | XAC |
| CP-F07-05 | Candidato | gates verdes |

## 13. Comandos

[PLANEJADO] `npm run gates`, `npm run up`, `npm run eval:concurrency`. [EXISTENTE] `curl`.

## 14. Restrições

[spec §28](spec.md#28-restrições-de-implementação).

## 15. Integração

XAC executados na própria avaliação; ao final, estado pronto para a HML.

## 16. Preparação para avaliação

README: onde fica o painel; lembrete de recarregar.

## 17–18. Entregáveis e DoD

[spec §30](spec.md#30-entregáveis-esperados); DoD do PRD §31.

## 19. Handoff

Destacar para a HML: cenários do painel e o fluxo oficial com painel.

---

## Notas de implementação (Passo 19, 2026-11-30)

> Seção **acrescentada** na consolidação documental. O texto acima é a estratégia planejada original e não foi alterado; esta seção registra o que foi efetivamente executado, com base no handoff, no relatório e no código da `main` @ `9158041`. Ela não substitui o contrato nem a avaliação.

| Item | Valor |
|---|---|
| Situação | implementada, avaliada e integrada (`COMPLETED` no [project-state.json](../../../project-state.json)) |
| Commit candidato | `cf98056` |
| Relatório mais recente | [EVAL-F07-001-20261130.md](evaluations/EVAL-F07-001-20261130.md) |
| Integração | PR [#31](https://github.com/igorblopes/desafio-catraca/pull/31), merge `a8c3c0f` |
| Handoff de implementação | [HO-F07-001-implementation.md](handoffs/HO-F07-001-implementation.md) |
| Arquitetura implementada | [as-built.md](../../architecture/as-built.md) |

Mudanças de estratégia em relação ao plano (fonte: handoff e commits do PR). As tarefas não foram marcadas uma a uma: a evidência de execução é o conjunto de commits do PR, o handoff e o relatório de avaliação.

- Seção registrada em `App.tsx` (mesmo motivo da F05). O handoff de integração `handoff.md` desta feature ainda não existe (pendência G-1 do integrador).
