# CHG-002 — Reconciliação com o brief

| Campo | Valor |
|---|---|
| Data (UTC) / autor (papel) | 2026-11-29 · agente integrador, a pedido do mantenedor |
| Motivação | O [brief](../brief.md) chegou depois dos Passos 01–08; divergências levantadas na [reconciliação](../product/brief-reconciliation.md) |
| Artefatos afetados e versões | specs e contratos de FND, F01–F07 e HML `0.1.0 → 0.2.0`; planos de FND, F02, F03, F05, F06, F07; PRD; requirements §8; architecture (§21, §25, config), async-processing, data-model, transaction-boundaries; features/README e procedimentos; governança, guia de estado, evaluator, template de avaliação; validador e testes; `application.yml`, `.env.example`, `gates.sh`, `common.sh` |
| Requisitos relacionados | R01–R13; Requisitos 1, 5 e critérios de aceite do brief |
| Features afetadas | todas |
| Compatibilidade | incompatível nos critérios (mais exigentes ou alinhados ao brief); sem código de negócio afetado; nenhuma avaliação existente |
| Reavaliação necessária | nenhuma (não há relatórios) |
| Aprovação necessária | mantenedor humano |
| Aprovação registrada | mantenedor (igorblopes), 2026-11-29, na thread do projeto: "aprovo tudo" (BRF-01..07 e DIV-P04-06, DIV-P04-07, DEC-05) |

## Alterações nos critérios e itens de contrato

| ID | Mudança |
|---|---|
| BRF-01 | Uma página de gestão (`/organizer/events/:eventId`) com edição, publicação, cancelamento, check-in e painel; extensão por seções (`registerManagementSection`). Rotas do backend inalteradas. Itens: CT-F02-008, 014; CT-F05-003, 009, 011; CT-F06-019; CT-F07-001; AC-F02-009, AC-F05-013, AC-F07-001 |
| BRF-02 | Faixa rápida sorteada em 2–4 s; confirmação observada em até 5 s. Itens: CT-F03-006, 007, 010, 011, 015; CT-F04-004, 016; CT-F07-014; PROC-TIME |
| BRF-03 | `APROVADA` exige todos os itens, inclusive `Comp`; checkpoint reexecuta o contrato inteiro; validador atualizado (53 testes) |
| BRF-04 | "Meus ingressos" com evento, rótulo em português e código (CT-F03-015, AC-F03-015) |
| BRF-05 | R01–R13 citadas nos critérios do PRD; texto literal em requirements §8 |
| BRF-06 | `XAC-FND-F01-001` a `XAC-FND-F07-001` (DEP-016..022), mapeados em itens existentes |
| BRF-07 | CT-HML-012 com os 18 passos; CT-HML-010 com as seções do README; CT-HML-008 e CT-FND-012 apontam `project-state.json` |
| DIV-P04-05 | Evento com `name`, sem `description`; `price_cents > 0` (R01) |
| DIV-P04-06 | Código do ingresso com 8 caracteres |
| DIV-P04-07 | Migrations FND `V1_0NN`, F01 `V1_1NN` |
| DEC-05 | `buyer_email` no esquema da FND |

## Não alterado

Relatórios dos passos anteriores, ADRs e o texto do brief. Marcadores [P01]–[P04] e algumas notas históricas permanecem; onde divergirem, vale o brief. DIV-P05-02 (TypeScript 7) segue com 7.0.2.
