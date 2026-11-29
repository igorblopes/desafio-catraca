# CHG-001 — Aceite de ADR-001 a ADR-012

| Campo | Valor |
|---|---|
| Data (UTC) / autor (papel) | 2026-11-29 · registrado pelo agente integrador a pedido do mantenedor |
| Motivação | Revisão humana pendente desde o Passo 02 (BLK-002, OPEN-P-02) |
| Artefatos afetados e versões | [ADR-001..012](../adrs/README.md) (`Proposed → Accepted`, conteúdo da decisão inalterado); índice de ADRs; tabela de [architecture.md §26](../architecture.md#26-decisões-arquiteturais); AGENTS.md; README; notas em features/README e foundation-readiness; `project-state.json` |
| Requisitos relacionados | critério de entrada da W0 e item "decisões arquiteturais relevantes aprovadas" da DoR ([PRD §23, §30](../PRD.md#30-definition-of-ready)) |
| Features afetadas | FND e F01–F07 |
| Compatibilidade | aditiva: muda só o status |
| Alterações nos critérios e itens de contrato | nenhuma |
| Alterações nos testes | nenhuma |
| Impacto em waves | nenhum; a W0 continua bloqueada por BLK-001 |
| Reavaliação necessária | nenhuma (não há avaliações) |
| Aprovação necessária | mantenedor humano |
| Aprovação registrada | mantenedor (igorblopes), 2026-11-29, na thread do projeto: "Aceito todos os ADRs" |

## Não decidido por este registro

- **BLK-001:** o brief original continua ausente. O aceite não declara o brief dispensável. Se ele contrariar uma decisão, a mudança é um ADR novo que substitui o anterior.
- **DIV-P05-02:** o [ADR-002](../adrs/ADR-002-technology-stack.md) cita "TS 5.x" como linha pretendida e o repositório usa TypeScript 7.0.2. A escolha continua aberta; 7.0.2 permanece até decisão.

## Documentos não reescritos

PRD, specs, planos, contratos e relatórios dos passos anteriores ainda citam os ADRs como `Proposed`. São registros da data em que foram escritos. O status vigente é o dos arquivos em `docs/adrs/`. A atualização do PRD fica para a próxima revisão dele.
