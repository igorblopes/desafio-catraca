# Catraca — Rastreabilidade dos contratos (Passo 04)

> Matrizes que ligam regras, requisitos, critérios do PRD, specs, tarefas dos planos e itens dos contratos; a compatibilidade entre Provides e Consumes; a análise da wave paralela; os critérios cross-feature consolidados; os critérios que aguardam features futuras; e o fluxo oficial do avaliador. O mapeamento item a item de cada feature está na §14–§15 do respectivo contrato; aqui ficam a visão consolidada e as verificações globais.

> **Legenda de cores:** ⬜ Fundação · 🟩 Feature sequencial · 🟦 Feature paralela · 🟧 Checkpoint · 🟥 Pendência

---

## 1. Regras de negócio R01–R13

O texto de R01, R03–R06, R08 e R09 não foi lido (brief ausente). O [P04] associa cada regra a features, o que permite **representá-las** por feature sem inventar comportamento; os critérios dessas regras só podem ser ligados quando o texto existir.

| Regra | Texto disponível | Requisitos | Features ([P04]) | Critérios PRD | Spec | Tarefas | Itens do contrato |
|---|---|---|---|---|---|---|---|
| R01 | ❌ PENDENTE | — | F02 | — (a mapear) | F02 §8 | — | — |
| R02 | ⚠️ indício [P03]: rascunho fora da vitrine | RF-008, RF-010, RF-015 | F02, F04, F06 | AC-F02-001, 007, 016; XAC-F02-F03-001 | F02 §8, F04 §8, F06 §8 | TASK-F02-005, TASK-F04-003 | CT-F02-005, 006; CT-F03-013; CT-F04-002 |
| R03 | ❌ PENDENTE | — | F02, F03, F07 | — | §8 das três | — | — |
| R04 | ❌ PENDENTE | — | F02, F05, F07 | — | §8 das três | — | — |
| R05 | ❌ PENDENTE | — | F02, F03, F04, F06, F07 | — | §8 das cinco | — | — |
| R06 | ❌ PENDENTE | — | F03, F04 | — | §8 das duas | — | — |
| R07 | ✅ [P02] lotação | RF-006, 012, 014, 021; RNF-006, 007 | F02, F03, F04 (painel: F07) | AC-F02-005, 008, 011, 012; AC-F03-001, 007, 009, 012, 018; AC-F04-002, 010, 017; XAC-F02-F03-002..004, 006, 007; XAC-F03-F04-001, 003, 004; XAC-M-005, 006, 008 | F02 §14, F03 §12, F04 §22 | TASK-FND-005/006, TASK-F02-004, TASK-F03-003/004, TASK-F04-007 | CT-FND-003, 004; CT-F02-007, 010; CT-F03-001, 007, 012, 018, 021, 022; CT-F04-009, 014, 016, 019, 020, 022; CT-F07-017 |
| R08 | ❌ PENDENTE | — | F03, F04, F06 | — | §8 das três | — | — |
| R09 | ❌ PENDENTE | — | F03, F04 | — | §8 das duas | — | — |
| R10 | ✅ [P02][P03][P04] check-in | RF-023, 024; RNF-008 | F05 (+F06) | AC-F05-001..014; XAC-F03-F05-*; XAC-F04-F05-*; XAC-F05-F06-*; XAC-M-007 | F05 §8 | TASK-FND-006, TASK-F05-002..006 | CT-FND-002; CT-F05-001..013; CT-F06-008, 011, 018, 019; CT-F04-021 |
| R11 | ✅ [P02][P03] cancelamento | RF-019, 025, 026; RNF-009, 010 | F02, F03, F04, F05, F06, F07 | AC-F03-013, 017; AC-F04-009; AC-F05-004; AC-F06-001..011; XAC-F02-F06-*; XAC-F03-F06-*; XAC-F04-F06-001; XAC-F05-F06-*; XAC-F06-F07-001; XAC-M-002, 007 | F06 §8 | TASK-FND-006, TASK-F06-002..008 | CT-FND-002; CT-F03-013, 017; CT-F04-008; CT-F05-004; CT-F06-001..019; CT-F07-011 |
| R12 | ✅ [P02][P03][P04] indicadores | RF-027, 028 | F07 | AC-F07-001..016; XAC-F02-F07-001; XAC-F03-F07-*; XAC-F05-F07-001; XAC-F06-F07-001; XAC-M-003, 004, 008 | F07 §4 | TASK-FND-004, TASK-F07-002..007 | CT-FND-006; CT-F03-014; CT-F07-001..017 |
| R13 | ✅ [P02] autorização | RF-009, 016; RNF-001..003 | F01–F07 | AC-F01-001..009; AC-F02-013..015; AC-F03-016, 019; AC-F05-010, 011; AC-F06-008; AC-F07-013; XAC-F01-*; XAC-M-001 | F01 §8 e §23 de todas | TASK-FND-007, TASK-F01-003..006, TASK-F02-009 | CT-F01-001..011; CT-F02-011..013; CT-F03-016, 019; CT-F04-006, 018; CT-F05-009; CT-F06-006; CT-F07-006 |

