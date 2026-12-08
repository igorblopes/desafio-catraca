# Catraca — Product Requirements Document (Passo 03)

> PRD do Catraca: visão do produto, features F01–F07, capacidades fornecidas e consumidas (Provides/Consumes), grafo de dependências, waves de implementação, critérios de aceite individuais e cross-feature, requisitos transversais de engenharia, protocolo de handoff, avaliação independente, Definition of Ready/Done e rastreabilidade. É a fonte de entrada do **Passo 04 — specs, planos e contratos**. Não contém specs, planos, contratos de avaliação nem código.

> **Legenda de cores:** ⬜ Fundação e harness · 🟩 Feature de wave sequencial · 🟦 Feature de wave paralela · 🟧 Checkpoint de integração e validação · 🟨 Ator ou sistema externo · 🟥 Risco, pendência ou bloqueio

> [!WARNING]
> **PRD escrito sem o brief e reconciliado com ele em 2026-11-29** ([brief](brief.md), [reconciliação](product/brief-reconciliation.md), [CHG-002](changes/CHG-002-brief-reconciliation.md)). Marcadores [P01]–[P04] registram a origem original; onde houver diferença, vale o brief.

---

## Sumário

1. [Identificação e versionamento](#1-identificação-e-versionamento)
2. [Resumo executivo](#2-resumo-executivo)
3. [Contexto do produto](#3-contexto-do-produto)
4. [Problema de negócio](#4-problema-de-negócio)
5. [Objetivos](#5-objetivos)
6. [Critérios de sucesso](#6-critérios-de-sucesso)
7. [Escopo](#7-escopo)
8. [Fora de escopo](#8-fora-de-escopo)
9. [Atores](#9-atores)
10. [Jornadas](#10-jornadas)
11. [Restrições](#11-restrições)
12. [Referências arquiteturais](#12-referências-arquiteturais)
13. [Visão geral das features](#13-visão-geral-das-features)
14. [F01 — Identidade, autenticação e autorização](#14-f01--identidade-autenticação-e-autorização)
15. [F02 — Gestão de eventos e vitrine](#15-f02--gestão-de-eventos-e-vitrine)
16. [F03 — Compra de ingressos e pagamentos](#16-f03--compra-de-ingressos-e-pagamentos)
17. [F04 — API de parceiros](#17-f04--api-de-parceiros)
18. [F05 — Check-in de participantes](#18-f05--check-in-de-participantes)
19. [F06 — Cancelamento de eventos e estornos](#19-f06--cancelamento-de-eventos-e-estornos)
20. [F07 — Painel de gestão e indicadores](#20-f07--painel-de-gestão-e-indicadores)
21. [Provides e Consumes](#21-provides-e-consumes)
22. [Grafo de dependências](#22-grafo-de-dependências)
23. [Waves de implementação](#23-waves-de-implementação)
24. [Estratégia de paralelização](#24-estratégia-de-paralelização)
25. [Critérios de aceite individuais](#25-critérios-de-aceite-individuais)
26. [Critérios de aceite cross-feature](#26-critérios-de-aceite-cross-feature)
27. [Requisitos transversais de engenharia](#27-requisitos-transversais-de-engenharia)
28. [Estratégia de handoff](#28-estratégia-de-handoff)
29. [Estratégia de avaliação independente](#29-estratégia-de-avaliação-independente)
30. [Definition of Ready](#30-definition-of-ready)
31. [Definition of Done](#31-definition-of-done)
32. [Matrizes de rastreabilidade](#32-matrizes-de-rastreabilidade)
33. [Riscos e limitações](#33-riscos-e-limitações)
34. [Decisões em aberto](#34-decisões-em-aberto)
35. [Revisão de completude](#35-revisão-de-completude)
36. [Handoff para a próxima etapa](#36-handoff-para-a-próxima-etapa)

Documentos complementares: [product/capability-matrix.md](product/capability-matrix.md) (ficha completa de cada capacidade), [product/dependency-graph.md](product/dependency-graph.md) (análise de ciclos e dependências de validação) e [product/execution-report.md](product/execution-report.md) (relatório desta execução).

---

## 1. Identificação e versionamento

| Campo | Valor |
|---|---|
| Projeto | Catraca |
| Documento | `docs/PRD.md` (+ `docs/product/*`) |
| Etapa | Passo 03 — Elaboração do PRD e do grafo de dependências |
| Versão | 0.1.0 |
| Data | 2026-11-28 |
| Autor | Agente Product Architect (Claude), a pedido de Igor |
| Status | **Rascunho para revisão humana — PARCIALMENTE CONCLUÍDO** (brief ausente; ADRs `Proposed`) |
| Entradas | [requirements.md](requirements.md) v0.1.0-parcial; [architecture.md](architecture.md) v0.1.0; [architecture/](architecture/); [ADR-001..012](adrs/README.md); texto do Passo 03 [P03] |
| Próxima revisão | Quando o brief for adicionado (sugestão `docs/brief.md`) e após a revisão humana dos ADRs |

### 1.1 Convenções de origem

| Marcador | Significado |
|---|---|
| **[P01] / [P02] / [P03]** | Informação citada na instrução do passo correspondente como conteúdo do brief. **Não confirmada** no texto original. |
| **INV / RF / RNF / RE / OPEN** | Identificadores de [requirements.md](requirements.md). |
| **ASR / ADR / OPEN-A / C-xx / CONC / ASYNC / AUTHZ / G1–G7** | Identificadores de [architecture.md](architecture.md) e documentos complementares. |
| **Suposição** | Decisão deste PRD sem base no brief; precisa de confirmação. |
| **PENDENTE** | Só pode ser escrito com o brief em mãos. |

### 1.2 Identificadores criados neste PRD

| Prefixo | Uso | Exemplo |
|---|---|---|
| `F0x` | Feature de produto | F03 |
| `FND` | Entrega transversal de fundação e harness (não é feature de produto) | FND |
| `CAP-<F>-nnn` | Capacidade fornecida | CAP-F03-001 |
| `DEP-nnn` | Dependência de implementação (aresta do grafo) | DEP-006 |
| `VAL-nnn` | Dependência de validação ou integração (não ordena o grafo) | VAL-004 |
| `AC-<F>-nnn` | Critério de aceite individual | AC-F05-003 |
| `XAC-<Fa>-<Fb>-nnn` | Critério cross-feature entre duas features | XAC-F03-F06-003 |
| `XAC-M-nnn` | Critério cross-feature com três ou mais features (participantes listadas) | XAC-M-001 |
| `AC-FND-nnn` / `AC-ENG-nnn` | Critério da fundação / requisito transversal de engenharia | AC-ENG-001 |
| `W0..W6`, `IC-W4`, `HML` | Waves, checkpoint de integração da wave paralela, homologação final | IC-W4 |
| `DIV-nn`, `DEC-nn`, `OPEN-P-nn`, `PRISK-nn` | Divergências, decisões, questões em aberto e riscos deste PRD | DIV-03 |

### 1.3 Histórico

| Versão | Data | Mudança |
|---|---|---|
| 0.1.0 | 2026-11-28 | Primeira versão completa das 36 seções, sem o brief. |
| 0.1.1 | 2026-12-08 | [CHG-012](changes/CHG-012-parallel-wave-w7.md): §24.5 (W7 = F04 ∥ F05, reexecução paralela com trabalho real), AC-F04-017 e AC-F05-014. Nada retirado. |

---

## 2. Resumo executivo

O Catraca vende ingressos de pequenos eventos por dois canais (vitrine web e API de parceiros), com pagamento assíncrono por gateway simulado, check-in de uso único, cancelamento irreversível de eventos e painel de indicadores. A versão anterior falhou porque as funcionalidades estavam corretas isoladamente e erradas juntas. Por isso este PRD organiza a construção em torno das **interações**: cada dependência entre features tem pelo menos um critério cross-feature com responsável e momento de validação.

| Item | Valor |
|---|---|
| Features de produto | **7** (F01–F07), mantendo a divisão preliminar do [P03] |
| Entrega transversal de fundação | **FND** (wave W0): esquema, contratos internos compartilhados e harness mínimo |
| Waves | **7** (W0–W6); **W4 é paralela** (F04 ∥ F05) |
| Dependências de implementação | **15** (DEP-001..015), grafo acíclico |
| Dependências de validação | **9** (VAL-001..009) |
| Critérios | **101** individuais (AC-F), **58** cross-feature (XAC), **6** de fundação (AC-FND) e **26** transversais (AC-ENG) |
| Regras rastreadas | R01–R13, cada uma citada em pelo menos um critério ([§32.1](#321-regras-de-negócio)) |
| Fluxo oficial do avaliador | **0 de 18 passos mapeados** (conteúdo ausente) |

Principais decisões de decomposição: (1) manter 7 features, porque cada uma tem capacidade de produto própria e a divisão casa 1:1 com os módulos da arquitetura (F03 reúne `tickets` e `payments`); (2) criar a **fundação W0** como entrega transversal explícita, que quebra o ciclo F02↔F03 e congela os contratos usados pela wave paralela; (3) atribuir cada critério cross-feature ao contrato da feature que **conclui** a integração (a de wave mais tardia); (4) manter F06 e F07 em waves próprias por **ordem de entrega planejada**, registrando que tecnicamente poderiam começar após W3.

---

## 3. Contexto do produto

O Catraca é uma plataforma de venda de ingressos para pequenos eventos, como shows, workshops e meetups [P01][P03]. Organizadores criam e publicam eventos; participantes compram pela vitrine; parceiros compram por uma API com contrato fixo; um gateway de pagamento simulado confirma ou recusa cada compra depois de alguns segundos; o organizador faz o check-in na entrada e acompanha os indicadores.

O produto será reconstruído com Spec-Driven Development, Harness Engineering, waves, implementação paralela por agentes, avaliação independente, integração por Pull Requests e rastreabilidade entre requisitos, implementação e evidências [P03].

```mermaid
flowchart LR
    VIS["Visitante"]:::ext --> VIT["Vitrine"]:::seq
    PAR["Participante"]:::ext --> VIT
    PTN["Parceiro"]:::ext --> API["API de parceiros"]:::par
    ORG["Organizador"]:::ext --> GES["Gestão de eventos"]:::seq
    VIT --> COM["Compra e ingresso pending"]:::seq
    API --> COM
    COM --> GW["Gateway simulado"]:::ext
    GW --> COM
    ORG --> CHK["Check-in"]:::par
    ORG --> CAN["Cancelamento"]:::seq
    ORG --> PNL["Painel"]:::seq
    CAN --> COM
    classDef seq fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef par fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
    classDef ext fill:#FEF9C3,stroke:#CA8A04,color:#713F12
```

O que notar: compra pela vitrine e pela API convergem para **o mesmo** núcleo de compra; o cancelamento age sobre os ingressos criados por esse núcleo; check-in e API (azul) formam a wave paralela.

---

## 4. Problema de negócio

Organizadores de pequenos eventos precisam vender ingressos, controlar lotação e entrada e saber quanto receberam. A tentativa anterior falhou na integração [P01][P03]:

| # | Falha anterior | Invariantes afetados | Onde este PRD ataca |
|---|---|---|---|
| F1 | Venda acima da lotação | INV-001, INV-002, INV-013 | CAP-F03-001 único para os dois canais; XAC-M-005..007; XAC-F02-F03-007 |
| F2 | Check-in em evento cancelado | INV-004, INV-009 | XAC-F05-F06-001..003 |
| F3 | Estornos contados como receita | INV-007, INV-012 | XAC-F06-F07-001, XAC-M-004 |
| F4 | Falta de validações integradas | RNF-005 | 65 critérios cross-feature com responsável ([§26](#26-critérios-de-aceite-cross-feature)) |
| F5 | Agentes avaliando a própria implementação | RE-017, RE-018 | Avaliação independente ([§29](#29-estratégia-de-avaliação-independente)) |

---

## 5. Objetivos

### 5.1 Objetivos de negócio do MVP

| ID | Objetivo | Medida observável |
|---|---|---|
| OBJ-01 | Vender ingressos sem jamais exceder a lotação, pelos dois canais | Fluxo oficial de concorrência: 5 × 202 e 25 × 409 em duas rodadas (XAC-M-005) |
| OBJ-02 | Refletir corretamente o resultado assíncrono do pagamento | Tabela do gateway respeitada (AC-F03-006..010) |
| OBJ-03 | Permitir entrada apenas a quem tem direito, uma única vez | Precedência R10 e mensagens literais (AC-F05-001..009) |
| OBJ-04 | Cancelar eventos de forma irreversível e consistente | Transições em ≤ 10 s; tardias ignoradas (XAC-F03-F06-001..006) |
| OBJ-05 | Mostrar indicadores coerentes com as vendas reais | Cenário R$ 350,00 e pós-cancelamento (XAC-F03-F07-001, XAC-F06-F07-001) |
| OBJ-06 | Integrar parceiros por contrato HTTP fixo | Testes de contrato literais (AC-F04-001..016) |
| OBJ-07 | Isolar organizadores e participantes | XAC-F01-F02-001..003, XAC-F01-F03-001 |

### 5.2 Objetivos do processo de engenharia

| ID | Objetivo | Medida observável |
|---|---|---|
| OBJ-E1 | Construir por especificações rastreáveis | PRD → spec, plano e contrato por feature (AC-ENG-010, 011) |
| OBJ-E2 | Avaliar com agentes independentes | Relatórios imutáveis por avaliação (AC-ENG-012..016) |
| OBJ-E3 | Desenvolver em paralelo de verdade | Commits intercalados de F04 e F05, PRs na `main` (AC-ENG-017..019) |
| OBJ-E4 | Ambiente reproduzível pelo avaliador | Um comando para subir, um para encerrar, gates unificados (AC-ENG-001..008) |

### 5.3 Resultados esperados

Ao final, a `main` de um repositório público contém o produto funcionando localmente, todos os artefatos (PRD, specs, planos, contratos, relatórios, estado do projeto), as evidências de paralelismo e o fluxo oficial do avaliador aprovado.

---

## 6. Critérios de sucesso

O sucesso tem **duas dimensões obrigatórias**. Nenhuma é opcional e uma não compensa a outra.

| Dimensão | Definição | Como se comprova | Critérios |
|---|---|---|---|
| ✅ **Sucesso do produto** | O sistema atende integralmente às regras de negócio e aos critérios de aceite oficiais | Relatório mais recente de cada feature aprovado em todos os itens; XAC aprovados após integração real; fluxo oficial do avaliador aprovado na `main` | §25, §26, AC-ENG-026 |
| ✅ **Sucesso do processo de engenharia** | O produto é construído com especificações, agentes independentes, desenvolvimento paralelo, avaliações rastreáveis e integração verificável | Artefatos SDD na `main`; relatórios de avaliadores distintos; histórico git da wave paralela; arquivo de estado coerente | §27 |

> [!IMPORTANT]
> Os critérios de aceite **oficiais** do brief não foram lidos. Os critérios deste PRD cobrem tudo o que [P01], [P02] e [P03] trazem, mas a afirmação "atende integralmente aos critérios oficiais" só poderá ser feita após a reconciliação com o brief (OPEN-P-01).

---

## 7. Escopo

### 7.1 Funcionalidades obrigatórias do MVP

| Área | Conteúdo | Origem | Feature |
|---|---|---|---|
| Identidade | Cadastro de participante, login, logout, perfis, autorização no backend, chave de parceiro | [P02][P03] J02, R13 | F01 |
| Eventos | Criar (rascunho), editar, publicar, alterar preço e lotação, URL própria de gestão, validações (data futura, lotação inteira ≥ 1, preço > 0) | [P03] 7.15 | F02 |
| Vitrine | Listar eventos publicados e não cancelados; "Ingressos esgotados" | [P03] | F02 (+F03 para vagas) |
| Compras | Um ingresso por operação; `pending`; reserva imediata; resposta sem aguardar gateway; código único; cartão inválido rejeitado antes de criar ingresso; sem venda acima da lotação | [P03] 7.15 | F03 |
| Pagamentos | Gateway simulado assíncrono, finais 0001–0004 e outros, tempos oficiais por padrão | [P03] | F03 |
| Ingressos | Status literais `pending`, `confirmed`, `declined`, `cancelled`, `refunded`; check-in como atributo separado | [P01][P03] | FND, F03 |
| API de parceiros | 3 rotas, `X-Api-Key`, campos, status e erros fixos com precedência | [P03] 7.16 | F04 |
| Check-in | Precedência e 5 mensagens literais; uso único | [P03] R10 | F05 |
| Cancelamento | Só evento publicado; irreversível; estornos e cancelamentos em ≤ 10 s; tardias ignoradas | [P03] R11 | F06 |
| Painel | Confirmados, Pendentes, Check-ins, Vagas disponíveis, Receita, Estornados | [P03] R12 | F07 |

### 7.2 Requisitos obrigatórios de engenharia

Harness (um comando para subir, um para encerrar, gates, testes, seed idempotente com 2 organizadores e 1 participante, gateway simulado padrão, sem credenciais reais, `AGENTS.md`), SDD (PRD, spec, plano e contrato por feature), avaliação independente com relatórios imutáveis, wave paralela com evidências temporais, arquivo de estado, entrega pública na `main` com README completo. Detalhe em [§27](#27-requisitos-transversais-de-engenharia).

### 7.3 Melhorias técnicas propostas (não obrigatórias pelo brief)

Vêm da arquitetura e **não** viram critério oficial do produto; entram como critérios marcados "complementar":

| Melhoria | Origem | Tratamento |
|---|---|---|
| Fila de pagamentos durável e idempotente após reinício | [async-processing.md](architecture/async-processing.md) §1 | AC-F03-020 (complementar) |
| ArchUnit para fronteiras de módulos | ADR-009, ADR-011 | AC-FND-005 |
| Logs estruturados sem dados sensíveis | architecture §23 | AC-ENG-008 (parte), gate G7 |
| CI no GitHub Actions com os mesmos comandos | ADR-002 | Opcional; não é critério |

### 7.4 Evoluções futuras (fora do MVP)

Rate limiting na API de parceiros (ARISK-08), sessões distribuídas (ARISK-09), gestão de parceiros por tela, despublicação de eventos. **Nenhuma vira critério do MVP.**

---

## 8. Fora de escopo

Preservado integralmente conforme o [P03] (lista atribuída ao brief; confirmar no texto original):

| Item fora de escopo | Consequência para o PRD |
|---|---|
| Deploy e ambientes além do local | Nenhum critério de deploy; só ambiente local em Docker |
| Gateway de pagamento real | Só gateway simulado; nenhuma credencial real (AC-ENG-008) |
| E-mails e notificações | `buyerEmail` é só dado do ingresso; nada é enviado |
| Aplicativos mobile | Só web |
| Qualidade visual avançada | Frontend mínimo e funcional; critérios de UI só verificam conteúdo e mensagens |
| Cadastro de organizadores | Organizadores vêm da seed (resolve OPEN-A01) |
| Compra de múltiplos ingressos em uma operação | Uma compra = um ingresso (resolve OPEN-A08 / OPEN-007) |
| Mapa de assentos | Lotação é só um número |
| Cancelamento de ingresso pelo participante | Só o evento é cancelado (F06) |
| Transferência de ingressos | Ingresso não muda de dono |
| Atualizações em tempo real | Status muda ao recarregar a página; sem WebSocket/SSE |
| Tratamento avançado de fusos horários | Data de início comparada com o relógio do servidor; exibição simples (OPEN-A14) |

Além disso, **por regra deste passo**: specs individuais, planos, contratos de avaliação, código, infraestrutura e o arquivo de tracking não são produzidos aqui.

---

## 9. Atores

| ID | Ator | Tipo | Responsabilidades | Features | Restrições |
|---|---|---|---|---|---|
| 🟨 ACT-00 | Visitante | Pessoa não autenticada | Navegar pela vitrine; cadastrar-se | F01, F02 | Não compra sem conta (**Suposição**, OPEN-A12) |
| 🟨 ACT-02 | Participante | Pessoa autenticada | Comprar ingressos, acompanhar status | F01, F03 | Vê só os próprios ingressos (R13) |
| 🟨 ACT-03 | Organizador | Pessoa autenticada (seed) | Gerir os próprios eventos, check-in, cancelamento, painel | F01, F02, F05, F06, F07 | Só os próprios eventos (R13); sem auto-cadastro |
| 🟨 ACT-04 | Parceiro | Sistema externo com chave | Listar eventos, comprar, consultar ingressos | F04 | Cabeçalho `X-Api-Key` obrigatório |
| 🟨 EXT-01 | Gateway de pagamento simulado | Sistema simulado | Aprovar ou recusar de forma assíncrona conforme o final do cartão | F03 | Faz parte da entrega (adaptador interno, ADR-005); tempos oficiais por padrão |

> [!NOTE]
> O ACT-01 de [requirements.md](requirements.md) chama-se Visitante; aqui ele aparece como ACT-00 apenas para não confundir com o participante. A numeração original é preservada nas matrizes.

---

## 10. Jornadas

Jornadas marcadas com 🔀 atravessam várias features e alimentam os critérios cross-feature.

| ID | Ator | Pré-condições | Fluxo principal | Fluxos alternativos | Resultado | Features | Regras |
|---|---|---|---|---|---|---|---|
| J01 | Visitante | Há eventos publicados | Abre a vitrine; vê eventos publicados e não cancelados com vagas disponíveis; abre o detalhe | Evento esgotado aparece com "Ingressos esgotados"; rascunho e cancelado não aparecem; detalhe de rascunho → não encontrado | Vitrine mostra só o que pode ser vendido ou está esgotado | F02, F03 🔀 | R02 (indício), R07, R11 |
| J02 | Participante | Nenhuma | Cadastra-se; faz login; acessa "Meus ingressos"; faz logout | Credenciais inválidas → erro; após logout, páginas privadas exigem login | Sessão criada e encerrada | F01 | R13 |
| J03 | Organizador | Conta da seed | Login; cria evento (rascunho); edita; publica; abre a URL própria de gestão; acompanha check-in e painel | Data passada, lotação < 1 ou não inteira, preço ≤ 0 → rejeitado; redução de lotação abaixo das ocupadas → rejeitada; evento cancelado não edita | Evento publicado e operado pelo dono | F01, F02, F03 🔀 | R07, R11, R13 |
| J04 | Participante | Logado; evento publicado com vaga | Compra com cartão; recebe ingresso `pending` na hora; recarrega e vê `confirmed` ou `declined` | Sem vaga → "Ingressos esgotados"; cartão inválido → erro sem ingresso; evento indisponível → erro | Um ingresso por compra, vaga reservada | F01, F02, F03 🔀 | R07 |
| J05 | Parceiro | Chave válida | `GET /api/partner/events`; `POST .../purchases` → 202 `pending`; `GET /api/partner/tickets/{id}` até `confirmed` | 401, 422, 404 `event_not_available`, 409 `sold_out`, 404 `ticket_not_found`, na precedência fixa | Compra pelo mesmo núcleo da vitrine | F01, F02, F03, F04 🔀 | R07 |
| J06 | Gateway simulado | Ingresso `pending` | Responde após o intervalo do final do cartão; ingresso vira `confirmed` ou `declined` | Ingresso já `cancelled`/`refunded` → resposta ignorada; recusa libera vaga | Status final coerente | F03, F06 🔀 | R07, R11 |
| J07 | Organizador | Evento próprio; código em mãos | Na página de gestão informa o código; recebe a mensagem da precedência | Inválido para o evento, Evento cancelado, Não confirmado, Já utilizado | No máximo uma "Entrada liberada" por ingresso | F01, F02, F03, F05 🔀 | R10, R13 |
| J08 | Organizador | Evento próprio publicado | Cancela o evento | Rascunho → não pode ser cancelado; outro organizador → negado | Evento `cancelled` irreversível; `confirmed→refunded`, `pending→cancelled` em ≤ 10 s; some da vitrine e da API | F01, F02, F03, F04, F05, F06 🔀 | R11 |
| J09 | Organizador | Evento próprio | Abre o painel do evento | Evento cancelado → vagas 0, receita sem estornos | Seis indicadores coerentes com os ingressos | F01, F02, F03, F05, F06, F07 🔀 | R12, R13 |

---

## 11. Restrições

| ID | Restrição | Origem | Efeito no PRD |
|---|---|---|---|
| RST-01 | Contrato da API de parceiros é fixo | [P03] 7.16 | F04 só adapta; critérios literais |
| RST-02 | Status literais dos ingressos | [P01][P03] | AC-FND-001, AC-F04-015 |
| RST-03 | Tempos oficiais do gateway por padrão; tempos reduzidos só em teste | [P03] | AC-F03-011 |
| RST-04 | Mensagens literais e ordem do check-in | [P03] R10 | AC-F05-001..008 |
| RST-05 | Ambiente do avaliador: Linux ou macOS com Docker, Git e Node.js LTS | [P02] | AC-ENG-001 |
| RST-06 | Esforço de referência: 8 a 12 horas | [P02] | Documentação e features proporcionais; PRISK-10 |
| RST-07 | Nenhuma transação aberta aguardando o gateway | [P02] | AC-F03-002 |
| RST-08 | Sem microserviços, brokers, Kubernetes, CQRS ou Event Sourcing sem necessidade | [P02] | Nenhuma feature introduz infraestrutura extra |
| RST-09 | Nenhuma feature aprovada antes de implementada e avaliada | [P03] §5 | Todos os critérios estão "não executados" |
| RST-10 | Não usar mocks como evidência definitiva de integração | [P03] 7.14 | XAC exigem features reais integradas |

---

## 12. Referências arquiteturais

| Tema | Fonte | Status |
|---|---|---|
| Estilo: monólito modular | [ADR-001](adrs/ADR-001-architecture-style.md) | Proposed |
| Stack: Java + Spring Boot + JDBC + PostgreSQL + React/TS + Nginx + Compose | [ADR-002](adrs/ADR-002-technology-stack.md) | Proposed |
| Dados: 5 tabelas, ocupação derivada, preço histórico no ingresso | [ADR-003](adrs/ADR-003-data-persistence.md), [data-model.md](architecture/data-model.md) | Proposed |
| Concorrência: lock na linha do evento, `READ COMMITTED` | [ADR-004](adrs/ADR-004-concurrency-control.md), [concurrency.md](architecture/concurrency.md) | Proposed |
| Pagamentos: `payment_jobs` + worker | [ADR-005](adrs/ADR-005-async-payments.md), [async-processing.md](architecture/async-processing.md) | Proposed |
| Estados: `TicketLifecycle` único com UPDATE condicional | [ADR-006](adrs/ADR-006-state-machine.md) | Proposed |
| Cancelamento em transação única | [ADR-007](adrs/ADR-007-event-cancellation.md) | Proposed |
| Segurança: sessão + CSRF, API Key, dono no `WHERE`, 404 para alheio | [ADR-008](adrs/ADR-008-security.md), [security.md](architecture/security.md) | Proposed |
| Integração: APIs por módulo, portas, fundação compartilhada | [ADR-009](adrs/ADR-009-module-integration.md), [integration-contracts.md](architecture/integration-contracts.md) | Proposed |
| Painel por consulta única | [ADR-010](adrs/ADR-010-dashboard-consistency.md) | Proposed |
| Testes e gates G1–G7 | [ADR-011](adrs/ADR-011-testing-strategy.md), [testing-strategy.md](architecture/testing-strategy.md) | Proposed |
| Infraestrutura local e isolamento por worktree | [ADR-012](adrs/ADR-012-local-infrastructure.md) | Proposed |

> [!CAUTION]
> **Todos os ADRs estão `Proposed`.** Este PRD usa a arquitetura como base de planejamento, mas **não** a trata como aprovada. O item "Decisões arquiteturais relevantes aprovadas" da [Definition of Ready](#30-definition-of-ready) está **não atendido para todas as features**. Decisões que afetam o PRD: ADR-004/005/006/007 (núcleo de integridade dos critérios F03/F05/F06), ADR-009 (fundação W0 e quebra do ciclo F02↔F03), ADR-012 (isolamento da wave paralela), ADR-008 (404 × 403 nos critérios de isolamento) e ADR-003 (coluna `buyer_email`, DEC-05). Ver [§34](#34-decisões-em-aberto).

### 12.1 Divergências entre artefatos

Nenhum artefato anterior foi alterado. As divergências ficam registradas para revisão.

| ID | Divergência | Documentos afetados | Impacto | Resolução proposta |
|---|---|---|---|---|
| DIV-01 | Brief ausente; [P03] traz conteúdo antes PENDENTE (campos da API, `X-Api-Key`, mensagens do check-in, fora de escopo, seed) | requirements.md §8, §15, §17, §19; architecture.md §20, §27.3 | Critérios usam [P03] como fonte provisória | Revisar requirements v1.0 e arquitetura quando o brief chegar |
| DIV-02 | Contrato de parceiros: [P03] define `X-Api-Key` e campos; arquitetura dizia PENDENTE | integration-contracts.md §5.2; OPEN-A05 | Fecha parte de OPEN-A05; formato do corpo de erro e formatos de tipo continuam pendentes | Atualizar integration-contracts no próximo ciclo |
| DIV-03 | [P03]: listagem inclui eventos **esgotados**; arquitetura (C-03, §21) e RF-010 falam em "publicados com vagas disponíveis" | integration-contracts.md C-03; architecture.md §21; requirements.md RF-010 | Leitura literal da arquitetura esconderia eventos esgotados, violando o contrato | Adotar [P03]: listar publicados não cancelados, inclusive com `availableSeats = 0`; vitrine exibe "Ingressos esgotados" |
| DIV-04 | `buyerEmail` agora conhecido; data-model previa coluna na migration da feature da API | data-model.md §2.3; architecture.md §25 | F04 alteraria o módulo `tickets` durante a wave paralela | DEC-05: coluna `buyer_email` e campo no comando de compra entram na FND/F03; requer atualização do ADR-003 |
| DIV-05 | Waves do [P03] começam em F01; arquitetura recomenda fundação antes (ARISK-04, ADR-009) | [P03] 7.10; architecture.md §25 | Sem fundação, F02 dependeria de F03 (ciclo) | DEC-02: W0 = FND, entrega transversal |
| DIV-06 | Fora de escopo do [P03] confirma suposições: sem cadastro de organizador, uma compra = um ingresso, sem tempo real | OPEN-A01, A08, A14; OPEN-001/007 | Reduz incerteza | Tratar como resolvido provisoriamente, confirmar no brief |
| DIV-07 | Seed: [P03] exige 2 organizadores e 1 participante; arquitetura deixava lista pendente | architecture.md §24 | Define AC-ENG-006 | Adotar; eventos de exemplo na seed seguem PENDENTES |
| DIV-08 | [P03] J07 confirma que o organizador faz o check-in | OPEN-003 | Fecha OPEN-003 provisoriamente | Adotar |
| DIV-09 | [P03] usa R02 no exemplo "Evento em rascunho não aparece na vitrine" | requirements.md §8 (R02 PENDENTE) | Indício de que R02 trata de visibilidade de rascunho | Registrar como indício, sem preencher R02 |
| DIV-10 | F06 e F07 dependem tecnicamente só de F01–F03; [P03] as coloca em W5 e W6 | [P03] 7.10 | Ordem planejada, não técnica | DEC-06: manter W5/W6 e documentar a alternativa |
| DIV-11 | Local da "substituição do campo de check-in pela mensagem Evento cancelado": [P03] não diz qual tela | architecture.md §17 (UI de gestão) | AC-F05-013 depende disso | OPEN-P-07 |

---

## 13. Visão geral das features

A divisão preliminar do [P03] foi **mantida**. Avaliação feita:

| Alternativa | Análise | Decisão |
|---|---|---|
| Separar F03 em "Compra" e "Pagamentos" | A compra agenda o pagamento na mesma transação (ADR-005); separar criaria uma dependência sequencial sem ganho de paralelismo e dividiria a máquina de estados | Rejeitada |
| Unir F05 e F06 | Responsabilidades e riscos diferentes; F05 é necessária na wave paralela | Rejeitada |
| Unir F02 e F07 | Painel é somente leitura com regras próprias (R12) | Rejeitada |
| Feature de fundação | Fundação não tem capacidade de produto, mas é pré-condição real (ciclo F02↔F03, contratos congelados para W4) | Criada como **entrega transversal FND**, não como feature |

```mermaid
flowchart TB
    FND["FND Fundação e harness"]:::fnd
    F01["F01 Identidade"]:::seq
    F02["F02 Eventos e vitrine"]:::seq
    F03["F03 Compras e pagamentos"]:::seq
    F04["F04 API de parceiros"]:::par
    F05["F05 Check-in"]:::par
    F06["F06 Cancelamento"]:::seq
    F07["F07 Painel"]:::seq
    FND --- F01
    classDef fnd fill:#F3F4F6,stroke:#6B7280,color:#1F2937
    classDef seq fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef par fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
```

| Feature | Objetivo | Módulos (arquitetura) | Wave | Critérios individuais |
|---|---|---|---|---|
| ⬜ FND | Esquema, contratos internos compartilhados e harness mínimo | `shared` + partes de `events`, `tickets` | W0 | AC-FND-001..006 |
| 🟩 F01 | Identidade, sessão, perfis, chave de parceiro | `identity` | W1 | AC-F01-001..009 |
| 🟩 F02 | Ciclo de vida do evento, dados comerciais, vitrine | `events` | W2 | AC-F02-001..016 |
| 🟩 F03 | Compra única para os dois canais, ingressos, gateway assíncrono | `tickets`, `payments` | W3 | AC-F03-001..020 |
| 🟦 F04 | Adaptar a compra ao contrato HTTP fixo | `partnerapi` | W4 | AC-F04-001..016 |
| 🟦 F05 | Validar e registrar a entrada | `checkin` | W4 | AC-F05-001..013 |
| 🟩 F06 | Cancelar evento e transicionar ingressos | `cancellation` | W5 | AC-F06-001..011 |
| 🟩 F07 | Indicadores consolidados | `dashboard` | W6 | AC-F07-001..016 |

> [!NOTE]
> Feature ≠ módulo. F01 usa só `identity`, mas F03 usa `tickets` e `payments`, e quase todas as features tocam o frontend em `src/features/<x>`. A coincidência 1:1 com módulos de backend é conveniente, não obrigatória.

---

### 13.1 FND — Fundação e harness (entrega transversal)

| Campo | Conteúdo |
|---|---|
| Natureza | Entrega transversal de engenharia, **não** é feature de produto. Justificativa explícita: [ADR-009](adrs/ADR-009-module-integration.md), ARISK-04 e a quebra do ciclo F02↔F03 ([integration-contracts.md §3](architecture/integration-contracts.md#3-fronteira-events--tickets-gestão-antes-da-compra)) |
| Escopo | Esquema base (`users`, `events`, `tickets` com `buyer_email` (DEC-05), `payment_jobs`, `partner_credentials`); enums com os status literais; `Money`, `Clock`, modelo de erro; `EventLocks` (C-04); `OccupancyQuery` declarada em `events` e implementada em `tickets` (C-05); `TicketLifecycle` com **todas** as transições da matriz (C-10); `TicketQueries` (C-09); `SecurityConfig` por prefixo de rota; regras ArchUnit; harness mínimo (subir, encerrar, gates, seed vazia idempotente); cliente HTTP do frontend; `AGENTS.md` inicial |
| Fora de escopo | Qualquer regra de produto exposta ao usuário (telas, rotas de negócio, compra, check-in, cancelamento, indicadores) |
| Provides | CAP-FND-001..006 ([§21](#21-provides-e-consumes)) |
| Critérios | AC-FND-001..006 e AC-ENG-001..009 (parciais) |
| Wave | W0 (sequencial) |
| Riscos | Crescer demais e acumular regra de negócio sem avaliação (PRISK-02) |
| Evidências | Gates G1–G3 verdes; testes unitários da matriz de transições; relatório de avaliação independente da FND |

---

## 14. F01 — Identidade, autenticação e autorização

| Campo | Conteúdo |
|---|---|
| ID | F01 |
| Nome | Identidade, autenticação e autorização |
| Objetivo | Garantir que cada requisição saiba **quem** é o ator e **o que** ele pode fazer, com isolamento verificável |
| Descrição | Cadastro de participante, login e logout por sessão, perfis (participante, organizador), contas da seed, autenticação de parceiro por `X-Api-Key` e mecanismos de autorização reutilizáveis pelas outras features |
| Atores | Visitante, Participante, Organizador, Parceiro |
| Escopo | Cadastro de participante; login; logout; `GET /api/auth/me` (proposta arquitetural); verificação de papel por prefixo de rota; `CurrentActor`; `PartnerAuthenticator`; contas da seed (2 organizadores, 1 participante) e chave de parceiro; páginas de login e cadastro |
| Fora de escopo | Isolamento concreto de **eventos** (F02, F05, F06, F07) e de **ingressos** (F03); cadastro de organizadores (fora do MVP); gestão de parceiros |
| Regras | R13 (autorização no backend e isolamento) [P02] |
| Requisitos | RF-001, RF-002; RNF-001, RNF-002, RNF-003; RE-011 (seed) |
| Invariantes | Ator nunca vem do corpo da requisição; INV-011 e INV-014 dependem dos mecanismos de F01 |
| Provides | CAP-F01-001 Identidade autenticada · CAP-F01-002 Verificação de perfil · CAP-F01-003 Autenticação de parceiro · CAP-F01-004 Cadastro e sessão de participante · CAP-F01-005 Contas e chave da seed |
| Consumes | CAP-FND-001, CAP-FND-006 |
| Dependências | Nenhuma feature (só FND) |
| Critérios de aceite | AC-F01-001..009 ([§25.1](#251-f01)) |
| Critérios cross-feature | Fornece para XAC-F01-F02-*, XAC-F01-F03-*, XAC-F01-F04-001, XAC-F01-F05-001, XAC-F01-F06-001, XAC-F01-F07-001, XAC-M-001 |
| Wave | W1 |
| Riscos | Rota nova sem verificação de papel (RISK-006); resposta 404 × 403 indefinida (OPEN-A02) |
| Evidências esperadas | Testes de integração por rota com cada papel; E2E de cadastro/login/logout; seed executada duas vezes |

**Fronteira de F01**

| Aspecto | Definição |
|---|---|
| Responsável pela regra | F01: quem é o ator e qual o papel. Cada feature de recurso: **posse** (dono no `WHERE`) |
| Responsável pela alteração de estado | F01 escreve só `users` e `partner_credentials` |
| Consumidores | Todas as features |
| Dados compartilhados | `Actor{id, role}`, `Partner{id}` |
| Sobreposições possíveis | Checagem de posse reimplementada dentro de F01 ou checagem de papel duplicada nas features |
| Risco de duplicação | Baixo, se `SecurityConfig` for fechado por prefixo na FND |
| Estratégia de integração | XAC de isolamento em cada feature consumidora (dois organizadores e dois participantes reais) |

---

## 15. F02 — Gestão de eventos e vitrine

| Campo | Conteúdo |
|---|---|
| ID | F02 |
| Nome | Gestão de eventos e vitrine |
| Objetivo | Permitir que o organizador crie, edite e publique eventos válidos e que o público veja apenas o que está à venda ou esgotado |
| Descrição | Ciclo de vida `draft → published` (o `published → cancelled` pertence a F06), dados comerciais (preço vigente, lotação, data de início), URL própria de gestão, vitrine pública e a consulta compartilhada de eventos publicados usada pela API |
| Atores | Organizador, Visitante, Participante |
| Escopo | Criar (nasce rascunho), editar, publicar; alterar preço e lotação; rejeitar data passada (criação e edição), lotação não inteira ou < 1, preço ≤ 0; rejeitar redução de lotação abaixo das vagas ocupadas (usando `OccupancyQuery`); listar só os eventos do organizador; página de gestão com URL própria e pontos de extensão para check-in, cancelamento e painel; vitrine e detalhe público; exibição "Ingressos esgotados" quando vagas disponíveis = 0 |
| Fora de escopo | Compra e contagem de ocupação (F03); transição para `cancelled` (F06); check-in (F05); indicadores (F07); despublicação (não prevista) |
| Regras | R02 (indício [P03]); R07 (redução de lotação); R11 (bloqueio de edição/republicação após cancelamento, garantido pela máquina de estados); R13 |
| Requisitos | RF-003..RF-011; RNF-001, RNF-004 |
| Invariantes | INV-001 (no lado da lotação), INV-006, INV-008 (preço só afeta compras futuras), INV-011 |
| Provides | CAP-F02-001 Eventos publicados e não cancelados · CAP-F02-002 Condições comerciais do evento · CAP-F02-003 Evento do organizador com posse · CAP-F02-004 Gestão do evento · CAP-F02-005 Página de gestão com URL própria |
| Consumes | CAP-F01-001, CAP-F01-002, CAP-FND-002, CAP-FND-003 |
| Dependências | F01 (DEP-001) |
| Critérios de aceite | AC-F02-001..016 ([§25.2](#252-f02)) |
| Critérios cross-feature | XAC-F01-F02-001..003 (responsável); fornece para XAC-F02-F03-*, XAC-F02-F04-001, XAC-F02-F05-001, XAC-F02-F06-*, XAC-F02-F07-001 |
| Wave | W2 |
| Riscos | Redução de lotação só testada com fixture até W3 (PRISK-05); C-03 lido como "só com vagas" (DIV-03); página de gestão vira arquivo compartilhado (PRISK-07) |
| Evidências esperadas | Integração com PostgreSQL real (validações, posse, redução com ocupação por fixture); E2E de criação, publicação e vitrine |

**Fronteira de F02**

| Aspecto | Definição |
|---|---|
| Responsável pela regra | Validade dos dados do evento; transições `draft→published`; regra "nova lotação ≥ ocupadas" (consulta a ocupação pela porta, não conta ingressos) |
| Responsável pela alteração de estado | Escreve `events`, exceto `status='cancelled'` (só via `EventCancellation`, chamado por F06) |
| Consumidores | F03 (condições comerciais sob lock), F04 (listagem), F05/F06/F07 (posse e página de gestão) |
| Dados compartilhados | `EventSnapshot{id, organizerId, status, capacity, priceCents, startsAt}`; lista de publicados com vagas disponíveis |
| Sobreposições possíveis | F04 filtrar eventos por conta própria; F07 recalcular vagas de outro jeito |
| Risco de duplicação | Médio: "vagas disponíveis" aparece na vitrine, na API e no painel. Regra única: `capacity − (pending+confirmed)`, 0 se cancelado, via `OccupancyQuery` |
| Estratégia de integração | Contagem de ocupação vem da FND; validação real com F03 em XAC-F02-F03-004/007 |

---

## 16. F03 — Compra de ingressos e pagamentos

| Campo | Conteúdo |
|---|---|
| ID | F03 |
| Nome | Compra de ingressos e pagamentos |
| Objetivo | Vender um ingresso por operação sem exceder a lotação e refletir o resultado assíncrono do pagamento |
| Descrição | Núcleo de compra único (`PurchaseService`) usado pela vitrine e pela API; ingresso nasce `pending` e ocupa vaga na mesma transação; gateway simulado agenda a resposta; worker aplica `confirmed` ou `declined` só se o ingresso ainda estiver `pending`; "Meus ingressos" do participante |
| Atores | Participante, Gateway simulado (e Parceiro, indiretamente via F04) |
| Escopo | Compra pela vitrine; validação do cartão antes de criar o ingresso; código único; preço histórico; rejeição por evento indisponível e por falta de vagas; gateway com finais 0001–0004 e outros, tempos oficiais por padrão; aplicação condicional e idempotente do resultado; liberação de vaga na recusa; listagem e detalhe dos ingressos do participante |
| Fora de escopo | Contrato HTTP de parceiros (F04); check-in (F05); transição por cancelamento (F06); múltiplos ingressos por compra; cancelamento pelo participante; gateway real |
| Regras | R07 [P02]; R11 (resposta tardia, lado do pagamento); R13 (ingressos do participante) |
| Requisitos | RF-012..RF-019, RF-021; RNF-002, RNF-004, RNF-006, RNF-009, RNF-011 |
| Invariantes | INV-001, INV-002, INV-003, INV-005, INV-007 (lado do worker), INV-008, INV-013, INV-014 |
| Provides | CAP-F03-001 Compra transacional · CAP-F03-002 Ingressos emitidos e consultáveis · CAP-F03-003 Ocupação real e vagas disponíveis · CAP-F03-004 Pagamento assíncrono com aplicação condicional · CAP-F03-005 Preço histórico por ingresso |
| Consumes | CAP-F01-001, CAP-F01-002, CAP-F02-001, CAP-F02-002, CAP-FND-002..005 |
| Dependências | F01 (DEP-002), F02 (DEP-003) |
| Critérios de aceite | AC-F03-001..020 ([§25.3](#253-f03)) |
| Critérios cross-feature | XAC-F01-F03-001..002, XAC-F02-F03-001..007 (responsável); fornece para F04, F05, F06, F07 |
| Wave | W3 |
| Riscos | Overbooking (RISK-002); transação esperando o gateway; modo rápido vazar para o padrão (PRISK-09) |
| Evidências esperadas | Integração e concorrência contra PostgreSQL real (CONC em nível de serviço); ASYNC-01..07; E2E de compra pela vitrine |

**Fronteira de F03**

| Aspecto | Definição |
|---|---|
| Responsável pela regra | Disponibilidade de vaga, validade do cartão, preço histórico, resultado do pagamento |
| Responsável pela alteração de estado | Criação de ingresso e `pending→confirmed/declined`, sempre via `TicketLifecycle` (FND); `payment_jobs` |
| Consumidores | F04 (compra e consulta), F05 (ingresso por código), F06 (aplicação condicional), F07 (ocupação e preços) |
| Dados compartilhados | `PurchaseResult`, `TicketView{id, code, eventId, status, checkedIn, priceCents, channel}` |
| Sobreposições possíveis | F04 criar caminho próprio de compra; F06 escrever ingressos fora do `TicketLifecycle` |
| Risco de duplicação | Alto se não controlado (RISK-004); controlado por `PurchaseService` único e ArchUnit |
| Estratégia de integração | F04 consome o mesmo serviço; XAC-M-005/006 provam a mesma lotação nos dois canais |

---

## 17. F04 — API de parceiros

| Campo | Conteúdo |
|---|---|
| ID | F04 |
| Nome | API de parceiros |
| Objetivo | Permitir que parceiros vendam ingressos pelo contrato HTTP fixo, com as mesmas regras da vitrine |
| Descrição | Adaptador HTTP de `/api/partner/*`: autenticação por `X-Api-Key`, DTOs próprios com os campos literais, mapeamento de `PurchaseResult` para status e códigos, ordem de precedência fixa |
| Atores | Parceiro |
| Escopo | `GET /api/partner/events`; `POST /api/partner/events/{eventId}/purchases`; `GET /api/partner/tickets/{ticketId}`; erros `unauthorized`, `invalid_request`, `event_not_available`, `sold_out`, `ticket_not_found` |
| Fora de escopo | Qualquer lógica própria de compra, pagamento, lotação ou filtro de eventos; vínculo da compra com contas de participante; gestão de parceiros |
| Regras | R07 (via F03); contrato fixo [P03] 7.16 |
| Requisitos | RF-002, RF-020, RF-021, RF-022; RNF-003 |
| Invariantes | INV-013; não alterar o contrato |
| Provides | CAP-F04-001 Contrato HTTP de parceiros |
| Consumes | CAP-F01-003, CAP-F02-001, CAP-F03-001, CAP-F03-002, CAP-F03-003 |
| Dependências | F01 (DEP-004), F02 (DEP-005), F03 (DEP-006) |
| Critérios de aceite | AC-F04-001..016 ([§25.4](#254-f04)) |
| Critérios cross-feature | XAC-F01-F04-001, XAC-F02-F04-001, XAC-F03-F04-001..005, XAC-F04-F05-002, XAC-M-001, XAC-M-005, XAC-M-006 (responsável) |
| Wave | W4 (paralela com F05) |
| Riscos | Contrato "melhorado" pelo framework (RISK-007); formato do corpo de erro e de `startsAt` desconhecidos (OPEN-P-04) |
| Evidências esperadas | Testes de contrato literais via HTTP real; script do fluxo oficial de concorrência (CONC-01/02) |

**Fronteira de F04**

| Aspecto | Definição |
|---|---|
| Responsável pela regra | Só formato HTTP e ordem das validações de autenticação e corpo; disponibilidade e lotação são de F03 |
| Responsável pela alteração de estado | Nenhuma escrita direta |
| Consumidores | Parceiros externos |
| Dados compartilhados | Mesmos ingressos e eventos da vitrine |
| Sobreposições possíveis | Validar lotação no adaptador; filtrar ingressos por parceiro (o [P02] exige "qualquer canal") |
| Risco de duplicação | Alto se o adaptador reimplementar regras; ArchUnit proíbe `partnerapi` de acessar persistência |
| Estratégia de integração | IC-W4 com F05; XAC-M-005 em ambiente completo |

---

## 18. F05 — Check-in de participantes

| Campo | Conteúdo |
|---|---|
| ID | F05 |
| Nome | Check-in de participantes |
| Objetivo | Liberar a entrada só a quem tem direito, uma única vez, com mensagens literais |
| Descrição | Seção de check-in na página de gestão do evento; o organizador informa o código; o backend aplica a precedência R10 e marca `checkedIn` sem mudar o status |
| Atores | Organizador |
| Escopo | Precedência e mensagens literais: 1 "Ingresso inválido para este evento", 2 "Evento cancelado", 3 "Ingresso não confirmado", 4 "Ingresso já utilizado", 5 "Entrada liberada"; uso único sob concorrência; isolamento por organizador; exibição "Evento cancelado" no lugar do campo de check-in (alternativa autorizada) |
| Fora de escopo | Cancelamento (F06); mudança de status do ingresso; check-in por parceiro ou participante |
| Regras | R10 [P03]; R13 |
| Requisitos | RF-023, RF-024; RNF-008 |
| Invariantes | INV-009, INV-010, INV-015 |
| Provides | CAP-F05-001 Registro de check-in · CAP-F05-002 Atributo `checkedIn` atualizado |
| Consumes | CAP-F01-001, CAP-F01-002, CAP-F02-003, CAP-F02-005, CAP-F03-002, CAP-FND-002, CAP-FND-004 |
| Dependências | F01 (DEP-007), F02 (DEP-008), F03 (DEP-009) |
| Critérios de aceite | AC-F05-001..013 ([§25.5](#255-f05)) |
| Critérios cross-feature | XAC-F01-F05-001, XAC-F02-F05-001, XAC-F03-F05-001..005, XAC-F04-F05-001 (responsável) |
| Wave | W4 (paralela com F04) |
| Riscos | Check-in dentro da janela de cancelamento (RISK-005); entrada dupla; mensagens alteradas |
| Evidências esperadas | Testes unitários de precedência (todas as combinações); integração com PostgreSQL; CONC-05; E2E com as 5 mensagens |

**Fronteira de F05**

| Aspecto | Definição |
|---|---|
| Responsável pela regra | Precedência R10 e uso único |
| Responsável pela alteração de estado | `checked_in` via `TicketLifecycle.markCheckedIn` (FND); nunca `status` |
| Consumidores | F04 (campo `checkedIn`), F07 (indicador Check-ins) |
| Dados compartilhados | `tickets.checked_in`, `checked_in_at` |
| Sobreposições possíveis | F06 tentar bloquear check-in por conta própria |
| Risco de duplicação | Baixo: F05 lê o status do evento sob lock; F06 não toca check-in |
| Estratégia de integração | IC-W4 (ingresso da API); W5 (evento cancelado) |

---

## 19. F06 — Cancelamento de eventos e estornos

| Campo | Conteúdo |
|---|---|
| ID | F06 |
| Nome | Cancelamento de eventos e estornos |
| Objetivo | Encerrar um evento publicado de forma irreversível, sem deixar ingressos válidos nem receita indevida |
| Descrição | Ação de cancelar na página de gestão; transação única que leva o evento a `cancelled` e os ingressos `confirmed→refunded` e `pending→cancelled` |
| Atores | Organizador; Gateway simulado (respostas tardias) |
| Escopo | Cancelar evento publicado; irreversibilidade; remoção da vitrine e da API; bloqueio de compra, edição e republicação; estornos e cancelamentos em ≤ 10 s; proteção contra respostas tardias |
| Fora de escopo | Cancelamento de ingresso pelo participante; reembolso real; notificações; cancelar rascunho (R11: só evento publicado) |
| Regras | R11 [P03]; R13 |
| Requisitos | RF-019, RF-025, RF-026; RNF-010 |
| Invariantes | INV-004, INV-005, INV-006, INV-007, INV-012, INV-T01 |
| Provides | CAP-F06-001 Cancelamento irreversível de evento · CAP-F06-002 Transição em lote dos ingressos |
| Consumes | CAP-F01-001, CAP-F01-002, CAP-F02-003, CAP-F02-005, CAP-F03-002, CAP-F03-004, CAP-FND-002, CAP-FND-004 |
| Dependências | F01 (DEP-010), F02 (DEP-011), F03 (DEP-012) |
| Critérios de aceite | AC-F06-001..011 ([§25.6](#256-f06)) |
| Critérios cross-feature | XAC-F01-F06-001, XAC-F02-F06-001..004, XAC-F03-F06-001..006, XAC-F04-F06-001, XAC-F05-F06-001..003, XAC-M-002, XAC-M-007 (responsável) |
| Wave | W5 |
| Riscos | Corrida com o worker (RISK-003); mecanismo paralelo à máquina de estados |
| Evidências esperadas | Integração (mesmo commit); ASYNC-04; CONC-06; E2E |

**Fronteira de F06**

| Aspecto | Definição |
|---|---|
| Responsável pela regra | Quando um evento pode ser cancelado e o destino de cada ingresso |
| Responsável pela alteração de estado | `events.status='cancelled'` via `EventCancellation` (F02/FND) e lote via `TicketLifecycle.cancelAllForEvent` (FND) |
| Consumidores | F03 (compra rejeitada), F04, F05, F07 (leem o novo estado) |
| Dados compartilhados | `events.status`, `tickets.status` |
| Sobreposições possíveis | Bloqueios redundantes em F03/F05 baseados em outro campo |
| Risco de duplicação | Médio; todos leem `events.status` sob lock (protocolo único) |
| Estratégia de integração | XAC validados em W5 com F03, F04 e F05 reais |

---

## 20. F07 — Painel de gestão e indicadores

| Campo | Conteúdo |
|---|---|
| ID | F07 |
| Nome | Painel de gestão e indicadores |
| Objetivo | Mostrar ao organizador números coerentes com as vendas e ingressos reais |
| Descrição | Página do painel do evento com seis indicadores calculados por uma consulta única sobre os ingressos |
| Atores | Organizador |
| Escopo | Confirmados = `confirmed`; Pendentes = `pending`; Check-ins = `confirmed` com `checkedIn`; Vagas disponíveis = lotação − (`pending`+`confirmed`), 0 se cancelado; Receita = soma do preço histórico dos `confirmed`; Estornados = `refunded` (definições [P02] §18, nomes [P03]) |
| Fora de escopo | Tabela própria de agregados; atualização em tempo real; gráficos; exportação |
| Regras | R12 [P03]; R13 |
| Requisitos | RF-027, RF-028 |
| Invariantes | INV-008, INV-012 |
| Provides | CAP-F07-001 Indicadores do evento |
| Consumes | CAP-F01-001, CAP-F01-002, CAP-F02-003, CAP-F02-005, CAP-F03-003, CAP-F03-005 |
| Dependências | F01 (DEP-013), F02 (DEP-014), F03 (DEP-015) |
| Critérios de aceite | AC-F07-001..016 ([§25.7](#257-f07)) |
| Critérios cross-feature | XAC-F01-F07-001, XAC-F02-F07-001, XAC-F03-F07-001..003, XAC-F05-F07-001, XAC-F06-F07-001, XAC-M-003, XAC-M-004, XAC-M-008 (responsável) |
| Wave | W6 |
| Riscos | Fonte de verdade paralela; receita com preço atual; estornos contados (F3) |
| Evidências esperadas | Integração com cenário R$ 350,00; E2E do painel |

**Fronteira de F07**

| Aspecto | Definição |
|---|---|
| Responsável pela regra | Fórmula de cada indicador |
| Responsável pela alteração de estado | Nenhuma (somente leitura, `READ ONLY`) |
| Consumidores | Organizador |
| Dados compartilhados | `tickets.status`, `checked_in`, `price_cents`; `events.capacity`, `events.status` |
| Sobreposições possíveis | Recalcular vagas diferente da vitrine |
| Risco de duplicação | Médio; mitigado por XAC-F03-F07-003 (mesmo número nos três lugares) |
| Estratégia de integração | Validação final em W6 com todas as features reais |

---

## 21. Provides e Consumes

Ficha completa de cada capacidade (descrição, comportamento garantido, restrições, contrato, disponibilidade e consequências da indisponibilidade): [product/capability-matrix.md](product/capability-matrix.md). Abaixo, a matriz consolidada.

### 21.1 Matriz consolidada de capacidades

| Capacidade | Nome | Provedor | Consumidores | Contrato arquitetural | Critério de aceite | Disponível em |
|---|---|---|---|---|---|---|
| CAP-FND-001 | Esquema base e status literais | ⬜ FND | todas | data-model.md, ADR-003 | AC-FND-001 | fim de W0 |
| CAP-FND-002 | Protocolo de lock do evento | ⬜ FND | F02, F03, F05, F06 | C-04 `EventLocks`, ADR-004 | AC-FND-003 | fim de W0 |
| CAP-FND-003 | Contagem de ocupação (`pending`+`confirmed`) | ⬜ FND | F02, F03 | C-05 `OccupancyQuery` | AC-FND-004 | fim de W0 |
| CAP-FND-004 | Transições de ingresso centralizadas | ⬜ FND | F03, F05, F06 | C-10 `TicketLifecycle`, ADR-006 | AC-FND-002 | fim de W0 |
| CAP-FND-005 | Leitura de ingressos | ⬜ FND | F03, F04, F05 | C-09 `TicketQueries` | AC-FND-001 | fim de W0 |
| CAP-FND-006 | Harness e convenções (erro, rotas, segurança por prefixo, `Money`, `Clock`) | ⬜ FND | todas | ADR-009, ADR-011, ADR-012 | AC-FND-005, AC-FND-006, AC-ENG-001..005 | fim de W0 |
| CAP-F01-001 | Identidade do usuário autenticado | 🟩 F01 | F02, F03, F05, F06, F07 | C-01 `CurrentActor` | AC-F01-002, AC-F01-009 | fim de W1 |
| CAP-F01-002 | Verificação de perfil | 🟩 F01 | F02, F03, F05, F06, F07 | `SecurityConfig` por prefixo, ADR-008 | AC-F01-006 | fim de W1 |
| CAP-F01-003 | Autenticação de parceiro por `X-Api-Key` | 🟩 F01 | F04 | C-02 `PartnerAuthenticator` | AC-F01-007 | fim de W1 |
| CAP-F01-004 | Cadastro e sessão de participante | 🟩 F01 | F03 (comprador) | security.md §3 | AC-F01-001..004 | fim de W1 |
| CAP-F01-005 | Contas e chave da seed | 🟩 F01 | F02..F07 (testes e avaliador) | architecture.md §24 | AC-F01-005, AC-ENG-006 | fim de W1 |
| CAP-F02-001 | Eventos publicados e não cancelados (com vagas disponíveis, inclusive esgotados) | 🟩 F02 | F03, F04 | C-03 `EventQueries` (com DIV-03) | AC-F02-001, 007, 008 | fim de W2 |
| CAP-F02-002 | Condições comerciais do evento | 🟩 F02 | F03 | C-04 `EventSnapshot` | AC-F02-002, 010, 011 | fim de W2 |
| CAP-F02-003 | Evento do organizador com posse | 🟩 F02 | F05, F06, F07 | `findOwned` / `lockOwned*`, ADR-008 | AC-F02-013, 014 | fim de W2 |
| CAP-F02-004 | Gestão do evento (criar, editar, publicar, preço, lotação) | 🟩 F02 | F06 (bloqueio pós-cancelamento é verificado aqui) | events.application | AC-F02-002..012 | fim de W2 |
| CAP-F02-005 | Página de gestão com URL própria e pontos de extensão | 🟩 F02 | F05, F06, F07 | architecture.md §21 | AC-F02-009 | fim de W2 |
| CAP-F03-001 | Compra transacional de ingresso | 🟩 F03 | F04 | C-06 `PurchaseService` | AC-F03-001..005, 012, 013 | fim de W3 |
| CAP-F03-002 | Ingressos emitidos e consultáveis (id, código, dono) | 🟩 F03 | F04, F05, F06 | C-09 sobre ingressos reais | AC-F03-003, 015, 016 | fim de W3 |
| CAP-F03-003 | Ocupação real e vagas disponíveis | 🟩 F03 | F04, F07 | C-05 com ingressos reais | AC-F03-001, 007, 018 | fim de W3 |
| CAP-F03-004 | Pagamento assíncrono com aplicação condicional | 🟩 F03 | F06 | C-07, C-08, C-11, ADR-005 | AC-F03-006..011, 017 | fim de W3 |
| CAP-F03-005 | Preço histórico por ingresso | 🟩 F03 | F07 | data-model.md `price_cents` | AC-F03-014 | fim de W3 |
| CAP-F04-001 | Contrato HTTP de parceiros | 🟦 F04 | Parceiro externo | integration-contracts.md §5 + [P03] 7.16 | AC-F04-001..016 | fim de W4 (IC-W4) |
| CAP-F05-001 | Registro de check-in | 🟦 F05 | Organizador | C-12 `CheckInService` | AC-F05-001..012 | fim de W4 (IC-W4) |
| CAP-F05-002 | Atributo `checkedIn` atualizado | 🟦 F05 | F04 (leitura), F07 | `tickets.checked_in` | AC-F05-001 | fim de W4 (IC-W4) |
| CAP-F06-001 | Cancelamento irreversível de evento | 🟩 F06 | F03, F04, F05, F07 (leem o estado) | C-13, ADR-007 | AC-F06-001, 002, 007 | fim de W5 |
| CAP-F06-002 | Transição em lote dos ingressos | 🟩 F06 | F04, F07 (leem o status) | C-10 `cancelAllForEvent` | AC-F06-003..006 | fim de W5 |
| CAP-F07-001 | Indicadores do evento | 🟩 F07 | Organizador | C-14 `DashboardQuery`, ADR-010 | AC-F07-001..016 | fim de W6 |

> [!NOTE]
> **Por que algumas capacidades têm "consumidores que leem o estado"** (CAP-F05-002, CAP-F06-*): F04 e F07 não chamam F05 nem F06; elas leem `checked_in` e `status` pela FND. Por isso essas relações são **dependências de validação** (VAL-*), não de implementação: o código de F04/F07 funciona sem F05/F06, mas o comportamento só pode ser comprovado quando elas existem.

### 21.2 Consumos por feature

| Consumidor | Capacidade | Provedor | Finalidade | Condição de uso | Se indisponível | Critério cross-feature |
|---|---|---|---|---|---|---|
| F02 | CAP-F01-001/002 | F01 | Saber o organizador e exigir o papel | Sessão válida | Nenhuma rota de gestão pode ser protegida → F02 bloqueada | XAC-F01-F02-001..003 |
| F02 | CAP-FND-003 | FND | Rejeitar redução de lotação | Chamar após `EventLocks` | Regra de lotação impossível | XAC-F02-F03-004 |
| F03 | CAP-F01-001/002 | F01 | Vincular ingresso ao participante | Participante logado | Compra pela vitrine impossível | XAC-F01-F03-001, 002 |
| F03 | CAP-F02-001/002 | F02 | Evento publicado, preço vigente e lotação | Sob lock X | Nada a vender | XAC-F02-F03-001..007 |
| F04 | CAP-F01-003 | F01 | Autenticar parceiro | Antes de qualquer validação | 401 impossível de garantir | XAC-F01-F04-001 |
| F04 | CAP-F02-001 | F02 | Listar eventos | Mesmo conjunto da vitrine | `GET /events` sem fonte | XAC-F02-F04-001 |
| F04 | CAP-F03-001/002/003 | F03 | Comprar, consultar ingresso, vagas | `PurchaseResult` tipado | Segundo mecanismo de compra (proibido) | XAC-F03-F04-001..005, XAC-M-005/006 |
| F05 | CAP-F01-001/002 | F01 | Organizador dono | Sessão | Check-in sem isolamento | XAC-F01-F05-001 |
| F05 | CAP-F02-003/005 | F02 | Evento do organizador e ponto de entrada | `lockOwnedForShare` | Sem evento de referência | XAC-F02-F05-001 |
| F05 | CAP-F03-002 | F03 | Ingresso por código | Código único global | Só fixtures | XAC-F03-F05-001..005 |
| F06 | CAP-F01-001/002 | F01 | Organizador dono | Sessão | Cancelamento sem isolamento | XAC-F01-F06-001 |
| F06 | CAP-F02-003/005 | F02 | Evento próprio e ação na página | Evento `published` | Sem alvo | XAC-F02-F06-001..004 |
| F06 | CAP-F03-002/004 | F03 | Ingressos reais e worker condicional | Lock X do evento | Proteção contra tardias não comprovável | XAC-F03-F06-001..006 |
| F07 | CAP-F01-001/002 | F01 | Organizador dono | Sessão | Painel sem isolamento | XAC-F01-F07-001 |
| F07 | CAP-F02-003/005 | F02 | Evento próprio e acesso pela página | — | Sem contexto | XAC-F02-F07-001 |
| F07 | CAP-F03-003/005 | F03 | Ocupação e preço histórico | Leitura única | Indicadores sem dados reais | XAC-F03-F07-001..003 |

### 21.3 Verificações

| Verificação | Resultado |
|---|---|
| Toda capacidade consumida tem provedor | ✅ 27 capacidades, todas com provedor |
| Disponível antes do consumo | ✅ Todo provedor está em wave anterior à do consumidor (ver [§23](#23-waves-de-implementação)) |
| Consumidores não dependem de detalhes internos | ✅ Só pacotes `api`/`spi` (ADR-009); ArchUnit (AC-FND-005) |
| Regras não duplicadas | ✅ Compra só em CAP-F03-001; transições só em CAP-FND-004; vagas só por CAP-FND-003 |
| Nenhuma capacidade declarada antes da entrega | ✅ Coluna "Disponível em" é o **fim** da wave do provedor, após avaliação e merge |

---

## 22. Grafo de dependências

**Convenção: `A → B` significa que B depende de uma capacidade fornecida por A.** Só dependências de **implementação** ordenam o grafo. Análise de ciclos e dependências de validação: [product/dependency-graph.md](product/dependency-graph.md).

### 22.1 Dependências de implementação

| ID | Provedor | Consumidor | Capacidade | Justificativa | Tipo | Critério associado | Restrição |
|---|---|---|---|---|---|---|---|
| DEP-001 | F01 | F02 | CAP-F01-001, 002 | Gestão de eventos exige organizador autenticado | Implementação | XAC-F01-F02-001..003 | Contas de organizador da seed |
| DEP-002 | F01 | F03 | CAP-F01-001, 002, 004 | Compra pela vitrine exige participante | Implementação | XAC-F01-F03-001, 002 | Cadastro ou seed |
| DEP-003 | F02 | F03 | CAP-F02-001, 002 | Comprar exige evento publicado, preço e lotação | Implementação | XAC-F02-F03-001..007 | Leitura sob `EventLocks` |
| DEP-004 | F01 | F04 | CAP-F01-003 | 401 precede tudo | Implementação | XAC-F01-F04-001 | Chave da seed |
| DEP-005 | F02 | F04 | CAP-F02-001 | `GET /events` reusa a listagem | Implementação | XAC-F02-F04-001 | Mesmo conjunto da vitrine |
| DEP-006 | F03 | F04 | CAP-F03-001, 002, 003 | API não pode ter compra própria | Implementação | XAC-F03-F04-001..005, XAC-M-005, 006 | `PurchaseService` único |
| DEP-007 | F01 | F05 | CAP-F01-001, 002 | Check-in é do organizador | Implementação | XAC-F01-F05-001 | — |
| DEP-008 | F02 | F05 | CAP-F02-003, 005 | Check-in é de um evento próprio | Implementação | XAC-F02-F05-001 | `lockOwnedForShare` |
| DEP-009 | F03 | F05 | CAP-F03-002 | Check-in precisa de ingressos com código | Implementação | XAC-F03-F05-001..005 | Código único |
| DEP-010 | F01 | F06 | CAP-F01-001, 002 | Só o dono cancela | Implementação | XAC-F01-F06-001 | — |
| DEP-011 | F02 | F06 | CAP-F02-003, 005 | Cancelamento parte do evento próprio | Implementação | XAC-F02-F06-001..004 | `EventCancellation` |
| DEP-012 | F03 | F06 | CAP-F03-002, 004 | Transição de ingressos reais e proteção contra tardias | Implementação | XAC-F03-F06-001..006, XAC-M-002, 007 | Lock X |
| DEP-013 | F01 | F07 | CAP-F01-001, 002 | Painel é do dono | Implementação | XAC-F01-F07-001 | — |
| DEP-014 | F02 | F07 | CAP-F02-003, 005 | Painel de um evento próprio | Implementação | XAC-F02-F07-001 | — |
| DEP-015 | F03 | F07 | CAP-F03-003, 005 | Indicadores vêm dos ingressos | Implementação | XAC-F03-F07-001..003, XAC-M-003 | Consulta única |

Arestas F01→F03..F07 **não são transitivas redundantes**: cada consumidor usa diretamente `CurrentActor` e a verificação de papel.

**Dependências da fundação** (acrescentadas em 2026-11-29, BRF-06): DEP-016 FND → F01 (XAC-FND-F01-001); DEP-017 FND → F02 (XAC-FND-F02-001); DEP-018 FND → F03 (XAC-FND-F03-001); DEP-019 FND → F04 (XAC-FND-F04-001); DEP-020 FND → F05 (XAC-FND-F05-001); DEP-021 FND → F06 (XAC-FND-F06-001); DEP-022 FND → F07 (XAC-FND-F07-001).

### 22.2 Dependências de validação e integração

| ID | Features | Natureza | O que só pode ser comprovado com as duas | Critério | Momento |
|---|---|---|---|---|---|
| VAL-001 | F02 × F03 | Validação | Redução de lotação contra compras reais | XAC-F02-F03-004, 007 | W3 |
| VAL-002 | F04 × F05 | Integração | Ingresso da API faz check-in; `checkedIn` na API | XAC-F04-F05-001, 002 | IC-W4 |
| VAL-003 | F03 × F06 | Validação | Tardias e disputa com cancelamento | XAC-F03-F06-003..005, XAC-M-007 | W5 |
| VAL-004 | F04 × F06 | Validação | API reflete cancelamento | XAC-F04-F06-001, XAC-M-002 | W5 |
| VAL-005 | F05 × F06 | Validação | Check-in em evento cancelado | XAC-F05-F06-001..003 | W5 |
| VAL-006 | F04 × F07 | Validação | Painel conta compras da API | XAC-M-003, XAC-M-008 | W6 |
| VAL-007 | F05 × F07 | Validação | Indicador Check-ins | XAC-F05-F07-001, XAC-M-004 | W6 |
| VAL-008 | F06 × F07 | Validação | Estornos fora da receita | XAC-F06-F07-001, XAC-M-004 | W6 |
| VAL-009 | F03 × F04 | Integração | Vitrine e API disputando as mesmas vagas | XAC-M-006 | W4 |

### 22.3 Representação visual

O diagrama mostra só as arestas de implementação, agrupadas por wave. As tracejadas laranja são dependências de validação (não ordenam nada).

```mermaid
flowchart LR
    subgraph W0["W0 sequencial"]
        FND["FND Fundação"]:::fnd
    end
    subgraph W1["W1 sequencial"]
        F01["F01 Identidade"]:::seq
    end
    subgraph W2["W2 sequencial"]
        F02["F02 Eventos"]:::seq
    end
    subgraph W3["W3 sequencial"]
        F03["F03 Compras"]:::seq
    end
    subgraph W4["W4 paralela"]
        F04["F04 API parceiros"]:::par
        F05["F05 Check-in"]:::par
    end
    subgraph W5["W5 sequencial"]
        F06["F06 Cancelamento"]:::seq
    end
    subgraph W6["W6 sequencial"]
        F07["F07 Painel"]:::seq
    end
    FND ==> F01
    F01 --> F02
    F01 --> F03
    F02 --> F03
    F01 --> F04
    F02 --> F04
    F03 --> F04
    F01 --> F05
    F02 --> F05
    F03 --> F05
    F01 --> F06
    F02 --> F06
    F03 --> F06
    F01 --> F07
    F02 --> F07
    F03 --> F07
    F04 -.-> F05
    F05 -.-> F06
    F06 -.-> F07
    classDef fnd fill:#F3F4F6,stroke:#6B7280,color:#1F2937
    classDef seq fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef par fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
    linkStyle 16,17,18 stroke:#EA580C,stroke-dasharray:5
```

O que notar: (1) FND alimenta todas as features (só uma seta desenhada para não poluir); (2) **F04 e F05 não têm aresta entre si**, por isso compartilham W4; (3) F06 e F07 dependem tecnicamente só de F01–F03; sua posição em W5/W6 é ordem planejada (DEC-06); as setas tracejadas resumem VAL-002, VAL-005 e VAL-008.

### 22.4 Tabela de adjacência

| Feature | Depende diretamente de | Fornece capacidades para |
|---|---|---|
| FND | — | todas |
| F01 | FND | F02, F03, F04, F05, F06, F07 |
| F02 | F01 | F03, F04, F05, F06, F07 |
| F03 | F01, F02 | F04, F05, F06, F07 |
| F04 | F01, F02, F03 | — (parceiro externo) |
| F05 | F01, F02, F03 | — (dado `checkedIn` lido por F04/F07: validação) |
| F06 | F01, F02, F03 | — (estado lido por F03/F04/F05/F07: validação) |
| F07 | F01, F02, F03 | — |

### 22.5 Validação do grafo

| Verificação | Resultado |
|---|---|
| Ausência de ciclos | ✅ Toda aresta vai de wave menor para maior |
| Features referenciadas existem | ✅ F01–F07 e FND |
| Compatível com Provides/Consumes | ✅ Cada DEP corresponde a linhas de §21.2 |
| Compatível com a arquitetura | ✅ Mesmo sentido do grafo de módulos ([diagrams.md §4](architecture/diagrams.md#4-grafo-de-dependências-entre-módulos)); `partnerapi`, `checkin`, `cancellation` e `dashboard` não dependem entre si |
| Ordenação topológica | ✅ FND, F01, F02, F03, {F04, F05, F06, F07} em qualquer ordem |
| ≥ 2 features paralelizáveis | ✅ F04 e F05 (e, tecnicamente, também F06 e F07) |

### 22.6 Ciclos potenciais (resumo)

| Par | Interação | Por que não é ciclo de implementação | Detalhe |
|---|---|---|---|
| F02 × F03 | F02 precisa da ocupação; F03 precisa do evento | Ocupação via `OccupancyQuery` declarada em `events` e implementada na FND | [dependency-graph.md §2.1](product/dependency-graph.md#21-f02--f03) |
| F03 × F06 | F06 transiciona ingressos; F03 rejeita compra em cancelado | F03 só lê `events.status` (qualquer coisa ≠ `published` é indisponível); não chama F06 | §2.2 |
| F05 × F06 | F05 nega check-in de cancelado; F06 cria o cancelado | F05 lê o status sob lock; não chama F06 | §2.3 |
| F04 × F05 | API mostra `checkedIn`; check-in usa ingressos da API | Ambas leem e escrevem pela FND; sem chamada mútua | §2.4 |
| F03, F06, F07 | Painel lê o efeito das duas | F07 só lê tabelas; F06 → F07 é validação | §2.5 |

---

## 23. Waves de implementação

O planejamento do [P03] (W1–W6) foi **validado e mantido**, com o acréscimo de **W0** (DEC-02).

```mermaid
flowchart LR
    W0["W0 FND"]:::fnd --> W1["W1 F01"]:::seq --> W2["W2 F02"]:::seq --> W3["W3 F03"]:::seq --> W4["W4 F04 e F05"]:::par --> IC["IC-W4 checkpoint"]:::chk --> W5["W5 F06"]:::seq --> W6["W6 F07"]:::seq --> H["HML homologação"]:::chk
    classDef fnd fill:#F3F4F6,stroke:#6B7280,color:#1F2937
    classDef seq fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef par fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
    classDef chk fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
```

| Wave | Objetivo | Features | Dependências de entrada | Capacidades necessárias | Estratégia | Critérios de entrada | Critérios de saída | Validações de integração | Riscos | Entregáveis | Habilita |
|---|---|---|---|---|---|---|---|---|---|---|---|
| W0 | Base compartilhada e harness | FND | ADRs revisados | — | Sequencial | ADR-003/004/006/009/012 aceitos ou explicitamente assumidos; spec/plano/contrato da FND | AC-FND-001..006 e AC-ENG-001..005 aprovados por avaliador; PR na `main`; gates G1–G3 verdes | — | PRISK-02 | Esquema, contratos internos, harness, `AGENTS.md` inicial | W1 |
| W1 | Identidade | F01 | W0 | CAP-FND-001, 006 | Sequencial | DoR de F01 | DoD de F01 | — (F01 não consome features) | RISK-006 | Login, cadastro, seed de contas, chave | W2 |
| W2 | Eventos e vitrine | F02 | W1 | CAP-F01-001, 002; CAP-FND-002, 003 | Sequencial | DoR de F02 | DoD de F02; XAC-F01-F02-* aprovados | XAC-F01-F02-001..003 | PRISK-05, 07 | Gestão, página de gestão, vitrine | W3 |
| W3 | Compra e pagamento | F03 | W1, W2 | CAP-F01-*, CAP-F02-001, 002; CAP-FND-002..005 | Sequencial | DoR de F03 | DoD de F03; XAC-F01-F03-*, XAC-F02-F03-* aprovados; **contratos C-04..C-10 congelados** | XAC-F02-F03-004/007 (VAL-001) | RISK-002, PRISK-09 | Compra, gateway, worker, meus ingressos | W4 |
| W4 | Canais e entrada | F04 ∥ F05 | W3 integrado (mesmo commit da `main`) | CAP-F01-003, CAP-F02-001/003/005, CAP-F03-001..003 | **Paralela** ([§24](#24-estratégia-de-paralelização)) | DoR das duas; commit de partida comum | DoD individual das duas + **IC-W4** | XAC-F04-F05-001/002, XAC-M-005/006 | PRISK-06, 08 | API de parceiros, check-in, evidência de paralelismo | W5 |
| W5 | Cancelamento | F06 | W3 (técnico); W4 (planejado) | CAP-F02-003/005, CAP-F03-002/004 | Sequencial | DoR de F06 | DoD de F06; XAC de F06 aprovados com F03, F04 e F05 reais | VAL-003, 004, 005 | RISK-003 | Cancelamento e estornos | W6 |
| W6 | Painel | F07 | W3 (técnico); W5 (planejado) | CAP-F02-003/005, CAP-F03-003/005 | Sequencial | DoR de F07 | DoD de F07; XAC de F07 aprovados | VAL-006, 007, 008 | — | Painel | HML |
| HML | Homologação final | todas | W6 | todas | — | Todas as features `Concluída` | Fluxo oficial do avaliador aprovado na `main`; G1–G7 verdes; README completo | Todos os XAC reexecutados na `main` | PRISK-11 | Registro de homologação | Entrega |

**Artefatos obrigatórios por wave:** spec, plano e contrato de cada feature da wave (Passo 04); branch e worktree; relatório(s) de avaliação; PR; handoff ([§28](#28-estratégia-de-handoff)); atualização do arquivo de estado.

**Ordem técnica × ordem planejada (DEC-06).** F06 e F07 poderiam iniciar logo após W3. Elas permanecem em W5 e W6 porque: (a) ambas estendem a página de gestão de F02, que F05 também estende em W4, e três ramos simultâneos sobre o mesmo ponto de extensão aumentam conflitos; (b) seus critérios mais importantes (XAC-F05-F06-*, XAC-F06-F07-*, XAC-M-004) só fecham com F05 e F06 reais, e testá-los no merge evita relatórios parciais; (c) o esforço de referência (8–12 h) não comporta três agentes simultâneos com folga. Nenhuma aresta artificial foi criada: a tabela de adjacência mostra só as dependências reais. Se a revisão humana preferir, F06 pode entrar em W4 como terceira feature paralela (OPEN-P-09).

---

## 24. Estratégia de paralelização

### 24.1 Partida comum

F04 e F05 partem do **mesmo commit da `main`**, aquele em que o PR de F03 foi integrado e os gates G1–G4 passaram. Proposta: marcar esse commit com a tag `wave-3-done` e registrar o hash no arquivo de estado.

| Aspecto | F04 — API de parceiros | F05 — Check-in |
|---|---|---|
| Branch | `feature/F04-partner-api` | `feature/F05-check-in` |
| Worktree | próprio (projeto Compose `catraca-<worktree>`) | próprio |
| Agente implementador | A | B (contexto separado) |
| Avaliador | C (contexto separado de A) | D (contexto separado de B) |
| Capacidades comuns consumidas | CAP-F01-001/002 (F05), CAP-F01-003 (F04), CAP-F02-001 (F04), CAP-F02-003/005 (F05), CAP-F03-002 (ambas), CAP-FND-002 (F05), CAP-FND-005 (ambas) | idem |
| Interfaces estabilizadas antes | `PurchaseService`, `PurchaseResult`, `TicketQueries`, `TicketView`, `TicketLifecycle.markCheckedIn`, `EventLocks`, `PartnerAuthenticator` (congeladas no fim de W3) | idem |
| Módulos afetados | `partnerapi` (backend) | `checkin` (backend) e `src/features/checkin` (frontend) |
| Arquivos potencialmente compartilhados | Agregador de rotas do frontend (F04 não usa); `AGENTS.md`; arquivo de estado; README | Agregador de rotas (1 linha); ponto de extensão da página de gestão |
| Migrations | Nenhuma prevista (DEC-05 colocou `buyer_email` antes da wave); se surgir: faixa `V4_*` | Nenhuma prevista; se surgir: faixa `V5_*` |
| Isolamento de ambiente | Projeto Compose por worktree, porta configurável, gates efêmeros sem porta (ADR-012) | idem |
| Relatórios | `F04` próprios | `F05` próprios |
| PR | próprio | próprio |

### 24.2 Possíveis conflitos e prevenção

| Conflito | Prevenção |
|---|---|
| Ambas editarem `tickets` | Proibido na wave: interfaces congeladas; mudança só aditiva com registro no handoff |
| Arquivo de estado e README | Cada feature só altera a própria linha/seção; conflito textual resolvido no rebase do segundo PR |
| Agregador de rotas do frontend | Uma linha de import por feature (convenção da FND) |
| Página de gestão | F05 só registra a sua seção no ponto de extensão de CAP-F02-005 |
| Dois gates ao mesmo tempo | Projetos Compose distintos, banco em `tmpfs`, sem portas publicadas |

### 24.3 Evidência de paralelismo exigida

- O **primeiro commit de F04** deve ser anterior ao **último commit de F05**, e o primeiro commit de F05 anterior ao último de F04 (datas de commit do histórico).
- Os dois PRs devem estar **integrados à `main`** e seus links no README.
- **Merge sem squash e sem rebase-merge** (proposta): o squash apagaria os commits individuais da `main` e destruiria a evidência temporal fora da página do PR.
- A simples existência de duas branches **não** comprova paralelismo. AC-ENG-016 verifica as datas.

### 24.4 Integração e checkpoint IC-W4

1. Cada feature passa por avaliação individual no próprio worktree; critérios que dependem da outra ficam **pendentes por dependência**, nunca aprovados.
2. O primeiro PR aprovado é integrado; gates G1–G5 rodam na `main`.
3. O segundo PR faz rebase (ou merge) da `main`, resolve conflitos **sem mudar contratos compartilhados** e roda os gates de novo; reavaliação se houve mudança de código.
4. **IC-W4:** na `main` com as duas integradas, um avaliador independente executa XAC-F04-F05-001/002 e reexecuta XAC-M-005/006. O resultado vai para um **novo** relatório de cada feature responsável.
5. Só então F04 e F05 podem ir para `Concluída`.

### 24.5 Wave W7 — F04 ∥ F05 com trabalho real ([CHG-012](changes/CHG-012-parallel-wave-w7.md))

A W4 foi executada em sequência (BLK-006; [CHG-009](changes/CHG-009-parallel-wave-w7.md)). A W7 reabre F04 e F05 (a única wave com duas features sem aresta entre si que o harness aceita abertas juntas) para as melhorias AC-F04-017 e AC-F05-014, com as mesmas exigências do §24.3: partida comum na tag `wave-7-start`, branches e worktrees próprias criadas juntas, PRs abertos antes de qualquer merge, merge commit e `check-parallelism.mjs` sobre os PRs reais. A W4 continua registrada como executada em sequência.

---

## 25. Critérios de aceite individuais

Cada critério pertence ao **contrato futuro da própria feature** (C-F0x, criado no Passo 04). Formato Given/When/Then. Todos estão **não executados**.

**Legenda de evidência:** `UT` unitário · `IT` integração com PostgreSQL real · `CT` teste de contrato HTTP literal · `CONC` concorrência · `ASYNC` assíncrono · `E2E` navegador (Playwright) · `ARCH` ArchUnit · `INSP` inspeção de artefato. **Fixture** = dado inserido por SQL para isolar a feature; aceito em critério individual, **nunca** como evidência de integração.

**Classificação da origem:** `[P03]` obrigatório indicado pelo brief · `INV` derivado de invariante · `Comp` validação técnica complementar · `Sup` suposição a confirmar.

### 25.1 F01

| ID | Título | Origem | Given | When | Then | Evidência | Deps | Momento |
|---|---|---|---|---|---|---|---|---|
| AC-F01-001 | Cadastro de participante | [P03] J02 | visitante sem conta | cadastra-se com nome, e-mail e senha | conta com papel participante é criada e consegue autenticar | IT, E2E | CAP-FND-001 | W1 |
| AC-F01-002 | Login | [P03] J02 | conta existente | envia credenciais válidas | sessão criada; `me` informa id e papel | IT, E2E | — | W1 |
| AC-F01-003 | Login inválido | [P03] J02 | conta existente | envia senha errada ou e-mail inexistente | nenhuma sessão; mensagem genérica sem revelar qual campo errou | IT | — | W1 |
| AC-F01-004 | Logout encerra a sessão | [P03] J02 | participante logado | faz logout e acessa página privada | requisição privada recebe 401 e a UI leva ao login | IT, E2E | — | W1 |
| AC-F01-005 | Sem cadastro de organizador | [P03] fora de escopo | cadastro público | cadastra-se qualquer pessoa | conta criada nunca tem papel organizador; organizadores só da seed | IT | CAP-F01-005 | W1 |
| AC-F01-006 | Papel exigido por rota | R13 | rotas `/api/organizer/**` e `/api/me/**` | visitante e participante chamam rota de organizador; visitante chama rota de participante | 401 sem sessão; papel errado → 403 (proposta, OPEN-A02); nenhum efeito | IT (todas as rotas) | CAP-FND-006 | W1 |
| AC-F01-007 | Autenticação de parceiro | [P03] 7.16, R13 | chave da seed | componente recebe `X-Api-Key` válida, ausente ou inválida | válida → parceiro identificado; ausente/inválida → resultado `unauthorized` | IT | CAP-F01-005 | W1 |
| AC-F01-008 | Segredos protegidos | Comp (ADR-008) | contas e chave da seed | inspeciona banco e logs após login e uso da chave | senha só como hash; chave só como hash; nenhuma das duas nos logs | IT, gate G7 | — | W1 |
| AC-F01-009 | Ator vem da sessão | R13 | participante A logado | envia no corpo id de outro usuário | operação usa A; id do corpo é ignorado | IT | — | W1 |

### 25.2 F02

| ID | Título | Origem | Given | When | Then | Evidência | Deps | Momento |
|---|---|---|---|---|---|---|---|---|
| AC-F02-001 | Rascunho não aparece na vitrine | R02 (indício [P03]) | organizador cria evento válido e não publica | visitante abre a vitrine e a listagem compartilhada | evento ausente | IT, E2E | CAP-F01-001 | W2 |
| AC-F02-002 | Criação válida nasce rascunho | [P03] 7.15; R01 | organizador logado | cria evento com nome, data futura, lotação ≥ 1 e preço > 0 | evento `draft` cujo dono é o ator | IT | CAP-F01-001 | W2 |
| AC-F02-003 | Data passada rejeitada na criação | [P03] 7.15; R01 | organizador logado (`Clock` fixo) | cria com data anterior ao agora | rejeitado; nada criado | UT, IT | — | W2 |
| AC-F02-004 | Data passada rejeitada na edição | [P03] 7.15; R01 | evento próprio | edita a data para o passado | rejeitado; evento inalterado | UT, IT | — | W2 |
| AC-F02-005 | Lotação inteira ≥ 1 | [P03] 7.15; R01 | organizador logado | cria/edita com lotação 0, −1 ou 2.5 | rejeitado; nada muda | UT, IT | — | W2 |
| AC-F02-006 | Preço maior que zero | [P03] 7.15; R01 | organizador logado | cria/edita com preço 0 ou negativo | rejeitado; nada muda | UT, IT | — | W2 |
| AC-F02-007 | Publicação | [P03] 7.15; R02 | evento `draft` próprio | publica | `published`; aparece na vitrine e na listagem compartilhada | IT, E2E | — | W2 |
| AC-F02-008 | Vitrine com vagas e esgotado | [P03] 7.15, DIV-03 | evento publicado, lotação 2, ocupação 2 por fixture | visitante abre a vitrine | evento listado com 0 vagas e "Ingressos esgotados" | IT, E2E | CAP-FND-003 | W2 |
| AC-F02-009 | URL própria de gestão | [P03] 7.15; R04 | evento próprio | organizador abre `/organizer/events/{id}` | a página carrega pela URL e é nela que se edita e publica (cancelar, check-in e painel entram por F06, F05 e F07) | E2E | — | W2 |
| AC-F02-010 | Alteração válida de preço | [P03] 7.15; R03 | evento próprio publicado | altera o preço para valor > 0 | novo preço vigente para compras futuras | IT | — | W2 |
| AC-F02-011 | Alteração válida de lotação | [P03] 7.15, R07; R03 | evento com ocupação 3 (fixture), lotação 5 | altera para 8 e depois para 3 | ambas aceitas | IT | CAP-FND-003 | W2 |
| AC-F02-012 | Redução inválida rejeitada | [P03] 7.15, R07; R03 | evento com ocupação 3 (fixture) | altera lotação para 2 | rejeitado; lotação continua 5 | IT | CAP-FND-002, 003 | W2 |
| AC-F02-013 | Lista só eventos próprios | R13 | A e B com eventos | A lista seus eventos | só os de A | IT | CAP-F01-001 | W2 |
| AC-F02-014 | URL de gestão alheia | R13 | evento de A | B abre a URL de gestão do evento de A | não encontrado (404 proposto); nenhum dado de A exibido | IT, E2E | — | W2 |
| AC-F02-015 | Operações alheias negadas | R13 | evento de A | B edita, publica, altera preço ou lotação | negado; evento inalterado | IT | — | W2 |
| AC-F02-016 | Detalhe público indisponível | RF-011 | evento `draft` e id inexistente | visitante abre o detalhe | não encontrado | IT | — | W2 |

### 25.3 F03

| ID | Título | Origem | Given | When | Then | Evidência | Deps | Momento |
|---|---|---|---|---|---|---|---|---|
| AC-F03-001 | Compra cria ingresso pendente e reserva vaga | [P03] 7.15, R07; R05; R06 | evento publicado com 5 vagas; participante logado | compra pela vitrine | 1 ingresso `pending` do participante; vagas disponíveis = 4 antes de qualquer resposta do gateway | IT, E2E | CAP-F02-001 | W3 |
| AC-F03-002 | Resposta sem aguardar o gateway | [P03] 7.15, RST-07; R06 | cartão final 0003 (30–40 s) | compra | resposta devolvida com `pending` antes do resultado; nenhuma transação aberta esperando o gateway | IT, ASYNC | CAP-FND-004 | W3 |
| AC-F03-003 | Código único | [P03] 7.15; R09 | evento com 50 vagas | 50 compras | 50 códigos distintos; restrição de unicidade no banco | IT | CAP-FND-001 | W3 |
| AC-F03-004 | Um ingresso por operação | [P03] fora de escopo; R06 | participante logado | compra | exatamente 1 ingresso; nenhuma opção de quantidade | IT, E2E | — | W3 |
| AC-F03-005 | Cartão inválido antes do ingresso | [P03] 7.15 | evento com vagas | compra com cartão que não tem 16 dígitos | erro de validação; nenhum ingresso; vagas inalteradas | IT, ASYNC-06 | — | W3 |
| AC-F03-006 | Final 0001 | [P03] gateway; R08 | compra `pending` | aguarda | `confirmed` entre 2 e 5 s, observado em até 5 s | ASYNC-01, ASYNC-07 | — | W3 |
| AC-F03-007 | Final 0002 libera vaga | [P03] gateway; R08 | compra `pending` | aguarda | `declined` entre 2 e 5 s; vaga liberada | ASYNC-02 | — | W3 |
| AC-F03-008 | Final 0003 | [P03] gateway; R08 | compra `pending` | aguarda | continua `pending` antes de 30 s; `confirmed` entre 30 e 40 s | ASYNC-03, ASYNC-07 | — | W3 |
| AC-F03-009 | Final 0004 | [P03] gateway; R08 | compra `pending` | aguarda | `declined` entre 30 e 40 s; vaga liberada | ASYNC, ASYNC-07 | — | W3 |
| AC-F03-010 | Outros finais | [P03] gateway; R08 | cartão válido com outro final | compra | `declined` entre 2 e 5 s | ASYNC-02 | — | W3 |
| AC-F03-011 | Tempos oficiais por padrão | [P03] 7.15 | ambiente subido pelo comando padrão | inspeciona configuração efetiva e executa ASYNC-07 | intervalos oficiais ativos; tempos reduzidos só no perfil de teste | ASYNC-07, INSP | CAP-FND-006 | W3 |
| AC-F03-012 | Sem vagas rejeita | [P03] 7.15, R07 | evento com 0 vagas | compra | rejeitada como esgotado; nenhum ingresso | IT | — | W3 |
| AC-F03-013 | Evento indisponível rejeita | RF-015; R02 | evento `draft`, inexistente ou `cancelled` (fixture) | compra | rejeitada como evento indisponível; nenhum ingresso | IT | CAP-FND-002 | W3 |
| AC-F03-014 | Preço histórico | INV-008; R03 | compra a R$ 100,00 | preço muda para R$ 150,00 | ingresso mantém 10000 centavos | IT | — | W3 |
| AC-F03-015 | Meus ingressos | [P03] J04; R09 | participante com ingressos | abre "Meus ingressos" e recarrega após o gateway | cada ingresso com evento, rótulo do status (pendente, confirmado, recusado, cancelado, estornado) e código; status atualizado ao recarregar | E2E | — | W3 |
| AC-F03-016 | Ingresso alheio | R13, INV-014 | ingresso de A | B pede o detalhe pelo id | não encontrado | IT | CAP-F01-001 | W3 |
| AC-F03-017 | Resultado só para `pending` | INV-007 | ingresso já `confirmed` (ou `cancelled` por fixture) | worker processa o mesmo job de novo | status inalterado; job registrado como ignorado | ASYNC-04, ASYNC-05 | CAP-FND-004 | W3 |
| AC-F03-018 | Concorrência no núcleo de compra | R07, INV-001 | evento com 5 vagas | 30 compras simultâneas pelo serviço | exatamente 5 aceitas e 25 esgotadas | CONC (nível serviço) | CAP-FND-002 | W3 |
| AC-F03-019 | Visitante não compra | Sup (OPEN-A12) | visitante | tenta comprar | exige login; nenhum ingresso | IT, E2E | — | W3 |
| AC-F03-020 | Pagamento sobrevive a reinício | Comp | job agendado | reinicia o backend antes do vencimento | job processado depois; um único resultado | ASYNC-05 | — | W3 |

### 25.4 F04

Contrato do [P03] 7.16. Todos via HTTP real no ambiente em containers.

| ID | Título | Origem | Given | When | Then | Evidência | Deps | Momento |
|---|---|---|---|---|---|---|---|---|
| AC-F04-001 | Listagem: campos | [P03] 7.16 | chave válida; evento publicado | `GET /api/partner/events` | 200; cada item tem `id`, `name`, `startsAt`, `priceCents`, `availableSeats` | CT | CAP-F02-001 | W4 |
| AC-F04-002 | Listagem: conjunto | [P03] 7.16; R02 | eventos `draft`, publicado com vagas, publicado esgotado | `GET /api/partner/events` | só os publicados não cancelados, **incluindo** o esgotado com `availableSeats = 0` | CT | CAP-F03-003 | W4 |
| AC-F04-003 | Compra aceita | [P03] 7.16; R06 | chave válida; evento com vaga | `POST /api/partner/events/{eventId}/purchases` com `buyerEmail` e `cardNumber` válidos | 202 com `ticketId`, `code` e `status = "pending"` | CT | CAP-F03-001 | W4 |
| AC-F04-004 | Consulta de ingresso | [P03] 7.16 | ingresso existente | `GET /api/partner/tickets/{ticketId}` | 200 com `ticketId`, `code`, `eventId`, `status`, `checkedIn` | CT | CAP-F03-002 | W4 |
| AC-F04-005 | Ingresso inexistente | [P03] 7.16 | chave válida | consulta id inexistente | 404 `ticket_not_found` | CT | — | W4 |
| AC-F04-006 | Chave ausente | [P03] 7.16 | sem `X-Api-Key` | chama as 3 rotas | 401 `unauthorized` nas 3 | CT | CAP-F01-003 | W4 |
| AC-F04-007 | Chave inválida | [P03] 7.16 | `X-Api-Key` inválida | chama as 3 rotas | 401 `unauthorized` nas 3 | CT | CAP-F01-003 | W4 |
| AC-F04-008 | Corpo inválido | [P03] 7.16 | chave válida; evento com vaga | corpo sem `buyerEmail`, sem `cardNumber`, com e-mail malformado ou cartão inválido | 422 `invalid_request`; nenhum ingresso | CT | CAP-F03-001 | W4 |
| AC-F04-009 | Evento indisponível | [P03] 7.16 | chave e corpo válidos | compra em evento inexistente e em `draft` | 404 `event_not_available` | CT | — | W4 |
| AC-F04-010 | Sem vagas | [P03] 7.16, R07 | chave e corpo válidos; evento esgotado | compra | 409 `sold_out`; nenhum ingresso | CT | CAP-F03-003 | W4 |
| AC-F04-011 | Precedência: autenticação primeiro | [P03] 7.16 | sem chave, corpo inválido, evento inexistente | compra | 401 `unauthorized` | CT | — | W4 |
| AC-F04-012 | Precedência: corpo antes do evento | [P03] 7.16 | chave válida, corpo inválido, evento inexistente | compra | 422 `invalid_request` | CT | — | W4 |
| AC-F04-013 | Precedência: evento antes das vagas | [P03] 7.16 | chave e corpo válidos; corpo inválido + evento esgotado; e evento `draft` com lotação ocupada | compra | 422 no primeiro caso; 404 `event_not_available` (não 409) no segundo | CT | — | W4 |
| AC-F04-014 | Tipos dos campos | [P03] 7.16; Sup | respostas de sucesso | inspeciona JSON | `priceCents` e `availableSeats` inteiros; `checkedIn` booleano; ids e `code` texto; `startsAt` em ISO-8601 com deslocamento; erro no corpo `{"error": ...}` | CT | — | W4 |
| AC-F04-015 | Status literais | [P03] 7.15 | ingressos em cada status (fixture) | consulta | `status` ∈ {`pending`, `confirmed`, `declined`, `cancelled`, `refunded`} | CT | CAP-FND-001 | W4 |
| AC-F04-016 | Adaptador sem regra própria | [P03] 7.6, INV-013 | código de F04 | executa ArchUnit e revisão | `partnerapi` não acessa persistência nem `payments`; usa `PurchaseService`; rotas idênticas ao contrato | ARCH, INSP | CAP-FND-006 | W4 |
| AC-F04-017 | `eval:concurrency` confere banco e log de outro ambiente local ([CHG-012](changes/CHG-012-parallel-wave-w7.md)) | HO-F04-001 (limitação), CHG-012 | ambiente local com `CATRACA_ENV` próprio | executa `npm run eval:concurrency -- --base <url> --env <id>` de outra pasta | banco e log verificados (não `NOT_RUN`), somente leitura; `--env` inválido → 2, ambiente ausente → 3 | TEST, EXEC | CAP-F04-001 | W7 |

### 25.5 F05

Mensagens literais [P03]: "Ingresso inválido para este evento", "Evento cancelado", "Ingresso não confirmado", "Ingresso já utilizado", "Entrada liberada".

| ID | Título | Origem | Given | When | Then | Evidência | Deps | Momento |
|---|---|---|---|---|---|---|---|---|
| AC-F05-001 | Entrada liberada | R10 | ingresso `confirmed` (fixture) do evento, não usado | organizador informa o código | "Entrada liberada"; `checkedIn = true`; status continua `confirmed` | IT, E2E | CAP-FND-004 | W4 |
| AC-F05-002 | Código inexistente | R10 | evento próprio | informa código que não existe | "Ingresso inválido para este evento" | UT, IT | — | W4 |
| AC-F05-003 | Ingresso de outro evento | R10 | ingresso `confirmed` do evento X | check-in no evento Y | "Ingresso inválido para este evento"; nada muda | UT, IT | — | W4 |
| AC-F05-004 | Evento cancelado | R10, R11 | evento `cancelled` (fixture) com ingresso `refunded` | check-in | "Evento cancelado" | UT, IT | CAP-FND-002 | W4 |
| AC-F05-005 | Pendente | R10 | ingresso `pending` | check-in | "Ingresso não confirmado" | UT, IT | — | W4 |
| AC-F05-006 | Recusado | R10 | ingresso `declined` | check-in | "Ingresso não confirmado" | UT, IT | — | W4 |
| AC-F05-007 | Já utilizado | R10, INV-010 | ingresso com check-in feito | novo check-in | "Ingresso já utilizado" | UT, IT | — | W4 |
| AC-F05-008 | Combinações de precedência | R10 | (a) outro evento + evento atual cancelado; (b) cancelado + `pending`; (c) cancelado + já utilizado | check-in | (a) "Ingresso inválido para este evento"; (b) e (c) "Evento cancelado" | UT | — | W4 |
| AC-F05-009 | Concorrência | INV-010, RNF-008 | ingresso `confirmed` (fixture) | 10 check-ins simultâneos | exatamente 1 "Entrada liberada" e 9 "Ingresso já utilizado" | CONC-05 | CAP-FND-002, 004 | W4 |
| AC-F05-010 | Evento alheio | R13 | ingresso do evento de A | B faz check-in no evento de A | negado antes da precedência (404 proposto); nada muda | IT | CAP-F02-003 | W4 |
| AC-F05-011 | Papel exigido | R13 | visitante e participante | abrem a página ou chamam a rota de check-in | negado (401/403) | IT | CAP-F01-002 | W4 |
| AC-F05-012 | Rejeição não altera estado | INV-015 | cada caso 2–4 e 6–7 | check-in | `status` e `checkedIn` idênticos aos de antes | IT | — | W4 |
| AC-F05-013 | Mensagens na interface | [P03] R10; R04 | página de gestão do evento | executa os 5 casos na seção de check-in | texto exibido idêntico ao literal; em evento cancelado, "Evento cancelado" aparece no lugar do campo de check-in | E2E | CAP-F02-005 | W4 |
| AC-F05-014 | Resposta identifica o código verificado ([CHG-012](changes/CHG-012-parallel-wave-w7.md)) | CHG-012 | página de gestão do evento | faz check-ins seguidos pela seção | mensagem literal inalterada + código verificado normalizado em `checkin-checked-code`; campo vazio e com foco | UNIT, E2E | CAP-F05-001 | W7 |

### 25.6 F06

| ID | Título | Origem | Given | When | Then | Evidência | Deps | Momento |
|---|---|---|---|---|---|---|---|---|
| AC-F06-001 | Cancela evento publicado | R11 | evento `published` próprio | cancela | `cancelled` | IT, E2E | CAP-F02-003 | W5 |
| AC-F06-002 | Irreversível | R11, INV-006 | evento `cancelled` | publicar, editar, alterar preço/lotação ou cancelar de novo | todas rejeitadas ou sem efeito; continua `cancelled` | IT | CAP-FND-002 | W5 |
| AC-F06-003 | Confirmados viram estornados | R11 | ingressos `confirmed` (fixture) | cancela | todos `refunded` | IT | CAP-FND-004 | W5 |
| AC-F06-004 | Pendentes viram cancelados | R11 | ingressos `pending` (fixture) | cancela | todos `cancelled` | IT | CAP-FND-004 | W5 |
| AC-F06-005 | Recusados inalterados | ADR-006 | ingressos `declined` | cancela | continuam `declined` | IT | — | W5 |
| AC-F06-006 | Prazo de 10 s | R11, INV-T01 | evento com 100 ingressos mistos (fixture) | cancela e mede | nenhum `pending`/`confirmed` em ≤ 10 s (arquitetura: no mesmo commit) | IT | — | W5 |
| AC-F06-007 | Some da vitrine e da listagem | R11 | evento `published` listado | cancela | ausente da vitrine e da listagem compartilhada | IT, E2E | CAP-F02-001 | W5 |
| AC-F06-008 | Isolamento | R13 | evento de A | B ou participante tenta cancelar | negado; evento inalterado | IT | CAP-F01-002 | W5 |
| AC-F06-009 | Cancelar rascunho | R11 | evento `draft` | tenta cancelar | rejeitado; continua `draft` | IT | — | W5 |
| AC-F06-010 | Ingresso já usado é estornado | Sup (OPEN-A13) | ingresso `confirmed` com `checkedIn` | cancela | `refunded`; `checkedIn` preservado | IT | — | W5 |
| AC-F06-011 | Vagas zero | INV-004; R05 | evento com vagas livres | cancela | vagas disponíveis = 0 em todas as leituras | IT | CAP-FND-003 | W5 |

### 25.7 F07

| ID | Título | Origem | Given | When | Then | Evidência | Deps | Momento |
|---|---|---|---|---|---|---|---|---|
| AC-F07-001 | Seis indicadores | R12; R04 | evento próprio | abre a página de gestão | o painel aparece na própria página com Confirmados, Pendentes, Check-ins, Vagas disponíveis, Receita, Estornados | E2E | CAP-F02-005 | W6 |
| AC-F07-002 | Confirmados | R12 | ingressos em todos os status (fixture) | abre o painel | conta só `confirmed` | IT | — | W6 |
| AC-F07-003 | Pendentes | R12 | idem | abre o painel | conta só `pending` | IT | — | W6 |
| AC-F07-004 | Check-ins | R12 | `confirmed` com e sem `checkedIn`; `refunded` com `checkedIn` | abre o painel | conta só `confirmed` com `checkedIn` | IT | — | W6 |
| AC-F07-005 | Check-in não mexe em outros números | INV-015 | painel com valores conhecidos | marca check-in de um `confirmed` | só Check-ins muda | IT | — | W6 |
| AC-F07-006 | Vagas disponíveis | R12; R05 | lotação 10; 2 `pending`, 3 `confirmed`, 4 `declined` | abre o painel | 5 | IT | CAP-FND-003 | W6 |
| AC-F07-007 | Vagas em evento cancelado | R12, INV-004 | evento `cancelled` (fixture) | abre o painel | 0 | IT | — | W6 |
| AC-F07-008 | Receita só de confirmados | R12, INV-012 | ingressos em todos os status | abre o painel | soma do `price_cents` só dos `confirmed` | IT | — | W6 |
| AC-F07-009 | Receita ignora demais status | INV-012 | só ingressos `pending`, `declined`, `cancelled`, `refunded` | abre o painel | Receita = R$ 0,00 | IT | — | W6 |
| AC-F07-010 | Cenário R$ 350,00 | [P03] 7.15 | 2 `confirmed` a 10000 e 1 a 15000 centavos (fixture) | abre o painel | Receita R$ 350,00 | IT, E2E | — | W6 |
| AC-F07-011 | Dinheiro exato | Comp | valores em centavos | exibe | sem erro de ponto flutuante; formato R$ com duas casas | UT | CAP-FND-006 | W6 |
| AC-F07-012 | Estornados | R12 | ingressos `refunded` | abre o painel | conta só `refunded` | IT | — | W6 |
| AC-F07-013 | Isolamento | R13 | painel do evento de A | B, participante ou visitante abrem | negado (404/403/401); nenhum número exibido | IT, E2E | CAP-F01-002, CAP-F02-003 | W6 |
| AC-F07-014 | Somente leitura, sem fonte própria | [P03] 7.6 | código de F07 | ArchUnit e inspeção | nenhuma escrita; nenhuma tabela de agregados | ARCH, INSP | — | W6 |
| AC-F07-015 | Leitura consistente | ADR-010 | compras concorrentes em andamento | painel consultado repetidamente | nunca vagas < 0 nem `pending`+`confirmed` > lotação | CONC | — | W6 |
| AC-F07-016 | Atualiza ao recarregar | [P03] fora de escopo | painel aberto | nova compra confirmada; recarrega | número novo; sem atualização em tempo real exigida | E2E | — | W6 |

---

## 26. Critérios de aceite cross-feature

Esta é a parte central do PRD. Regras aplicadas a todos os critérios abaixo:

- **Features reais integradas.** Fixtures e mocks não contam: o critério só é executado quando todas as participantes estão na mesma base de código (branch da responsável já rebaseada, ou `main`).
- **Responsável** = feature cujo **contrato futuro** incorpora o critério; por padrão, a participante de wave mais tardia, que é quem conclui a integração (DEC-04).
- **Momento** = a primeira ocasião em que o critério pode ser executado. Antes disso ele fica `pendente por dependência`, nunca aprovado.
- **Reexecução**: todos os XAC rodam de novo na homologação (HML).
- **Classificação**: `Brief` obrigatório pelo brief segundo o [P03] · `INV` derivado de invariante · `Comp` complementar.

Colunas: **Feat.** participantes · **Resp.** contrato responsável · **Dep.** dependência coberta · **Caps** capacidades · **Regras** regras e requisitos.

### 26.0 Fundação × features (DEP-016..022)

Criados em 2026-11-29 (BRF-06): cada dependência da fundação tem um critério que comprova que o que a FND provê chega e funciona na consumidora. Mesmas regras desta seção.

| ID | Título | Feat. | Resp. | Dep. | Caps | Sequência | Resultado | Item | Momento |
|---|---|---|---|---|---|---|---|---|---|
| XAC-FND-F01-001 | Esquema e proteção por prefixo funcionam com identidades reais | FND, F01 | F01 | DEP-016 | CAP-FND-001, 006 | Fazer login com as três contas e chamar rotas de organizador e participante | Papéis aplicados pela configuração da FND sobre as contas gravadas no esquema da FND | CT-F01-006 | W1 |
| XAC-FND-F02-001 | Lock e ocupação da FND protegem a lotação editada | FND, F02 | F02 | DEP-017 | CAP-FND-002, 003 | Reduzir e aumentar a lotação com vagas ocupadas | Redução abaixo das ocupadas rejeitada pela contagem da FND | CT-F02-010 | W2 |
| XAC-FND-F03-001 | Lock, ocupação, transições e leitura da FND sustentam a compra | FND, F03 | F03 | DEP-018 | CAP-FND-002..005 | 30 compras simultâneas em 5 vagas | Exatamente 5 aceitas | CT-F03-018 | W3 |
| XAC-FND-F04-001 | Leitura de ingressos da FND chega à API | FND, F04 | F04 | DEP-019 | CAP-FND-005 | Comprar pela vitrine e consultar pela API | Mesmo ingresso, código e status | CT-F04-015 | W4 |
| XAC-FND-F05-001 | Lock e marcação de entrada da FND garantem uso único | FND, F05 | F05 | DEP-020 | CAP-FND-002, 004 | 10 check-ins simultâneos | 1 entrada liberada | CT-F05-008 | W4 |
| XAC-FND-F06-001 | Transições em lote da FND cumprem o cancelamento | FND, F06 | F06 | DEP-021 | CAP-FND-002, 004 | Cancelar com ingressos reais pendentes e confirmados | Todos viram cancelados ou estornados | CT-F06-013 | W5 |
| XAC-FND-F07-001 | Status literais e dinheiro da FND chegam ao painel | FND, F07 | F07 | DEP-022 | CAP-FND-001, 006 | Comprar pelos dois canais e abrir o painel | Contagens e receita corretas | CT-F07-016 | W6 |

### 26.1 Identidade × eventos (DEP-001)

| ID | Título | Feat. | Resp. | Dep. | Caps | Regras | Pré-condições | Sequência | Resultado | Evidência | Momento | Classe |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| XAC-F01-F02-001 | Organizador A não vê eventos de B | F01, F02 | F02 | DEP-001 | CAP-F01-001, CAP-F02-003 | R13, INV-011, RF-009 | Dois organizadores da seed, cada um com eventos | A faz login e lista seus eventos | Nenhum evento de B aparece | IT, E2E | W2 | Brief |
| XAC-F01-F02-002 | B não acessa a gestão de A | F01, F02 | F02 | DEP-001 | CAP-F01-001, CAP-F02-003, 005 | R13, INV-011 | Evento de A | B abre a URL de gestão e chama editar, publicar, preço e lotação do evento de A | Não encontrado em todas; evento de A inalterado | IT (todas as rotas), E2E | W2 | Brief |
| XAC-F01-F02-003 | Visitante e participante fora da área do organizador | F01, F02 | F02 | DEP-001 | CAP-F01-002 | R13 | Visitante e participante da seed | Acessam páginas e rotas de organizador | 401/403 no backend; UI redireciona | IT, E2E | W2 | Brief |

### 26.2 Identidade × ingressos (DEP-002, DEP-004)

| ID | Título | Feat. | Resp. | Dep. | Caps | Regras | Pré-condições | Sequência | Resultado | Evidência | Momento | Classe |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| XAC-F01-F03-001 | Participante vê só seus ingressos | F01, F03 | F03 | DEP-002 | CAP-F01-001, CAP-F03-002 | R13, INV-014 | Participantes P1 (seed) e P2 (cadastrado), cada um com compras | P1 abre "Meus ingressos" e tenta o detalhe de um ingresso de P2 | Lista só de P1; detalhe de P2 → não encontrado | IT, E2E | W3 | Brief |
| XAC-F01-F03-002 | Compra vinculada ao ator da sessão | F01, F03 | F03 | DEP-002 | CAP-F01-001, 004, CAP-F03-001 | R13 | P1 logado | Compra enviando id de P2 no corpo; visitante tenta comprar | Ingresso pertence a P1; visitante é barrado | IT | W3 | INV |
| XAC-F01-F04-001 | Chave da seed nas três rotas | F01, F04 | F04 | DEP-004 | CAP-F01-003, 005 | [P03] 7.16 | Ambiente com seed | Chama as 3 rotas com a chave documentada no README e com uma chave desativada | 2xx com a chave válida; 401 `unauthorized` com a desativada | CT | W4 | Brief |
| XAC-M-001 | Compra de parceiro não vai para conta de participante | F01, F03, F04 | F04 | DEP-004, DEP-006 | CAP-F01-001, CAP-F03-001, 002 | R13 | Participante da seed com e-mail E | Parceiro compra com `buyerEmail = E`; participante abre "Meus ingressos" | Ingresso não aparece para o participante; `GET /api/partner/tickets/{id}` o retorna | CT, IT | W4 | Brief |

### 26.3 Eventos × compras (DEP-003, VAL-001)

| ID | Título | Feat. | Resp. | Dep. | Caps | Regras | Pré-condições | Sequência | Resultado | Evidência | Momento | Classe |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| XAC-F02-F03-001 | Rascunho não aceita compra | F02, F03 | F03 | DEP-003 | CAP-F02-002, CAP-F03-001 | R02 (indício), RF-015 | Evento criado por F02 e não publicado | Participante tenta comprar pelo id | Evento indisponível; nenhum ingresso | IT | W3 | Brief |
| XAC-F02-F03-002 | Publicado com vagas aceita | F02, F03 | F03 | DEP-003 | CAP-F02-001, 002, CAP-F03-001 | R07 | Evento publicado por F02 | Compra pela vitrine | Ingresso `pending`; vagas −1 na vitrine | IT, E2E | W3 | Brief |
| XAC-F02-F03-003 | Esgotado rejeita e vitrine avisa | F02, F03 | F03 | DEP-003 | CAP-F02-001, CAP-F03-003 | R07, INV-001 | Evento com lotação 2 | 2 compras reais; 3ª compra; visitante abre a vitrine | 3ª rejeitada como esgotado; vitrine mostra "Ingressos esgotados" | IT, E2E | W3 | Brief |
| XAC-F02-F03-004 | Lotação não cai abaixo das ocupadas | F02, F03 | F03 | DEP-003, VAL-001 | CAP-F02-004, CAP-F03-003 | R07, INV-001, INV-002 | Lotação 5; 2 compras reais `pending` (final 0003) e 1 `confirmed` | Reduz para 2; depois para 3 | 2 rejeitado; 3 aceito | IT | W3 | Brief |
| XAC-F02-F03-005 | Preço novo não altera compras anteriores | F02, F03 | F03 | DEP-003 | CAP-F02-004, CAP-F03-005 | INV-008 | Compra real a R$ 100,00 | Organizador muda para R$ 150,00; nova compra | 1º ingresso 10000; 2º 15000 | IT | W3 | Brief |
| XAC-F02-F03-006 | Recusa devolve a vaga à vitrine | F02, F03 | F03 | DEP-003 | CAP-F03-003, 004 | R07, INV-003 | Lotação 1 | Compra com final 0002; aguarda; outra compra | Vitrine volta a 1 vaga; segunda compra aceita | IT, ASYNC | W3 | INV |
| XAC-F02-F03-007 | Alteração de lotação concorrente com compras | F02, F03 | F03 | VAL-001 | CAP-F02-004, CAP-FND-002, CAP-F03-001 | R07, RNF-007 | Lotação 10 | Rajada de 20 compras enquanto reduz a lotação para 5 | Em nenhum instante ocupadas > lotação; resultado final coerente | CONC-04 | W3 | Brief |

### 26.4 Compras × API de parceiros (DEP-005, DEP-006, VAL-009)

| ID | Título | Feat. | Resp. | Dep. | Caps | Regras | Pré-condições | Sequência | Resultado | Evidência | Momento | Classe |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| XAC-F02-F04-001 | API lista o mesmo que a vitrine | F02, F04 | F04 | DEP-005 | CAP-F02-001, CAP-F04-001 | INV-013, RF-010 | Eventos em `draft`, publicado e publicado esgotado | Compara vitrine e `GET /api/partner/events` | Mesmo conjunto (esgotado incluído) e mesmas vagas | CT, E2E | W4 | Brief |
| XAC-F03-F04-001 | Dois canais, mesma disponibilidade | F03, F04 | F04 | DEP-006 | CAP-F03-001, 003 | R07, INV-013 | Lotação 3 | 2 compras pela vitrine; `GET` na API; 1 compra pela API; mais 1 pela API | API mostra 1 vaga; 3ª compra 202; 4ª 409 `sold_out` | CT, IT | W4 | Brief |
| XAC-F03-F04-002 | Ingresso da vitrine consultável pela API | F03, F04 | F04 | DEP-006 | CAP-F03-002 | [P02] visibilidade | Compra pela vitrine | `GET /api/partner/tickets/{ticketId}` | 200 com `code`, `eventId` e `status` iguais aos da vitrine | CT | W4 | Brief |
| XAC-F03-F04-003 | Mesma máquina de estados pela API | F03, F04 | F04 | DEP-006 | CAP-F03-001, 004 | R07, INV-013 | Evento com vagas | Compras pela API com finais 0001 e 0002; consulta após 5 s | `confirmed` e `declined`; vaga do recusado liberada | CT, ASYNC | W4 | Brief |
| XAC-F03-F04-004 | Esgotamento pela API aparece na vitrine | F03, F04 | F04 | DEP-006 | CAP-F03-003 | R07 | Lotação 2 | 2 compras pela API; visitante abre a vitrine; participante tenta comprar | "Ingressos esgotados"; compra pela vitrine rejeitada | CT, E2E | W4 | Brief |
| XAC-F03-F04-005 | Mesma regra de cartão nos dois canais | F03, F04 | F04 | DEP-006 | CAP-F03-001 | [P03] 7.15 | Cartão sem 16 dígitos | Compra pela vitrine e pela API | Vitrine: erro de validação; API: 422 `invalid_request`; nenhum ingresso | CT, IT | W4 | INV |
| XAC-M-005 | **Fluxo oficial de concorrência** | F02, F03, F04 | F04 | DEP-006 | CAP-F02-004, CAP-F03-001, 003, 004, CAP-F04-001 | R07, INV-001, RNF-006 | Duas rodadas independentes, cada uma em evento **novo** publicado com lotação 5; modo padrão do gateway; cartões final 0001 | 30 `POST` simultâneos pela API por rodada; aguarda até 10 s; lê `availableSeats` | Por rodada: exatamente **5 × 202** e **25 × 409**; nenhuma venda acima da lotação; **5 `confirmed` em até 10 s**; **0 vagas** | Script HTTP (CONC-01, CONC-02) com saída salva | W4 (e HML) | Brief |
| XAC-M-006 | Vitrine e API disputando as mesmas vagas | F02, F03, F04 | F04 | VAL-009 | CAP-F03-001, CAP-F04-001 | R07, INV-013 | Lotação 5 | 15 compras pela vitrine e 15 pela API, simultâneas | Exatamente 5 aceitas no total; ocupadas = 5 | CONC-03 | W4 | Brief |

### 26.5 Compras × check-in (DEP-007..009)

| ID | Título | Feat. | Resp. | Dep. | Caps | Regras | Pré-condições | Sequência | Resultado | Evidência | Momento | Classe |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| XAC-F01-F05-001 | Check-in só do organizador dono | F01, F05 | F05 | DEP-007 | CAP-F01-001, 002, CAP-F05-001 | R13 | Evento de A com ingresso confirmado | Participante, visitante e B tentam o check-in | Negado; ingresso inalterado | IT, E2E | W4 | Brief |
| XAC-F02-F05-001 | Check-in no evento da página de gestão | F02, F05 | F05 | DEP-008 | CAP-F02-003, 005 | R10 | A com eventos X e Y; ingresso confirmado de X | Abre check-in pela página de gestão de Y e informa o código | "Ingresso inválido para este evento" | IT, E2E | W4 | INV |
| XAC-F03-F05-001 | Pendente não entra | F03, F05 | F05 | DEP-009 | CAP-F03-002, CAP-F05-001 | R10 | Compra real com final 0003 (ainda `pending`) | Check-in | "Ingresso não confirmado" | IT | W4 | Brief |
| XAC-F03-F05-002 | Recusado não entra | F03, F05 | F05 | DEP-009 | CAP-F03-002, 004 | R10 | Compra real com final 0002, após recusa | Check-in | "Ingresso não confirmado" | IT | W4 | Brief |
| XAC-F03-F05-003 | Confirmado entra uma vez | F03, F05 | F05 | DEP-009 | CAP-F03-002, CAP-F05-001 | R10, INV-010, INV-015 | Compra real com final 0001, confirmada | Check-in duas vezes | "Entrada liberada" e depois "Ingresso já utilizado"; status `confirmed` | IT, E2E | W4 | Brief |
| XAC-F03-F05-004 | Ingresso de outro evento | F03, F05 | F05 | DEP-009 | CAP-F03-002 | R10 | Compra real confirmada no evento X | Check-in no evento Y do mesmo organizador | "Ingresso inválido para este evento" | IT | W4 | Brief |
| XAC-F03-F05-005 | Check-ins concorrentes | F03, F05 | F05 | DEP-009 | CAP-F03-002, CAP-F05-001 | INV-010, RNF-008 | Compra real confirmada | 10 check-ins simultâneos | 1 "Entrada liberada" | CONC-05 | W4 | Brief |

### 26.6 API de parceiros × check-in (VAL-002, checkpoint IC-W4)

| ID | Título | Feat. | Resp. | Dep. | Caps | Regras | Pré-condições | Sequência | Resultado | Evidência | Momento | Classe |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| XAC-F04-F05-001 | Ingresso vendido pela API faz check-in | F04, F05 | F05 | VAL-002 | CAP-F04-001, CAP-F05-001 | R10, INV-013 | F04 e F05 integradas na `main` | Parceiro compra (0001); aguarda `confirmed`; organizador faz check-in com o `code` | "Entrada liberada" | CT + E2E | IC-W4 | Brief |
| XAC-F04-F05-002 | API reflete `checkedIn` | F04, F05 | F04 | VAL-002 | CAP-F04-001, CAP-F05-002 | R10 | Ingresso do caso anterior | `GET /api/partner/tickets/{ticketId}` antes e depois do check-in | `checkedIn` false → true; `status` continua `confirmed` | CT | IC-W4 | Brief |

### 26.7 Eventos, compras e cancelamento (DEP-010..012, VAL-003, VAL-004)

| ID | Título | Feat. | Resp. | Dep. | Caps | Regras | Pré-condições | Sequência | Resultado | Evidência | Momento | Classe |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| XAC-F01-F06-001 | Só o dono cancela | F01, F06 | F06 | DEP-010 | CAP-F01-002, CAP-F06-001 | R13 | Evento publicado de A | B e um participante tentam cancelar | Negado; evento continua `published` | IT | W5 | Brief |
| XAC-F02-F06-001 | Cancelado não edita | F02, F06 | F06 | DEP-011 | CAP-F02-004, CAP-F06-001 | R11, INV-006 | Evento cancelado por F06 | Edita dados, preço e lotação pelas rotas de F02 | Todas rejeitadas | IT | W5 | Brief |
| XAC-F02-F06-002 | Cancelado não republica | F02, F06 | F06 | DEP-011 | CAP-F02-004, CAP-F06-001 | R11, INV-006 | Evento cancelado | Publica | Rejeitado; continua `cancelled` | IT | W5 | Brief |
| XAC-F02-F06-003 | Cancelado some da vitrine | F02, F06 | F06 | DEP-011 | CAP-F02-001, CAP-F06-001 | R11, INV-004 | Evento publicado visível | Cancela; abre a vitrine e o detalhe | Ausente da vitrine; detalhe indisponível para compra | IT, E2E | W5 | Brief |
| XAC-F02-F06-004 | Página de gestão de evento cancelado | F02, F06 | F06 | DEP-011 | CAP-F02-005 | R11 | Evento cancelado | Organizador abre a URL de gestão | Mostra estado cancelado; sem ações de editar, publicar ou cancelar | E2E | W5 | INV |
| XAC-M-002 | Cancelado não vende em nenhum canal | F02, F03, F04, F06 | F06 | DEP-012, VAL-004 | CAP-F03-001, CAP-F04-001, CAP-F06-001 | R11, INV-005 | Evento publicado com vagas | Cancela; compra pela vitrine; compra pela API | Vitrine: evento indisponível; API: 404 `event_not_available`; nenhum ingresso | IT, CT | W5 | Brief |
| XAC-F03-F06-001 | Confirmados viram estornados | F03, F06 | F06 | DEP-012 | CAP-F03-004, CAP-F06-002 | R11 | 3 compras reais confirmadas (0001) | Cancela | 3 `refunded` | IT | W5 | Brief |
| XAC-F03-F06-002 | Pendentes viram cancelados | F03, F06 | F06 | DEP-012 | CAP-F03-004, CAP-F06-002 | R11 | 2 compras reais `pending` (0003) | Cancela | 2 `cancelled` | IT | W5 | Brief |
| XAC-F03-F06-003 | Aprovação tardia não reativa | F03, F06 | F06 | VAL-003 | CAP-F03-004, CAP-F06-002 | R11, INV-007 | Compra com final 0003 | Cancela durante a espera; aguarda 40 s (ou perfil de teste) | Continua `cancelled`; job ignorado; vaga não volta a ser ocupada | ASYNC-04 | W5 | Brief |
| XAC-F03-F06-004 | Recusa tardia não altera | F03, F06 | F06 | VAL-003 | CAP-F03-004, CAP-F06-002 | R11, INV-007 | Compra com final 0004 | Cancela durante a espera; aguarda | Continua `cancelled` (não vira `declined`) | ASYNC | W5 | Brief |
| XAC-F03-F06-005 | Disputa compra × cancelamento | F03, F06 | F06 | VAL-003 | CAP-F03-001, CAP-F06-001 | R11, INV-005, INV-007 | Lotação 50 | Rajada de compras e cancelamento simultâneos | Toda compra aceita antes do commit vira `cancelled`/`refunded`; posteriores rejeitadas; nenhum `pending`/`confirmed` ao final | CONC | W5 | Brief |
| XAC-F03-F06-006 | Prazo com ingressos reais | F03, F06 | F06 | DEP-012 | CAP-F06-002 | R11, INV-T01 | Compras reais `pending`, `confirmed` e `declined` | Cancela e mede | Em ≤ 10 s nenhum `pending`/`confirmed`; `declined` intacto | IT | W5 | Brief |
| XAC-F04-F06-001 | API reflete o cancelamento | F04, F06 | F06 | VAL-004 | CAP-F04-001, CAP-F06-001, 002 | R11 | Evento com ingresso vendido pela API | Cancela; `GET /api/partner/events`; `GET /api/partner/tickets/{id}` | Evento ausente da lista; ingresso `refunded` ou `cancelled` | CT | W5 | Brief |
| XAC-M-007 | Cancelamento × worker × check-in concorrentes | F03, F05, F06 | F06 | VAL-003, VAL-005 | CAP-F03-004, CAP-F05-001, CAP-F06-002 | R10, R11, INV-007, INV-009 | Evento com ingressos `pending` vencendo e `confirmed` | Cancela enquanto o worker aplica resultados e o organizador faz check-ins | Nenhum ingresso ativo após o commit; nenhuma reativação; check-ins após o commit → "Evento cancelado" | CONC-06 | W5 | Comp |

### 26.8 Cancelamento × check-in (VAL-005)

| ID | Título | Feat. | Resp. | Dep. | Caps | Regras | Pré-condições | Sequência | Resultado | Evidência | Momento | Classe |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| XAC-F05-F06-001 | Cancelado não libera entrada | F05, F06 | F06 | VAL-005 | CAP-F05-001, CAP-F06-001 | R10, R11, INV-009 | Ingresso real `confirmed` não usado | Cancela; faz check-in imediatamente | "Evento cancelado" | IT, E2E | W5 | Brief |
| XAC-F05-F06-002 | Precedência R10 no evento cancelado | F05, F06 | F06 | VAL-005 | CAP-F05-001, CAP-F06-001 | R10 | Evento X cancelado; ingresso de Y; ingresso de X que estava `pending` | Check-in em X com cada código | Código de Y → "Ingresso inválido para este evento"; código de X → "Evento cancelado" | IT | W5 | Brief |
| XAC-F05-F06-003 | Alternativa autorizada na tela | F05, F06 | F06 | VAL-005 | CAP-F02-005, CAP-F05-001 | R10 | Evento cancelado | Organizador abre a tela onde o ingresso aparece com o campo de check-in | Mensagem "Evento cancelado" no lugar do campo, na página de gestão | E2E | W5 | Brief |

### 26.9 Painel (DEP-013..015, VAL-006..008)

| ID | Título | Feat. | Resp. | Dep. | Caps | Regras | Pré-condições | Sequência | Resultado | Evidência | Momento | Classe |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| XAC-F01-F07-001 | Painel só do dono | F01, F07 | F07 | DEP-013 | CAP-F01-002, CAP-F07-001 | R13 | Evento de A | B, participante e visitante abrem o painel | Negado; nenhum número | IT, E2E | W6 | Brief |
| XAC-F02-F07-001 | Painel acompanha a lotação editada | F02, F07 | F07 | DEP-014 | CAP-F02-004, CAP-F07-001 | R12 | Lotação 5, 2 compras | Organizador aumenta para 8 pela gestão e abre o painel pela página de gestão | Vagas disponíveis = 6 | IT, E2E | W6 | INV |
| XAC-F03-F07-001 | Receita histórica R$ 350,00 | F02, F03, F07 | F07 | DEP-015 | CAP-F03-005, CAP-F07-001 | R12, INV-008 | Preço R$ 100,00 | 2 compras reais confirmadas; preço → R$ 150,00; 1 compra confirmada; abre o painel | Receita **R$ 350,00**; Confirmados 3 | IT, E2E | W6 | Brief |
| XAC-F03-F07-002 | Status reais refletidos | F03, F07 | F07 | DEP-015 | CAP-F03-004, CAP-F07-001 | R12 | Compras reais 0001, 0002 e 0003 | Abre o painel antes e depois dos resultados | Pendentes, Confirmados e vagas mudam conforme o gateway; recusado não conta | IT | W6 | Brief |
| XAC-F03-F07-003 | Mesmas vagas em todo lugar | F03, F04, F07 | F07 | DEP-015 | CAP-F03-003, CAP-F07-001 | R12, RNF-005 | Compras mistas | Compara vitrine, `availableSeats` da API e painel | Três números iguais | IT, CT | W6 | Brief |
| XAC-M-003 | Painel considera os dois canais | F03, F04, F07 | F07 | VAL-006 | CAP-F03-001, CAP-F04-001, CAP-F07-001 | R12, INV-013 | Evento novo | 1 compra confirmada pela vitrine e 1 pela API | Confirmados 2; Receita soma as duas | IT, CT | W6 | Brief |
| XAC-F05-F07-001 | Check-in altera o indicador | F05, F07 | F07 | VAL-007 | CAP-F05-002, CAP-F07-001 | R12 | 2 confirmados | 1 check-in válido e 1 rejeitado ("já utilizado") | Check-ins = 1 | IT, E2E | W6 | Brief |
| XAC-F06-F07-001 | Indicadores após cancelamento | F06, F07 | F07 | VAL-008 | CAP-F06-002, CAP-F07-001 | R11, R12, INV-004, INV-012 | Cenário R$ 350,00 + 1 `pending` | Cancela; abre o painel | Receita R$ 0,00; Confirmados 0; Pendentes 0; Estornados 3; Vagas 0 | IT, E2E | W6 | Brief |
| XAC-M-004 | Estornado com check-in não conta | F05, F06, F07 | F07 | VAL-007, VAL-008 | CAP-F05-002, CAP-F06-002, CAP-F07-001 | R12, INV-012 | Confirmado com check-in | Cancela; abre o painel | Check-ins 0; Receita 0; Estornados 1 | IT | W6 | Brief |
| XAC-M-008 | Fluxo oficial visto no painel | F02, F03, F04, F07 | F07 | VAL-006 | CAP-F03-003, CAP-F07-001 | R07, R12 | Execução de XAC-M-005 | Abre o painel dos dois eventos | Confirmados 5; Vagas 0; Receita = 5 × preço | IT | W6 | INV |

### 26.10 Cobertura dos cenários obrigatórios do [P03] 7.13

| Grupo do [P03] | Cenários | Critérios |
|---|---|---|
| Identidade e gestão de eventos | 3 | XAC-F01-F02-001..003 |
| Identidade e ingressos | 2 | XAC-F01-F03-001, XAC-M-001 |
| Eventos e compras | 5 | XAC-F02-F03-001..005 |
| Compras e API de parceiros | 4 | XAC-F03-F04-001..004 |
| Compras e check-in | 4 | XAC-F03-F05-001..004 |
| API de parceiros e check-in | 2 | XAC-F04-F05-001, 002 |
| Eventos, compras e cancelamento | 5 | XAC-M-002, XAC-F02-F06-001, 002, XAC-F03-F06-001, 002 |
| Pagamentos e cancelamento | 3 | XAC-F03-F06-003..005 |
| Cancelamento e check-in | 2 | XAC-F05-F06-001, 002 |
| Compras, eventos e painel | 3 | XAC-M-003, XAC-F03-F07-001, 003 |
| Check-in, cancelamento e painel | 5 | XAC-F05-F07-001, XAC-F06-F07-001 (receita e confirmados), XAC-M-004, XAC-F06-F07-001 (vagas 0) |
| Concorrência entre canais e funcionalidades | 4 | XAC-M-005, XAC-M-006, XAC-F02-F03-007, XAC-F03-F05-005 |

Os 42 cenários do [P03] estão cobertos por 40 critérios distintos (XAC-F06-F07-001 cobre três cenários). Os outros 18 critérios cobrem dependências sem cenário listado no [P03] (XAC-F01-F03-002, XAC-F01-F04-001, XAC-F02-F04-001, XAC-F01-F05-001, XAC-F02-F05-001, XAC-F01-F06-001, XAC-F01-F07-001, XAC-F02-F07-001) e invariantes ou validações complementares (XAC-F02-F03-006, XAC-F03-F04-005, XAC-F02-F06-003, XAC-F02-F06-004, XAC-F03-F06-006, XAC-F04-F06-001, XAC-F05-F06-003, XAC-F03-F07-002, XAC-M-007, XAC-M-008).

### 26.11 Momento de validação e critérios que aguardam integrações futuras

| Critério | Feature que entrega a operação | Capacidade que falta | Quando pode ser exercitado | Contrato responsável |
|---|---|---|---|---|
| Redução de lotação com compras reais (XAC-F02-F03-004, 007) | F02 (W2) | CAP-F03-001/003 | W3 | F03 |
| "Ingressos esgotados" com compras reais (XAC-F02-F03-003) | F02 (W2) | CAP-F03-003 | W3 | F03 |
| Ingresso da API no check-in (XAC-F04-F05-001, 002) | F04 e F05 (W4) | a outra feature da wave | IC-W4 | F05 / F04 |
| Check-in em cancelado (XAC-F05-F06-*) | F05 (W4) | CAP-F06-001 | W5 | F06 |
| API após cancelamento (XAC-F04-F06-001, XAC-M-002) | F04 (W4) | CAP-F06-001/002 | W5 | F06 |
| Painel com check-in e estorno (XAC-F05-F07-001, XAC-F06-F07-001, XAC-M-004) | F05, F06 | CAP-F07-001 | W6 | F07 |
| Fluxo oficial no painel (XAC-M-008) | F04 | CAP-F07-001 | W6 | F07 |

Durante a avaliação individual (antes do momento), esses itens aparecem no relatório como **pendentes por dependência**. Um relatório com pendências **não** é aprovação integral; o relatório mais recente de cada feature precisa aprovar todos os itens do seu contrato ao final do projeto.

---

## 27. Requisitos transversais de engenharia

Não pertencem a uma feature de produto. **Etapa** indica quem entrega: P04 (specs, planos e contratos), FND (W0), Wn (cada wave), HML (homologação).

### 27.1 Fundação (W0)

| ID | Critério | Etapa | Artefato | Evidência | Conclusão quando |
|---|---|---|---|---|---|
| AC-FND-001 | Esquema base com `CHECK` dos status literais, canal, `checked_in`, `UNIQUE(code)` e `buyer_email` | FND | Migrations `V1_*` | IT de constraints | Teste verde e avaliado |
| AC-FND-002 | `TicketLifecycle` aplica exatamente a matriz de transições ([architecture.md §15.3](architecture.md#153-matriz-de-transições)): permitidas passam; proibidas, duplicadas e tardias afetam 0 linhas | FND | Módulo `tickets` | UT de todas as células + IT | Idem |
| AC-FND-003 | `EventLocks` exige transação ativa, usa `READ COMMITTED` e a ordem `events → tickets` | FND | Módulo `events` | IT | Idem |
| AC-FND-004 | `OccupancyQuery` conta só `pending` + `confirmed` | FND | `TicketOccupancyQuery` | IT com fixture | Idem |
| AC-FND-005 | ArchUnit: sem ciclos; acesso só por `api`; escrita de ingressos só por `TicketLifecycle`; lock só por `EventLocks`; `web` sem `persistence` | FND | Testes de arquitetura | G2 | Idem |
| AC-FND-006 | Dinheiro em centavos (`Money`), sem `double`; `Clock` injetável | FND | `shared` | UT | Idem |

### 27.2 Harness Engineering

| ID | Critério | Etapa | Artefato | Evidência | Momento | Conclusão quando |
|---|---|---|---|---|---|---|
| AC-ENG-001 | Sobe por **um único comando** a partir de clone limpo, numa máquina com só Linux/macOS, Docker, Git e Node LTS | FND | Scripts e Compose (nomes PENDENTES, OPEN-A11) | G6: clone → comando → health `UP` | W0 e HML | Executado por avaliador em diretório recém-clonado |
| AC-ENG-002 | Encerra por **um único comando**, sem containers remanescentes | FND | Script | G6: `docker ps` vazio para o projeto | W0 e HML | Idem |
| AC-ENG-003 | Execução unificada dos gates G1–G7 por um comando | FND | Script de gates | Saída do comando | W0, cada wave, HML | Gates rodam em worktree isolado |
| AC-ENG-004 | Testes automatizados executados nos gates com relatórios salvos | FND | JUnit XML, Playwright, saída de concorrência | Arquivos de relatório | cada wave | Relatórios referenciados pela avaliação |
| AC-ENG-005 | Seed automática na subida e idempotente | FND, F01 | `SeedContributor` | Rodar 2× → mesmas contagens | W1 e HML | Contagens iguais |
| AC-ENG-006 | Seed com **2 organizadores e 1 participante** e uma chave de parceiro | F01 | Seed | IT + README | W1 | Logins e chave funcionam |
| AC-ENG-007 | Gateway simulado é o modo padrão com tempos oficiais | F03 | Configuração | AC-F03-011 | W3 e HML | ASYNC-07 verde |
| AC-ENG-008 | Nenhuma credencial real de pagamento; segredos fora do Git; sem cartão, senha ou chave nos logs | todas | `.env.example`, G7 | LOG-01, varredura de segredos | cada wave | G7 verde |
| AC-ENG-009 | `AGENTS.md` na raiz com as regras de fronteira, contratos compartilhados, avaliação, imutabilidade e branches | FND | `AGENTS.md` | Inspeção | W0 (atualizado por wave) | Comandos de subir, derrubar e gates e mapa dos artefatos |

### 27.3 Spec-Driven Development

| ID | Critério | Etapa | Artefato | Evidência | Momento | Conclusão quando |
|---|---|---|---|---|---|---|
| AC-ENG-010 | PRD completo: features, Provides/Consumes, grafo, waves, critérios individuais e cross-feature | P03 | `docs/PRD.md` | Este documento + revisão humana | Agora | Revisão humana aprovar e brief reconciliado |
| AC-ENG-011 | Spec, plano e contrato por feature (inclusive FND), preservando os IDs deste PRD; todo AC e XAC vira item verificável | P04 | Specs, planos, contratos | Matriz [§32.3](#323-planejamento-dos-contratos-futuros) | P04 | Nenhum critério desaparece |

### 27.4 Avaliação independente

| ID | Critério | Etapa | Artefato | Evidência | Momento | Conclusão quando |
|---|---|---|---|---|---|---|
| AC-ENG-012 | Implementador e avaliador com contextos separados (sessões e worktrees distintos) | cada wave | Relatório registra sessão/agente | Relatório + histórico | cada avaliação | Nenhuma feature avaliada pelo próprio implementador |
| AC-ENG-013 | Avaliação baseada no contrato, com evidência observável por item | cada wave | Relatório | Itens com evidência | cada avaliação | Todo item tem evidência |
| AC-ENG-014 | Relatório contém data, commit avaliado, ferramenta, modelo, veredito por item e evidências | cada wave | Relatório | Inspeção | cada avaliação | Campos presentes |
| AC-ENG-015 | Relatórios novos a cada avaliação e imutáveis após o commit | cada wave | Pasta de relatórios | `git log --follow`: cada arquivo tem um único commit de criação | cada avaliação | Nenhuma modificação posterior |
| AC-ENG-016 | Reavaliação após correção gera novo relatório; reprovados ficam no histórico | cada wave | Relatórios | Sequência de arquivos | cada correção | Relatório mais recente aprova tudo |

### 27.5 Desenvolvimento paralelo

| ID | Critério | Etapa | Artefato | Evidência | Momento | Conclusão quando |
|---|---|---|---|---|---|---|
| AC-ENG-017 | Pelo menos uma wave paralela com branches independentes | W4 | `feature/F04-partner-api`, `feature/F05-check-in` | Histórico git | W4 | Duas branches com commits próprios |
| AC-ENG-018 | Implementação simultânea comprovada: 1º commit de F04 < último de F05 **e** 1º de F05 < último de F04 | W4 | Histórico | Datas dos commits (script de verificação) | IC-W4 | As duas desigualdades verdadeiras |
| AC-ENG-019 | PRs integrados à `main` (merge sem squash, proposta) e links no README | W4 | PRs | GitHub + README | IC-W4 | PRs `merged` |

### 27.6 Estado do projeto

| ID | Critério | Etapa | Artefato | Evidência | Momento | Conclusão quando |
|---|---|---|---|---|---|---|
| AC-ENG-020 | Arquivo de tracking com status de cada feature ([§31.1](#311-estados-de-progresso)) e link para o relatório mais recente | P04 define; cada wave atualiza | `project-state.json` | Inspeção | cada wave | Arquivo existe e está atualizado |
| AC-ENG-021 | Estado registrado coerente com a realidade | cada wave, HML | Arquivo de estado | `Concluída` ⇔ relatório mais recente aprovado + PR integrado + gates verdes | HML | Nenhuma divergência |

### 27.7 Entrega final

| ID | Critério | Etapa | Artefato | Evidência | Momento | Conclusão quando |
|---|---|---|---|---|---|---|
| AC-ENG-022 | Repositório público no GitHub | HML | Repositório | URL acessível sem login | HML | Público |
| AC-ENG-023 | Todos os artefatos na `main` | HML | `main` | Inspeção | HML | Nada fora da `main` |
| AC-ENG-024 | README completo: URLs do produto e da API, credenciais da seed, chave de parceiro, comandos, mapa dos artefatos, links dos PRs da wave paralela, justificativas das decisões técnicas | HML | `README.md` | Inspeção | HML | Todos os itens presentes |
| AC-ENG-025 | Homologação final registrada: G1–G7 e todos os XAC reexecutados na `main` | HML | Registro de homologação | Relatório | HML | Tudo verde |
| AC-ENG-026 | Fluxo oficial do avaliador (18 passos) aprovado na `main` | HML | Registro | Execução passo a passo | HML | Passos do [§32.5](#325-fluxo-oficial-do-avaliador) |

---

## 28. Estratégia de handoff

O handoff é um **arquivo no repositório**, não uma conversa. Proposta: um handoff por feature ao fim da sua wave (local e formato definidos no Passo 04).

### 28.1 Conteúdo obrigatório

| Campo | Exemplo do que registrar |
|---|---|
| Feature | F03 |
| Versão da spec | `spec F03 v1.2` |
| Branch e commit de referência | `feature/F03-purchases` @ hash; commit de merge na `main` |
| Capacidades efetivamente entregues | CAP-F03-001..005, com o critério que comprova cada uma |
| Contratos disponibilizados | `PurchaseService`, `PurchaseResult` (assinaturas) |
| Dependências satisfeitas | DEP-002, DEP-003 |
| Comandos de execução | subir, gates, seed |
| Resultado dos gates | G1–G5 com links dos relatórios |
| Avaliações | Lista de relatórios, o mais recente primeiro |
| Limitações conhecidas | Ex.: regra do cartão provisória (OPEN-A04) |
| Decisões tomadas | Decisões locais e ADRs novos |
| Critérios pendentes | XAC pendentes por dependência e a wave que os fecha |
| Riscos de integração | Ex.: ponto de extensão da página de gestão |
| Alterações em contratos compartilhados | Nenhuma, ou a mudança aditiva com consumidores afetados |

### 28.2 Protocolo do agente consumidor

1. Ler este PRD.
2. Consultar Provides e Consumes da sua feature ([§21](#21-provides-e-consumes)).
3. Ler a spec, o plano, o contrato e os contratos internos relevantes ([integration-contracts.md](architecture/integration-contracts.md)).
4. Verificar a **disponibilidade real** das dependências: handoff do provedor, relatório aprovado, PR integrado e gates verdes na `main`.
5. Validar os exemplos de integração (rodar os XAC já aprovados que usam a capacidade).
6. Registrar inconsistências **antes** de alterar qualquer contrato compartilhado.

> [!CAUTION]
> Nenhum agente resolve incompatibilidade alterando silenciosamente as responsabilidades de outra feature. Mudança em contrato compartilhado: só aditiva durante uma wave; incompatível exige ADR novo e atualização de todos os consumidores no mesmo PR, fora da wave paralela (architecture.md §25).

---

## 29. Estratégia de avaliação independente

```mermaid
flowchart TB
    A["1 Spec plano e contrato disponíveis"]:::fnd --> B["2 Implementação por agente"]:::seq
    B --> C["3 Testes do implementador"]:::seq
    C --> D["4 Commit candidato registrado"]:::seq
    D --> E["5 Avaliador com contexto novo"]:::chk
    E --> F["6 Executa itens do contrato"]:::chk
    F --> G["7 Novo relatório"]:::chk
    G -->|reprovado| H["8 Correção"]:::risk
    H --> I["9 Nova avaliação e novo relatório"]:::chk
    I --> G
    G -->|aprovado| J["10 PR integrado"]:::seq
    J --> K["11 Gates na main"]:::chk
    K --> L["12 Validação cross-feature"]:::chk
    L --> M["13 Estado do projeto atualizado"]:::fnd
    classDef fnd fill:#F3F4F6,stroke:#6B7280,color:#1F2937
    classDef seq fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef chk fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
    classDef risk fill:#FEE2E2,stroke:#DC2626,color:#7F1D1D
```

- O avaliador **não** recebe a narrativa do implementador como fonte de verdade: recebe o contrato, o commit e o ambiente, e verifica o comportamento diretamente.
- Relatórios reprovados permanecem; cada avaliação gera um **arquivo novo**; nada é sobrescrito.

| Atividade | Quem | Base | Substitui as outras? |
|---|---|---|---|
| Testes do implementador | Implementador | Código e spec | Não |
| Avaliação independente da feature | Avaliador separado | Contrato da feature | Não |
| Validação cross-feature | Avaliador separado | XAC no momento definido | Não |
| Homologação final da `main` | Avaliador separado | Fluxo oficial + todos os XAC + G1–G7 | Não |

---

## 30. Definition of Ready

Condições para **iniciar** a implementação de uma feature. Estado atual em 2026-11-28 (nenhum item é marcado como cumprido se depende do Passo 04 ou do harness):

| Item | FND | F01 | F02 | F03 | F04 | F05 | F06 | F07 |
|---|---|---|---|---|---|---|---|---|
| Feature descrita no PRD | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Requisitos associados | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Regras de negócio identificadas | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Invariantes documentados | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Provides definidos | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Consumes definidos | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Dependências identificadas | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Spec disponível | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Plano disponível | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Contrato disponível | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Critérios individuais definidos | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Critérios cross-feature definidos | n/a | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Responsável pela validação integrada identificado | n/a | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |
| Decisões arquiteturais relevantes aprovadas | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Dependências obrigatórias disponíveis | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Ambiente de desenvolvimento utilizável | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Branch ou worktree preparado | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Ausência de impedimentos críticos | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |

Atualização de 2026-11-29: o texto de R01–R13 está no [brief](brief.md) e os ADRs estão `Accepted`; a situação atual da DoR está em [foundation-readiness.md](development/foundation-readiness.md).

---

## 31. Definition of Done

Uma feature só está **Concluída** quando todos os itens abaixo são verdadeiros. Código implementado não basta.

- [ ] Implementação finalizada no escopo da feature.
- [ ] Invariantes da feature preservados.
- [ ] Testes automatizados aprovados nos gates.
- [ ] Contrato integralmente exercitado.
- [ ] Avaliação independente realizada, com relatório produzido.
- [ ] **Relatório mais recente aprovado em todos os itens** (sem pendências).
- [ ] Evidências disponíveis e referenciadas.
- [ ] Capacidades fornecidas documentadas no handoff.
- [ ] Critérios cross-feature atribuídos ao seu contrato aprovados após a integração real.
- [ ] Pull Request integrado à `main`.
- [ ] Gates aprovados na `main` após a integração.
- [ ] Documentação atualizada (README, `AGENTS.md` se aplicável).
- [ ] Estado do projeto atualizado.
- [ ] Nenhum impedimento crítico conhecido.

### 31.1 Estados de progresso

Nomes propostos para a governança futura; o arquivo de tracking **não** é criado aqui.

```mermaid
stateDiagram-v2
    [*] --> Planejada
    Planejada --> Pronta: DoR atendida
    Pronta --> EmImplementacao
    EmImplementacao --> EmAvaliacao: commit candidato
    EmAvaliacao --> Reprovada: item reprovado
    Reprovada --> EmImplementacao: correção
    EmAvaliacao --> AguardandoIntegracao: itens próprios aprovados
    AguardandoIntegracao --> AguardandoValidacaoCross: PR integrado e gates verdes
    AguardandoValidacaoCross --> Concluida: XAC aprovados e relatório integral
    AguardandoValidacaoCross --> Reprovada: XAC reprovado
    Planejada --> Bloqueada
    Pronta --> Bloqueada
    EmImplementacao --> Bloqueada
    Bloqueada --> Pronta: impedimento resolvido
    Concluida --> [*]
    classDef seq fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef chk fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
    classDef risk fill:#FEE2E2,stroke:#DC2626,color:#7F1D1D
    class Concluida seq
    class EmAvaliacao,AguardandoIntegracao,AguardandoValidacaoCross chk
    class Reprovada,Bloqueada risk
```

| Estado | Significado |
|---|---|
| Planejada | Descrita no PRD |
| Pronta para implementação | DoR atendida |
| Em implementação | Agente implementador trabalhando |
| Em avaliação | Avaliador independente executando o contrato |
| Reprovada | Último relatório tem item reprovado |
| Aguardando integração | Itens próprios aprovados; PR aberto |
| Aguardando validação cross-feature | Integrada; XAC dependentes de features futuras ainda pendentes |
| Concluída | DoD inteira |
| Bloqueada | Dependência ou impedimento crítico |

---

## 32. Matrizes de rastreabilidade

### 32.1 Regras de negócio

| Regra | Resumo ([texto no brief](brief.md)) | Features | Critérios individuais | Critérios cross-feature | Passos do fluxo oficial |
|---|---|---|---|---|---|
| R01 | campos do evento; data no futuro | F02 | AC-F02-002..006 | — | 2, 3 |
| R02 | rascunho; só publicado aparece e vende | F02, F03, F04 | AC-F02-001, 007; AC-F03-013; AC-F04-002 | XAC-F02-F03-001; XAC-F02-F04-001 | 2, 4 |
| R03 | lotação ≥ ocupadas; preço vale para compras futuras | F02, F03 | AC-F02-010..012; AC-F03-014 | XAC-F02-F03-004, 005, 007 | 9 |
| R04 | página de gestão com URL própria reúne todas as operações | F02, F05, F07 | AC-F02-009; AC-F05-013; AC-F07-001 | XAC-F02-F05-001; XAC-F02-F07-001 | 9–14 |
| R05 | vagas ocupadas e disponíveis | F03, F06, F07 | AC-F03-001; AC-F06-011; AC-F07-006 | XAC-F03-F07-003 | 4, 6, 8, 14 |
| R06 | um ingresso por compra, nasce pendente, sem esperar o gateway | F03, F04 | AC-F03-001, 002, 004; AC-F04-003 | XAC-F03-F04-001 | 5, 6 |
| R07 | sem vaga é recusada; nunca passa da lotação | F02, F03, F04 | AC-F02-011, 012; AC-F03-012, 018; AC-F04-010 | XAC-F02-F03-003; XAC-M-005, 006, 008 | 7, 15 |
| R08 | aprovação confirma; recusa libera a vaga | F03 | AC-F03-006..010 | XAC-F02-F03-006; XAC-F03-F04-003 | 5, 8 |
| R09 | código único; Meus ingressos | F03 | AC-F03-003, 015 | XAC-F01-F03-001 | 5 |
| R10 | precedência e mensagens do check-in | F05 | AC-F05-001..009, 013 | XAC-F03-F05-001..005; XAC-F04-F05-001, 002; XAC-F05-F06-001..003 | 10, 11, 14 |
| R11 | cancelamento irreversível em até 10 s | F06 | AC-F06-001..009, 011 | XAC-F02-F06-001..004; XAC-F03-F06-001..006; XAC-F04-F06-001 | 12–14 |
| R12 | indicadores do painel | F07 | AC-F07-001..012 | XAC-F03-F07-001..003; XAC-F06-F07-001; XAC-M-003, 004, 008 | 9, 10, 14, 15 |
| R13 | isolamento do organizador | F01, F02, F05, F06, F07 | AC-F01-006; AC-F02-013..015; AC-F05-010, 011; AC-F06-008; AC-F07-013 | XAC-F01-F02-001..003; XAC-F01-F05-001; XAC-F01-F06-001; XAC-F01-F07-001 | 11 |

**Cobertura:** 13 de 13 regras citadas em critérios.

### 32.2 Dependências

| Dependência | Provedor | Consumidor | Capacidade | Critério cross-feature | Momento de validação |
|---|---|---|---|---|---|
| DEP-001 | F01 | F02 | CAP-F01-001, 002 | XAC-F01-F02-001..003 | W2 |
| DEP-002 | F01 | F03 | CAP-F01-001, 002, 004 | XAC-F01-F03-001, 002 | W3 |
| DEP-003 | F02 | F03 | CAP-F02-001, 002 | XAC-F02-F03-001..006 | W3 |
| DEP-004 | F01 | F04 | CAP-F01-003 | XAC-F01-F04-001, XAC-M-001 | W4 |
| DEP-005 | F02 | F04 | CAP-F02-001 | XAC-F02-F04-001 | W4 |
| DEP-006 | F03 | F04 | CAP-F03-001..003 | XAC-F03-F04-001..005, XAC-M-001, 005 | W4 |
| DEP-007 | F01 | F05 | CAP-F01-001, 002 | XAC-F01-F05-001 | W4 |
| DEP-008 | F02 | F05 | CAP-F02-003, 005 | XAC-F02-F05-001 | W4 |
| DEP-009 | F03 | F05 | CAP-F03-002 | XAC-F03-F05-001..005 | W4 |
| DEP-010 | F01 | F06 | CAP-F01-001, 002 | XAC-F01-F06-001 | W5 |
| DEP-011 | F02 | F06 | CAP-F02-003, 005 | XAC-F02-F06-001..004 | W5 |
| DEP-012 | F03 | F06 | CAP-F03-002, 004 | XAC-F03-F06-001, 002, 006, XAC-M-002 | W5 |
| DEP-013 | F01 | F07 | CAP-F01-001, 002 | XAC-F01-F07-001 | W6 |
| DEP-014 | F02 | F07 | CAP-F02-003, 005 | XAC-F02-F07-001 | W6 |
| DEP-015 | F03 | F07 | CAP-F03-003, 005 | XAC-F03-F07-001..003 | W6 |
| VAL-001..009 | — | — | — | ver [§22.2](#222-dependências-de-validação-e-integração) | W3–W6 |

Resultado: **15 de 15** dependências de implementação e **9 de 9** de validação têm pelo menos um XAC.

### 32.3 Planejamento dos contratos futuros

| Critérios | Feature responsável | Contrato futuro | Dependências | Evidência esperada |
|---|---|---|---|---|
| AC-FND-001..006 | FND | Contrato FND | — | UT, IT, ARCH |
| AC-F01-001..009 | F01 | Contrato F01 | FND | IT, E2E |
| AC-F02-001..016; XAC-F01-F02-001..003 | F02 | Contrato F02 | F01 | IT, E2E |
| AC-F03-001..020; XAC-F01-F03-001, 002; XAC-F02-F03-001..007 | F03 | Contrato F03 | F01, F02 | IT, ASYNC, CONC, E2E |
| AC-F04-001..016; XAC-F01-F04-001; XAC-F02-F04-001; XAC-F03-F04-001..005; XAC-F04-F05-002; XAC-M-001, 005, 006 | F04 | Contrato F04 | F01, F02, F03 (+F05 em IC-W4) | CT, script de concorrência |
| AC-F05-001..013; XAC-F01-F05-001; XAC-F02-F05-001; XAC-F03-F05-001..005; XAC-F04-F05-001 | F05 | Contrato F05 | F01, F02, F03 (+F04 em IC-W4) | UT, IT, CONC, E2E |
| AC-F06-001..011; XAC-F01-F06-001; XAC-F02-F06-001..004; XAC-F03-F06-001..006; XAC-F04-F06-001; XAC-F05-F06-001..003; XAC-M-002, 007 | F06 | Contrato F06 | F01, F02, F03, F04, F05 | IT, ASYNC, CONC, E2E |
| AC-F07-001..016; XAC-F01-F07-001; XAC-F02-F07-001; XAC-F03-F07-001..003; XAC-F05-F07-001; XAC-F06-F07-001; XAC-M-003, 004, 008 | F07 | Contrato F07 | F01..F06 | IT, E2E |
| AC-ENG-001..026 | Transversal | Contrato de harness/homologação (P04 decide se vira contrato FND + HML) | — | Ver §27 |

Cada critério individual está no contrato da sua feature; cada XAC está no contrato de uma das participantes. **Nenhum critério sem contrato.**

### 32.4 Requisitos de engenharia

| Requisito (P01) | Critério | Etapa responsável | Artefato | Evidência |
|---|---|---|---|---|
| RE-001 Repositório público | AC-ENG-022 | HML | Repositório | URL |
| RE-002..RE-006 PRD, P/C, grafo, waves, cross-feature | AC-ENG-010 | P03 | `docs/PRD.md` | Este documento |
| RE-007 Spec, plano e contrato | AC-ENG-011 | P04 | Specs, planos, contratos | Matriz §32.3 |
| RE-008 Harness mínimo | AC-ENG-001..009 | FND | Scripts, gates, seed, `AGENTS.md` | G1–G7 |
| RE-009 Docker | AC-ENG-001 | FND | Compose | G6 |
| RE-010 Comandos | AC-ENG-001..003 | FND | Scripts | Execução |
| RE-011 Seed idempotente | AC-ENG-005, 006 | FND, F01 | Seed | 2 execuções |
| RE-012 AGENTS.md | AC-ENG-009 | FND | `AGENTS.md` | Inspeção |
| RE-013..RE-016 Paralelismo | AC-ENG-017..019 | W4 | Branches, PRs | Histórico git |
| RE-017, RE-018 Avaliação independente e imutável | AC-ENG-012..016 | cada wave | Relatórios | Histórico |
| RE-019 Arquivo de estado | AC-ENG-020, 021 | P04, cada wave | Arquivo de estado | Inspeção |
| RE-020 README | AC-ENG-024 | HML | README | Inspeção |
| RE-021 Homologação | AC-ENG-025, 026 | HML | Registro | Execução |
| RE-022 Entrega na `main` | AC-ENG-023 | HML | `main` | Inspeção |

### 32.5 Fluxo oficial do avaliador

Texto completo no [brief](brief.md); homologado por CT-HML-012.

| Passo | Verificação | Features | Itens de contrato |
|---|---|---|---|
| 1 | Produto acessível em `$WEB`, seed carregada, sem outro passo | FND, F01 | CT-FND-007, CT-F01-010 |
| 2 | Deslogado, vitrine e `GET /api/partner/events` não mostram E1 | F02, F04 | CT-F02-001, CT-F02-005, CT-F04-002 |
| 3 | Criação rejeitada | F02 | CT-F02-003 |
| 4 | Aparece na vitrine e na API com `availableSeats` 2 e `priceCents` 10000 | F02, F04 | CT-F02-006, CT-F04-001 |
| 5 | "Meus ingressos": pendente e, em até 5 s, confirmado; código C1 | F01, F03 | CT-F01-001, CT-F03-006, CT-F03-015 |
| 6 | 202 `pending` (`$T2`, C2); `availableSeats` 0 | F03, F04 | CT-F04-003, CT-F04-014 |
| 7 | 409 `sold_out`; vitrine mostra "Ingressos esgotados" ao participante | F03, F04 | CT-F04-009, CT-F03-012 |
| 8 | `$T2` `declined`, `availableSeats` 1; T3 `confirmed` em até 5 s | F03, F04 | CT-F03-009, CT-F04-016 |
| 9 | Redução rejeitada; mudança aceita; painel 3 / 0 / 0 / 0 / R$ 350,00 / 0 | F02, F03, F07 | CT-F03-021, CT-F03-014, CT-F07-010 |
| 10 | "Entrada liberada", "Ingresso já utilizado", "Ingresso não confirmado", "Ingresso inválido para este evento"; Check-ins 1 | F05, F07 | CT-F05-001, CT-F05-002, CT-F05-005, CT-F07-003 |
| 11 | Nenhum dado de E1 para B, participante e deslogado; C3 "Ingresso inválido para este evento" | F02, F05, F07 | CT-F02-011, CT-F02-012, CT-F02-013, CT-F07-006, CT-F05-003 |
| 12 | T6 confirmado antes do cancelamento | F03, F06 | CT-F06-011 |
| 13 | Fora da vitrine e da API; compra 404 `event_not_available`; em até 10 s T6 `refunded` e T5 `cancelled`; gestão não permite editar | F06 | CT-F06-005, CT-F06-010, CT-F06-011, CT-F06-013 |
| 14 | T5 continua `cancelled`; "Evento cancelado"; painel 0 / 0 / 0 / 0 / R$ 0,00 / 1 | F05, F06, F07 | CT-F06-011, CT-F06-019, CT-F07-011 |
| 15 | Exatamente 5 × 202 e 25 × 409; em até 10 s Confirmados 5 e vagas 0 | F03, F04, F07 | CT-F04-019, CT-F07-017 |
| 16 | 401 `unauthorized`; 422 `invalid_request`; 404 `ticket_not_found` | F04 | CT-F04-005, CT-F04-006, CT-F04-007 |
| 17 | Gates passam; nenhuma porta nem container; sobe sem erro; credenciais funcionam | FND, F01 | CT-FND-007, CT-FND-008, CT-FND-009, CT-F01-011 |
| 18 | Critérios de Especificação, Avaliação e estado e Paralelismo atendidos; cada relatório em um único commit | todas | CT-HML-001, CT-HML-004, CT-HML-007, CT-HML-008, CT-HML-010 |

**Cobertura:** 18 de 18 passos mapeados.

---

## 33. Riscos e limitações

Reaproveita RISK-xxx (P01) e ARISK-xx (P02) sem repeti-los; abaixo só os riscos do planejamento.

| ID | Descrição | Features | Impacto | Prob. | Mitigação | Responsável | Validação |
|---|---|---|---|---|---|---|---|
| PRISK-01 | 🟥 Brief divergir de [P01]/[P02]/[P03] (regras, contrato, 18 passos) | todas | Alto | Alta | Reconciliar requirements, arquitetura e PRD antes do Passo 04 | Humano + agente P03 | Revisão v1.0 |
| PRISK-02 | FND grande demais ou com regra de negócio sem avaliação | FND, F03, F06 | Médio | Média | FND tem contrato e avaliador próprios; escopo limitado a §13.1 | Agente FND | Avaliação W0 |
| PRISK-03 | Capacidade consumida sem provedor ou entregue tarde | F04–F07 | Alto | Baixa | Matriz §21; DoR exige provedor `Concluída` | Agente consumidor | DoR |
| PRISK-04 | Regras duplicadas (vagas, compra, filtro de eventos) | F02, F03, F04, F07 | Alto | Média | Capacidades únicas; ArchUnit; XAC-F03-F07-003 | Avaliadores | XAC |
| PRISK-05 | Critérios que dependem de features futuras ficarem "aprovados" cedo | F02, F04, F05 | Alto | Média | Estado "pendente por dependência"; DoD exige relatório integral | Avaliadores | §26.11 |
| PRISK-06 | Conflito de arquivos e migrations na wave paralela | F04, F05 | Médio | Média | Interfaces congeladas, `buyer_email` antes (DEC-05), faixas de migration | Agentes W4 | IC-W4 |
| PRISK-07 | Página de gestão vira ponto de conflito entre F02, F05, F06 e F07 | F02, F05–F07 | Médio | Média | Ponto de extensão em CAP-F02-005; ordem planejada W5/W6 | Agente F02 / P04 | E2E |
| PRISK-08 | Paralelismo sem evidência (commits sequenciais, squash) | F04, F05 | Alto | Média | Regra AC-ENG-018; merge sem squash; commits pequenos e frequentes | Agentes W4 | Script de datas |
| PRISK-09 | Modo rápido do gateway vazar para o padrão ou aprovações com mocks | F03 | Alto | Baixa | AC-F03-011, ASYNC-07; RST-10 | Avaliador F03 | HML |
| PRISK-10 | Complexidade acima de 8–12 h (7 features + FND + 58 XAC) | todas | Médio | Alta | Critérios reutilizam os mesmos cenários de teste; frontend mínimo; specs curtas | P04 | Acompanhamento |
| PRISK-11 | Regressão de feature anterior por feature posterior | todas | Alto | Média | Gates completos a cada merge; XAC reexecutados em HML | Avaliadores | G1–G7 |
| PRISK-12 | Avaliador influenciado pelo implementador | todas | Alto | Média | Contexto separado; contrato como única base (§29) | Harness | AC-ENG-012 |
| PRISK-13 | ADRs mudarem após revisão e invalidarem capacidades | FND, F03, F06 | Alto | Média | Revisar ADRs antes do Passo 04; PRD referencia capacidades, não detalhes | Humano | Revisão |

**Limitações desta execução:** brief ausente; ADRs `Proposed`; nenhuma pesquisa externa; nada foi executado (critérios não verificados).

---

## 34. Decisões em aberto

### 34.1 Decisões tomadas neste PRD (propostas, sujeitas a revisão)

| ID | Decisão | Motivo |
|---|---|---|
| DEC-01 | Manter 7 features | §13 |
| DEC-02 | W0 = FND, entrega transversal | Quebra o ciclo F02↔F03; congela contratos para W4 |
| DEC-03 | Identificadores CAP, DEP, VAL, XAC-M | Estabilidade para o Passo 04 |
| DEC-04 | XAC no contrato da participante de wave mais tardia (exceção: XAC-F04-F05-002 em F04) | É quem conclui a integração |
| DEC-05 | `buyer_email` e campo no comando de compra entram na FND/F03 | Evita F04 alterar `tickets` em W4 (exige atualizar ADR-003 e data-model) |
| DEC-06 | F06 em W5 e F07 em W6 por ordem planejada | §23 |
| DEC-07 | Listagem inclui esgotados | DIV-03 |
| DEC-08 | Merge sem squash na wave paralela | Preserva evidência temporal |

### 34.2 Questões em aberto que afetam o PRD

| ID | Questão | Impacto no PRD | Bloqueia | Proposta |
|---|---|---|---|---|
| OPEN-P-01 | Brief ausente (R01, R03–R06, R08, R09; critérios oficiais; 18 passos; Tecnologias; Entregável) | Rastreabilidade incompleta; possíveis critérios faltando | Conclusão do PRD v1.0 | Adicionar `docs/brief.md` e reconciliar |
| OPEN-P-02 | ADR-001..012 `Proposed` | DoR "decisões aprovadas" falha para todas | Início de W0 | Revisão humana; mínimo: ADR-003, 004, 005, 006, 007, 008, 009, 012 |
| OPEN-P-03 | 404 × 403 para recurso alheio (OPEN-A02) | Resultado esperado de XAC de isolamento | Contratos F02, F05–F07 | 404 |
| OPEN-P-04 | Formato do corpo de erro da API, formato de `startsAt`, tipos exatos | AC-F04-014 | Contrato F04 | Ler no brief |
| OPEN-P-05 | Regra de validade do cartão (OPEN-A04) | AC-F03-005, AC-F04-008, XAC-F03-F04-005 | Contrato F03 | Ler no brief |
| OPEN-P-06 | Cancelar rascunho (OPEN-A03) | AC-F06-009 | Contrato F06 | Rejeitar |
| OPEN-P-07 | Em qual tela o "campo de check-in" é substituído por "Evento cancelado" | AC-F05-013, XAC-F05-F06-003 | Contratos F05, F06 | Página de gestão (architecture §17) |
| OPEN-P-08 | `ticketId` e `code` são o mesmo valor? (OPEN-A07) | AC-F04-003/004, check-in | Contratos F03, F04 | Valores distintos |
| OPEN-P-09 | F06 em W4 como terceira paralela? | Waves | Plano | Não (DEC-06) |
| OPEN-P-10 | `eventId` malformado na API: 404 ou 422 (OPEN-A10) | AC-F04-009 | Contrato F04 | 404 |
| OPEN-P-11 | Visitante compra sem conta? (OPEN-A12) | AC-F03-019 | Contrato F03 | Não |
| OPEN-P-12 | Ingresso usado é estornado? (OPEN-A13) | AC-F06-010, XAC-M-004 | Contrato F06 | Sim, mantém `checkedIn` |
| OPEN-P-13 | Nomes dos comandos, conteúdo mínimo do harness e do `AGENTS.md`, formato do arquivo de estado | AC-ENG-001..009, 020 | FND | `npm run up/down/gates/seed` |
| OPEN-P-14 | Eventos de exemplo na seed | AC-ENG-006 | F01/F02 | Ler no brief |
| OPEN-P-15 | Campos do cadastro de participante | AC-F01-001 | Contrato F01 | Ler no brief |

---

## 35. Revisão de completude

| Análise | Resultado | Evidência |
|---|---|---|
| Completude | ⚠️ Tudo o que [P01]–[P03] trazem está coberto; o brief pode trazer mais | §32.1, OPEN-P-01 |
| Consistência | ✅ com as fontes disponíveis; 11 divergências registradas e não resolvidas silenciosamente | §12.1 |
| Dependências | ✅ 27 capacidades, todas com provedor | §21.3 |
| Grafo | ✅ acíclico, ordenação topológica válida | §22.5 |
| Waves | ✅ respeitam o grafo; W4 tem 2 features sem aresta entre si | §23, §24 |
| Critérios de aceite | ✅ Given/When/Then com evidência; ⚠️ 6 dependem de pendência (AC-F01-001, AC-F03-005, AC-F03-019, AC-F04-014, AC-F06-009, AC-F06-010) | §25 |
| Integração | ✅ 15/15 DEP e 9/9 VAL com XAC | §32.2 |
| Avaliação | ✅ todo critério tem contrato futuro e evidência observável | §32.3 |
| Rastreabilidade | ⚠️ 7 regras sem texto; 0/18 passos | §32.1, §32.5 |
| Viabilidade | ⚠️ volume de critérios alto para 8–12 h; mitigado por reaproveitamento de cenários (PRISK-10) | §33 |

---

## 36. Handoff para a próxima etapa

> Destinado ao agente do **Passo 04 — specs, planos e contratos**. Autossuficiente: não depende do histórico desta sessão.

> [!WARNING]
> Antes de começar, verificar se o brief foi adicionado. Se foi, reconciliar requirements.md, architecture.md e este PRD (OPEN-P-01) e pedir a revisão humana dos ADRs (OPEN-P-02). **Preservar todos os identificadores** deste PRD (F, CAP, DEP, VAL, AC, XAC, AC-FND, AC-ENG); mudanças geram novos IDs, nunca reutilização.

| Tema | Onde está |
|---|---|
| Resumo do produto | [§2](#2-resumo-executivo), [§3](#3-contexto-do-produto) |
| Requisitos originais | [requirements.md](requirements.md) (RF, RNF, RE, INV, OPEN) |
| Referências arquiteturais | [§12](#12-referências-arquiteturais); [architecture.md](architecture.md); [integration-contracts.md](architecture/integration-contracts.md) |
| Lista definitiva de features | FND + F01–F07 ([§13](#13-visão-geral-das-features)) |
| Responsabilidades e fronteiras | §14–§20 |
| Provides e Consumes | [§21](#21-provides-e-consumes); [capability-matrix.md](product/capability-matrix.md) |
| Grafo | [§22](#22-grafo-de-dependências); [dependency-graph.md](product/dependency-graph.md) |
| Ordem das waves | W0 FND → W1 F01 → W2 F02 → W3 F03 → W4 F04 ∥ F05 → IC-W4 → W5 F06 → W6 F07 → HML |
| Features paralelas | F04 e F05 ([§24](#24-estratégia-de-paralelização)) |
| Critérios individuais | [§25](#25-critérios-de-aceite-individuais) (101) + AC-FND (6) |
| Critérios cross-feature e responsáveis | [§26](#26-critérios-de-aceite-cross-feature) (58) |
| Mapeamento para contratos | [§32.3](#323-planejamento-dos-contratos-futuros) |
| Invariantes críticos | INV-001, 007, 008, 009, 010, 011, 012, 013, T01 |
| Restrições arquiteturais | Lock na linha do evento; `READ COMMITTED`; `TicketLifecycle` único; job na transação da compra; cancelamento em transação única; painel por consulta única; dono no `WHERE`; tempos oficiais por padrão; contrato fixo |
| Definition of Ready / Done | [§30](#30-definition-of-ready), [§31](#31-definition-of-done) |
| Riscos | [§33](#33-riscos-e-limitações) |
| Decisões em aberto | [§34](#34-decisões-em-aberto) |
| Requisitos transversais | [§27](#27-requisitos-transversais-de-engenharia) |

**O próximo agente deve garantir que:**

1. Cada critério individual vire pelo menos um item verificável do contrato da sua feature.
2. Cada XAC vire pelo menos um item verificável do contrato da feature responsável indicada.
3. Nenhum critério obrigatório desapareça; critérios PENDENTES continuem marcados como tal.
4. As specs respeitem as decisões arquiteturais (e acompanhem o status dos ADRs).
5. Os planos respeitem dependências e waves, incluindo a partida comum de F04 e F05.
6. Spec, plano e contrato da **FND** também sejam criados (W0).
7. O formato dos relatórios de avaliação, do handoff e do arquivo de estado seja definido (AC-ENG-014, 020; §28).
