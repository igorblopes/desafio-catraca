# F03 — Compra de ingressos e pagamentos · Plano

## 1–4. Identificação

| Campo | Valor |
|---|---|
| Feature / Wave | F03 / W3 (sequencial) |
| Versão / Status | 0.1.0 / Rascunho |
| Objetivo | Entregar CAP-F03-001..005 com AC-F03-001..020, XAC-F01-F03-001/002 e XAC-F02-F03-001..007 aprovados, e **congelar** as interfaces usadas por W4 |
| Spec / Contrato | [spec.md](spec.md) / [contract.md](contract.md) |
| Branch | `feature/F03-purchases` |

## 5–7. Dependências, pré-requisitos e estado

F01 e F02 `Concluída`; FND. ADR-004, 005, 006 revisados ou assumidos. Partida: `main` com F02 integrada.

## 8. Componentes afetados

`tickets/{application,web}` (compra, meus ingressos), `payments/{domain,application,persistence}`, `frontend/src/features/{storefront (formulário de compra), tickets}`; configuração `application.yml` (faixas do gateway) e perfil `test`.

## 9. Estratégia

Gateway puro (função final → resultado e faixa) → `PurchaseService` com lock e testes de integração → worker → concorrência em nível de serviço → HTTP e telas → validações cross-feature com F01 e F02 reais. A concorrência é testada logo que o núcleo existe (CP-F03-03), não no fim.

## 10. Sequência de tarefas

