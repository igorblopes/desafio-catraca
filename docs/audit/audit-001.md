# AUDIT-001 — Auditoria das avaliações e da rastreabilidade (Passo 20)

> **Relatório de auditoria imutável.** Depois de commitado, este arquivo não é editado; uma nova auditoria gera `audit-002.md`. Complementa, e **não substitui**, os relatórios independentes das features. Não declara o produto homologado.

**Veredito: AUDITORIA REPROVADA — CORREÇÕES NECESSÁRIAS.** Especificação, rastreabilidade, avaliações independentes, imutabilidade dos relatórios e arquivo de estado atendem aos critérios obrigatórios do brief. O critério obrigatório **"Paralelismo e entrega"** não é atendido: pela lista real de commits dos PRs #18 (F04) e #21 (F05) no GitHub, `primeiro(F05) < último(F04)` é **falso** (23:58:23Z não é anterior a 22:19:25Z). Nenhuma outra wave tem duas ou mais features. Esse requisito não pode ser corrigido retroativamente sem fabricar evidência.

## 1. Identificação da auditoria

| Campo | Informação |
|---|---|
| Projeto | Catraca |
| Etapa | Passo 20 — Auditoria das avaliações e rastreabilidade |
| Identificador | AUDIT-001 |
| Repositório | https://github.com/igorblopes/desafio-catraca (público: clonado e navegado sem autenticação) |
| Branch auditada | `main` remota (`origin/main`) |
| SHA auditado | `5d74a4753ed6514d8d4c5272e594edae3c6de02e` (merge do PR #35, 2026-11-30T18:17:58-03:00) |
| Correspondência local × remota | `git ls-remote origin refs/heads/main` = `5d74a47…`; clone novo, histórico completo (`--is-shallow-repository` = false), 0 alterações locais. A `main` do repositório local do mantenedor (`D:\Projetos\Fullcycle\desafio-catraca`) também está em `5d74a47` |
| Data | 2026-11-30, 21:18Z–22:10Z |
| Ferramenta | Claude Code, sessão na nuvem (thread de projeto do claude.ai), com leitura do GitHub pelo navegador integrado do aplicativo desktop |
| Modelo | `claude-opus-5-5` |
| Contexto | Sessão nova, iniciada pelo coordenador só para a auditoria. Não implementou, avaliou, integrou nem consolidou nenhum artefato auditado |
| Escopo | Avaliações, rastreabilidade, estado, paralelismo e entrega documental. Fora do escopo: homologação funcional e harness em clone limpo (Passos 21–22) |

Comandos de identificação e saídas: [evidence/01-identification.txt](audit-001/evidence/01-identification.txt).

## 2. Objetivo e escopo

Verificar, com evidência observável, se os artefatos e o processo atendem aos critérios obrigatórios do brief nas categorias **Especificação**, **Avaliação e estado** e **Paralelismo e entrega**, e registrar não conformidades. Nada do objeto auditado foi alterado: o único commit desta sessão adiciona `docs/audit/**`.

## 3. Ambiente e fontes

| Item | Valor |
|---|---|
| Ambiente | Linux (container efêmero), Git 2.43, Node.js 22.23.5 (scripts de governança do próprio repositório) |
| GitHub | Páginas públicas `pull/18/commits`, `pull/21/commits`, `actions` e `commit/<sha>/checks`, lidas pelo navegador integrado; `refs/pull/*/head` buscados por `git fetch`. A API REST do GitHub não estava disponível para esta sessão (HTTP 403 do proxy, conta não vinculada) |
| Fontes (hierarquia) | 1. [brief](../brief.md); 2. critérios do brief; 3. [requirements](../requirements.md); 4. [PRD](../PRD.md); 5. contratos `docs/features/*/contract.md`; 6. ADRs; 7. relatórios e evidências; 8. demais documentos |
| Relatórios lidos | 11 `EVAL-*` (FND, F01–F07, HML), [wave-04-evaluation-001](../development/evaluations/wave-04-evaluation-001.md), [XFV-001](../validation/cross-feature/evaluation-001.md), [DOC-REVIEW-001](../validation/documentation-review-001.md), [consolidação P19](../validation/documentation-consolidation.md) |

## 4. Inventário dos artefatos (8.1)

Todos verificados com `git ls-tree -r --name-only 5d74a47`.

| Artefato | Caminho | Obrigatório pelo brief | Existe na `main` | Situação |
|---|---|---|---|---|
| PRD (features, P/C, grafo, waves, critérios, fora de escopo) | `docs/PRD.md` | Sim | Sim | Conforme |
| Grafo de dependências | PRD §22, `docs/product/dependency-graph.md` | Sim (no PRD) | Sim | Conforme |
| Waves | PRD §23–§24 | Sim (no PRD) | Sim | Conforme |
| Spec, plano e contrato F01–F07 (21) | `docs/features/F0x-*/{spec,plan,contract}.md` | Sim | Sim (21/21) | Conforme |
| Spec, plano e contrato FND; contrato HML | `docs/features/FND-foundation/*`, `HML-homologation/contract.md` | Não (complementar) | Sim | Conforme |
| Relatórios de avaliação | `docs/features/*/evaluations/EVAL-*.md` (11) | Sim | Sim | Conforme |
| Evidências dos relatórios | `docs/features/*/evaluations/evidence/EVAL-*/` | Sim (por item) | Sim, exceto `.log` (NC-A04) | Parcial |
| Arquivo de estado | `project-state.json` | Sim | Sim | Conforme (NC-A03 em campos complementares) |
| AGENTS.md / CLAUDE.md | raiz | Sim / se houver | Sim / Sim (aponta para AGENTS.md) | Conforme |
| README | raiz | Sim | Sim | Seções completas; afirmação incorreta em §13 (NC-A02) |
| Harness (up, down, gates, seed) | `scripts/up.sh`, `down.sh`, `gates.sh`, `seed.sh` | Sim | Sim | Existência conforme; execução é do Passo 21 |
| PRs da wave paralela | #18, #21 | Sim | Mergeados (merge commits `1149585`, `3a3efe6`) | Mergeados; paralelismo não comprovado (NC-A01) |
| Validação integrada (P18) | `docs/validation/cross-feature/evaluation-001.md` | Não (complementar) | Sim | Conforme |
| Handoff de integração da F07 | `docs/features/F07-dashboard/handoff.md` | Não | **Não** | NC-A06 |
| Handoffs de bloqueio HO-F01-001, HO-F02-001 | branches locais `docs/f01-eval-blocked`, `docs/f02-blocked` | Não | **Não** (só no repositório local) | NC-A09 |

## 5. Auditoria do PRD (8.2)

O PRD define 7 features com ID (F01–F07) e uma entrega transversal FND (declarada como "não é feature", PRD §13.1). Fora de escopo em §8.

| Feature | ID | Provides | Consumes | Critérios individuais | Wave | Situação |
|---|---|---|---|---|---|---|
| Identidade | F01 | CAP-F01-001..005 | CAP-FND-* | AC-F01-001..009 (9) | W1 | Conforme |
| Eventos e vitrine | F02 | CAP-F02-001..005 | CAP-F01-001/002, CAP-FND-002/003 | AC-F02-001..016 (16) | W2 | Conforme |
| Compras e pagamentos | F03 | CAP-F03-001..005 | CAP-F01-*, CAP-F02-001/002 | AC-F03-001..020 (20) | W3 | Conforme |
| API de parceiros | F04 | CAP-F04-001 | CAP-F01-003, CAP-F02-001, CAP-F03-001..003 | AC-F04-001..016 (16) | W4 | Conforme |
| Check-in | F05 | CAP-F05-001/002 | CAP-F01-001/002, CAP-F02-003/005, CAP-F03-002 | AC-F05-001..013 (13) | W4 | Conforme |
| Cancelamento | F06 | CAP-F06-001/002 | CAP-F01-001/002, CAP-F02-003/005, CAP-F03-002/004 | AC-F06-001..011 (11) | W5 | Conforme |
| Painel | F07 | CAP-F07-001 | CAP-F01-001/002, CAP-F02-003/005, CAP-F03-003/005 | AC-F07-001..016 (16) | W6 | Conforme |

Total: **101** critérios individuais e **65** cross-feature (58 em §26.1–26.9 + 7 XAC-FND em §26.0).

## 6. Cobertura das regras R01–R13 (8.3)

Contagem pela citação literal `Rnn` na linha do critério no PRD (script: [evidence/trace.py.txt](audit-001/evidence/trace.py.txt), saída: [evidence/07-traceability-script-output.txt](audit-001/evidence/07-traceability-script-output.txt)). "Contrato" = contrato que mapeia os critérios; "Execução" = relatório mais recente com PASS; "Semântica" = o critério testa o conteúdo da regra.

| Regra | Feature responsável | Critérios do PRD (nº; exemplos) | Contratos | Cobertura |
|---|---|---|---|---|
| R01 | F02 | 5; AC-F02-002..006 | F02 | Documental, semântica (data passada, lotação ≥ 1, preço > 0), contratual e de execução |
| R02 | F02 | 5; AC-F02-001, 007, AC-F03-013, AC-F04-002, XAC-F02-F03-001 | F02, F03, F04 | Completa |
| R03 | F02, F03 | 4; AC-F02-010..012, AC-F03-014 | F02, F03 | Completa (XAC usam INV-008/INV-001, L-1/CHG-008) |
| R04 | F02 | 3; AC-F02-009, AC-F05-013, AC-F07-001 | F02, F05, F07 | Completa |
| R05 | F03 | 3; AC-F03-001, AC-F06-011, AC-F07-006 | F03, F06, F07 | Completa |
| R06 | F03 | 4; AC-F03-001, 002, 004, AC-F04-003 | F03, F04 | Completa |
| R07 | F03, F04 | 17; AC-F03-018 (30 × 5), AC-F04-010, XAC-M-005 (fluxo oficial, 2 rodadas), XAC-M-006 (vitrine × API) | F02, F03, F04, F07 | Completa: a concorrência real é exigida por AC-F03-018, XAC-M-005/006 e XAC-FND-F03-001 (não só compra individual) |
| R08 | F03 | 5; AC-F03-006..010 | F03 | Completa |
| R09 | F03 | 2; AC-F03-003, AC-F03-015 | F03, F04 | Completa |
| R10 | F05 | 20; AC-F05-001..008, 013; XAC-F03-F05-* | F05, F06 | Completa (as 5 mensagens e a precedência; uso único concorrente em AC-F05-009/XAC-F03-F05-005) |
| R11 | F06 | 23; AC-F06-001..009; XAC-F03-F06-*, XAC-F05-F06-* | F05, F06, F07 | Completa (≤ 10 s e respostas tardias em XAC-F03-F06-003..006) |
| R12 | F07 | 17; AC-F07-001..012; XAC-F03-F07-*, XAC-F06-F07-001 | F07 | Completa |
| R13 | F01, F02, F05–F07 | 20; AC-F01-006, AC-F02-013..015, AC-F05-010/011, AC-F06-008, AC-F07-013 | F01, F02, F03, F05, F06, F07 | Completa |

**13/13 regras** citadas em pelo menos um critério (exigência do brief). Observação L-1 (já registrada no XFV-001 e na proposta [CHG-008](../changes/CHG-008-xac-rule-citations.md)): a coluna "Regras" dos XAC não cita R03, R05, R06 e R08, que estão cobertas por critérios individuais. Não afeta a exigência do brief.

## 7. Provides e Consumes (8.4)

A matriz do PRD §21.1 tem 27 capacidades (6 FND + 21 de features), todas com provedor. Cada linha de consumo do §21.2 corresponde a uma dependência DEP-* e cita XAC.

| Capacidade (grupo) | Provedor | Consumidor | Interface | Critério | Contrato | Situação |
|---|---|---|---|---|---|---|
| CAP-FND-001..006 | FND | todas | esquema, `EventLocks`, `OccupancyQuery`, `TicketLifecycle`, `TicketQueries`, harness | XAC-FND-F0x-001 | F01..F07 | Conforme |
| CAP-F01-001/002 | F01 | F02, F03, F05, F06, F07 | `CurrentActor`, segurança por prefixo | XAC-F01-F0x-* | F02, F03, F05, F06, F07 | Conforme |
| CAP-F01-003 | F01 | F04 | `PartnerAuthenticator` | XAC-F01-F04-001 | F04 | Conforme |
| CAP-F02-001/002 | F02 | F03, F04 | `EventQueries`, `EventSnapshot` | XAC-F02-F03-*, XAC-F02-F04-001 | F03, F04 | Conforme |
| CAP-F02-003/005 | F02 | F05, F06, F07 | `findOwned`/`lockOwned*`, página de gestão | XAC-F02-F05/F06/F07-* | F05, F06, F07 | Conforme |
| CAP-F03-001..003 | F03 | F04 | `PurchaseService` único | XAC-F03-F04-*, XAC-M-005/006 | F04 | Conforme |
| CAP-F03-002/004 | F03 | F05, F06 | `TicketQueries`, worker condicional | XAC-F03-F05-*, XAC-F03-F06-* | F05, F06 | Conforme |
| CAP-F03-003/005 | F03 | F07 | ocupação, `price_cents` | XAC-F03-F07-* | F07 | Conforme |
| CAP-F05-002, CAP-F06-* | F05, F06 | F04, F07 (leitura) | colunas `checked_in`, `status` | XAC-F04-F05-*, XAC-F05-F07-001, XAC-F06-F07-001 | F05, F07 | Conforme (dependências de validação, não de código, PRD §21 nota) |

Sem capacidades órfãs, consumos sem provedor ou provides duplicados. A existência das interfaces no código foi verificada pelo XFV-001 (§5 daquele relatório) e não foi repetida aqui.

## 8. Grafo de dependências (8.5)

22 dependências de implementação (DEP-001..015 entre features; DEP-016..022 FND → F0x) e 9 de validação (VAL-001..009). Para cada uma, o script confirmou ao menos um XAC cujas features participantes incluem **as duas pontas** e que está mapeado em contrato de uma delas.

| Dependência | Origem → Destino | Critérios cross-feature | Contrato | Resultado |
|---|---|---|---|---|
| DEP-001 | F01 → F02 | XAC-F01-F02-001..003 | F02 | PASS |
| DEP-002 | F01 → F03 | XAC-F01-F03-001, 002 | F03 | PASS |
| DEP-003 | F02 → F03 | XAC-F02-F03-001..007 (6 citam DEP-003) | F03 | PASS |
| DEP-004 | F01 → F04 | XAC-F01-F04-001, XAC-M-001 | F04 | PASS |
| DEP-005 | F02 → F04 | XAC-F02-F04-001 | F04 | PASS |
| DEP-006 | F03 → F04 | XAC-F03-F04-001..005, XAC-M-001, 005, 006 | F04 | PASS |
| DEP-007 | F01 → F05 | XAC-F01-F05-001 | F05 | PASS |
| DEP-008 | F02 → F05 | XAC-F02-F05-001 | F05 | PASS |
| DEP-009 | F03 → F05 | XAC-F03-F05-001..005 | F05 | PASS |
| DEP-010 | F01 → F06 | XAC-F01-F06-001 | F06 | PASS |
| DEP-011 | F02 → F06 | XAC-F02-F06-001..004 | F06 | PASS |
| DEP-012 | F03 → F06 | XAC-F03-F06-001, 002, 006, XAC-M-002 | F06 | PASS |
| DEP-013 | F01 → F07 | XAC-F01-F07-001 | F07 | PASS |
| DEP-014 | F02 → F07 | XAC-F02-F07-001 | F07 | PASS |
| DEP-015 | F03 → F07 | XAC-F03-F07-001..003 | F07 | PASS |
| DEP-016..022 | FND → F01..F07 | XAC-FND-F01..F07-001 | F01..F07 | PASS (7/7) |
| VAL-001..009 | pares de validação | XAC-F02-F03-004/007, XAC-F04-F05-*, XAC-F03-F06-003..005, XAC-F04-F06-001, XAC-F05-F06-*, XAC-M-002..008 | F03..F07 | PASS (9/9) |

Ciclos: os pares F02×F03, F03×F06, F05×F06, F04×F05 e F06×F07 são relações comportamentais ou de leitura (PRD §22.6); não há ciclo de implementação (toda aresta DEP vai de wave menor para maior). O grafo é coerente com Provides/Consumes e com as waves.

## 9. Waves (8.6)

| Wave | Features | Dependências | Execução observada (Git) | Situação |
|---|---|---|---|---|
| W0 | FND | — | PR #6 (`6293b35`) | Conforme |
| W1 | F01 | W0 | PR #7 (`d3fbdcf`) | Conforme |
| W2 | F02 | W1 | PR #9 (`c6d1fd7`) | Conforme |
| W3 | F03 | W1, W2 | PRs #12/#13 (`a55a473`, tag `wave-3-done`) | Conforme |
| **W4 (paralela planejada)** | F04 ∥ F05 | W3 | F04: 8 commits 29/11 22:01–22:19Z, merge `1149585` 22:31Z. F05: 1º commit 29/11 23:58Z **sobre `452ce15`, que já contém o merge da F04**; último 30/11 10:16Z; merge `3a3efe6` | **Executada em sequência**: NC-A01 |
| W5 | F06 | W3 (técnico), W4 | PR #28 (`4e13171`), commits 30/11 15:23–15:48Z | Conforme (sequencial) |
| W6 | F07 | W3 (técnico), W5 | PR #31 (`a8c3c0f`), commits a partir de 30/11 16:58Z, base `e519f33` (F06 já integrada) | Conforme (sequencial) |

O planejamento não foi alterado retroativamente: PRD §23–§24 continuam descrevendo W4 como paralela, e o próprio projeto registra o desvio (BLK-006, EVAL-HML-001, README §13/§16).

## 10. Specs, planos e contratos (8.7)

| Feature | Spec | Plano | Contrato (itens) | Disponível na `main` |
|---|---|---|---|---|
| F01 | 224 linhas, 31 seções | 101 linhas, 9 tarefas | 152 linhas, CT-F01-001..011 | Sim |
| F02 | 249 / 31 | 96 / 10 | 169, CT-F02-001..014 | Sim |
| F03 | 286 / 31 | 99 / 12 | 227, CT-F03-001..022 | Sim |
| F04 | 263 / 31 | 96 / 9 | 224, CT-F04-001..021 | Sim |
| F05 | 237 / 31 | 96 / 9 | 151, CT-F05-001..012 | Sim |
| F06 | 221 / 31 | 94 / 9 | 213, CT-F06-001..019 | Sim |
| F07 | 197 / 31 | 93 / 8 | 184, CT-F07-001..017 | Sim |

**21/21** artefatos lógicos. Specs com decisões técnicas, planos com tarefas `TASK-F0x-*` em etapas, contratos com pré-requisitos de ambiente (§7–11), itens verificáveis por comando ou efeito observável (§12), evidências obrigatórias (§13) e mapeamentos AC→CT (§14) e XAC→CT (§15). Identificadores coerentes com a feature. Itens sem critério associado: só os complementares CT-F02-014 e CT-F06-017 (`Comp`), o que é permitido. Observação LOW: o índice [docs/features/README.md](../features/README.md) ainda rotula os contratos como "Rascunho 0.2.0" (NC-A08).

## 11. Critérios individuais (8.8)

Os 101 critérios individuais estão mapeados a pelo menos um item do contrato **da própria feature** (0 sem mapeamento, 0 mapeados só em contrato alheio). A verificação de conteúdo foi feita por amostragem nos itens de maior risco (R07, R08, R10, R11, R12), confirmando que o procedimento do item comprova o "Então" do critério:

| Feature | Critério PRD | Item do contrato | Verificação | Cobertura |
|---|---|---|---|---|
| F03 | AC-F03-018 (30 compras, lotação 5) | CT-F03-018 | rajada real + contagem no banco | Integral |
| F03 | AC-F03-006/008 (0001 ≤ 5 s; 0003 30–40 s) | CT-F03-006, 008 | medição `due−created` e leitura antes/depois, perfil padrão | Integral |
| F05 | AC-F05-009 (uso único concorrente) | CT-F05-008 | 10 chamadas simultâneas, 1 liberada, SQL `checked_in_at` | Integral |
| F06 | AC-F06-006 (≤ 10 s) | CT-F06-004 | 100 ingressos, amostras de 250 ms até +10 s | Integral |
| F07 | AC-F07-002..012 (indicadores) | CT-F07-002, 005, 010 | API × oráculo SQL × página | Integral |

Matriz completa critério → item: [Apêndice A](audit-001/traceability-matrix.md).

## 12. Critérios cross-feature (8.9)

**65/65** XAC mapeados em contrato de pelo menos uma das features participantes (58 em tabelas §15 dos contratos; os 7 XAC-FND em nota "Fundação (BRF-06)" de cada contrato: F01→CT-F01-006, F02→CT-F02-010, F03→CT-F03-018, F04→CT-F04-015, F05→CT-F05-008, F06→CT-F06-013, F07→CT-F07-016). Os critérios postergados (pendentes por dependência) foram absorvidos pelos contratos previstos: XAC-F04-F05-001/002 em CT-F05-012 e CT-F04-021 (IC-W4, PASS em EVAL-F05-002 e EVAL-F04-002); XAC-F05-F06-*, XAC-M-007 em F06; XAC-F05-F07-001, XAC-M-004 em F07. Nenhum critério desapareceu.

| Critério cross-feature (amostra) | Features | Contrato responsável | Item | Relatório | Evidência |
|---|---|---|---|---|---|
| XAC-M-005 (fluxo oficial 30 × 5, 2 rodadas) | F02, F03, F04 | F04 | CT-F04-019 | EVAL-F04-002 PASS; XFV-001 PASS | `S-7.28.json`: E4 e E5 `5 202 / 25 409`, painel 5/0 em 4,11 s e 4,37 s |
| XAC-M-006 (vitrine × API) | F02, F03, F04 | F04 | CT-F04-020 | EVAL-F04-002 PASS | 3 rodadas 15 + 15, 5 aceitas |
| XAC-F04-F05-001 | F04, F05 | F05 | CT-F05-012 | EVAL-F05-002 PASS | ingresso da API → check-in pela página |
| XAC-F03-F06-003/004 (tardias) | F03, F06 | F06 | CT-F06-011, 012 | EVAL-F06-001 PASS | `cancelled` mantido até +45 s, job `ignored_not_pending` |
| XAC-F06-F07-001 (estorno fora da receita) | F06, F07 | F07 | CT-F07-011 | EVAL-F07-001 PASS | 0/0/0/0/R$ 0,00/1 |

O XFV-001 (Passo 18) reexecutou os 65 XAC na `main` @ `a8c3c0f` (65/65 PASS) e é evidência **complementar**; o mapeamento obrigatório está nos contratos.

## 13. Matriz de rastreabilidade (8.10)

Matriz completa no [Apêndice A](audit-001/traceability-matrix.md): 101 critérios individuais e 65 cross-feature, com regra, feature, item, PR de implementação, relatório mais recente, veredito, evidência e SHA avaliado. **Todas as 168 linhas têm veredito PASS** no relatório mais recente da feature dona do item. Requisitos de engenharia (AC-ENG-*) ficam nos contratos FND e HML; os de homologação (CT-HML-001..004, 008..014) ainda são NOT_RUN por pertencerem ao momento HML.

## 14. Inventário dos relatórios (8.11)

| Feature | Relatório | Data (`evaluatedAt`) | SHA avaliado | Veredito geral | Commit de criação |
|---|---|---|---|---|---|
| FND | EVAL-FND-001-20261129 | 2026-11-29T11:47:24Z | `2dd9630` | APROVADA | `fbb5d75` |
| F01 | EVAL-F01-001-20261129 | 2026-11-29T15:05:10Z | `1863881` | APROVADA | `27b2d05` |
| F02 | EVAL-F02-001-20261129 | 2026-11-29T17:05:08Z | `0ba8a30` | APROVADA | `c5b13fd` |
| F03 | EVAL-F03-001-20261129 | 2026-11-29T21:05:30Z | `a366b93` (executado em `f8990e3`, mesmo código) | APROVADA | `14ae649` |
| F04 | EVAL-F04-001-20261129 | 2026-11-29T23:05:00Z | `33094de` | APROVADA_PARCIALMENTE (CT-F04-021 BLOCKED por momento) | `95dd684` |
| F04 | EVAL-F04-002-20261130 | 2026-11-30T12:06:00Z | `b00037f` (`main`, IC-W4) | APROVADA | `c229cf0` |
| F05 | EVAL-F05-001-20261130 | 2026-11-30T10:36:00Z | `12a191f` | APROVADA | `b2cffb7` |
| F05 | EVAL-F05-002-20261130 | 2026-11-30T12:06:00Z | `b00037f` (`main`, IC-W4) | APROVADA | `c229cf0` |
| F06 | EVAL-F06-001-20261130 | 2026-11-30T16:25:00Z | `f4735f8` | APROVADA | `6453d0e` |
| F07 | EVAL-F07-001-20261130 | 2026-11-30T19:50:00Z | `cf98056` | APROVADA | `019a0a1` |
| HML (IC-W4) | EVAL-HML-001-20261130 | 2026-11-30T12:06:00Z | `b00037f` | **REPROVADA** (CT-HML-005/006 FAIL, paralelismo) | `c229cf0` |
| W4 | wave-04-evaluation-001 | 2026-11-30 11:50–12:25Z | `b00037f` | CHANGES_REQUIRED (paralelismo) | `2316e50` |
| Integrada | XFV-001 (`evaluation-001.md`) | 2026-11-30 20:03–20:40Z | `a8c3c0f` | APROVADA | `fae8c63` |

Cada feature F01–F07 tem pelo menos um relatório. Nenhum relatório reprovado foi omitido. Não existe relatório formal de avaliação fora da `main` (as branches locais `docs/f01-eval-blocked` e `docs/f02-blocked` contêm só handoffs de bloqueio).

## 15. Independência dos avaliadores (8.12)

Fonte objetiva disponível: o trailer `Claude-Session` dos commits feitos em sessões na nuvem ([evidence/06-sessions-trailers.txt](audit-001/evidence/06-sessions-trailers.txt)). Sessões locais (Remote Control) não deixam trailer; para elas a evidência é o registro do próprio relatório.

| Feature | Implementador | Avaliador | Separação de contexto | Evidência | Resultado |
|---|---|---|---|---|---|
| FND | sessão não identificada no handoff | `local_e70ae51a…` | declarada (sessão nova, checkout no candidato) | EVAL-FND-001 §1 | PASS com limitação L-03 |
| F01 | "Claude Code (desktop, Remote Control)", sem ID | `bb6a7aa1…` | declarada, worktree `catraca-eval-f01`, porta 8102 | EVAL-F01-001 §1 | PASS com limitação L-03 |
| F02 | sessão sem ID | `cse_01F7PWCTvRyN…` | declarada, worktree `catraca-eval-f02`, porta 8103 | EVAL-F02-001 §1 | PASS com limitação L-03 |
| F03 | `session_01F7PWCUSQ2b…` (trailers de `851df98`, `fa9f368`, `a366b93`…) | `session_01F7PWCT6vjd…` | **objetiva**: sessões diferentes; a sessão do avaliador só tem o commit do relatório | trailers Git | PASS |
| F04 | "sessão A da W4", sem ID | 001: `session_01F7PWCQqeu5…`; 002: `local_53c6cfce…` | 001 **objetiva** (a sessão só commitou o relatório `95dd684`); 002 declarada | trailers; EVAL-F04-002 §1 | PASS |
| F05 | "sessão B da W4", sem ID | 001: `cse_01F7PWCTDJxf…`; 002: `local_53c6cfce…` | declarada, worktrees `catraca-eval-f05` e `catraca-eval-icw4-f05` | EVAL-F05-001/002 §1 | PASS com limitação L-03 |
| F06 | sessão sem ID | `local_a1666b2a…` | declarada, worktree `catraca-eval-f06` | EVAL-F06-001 §1 | PASS com limitação L-03 |
| F07 | sessão sem ID (a mesma registrou a integração da F06) | `session_01F7PWCR1G7G…` | **objetiva**: a sessão do avaliador só commitou o relatório `019a0a1` | trailers Git | PASS |

Em todos os relatórios o avaliador cita o contrato como referência, produz evidências próprias e declara não ter reaproveitado resultados do implementador; nenhum implementador declarou a própria feature aprovada (os handoffs de implementação dizem explicitamente "não é avaliação"). O mesmo modelo foi usado nos dois papéis, o que o brief permite. Não há contraindício de autoavaliação; a limitação é que, para 5 das 8 entregas, o ID da sessão do implementador não foi registrado, e a separação não pôde ser verificada de forma independente (NC-A05).

## 16. Metadados dos relatórios (8.13)

| Relatório | Data | SHA | Ferramenta | Modelo | Vereditos por item | Evidências por item | Resultado |
|---|---|---|---|---|---|---|---|
| EVAL-FND-001 | ✓ | ✓ completo | ✓ | ✓ | 14/14 | 14/14 | PASS |
| EVAL-F01-001 | ✓ | ✓ | ✓ | ✓ ("Claude Opus 5.5") | 11/11 | 11/11 | PASS |
| EVAL-F02-001 | ✓ | ✓ | ✓ | ✓ | 14/14 | 14/14 (logs de gates ausentes, NC-A04) | PASS |
| EVAL-F03-001 | ✓ | ✓ | ✓ | ✓ | 22/22 | 22/22 | PASS |
| EVAL-F04-001 | ✓ | ✓ | ✓ | ✓ | 21/21 | 20/21 (CT-F04-021 BLOCKED, sem execução) | PASS (como registro) |
| EVAL-F04-002 | ✓ | ✓ | ✓ | ✓ | 21/21 | 21/21 (link `gates-console.log` quebrado, NC-A04) | PASS |
| EVAL-F05-001 | ✓ | ✓ | ✓ | ✓ | 12/12 | 12/12 | PASS |
| EVAL-F05-002 | ✓ | ✓ | ✓ | ✓ | 12/12 | 12/12 | PASS |
| EVAL-F06-001 | ✓ | ✓ | ✓ | ✓ | 19/19 | 19/19 | PASS |
| EVAL-F07-001 | ✓ | ✓ | ✓ | ✓ | 17/17 | 17/17 (logs `s1`/`s2`/`ct008` ausentes; JSON e capturas presentes, NC-A04) | PASS |
| EVAL-HML-001 | ✓ | ✓ | ✓ | ✓ | 3 executados + 11 NOT_RUN | 3/3 executados | PASS (como registro) |

Complementares presentes em todos: branch, versão do contrato, ambiente, perfil do gateway, sessão do avaliador, `independentContext`.

## 17. Commits avaliados e relação temporal (8.14, 8.15, 8.26)

Saídas: [evidence/05-evaluated-commits.txt](audit-001/evidence/05-evaluated-commits.txt).

- Os 9 SHAs avaliados distintos são objetos `commit` existentes, ancestrais da `main` auditada (nenhum depende só de ref de PR).
- Em todos os relatórios o commit avaliado é **ancestral** do commit que criou o relatório, e a data do commit avaliado é anterior à do relatório. Nenhuma inversão temporal.
- O contrato de cada feature é idêntico entre o commit avaliado e `5d74a47` (`git diff` vazio): todos os relatórios mais recentes cobrem a versão vigente.
- Os commits que criaram relatórios alteram só `docs/**` e, em 7 casos, `project-state.json`: nenhum avaliador alterou código.
- Código entre o commit avaliado e a `main`: há mudanças posteriores (features seguintes) para FND–F06; elas foram exercitadas pelo XFV-001 em `a8c3c0f`, e `git diff a8c3c0f 5d74a47 -- backend frontend scripts tests docker-compose*.yml package.json` é **vazio**: o código da `main` auditada é o mesmo validado no Passo 18 e o mesmo do candidato da F07 (`cf98056`). Nenhuma regressão conhecida registrada.
- F03: avaliado em `f8990e3` com código idêntico a `a366b93` (diferença só em docs), explicado no relatório.

## 18. Cobertura dos itens e aprovação integral (8.16, 8.21, 8.22)

| Feature | Total de relatórios | Relatório mais recente | SHA avaliado | Itens no contrato | PASS | FAIL | BLOCKED | NOT_RUN | Ausentes | Tracking | Resultado |
|---|---:|---|---|---:|---:|---:|---:|---:|---:|---|---|
| F01 | 1 | EVAL-F01-001 | `1863881` | 11 | 11 | 0 | 0 | 0 | 0 | Coincide | PASS |
| F02 | 1 | EVAL-F02-001 | `0ba8a30` | 14 | 14 | 0 | 0 | 0 | 0 | Coincide | PASS |
| F03 | 1 | EVAL-F03-001 | `a366b93` | 22 | 22 | 0 | 0 | 0 | 0 | Coincide | PASS |
| F04 | 2 | EVAL-F04-002 | `b00037f` | 21 | 21 | 0 | 0 | 0 | 0 | Coincide | PASS |
| F05 | 2 | EVAL-F05-002 | `b00037f` | 12 | 12 | 0 | 0 | 0 | 0 | Coincide | PASS |
| F06 | 1 | EVAL-F06-001 | `f4735f8` | 19 | 19 | 0 | 0 | 0 | 0 | Coincide | PASS |
| F07 | 1 | EVAL-F07-001 | `cf98056` | 17 | 17 | 0 | 0 | 0 | 0 | Coincide | PASS |
| FND | 1 | EVAL-FND-001 | `2dd9630` | 14 | 14 | 0 | 0 | 0 | 0 | Coincide | PASS |

O "mais recente" foi determinado por `evaluatedAt`, pelo commit de criação e pelo campo `previousEvaluation`, não pelo nome. Nenhum item duplicado nem adicional. Ciclo implementar–avaliar–corrigir (8.25): só a F04 teve item não aprovado (CT-F04-021 BLOCKED por momento IC-W4); a correção do teste instável (PR #20, CHG-007) e a integração foram seguidas de nova avaliação completa EVAL-F04-002 com evidências próprias; EVAL-F04-001 foi preservado.

## 19. Evidências (8.17–8.20)

Verificação estrutural: todos os links Markdown dos relatórios resolvem para arquivos existentes, **exceto** `evidence/EVAL-F04-002/gates/gates-console.log`. Arquivos citados entre crases e não versionados (`.gitignore` exclui `*.log`): EVAL-F02-001 (3 logs de gates), EVAL-F07-001 (`s1.log`, `s2.log`, `ct008.log`) e XFV-001 (`logs/http.log`). Todos os itens afetados têm outra evidência versionada (JSON de resultados, capturas, `summary.json`), então nenhum item fica sem evidência, mas a rastreabilidade é menor (NC-A04).

| Relatório | Item | Evidência | Adequação | Limitação | Resultado |
|---|---|---|---|---|---|
| EVAL-F03-001 | CT-F03-018 (R07) | rajadas reais na API, contagem no banco | Adequada: concorrência real, sem mock, 202/409 contados, estado persistido verificado | — | PASS |
| EVAL-F04-002 / XFV-001 | CT-F04-019 / XAC-M-005 | 2 eventos novos, `5 202 / 25 409`, painel 5/0 em ≤ 10 s | Adequada ao cenário oficial | Prova definitiva é do Passo 22 | PASS |
| EVAL-F04-002 | CT-F04-020 (vitrine × API) | rodadas 15 + 15 com barreira | Adequada: canais compartilham a capacidade | — | PASS |
| EVAL-F03-001 | CT-F03-006..010 (tempos) | `due−created`, instante observado, perfil padrão sem `test` | Adequada: distingue configuração padrão (2–4 s, 30–40 s) e acelerada (só `application-test.yml`) | — | PASS |
| EVAL-F06-001 | CT-F06-004, 011, 012, 014 | amostras de 250 ms até +10 s; observação a +45 s | Adequada: instante inicial, prazo e estado antes/depois | — | PASS |
| EVAL-F05-002 | CT-F05-008 (uso único) | 5 × 10 chamadas simultâneas + SQL | Adequada (não depende só de captura de tela) | — | PASS |
| EVAL-F07-001 | CT-F07-002..016 | `s1/s2-results.json`, capturas, SQL | Adequada | logs brutos citados não versionados | PASS com limitação |
| EVAL-F02-001 | gates no candidato | `summary.json` com GATE-15 FAIL explicado (estado anterior à conciliação; gates 15/15 na `main` `c6d1fd7`) | Adequada, falha não ocultada | logs não versionados | PASS |

Vereditos: nenhum item com resultado incompatível marcado PASS, nenhum BLOCKED tratado como aprovado (EVAL-F04-001 sai APROVADA_PARCIALMENTE e o estado só foi para `COMPLETED` após EVAL-F04-002). O EVAL-HML-001 reprova corretamente o paralelismo.

## 20. Imutabilidade (8.23, 8.24)

Procedimento do brief para cada relatório, com `--all` e `--follow` ([evidence/03-immutability.txt](audit-001/evidence/03-immutability.txt)). Histórico completo (clone não raso).

| Feature | Relatório | Commit de criação | Commits posteriores que alteram o arquivo | Resultado |
|---|---|---|---:|---|
| FND | EVAL-FND-001-20261129.md | `fbb5d75` 2026-11-29 08:49:07 -0300 | 0 | PASS |
| F01 | EVAL-F01-001-20261129.md | `27b2d05` 2026-11-29 12:06:20 -0300 | 0 | PASS |
| F02 | EVAL-F02-001-20261129.md | `c5b13fd` 2026-11-29 14:06:31 -0300 | 0 | PASS |
| F03 | EVAL-F03-001-20261129.md | `14ae649` 2026-11-29 21:42:58 +0000 | 0 | PASS |
| F04 | EVAL-F04-001-20261129.md | `95dd684` 2026-11-29 23:05:33 +0000 | 0 | PASS |
| F04 | EVAL-F04-002-20261130.md | `c229cf0` 2026-11-30 09:10:49 -0300 | 0 | PASS |
| F05 | EVAL-F05-001-20261130.md | `b2cffb7` 2026-11-30 07:38:55 -0300 | 0 | PASS |
| F05 | EVAL-F05-002-20261130.md | `c229cf0` 2026-11-30 09:10:49 -0300 | 0 | PASS |
| F06 | EVAL-F06-001-20261130.md | `6453d0e` 2026-11-30 13:23:32 -0300 | 0 | PASS |
| F07 | EVAL-F07-001-20261130.md | `019a0a1` 2026-11-30 19:47:02 +0000 | 0 | PASS |
| HML | EVAL-HML-001-20261130.md | `c229cf0` 2026-11-30 09:10:49 -0300 | 0 | PASS |
| W4 | wave-04-evaluation-001.md | `2316e50` 2026-11-30 09:22:44 -0300 | 0 | PASS |
| XFV | cross-feature/evaluation-001.md | `fae8c63` 2026-11-30 20:33:09 +0000 | 0 | PASS |
| P19.2 | documentation-review-001.md | `ffd72fa` 2026-11-30 21:16:39 +0000 | 0 | PASS |

`check-report-immutability.mjs` (GATE-15): "OK 1320 arquivo(s) protegido(s) íntegro(s)", código 0. Nenhuma alteração, renomeação ou remoção de relatório ou evidência na `main`. Única ocorrência fora dos relatórios: o **pedido** de avaliação `REQ-F03-20261129-799f5a0.md` foi renomeado para `…-a366b93.md` em `f8990e3`, antes da avaliação (NC-A09, LOW; não é relatório).

## 21. Project State (8.27)

Saídas: [evidence/04-project-state.txt](audit-001/evidence/04-project-state.txt).

| Feature | Status registrado | Último relatório registrado | Último relatório real | Veredito | Conformidade |
|---|---|---|---|---|---|
| FND | COMPLETED | EVAL-FND-001 | EVAL-FND-001 | APROVADA | Status e caminho corretos; `notes` desatualizadas ("Nenhuma avaliação independente da FND foi feita") |
| F01 | COMPLETED | EVAL-F01-001 | EVAL-F01-001 | APROVADA | Corretos; `notes` desatualizadas (DoR não atendida) |
| F02 | COMPLETED | EVAL-F02-001 | EVAL-F02-001 | APROVADA | Conforme |
| F03 | COMPLETED | EVAL-F03-001 | EVAL-F03-001 | APROVADA | Conforme |
| F04 | COMPLETED | EVAL-F04-002 | EVAL-F04-002 | APROVADA | Corretos; `notes` ainda dizem "aguarda avaliação do IC-W4" |
| F05 | COMPLETED | EVAL-F05-002 | EVAL-F05-002 | APROVADA | Corretos; idem F04 |
| F06 | COMPLETED | EVAL-F06-001 | EVAL-F06-001 | APROVADA | Conforme |
| F07 | COMPLETED (PR #31, `a8c3c0f`) | EVAL-F07-001 | EVAL-F07-001 | APROVADA | Conforme (a pendência `AWAITING_INTEGRATION` foi resolvida pelo PR #33) |

`validate-state.mjs --summary`: 8 features válidas, código 0. Sem duplicatas, sem caminhos quebrados. **Critério do brief atendido** (todas `COMPLETED`, caminho do relatório mais recente existente). Inconsistências de governança (NC-A03): checkpoint `IC-W4` continua `IN_PROGRESS` e sua evidência não cita EVAL-HML-001, EVAL-F04-002, EVAL-F05-002 nem wave-04-evaluation-001, embora a avaliação do checkpoint já exista (REPROVADA pelo paralelismo); `notes` desatualizadas acima. `validate-state.mjs --final` falha por IC-W4, HML e BLK-003/BLK-006 abertos, o que é coerente com a realidade (a entrega não está pronta).

## 22. Paralelismo (8.28–8.31)

Fonte: lista de commits dos PRs no GitHub (páginas `pull/18/commits` e `pull/21/commits`: 8 e 7 commits, estado **Merged**, base `main`, origem `feature/F04-partner-api` e `feature/F05-check-in`), conferida com os objetos Git `merge^1..merge^2` dos merge commits ([evidence/02-parallelism-git.txt](audit-001/evidence/02-parallelism-git.txt)). Campo temporal: data do **committer**, normalizada para UTC (a data do autor é idêntica em todos os 15 commits). Merge sem squash: os 15 commits estão no histórico da `main`.

| Feature | PR | Primeiro commit | Data inicial (UTC) | Último commit | Data final (UTC) |
|---|---|---|---|---|---|
| F04 | [#18](https://github.com/igorblopes/desafio-catraca/pull/18) | `7a2ff75` (pai `b354484`) | 2026-11-29T22:01:23Z | `78d5cd3` | 2026-11-29T22:19:25Z |
| F05 | [#21](https://github.com/igorblopes/desafio-catraca/pull/21) | `0f88384` (pai `452ce15`, que contém o merge `1149585` da F04) | 2026-11-29T23:58:23Z | `b98a07b` | 2026-11-30T10:16:28Z |

| Par de features | Condição 1 `primeiro(F04) < último(F05)` | Condição 2 `primeiro(F05) < último(F04)` | Sobreposição comprovada |
|---|---|---|---|
| F04 × F05 | 22:01:23Z < 10:16:28Z (+1 dia): **verdadeira** | 23:58:23Z < 22:19:25Z: **falsa** | **Não** |

Outras waves: W5 (F06, PR #28, commits 15:23–15:48Z de 30/11) e W6 (F07, commits a partir de 16:58Z de 30/11, base com F06 já integrada) têm uma feature cada e não se sobrepõem. **Não há nenhuma wave de duas ou mais features com sobreposição comprovada.**

Branches separadas: sim (`feature/F04-partner-api`, `feature/F05-check-in`, worktrees `catraca-f04` e `catraca-f05` ainda listados no repositório local). Não há sinal de manipulação: commits com um único pai, autor = committer, datas coerentes com os merges, nenhum commit vazio. A F05 começou depois de a F04 estar integrada (merge às 22:31:52Z), o que contradiz README §13 e as-built §21 (NC-A02).

## 23. README (8.32)

| Informação | Existe | Correta | Referência |
|---|---|---|---|
| Pré-requisitos | Sim | Sim (Node "≥ 24" vs gates executados com Node 22 na nuvem: DOC-REVIEW NC-02) | §2 |
| Comando de subida | Sim | Sim (`./scripts/up.sh`) | §3 |
| Comando de encerramento | Sim | Sim (`./scripts/down.sh`) | §7 |
| Comando de gates | Sim | Sim (`./scripts/gates.sh`) | §6 |
| Endereço web / API | Sim | Sim (`http://localhost:8080`) | §4 |
| Credenciais organizador A, B, participante | Sim | Coerentes com a seed (não executado) | §5 |
| Chave de parceiro | Sim | Idem | §5 |
| PRD, specs, planos, contratos, relatórios | Sim | Links resolvem | §12 |
| Project State / AGENTS.md | Sim | Sim | §12 |
| Links dos PRs da wave paralela | Sim | Sim (#18, #21) | §13 |
| Stack e justificativas | Sim | Sim | §10, §11.1 |
| Estratégia da R07 | Sim | Sim | §11.2 |
| Gateway assíncrono | Sim | Sim | §8, §11.3 |
| Isolamento das avaliações | Sim | Sim | §11.4 |

Todas as seções exigidas existem. **Afirmação incorreta** em §13: "ambas a partir do mesmo commit da `main` (tag `wave-3-done`, `a55a473`) … F04 primeiro e F05 depois (sem conflito)". No Git, a F04 partiu de `b354484` (docs sobre `a55a473`) e a F05 de `452ce15`, que já contém a F04. A mesma afirmação está em [as-built §21](../architecture/as-built.md) (linhas 581 e 585). A DOC-REVIEW-001 já registrou isso como NC-01 obrigatória; o PR #35 mergeou o relatório da revisão, mas a correção não foi feita (NC-A02).

## 24. AGENTS.md (8.33)

Na raiz; contém comandos de subir, derrubar, gates, estado, imutabilidade e paralelismo (§9), regras e invariantes (§10–§11), mapa dos artefatos (§8), protocolos de cada papel e o arquivo de estado (§14–§19). `CLAUDE.md` importa o `AGENTS.md` (`@AGENTS.md`). §18 descreve corretamente que o paralelismo não foi comprovado. Observação LOW já registrada na DOC-REVIEW-001 (NC-05): §11.2 ainda cita as implementações provisórias `DenyAll*`. **PASS.**

## 25. Disponibilidade na `main` (8.34)

Código, harness, seed, AGENTS.md, README, PRD, specs, planos, contratos, relatórios e estado estão em `5d74a47`. Fora da `main`: logs de evidência (`*.log`, NC-A04), handoffs de bloqueio de F01/F02 (só no repositório local; o link de HO-F02-002 para `blob/docs/f02-blocked/...` aponta para branch que não existe no GitHub, NC-A09), handoff de integração da F07 (inexistente, NC-A06).

## 26. Validação integrada e quality gates (8.35, 8.36)

- XFV-001: SHA `a8c3c0f`, 65/65 XAC PASS, 22/22 DEP, 9/9 VAL, gates 17/17 (execução `20261130t201116z-327db6`). Nenhum XAC obrigatório pendente. O código não mudou de `a8c3c0f` até `5d74a47`. Não substitui os relatórios individuais nem homologa o produto.
- Gates: comando oficial `./scripts/gates.sh` idêntico no README §6, AGENTS.md §9 e na CI (`.github/workflows/ci.yml`). **NOT_RUN pelo auditor** nesta sessão (execução em clone limpo é do Passo 21). Observado no GitHub Actions: a CI `quality gates (full)` da `main` passou em `9158041` e `303ed11`; em `5d74a47` estava em execução no momento desta auditoria (resultado não registrado aqui). Histórico: CI vermelha em `a8c3c0f` (PR #31) e em `3a3efe6`, `ebaac11`, `f1c4cdd`, `30c4bdc`; a `main` não tem proteção (BLK-003) (NC-A07).

## 27. Métricas (8.38)

| Métrica | Numerador | Denominador | Percentual | Resultado |
|---|---:|---:|---:|---|
| Regras citadas em critérios | 13 | 13 | 100% | PASS |
| Critérios individuais integralmente mapeados (contrato da própria feature) | 101 | 101 | 100% | PASS |
| Critérios cross-feature mapeados em contrato de feature participante | 65 | 65 | 100% | PASS |
| Dependências de implementação com XAC das duas pontas | 22 | 22 | 100% | PASS |
| Dependências de validação com XAC | 9 | 9 | 100% | PASS (complementar) |
| Features com relatório independente verificável | 7 | 7 | 100% | PASS |
| Features com último relatório integralmente aprovado | 7 | 7 | 100% | PASS |
| Relatórios com imutabilidade comprovada | 14 | 14 | 100% | PASS |
| Features com status e referência corretos no estado | 7 | 7 | 100% | PASS |
| Features com `notes` coerentes com a realidade | 4 | 7 | 57% | Complementar (NC-A03; F01, F04, F05 desatualizadas; FND também, fora do denominador) |
| Separação implementador × avaliador verificável objetivamente | 3 | 8 | 38% | Limitação (NC-A05) |
| Waves com ≥ 2 features e sobreposição comprovada | 0 | 1 | 0% | **FAIL** |
| Condições temporais satisfeitas na W4 | 1 | 2 | 50% | **FAIL** |

Cobertura documental, de execução e aprovação foram medidas separadamente; percentuais não compensam o FAIL do paralelismo.

## 28. Não conformidades (8.37)

| ID | Categoria | Critério obrigatório afetado | Artefato / feature / commit | Esperado | Observado | Evidência | Severidade | Responsável sugerido | Ação corretiva | Reavaliação |
|---|---|---|---|---|---|---|---|---|---|---|
| **NC-A01** | Paralelismo | "Paralelismo e entrega": wave em paralelo; 1º commit de cada PR anterior ao último dos outros | PRs #18 e #21; `0f88384`, `78d5cd3` | `primeiro(F05) < último(F04)` | 23:58:23Z ≥ 22:19:25Z; F05 partiu de `452ce15` (com F04) | §22; evidence/02; EVAL-HML-001; BLK-006 | **HIGH** (obrigatório não atendido; não corrigível retroativamente) | Mantenedor (decisão via CHG) | Não manipular datas nem criar commits. Opções legítimas: (a) planejar e executar **prospectivamente** uma nova wave genuinamente paralela com trabalho real, registrada em CHG antes de começar, com PRs próprios; (b) entregar com a não conformidade registrada. A violação histórica da W4 permanece em qualquer caso | Nova avaliação HML (`EVAL-HML-002`) e nova auditoria |
| **NC-A02** | Documentação | README completo e correto; coerência da entrega | `README.md` §13; `docs/architecture/as-built.md` §21 (l. 581, 585) | Descrever a base real de cada branch | Afirma base comum `a55a473` e integração "sem conflito"/"fast-forward" | §23; `git log -1 --format=%P 0f88384` = `452ce15` | MEDIUM (correção documental **obrigatória**, = DOC-REVIEW NC-01) | Consolidador de docs | Corrigir o texto em nova branch `docs/…` (sem tocar relatórios) | DOC-REVIEW-002 |
| **NC-A03** | Estado | "Arquivo de estado bate com a realidade" (governança) | `project-state.json` checkpoint `IC-W4`; `notes` de FND, F01, F04, F05 | IC-W4 refletindo EVAL-HML-001 (REPROVADA) e EVAL-F04/F05-002; notas atuais | IC-W4 `IN_PROGRESS` sem citar os relatórios; notas obsoletas | §21; evidence/04 | MEDIUM | Integrador (`state.mjs`) | Atualizar checkpoint e notas por `state.mjs`, sem marcar IC-W4 `PASSED` enquanto CT-HML-005/006 estiverem FAIL | Não (validar com `validate-state.mjs`) |
| **NC-A04** | Evidências | Veredito por item "com evidência" | EVAL-F02-001, EVAL-F04-002, EVAL-F07-001, XFV-001 | Evidência citada versionada | `.log` citados ausentes (`.gitignore *.log`); 1 link quebrado | §19 | MEDIUM | Avaliadores futuros / governança | Relatórios são imutáveis: não editar. Para novas avaliações, versionar logs como `.txt` sanitizado; opcionalmente publicar um artefato novo que indique onde estão os logs, se preservados | Não (outras evidências cobrem os itens) |
| **NC-A05** | Independência | "Agente com contexto separado do implementador" | handoffs de implementação de FND, F01, F02, F04–F07 | ID da sessão do implementador registrado | Só ferramenta/modelo; separação verificável objetivamente em 3/8 | §15 | LOW | Governança | Registrar ID da sessão do implementador nos próximos handoffs | Não |
| **NC-A06** | Rastreabilidade | — (complementar) | F07: `handoff.md` ausente; integrada pelo PR #31 de branch de avaliação | Handoff de integração e explicação do PR | Ausentes (README §12 diz "pendente") | §25; DOC-REVIEW NC-06 | LOW | Integrador | Criar `docs/features/F07-dashboard/handoff.md` e explicar o PR #31 | Não |
| **NC-A07** | Gates / governança | "Gates passam na `main`" (final, Passo 21) | CI da `main`; BLK-003 | `main` sempre verde e protegida | Merges com CI vermelha (`a8c3c0f` e outros); sem proteção | §26 | LOW | Mantenedor | Configurar proteção da `main`; confirmar CI verde em `5d74a47` | Passo 21 |
| **NC-A08** | Documentação | — | `docs/features/README.md`; coluna "Regras" dos XAC | Contratos com status final; XAC citando R03/R05/R06/R08 | "Rascunho 0.2.0"; CHG-008 proposto | §6, §10 | LOW | Mantenedor | Decidir CHG-008; atualizar rótulos | Não |
| **NC-A09** | Gestão de configuração | — | `REQ-F03-…-799f5a0` renomeado em `f8990e3`; HO-F01-001/HO-F02-001 só em branches locais; link quebrado em HO-F02-002 | Pedidos não renomeados; handoffs no repositório entregue | Ver §20, §25 | evidence/03 | LOW | Mantenedor | Publicar os handoffs de bloqueio na `main` (arquivos novos) ou registrar sua ausência | Não |

Pendências da DOC-REVIEW-001 ainda abertas na `main` (NC-02..08) continuam válidas e não foram duplicadas aqui, exceto onde indicado.

## 29. Impedimentos

| ID | Descrição | Efeito |
|---|---|---|
| IMP-A01 | API REST do GitHub indisponível nesta sessão (HTTP 403 do proxy; conta GitHub não vinculada) | Contornado: listas de commits lidas nas páginas públicas dos PRs e conferidas com os objetos Git dos merges (sem squash, conjuntos idênticos: 8 e 7 commits). Nenhuma verificação ficou bloqueada |
| IMP-A02 | Sessões locais (Remote Control) não deixam registro verificável fora do relatório | Independência de 5/8 entregas só declarada (L-03) |

## 30. Limitações

- L-01: quality gates **não executados** pelo auditor; resultado da CI em `5d74a47` não estava disponível no momento do registro.
- L-02: credenciais, endereços e comandos do README foram conferidos contra o código e a documentação, não executados (Passo 21).
- L-03: independência dos avaliadores verificada objetivamente só para F03, F04 (EVAL-F04-001) e F07.
- L-04: evidências revisadas por inspeção estrutural completa (links, presença, itens × contrato) e por amostragem de conteúdo nos itens de R07, R08, R10, R11 e R12; não houve reexecução.
- L-05: a cobertura semântica de cada um dos 166 critérios foi avaliada por amostragem; a cobertura contratual foi verificada integralmente por script.

## 31. Resultados consolidados (8.39)

| Categoria | PASS | FAIL | BLOCKED | NOT_RUN |
|---|---:|---:|---:|---:|
| Especificação (11 verificações do §7.1) | 11 | 0 | 0 | 0 |
| Rastreabilidade (AC, XAC, DEP, matriz) | 4 | 0 | 0 | 0 |
| Avaliação independente (relatório por feature, metadados, separação, último aprovado) | 4 | 0 | 0 | 0 |
| Evidências (por item, adequação, concorrência, tempos) | 4 | 0 | 0 | 0 |
| Histórico Git (imutabilidade, SHAs, ordem temporal) | 3 | 0 | 0 | 0 |
| Project State (critério do brief) | 1 | 0 | 0 | 0 |
| Paralelismo (wave real, branches, commits disponíveis, sobreposição, PRs mergeados, README, sem manipulação) | 5 | **2** | 0 | 0 |
| README (seções exigidas) | 1 | 0 | 0 | 0 |
| AGENTS.md | 1 | 0 | 0 | 0 |
| Disponibilidade dos artefatos na `main` | 1 | 0 | 0 | 0 |
| Quality gates | 0 | 0 | 0 | 1 |

Os 2 FAIL de paralelismo são "implementadas ao mesmo tempo" e "primeiro commit de cada PR anterior ao último dos outros". NC-A02..A09 não reprovam critérios do brief isoladamente, mas NC-A02 é correção documental obrigatória.

## 32. Veredito final

**AUDITORIA REPROVADA — CORREÇÕES NECESSÁRIAS.**

- **Conformidades principais:** PRD com 7 features, Provides/Consumes, grafo, waves e fora de escopo; R01–R13 13/13; 101/101 critérios individuais e 65/65 cross-feature mapeados em contrato; 22/22 dependências com XAC; 21/21 spec/plano/contrato; cada feature com relatório independente datado, com commit, ferramenta, modelo e veredito por item; último relatório de cada feature 100% PASS sobre o contrato vigente; 14/14 relatórios em um único commit; estado com todas as features `COMPLETED` e caminhos existentes; PRs #18 e #21 mergeados e listados no README.
- **Não conformidade que impede a aprovação:** NC-A01 (paralelismo não comprovado, requisito obrigatório do brief).
- **Correção documental obrigatória:** NC-A02.
- O produto **não** está homologado; esta auditoria não substitui os Passos 21–22.

## 33. Próximas ações

1. Mantenedor decide o tratamento de NC-A01/BLK-006 por CHG (nova wave paralela prospectiva com trabalho real, ou entrega com a não conformidade registrada). Nada de alterar datas, commits ou branches da W4.
2. Corrigir NC-A02 (README §13, as-built §21) e as NCs da DOC-REVIEW-001 em branch `docs/…`; revisão independente DOC-REVIEW-002.
3. Integrador atualiza o estado (NC-A03) por `state.mjs` e cria o handoff da F07 (NC-A06).
4. Confirmar CI verde em `5d74a47` e configurar a proteção da `main` (NC-A07, BLK-003).
5. Nova auditoria independente (`audit-002`) depois das correções; só então o Passo 21.

Handoff: [HO-AUDIT-001-handoff.md](HO-AUDIT-001-handoff.md).
