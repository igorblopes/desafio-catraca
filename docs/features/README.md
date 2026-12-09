# Catraca — Índice das features (specs, planos e contratos)

> Ponto de entrada do **Passo 04**. Cada feature do [PRD](../PRD.md) tem três documentos: **spec** (o que construir e quais garantias manter), **plano** (como construir, em que ordem, com quais checkpoints) e **contrato** (como um avaliador independente decide PASS ou FAIL). Este índice também guarda as **regras comuns** que todos os contratos e planos usam, para que não se repitam em cada arquivo.

> **Legenda de cores:** ⬜ Fundação e harness · 🟩 Feature de wave sequencial · 🟦 Feature de wave paralela · 🟧 Checkpoint de integração e homologação · 🟥 Risco, pendência ou bloqueio

> [!NOTE]
> **2026-11-29:** ADR-001..012 passaram a `Accepted` ([CHG-001](../changes/CHG-001-accept-adrs.md)). Onde specs, planos e contratos dizem `Proposed`, vale o status atual do [índice de ADRs](../adrs/README.md). ~~O brief continua ausente.~~ *(Passo 19: o brief está em [docs/brief.md](../brief.md) desde 2026-11-29; a frase ficou de uma versão anterior desta nota.)*

> [!IMPORTANT]
> **Situação de execução em 2026-11-30 (Passo 19).** Todas as features foram implementadas, avaliadas e integradas. O campo "Situação documental" da tabela da §1 descreve a **versão dos documentos** (rascunho 0.2.0, nunca promovidos), não a execução. As specs e os planos ganharam uma seção final "Notas de implementação (Passo 19)" que aponta o que foi efetivamente feito; os **contratos não foram alterados**.
>
> | Feature | Estado | Relatório mais recente | Commit avaliado | PR / merge | Handoff de implementação |
> |---|---|---|---|---|---|
> | FND | `COMPLETED` | [EVAL-FND-002](FND-foundation/evaluations/EVAL-FND-002-20261201.md) APROVADA | `8035afa` | [#39](https://github.com/igorblopes/desafio-catraca/pull/39) / `8022823` | [HO-FND-002](FND-foundation/handoffs/HO-FND-002-implementation.md) |
> | F01 | `COMPLETED` | [EVAL-F01-001](F01-identity/evaluations/EVAL-F01-001-20261129.md) APROVADA | `1863881` | [#7](https://github.com/igorblopes/desafio-catraca/pull/7) / `d3fbdcf` | [HO-F01-001](F01-identity/handoffs/HO-F01-001-implementation.md) |
> | F02 | `COMPLETED` | [EVAL-F02-001](F02-events/evaluations/EVAL-F02-001-20261129.md) APROVADA | `0ba8a30` | [#9](https://github.com/igorblopes/desafio-catraca/pull/9) / `c6d1fd7` | [HO-F02-002](F02-events/handoffs/HO-F02-002-implementation.md) |
> | F03 | `COMPLETED` | [EVAL-F03-001](F03-purchases/evaluations/EVAL-F03-001-20261129.md) APROVADA | `a366b93` | [#13](https://github.com/igorblopes/desafio-catraca/pull/13) / `a55a473` | [HO-F03-001](F03-purchases/handoffs/HO-F03-001-implementation.md) |
> | F04 | `COMPLETED` | [EVAL-F04-003](F04-partner-api/evaluations/EVAL-F04-003-20261208.md) APROVADA (W7) | `8bd42c1` | [#46](https://github.com/igorblopes/desafio-catraca/pull/46) / `b5cc61b` | [HO-F04-003](F04-partner-api/handoffs/HO-F04-003-implementation.md) |
> | F05 | `COMPLETED` | [EVAL-F05-004](F05-check-in/evaluations/EVAL-F05-004-20261208.md) APROVADA (correção do foco, após EVAL-F05-003 da W7) | `ad2c927` | [#47](https://github.com/igorblopes/desafio-catraca/pull/47) / `9eccdff`; [#49](https://github.com/igorblopes/desafio-catraca/pull/49) / `e0c74fc` | [HO-F05-004](F05-check-in/handoffs/HO-F05-004-implementation.md) |
> | F06 | `COMPLETED` | [EVAL-F06-001](F06-cancellation/evaluations/EVAL-F06-001-20261130.md) APROVADA | `f4735f8` | [#28](https://github.com/igorblopes/desafio-catraca/pull/28) / `4e13171` | [HO-F06-001](F06-cancellation/handoffs/HO-F06-001-implementation.md) |
> | F07 | `COMPLETED` | [EVAL-F07-001](F07-dashboard/evaluations/EVAL-F07-001-20261130.md) APROVADA | `cf98056` | [#31](https://github.com/igorblopes/desafio-catraca/pull/31) / `a8c3c0f` | [HO-F07-001](F07-dashboard/handoffs/HO-F07-001-implementation.md) |
> | IC-W4 / HML | checkpoints `FAILED` | [EVAL-HML-001](HML-homologation/evaluations/EVAL-HML-001-20261130.md) (IC-W4) e [EVAL-HML-003](HML-homologation/evaluations/EVAL-HML-003-20261201.md) (mais recente) REPROVADAS; o paralelismo foi depois comprovado pela W7 ([parallel-wave-07.md](../development/parallel-wave-07.md)), mas só nova EVAL-HML-NNN muda os checkpoints | `1690765` | — | — |
>
> Fonte: [project-state.json](../../project-state.json) (validado por `validate-state.mjs`) e cabeçalhos dos relatórios. Validação integrada: [XFV-001](../validation/cross-feature/evaluation-001.md).

> [!IMPORTANT]
> **2026-11-29:** specs, planos e contratos foram escritos sem o brief (marcadores [P01]–[P04]) e reconciliados com o [brief](../brief.md) na versão 0.2.0 ([CHG-002](../changes/CHG-002-brief-reconciliation.md)). Onde algo ainda divergir, vale o brief.

---

## 1. Mapa das features e waves

O diagrama mostra a ordem de execução. W4 é a única wave paralela; IC-W4 e HML são checkpoints de validação, não features.

```mermaid
flowchart LR
    W0["W0 FND Fundação"]:::fnd --> W1["W1 F01 Identidade"]:::seq --> W2["W2 F02 Eventos"]:::seq --> W3["W3 F03 Compras"]:::seq
    W3 --> F04["W4 F04 API parceiros"]:::par
    W3 --> F05["W4 F05 Check-in"]:::par
    F04 --> IC["IC-W4 checkpoint"]:::chk
    F05 --> IC
    IC --> W5["W5 F06 Cancelamento"]:::seq --> W6["W6 F07 Painel"]:::seq --> H["HML homologação"]:::chk
    classDef fnd fill:#F3F4F6,stroke:#6B7280,color:#1F2937
    classDef seq fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef par fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
    classDef chk fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
```

| Feature | Wave | Depende de | Spec | Plano | Contrato | Tarefas | Itens | Situação documental |
|---|---|---|---|---|---|---|---|---|
| ⬜ FND Fundação e harness | W0 | — | [spec](FND-foundation/spec.md) | [plano](FND-foundation/plan.md) | [contrato](FND-foundation/contract.md) | 12 | 14 | Rascunho 0.2.0 — reconciliado com o brief |
| 🟩 F01 Identidade | W1 | FND | [spec](F01-identity/spec.md) | [plano](F01-identity/plan.md) | [contrato](F01-identity/contract.md) | 9 | 11 | Rascunho 0.2.0 |
| 🟩 F02 Eventos e vitrine | W2 | F01 | [spec](F02-events/spec.md) | [plano](F02-events/plan.md) | [contrato](F02-events/contract.md) | 10 | 14 | Rascunho 0.2.0 |
| 🟩 F03 Compras e pagamentos | W3 | F01, F02 | [spec](F03-purchases/spec.md) | [plano](F03-purchases/plan.md) | [contrato](F03-purchases/contract.md) | 12 | 22 | Rascunho 0.2.0 |
| 🟦 F04 API de parceiros | W4 | F01, F02, F03 | [spec](F04-partner-api/spec.md) | [plano](F04-partner-api/plan.md) | [contrato](F04-partner-api/contract.md) | 9 | 22 | Rascunho 0.3.0 (W7, CHG-012) |
| 🟦 F05 Check-in | W4 | F01, F02, F03 | [spec](F05-check-in/spec.md) | [plano](F05-check-in/plan.md) | [contrato](F05-check-in/contract.md) | 9 | 13 | Rascunho 0.3.0 (W7, CHG-012) |
| 🟩 F06 Cancelamento e estornos | W5 | F01, F02, F03 (validação: F04, F05) | [spec](F06-cancellation/spec.md) | [plano](F06-cancellation/plan.md) | [contrato](F06-cancellation/contract.md) | 9 | 19 | Rascunho 0.2.0 |
| 🟩 F07 Painel | W6 | F01, F02, F03 (validação: F04–F06) | [spec](F07-dashboard/spec.md) | [plano](F07-dashboard/plan.md) | [contrato](F07-dashboard/contract.md) | 8 | 17 | Rascunho 0.2.0 |
| 🟧 HML Homologação e governança | após W6 (itens em IC-W4 e cada wave) | todas | — (transversal) | — | [contrato](HML-homologation/contract.md) | — | 14 | Rascunho 0.2.0 |

**Documentos de apoio**

| Documento | Para que serve |
|---|---|
| [shared-test-procedures.md](shared-test-procedures.md) | Procedimentos reutilizados pelos contratos: ambiente, sessão HTTP, fixtures SQL, medição temporal, **teste oficial de concorrência** (R07) e testes complementares |
| [../templates/](../templates/) | Modelos de spec, plano, contrato, relatório de avaliação, handoff de feature e arquivo de estado |
| [../product/contract-traceability.md](../product/contract-traceability.md) | Matrizes: regras, critérios → itens de contrato, dependências, compatibilidade Provides × Consumes, wave paralela, fluxo oficial |
| [../product/specification-review.md](../product/specification-review.md) | Validação dos pré-requisitos, divergências novas (DIV-P04), impacto dos ADRs, revisão crítica e simulação de agente novo |
| [../product/handoff-p05.md](../product/handoff-p05.md) | Handoff para o Passo 05 (inicialização do repositório) |
| [../product/specification-execution-report.md](../product/specification-execution-report.md) | Relatório final desta execução |

**Situação em 2026-11-29:** brief recebido e reconciliado; ADRs `Accepted`. Divergências antigas: [specification-review.md §3](../product/specification-review.md#3-divergências-e-pendências) (registro histórico).

---

## 2. Como um agente usa estes documentos

| Papel | Lê, nesta ordem | Produz |
|---|---|---|
| Implementador da feature X | este README → spec X → plano X → contrato X → handoffs das dependências | Código, testes, commit candidato, handoff da feature |
| Avaliador da feature X | este README (§4–§6) → contrato X → spec X (só para entender) → [shared-test-procedures.md](shared-test-procedures.md) | Um **novo** relatório de avaliação |
| Avaliador de checkpoint (IC-W4, HML) | [HML contract](HML-homologation/contract.md) + itens marcados com o checkpoint nos contratos | Novo relatório da feature responsável |

O implementador **não** escreve no contrato nem no relatório. O avaliador **não** corrige código.

---

## 3. Convenções

### 3.1 Identificadores

Preservados das etapas anteriores: `RXX`, `RF-XXX`, `RNF-XXX`, `RE-XXX`, `INV-XXX`, `ADR-XXX`, `ASR`, `C-01..C-14` (contratos internos), `T-01..T-15` (transações), `P1..P9` (protocolo de lock), `CONC-01..07`, `ASYNC-01..07`, `G1..G7`, `CAP-*`, `DEP-*`, `VAL-*`, `AC-*`, `XAC-*`, `AC-FND-*`, `AC-ENG-*`, `OPEN-*`, `DIV-*`, `DEC-*`.

Criados neste passo:

| Prefixo | Uso | Exemplo |
|---|---|---|
| `TASK-<F>-NNN` | Tarefa de implementação do plano | TASK-F03-004 |
| `CP-<F>-NN` | Checkpoint do plano | CP-F03-02 |
| `CT-<F>-NNN` | Item verificável do contrato | CT-F04-019 |
| `TS-<F>-NNN` | Cenário de teste do implementador (spec §25) | TS-F05-003 |
| `PROC-*` | Procedimento compartilhado de avaliação | PROC-CONC-OFFICIAL |
| `EVAL-<F>-NNN` | Avaliação (um relatório por avaliação) | EVAL-F02-001 |
| `DIV-P04-NN`, `DEC-P04-NN` | Divergências e decisões deste passo | DIV-P04-05 |

`<F>` é `FND`, `F01`…`F07` ou `HML`. IDs nunca são reutilizados: um item removido fica marcado como **Retirado** com o motivo.

### 3.2 Marcadores de origem

| Marcador | Significado |
|---|---|
| **[P01]..[P04]** | Texto da instrução do passo correspondente, citado como conteúdo do brief. Não confirmado no original |
| **Sup** | Decisão de especificação sem base no brief; pode ser trocada sem reabrir o PRD |
| **PENDENTE** | Só pode ser escrito com o brief |
| **Comp** | Verificação complementar (técnica), não exigida pelo brief. Continua precisando de PASS para a feature concluir (§4.2) |

### 3.3 Comandos: existentes × planejados

> [!NOTE]
> **Desatualizado desde os Passos 06–08 (DIV-P08-05).** Os comandos reais estão no [AGENTS.md §9](../../AGENTS.md#9-comandos-operacionais): `./scripts/up.sh`, `down.sh`, `gates.sh` (GATE-01..17, perfis full/fast, `--only=G…`, evidências em `artifacts/quality-gates/`), `seed.sh`, `logs.sh`, `db-sql.sh` e `npm run eval:concurrency` (criado na F04). *(Passo 19: a nota original dizia GATE-01..15 e que `eval:concurrency` e `--only` não existiam; ambos existem hoje.)* A tabela abaixo fica como registro do planejamento do Passo 04.

> [!IMPORTANT]
> **Nenhum comando do projeto existe ainda.** Tudo marcado `[PLANEJADO]` será criado na FND (W0) ou na feature indicada. Comandos marcados `[EXISTENTE]` são ferramentas do ambiente do avaliador (Linux/macOS com Docker, Git, Node.js LTS, `curl`, `xargs`, `sort`, `uniq`).

| Comando | Situação | Criado em | Ação |
|---|---|---|---|
| `git`, `docker compose`, `curl`, `node`, `seq`, `xargs`, `sort`, `uniq` | [EXISTENTE] | — | Ferramentas do ambiente |
| `npm run up` | [PLANEJADO] | TASK-FND-009 | Sobe o produto (modo padrão, tempos oficiais do gateway, seed) |
| `npm run down` / `npm run down:clean` | [PLANEJADO] | TASK-FND-009 | Encerra (`:clean` também remove volumes) |
| `npm run gates` | [PLANEJADO] | TASK-FND-010 | G1–G7 em projeto Compose efêmero; relatórios em `reports/` |
| `npm run gates -- --only=G2,G3` | [PLANEJADO] | TASK-FND-010 | Subconjunto de gates |
| `npm run seed` | [PLANEJADO] | TASK-FND-008 / TASK-F01-007 | Reexecuta a seed no ambiente em execução |
| `npm run logs` | [PLANEJADO] | TASK-FND-009 | `docker compose logs -f api` |
| `npm run db:sql -- "<SQL>"` | [PLANEJADO] | TASK-FND-009 | Executa SQL no banco do ambiente (só leitura e fixtures de avaliação) |
| `npm run eval:concurrency` | [PLANEJADO] | TASK-F04-007 | Fluxo oficial de concorrência em duas rodadas ([PROC-CONC-OFFICIAL](shared-test-procedures.md#6-proc-conc-official--teste-oficial-de-concorrência-r07)) |

Os nomes seguem a proposta OPEN-P-13 (`npm run up/down/gates/seed`); se o brief definir outros, só esta tabela e o handoff mudam.

### 3.4 Rotas

O contrato da API de parceiros é **fixo** ([F04 spec §20](F04-partner-api/spec.md#20-contratos-http)). As rotas internas (vitrine, organizador, participante) são **propostas deste passo** (base: [architecture.md §21](../architecture.md#21-arquitetura-do-frontend) e [security.md §3–4](../architecture/security.md)) e ficam fixadas aqui para que contratos e implementação usem os mesmos nomes. Mudá-las exige o processo da [§7](#7-gestão-de-alterações).

| Prefixo | Autenticação | Papel | Feature dona |
|---|---|---|---|
| `/api/auth/**` | nenhuma (login, cadastro) ou sessão (`me`, `logout`) | — | F01 |
| `/api/public/**` | nenhuma | — | F02 |
| `/api/me/**` | sessão + CSRF | participante | F03 |
| `/api/organizer/**` | sessão + CSRF | organizador | F02, F05, F06, F07 |
| `/api/partner/**` | `X-Api-Key` | parceiro | F04 |

Formato de erro interno (Sup, [security.md §5](../architecture/security.md)): `{"error": "<codigo>", "message": "<texto>"}`. Formato da API de parceiros: `{"error": "<codigo>"}` [P04].

---

## 4. Regras comuns de avaliação

### 4.1 Resultados por item

| Resultado | Quando | Conta como aprovação? |
|---|---|---|
| **PASS** | Procedimento executado; resultado observado corresponde integralmente ao esperado; evidência registrada | ✅ Sim |
| **FAIL** | Procedimento executado; comportamento diferente do esperado (inclui erro 5xx inesperado) | ❌ Não |
| **BLOCKED** | Não pôde ser executado: pré-requisito ausente, dependência futura ainda não integrada, ambiente quebrado ou pendência do brief | ❌ Não |
| **NOT_RUN** | Ainda não executado (inclusive itens de momento futuro numa avaliação anterior) | ❌ Não |

- Um item só é PASS se **todas** as verificações do seu "Resultado esperado" passaram. Um subcaso falho torna o item FAIL.
- Um item `BLOCKED` deve citar o pré-requisito que falta (ex.: "aguarda F06 — momento W5").
- Mocks, stubs e fixtures **não** são evidência de critério cross-feature: um XAC executado só com fixtures é `BLOCKED`, não PASS ([PRD RST-10](../PRD.md#11-restrições)).
- Teste aprovado pelo implementador não substitui a execução do item pelo avaliador. Relatórios de gates podem ser **evidência**, desde que o avaliador os tenha gerado na própria sessão, a partir do commit avaliado.

### 4.2 Veredito da avaliação

| Veredito | Regra |
|---|---|
| **APROVADA** | **Todos** os itens do contrato estão PASS, inclusive os `Comp` e os de momento futuro, todos executados nesta avaliação |
| **APROVADA PARCIALMENTE (pendente por dependência)** | Nenhum FAIL; todos os itens cujo momento já chegou estão PASS; restam itens BLOCKED/NOT_RUN **somente** por momento futuro. Permite integrar o PR, **não** permite marcar a feature `Concluída` |
| **REPROVADA** | Pelo menos um FAIL em qualquer item, ou um item do momento atual BLOCKED por defeito da implementação ou do ambiente |

O brief exige que "o relatório mais recente de cada feature aprove todos os itens do contrato" ([BRF-03](../product/brief-reconciliation.md)): não existe item que possa ficar em FAIL no relatório mais recente de uma feature concluída. Toda avaliação de checkpoint **reexecuta o contrato inteiro**, não só o item que aguardava. A aprovação parcial é um estado intermediário.

### 4.3 Disponibilidade × aprovação × conclusão

| Conceito | Significa | Quem declara |
|---|---|---|
| Capacidade **disponível** | Provedor integrado à `main` com relatório mais recente sem FAIL e gates verdes | Handoff do provedor + arquivo de estado |
| Contrato **aprovado** | Relatório mais recente com todos os itens PASS | Avaliador |
| Wave **concluída** | Todas as features da wave `Concluída` (DoD do [PRD §31](../PRD.md#31-definition-of-done)) e checkpoints da wave executados | Arquivo de estado, conferido na HML |

### 4.4 Sem bloqueio circular

Um item de momento futuro (ex.: CT-F05-012, momento IC-W4) **não** impede o PR de F05 de ser integrado: a avaliação individual sai como "aprovada parcialmente", o PR entra na `main`, e uma **nova** avaliação no checkpoint executa o contrato inteiro, inclusive o item. Por isso nenhuma wave espera outra para começar; ela só espera para ser **concluída**.

---

## 5. Protocolo do avaliador independente

1. Iniciar em **sessão nova** (ou subagente) com contexto separado do implementador. Pode ser a mesma ferramenta e o mesmo modelo, desde que o contexto seja outro.
2. Identificar o **commit exato** (`git rev-parse HEAD`) e a branch; criar um worktree próprio a partir dele.
3. Ler o contrato da feature (versão registrada no relatório) e este README.
4. Ler a documentação necessária (spec, [shared-test-procedures.md](shared-test-procedures.md)); **não** usar a narrativa do implementador como fonte de verdade.
5. Preparar o ambiente ([PROC-ENV](shared-test-procedures.md#2-proc-env--ambiente-de-avaliação)).
6. Executar os itens do contrato na ordem sugerida.
7. Registrar **evidências reais** (saída de comando, resposta HTTP, screenshot, relatório de gate) em `docs/features/<pasta>/evaluations/evidence/EVAL-<F>-NNN/`.
8. Classificar cada item (PASS, FAIL, BLOCKED, NOT_RUN).
9. Produzir um **novo** relatório com o [template](../templates/evaluation-report-template.md).
10. Informar falhas e impedimentos no relatório (e, se houver, na thread do projeto).
11. Encerrar **sem corrigir** a implementação.

Permitido: criar dados de teste, rodar testes, inserir fixtures por SQL em ambiente descartável, criar um worktree descartável para provas negativas (ex.: violação de ArchUnit). Proibido: alterar código de produção, alterar critérios ou contrato durante a avaliação, reaproveitar evidência de outra sessão como se fosse nova.

---

## 6. Relatórios de avaliação, handoff e estado

| Artefato | Local (proposta) | Regras |
|---|---|---|
| Relatório | `docs/features/<pasta>/evaluations/EVAL-<F>-NNN-<AAAAMMDD>.md` | Um arquivo **novo** por avaliação; nunca editado depois do commit; o maior `NNN` é a referência do estado atual; reprovação gera correção e nova avaliação com o novo commit |
| Evidências | `docs/features/<pasta>/evaluations/evidence/EVAL-<F>-NNN/` | Arquivos brutos (saídas, JSON, PNG, relatórios de gate); também imutáveis |
| Handoff da feature | `docs/features/<pasta>/handoff.md` | Escrito pelo implementador após o merge, com o [template](../templates/feature-handoff-template.md); atualizações seguintes **acrescentam** seções datadas |
| Arquivo de estado | `docs/project-state.md` (criado na FND) | Formato no [template](../templates/project-state-template.md); `Concluída` só com relatório mais recente APROVADA + PR integrado + gates verdes |

Verificação de imutabilidade (AC-ENG-015, [PLANEJADO] no gate G7): `git log --format=%H --follow -- <relatório>` deve listar exatamente um commit por arquivo.

> [!NOTE]
> **Atualização do Passo 08 (registrada em [governance-report.md](../development/governance-report.md), DIV-P08-02..04).** O arquivo de estado é o [`project-state.json`](../../project-state.json) na raiz (não `docs/project-state.md`); a imutabilidade e o estado são verificados pelo GATE-15 (`scripts/governance/`); os relatórios passam a ter front matter de metadados ([template](../templates/evaluation-report-template.md)) com os vereditos `APROVADA`, `APROVADA_PARCIALMENTE` e `REPROVADA`; handoffs de sessão ficam em `docs/features/<pasta>/handoffs/` e pedidos de avaliação em `evaluations/requests/`. Protocolos completos: [agent-governance.md](../development/agent-governance.md). As regras desta seção e das §4–§5 continuam valendo.

---

## 7. Gestão de alterações

Toda mudança relevante em spec, plano ou contrato segue o registro abaixo, num commit próprio, com a versão do documento incrementada (`0.1.0 → 0.2.0` para mudança de comportamento; `0.1.1` para correção de texto).

| Campo obrigatório | Conteúdo |
|---|---|
| Documento afetado e versão | Ex.: `F04/contract.md 0.1.0 → 0.2.0` |
| Justificativa | Inconsistência encontrada, brief lido, ADR alterado |
| Requisitos e critérios relacionados | IDs |
| Impacto em outras features | Provides/Consumes afetados |
| Impacto em contratos | Itens criados, alterados, **retirados** (nunca apagados) |
| Impacto em waves | Ordem, partida comum de W4 |
| Impacto em avaliações anteriores | Relatórios feitos com a versão anterior continuam válidos para aquela versão; itens alterados precisam de nova avaliação |
| Revisão | Mudança em decisão já estabelecida (ADR, PRD, contrato fixo) exige revisão humana registrada |

> [!CAUTION]
> O implementador **não** pode reduzir a exigência de um contrato para obter aprovação. Uma inconsistência legítima é corrigida de forma explícita, versionada e rastreável ao PRD e ao brief, e os relatórios anteriores permanecem intactos.

Durante a wave paralela (W4), contratos internos compartilhados (C-04..C-10) só mudam de forma **aditiva**, com registro no handoff ([PRD §24.2](../PRD.md#242-possíveis-conflitos-e-prevenção)).