| ID | Nome | Dep. | Descrição | Entradas | Componentes | Restrições | Resultado | Validação | Critérios |
|---|---|---|---|---|---|---|---|---|---|
| TASK-F03-001 | Validar dependências | — | Handoffs de FND, F01, F02 | handoffs | — | — | Partida | Inspeção | — |
| TASK-F03-002 | Gateway simulado | 001 | `SimulatedGateway` (16 dígitos; tabela de finais; sorteio uniforme; semente em teste) | spec §8 | `payments.domain` | Sem estado | UT | TS-F03-003, 004 (parte) | AC-F03-005, 010 |
| TASK-F03-003 | `PurchaseService` | 002 | Precedência do núcleo; lock; contagem; `createPending`; `schedule` | concurrency §4 | `tickets.application`, `payments` (scheduler) | Uma tx; nada lento dentro | IT | TS-F03-001, 002, 006, 007 | AC-F03-001..004, 012..014 |
| TASK-F03-004 | Concorrência do núcleo | 003 | Teste 30 threads × lotação 5, N=20 | concurrency §9 | testes | PostgreSQL real | CONC verde | TS-F03-009 | AC-F03-018 |
| TASK-F03-005 | Worker | 003 | `PaymentWorker` 500 ms, `SKIP LOCKED`, `lockForShare`, `confirm`/`decline`, notas, retry | async §3.2 | `payments.application` | Uma tx por job | ASYNC verdes | TS-F03-004, 008, 011 | AC-F03-006..010, 017, 020 |
| TASK-F03-006 | Perfis de tempo | 005 | Padrão oficial; `test` reduzido; teste ASYNC-07 no gate completo | async §3.4 | config | Padrão nunca reduzido | ASYNC-07 | TS-F03-005 | AC-F03-011, AC-ENG-007 |
| TASK-F03-007 | HTTP da vitrine | 003 | Rotas da [spec §20](spec.md#20-contratos-http); mapeamento de `PurchaseResult` | integration §4 | `tickets.web` | Ator só da sessão | Testes HTTP | TS-F03-010 | AC-F03-016, 019, XAC-F01-F03-* |
| TASK-F03-008 | Telas | 007 | Formulário de compra no detalhe; "Meus ingressos" com evento, rótulo do status e código | architecture §21 | frontend | Sem tempo real | E2E | TS-F03-001 (E2E) | AC-F03-015 |
| TASK-F03-009 | Validações com F02 real | 007 | Rascunho, esgotado, recusa devolve vaga, preço novo, redução de lotação com compras reais e concorrentes | PRD §26.3 | testes | Sem fixture | IT, CONC-04 | TS-F03-012 | XAC-F02-F03-001..007 |
| TASK-F03-010 | Congelar interfaces | 003–007 | Javadoc "congelado em wave-3-done"; teste de assinatura (compilação de um consumidor fictício nos testes) | spec §19 | `tickets.api` | Só aditivo depois | Interfaces estáveis | Inspeção | CAP-F03-* |
| TASK-F03-011 | Gates e candidato | 001–010 | G1–G5, G7 | — | — | — | Candidato | gates | todos |
| TASK-F03-012 | Avaliação, PR, tag, handoff | 011 | Avaliação; correções; PR; gates na `main`; tag `wave-3-done` no commit de merge; estado; handoff | contrato | — | — | F03 `Concluída` e partida de W4 | EVAL-F03 | todos |

## 11. Estratégia de testes

Implementador: TS-F03-001..012 (perfil `test` exceto TS-F03-005). Gates: G1–G5, G7; G4 com CONC e ASYNC. Avaliador: CT-F03-001..022, com itens `[tempo oficial]` no modo padrão. Homologação: CT-F03-011 reexecutado (CT-HML-014).

## 12. Checkpoints

| Checkpoint | Resultado | Validação |
|---|---|---|
| CP-F03-01 | Gateway determinístico | UT |
| CP-F03-02 | Compra transacional | IT |
| CP-F03-03 | Núcleo resiste a 30 simultâneas | CONC N=20 |
| CP-F03-04 | Pagamento assíncrono | ASYNC-01..05 |
| CP-F03-05 | Interfaces HTTP e telas | HTTP + E2E |
| CP-F03-06 | Integração com F02 real | XAC-F02-F03-* |
| CP-F03-07 | Candidato | gates verdes, inclusive ASYNC-07 |

## 13. Comandos

[PLANEJADO] `npm run gates`, `npm run up`, `npm run db:sql`, `npm run logs`. [EXISTENTE] `curl`, `xargs`.

## 14. Restrições

[spec §28](spec.md#28-restrições-de-implementação).

## 15. Integração

Revisar Provides; publicar no handoff as assinaturas congeladas; XAC de F01 e F02 executados na própria avaliação; tag `wave-3-done` = partida comum de W4; estado.

## 16. Preparação para avaliação

README: cartões de teste (finais 0001–0004), como ver o status (recarregar), aviso de que pagamentos lentos levam até 40 s.

## 17–18. Entregáveis e DoD

[spec §30](spec.md#30-entregáveis-esperados); DoD do PRD §31 + tag `wave-3-done` + interfaces congeladas listadas no handoff.

## 19. Handoff

Destacar para F04: `PurchaseService`, `PurchaseResult` e a precedência; para F05: `findByCode`, `markCheckedIn`; para F06: `cancelAllForEvent` e o comportamento do worker com ingressos fora de `pending`; para F07: fórmula de vagas.

---

## Notas de implementação (Passo 19, 2026-11-30)

> Seção **acrescentada** na consolidação documental. O texto acima é a estratégia planejada original e não foi alterado; esta seção registra o que foi efetivamente executado, com base no handoff, no relatório e no código da `main` @ `9158041`. Ela não substitui o contrato nem a avaliação.

| Item | Valor |
|---|---|
| Situação | implementada, avaliada e integrada (`COMPLETED` no [project-state.json](../../../project-state.json)) |
| Commit candidato | `a366b93` |
| Relatório mais recente | [EVAL-F03-001-20261129.md](evaluations/EVAL-F03-001-20261129.md) |
| Integração | PR [#13](https://github.com/igorblopes/desafio-catraca/pull/13), merge `a55a473` |
| Handoff de implementação | [HO-F03-001-implementation.md](handoffs/HO-F03-001-implementation.md) |
| Arquitetura implementada | [as-built.md](../../architecture/as-built.md) |

Mudanças de estratégia em relação ao plano (fonte: handoff e commits do PR). As tarefas não foram marcadas uma a uma: a evidência de execução é o conjunto de commits do PR, o handoff e o relatório de avaliação.

- GATE-16 (concorrência/assíncrono) e GATE-17 (tempos oficiais) foram criados durante a W3 (`9432069`). CT-F03-020 (reinício) foi validado pelo implementador com job vencido, não com reinício real (HO-F03-001).