**Cobertura:** 13 de 13 regras representadas por feature. 6 com texto (R02 como indício, R07, R10, R11, R12, R13) e itens verificáveis. **7 sem texto** (R01, R03, R04, R05, R06, R08, R09): sem critério associável; os comportamentos que provavelmente cobrem (validações de evento, gateway, preço histórico) já têm itens por outra origem, mas a ligação regra ↔ item só poderá ser feita com o brief.

---

## 2. Critérios individuais e de fundação → itens de contrato

Verificação automática feita neste passo: todos os IDs de critério do PRD (101 AC-F, 6 AC-FND, 26 AC-ENG, 58 XAC) aparecem em pelo menos um mapeamento de contrato; nenhum ID de contrato é alheio ao PRD.

| Feature | Critérios individuais | Mapeados | Itens | Onde |
|---|---|---|---|---|
| ⬜ FND | AC-FND-001..006 + AC-ENG-001..005, 008, 009, 020 (criação) | 6/6 | 14 | [contrato §14](../features/FND-foundation/contract.md#14-mapeamento-dos-critérios) |
| 🟩 F01 | AC-F01-001..009 + AC-ENG-005, 006 | 9/9 | 11 | [contrato §14](../features/F01-identity/contract.md#14-mapeamento-dos-critérios-individuais) |
| 🟩 F02 | AC-F02-001..016 | 16/16 | 14 | [contrato §14](../features/F02-events/contract.md#14-mapeamento-dos-critérios-individuais) |
| 🟩 F03 | AC-F03-001..020 + AC-ENG-007 | 20/20 | 22 | [contrato §14](../features/F03-purchases/contract.md#14-mapeamento-dos-critérios-individuais) |
| 🟦 F04 | AC-F04-001..017 (AC-F04-017 pelo CHG-012, W7) | 17/17 | 22 | [contrato §14](../features/F04-partner-api/contract.md#14-mapeamento-dos-critérios-individuais) |
| 🟦 F05 | AC-F05-001..014 (AC-F05-014 pelo CHG-012, W7) | 14/14 | 13 | [contrato §14](../features/F05-check-in/contract.md#14-mapeamento-dos-critérios-individuais) |
| 🟩 F06 | AC-F06-001..011 | 11/11 | 19 | [contrato §14](../features/F06-cancellation/contract.md#14-mapeamento-dos-critérios-individuais) |
| 🟩 F07 | AC-F07-001..016 | 16/16 | 17 | [contrato §14](../features/F07-dashboard/contract.md#14-mapeamento-dos-critérios-individuais) |
| 🟧 HML | AC-ENG-010..026 (+ reexecuções) | 17/17 | 14 |

> **Atualização de 2026-12-09 (CHG-012, wave W7):** o CHG-012 acrescentou ao PRD (v0.1.1) os critérios AC-F04-017 (`eval:concurrency --env`, R07) e AC-F05-014 (código verificado e foco após o check-in, R10), mapeados nos contratos a CT-F04-022 ([contrato F04 §14](../features/F04-partner-api/contract.md#14-mapeamento-dos-critérios-individuais)) e CT-F05-013 ([contrato F05 §14](../features/F05-check-in/contract.md#14-mapeamento-dos-critérios-individuais)), momento W7, aprovados em EVAL-F04-003 e EVAL-F05-003/004. Esta matriz não tinha sido atualizada na W7 (achado do CT-HML-001 em [EVAL-HML-004](../features/HML-homologation/evaluations/EVAL-HML-004-20261209.md)); as linhas de F04, F05, R07 e R10 acima foram corrigidas. Nenhum critério foi retirado. [contrato §13–15](../features/HML-homologation/contract.md#1315-evidências-e-mapeamento) |

---

## 3. Dependências → critérios cross-feature → itens

| Dependência | Capacidade | Provedor | Consumidor | Critério cross-feature | Contrato | Itens |
|---|---|---|---|---|---|---|
| DEP-001 | CAP-F01-001, 002 | F01 | F02 | XAC-F01-F02-001..003 | F02 | CT-F02-011, 012, 013 |
| DEP-002 | CAP-F01-001, 002, 004 | F01 | F03 | XAC-F01-F03-001, 002 | F03 | CT-F03-016, 019 |
| DEP-003 | CAP-F02-001, 002 | F02 | F03 | XAC-F02-F03-001..006 | F03 | CT-F03-013, 001, 012, 021, 014, 007 |
| DEP-004 | CAP-F01-003 | F01 | F04 | XAC-F01-F04-001, XAC-M-001 | F04 | CT-F04-006, 018 |
| DEP-005 | CAP-F02-001 | F02 | F04 | XAC-F02-F04-001 | F04 | CT-F04-002 |
| DEP-006 | CAP-F03-001..003 | F03 | F04 | XAC-F03-F04-001..005, XAC-M-001, 005 | F04 | CT-F04-014..019 |
| DEP-007 | CAP-F01-001, 002 | F01 | F05 | XAC-F01-F05-001 | F05 | CT-F05-009 |
| DEP-008 | CAP-F02-003, 005 | F02 | F05 | XAC-F02-F05-001 | F05 | CT-F05-003 |
| DEP-009 | CAP-F03-002 | F03 | F05 | XAC-F03-F05-001..005 | F05 | CT-F05-001, 003, 005, 008 |
| DEP-010 | CAP-F01-001, 002 | F01 | F06 | XAC-F01-F06-001 | F06 | CT-F06-006 |
| DEP-011 | CAP-F02-003, 005 | F02 | F06 | XAC-F02-F06-001..004 | F06 | CT-F06-002, 005, 010 |
| DEP-012 | CAP-F03-002, 004 | F03 | F06 | XAC-F03-F06-001, 002, 006, XAC-M-002 | F06 | CT-F06-011, 013, 014 |
| DEP-013 | CAP-F01-001, 002 | F01 | F07 | XAC-F01-F07-001 | F07 | CT-F07-006 |
| DEP-014 | CAP-F02-003, 005 | F02 | F07 | XAC-F02-F07-001 | F07 | CT-F07-013 |
| DEP-015 | CAP-F03-003, 005 | F03 | F07 | XAC-F03-F07-001..003, XAC-M-003 | F07 | CT-F07-010, 014, 015, 016 |
| VAL-001 | — | F02 × F03 | — | XAC-F02-F03-004, 007 | F03 | CT-F03-021, 022 |
| VAL-002 | — | F04 × F05 | — | XAC-F04-F05-001, 002 | F05, F04 | CT-F05-012, CT-F04-021 |
| VAL-003 | — | F03 × F06 | — | XAC-F03-F06-003..005, XAC-M-007 | F06 | CT-F06-011, 012, 015, 016 |
| VAL-004 | — | F04 × F06 | — | XAC-F04-F06-001, XAC-M-002 | F06 | CT-F06-011 |
| VAL-005 | — | F05 × F06 | — | XAC-F05-F06-001..003 | F06 | CT-F06-011, 018, 019 |
| VAL-006 | — | F04 × F07 | — | XAC-M-003, XAC-M-008 | F07 | CT-F07-016, 017 |
| VAL-007 | — | F05 × F07 | — | XAC-F05-F07-001, XAC-M-004 | F07 | CT-F07-010, 012 |
| VAL-008 | — | F06 × F07 | — | XAC-F06-F07-001, XAC-M-004 | F07 | CT-F07-011, 012 |
| VAL-009 | — | F03 × F04 | — | XAC-M-006 | F04 | CT-F04-020 |

**15 de 15** dependências de implementação e **9 de 9** de validação têm item verificável.

---

## 4. Compatibilidade entre Provides e Consumes

| Capacidade | Provedor | Consumidor | Interface | Compatibilidade | Pendência |
|---|---|---|---|---|---|
| CAP-FND-002 lock | FND | F02, F03, F05, F06 | `EventLocks` (4 variantes) | ✅ mesmas assinaturas em todas as specs; S para F05 e worker, X para F02, F03, F06 | — |
| CAP-FND-003 ocupação | FND | F02, F03 (F07 por SQL equivalente) | `OccupancyQuery.countOccupied` | ✅ fórmula única `pending+confirmed`; F07 repete a fórmula numa consulta única e CT-F07-015 prova igualdade | — |
| CAP-FND-004 transições | FND | F03, F05, F06 | `TicketLifecycle` | ✅ `confirm/decline` (F03), `markCheckedIn` (F05), `cancelAllForEvent` (F06) definidos na FND | — |
| CAP-FND-005 leitura | FND | F03, F04, F05 | `TicketQueries` | ✅ após INC-13 (`participantId`, `createdAt` em `TicketView`) | — |
| CAP-F01-001/002 | F01 | F02, F03, F05, F06, F07 | `CurrentActor`, prefixos | ✅ | OPEN-P-03 (403 × 404) |
| CAP-F01-003 | F01 | F04 | filtro + `PartnerAuthenticator` | ✅ corpo `{"error":"unauthorized"}` definido em F01 e exigido em F04 | — |
| CAP-F02-001 | F02 | F03 (vitrine), F04 | `EventQueries.listPublished` | ✅ após INC-01 (inclui esgotados) | — |
| CAP-F02-002 | F02 | F03 | `EventSnapshot` sob lock | ✅ | — |
| CAP-F02-003/005 | F02 | F05, F06, F07 | `lockOwned*`, `findOwned`, `registerManagementSection` | ✅ registro de seções evita editar a página de gestão | OPEN-P-07 resolvida pelo brief |
| CAP-F03-001 | F03 | F04 | `PurchaseService` | ✅ `PurchaseCommand` tem `partnerId` e `buyerEmail` (INC-02); precedência do núcleo compatível com a do contrato fixo | — |
| CAP-F03-002 | F03 | F04, F05, F06 | `TicketQueries` | ✅ consulta sem filtro de canal na API; com filtro de dono na vitrine | — |
| CAP-F03-003/005 | F03 | F04, F07 | colunas e fórmula | ✅ | — |
| CAP-F03-004 | F03 | F06 | worker condicional | ✅ `WHERE status='pending'` + lock S | — |
| CAP-F05-002 | F05 | F04, F07 | `tickets.checked_in` | ✅ leitura | — |
| CAP-F06-001/002 | F06 | F03, F04, F05, F07 | `events.status`, `tickets.status` | ✅ consumidores só leem; nenhum bloqueio redundante | OPEN-P-06, 12 |

### 4.1 Incompatibilidades encontradas

| ID | Pares | Incompatibilidade | Resolução | Situação |
|---|---|---|---|---|
| INC-01 | F02 × F04 | C-03 lista "publicados com vagas"; o contrato lista também esgotados (DIV-03) | `listPublished` inclui `availableSeats = 0` | ✅ resolvida na spec (requer atualizar C-03) |
| INC-02 | F03 × F04 | `buyer_email` previsto para migration de F04 (data-model) | Coluna na FND e campo no `PurchaseCommand` (DEC-05) | ✅ resolvida (requer atualizar ADR-003) |
| INC-03 | F02 × FND | data-model e T-09 aceitam preço ≥ 0; [P04] exige > 0 | `CHECK (price_cents > 0)` e validação em F02 | ✅ resolvida (DIV-P04-05) |
| INC-04 | F02 × F04 | Coluna `title` × campo `name` do contrato | Coluna `name` | ✅ resolvida (DIV-P04-05) |
| INC-05 | FND × F04 | Código de 10 caracteres × exemplo de 8 | 8 caracteres (Sup) | ✅ resolvida provisoriamente (DIV-P04-06) |
| INC-06 | F03 × F04 | Regra do cartão PENDENTE em `CardPolicy` | 16 dígitos [P04], mesma regra nos dois canais | ✅ resolvida |
| INC-07 | F02/F03 × F04 | Formato de erro interno `{error,message}` × parceiros `{error}` | Mapeadores separados | ✅ sem conflito |
| INC-08 | F02 × F06 | Quem implementa `EventCancellation`: arquitetura diz `events`, PRD diz "F02/FND" | FND entrega interface e implementação; F06 é o único chamador | ✅ resolvida |
| INC-09 | F03 × F07 | Painel "por SQL próprio equivalente" pode divergir da vitrine | Fórmula fixada na spec de F07 + CT-F07-015 | ✅ mitigada |
| INC-10 | FND × F01 | Faixa de migration `V1_*` usada pela FND e pela F01 | FND `V1_0NN`, F01 `V1_1NN` | ✅ resolvida (DIV-P04-07) |
| INC-11 | F05 × F06 | Tela da alternativa "Evento cancelado" | Brief: página de gestão, no lugar do campo (CHG-002) | ✅ resolvida |
| INC-12 | todas | 403 × 404 para recurso alheio | 404 para alheio, 403 para papel errado | ⚠️ pendente (OPEN-P-03) |
| INC-13 | FND × F03 | `TicketView` de C-09 sem `participantId` e `createdAt` necessários a "Meus ingressos" | Campos aditivos na FND | ✅ resolvida |
| INC-14 | FND × F01 | AC-ENG-005 atribuído a "FND, F01" | Mecanismo na FND (CT-FND-010), dados em F01 (CT-F01-011) | ✅ resolvida |

**Dependências circulares:** nenhuma (grafo do PRD preservado; a FND quebra F02↔F03).

---

## 5. Critérios cross-feature consolidados

Simulação da ordem: W2 executa 3, W3 executa 9, W4 executa 19 (2 deles no IC-W4), W5 executa 17, W6 executa 10, e a HML reexecuta os 58. Nenhum critério depende de mock; nenhum fica sem contrato.

| Critério | Features | Dependência | Contrato | Item | Wave |
|---|---|---|---|---|---|
| XAC-F01-F02-001 | F01, F02 | DEP-001 | F02 | CT-F02-011 | W2 |
| XAC-F01-F02-002 | F01, F02 | DEP-001 | F02 | CT-F02-012 | W2 |
| XAC-F01-F02-003 | F01, F02 | DEP-001 | F02 | CT-F02-013 | W2 |
| XAC-F01-F03-001 | F01, F03 | DEP-002 | F03 | CT-F03-016 | W3 |
| XAC-F01-F03-002 | F01, F03 | DEP-002 | F03 | CT-F03-019 | W3 |
| XAC-F02-F03-001 | F02, F03 | DEP-003 | F03 | CT-F03-013 | W3 |
| XAC-F02-F03-002 | F02, F03 | DEP-003 | F03 | CT-F03-001 | W3 |
| XAC-F02-F03-003 | F02, F03 | DEP-003 | F03 | CT-F03-012 | W3 |
| XAC-F02-F03-004 | F02, F03 | DEP-003, VAL-001 | F03 | CT-F03-021 | W3 |
| XAC-F02-F03-005 | F02, F03 | DEP-003 | F03 | CT-F03-014 | W3 |
| XAC-F02-F03-006 | F02, F03 | DEP-003 | F03 | CT-F03-007 | W3 |
| XAC-F02-F03-007 | F02, F03 | VAL-001 | F03 | CT-F03-022 | W3 |
| XAC-F01-F04-001 | F01, F04 | DEP-004 | F04 | CT-F04-006 | W4 |
| XAC-M-001 | F01, F03, F04 | DEP-004, DEP-006 | F04 | CT-F04-018 | W4 |
| XAC-F02-F04-001 | F02, F04 | DEP-005 | F04 | CT-F04-002 | W4 |
| XAC-F03-F04-001 | F03, F04 | DEP-006 | F04 | CT-F04-014 | W4 |
| XAC-F03-F04-002 | F03, F04 | DEP-006 | F04 | CT-F04-015 | W4 |
| XAC-F03-F04-003 | F03, F04 | DEP-006 | F04 | CT-F04-016 | W4 |
| XAC-F03-F04-004 | F03, F04 | DEP-006 | F04 | CT-F04-014 | W4 |
| XAC-F03-F04-005 | F03, F04 | DEP-006 | F04 | CT-F04-017 | W4 |
| XAC-M-005 | F02, F03, F04 | DEP-006 | F04 | CT-F04-019 | W4, HML |
| XAC-M-006 | F02, F03, F04 | VAL-009 | F04 | CT-F04-020 | W4 |
| XAC-F01-F05-001 | F01, F05 | DEP-007 | F05 | CT-F05-009 | W4 |
| XAC-F02-F05-001 | F02, F05 | DEP-008 | F05 | CT-F05-003 | W4 |
| XAC-F03-F05-001 | F03, F05 | DEP-009 | F05 | CT-F05-005 | W4 |
| XAC-F03-F05-002 | F03, F05 | DEP-009 | F05 | CT-F05-005 | W4 |
| XAC-F03-F05-003 | F03, F05 | DEP-009 | F05 | CT-F05-001 | W4 |
| XAC-F03-F05-004 | F03, F05 | DEP-009 | F05 | CT-F05-003 | W4 |
| XAC-F03-F05-005 | F03, F05 | DEP-009 | F05 | CT-F05-008 | W4 |
| XAC-F04-F05-001 | F04, F05 | VAL-002 | F05 | CT-F05-012 | IC-W4 |
| XAC-F04-F05-002 | F04, F05 | VAL-002 | F04 | CT-F04-021 | IC-W4 |
| XAC-F01-F06-001 | F01, F06 | DEP-010 | F06 | CT-F06-006 | W5 |
| XAC-F02-F06-001 | F02, F06 | DEP-011 | F06 | CT-F06-002 | W5 |
| XAC-F02-F06-002 | F02, F06 | DEP-011 | F06 | CT-F06-002 | W5 |
| XAC-F02-F06-003 | F02, F06 | DEP-011 | F06 | CT-F06-005 | W5 |
| XAC-F02-F06-004 | F02, F06 | DEP-011 | F06 | CT-F06-010 | W5 |
| XAC-M-002 | F02, F03, F04, F06 | DEP-012, VAL-004 | F06 | CT-F06-011 | W5 |
| XAC-F03-F06-001 | F03, F06 | DEP-012 | F06 | CT-F06-013 | W5 |
| XAC-F03-F06-002 | F03, F06 | DEP-012 | F06 | CT-F06-013 | W5 |
| XAC-F03-F06-003 | F03, F06 | VAL-003 | F06 | CT-F06-011 | W5 |
| XAC-F03-F06-004 | F03, F06 | VAL-003 | F06 | CT-F06-012 | W5 |
| XAC-F03-F06-005 | F03, F06 | VAL-003 | F06 | CT-F06-015 | W5 |
| XAC-F03-F06-006 | F03, F06 | DEP-012 | F06 | CT-F06-014 | W5 |
| XAC-F04-F06-001 | F04, F06 | VAL-004 | F06 | CT-F06-011 | W5 |
| XAC-M-007 | F03, F05, F06 | VAL-003, VAL-005 | F06 | CT-F06-016 (Comp) | W5 |
| XAC-F05-F06-001 | F05, F06 | VAL-005 | F06 | CT-F06-011 | W5 |
| XAC-F05-F06-002 | F05, F06 | VAL-005 | F06 | CT-F06-018 | W5 |
| XAC-F05-F06-003 | F05, F06 | VAL-005 | F06 | CT-F06-019 | W5 |
| XAC-F01-F07-001 | F01, F07 | DEP-013 | F07 | CT-F07-006 | W6 |
| XAC-F02-F07-001 | F02, F07 | DEP-014 | F07 | CT-F07-013 | W6 |
| XAC-F03-F07-001 | F02, F03, F07 | DEP-015 | F07 | CT-F07-010 | W6, HML |
| XAC-F03-F07-002 | F03, F07 | DEP-015 | F07 | CT-F07-014 | W6 |
| XAC-F03-F07-003 | F03, F04, F07 | DEP-015 | F07 | CT-F07-015 | W6 |
| XAC-M-003 | F03, F04, F07 | VAL-006 | F07 | CT-F07-016 | W6 |
| XAC-F05-F07-001 | F05, F07 | VAL-007 | F07 | CT-F07-010 | W6 |
| XAC-F06-F07-001 | F06, F07 | VAL-008 | F07 | CT-F07-011 | W6, HML |
| XAC-M-004 | F05, F06, F07 | VAL-007, VAL-008 | F07 | CT-F07-012 | W6 |
| XAC-M-008 | F02, F03, F04, F07 | VAL-006 | F07 | CT-F07-017 | W6, HML |

### 5.1 Critérios que dependem de features futuras

| Critério | Feature de origem | Features necessárias | Motivo | Contrato responsável | Wave | Checkpoint | Evidência |
|---|---|---|---|---|---|---|---|
| Redução de lotação com compras reais (XAC-F02-F03-004, 007) | F02 | F03 | Ingressos reais só existem com F03 | F03 | W3 | merge de F03 | HTTP + amostras SQL |
| Esgotado com compras reais (XAC-F02-F03-003) | F02 | F03 | idem | F03 | W3 | merge de F03 | HTTP + E2E |
| Ingresso da API no check-in; `checkedIn` na API (XAC-F04-F05-001, 002) | F04, F05 | a outra | Wave paralela | F05 / F04 | W4 | **IC-W4** | HTTP + E2E |
| Pagamento × cancelamento (XAC-F03-F06-003..005, XAC-M-007) | F03 | F06 | Cancelamento só existe em W5 | F06 | W5 | merge de F06 | tabela temporal |
| Check-in × cancelamento (XAC-F05-F06-*) | F05 | F06 | idem | F06 | W5 | merge de F06 | HTTP + E2E |
| API × cancelamento (XAC-F04-F06-001, XAC-M-002) | F04 | F06 | idem | F06 | W5 | merge de F06 | HTTP |
| Ingressos × painel (XAC-F03-F07-*, XAC-M-003) | F03, F04 | F07 | Painel só em W6 | F07 | W6 | merge de F07 | HTTP + E2E |
| Cancelamento × indicadores (XAC-F06-F07-001, XAC-M-004) | F06 | F07 | idem | F07 | W6 | merge de F07 | HTTP + E2E |
| Fluxo oficial no painel (XAC-M-008) | F04 | F07 | idem | F07 | W6 | merge de F07 | leituras temporais |

**Sem bloqueio circular:** cada critério fica no contrato da feature que **conclui** a integração (DEC-04), que só é avaliada depois que as demais estão integradas. A única exceção é o par F04/F05, resolvido pelo IC-W4 ([README §4.4](../features/README.md#44-sem-bloqueio-circular)).

---

## 6. Wave paralela F04 ∥ F05

### 6.1 Demonstração de viabilidade

| Condição | Evidência documental |
|---|---|
| Ambas partem da mesma versão da `main` | Tag `wave-3-done` (TASK-F03-012); TASK-F04-001 e TASK-F05-001 partem dela |
| Dependências compartilhadas disponíveis | F01, F02, F03 `Concluída` antes de W4 (DoR) |
| Nenhuma depende da outra para iniciar | Grafo sem aresta F04 ↔ F05; F05 usa fixture para ingresso de canal `partner` até o IC-W4 |
| Contratos compartilhados definidos | `PurchaseService`, `PurchaseResult`, `TicketQueries`, `TicketView`, `TicketLifecycle.markCheckedIn`, `EventLocks`, `PartnerAuthenticator` congelados em `wave-3-done` |
| Responsabilidades independentes | F04: só `partnerapi`; F05: só `checkin` e `features/checkin` |
| XAC com momento | IC-W4 (CT-F04-021, CT-F05-012) |
| Branches simultâneas | `feature/F04-partner-api`, `feature/F05-check-in`, commits intercalados (CT-HML-006) |
| Ambientes isolados | Projeto Compose por worktree; gates sem portas (CT-FND-013) |
| Arquivos potencialmente conflitantes | Tabela 6.2 |

### 6.2 Recursos compartilhados

| Recurso | F04 | F05 | Risco de conflito | Estratégia |
|---|---|---|---|---|
| Configuração (`application*.yml`, `docker-compose.yml`, `.env.example`) | Não altera | Não altera | Baixo | Proibido na wave; se inevitável, mudança aditiva registrada no handoff |
| `SecurityConfig` | Não altera (prefixo `/api/partner/**` já existe) | Não altera (`/api/organizer/**`) | Nenhum | Fechado na FND |
| Rotas backend | `/api/partner/**` | `/api/organizer/events/{id}/check-ins` | Nenhum | Prefixos disjuntos |
| Agregador de rotas do frontend | Não usa | 1 linha de import | Baixo | Convenção de uma linha por feature |
| Página de gestão (F02) | Não usa | Registra seção via `registerManagementSection` | Baixo | Registro em arquivo próprio de F05 |
| Interfaces `tickets.api` / `events.api` | Consome | Consome | Médio se alguém editar | Congeladas; só aditivo, registrado |
| Modelo de ingressos (`tickets`) | Lê | Escreve `checked_in` via FND | Baixo | Nenhuma alteração de esquema |
| Migrations | Nenhuma (faixa `V4_*`) | Nenhuma (faixa `V5_*`) | Baixo | Faixas distintas |
| Testes | `partnerapi` + testes de contrato | `checkin` + E2E de check-in | Baixo | Pacotes próprios; regras ArchUnit genéricas da FND |
| `package.json` | 1 script (`eval:concurrency`) | Nenhum | Baixo | Linha nova isolada |
| `scripts/eval/` | Script de concorrência | Nenhum | Nenhum | — |
| Arquivo de estado | Própria linha | Própria linha | Médio (textual) | Resolvido no rebase do segundo PR |
| README | Seção "API de parceiros" | Seção "Check-in" | Médio (textual) | Seções separadas; links dos PRs adicionados no IC-W4 |
| `AGENTS.md` | Sem mudança | Sem mudança | Baixo | — |
| Ambiente local | Projeto `catraca-<pasta F04>` | Projeto `catraca-<pasta F05>` | Nenhum | ADR-012 |

**Dependência impeditiva:** nenhuma, **desde que** a FND entregue `buyer_email` e `markCheckedIn` (DEC-05; spec FND §19) e F03 congele as interfaces. Se F03 terminar com interfaces diferentes da spec, a wave não começa até o handoff de F03 registrar o mapeamento.

---

## 7. Fluxo oficial do avaliador

Os 18 passos do [brief](../brief.md), homologados por CT-HML-012.

| Passo do avaliador | Feature | Itens do contrato | Resultado esperado |
|---|---|---|---|
| 1 | FND, F01 | CT-FND-007, CT-F01-010 | Produto acessível em `$WEB`, seed carregada, sem outro passo |
| 2 | F02, F04 | CT-F02-001, CT-F02-005, CT-F04-002 | Deslogado, vitrine e `GET /api/partner/events` não mostram E1 |
| 3 | F02 | CT-F02-003 | Criação rejeitada |
| 4 | F02, F04 | CT-F02-006, CT-F04-001 | Aparece na vitrine e na API com `availableSeats` 2 e `priceCents` 10000 |
| 5 | F01, F03 | CT-F01-001, CT-F03-006, CT-F03-015 | "Meus ingressos": pendente e, em até 5 s, confirmado; código C1 |
| 6 | F03, F04 | CT-F04-003, CT-F04-014 | 202 `pending` (`$T2`, C2); `availableSeats` 0 |
| 7 | F03, F04 | CT-F04-009, CT-F03-012 | 409 `sold_out`; vitrine mostra "Ingressos esgotados" ao participante |
| 8 | F03, F04 | CT-F03-009, CT-F04-016 | `$T2` `declined`, `availableSeats` 1; T3 `confirmed` em até 5 s |
| 9 | F02, F03, F07 | CT-F03-021, CT-F03-014, CT-F07-010 | Redução rejeitada; mudança aceita; painel 3 / 0 / 0 / 0 / R$ 350,00 / 0 |
| 10 | F05, F07 | CT-F05-001, CT-F05-002, CT-F05-005, CT-F07-003 | "Entrada liberada", "Ingresso já utilizado", "Ingresso não confirmado", "Ingresso inválido para este evento"; Check-ins 1 |
| 11 | F02, F05, F07 | CT-F02-011, CT-F02-012, CT-F02-013, CT-F07-006, CT-F05-003 | Nenhum dado de E1 para B, participante e deslogado; C3 "Ingresso inválido para este evento" |
| 12 | F03, F06 | CT-F06-011 | T6 confirmado antes do cancelamento |
| 13 | F06 | CT-F06-005, CT-F06-010, CT-F06-011, CT-F06-013 | Fora da vitrine e da API; compra 404 `event_not_available`; em até 10 s T6 `refunded` e T5 `cancelled`; gestão não permite editar |
| 14 | F05, F06, F07 | CT-F06-011, CT-F06-019, CT-F07-011 | T5 continua `cancelled`; "Evento cancelado"; painel 0 / 0 / 0 / 0 / R$ 0,00 / 1 |
| 15 | F03, F04, F07 | CT-F04-019, CT-F07-017 | Exatamente 5 × 202 e 25 × 409; em até 10 s Confirmados 5 e vagas 0 |
| 16 | F04 | CT-F04-005, CT-F04-006, CT-F04-007 | 401 `unauthorized`; 422 `invalid_request`; 404 `ticket_not_found` |
| 17 | FND, F01 | CT-FND-007, CT-FND-008, CT-FND-009, CT-F01-011 | Gates passam; nenhuma porta nem container; sobe sem erro; credenciais funcionam |
| 18 | todas | CT-HML-001, CT-HML-004, CT-HML-007, CT-HML-008, CT-HML-010 | Critérios de Especificação, Avaliação e estado e Paralelismo atendidos; cada relatório em um único commit |

### 7.1 Verificações que não pertencem a uma feature

| Classe | Verificações | Onde |
|---|---|---|
| Harness | Subir, encerrar, gates, seed idempotente, isolamento por worktree, higiene | CT-FND-007..013; reexecução CT-HML-013 |
| Homologação final | Gates e XAC na `main`, tempos oficiais, 18 passos | CT-HML-011, 012, 014 |
| Governança | SDD, separação de contexto, imutabilidade, paralelismo, PRs, estado, README, repositório público | CT-HML-001..010 |

---

## 8. Requisitos de engenharia

| Requisito | Critério | Item | Momento |
|---|---|---|---|
| RE-001 Repositório público | AC-ENG-022 | CT-HML-009 | HML |
| RE-002..RE-006 PRD | AC-ENG-010 | CT-HML-001 | HML |
| RE-007 Spec, plano e contrato | AC-ENG-011 | CT-HML-001 (este passo entrega os artefatos) | P04, HML |
| RE-008 Harness mínimo | AC-ENG-001..009 | CT-FND-007..012, CT-F01-010, 011, CT-F03-011 | W0–W3, HML |
| RE-009 Docker | AC-ENG-001 | CT-FND-007 | W0, HML |
| RE-010 Comandos | AC-ENG-001..003 | CT-FND-007..009 | W0 |
| RE-011 Seed idempotente | AC-ENG-005, 006 | CT-FND-010, CT-F01-010, 011 | W0, W1, HML |
| RE-012 AGENTS.md | AC-ENG-009 | CT-FND-012 | W0 |
| RE-013..RE-016 Paralelismo | AC-ENG-017..019 | CT-HML-005..007 | IC-W4 |
| RE-017, RE-018 Avaliação independente e imutável | AC-ENG-012..016 | CT-HML-002..004 | cada wave, HML |
| RE-019 Arquivo de estado | AC-ENG-020, 021 | CT-FND-012, CT-HML-008 | W0, HML |
| RE-020 README | AC-ENG-024 | CT-HML-010 | HML |
| RE-021 Homologação | AC-ENG-025, 026 | CT-HML-011, 012 | HML |
| RE-022 Entrega na `main` | AC-ENG-023 | CT-HML-009 | HML |

## Critérios da fundação (CHG-002)

| Critério | Features | Dependência | Responsável | Item | Momento |
|---|---|---|---|---|---|
| XAC-FND-F01-001 | FND, F01 | DEP-016 | F01 | CT-F01-006 | W1 |
| XAC-FND-F02-001 | FND, F02 | DEP-017 | F02 | CT-F02-010 | W2 |
| XAC-FND-F03-001 | FND, F03 | DEP-018 | F03 | CT-F03-018 | W3 |
| XAC-FND-F04-001 | FND, F04 | DEP-019 | F04 | CT-F04-015 | W4 |
| XAC-FND-F05-001 | FND, F05 | DEP-020 | F05 | CT-F05-008 | W4 |
| XAC-FND-F06-001 | FND, F06 | DEP-021 | F06 | CT-F06-013 | W5 |
| XAC-FND-F07-001 | FND, F07 | DEP-022 | F07 | CT-F07-016 | W6 |
