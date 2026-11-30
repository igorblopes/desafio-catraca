# CHG-008 — PRD §26: citar R03, R05, R06 e R08 na coluna "Regras" dos XAC que já as cobrem

> **Status: PROPOSTA — aguardando aprovação do mantenedor. Nada foi alterado no PRD.** Registro aberto no Passo 19 (consolidação documental) para tratar a lacuna L-1 da [validação integrada XFV-001](../validation/cross-feature/evaluation-001.md#20-lacunas-de-especificação-e-observações) pela gestão de alterações ([agent-governance.md §20](../development/agent-governance.md#20-controle-de-alterações)), em vez de editar o PRD em silêncio.

| Campo | Valor |
|---|---|
| Data (UTC) / autor (papel) | 2026-11-30 · agente de consolidação documental (Passo 19), sem aprovação registrada |
| Motivação | Inconsistência interna do PRD: a matriz [§32.1](../PRD.md#321-regras-de-negócio) liga R03, R05, R06 e R08 a critérios cross-feature, mas a coluna "Regras" desses mesmos critérios na [§26](../PRD.md#26-critérios-de-aceite-cross-feature) cita só `R07`/`R12`/`INV-*`. A XFV-001 registrou a lacuna como L-1 (LOW, sem efeito no comportamento) |
| Artefatos afetados e versões | `docs/PRD.md` (só a coluna "Regras" de 7 linhas da §26; versão do PRD incrementada na aplicação) |
| Requisitos relacionados | R03, R05, R06, R08; critério do brief "Cada regra, de R01 a R13, é citada em pelo menos um critério do PRD" (já atendido pelos critérios individuais AC-*) |
| Features afetadas (Provides/Consumes) | nenhuma |
| Compatibilidade | aditiva (só acrescenta identificadores de regra) |
| Alterações nos critérios e itens de contrato | nenhum critério criado, retirado ou com texto alterado; nenhum item de contrato alterado |
| Alterações nos testes | nenhuma |
| Impacto em waves | nenhum |
| Reavaliação necessária | nenhuma: os XAC continuam com o mesmo enunciado, dado, ação e resultado esperado; relatórios anteriores seguem válidos |
| Aprovação necessária | **mantenedor humano** (alteração de PRD) |
| Aprovação registrada | — (pendente) |

## Alteração proposta

| Critério (PRD §26) | Coluna "Regras" hoje | Proposta | Fonte do vínculo |
|---|---|---|---|
| XAC-F02-F03-004 Lotação não cai abaixo das ocupadas | R07, INV-001, INV-002 | **R03**, R07, INV-001, INV-002 | §32.1 (R03); brief R03 "lotação nunca menor que as vagas ocupadas" |
| XAC-F02-F03-005 Preço novo não altera compras anteriores | INV-008 | **R03**, INV-008 | §32.1 (R03); brief R03 "mudança de preço vale só para compras depois dela" |
| XAC-F02-F03-007 Alteração de lotação concorrente com compras | R07, RNF-007 | **R03**, R07, RNF-007 | §32.1 (R03) |
| XAC-F03-F07-003 Mesmas vagas em todo lugar | R12, RNF-005 | **R05**, R12, RNF-005 | §32.1 (R05) |
| XAC-F03-F04-001 Dois canais, mesma disponibilidade | R07, INV-013 | **R06**, R07, INV-013 | §32.1 (R06) |
| XAC-F02-F03-006 Recusa devolve a vaga à vitrine | R07, INV-003 | R07, **R08**, INV-003 | §32.1 (R08) |
| XAC-F03-F04-003 Mesma máquina de estados pela API | R07, INV-013 | R07, **R08**, INV-013 | §32.1 (R08) |

## Como aplicar (depois da aprovação)

1. Editar só a coluna "Regras" das linhas acima em `docs/PRD.md` §26, incrementar a versão do PRD e acrescentar a linha no histórico de versões.
2. Registrar a aprovação neste arquivo (quem, quando, onde) e mudar o status para APLICADA, num commit `docs(prd): …` próprio.
3. Não alterar contratos nem relatórios.
