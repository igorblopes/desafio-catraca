# Catraca — Matriz de estratégia de testes por feature

> Guia para os agentes implementadores: **que teste escrever para cada item de contrato, de que tipo, em qual gate ele vai rodar e quando**. Gerada a partir do [PRD](../PRD.md) (§25 critérios individuais, §26 cross-feature) e dos contratos em [`docs/features/*/contract.md`](../features/README.md); identificadores, regras, momentos e atribuições preservados. Convenções e ferramentas: [testing-guide.md](testing-guide.md). Gates: [quality-gates.md](quality-gates.md).

| Campo | Valor |
|---|---|
| Versão | 0.1.0 (Passo 07, 2026-11-29) |
| Situação | Planejamento. **Nenhum cenário de negócio foi executado**: nenhuma feature está implementada. |
| Fontes | PRD 0.1.x e contratos 0.1.x do Passo 04 (brief original indisponível; literais marcados PENDENTE lá continuam pendentes) |

## 1. Estados

| Estado | Significado | Quem muda |
|---|---|---|
| `PLANNED` | teste definido, ainda não escrito | — |
| `IMPLEMENTED` | teste escrito e rodando nos gates no branch da feature | implementador |
| `VERIFIED` | executado pelo **avaliador independente** num commit identificado, com evidência no relatório `EVAL-*` | avaliador |
| `BLOCKED` | não pode executar ainda (feature dependente não integrada, impedimento) | implementador/avaliador |

Nenhum cenário pode ser `VERIFIED` sem execução real; critério cross-feature só sai de `BLOCKED/PLANNED` com as features **reais integradas** (PRD §26). Esta matriz não substitui o arquivo de estado do projeto (Passo 08).

## 2. Como usar

1. Ache os itens `CT-*` da sua feature na §4.2.
2. Escreva o teste com o ID no nome (`@DisplayName("[CT-F04-003] ...")`).
3. Use a evidência planejada para escolher o nível: `UT` → `*Test` (GATE-04); `IT`/`CT` → `*IT` com `@IntegrationTest` (GATE-06); `ARCH` → tag `architecture` (GATE-05); `E2E` → `tests/e2e/specs` (GATE-13); `CONC`/`ASYNC` → `*IT` + gate novo criado pela F03/F04 (quality-gates.md §2.1); `INSP` → inspeção do avaliador.
4. Itens marcados *tempo oficial* não podem ser comprovados com o perfil `test` (atrasos reduzidos).
5. Atualize o estado no PR (`IMPLEMENTED`) e deixe `VERIFIED` para o avaliador.

## 3. Validações prioritárias por feature

| Feature | Validações prioritárias | Riscos que os testes precisam pegar | Infra já disponível |
|---|---|---|---|
| FND — Fundação | esquema e constraints, matriz de transições, lock do evento, `TicketLifecycle`, `SecurityConfig` por prefixo, seed, harness | transição proibida aceita; lock fora de `events` | `@IntegrationTest`, `db-test`, ArchUnit, `ConcurrentExecution` |
| F01 — Identidade | cadastro, login, logout, autorização por papel, chave de parceiro, seed idempotente | IDOR, sessão que sobrevive ao logout | idem + E2E |
| F02 — Eventos | validação, publicação, vitrine, propriedade, lotação e preço | organizador vendo evento alheio; redução de lotação abaixo da ocupação | idem |
| F03 — Compras | transação da compra, concorrência, estados, gateway assíncrono, tempos oficiais | overbooking (R07); resposta tardia; preço histórico | `ConcurrentExecution`, perfil `test`; Awaitility entra aqui |
| F04 — API de parceiros | contrato HTTP literal, autenticação, códigos de erro e precedência, concorrência pela API | chave extra no JSON; precedência errada; 30 × 5 | `http-burst.mjs`, IT com HTTP real |
| F05 — Check-in | precedência das 5 situações, uso único, isolamento por evento | entrada dupla (INV-010); check-in em evento cancelado | `ConcurrentExecution` |
| F06 — Cancelamento | transação única, estornos, respostas tardias, prazo de 10 s | ingresso reativado; check-in após cancelamento | idem + E2E |
| F07 — Painel | agregações, receita histórica, consistência após cancelamento | estornado contado como receita (R12) | IT, E2E |

## 4. Matriz por feature

> Tabelas extraídas por script dos contratos (§12 e §14 de cada um) e do PRD (§25, §26) em 2026-11-29. Se um contrato mudar (gestão de alterações, [features/README §7](../features/README.md)), regenere/atualize esta seção no mesmo PR.

### 4.1 Resumo por feature

| Feature | Wave | Itens de contrato | Por tipo de evidência planejada | Gates que vão executá-los | Estado |
|---|---|---|---|---|---|
| FND — Fundação | W0 | 14 | IT 12, UT 2, INSP 2 | GATE-04, GATE-06, avaliador | PLANNED |
| F01 — Identidade | W1 | 11 | IT 11, E2E 3 | GATE-06, GATE-13 | PLANNED |
| F02 — Eventos | W2 | 14 | IT 12, E2E 7, UT 3, INSP 1 | GATE-04, GATE-06, GATE-13, avaliador | PLANNED |
| F03 — Compras e pagamentos | W3 | 22 | IT 12, ASYNC 10, E2E 6, CONC 2, INSP 1 | GATE-06, GATE-13, CONC*, ASYNC*, avaliador | PLANNED |
| F04 — API de parceiros | W4 | 21 | CT 18, IT 3, E2E 2, CONC 2, ARCH 1, INSP 1, ASYNC 1 | GATE-05, GATE-06, GATE-13, CONC*, ASYNC*, avaliador | PLANNED |
| F05 — Check-in | W4 | 12 | IT 8, UT 6, E2E 5, CONC 1, CT 1 | GATE-04, GATE-06, GATE-13, CONC* | PLANNED |
| F06 — Cancelamento | W5 | 19 | IT 13, E2E 5, CONC 3, ASYNC 2, CT 1 | GATE-06, GATE-13, CONC*, ASYNC* | PLANNED |
| F07 — Painel | W6 | 17 | IT 13, E2E 7, CT 2, UT 1, ARCH 1, INSP 1, CONC 1 | GATE-04, GATE-05, GATE-06, GATE-13, CONC*, avaliador | PLANNED |
| HML — Homologação | HML | 14 | INSP 11, IT 3, ASYNC 1 | GATE-06, ASYNC*, avaliador | PLANNED |

Total: **144 itens de contrato**, 101 critérios individuais de feature, 6 AC-FND, 26 AC-ENG e 58 critérios cross-feature do PRD. Estado de todos: **PLANNED** (nenhum foi executado; nenhuma feature foi implementada).

### 4.2 Matriz por item de contrato

