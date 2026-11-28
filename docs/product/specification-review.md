# Catraca — Revisão das especificações (Passo 04)

> Validação dos pré-requisitos documentais, divergências encontradas e decisões tomadas neste passo, impacto dos ADRs ainda `Proposed`, revisão crítica de specs, planos e contratos e a simulação de um agente novo. **Não é avaliação de features**: nada foi implementado.

> **Legenda de cores:** ⬜ Fundação · 🟩 Feature sequencial · 🟦 Feature paralela · 🟧 Checkpoint · 🟥 Risco ou pendência

---

## 1. Fontes analisadas

| Fonte | Situação |
|---|---|
| Brief *"Catraca: do brief ao produto em modo agente"* | ❌ **Ausente** (verificado em 2026-11-28: sem `docs/brief.md` nem equivalente) |
| [requirements.md](../requirements.md) v0.1.0-parcial | Lido (RF, RNF, RE, INV, OPEN) |
| [architecture.md](../architecture.md) e [architecture/](../architecture/) | Lidos (módulos, estados, contratos C-01..C-14, T-01..T-15, P1..P9, testes, segurança) |
| [ADR-001..012](../adrs/README.md) | Lidos; todos `Proposed` |
| [PRD.md](../PRD.md) e [product/](./) | Lidos integralmente; divisão FND + F01–F07 adotada |
| Texto da instrução do Passo 04 **[P04]** | Fonte do contrato completo da API, regra do cartão, cenários do painel e do cancelamento, comando oficial de concorrência e associação regra ↔ feature |
| Handoffs anteriores | §36 do PRD, §30 da arquitetura |
| Instruções do repositório (`AGENTS.md`, `CLAUDE.md`) | Não existem |

---

## 2. Validação dos pré-requisitos documentais (Etapa 7.1)