Legenda: **Gate futuro** = gate que passará a executar o teste quando ele existir (`CONC*`/`ASYNC*` = gates de concorrência e assíncrono ainda não implementados, ver [quality-gates.md §11](quality-gates.md#11-evolução-por-feature)); **Infra** = situação da infraestrutura de teste necessária hoje.

#### FND — Fundação (W0)

| Item | Título | Regras | Requisitos/INV | Critério individual | Cross-feature | Tipo | Evidência planejada | Gate futuro | Infra | Momento | Estado |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CT-FND-001 | Esquema e restrições | R07, R12 | — | AC-FND-001 | — | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W0 | PLANNED |
| CT-FND-002 | Matriz de transições de ingresso | R10, R11 | — | AC-FND-002 | — | integração | UT, IT | GATE-04, GATE-06 | pronta; pronta (db-test, @IntegrationTest) | W0 | PLANNED |
| CT-FND-003 | Lock do evento | R07 | — | AC-FND-003 | — | concorrência | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W0 | PLANNED |
| CT-FND-004 | Contagem de ocupação | R07 | — | AC-FND-004 | — | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W0 | PLANNED |
| CT-FND-005 | Fronteiras entre módulos (ArchUnit) | — | — | AC-FND-005 | — | documental + integração | IT, INSP | GATE-06, avaliador | manual (avaliador); pronta (db-test, @IntegrationTest) | W0 | PLANNED |
| CT-FND-006 | Dinheiro e relógio | R12 | — | AC-FND-006 | — | funcional | UT | GATE-04 | pronta | W0 | PLANNED |
| CT-FND-007 | Subida por um comando a partir de clone limpo | — | — | AC-ENG-001 | — | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W0 (reexecutado na HML) | PLANNED |
| CT-FND-008 | Encerramento por um comando | — | — | AC-ENG-002 | — | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W0 (reexecutado na HML) | PLANNED |
| CT-FND-009 | Gates unificados e relatórios | — | — | AC-ENG-003, AC-ENG-004 | — | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W0 | PLANNED |
| CT-FND-010 | Mecanismo de seed idempotente | — | — | AC-ENG-005 | — | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W0 | PLANNED |
| CT-FND-011 | Higiene: segredos e logs | — | — | AC-ENG-008 | — | segurança | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W0 (repetido em cada wave pelo G7) | PLANNED |
| CT-FND-012 | `AGENTS.md` e arquivo de estado | — | — | AC-ENG-009, AC-ENG-020 | — | documental | INSP | avaliador | manual (avaliador) | W0 | PLANNED |
| CT-FND-013 | Isolamento entre worktrees (Comp) | — | — | — | — | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W0 | PLANNED |
| CT-FND-014 | Interfaces compartilhadas disponíveis | — | — | AC-FND-001 | — | documental | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W0 | PLANNED |

#### F01 — Identidade (W1)

| Item | Título | Regras | Requisitos/INV | Critério individual | Cross-feature | Tipo | Evidência planejada | Gate futuro | Infra | Momento | Estado |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CT-F01-001 | Cadastro válido de participante | R13 | — | AC-F01-001 | — | funcional | IT, E2E | GATE-06, GATE-13 | pronta (Playwright); pronta (db-test, @IntegrationTest) | W1 | PLANNED |
| CT-F01-002 | Login válido e identidade | R13 | — | AC-F01-002 | — | funcional | IT, E2E | GATE-06, GATE-13 | pronta (Playwright); pronta (db-test, @IntegrationTest) | W1 | PLANNED |
| CT-F01-003 | Rejeição de credenciais inválidas | R13 | — | AC-F01-003 | — | segurança | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W1 | PLANNED |
| CT-F01-004 | Encerramento da sessão | R13 | — | AC-F01-004 | — | funcional | IT, E2E | GATE-06, GATE-13 | pronta (Playwright); pronta (db-test, @IntegrationTest) | W1 | PLANNED |
| CT-F01-005 | Ausência de cadastro público de organizadores | R13 | — | AC-F01-005 | — | segurança | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W1 | PLANNED |
| CT-F01-006 | Proteção de funcionalidades privadas por papel | R13 | — | AC-F01-006 | — | segurança | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W1 (rotas concretas reexecutadas nos XAC de F02–F07) | PLANNED |
| CT-F01-007 | Autenticação de parceiro | R13 | — | AC-F01-007 | — | segurança | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W1 (as 3 rotas reais em CT-F04-006) | PLANNED |
| CT-F01-008 | Proteção das credenciais | — | — | AC-F01-008 | — | segurança | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W1 | PLANNED |
| CT-F01-009 | Ator vem da sessão | R13 | — | AC-F01-009 | — | segurança | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W1 (reforçado por XAC-F01-F03-002 em W3) | PLANNED |
| CT-F01-010 | Contas da seed disponíveis | — | — | AC-ENG-006 | — | funcional | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W1 (e HML) | PLANNED |
| CT-F01-011 | Reexecução idempotente da seed | — | — | AC-ENG-005 | — | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W1 (e HML) | PLANNED |

#### F02 — Eventos (W2)

| Item | Título | Regras | Requisitos/INV | Critério individual | Cross-feature | Tipo | Evidência planejada | Gate futuro | Infra | Momento | Estado |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CT-F02-001 | Criação válida nasce rascunho | R13 | — | AC-F02-002 | — | funcional | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W2 | PLANNED |
| CT-F02-002 | Rejeição de dados inválidos | R07 | — | AC-F02-005, AC-F02-006 | — | funcional | UT, IT | GATE-04, GATE-06 | pronta; pronta (db-test, @IntegrationTest) | W2 | PLANNED |
| CT-F02-003 | Data passada rejeitada na criação | R01, R05 | — | AC-F02-003 | — | funcional | UT, IT | GATE-04, GATE-06 | pronta; pronta (db-test, @IntegrationTest) | W2 | PLANNED |
| CT-F02-004 | Data passada rejeitada na edição | — | — | AC-F02-004 | — | funcional | UT, IT | GATE-04, GATE-06 | pronta; pronta (db-test, @IntegrationTest) | W2 | PLANNED |
| CT-F02-005 | Rascunho fora da vitrine e detalhe indisponível | R02 | RF-011 | AC-F02-001, AC-F02-016 | — | funcional | IT, E2E | GATE-06, GATE-13 | pronta (Playwright); pronta (db-test, @IntegrationTest) | W2 | PLANNED |
| CT-F02-006 | Publicação e visibilidade | R02 | — | AC-F02-007 | — | funcional | IT, E2E | GATE-06, GATE-13 | pronta (Playwright); pronta (db-test, @IntegrationTest) | W2 | PLANNED |
| CT-F02-007 | Vitrine com evento esgotado (fixture) | R07 | — | AC-F02-008 | — | funcional | IT, E2E | GATE-06, GATE-13 | pronta (Playwright); pronta (db-test, @IntegrationTest) | W2 | PLANNED |
| CT-F02-008 | Página de gestão com URL própria | — | — | AC-F02-009 | — | funcional | E2E | GATE-13 | pronta (Playwright) | W2 | PLANNED |
| CT-F02-009 | Edição válida e preço vigente | R13 | — | AC-F02-010 | — | funcional | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W2 | PLANNED |
| CT-F02-010 | Alteração de lotação com ocupação (fixture) | R07 | — | AC-F02-011, AC-F02-012 | — | funcional | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W2 (versão com ingressos reais: CT-F03-021) | PLANNED |
| CT-F02-011 | Lista só os eventos do próprio organizador | R13 | INV-011, RF-009 | AC-F02-013 | XAC-F01-F02-001 | segurança | IT, E2E | GATE-06, GATE-13 | pronta (Playwright); pronta (db-test, @IntegrationTest) | W2 | PLANNED |
| CT-F02-012 | Organizador B não acessa a gestão de A | R13 | INV-011 | AC-F02-014, AC-F02-015 | XAC-F01-F02-002 | segurança | IT, E2E | GATE-06, GATE-13 | pronta (Playwright); pronta (db-test, @IntegrationTest) | W2 | PLANNED |
| CT-F02-013 | Visitante e participante fora da área do organizador | R13 | — | — | XAC-F01-F02-003 | segurança | IT, E2E | GATE-06, GATE-13 | pronta (Playwright); pronta (db-test, @IntegrationTest) | W2 | PLANNED |
| CT-F02-014 | Página de gestão extensível (Comp) | — | — | — | — | documental | INSP | avaliador | manual (avaliador) | W2 | PLANNED |

#### F03 — Compras e pagamentos (W3)

| Item | Título | Regras | Requisitos/INV | Critério individual | Cross-feature | Tipo | Evidência planejada | Gate futuro | Infra | Momento | Estado |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CT-F03-001 | Compra válida, estado pendente e ocupação imediata | R07 | — | AC-F03-001 | XAC-F02-F03-002 | funcional | IT, E2E | GATE-06, GATE-13 | pronta (Playwright); pronta (db-test, @IntegrationTest) | W3 | PLANNED |
| CT-F03-002 | Resposta independente do gateway `[tempo oficial]` | — | — | AC-F03-002 | — | assíncrono · tempo oficial | IT, ASYNC | GATE-06, ASYNC* | parcial (Awaitility entra com F03); pronta (db-test, @IntegrationTest) | W3 | PLANNED |
| CT-F03-003 | Unicidade do código | — | — | AC-F03-003 | — | funcional | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W3 | PLANNED |
| CT-F03-004 | Um ingresso por operação | — | — | AC-F03-004 | — | funcional | IT, E2E | GATE-06, GATE-13 | pronta (Playwright); pronta (db-test, @IntegrationTest) | W3 | PLANNED |
| CT-F03-005 | Cartão inválido rejeitado antes da criação do ingresso | — | — | AC-F03-005 | — | funcional | IT, ASYNC | GATE-06, ASYNC* | parcial (Awaitility entra com F03); pronta (db-test, @IntegrationTest) | W3 | PLANNED |
| CT-F03-006 | Aprovação, final 0001 `[tempo oficial]` | — | — | AC-F03-006 | — | assíncrono · tempo oficial | ASYNC | ASYNC* | parcial (Awaitility entra com F03) | W3 | PLANNED |
| CT-F03-007 | Recusa, final 0002, e liberação de vaga `[tempo oficial]` | R07 | INV-003 | AC-F03-007 | XAC-F02-F03-006 | assíncrono · tempo oficial | ASYNC, IT | GATE-06, ASYNC* | parcial (Awaitility entra com F03); pronta (db-test, @IntegrationTest) | W3 | PLANNED |
| CT-F03-008 | Pagamento lento aprovado, final 0003 `[tempo oficial]` | — | — | AC-F03-008 | — | assíncrono · tempo oficial | ASYNC | ASYNC* | parcial (Awaitility entra com F03) | W3 | PLANNED |
| CT-F03-009 | Pagamento lento recusado, final 0004 `[tempo oficial]` | — | — | AC-F03-009 | — | assíncrono · tempo oficial | ASYNC | ASYNC* | parcial (Awaitility entra com F03) | W3 | PLANNED |
| CT-F03-010 | Outros finais `[tempo oficial]` | — | — | AC-F03-010 | — | assíncrono · tempo oficial | ASYNC | ASYNC* | parcial (Awaitility entra com F03) | W3 | PLANNED |
| CT-F03-011 | Tempos oficiais por padrão | — | — | AC-F03-011, AC-ENG-007 | — | documental + assíncrono | ASYNC, INSP | ASYNC*, avaliador | manual (avaliador); parcial (Awaitility entra com F03) | W3 (reexecutado em CT-HML-014) | PLANNED |
| CT-F03-012 | Rejeição quando não há vagas | R07 | INV-001 | AC-F03-012 | XAC-F02-F03-003 | funcional | IT, E2E | GATE-06, GATE-13 | pronta (Playwright); pronta (db-test, @IntegrationTest) | W3 | PLANNED |
| CT-F03-013 | Evento indisponível | R02, R11 | RF-015 | AC-F03-013 | XAC-F02-F03-001 | funcional | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W3 | PLANNED |
| CT-F03-014 | Preservação do preço histórico | R12 | INV-008 | AC-F03-014 | XAC-F02-F03-005 | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W3 | PLANNED |
| CT-F03-015 | Consulta dos próprios ingressos | — | — | AC-F03-015 | — | funcional | E2E | GATE-13 | pronta (Playwright) | W3 | PLANNED |
| CT-F03-016 | Participante vê só os próprios ingressos | R13 | INV-014 | AC-F03-016 | XAC-F01-F03-001 | segurança | IT, E2E | GATE-06, GATE-13 | pronta (Playwright); pronta (db-test, @IntegrationTest) | W3 | PLANNED |
| CT-F03-017 | Resultado aplicado só a `pending` | R11 | INV-007 | AC-F03-017 | — | assíncrono | ASYNC | ASYNC* | parcial (Awaitility entra com F03) | W3 (versão integrada com cancelamento: CT-F06-011, 012) | PLANNED |
| CT-F03-018 | Garantia de concorrência do núcleo | R07 | INV-001 | AC-F03-018 | — | concorrência | CONC | CONC* | utilitários prontos; gate CONC pendente | W3 | PLANNED |
| CT-F03-019 | Visitante não compra e ator vem da sessão | R13 | — | AC-F03-019 | XAC-F01-F03-002 | segurança | IT, E2E | GATE-06, GATE-13 | pronta (Playwright); pronta (db-test, @IntegrationTest) | W3 | PLANNED |
| CT-F03-020 | Pagamento sobrevive a reinício (Comp) | — | — | AC-F03-020 | — | assíncrono | ASYNC | ASYNC* | parcial (Awaitility entra com F03) | W3 | PLANNED |
| CT-F03-021 | Redução de lotação com compras reais | R07 | INV-001, INV-002 | — | XAC-F02-F03-004 | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W3 (VAL-001) | PLANNED |
| CT-F03-022 | Alteração de lotação concorrente com compras | R07 | RNF-007 | — | XAC-F02-F03-007 | concorrência | CONC | CONC* | utilitários prontos; gate CONC pendente | W3 | PLANNED |

#### F04 — API de parceiros (W4)

| Item | Título | Regras | Requisitos/INV | Critério individual | Cross-feature | Tipo | Evidência planejada | Gate futuro | Infra | Momento | Estado |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CT-F04-001 | Listagem: campos | — | — | AC-F04-001 | — | integração | CT | GATE-06 | pronta (HTTP real em IT) | W4 | PLANNED |
| CT-F04-002 | Listagem: conjunto | R02, R07 | INV-013, RF-010 | AC-F04-002 | XAC-F02-F04-001 | integração | CT, E2E | GATE-06, GATE-13 | pronta (HTTP real em IT); pronta (Playwright) | W4 | PLANNED |
| CT-F04-003 | Compra aceita | — | — | AC-F04-003 | — | integração | CT | GATE-06 | pronta (HTTP real em IT) | W4 | PLANNED |
| CT-F04-004 | Consulta de ingresso | — | — | AC-F04-004 | — | integração | CT | GATE-06 | pronta (HTTP real em IT) | W4 | PLANNED |
| CT-F04-005 | Ingresso inexistente | — | — | AC-F04-005 | — | integração | CT | GATE-06 | pronta (HTTP real em IT) | W4 | PLANNED |
| CT-F04-006 | Autenticação nas três rotas | — | — | AC-F04-006, AC-F04-007 | XAC-F01-F04-001 | segurança | CT | GATE-06 | pronta (HTTP real em IT) | W4 | PLANNED |
| CT-F04-007 | Corpo inválido | — | — | AC-F04-008 | — | integração | CT | GATE-06 | pronta (HTTP real em IT) | W4 | PLANNED |
| CT-F04-008 | Evento indisponível | R11 | — | AC-F04-009 | — | integração | CT | GATE-06 | pronta (HTTP real em IT) | W4 | PLANNED |
| CT-F04-009 | Evento esgotado | R07 | — | AC-F04-010 | — | integração | CT | GATE-06 | pronta (HTTP real em IT) | W4 | PLANNED |
| CT-F04-010 | Precedência com condições simultâneas | — | — | AC-F04-011, AC-F04-012, AC-F04-013 | — | integração | CT | GATE-06 | pronta (HTTP real em IT) | W4 | PLANNED |
| CT-F04-011 | Tipos dos campos | — | — | AC-F04-014 | — | integração | CT | GATE-06 | pronta (HTTP real em IT) | W4 | PLANNED |
| CT-F04-012 | Status literais | — | — | AC-F04-015 | — | integração | CT | GATE-06 | pronta (HTTP real em IT) | W4 | PLANNED |
| CT-F04-013 | Adaptador sem regra própria | — | INV-013 | AC-F04-016 | — | documental | ARCH, INSP | GATE-05, avaliador | manual (avaliador); pronta | W4 | PLANNED |
| CT-F04-014 | Dois canais, mesma disponibilidade | R07 | INV-013 | — | XAC-F03-F04-001, XAC-F03-F04-004 | integração | IT, CT, E2E | GATE-06, GATE-13 | pronta (HTTP real em IT); pronta (Playwright); pronta (db-test, @IntegrationTest) | W4 | PLANNED |
| CT-F04-015 | Ingresso da vitrine consultável pela API | — | — | — | XAC-F03-F04-002 | integração | CT | GATE-06 | pronta (HTTP real em IT) | W4 | PLANNED |
| CT-F04-016 | Mesma máquina de estados pela API | R07 | INV-013 | — | XAC-F03-F04-003 | assíncrono | CT, ASYNC | GATE-06, ASYNC* | parcial (Awaitility entra com F03); pronta (HTTP real em IT) | W4 | PLANNED |
| CT-F04-017 | Mesma regra de cartão nos dois canais | — | — | — | XAC-F03-F04-005 | integração | IT, CT | GATE-06 | pronta (HTTP real em IT); pronta (db-test, @IntegrationTest) | W4 | PLANNED |
| CT-F04-018 | Compra de parceiro não vai para conta de participante | R13 | — | — | XAC-M-001 | segurança | IT, CT | GATE-06 | pronta (HTTP real em IT); pronta (db-test, @IntegrationTest) | W4 | PLANNED |
| CT-F04-019 | Teste oficial de concorrência (duas rodadas) | R07 | INV-001, RNF-006 | — | XAC-M-005 | concorrência | CONC | CONC* | utilitários prontos; gate CONC pendente | W4 (reexecutado na HML; painel em CT-F07-017) | PLANNED |
| CT-F04-020 | Vitrine e API disputando as mesmas vagas | R07 | INV-013 | — | XAC-M-006 | concorrência | CONC | CONC* | utilitários prontos; gate CONC pendente | W4 | PLANNED |
| CT-F04-021 | API reflete `checkedIn` (IC-W4) | R10 | — | — | XAC-F04-F05-002 | integração | CT | GATE-06 | pronta (HTTP real em IT) | **IC-W4** (na avaliação individual: BLOCKED "aguarda F05 integrada") | PLANNED |

#### F05 — Check-in (W4)

| Item | Título | Regras | Requisitos/INV | Critério individual | Cross-feature | Tipo | Evidência planejada | Gate futuro | Infra | Momento | Estado |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CT-F05-001 | Ingresso confirmado válido entra uma vez | R10 | INV-010, INV-015 | AC-F05-001 | XAC-F03-F05-003 | integração | IT, E2E | GATE-06, GATE-13 | pronta (Playwright); pronta (db-test, @IntegrationTest) | W4 | PLANNED |
| CT-F05-002 | Ingresso inexistente | R10 | — | AC-F05-002 | — | funcional | UT, IT | GATE-04, GATE-06 | pronta; pronta (db-test, @IntegrationTest) | W4 | PLANNED |
| CT-F05-003 | Ingresso de outro evento | R10 | — | AC-F05-003 | XAC-F02-F05-001, XAC-F03-F05-004 | integração | UT, IT, E2E | GATE-04, GATE-06, GATE-13 | pronta; pronta (Playwright); pronta (db-test, @IntegrationTest) | W4 | PLANNED |
| CT-F05-004 | Evento cancelado (fixture) | R10, R11 | — | AC-F05-004 | — | funcional | UT, IT | GATE-04, GATE-06 | pronta; pronta (db-test, @IntegrationTest) | W4 (com cancelamento real: CT-F06-011, CT-F06-018) | PLANNED |
| CT-F05-005 | Ingressos pendente e recusado | R10 | — | AC-F05-005, AC-F05-006 | XAC-F03-F05-001, XAC-F03-F05-002 | integração | UT, IT | GATE-04, GATE-06 | pronta; pronta (db-test, @IntegrationTest) | W4 | PLANNED |
| CT-F05-006 | Ingresso já utilizado | R10 | INV-010 | AC-F05-007 | — | funcional | UT, IT | GATE-04, GATE-06 | pronta; pronta (db-test, @IntegrationTest) | W4 | PLANNED |
| CT-F05-007 | Combinações de precedência | R10 | — | AC-F05-008 | — | funcional | UT | GATE-04 | pronta | W4 | PLANNED |
| CT-F05-008 | Tentativas simultâneas de check-in | R10 | INV-010, RNF-008 | AC-F05-009 | XAC-F03-F05-005 | concorrência | CONC | CONC* | utilitários prontos; gate CONC pendente | W4 | PLANNED |
| CT-F05-009 | Acesso por organizador não autorizado e papel | R13 | — | AC-F05-010, AC-F05-011 | XAC-F01-F05-001 | segurança | IT, E2E | GATE-06, GATE-13 | pronta (Playwright); pronta (db-test, @IntegrationTest) | W4 | PLANNED |
| CT-F05-010 | Rejeição não altera estado | R10 | INV-015 | AC-F05-012 | — | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W4 | PLANNED |
| CT-F05-011 | Mensagens na interface e alternativa autorizada | R10 | — | AC-F05-013 | — | funcional | E2E | GATE-13 | pronta (Playwright) | W4 (com cancelamento real: CT-F06-019) | PLANNED |
| CT-F05-012 | Ingresso vendido pela API faz check-in (IC-W4) | R10 | INV-013 | — | XAC-F04-F05-001 | integração | CT, E2E | GATE-06, GATE-13 | pronta (HTTP real em IT); pronta (Playwright) | **IC-W4** (avaliação individual: BLOCKED "aguarda F04 integrada") | PLANNED |

#### F06 — Cancelamento (W5)

| Item | Título | Regras | Requisitos/INV | Critério individual | Cross-feature | Tipo | Evidência planejada | Gate futuro | Infra | Momento | Estado |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CT-F06-001 | Cancela evento publicado | R11 | — | AC-F06-001 | — | funcional | IT, E2E | GATE-06, GATE-13 | pronta (Playwright); pronta (db-test, @IntegrationTest) | W5 | PLANNED |
| CT-F06-002 | Irreversível: edição e republicação bloqueadas | R11 | INV-006 | AC-F06-002 | XAC-F02-F06-001, XAC-F02-F06-002 | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W5 | PLANNED |
| CT-F06-003 | Destino de cada ingresso (fixture) | R11 | — | AC-F06-003, AC-F06-004, AC-F06-005 | — | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W5 | PLANNED |
| CT-F06-004 | Prazo de 10 s com 100 ingressos (fixture) | R11 | — | AC-F06-006 | — | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W5 | PLANNED |
| CT-F06-005 | Sai da vitrine e da listagem | R11 | INV-004 | AC-F06-007 | XAC-F02-F06-003 | integração | IT, E2E | GATE-06, GATE-13 | pronta (Playwright); pronta (db-test, @IntegrationTest) | W5 | PLANNED |
| CT-F06-006 | Só o dono cancela | R13 | — | AC-F06-008 | XAC-F01-F06-001 | segurança | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W5 | PLANNED |
| CT-F06-007 | Cancelar rascunho (resultado provisório) | — | — | AC-F06-009 | — | funcional | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W5 | PLANNED |
| CT-F06-008 | Cancelamento após check-in (ingresso usado é estornado) | R10, R11 | — | AC-F06-010 | — | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W5 | PLANNED |
| CT-F06-009 | Vagas zero em todas as leituras | R11 | INV-004 | AC-F06-011 | — | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W5 (painel em CT-F07-011) | PLANNED |
| CT-F06-010 | Página de gestão de evento cancelado | R11 | — | — | XAC-F02-F06-004 | funcional | E2E | GATE-13 | pronta (Playwright) | W5 | PLANNED |
| CT-F06-011 | Cenário oficial de cancelamento com pagamentos em andamento `[tempo oficial]` | R10, R11 | INV-005, INV-007, INV-009 | — | XAC-F03-F06-003, XAC-M-002, XAC-F04-F06-001, XAC-F05-F06-001, XAC-F03-F06-001 | assíncrono + integração · tempo oficial | ASYNC, IT, CT, E2E | GATE-06, GATE-13, ASYNC* | parcial (Awaitility entra com F03); pronta (HTTP real em IT); pronta (Playwright); pronta (db-test, @IntegrationTest) | W5 (reexecutado na HML) | PLANNED |
| CT-F06-012 | Recusa tardia não altera ingresso cancelado `[tempo oficial]` | R11 | INV-007 | — | XAC-F03-F06-004 | assíncrono · tempo oficial | ASYNC | ASYNC* | parcial (Awaitility entra com F03) | W5 | PLANNED |
| CT-F06-013 | Confirmados viram estornados e pendentes viram cancelados (ingressos reais) | R11 | — | — | XAC-F03-F06-001, XAC-F03-F06-002 | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W5 | PLANNED |
| CT-F06-014 | Prazo e `declined` intacto com ingressos reais | R11 | — | — | XAC-F03-F06-006 | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W5 | PLANNED |
| CT-F06-015 | Cancelamento concorrente com compras | R11 | INV-005, INV-007 | — | XAC-F03-F06-005 | concorrência | CONC | CONC* | utilitários prontos; gate CONC pendente | W5 | PLANNED |
| CT-F06-016 | Cancelamento × confirmação × check-in concorrentes | R10, R11 | INV-007, INV-009 | — | XAC-M-007 | concorrência | CONC | CONC* | utilitários prontos; gate CONC pendente | W5 | PLANNED |
| CT-F06-017 | Cancelamento concorrente com alterações no evento (Comp) | — | — | — | — | concorrência | CONC | CONC* | utilitários prontos; gate CONC pendente | W5 | PLANNED |
| CT-F06-018 | Precedência R10 em evento cancelado (ingressos reais) | R10, R11 | — | — | XAC-F05-F06-002 | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W5 | PLANNED |
| CT-F06-019 | Alternativa autorizada na tela de check-in | R10 | — | — | XAC-F05-F06-003 | funcional | E2E | GATE-13 | pronta (Playwright) | W5 | PLANNED |

#### F07 — Painel (W6)

| Item | Título | Regras | Requisitos/INV | Critério individual | Cross-feature | Tipo | Evidência planejada | Gate futuro | Infra | Momento | Estado |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CT-F07-001 | Seis indicadores na página | R12 | — | AC-F07-001 | — | funcional | E2E | GATE-13 | pronta (Playwright) | W6 | PLANNED |
| CT-F07-002 | Fórmulas por status (fixture) | R12 | INV-012 | AC-F07-002, AC-F07-003, AC-F07-004, AC-F07-006, AC-F07-008, AC-F07-009, AC-F07-012 | — | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W6 | PLANNED |
| CT-F07-003 | Check-in não mexe em outros números | R12 | INV-015 | AC-F07-005 | — | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W6 | PLANNED |
| CT-F07-004 | Vagas de evento cancelado (fixture) | R12 | INV-004 | AC-F07-007 | — | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W6 | PLANNED |
| CT-F07-005 | Receita R$ 350,00 por fixture e dinheiro exato | R12 | — | AC-F07-010, AC-F07-011 | — | integração | IT, E2E, UT | GATE-04, GATE-06, GATE-13 | pronta; pronta (Playwright); pronta (db-test, @IntegrationTest) | W6 | PLANNED |
| CT-F07-006 | Painel só do dono | R13 | — | AC-F07-013 | XAC-F01-F07-001 | segurança | IT, E2E | GATE-06, GATE-13 | pronta (Playwright); pronta (db-test, @IntegrationTest) | W6 | PLANNED |
| CT-F07-007 | Somente leitura, sem fonte própria | — | — | AC-F07-014 | — | documental | ARCH, INSP | GATE-05, avaliador | manual (avaliador); pronta | W6 | PLANNED |
| CT-F07-008 | Leitura consistente sob concorrência | R12 | — | AC-F07-015 | — | concorrência | CONC | CONC* | utilitários prontos; gate CONC pendente | W6 | PLANNED |
| CT-F07-009 | Atualiza ao recarregar | — | — | AC-F07-016 | — | funcional | E2E | GATE-13 | pronta (Playwright) | W6 | PLANNED |
| CT-F07-010 | Cenário oficial de receita histórica e check-in | R12 | INV-008 | — | XAC-F03-F07-001, XAC-F05-F07-001 | integração | IT, E2E | GATE-06, GATE-13 | pronta (Playwright); pronta (db-test, @IntegrationTest) | W6 (reexecutado na HML) | PLANNED |
| CT-F07-011 | Indicadores após cancelamento | R11, R12 | INV-004, INV-012 | — | XAC-F06-F07-001 | integração | IT, E2E | GATE-06, GATE-13 | pronta (Playwright); pronta (db-test, @IntegrationTest) | W6 | PLANNED |
| CT-F07-012 | Estornado com check-in não conta | R12 | INV-012 | — | XAC-M-004 | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W6 | PLANNED |
| CT-F07-013 | Painel acompanha a lotação editada | R12 | — | — | XAC-F02-F07-001 | integração | IT, E2E | GATE-06, GATE-13 | pronta (Playwright); pronta (db-test, @IntegrationTest) | W6 | PLANNED |
| CT-F07-014 | Status reais refletidos | R12 | — | — | XAC-F03-F07-002 | assíncrono | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W6 | PLANNED |
| CT-F07-015 | Mesmas vagas em todo lugar | R12 | RNF-005 | — | XAC-F03-F07-003 | integração | IT, CT | GATE-06 | pronta (HTTP real em IT); pronta (db-test, @IntegrationTest) | W6 | PLANNED |
| CT-F07-016 | Painel considera os dois canais | R12 | INV-013 | — | XAC-M-003 | integração | IT, CT | GATE-06 | pronta (HTTP real em IT); pronta (db-test, @IntegrationTest) | W6 | PLANNED |
| CT-F07-017 | Fluxo oficial de concorrência visto no painel | R07, R12 | — | — | XAC-M-008 | concorrência | IT | GATE-06 | pronta (db-test, @IntegrationTest) | W6 (e HML) | PLANNED |

#### HML — Homologação (HML)

| Item | Título | Regras | Requisitos/INV | Critério individual | Cross-feature | Tipo | Evidência planejada | Gate futuro | Infra | Momento | Estado |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CT-HML-001 | Artefatos SDD completos | — | — | AC-ENG-010, AC-ENG-011 | — | documental | INSP | avaliador | manual (avaliador) | HML | PLANNED |
| CT-HML-002 | Separação de contexto em toda avaliação | — | — | AC-ENG-012 | — | documental | INSP | avaliador | manual (avaliador) | HML | PLANNED |
| CT-HML-003 | Avaliações baseadas no contrato, com evidência | — | — | AC-ENG-013, AC-ENG-014 | — | documental | INSP | avaliador | manual (avaliador) | HML | PLANNED |
| CT-HML-004 | Imutabilidade e reavaliação | — | — | AC-ENG-015, AC-ENG-016 | — | documental | INSP | avaliador | manual (avaliador) | HML (e G7 em cada wave) | PLANNED |
| CT-HML-005 | Branches independentes da wave paralela | — | — | AC-ENG-017 | — | documental | INSP | avaliador | manual (avaliador) | IC-W4 | PLANNED |
| CT-HML-006 | Implementação simultânea comprovada | — | — | AC-ENG-018 | — | documental | INSP | avaliador | manual (avaliador) | IC-W4 | PLANNED |
| CT-HML-007 | PRs integrados sem squash | — | — | AC-ENG-019 | — | documental | INSP | avaliador | manual (avaliador) | IC-W4 (README na HML) | PLANNED |
| CT-HML-008 | Arquivo de estado coerente | — | — | AC-ENG-020, AC-ENG-021 | — | documental | INSP | avaliador | manual (avaliador) | HML | PLANNED |
| CT-HML-009 | Repositório público e tudo na `main` | — | — | AC-ENG-022, AC-ENG-023 | — | documental | INSP | avaliador | manual (avaliador) | HML | PLANNED |
| CT-HML-010 | README completo | — | — | AC-ENG-024 | — | documental | INSP | avaliador | manual (avaliador) | HML | PLANNED |
| CT-HML-011 | Gates e XAC reexecutados na `main` | — | — | AC-ENG-025 | — | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | HML | PLANNED |
| CT-HML-012 | Fluxo oficial do avaliador (18 passos) | — | — | AC-ENG-026 | — | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | HML | PLANNED |
| CT-HML-013 | Clone limpo: subir, seed 2×, encerrar | — | — | AC-ENG-001 | — | integração | IT | GATE-06 | pronta (db-test, @IntegrationTest) | HML | PLANNED |
| CT-HML-014 | Tempos oficiais na homologação | — | — | AC-ENG-007, AC-F03-011 | — | assíncrono | ASYNC, INSP | ASYNC*, avaliador | manual (avaliador); parcial (Awaitility entra com F03) | HML | PLANNED |

## 5. Matriz cross-feature

Fonte: [PRD §26](../PRD.md#26-critérios-de-aceite-cross-feature) (identificadores, participantes e contrato responsável preservados) e §15 de cada contrato (item que executa o critério). Regras do PRD: só executa com as features **reais integradas**; fixtures não contam; antes disso o estado é `pendente por dependência` (aqui: PLANNED/BLOCKED), nunca aprovado; todos rodam de novo na homologação.

| Critério cross-feature | Título | Features | Dependência | Teste planejado (evidência → item de contrato) | Contrato responsável | Wave de validação | Estado |
|---|---|---|---|---|---|---|---|
| XAC-F01-F02-001 | Organizador A não vê eventos de B | F01, F02 | DEP-001 | IT, E2E → F01, F02 (F02) | F02 | W2 | PLANNED |
| XAC-F01-F02-002 | B não acessa a gestão de A | F01, F02 | DEP-001 | IT (todas as rotas), E2E → F01, F02 (F02) | F02 | W2 | PLANNED |
| XAC-F01-F02-003 | Visitante e participante fora da área do organizador | F01, F02 | DEP-001 | IT, E2E → F01, F02 (F02) | F02 | W2 | PLANNED |
| XAC-F01-F03-001 | Participante vê só seus ingressos | F01, F03 | DEP-002 | IT, E2E → CT-F03-016 (F03) | F03 | W3 | PLANNED |
| XAC-F01-F03-002 | Compra vinculada ao ator da sessão | F01, F03 | DEP-002 | IT → CT-F03-019 (F03) | F03 | W3 | PLANNED |
| XAC-F01-F04-001 | Chave da seed nas três rotas | F01, F04 | DEP-004 | CT → CT-F04-006 (F04) | F04 | W4 | PLANNED |
| XAC-F01-F05-001 | Check-in só do organizador dono | F01, F05 | DEP-007 | IT, E2E → CT-F05-009 (F05) | F05 | W4 | PLANNED |
| XAC-F01-F06-001 | Só o dono cancela | F01, F06 | DEP-010 | IT → CT-F06-006 (F06) | F06 | W5 | PLANNED |
| XAC-F01-F07-001 | Painel só do dono | F01, F07 | DEP-013 | IT, E2E → CT-F07-006 (F07) | F07 | W6 | PLANNED |
| XAC-F02-F03-001 | Rascunho não aceita compra | F02, F03 | DEP-003 | IT → CT-F03-013 (F03) | F03 | W3 | PLANNED |
| XAC-F02-F03-002 | Publicado com vagas aceita | F02, F03 | DEP-003 | IT, E2E → CT-F03-001 (F03) | F03 | W3 | PLANNED |
| XAC-F02-F03-003 | Esgotado rejeita e vitrine avisa | F02, F03 | DEP-003 | IT, E2E → CT-F03-012 (F03) | F03 | W3 | PLANNED |
| XAC-F02-F03-004 | Lotação não cai abaixo das ocupadas | F02, F03 | DEP-003, VAL-001 | IT → CT-F03-021 (F03) | F03 | W3 | PLANNED |
| XAC-F02-F03-005 | Preço novo não altera compras anteriores | F02, F03 | DEP-003 | IT → CT-F03-014 (F03) | F03 | W3 | PLANNED |
| XAC-F02-F03-006 | Recusa devolve a vaga à vitrine | F02, F03 | DEP-003 | IT, ASYNC → CT-F03-007 (F03) | F03 | W3 | PLANNED |
| XAC-F02-F03-007 | Alteração de lotação concorrente com compras | F02, F03 | VAL-001 | CONC-04 → CT-F03-022 (F03) | F03 | W3 | PLANNED |
| XAC-F02-F04-001 | API lista o mesmo que a vitrine | F02, F04 | DEP-005 | CT, E2E → CT-F04-002 (F04) | F04 | W4 | PLANNED |
| XAC-F02-F05-001 | Check-in no evento da página de gestão | F02, F05 | DEP-008 | IT, E2E → CT-F05-003 (F05) | F05 | W4 | PLANNED |
| XAC-F02-F06-001 | Cancelado não edita | F02, F06 | DEP-011 | IT → CT-F06-002 (F06) | F06 | W5 | PLANNED |
| XAC-F02-F06-002 | Cancelado não republica | F02, F06 | DEP-011 | IT → CT-F06-002 (F06) | F06 | W5 | PLANNED |
| XAC-F02-F06-003 | Cancelado some da vitrine | F02, F06 | DEP-011 | IT, E2E → CT-F06-005 (F06) | F06 | W5 | PLANNED |
| XAC-F02-F06-004 | Página de gestão de evento cancelado | F02, F06 | DEP-011 | E2E → CT-F06-010 (F06) | F06 | W5 | PLANNED |
| XAC-F02-F07-001 | Painel acompanha a lotação editada | F02, F07 | DEP-014 | IT, E2E → CT-F07-013 (F07) | F07 | W6 | PLANNED |
| XAC-F03-F04-001 | Dois canais, mesma disponibilidade | F03, F04 | DEP-006 | CT, IT → CT-F04-014 (F04) | F04 | W4 | PLANNED |
| XAC-F03-F04-002 | Ingresso da vitrine consultável pela API | F03, F04 | DEP-006 | CT → CT-F04-015 (F04) | F04 | W4 | PLANNED |
| XAC-F03-F04-003 | Mesma máquina de estados pela API | F03, F04 | DEP-006 | CT, ASYNC → CT-F04-016 (F04) | F04 | W4 | PLANNED |
| XAC-F03-F04-004 | Esgotamento pela API aparece na vitrine | F03, F04 | DEP-006 | CT, E2E → CT-F04-014 (F04) | F04 | W4 | PLANNED |
| XAC-F03-F04-005 | Mesma regra de cartão nos dois canais | F03, F04 | DEP-006 | CT, IT → CT-F04-017 (F04) | F04 | W4 | PLANNED |
| XAC-F03-F05-001 | Pendente não entra | F03, F05 | DEP-009 | IT → CT-F05-005 (F05) | F05 | W4 | PLANNED |
| XAC-F03-F05-002 | Recusado não entra | F03, F05 | DEP-009 | IT → CT-F05-005 (F05) | F05 | W4 | PLANNED |
| XAC-F03-F05-003 | Confirmado entra uma vez | F03, F05 | DEP-009 | IT, E2E → CT-F05-001 (F05) | F05 | W4 | PLANNED |
| XAC-F03-F05-004 | Ingresso de outro evento | F03, F05 | DEP-009 | IT → CT-F05-003 (F05) | F05 | W4 | PLANNED |
| XAC-F03-F05-005 | Check-ins concorrentes | F03, F05 | DEP-009 | CONC-05 → CT-F05-008 (F05) | F05 | W4 | PLANNED |
| XAC-F03-F06-001 | Confirmados viram estornados | F03, F06 | DEP-012 | IT → CT-F06-013 (e CT-F06-011) (F06) | F06 | W5 | PLANNED |
| XAC-F03-F06-002 | Pendentes viram cancelados | F03, F06 | DEP-012 | IT → CT-F06-013 (e CT-F06-011) (F06) | F06 | W5 | PLANNED |
| XAC-F03-F06-003 | Aprovação tardia não reativa | F03, F06 | VAL-003 | ASYNC-04 → CT-F06-011 (F06) | F06 | W5 | PLANNED |
| XAC-F03-F06-004 | Recusa tardia não altera | F03, F06 | VAL-003 | ASYNC → CT-F06-012 (F06) | F06 | W5 | PLANNED |
| XAC-F03-F06-005 | Disputa compra × cancelamento | F03, F06 | VAL-003 | CONC → CT-F06-015 (F06) | F06 | W5 | PLANNED |
| XAC-F03-F06-006 | Prazo com ingressos reais | F03, F06 | DEP-012 | IT → CT-F06-014 (F06) | F06 | W5 | PLANNED |
| XAC-F03-F07-001 | Receita histórica R$ 350,00 | F02, F03, F07 | DEP-015 | IT, E2E → CT-F07-010 (F07) | F07 | W6 | PLANNED |
| XAC-F03-F07-002 | Status reais refletidos | F03, F07 | DEP-015 | IT → CT-F07-014 (F07) | F07 | W6 | PLANNED |
| XAC-F03-F07-003 | Mesmas vagas em todo lugar | F03, F04, F07 | DEP-015 | IT, CT → CT-F07-015 (F07) | F07 | W6 | PLANNED |
| XAC-F04-F05-001 | Ingresso vendido pela API faz check-in | F04, F05 | VAL-002 | CT + E2E → CT-F05-012 (F05) | F05 | IC-W4 | PLANNED |
| XAC-F04-F05-002 | API reflete `checkedIn` | F04, F05 | VAL-002 | CT → CT-F04-021 (F04) | F04 | IC-W4 | PLANNED |
| XAC-F04-F06-001 | API reflete o cancelamento | F04, F06 | VAL-004 | CT → CT-F06-011 (F06) | F06 | W5 | PLANNED |
| XAC-F05-F06-001 | Cancelado não libera entrada | F05, F06 | VAL-005 | IT, E2E → CT-F06-011 (F06) | F06 | W5 | PLANNED |
| XAC-F05-F06-002 | Precedência R10 no evento cancelado | F05, F06 | VAL-005 | IT → CT-F06-018 (F06) | F06 | W5 | PLANNED |
| XAC-F05-F06-003 | Alternativa autorizada na tela | F05, F06 | VAL-005 | E2E → CT-F06-019 (F06) | F06 | W5 | PLANNED |
| XAC-F05-F07-001 | Check-in altera o indicador | F05, F07 | VAL-007 | IT, E2E → CT-F07-010 (F07) | F07 | W6 | PLANNED |
| XAC-F06-F07-001 | Indicadores após cancelamento | F06, F07 | VAL-008 | IT, E2E → CT-F07-011 (F07) | F07 | W6 | PLANNED |
| XAC-M-001 | Compra de parceiro não vai para conta de participante | F01, F03, F04 | DEP-004, DEP-006 | CT, IT → CT-F04-018 (F04) | F04 | W4 | PLANNED |
| XAC-M-002 | Cancelado não vende em nenhum canal | F02, F03, F04, F06 | DEP-012, VAL-004 | IT, CT → CT-F06-011 (F06) | F06 | W5 | PLANNED |
| XAC-M-003 | Painel considera os dois canais | F03, F04, F07 | VAL-006 | IT, CT → CT-F07-016 (F07) | F07 | W6 | PLANNED |
| XAC-M-004 | Estornado com check-in não conta | F05, F06, F07 | VAL-007, VAL-008 | IT → CT-F07-012 (F07) | F07 | W6 | PLANNED |
| XAC-M-005 | **Fluxo oficial de concorrência** | F02, F03, F04 | DEP-006 | Script HTTP (CONC-01, CONC-02) com saída salva → CT-F04-019 (F04) | F04 | W4 (e HML) | PLANNED |
| XAC-M-006 | Vitrine e API disputando as mesmas vagas | F02, F03, F04 | VAL-009 | CONC-03 → CT-F04-020 (F04) | F04 | W4 | PLANNED |
| XAC-M-007 | Cancelamento × worker × check-in concorrentes | F03, F05, F06 | VAL-003, VAL-005 | CONC-06 → CT-F06-016 (Comp) (F06) | F06 | W5 | PLANNED |
| XAC-M-008 | Fluxo oficial visto no painel | F02, F03, F04, F07 | VAL-006 | IT → CT-F07-017 (F07) | F07 | W6 | PLANNED |

## 6. Verificação de completude

Conferido por script na geração desta matriz (2026-11-29):

| Verificação | Resultado |
|---|---|
| Itens `CT-*` dos 9 contratos presentes | 144 de 144 |
| Critérios individuais do PRD (AC-F01..F07) ligados a pelo menos um item | 101 de 101 |
| AC-FND e AC-ENG ligados a pelo menos um item | 6 de 6 e 26 de 26 |
| Critérios cross-feature (XAC) do PRD presentes na §5 com item de contrato | 58 de 58 |
| Critério descartado ou atribuição alterada | nenhum |
| Cenários `VERIFIED` | 0 |

## 7. Testes técnicos já existentes (não são de feature)

Executados pelos gates hoje; não contam como cobertura de nenhum item acima.

| ID | Onde | Gate |
|---|---|---|
| Seed (3), smoke do contexto (3), CONC-UTIL-01..05 | `backend/src/test/java/**/*Test.java` | GATE-04 |
| ARCH-00..04 (27 casos, 18 PLANNED), ARCH-SELF-01..06 | `architecture/` | GATE-05 |
| INFRA-IT-01..06, ISO-IT-01, CONC-HARNESS-01 (2 rodadas) | `*IT.java` | GATE-06 |
| FE-UT-01..02 | `frontend/src/App.test.tsx` | GATE-09 |
| SMK-01..18 | `tests/infrastructure/smoke.sh` | GATE-11 |
| Rajada 30 × liveness | `tests/concurrency/http-burst.mjs` | GATE-12 |
| E2E-SMK-01..03 | `tests/e2e/specs/foundation.smoke.spec.ts` | GATE-13 |

## Critérios da fundação (CHG-002)

Sete critérios `XAC-FND-*` acrescentados em 2026-11-29; o total do PRD passa de 58 para 65.

| Critério | Item de contrato | Feature responsável | Wave | Estado |
|---|---|---|---|---|
| XAC-FND-F01-001 | CT-F01-006 | F01 | W1 | PLANNED |
| XAC-FND-F02-001 | CT-F02-010 | F02 | W2 | PLANNED |
| XAC-FND-F03-001 | CT-F03-018 | F03 | W3 | PLANNED |
| XAC-FND-F04-001 | CT-F04-015 | F04 | W4 | PLANNED |
| XAC-FND-F05-001 | CT-F05-008 | F05 | W4 | PLANNED |
| XAC-FND-F06-001 | CT-F06-013 | F06 | W5 | PLANNED |
| XAC-FND-F07-001 | CT-F07-016 | F07 | W6 | PLANNED |