| Verificação | Resultado | Observação |
|---|---|---|
| Todas as features têm identificador | ✅ | FND, F01–F07 |
| Todas têm responsabilidade definida | ✅ | PRD §13–§20 |
| Todo Provide tem provedor | ✅ | 27 capacidades |
| Todo Consume tem capacidade correspondente | ✅ | [contract-traceability.md §4](contract-traceability.md#4-compatibilidade-entre-provides-e-consumes) |
| Grafo acíclico | ✅ | Arestas só de wave menor para maior |
| Waves respeitam dependências | ✅ | W0 → W6 |
| Existe wave paralela | ✅ | W4: F04 ∥ F05 |
| Critérios individuais definidos | ✅ | 101 + 6 AC-FND |
| Cada dependência tem XAC | ✅ | 15/15 DEP, 9/9 VAL |
| R01–R13 contempladas | ⚠️ | Representadas por feature (associação [P04]); **7 sem texto** |
| XAC com responsável | ✅ | 58/58 |
| Decisões arquiteturais disponíveis | ⚠️ | Existem, mas `Proposed` (§4) |

**Lacunas que impedem especificar uma feature:** nenhuma impede a **escrita** das specs. Impedem a **conclusão** sem ressalvas: texto de R01, R03–R06, R08, R09; os 18 passos do avaliador; o formato de `startsAt`; a aprovação dos ADRs. Nenhuma foi compensada com requisito inventado.

---

## 3. Divergências e pendências

### 3.1 Divergências novas deste passo

| ID | Divergência | Artefatos afetados | Impacto | Resolução proposta (nenhum artefato anterior foi alterado) |
|---|---|---|---|---|
| DIV-P04-01 | Brief continua ausente | todos | Rastreabilidade incompleta | Reconciliar quando chegar (OPEN-P-01) |
| DIV-P04-02 | [P04] define cabeçalho `X-Api-Key` e corpo de erro `{"error": "<codigo>"}` | integration-contracts §5.2; OPEN-A05; OPEN-P-04 | Fecha parte da pendência | Adotado em F01/F04; continuam PENDENTES o formato de `startsAt` e se a lista é array na raiz |
| DIV-P04-03 | [P04] define cartão com **exatamente 16 dígitos** | async-processing §1; OPEN-A04; OPEN-P-05 | Fecha a regra do cartão | Adotado (`^[0-9]{16}$`); Luhn **não** exigido (Sup) |
| DIV-P04-04 | Exemplos `tkt_51xq` / `evt_8f2k` × UUID do data-model | data-model §2 | Nenhum: o [P04] diz que são exemplos | UUID mantido (Sup); exemplo reforça `ticketId ≠ code` (OPEN-P-08) |
| DIV-P04-05 | [P04]: evento tem nome, data/hora, local, lotação ≥ 1, **preço > 0**; data-model tem `title`, `description`, `CHECK (price_cents >= 0)`; T-09 aceita preço ≥ 0 | data-model §2.2; transaction-boundaries T-09; ADR-003 | Preço zero seria aceito | Coluna `name`, sem `description`; `CHECK (capacity >= 1)` e `CHECK (price_cents > 0)` na FND; atualizar ADR-003/data-model na revisão |
| DIV-P04-06 | Código do ingresso: data-model propõe 10 caracteres; exemplo do [P04] tem 8 | data-model §2.3 | Estético | 8 caracteres Crockford base32 (Sup) |
| DIV-P04-07 | Faixas de migration: FND usa `V1_*` (PRD AC-FND-001) e a convenção `V<feature>_*` daria `V1_*` a F01 | architecture §25 | Colisão de versões Flyway | FND `V1_0NN`; F01 `V1_1NN` (reservada); demais `V<n>_*` |
| DIV-P04-08 | [P04] associa R01–R09 a features sem trazer o texto | requirements §8; PRD §32.1 | Permite representar as regras | Associação registrada nas specs (§8) e na matriz; nenhum comportamento inventado |
| DIV-P04-09 | Cenário pós-cancelamento do [P04] (1 confirmado + 1 pendente → Estornados 1) difere do dado do XAC-F06-F07-001 do PRD (R$ 350 + 1 pendente → Estornados 3) | PRD §26.9 | Nenhum conflito de regra | Os dois cenários em CT-F07-011 |
| DIV-P04-10 | Cenário R$ 350,00 do [P04] espera Vagas 0, o que fixa a lotação em 3 (o PRD não fixava) | PRD XAC-F03-F07-001 | Dado de teste | Lotação 3 em CT-F07-010 |
| DIV-P04-11 | Rotas internas não existiam fixadas | architecture §21; security §3 | Contratos dependem de rotas | Fixadas no [README §3.4](../features/README.md#34-rotas) e nas specs §20 (propostas) |
| DIV-P04-12 | Tela da alternativa "Evento cancelado": PRD propôs a página de gestão; esta spec usa a **página de check-in** (e a gestão de evento cancelado não oferece check-in) | PRD OPEN-P-07; architecture §17/§21 | Resultado esperado de CT-F05-011 e CT-F06-019 | Proposta registrada; confirmar com o brief |
| DIV-P04-13 | Saúde exposta como `/api/health` (proxy do Actuator) | architecture §23 | Nenhum | Proposta; Passo 05 decide |
| DIV-P04-14 | Estrutura de saída do [P04] lista só F01–F07 | P04 §8 | FND sem documentos | Pasta `FND-foundation/` criada (o PRD exige, §36 item 6) e contrato transversal `HML-homologation/` |

### 3.2 Decisões deste passo (propostas)

| ID | Decisão | Motivo |
|---|---|---|
| DEC-P04-01 | FND com spec, plano e contrato; HML só com contrato | PRD §32.3 deixa ao P04 |
| DEC-P04-02 | Regras comuns no [README](../features/README.md) e procedimentos em [shared-test-procedures.md](../features/shared-test-procedures.md) | Evitar repetição em 9 contratos |
| DEC-P04-03 | Rotas internas e formato de erro interno fixados | Contratos objetivos |
| DEC-P04-04 | Veredito em três níveis (APROVADA, APROVADA PARCIALMENTE, REPROVADA) | Integrar PR sem marcar `Concluída` e sem bloqueio circular |
| DEC-P04-05 | Locais de relatórios, evidências, handoff e estado | AC-ENG-015, 020; PRD §28 |
| DEC-P04-06 | Tolerâncias temporais: latência de aplicação ≤ 1,0 s; janelas de observação do cliente | Diferenciar atraso de falha (PROC-TIME) |
| DEC-P04-07 | Seed com e-mails `organizador.a@`, `organizador.b@`, `participante@catraca.test` | Contratos legíveis; senha e chave só em `.env` |
| DEC-P04-08 | `TicketView` ganha `participantId` e `createdAt` (aditivo a C-09) | "Meus ingressos" e posse |

### 3.3 Pendências herdadas que continuam abertas

OPEN-P-01 (brief), OPEN-P-02 (ADRs), OPEN-P-03 (404 × 403), OPEN-P-04 (parte: `startsAt`, array na raiz), OPEN-P-06 (cancelar rascunho), OPEN-P-07 (tela, ver DIV-P04-12), OPEN-P-09 (F06 em W4: mantido não), OPEN-P-10 (`eventId` malformado: 404), OPEN-P-11 (visitante não compra), OPEN-P-12 (ingresso usado é estornado), OPEN-P-13 (nomes de comandos), OPEN-P-14 (eventos de exemplo na seed: nenhum), OPEN-P-15 (campos do cadastro). **Resolvidas provisoriamente neste passo:** OPEN-P-05 (cartão), parte de OPEN-P-04 (corpo de erro e cabeçalho), OPEN-P-08 (ids distintos, coerente com o exemplo).

---

## 4. Impacto dos ADRs `Proposed`

Nenhum ADR foi tratado como aprovado. A tabela mostra o que muda se a revisão humana alterar cada um.

| ADR | Specs que dependem | Se for rejeitado ou alterado |
|---|---|---|
| ADR-001 Monólito modular | todas | Reescrita de todas as specs (§10, §19) |
| ADR-002 Stack | FND, todas as §28 | Planos e comandos; contratos mudam pouco (comportamento HTTP) |
| ADR-003 Dados | FND §18, F02, F03, F07 | Esquema; DIV-P04-05/06 precisam entrar no ADR |
| ADR-004 Concorrência | FND, F02, F03, F05, F06 | Interfaces de lock; CT-FND-003; procedimentos não mudam (comportamento) |
| ADR-005 Pagamentos | F03, F06 | Worker e CT-F03-017/020; tempos e resultados esperados continuam |
| ADR-006 Estados | FND, F03, F05, F06 | `TicketLifecycle`; CT-FND-002 |
| ADR-007 Cancelamento | F06, F07 | Se for assíncrono, CT-F06-004/011 continuam (limite 10 s), mas F07 precisaria de regra para a janela |
| ADR-008 Segurança | F01, todas as §23 | 404 × 403 em todos os itens de isolamento |
| ADR-009 Integração | FND, todas as §12–13 | Interfaces; fronteiras ArchUnit |
| ADR-010 Painel | F07 | Consulta única; CT-F07-007/008 |
| ADR-011 Testes | FND, todos os planos §11 | Gates |
| ADR-012 Infra | FND, F04/F05 (isolamento) | Comandos, PROC-ENV, CT-FND-007..009, 013 |

**DoR "decisões arquiteturais aprovadas": continua ❌ para todas as features.** Mínimo a revisar antes de W0: ADR-003, 004, 005, 006, 007, 008, 009, 012.

---

## 5. Revisão crítica

### 5.1 Specs

| Aspecto | Resultado |
|---|---|
| Clareza e completude | ✅ 30 seções em todas (seções sem aplicação justificadas) |
| Consistência com a arquitetura | ✅ C-xx, T-xx, P1–P9 reutilizados; ajustes só onde o [P04] obriga (DIV-P04-05) |
| Invariantes | ✅ INV-001..015 e T01 atribuídos (§9 de cada spec) |
| Interfaces bem definidas | ✅ assinaturas conceituais únicas (FND §19, F02 §19, F03 §19); nenhuma interface definida de duas formas |
| Responsabilidades delimitadas | ✅ "Proibido modificar" em §18 de cada spec |
| Ambiguidades impeditivas | ⚠️ só as pendências do brief (§3.3) |

### 5.2 Planos

| Aspecto | Resultado |
|---|---|
| Ordem e dependências | ✅ 78 tarefas, cada uma com predecessoras |
| Checkpoints | ✅ 5 a 7 por feature, todos verificáveis |
| Testes incrementais | ✅ testes junto de cada camada; concorrência em F03 logo após o núcleo |
| Cobertura da spec e do contrato | ✅ coluna "Critérios" liga tarefas a AC/XAC |
| Integração e avaliação | ✅ commit candidato, avaliação, PR sem squash, gates na `main`, handoff |
| Viabilidade em 8–12 h | ⚠️ volume alto (PRISK-10); mitigado por frontend mínimo e reaproveitamento de cenários |

### 5.3 Contratos

| Aspecto | Resultado |
|---|---|
| Objetividade e reprodutibilidade | ✅ resultados com valores exatos (códigos, corpos, mensagens, números do painel, janelas de tempo) |
| Pré-requisitos e ambiente | ✅ PROC-ENV; comandos marcados [PLANEJADO] |
| Evidências e reprovação | ✅ por item |
| Rastreabilidade | ✅ verificação automática: nenhum critério sem item, nenhum item sem origem |
| Cobertura cross-feature | ✅ 58/58 |
| Compatibilidade com o fluxo oficial | ❌ 0/18 passos (brief) |
| Itens que exigem inspeção de código | Só onde a garantia é estrutural (ArchUnit, somente leitura, configuração de tempo) |

### 5.4 Revisão global

| Aspecto | Resultado |
|---|---|
| Compatibilidade entre features | ✅ 14 incompatibilidades encontradas, 12 resolvidas, 2 pendentes de decisão humana (INC-11, INC-12) |
| Contradições entre documentos | ✅ nenhuma nova; divergências registradas, nenhuma alteração silenciosa |
| Dependências circulares | ✅ nenhuma |
| Wave paralela | ✅ viável ([matriz §6](contract-traceability.md#6-wave-paralela-f04--f05)) |
| Cobertura de requisitos | ⚠️ total para o que [P01]–[P04] trazem; R01–R06, R08, R09 sem texto |
| Tamanho do MVP | ⚠️ 144 itens de contrato: proporcional aos 191 critérios, mas pesado para 8–12 h |
| Independência de contexto | ✅ simulação abaixo |

---

## 6. Simulação conceitual de agentes novos

**Implementador de F05** recebe só o repositório e "implemente F05":

| Pergunta | Onde encontra | Suficiente? |
|---|---|---|
| O que implementar | F05 spec §4, §14, §20 | ✅ |
| Por que existe | spec §3; PRD §4 (falha F2) | ✅ |
| Tecnologias e decisões | spec §10; ADRs (com o aviso de `Proposed`) | ✅ |
| O que consumir | spec §13 + handoffs de F01–F03 | ✅ (depende dos handoffs futuros) |
| O que fornecer | spec §12 | ✅ |
| Sequência | plano §10 | ✅ |
| Como validar cada etapa | plano §12, TS-F05-* | ✅ |
| O que o avaliador vai verificar | contrato §12 | ✅ |
| Quando está concluída | plano §18; README §4.2–4.3 | ✅ |
| Como integrar | plano §15; matriz §6 | ✅ |

**Avaliador de F04** recebe "avalie F04 no commit X": encontra pré-requisitos (§7–11), comandos ([PLANEJADO] com o README do projeto), dados, procedimentos com valores exatos, regras de veredito e template. **Lacunas:** nomes reais dos comandos e das credenciais só existirão após a FND/F01 (o contrato aponta para o README); formato de `startsAt` (subitem condicional explícito). Nenhuma lacuna exige falar com o implementador.

---

## 7. Riscos identificados neste passo

| ID | Risco | Mitigação |
|---|---|---|
| SRISK-01 | Brief divergir das specs (regras, 18 passos, campos) | Gestão de alterações versionada ([README §7](../features/README.md#7-gestão-de-alterações)); reconciliação antes de W0 |
| SRISK-02 | ADRs alterados invalidarem interfaces | Tabela §4; contratos verificam comportamento, não implementação |
| SRISK-03 | Volume de avaliação alto (cenários com tempo oficial levam minutos) | Procedimentos compartilhados; um evento novo por item permite execução paralela pelo avaliador |
| SRISK-04 | Rotas internas propostas aqui serem trocadas na implementação | Mudança exige nova versão dos contratos; implementador não pode trocar sozinho |
| SRISK-05 | Tolerâncias temporais (≤ 1,0 s de aplicação) apertadas em máquinas lentas | Valores explícitos; ajuste é mudança de contrato registrada, não exceção ad hoc |
