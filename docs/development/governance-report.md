# Catraca — Relatório do Passo 08: governança dos agentes e estado do projeto

> Evidências da execução do Passo 08. **Não** é relatório de avaliação independente de feature: nenhuma feature foi implementada, avaliada ou aprovada nesta etapa. Procedimentos: [agent-governance.md](agent-governance.md); estado: [project-state-guide.md](project-state-guide.md); prontidão da F01: [foundation-readiness.md](foundation-readiness.md).

| Campo | Valor |
|---|---|
| Data | 2026-11-29 |
| Branch | `chore/agent-governance` (de `main` @ `75684cda6072ffb1a2cea2dac32df387240b1d0b`) |
| Ferramenta | Claude Code (sessão de projeto, máquina do mantenedor, Windows 11 + Git Bash) |
| Entrada | Prompt do Passo 08 do mantenedor; brief original **ausente** (BLK-001) |
| Classificação | **PARCIALMENTE CONCLUÍDO** (§14) |

---

## 1. Resumo executivo

- **Estado inicial:** `main` limpa em `75684cd`, com os PRs #1 (Passo 06) e #2 (Passo 07) já integrados (merged em 2026-11-29, CI `quality gates (full)` verde). Não havia `AGENTS.md`, arquivo de estado, validador nem verificação de imutabilidade; o template de estado do Passo 04 propunha `docs/project-state.md`.
- **Estratégia:** mecanismos simples e versionados, só com Node.js LTS e Git: `AGENTS.md` canônico (+ `CLAUDE.md` que o importa), `project-state.json` validado por script, utilitário de transição que lê as evidências dos relatórios, verificação de imutabilidade sobre todo o histórico, verificação de paralelismo sobre os commits reais dos PRs, tudo plugado nos gates como **GATE-15**.
- **Resultado:** governança implementada, testada (52 testes) e documentada. O estado registra a verdade: FND `BLOCKED` (parcial, impedida por BLK-001 e BLK-002), F01–F07 `PLANNED`, nenhuma avaliação. A **F01 não está pronta** para iniciar.

## 2. Inspeção inicial (Etapa 7.1)

| Item | Achado |
|---|---|
| Branch / commit | `main` @ `75684cd` (merge do PR #2), árvore limpa |
| Histórico recente | `75684cd` merge PR #2 · `9540506` merge PR #1 · `09272d3` · `284cc25` · `6c9b2b6` |
| Documentação | requirements (parcial), architecture + 9 complementares, 12 ADRs `Proposed`, PRD, `docs/features/` com spec/plano/contrato de FND e F01–F07 + contrato HML, 6 templates, relatórios dos Passos 05–07 |
| Scripts | `up`, `down`, `status`, `logs`, `seed`, `reset`, `db-sql`, `gates` existem e têm `--help` (verificado) |
| Gates | GATE-01..14 (`scripts/gates.sh`), perfis full/fast |
| CI | `.github/workflows/ci.yml` com checkout **raso** (padrão) — insuficiente para verificar imutabilidade no histórico |
| Instruções de agentes | nenhuma (`AGENTS.md`, `CLAUDE.md` ausentes) |
| Pendências herdadas | brief ausente; ADRs `Proposed`; proteção da `main` não configurada; FND só parcialmente implementada (TASK-FND-003..007 não iniciadas) |
| Impedimento local | Docker daemon parado na máquina: `./scripts/gates.sh` local retorna `BLOCKED` (código 3); a CI executa os gates |

## 3. Instruções dos agentes (13.2)

| Item | Resultado |
|---|---|
| `AGENTS.md` | Criado na raiz, 24 seções (visão, objetivos, princípios, hierarquia, stack, arquitetura, estrutura, mapa, comandos, invariantes críticos, restrições, convenções, versionamento, fluxos de implementação/avaliação/correção/integração, paralelo, estado, handoffs, impedimentos, segurança, proibições, início/encerramento) |
| Ferramenta | Claude Code é a ferramenta usada neste projeto. `CLAUDE.md` contém `@AGENTS.md` (importação suportada pelo Claude Code), sem duplicar regras. Codex lê `AGENTS.md` nativamente. Gemini CLI e Cursor **não** foram configurados porque não estão em uso (Etapa 7.7) |
| Papéis | implementador, avaliador, integrador, mantenedor humano ([governança §3–§4](agent-governance.md#3-papéis-dos-agentes)) |
| Protocolos | inicialização, contexto em 4 níveis, implementação, avaliação, pacote de avaliação, correção, integração, cross-feature, paralelo, comprovação do paralelismo, handoffs, retomada, relatórios, imutabilidade, alterações, impedimentos, evidências, gates |
| Instruções por papel | [docs/agents/](../agents/): implementer, evaluator, integrator, correction, session-resume |
| Comandos documentados | só os existentes (verificados): `up`, `down`, `status`, `logs`, `seed` (sem contas até a F01), `reset`, `db-sql`, `gates` (full/fast), `validate-state`, `state`, `check-report-immutability`, `check-parallelism`, atalhos npm |

## 4. Estado do projeto (13.3)

| Feature | Wave | Status | Última avaliação | Impedimento |
|---|---|---|---|---|
| FND | W0 | `BLOCKED` (de `IN_PROGRESS`) | — | BLK-001, BLK-002 (críticos) |
| F01 | W1 | `PLANNED` | — | afetada por BLK-001, BLK-002 |
| F02 | W2 | `PLANNED` | — | idem |
| F03 | W3 | `PLANNED` | — | idem |
| F04 | W4 | `PLANNED` | — | idem |
| F05 | W4 | `PLANNED` | — | idem |
| F06 | W5 | `PLANNED` | — | idem |
| F07 | W6 | `PLANNED` | — | idem |

Checkpoints `wave-3-done`, `IC-W4`, `HML`: `PLANNED`. Impedimento do projeto não crítico: BLK-003 (proteção da `main`). Nenhum hash, PR ou relatório inventado: os únicos hashes no arquivo são os merges reais dos PRs #1 e #2, citados como notas da FND.

**Por que FND está `BLOCKED` e não `PLANNED`:** parte da FND já foi entregue e integrada pelos Passos 05–07 (esqueleto, seed sem dados, Compose e comandos, gates), então "planejada" esconderia trabalho real; mas a conclusão depende de BLK-002 (critério de entrada da W0) e de BLK-001. O estado de origem registrado é `IN_PROGRESS`.

## 5. Mecanismos de avaliação (13.4)

| Item | Implementação |
|---|---|
| Protocolo | [governança §8](agent-governance.md#8-protocolo-de-avaliação) e [evaluator.md](../agents/evaluator.md), 17 passos |
| Separação de contexto | sessão nova ou subagente com contexto vazio; worktree próprio; confirmação no front matter (`independentContext: yes`, ferramenta, modelo, sessão); validador recusa aprovação sem esses metadados |
| Template | [evaluation-report-template.md](../templates/evaluation-report-template.md) revisado: front matter legível por máquina, ambiente (banco, modo de pagamento, gates), resultado por item, falhas, impedimentos, referências, veredito, observações |
| Imutabilidade | regras ([governança §19](agent-governance.md#19-imutabilidade)) + `check-report-immutability.mjs` no GATE-15 (histórico completo; CI com `fetch-depth: 0`) |
| Correção / reavaliação | [governança §9](agent-governance.md#9-protocolo-de-correção), [correction.md](../agents/correction.md): relatório reprovado permanece; reavaliação de todos os itens obrigatórios; limite de duas reavaliações com a mesma falha → impedimento |
| Cross-feature | [governança §10.1](agent-governance.md#101-critérios-cross-feature): `APROVADA_PARCIALMENTE` + `pendingValidations` + integração intermediária + `AWAITING_CROSS_FEATURE`; pendências encerradas só por relatório novo com o item em PASS |
| Commit avaliado × relatório × integrado | distinguidos ([governança §10](agent-governance.md#10-protocolo-de-integração)); integrador confere que, depois do candidato, só entram relatório, pedido, handoff e estado |

## 6. Mecanismos de contexto (13.5)

| Item | Implementação |
|---|---|
| Carregamento | 4 níveis progressivos (global, atividade, integração, execução) — [governança §6](agent-governance.md#6-estratégia-de-contexto) |
| Templates | [handoff-template](../templates/handoff-template.md) único para implementação, avaliação, interrupção e impedimento; [feature-handoff-template](../templates/feature-handoff-template.md) (existente) para integração; [evaluation-request-template](../templates/evaluation-request-template.md); [change-record-template](../templates/change-record-template.md) |
| Retomada | [session-resume.md](../agents/session-resume.md): confere o declarado contra Git e artefatos; não sobrescreve alterações não compreendidas |
| Validação com contexto independente | ver §8 |

## 7. Validações executadas (13.6)

| Validação | Procedimento | Resultado | Evidência |
|---|---|---|---|
| Testes dos mecanismos | `node --test tests/governance/*.test.mjs` (Node 26.13 local) | **PASS** — 52/52, código 0 | saída local; GATE-15 na CI |
| Estado real | `node scripts/governance/validate-state.mjs --summary` | **PASS** — 8 features válidas, código 0 | §4 |
| Imutabilidade no histórico real | `node scripts/governance/check-report-immutability.mjs` | **PASS** — 0 relatórios protegidos (nenhum existe), código 0 | — |
| Integração do GATE-15 no `gates.sh` | `gates.sh --profile fast` com um `docker` falso no PATH (só para exercitar o fluxo do script) | GATE-15 **PASS** dentro do harness (os demais gates falharam por causa do `docker` falso: não é evidência deles) | execução local descartada |
| Gates reais locais | `./scripts/gates.sh --profile fast` | **BLOCKED** — código 3, `docker-daemon(inacessível)` | `artifacts/quality-gates/20261129t101004z-c9768b/` (fora do Git) |
| Gates na CI (GATE-01..15, full) | push de `chore/agent-governance` | ver §7.1 | GitHub Actions |
| Higiene do diff | `git diff --check` | **PASS** | — |
| Modo e finais de linha | scripts `.mjs` com shebang em 100755 no índice; LF | **PASS** (`git ls-files -s`) | GATE-01 na CI |
| Nenhum relatório fictício | `find docs/features -path '*evaluations*'` | **PASS** — nenhuma pasta `evaluations/` criada | — |
| Nenhum estado aprovado indevidamente | estado: nenhuma feature além de `PLANNED`/`BLOCKED`; nenhum `latestReport` | **PASS** | §4 |
| Nenhuma funcionalidade de negócio | diff da branch: só `AGENTS.md`, `CLAUDE.md`, `project-state.json`, `scripts/governance/`, `tests/governance/`, `gates.sh`, `ci.yml`, `package.json`, docs | **PASS** | `git diff --stat main...chore/agent-governance` |

### 7.1 CI desta branch

| Commit | Execução | Resultado |
|---|---|---|
| `5bb48be` (todo o código e a documentação de processo deste passo) | [run 46250949721](https://github.com/igorblopes/desafio-catraca/actions/runs/46250949721/job/141308828708), check `quality gates (full)`, 10:10–10:13 UTC | **success** — `./scripts/gates.sh` (perfil full) terminou com código 0, o que exige GATE-01..15 todos `PASS` (um gate `BLOCKED` daria código 3 e falharia o job); artefato `quality-gates-46250949721-1` publicado |

O log detalhado e o artefato só podem ser baixados com login no GitHub; o resultado acima foi lido pela API pública de check-runs. Os commits seguintes (este relatório, README e notas) são só documentação; a CI do push deles roda na mesma branch.

### 7.2 Cenários dos testes de governança (Etapa 7.40)

| Cenário | Esperado | Resultado |
|---|---|---|
| Estado válido / feature planejada sem relatório | aprovação | PASS |
| JSON inválido | reprovação | PASS |
| Feature duplicada | reprovação | PASS |
| Estado desconhecido | reprovação | PASS |
| Dependência inexistente / autodependência / circular | reprovação | PASS |
| Caminho de relatório inexistente | reprovação | PASS |
| Feature aprovada sem relatório | reprovação | PASS |
| Feature concluída com item FAIL | reprovação | PASS |
| Item obrigatório omitido; aprovação sem ferramenta/modelo; sem contexto independente | reprovação | PASS |
| Veredito ou commit do estado diferente do relatório | reprovação | PASS |
| Substituição do relatório mais recente por um anterior; número duplicado; relatório sem referência | reprovação | PASS |
| Feature bloqueada sem motivo | reprovação | PASS |
| Início sem dependência integrada / com impedimento crítico | reprovação | PASS |
| Concluída sem PR | reprovação | PASS |
| Modo `--final` com features não concluídas | reprovação | PASS |
| Validador não altera o arquivo | arquivo intacto | PASS |
| Novo relatório válido | aprovação na imutabilidade | PASS |
| Alteração / exclusão / renomeação / recriação de relatório commitado | reprovação | PASS |
| Alteração desfeita depois (histórico, não só diff final) | reprovação | PASS |
| Alteração escondida em commit de merge | reprovação | PASS |
| Alteração local não commitada | reprovação | PASS |
| Clone raso / fora de repositório | impedimento (código 3) | PASS |
| Transições: ciclo completo, recusas sem efeito colateral, relatório reaproveitado, commit avaliado ≠ candidato, reabertura sem motivo, bloqueio/desbloqueio, pendências | conforme matriz | PASS |
| Paralelismo: commits intercalados / sequenciais / branch vazia / uso incorreto | 0 / 1 / 3 / 2 | PASS |

Fixtures em diretórios temporários; Git só em repositórios temporários; o estado real é apenas lido.

## 8. Verificação com contexto independente (Etapa 7.41)

Executada com um **subagente de contexto vazio** do Claude Code (tipo de leitura, sem permissão de escrita), que recebeu só: local do repositório, papel ("inspetor documental, somente leitura"), a atividade e a instrução de começar pelo `AGENTS.md`. Não é avaliação de feature; mede só a suficiência do contexto documental.

| Pergunta | Respondida corretamente? | Fonte usada pelo subagente |
|---|---|---|
| Objetivo do projeto | ✅ | AGENTS §1–§2 |
| Fase atual | ✅ fundação; FND `BLOCKED`; nada de negócio | `project-state.json`, AGENTS §1 |
| Features e waves | ✅ FND, F01–F07; W0–W6; W4 paralela; checkpoints | features/README §1, `validate-state --summary` |
| Próxima atividade | ✅ nenhuma feature pode começar; ação do mantenedor (brief, ADRs), depois FND | blockers, PRD §30, AGENTS §23–§24 |
| Comandos | ✅ todos os de AGENTS §9, conferidos com o `package.json` | AGENTS §9 |
| Regras de implementação | ✅ fluxo, invariantes, proibições | AGENTS §3, §10, §14, §23 |
| Protocolo de avaliação | ✅ sessão nova/subagente, pacote, worktree, vereditos, relatório novo | AGENTS §15, evaluator.md |
| Specs e contratos | ✅ caminhos corretos, incluindo contratos internos e o contrato fixo da API | AGENTS §6, §8, §10 |
| Restrições arquiteturais | ✅ | AGENTS §6, §11 |
| Critérios de conclusão | ✅ DoD e diferença entre aprovação parcial e conclusão | PRD §31, features/README §4 |

Esforço: ~9 chamadas de ferramenta; 2 arquivos lidos inteiros (AGENTS.md, features/README.md); ~80% das respostas vieram só do AGENTS.md.

**Achados do subagente e tratamento:**

| Achado | Tratamento |
|---|---|
| Governança ainda não commitada no momento da inspeção | Esperado (inspeção feita antes dos commits); tudo commitado e publicado (§11) |
| features/README §3.3 contradiz AGENTS §9 (comandos "planejados", G1–G7, `eval:concurrency`) | Nota explícita no §3.3 apontando o AGENTS §9 (DIV-P08-05); tabela antiga preservada como registro |
| Links para `foundation-readiness.md` e `governance-report.md` quebrados | Arquivos criados neste passo (a inspeção rodou antes deles) |
| PRD §30 (DoR) marca spec/plano/contrato como ❌ | Registrado como DIV-P08-06; DoR atualizada da F01 em foundation-readiness.md; PRD não alterado |
| Falta tabela de equivalência PRD × estados do arquivo | Já existia no project-state-guide §3; AGENTS §19 agora aponta para ela |
| Não ficava claro o que da FND está pronto nem se trabalho parcial é autorizado | AGENTS §1 passou a dizer o que existe, o que falta e que nada é autorizado sem atribuição do mantenedor enquanto BLK-001/002 estiverem abertos |

**Limite:** é uma verificação com um único subagente do mesmo modelo; mostra que o contexto é suficiente para orientação, não prova a qualidade de uma execução real. A primeira prova real será a avaliação independente da FND.

## 9. Prontidão da fundação (13.7)

Resumo de [foundation-readiness.md](foundation-readiness.md):

| Área | Situação | Evidência | Pendência |
|---|---|---|---|
| Requisitos | ⚠️ parcial | requirements.md v0.1.0-parcial | brief (BLK-001) |
| Arquitetura | ⚠️ não aprovada | architecture.md, 12 ADRs | BLK-002 |
| PRD | ✅ rascunho | PRD.md, grafo, waves | revisão humana |
| Specs | ✅ 0.1.0 | docs/features/*/spec.md | reconciliar com brief |
| Planos | ✅ 0.1.0 | docs/features/*/plan.md | — |
| Contratos | ✅ 0.1.0 | docs/features/*/contract.md | itens dependentes do brief |
| Repositório | ✅ | GitHub público, PRs #1 e #2 merged | proteção da `main` (BLK-003) |
| Infraestrutura | ✅ | Compose, scripts, CI verde na `main` | — |
| Quality gates | ✅ | GATE-01..15 | GATE-15 validado na CI desta branch |
| Governança | ✅ | este passo | primeira avaliação real ainda não ocorreu |

**F01 apta a iniciar? Não.** Dependência FND não integrada/avaliada, BLK-002 e BLK-001 abertos (críticos). O validador impede `F01 → READY` nessas condições.

## 10. Artefatos (13.8)

| Tipo | Arquivos |
|---|---|
| Criados | `AGENTS.md`, `CLAUDE.md`, `project-state.json`, `scripts/governance/{lib/governance.mjs, validate-state.mjs, state.mjs, check-report-immutability.mjs, check-parallelism.mjs}`, `tests/governance/{helpers.mjs, validate-state.test.mjs, state-cli.test.mjs, report-immutability.test.mjs, parallelism.test.mjs}`, `docs/agents/{implementer,evaluator,integrator,correction,session-resume}.md`, `docs/templates/{handoff,evaluation-request,change-record}-template.md`, `docs/development/{agent-governance,project-state-guide,foundation-readiness,governance-report}.md` |
| Alterados | `scripts/gates.sh` (GATE-15; GATE-01..14 inalterados), `.github/workflows/ci.yml` (`fetch-depth: 0`), `package.json` (atalhos `state`, `state:validate`, `state:validate:final`, `governance:immutability`, `governance:parallelism`, `test:governance`), `docs/templates/evaluation-report-template.md`, `docs/templates/project-state-template.md` (aviso de substituição), `docs/features/README.md` (nota no §6), `docs/development/git-workflow.md` (2 linhas), `docs/development/quality-gates.md` (GATE-15), `README.md` |
| Não alterados | requisitos, arquitetura, ADRs, PRD, specs, planos e contratos |

## 11. Versionamento (13.9)

| Item | Valor |
|---|---|
| Branch | `chore/agent-governance` (publicada em `origin`) |
| Origem | `main` @ `75684cda6072ffb1a2cea2dac32df387240b1d0b` |
| Pull Request | **não aberto** (sem GitHub CLI nem sessão autenticada na máquina). Abrir em: https://github.com/igorblopes/desafio-catraca/compare/main...chore/agent-governance?expand=1 |
| Integração | pendente; merge commit (sem squash) pelo mantenedor |

| Commit | Mensagem |
|---|---|
| `c569caa` | docs: introduce canonical agent instructions |
| `27ccb59` | chore: initialize project state tracking |
| `a84a372` | chore: implement project state validation and transitions |
| `8164f1d` | chore: check evaluation report immutability and wave parallelism |
| `f44364e` | test: validate governance mechanisms |
| `e583f5d` | ci: run governance checks as GATE-15 with full git history |
| `79df2db` | docs: define agent roles and execution protocols |
| `5bb48be` | docs: introduce evaluation request, handoff and change templates |
| (último commit da branch) | docs: prepare foundation readiness and governance report |

## 12. Decisões, divergências e limitações (13.10)

### 12.1 Decisões complementares

| ID | Decisão | Justificativa |
|---|---|---|
| DEC-P08-01 | Estado em `project-state.json` na raiz, schema v1 | Processável sem dependência, validável nos gates; a proposta `.md` não permitia validação objetiva |
| DEC-P08-02 | Validador e utilitários em Node.js puro (sem JSON Schema nem pacotes) | Requisito do ambiente oficial (Node LTS); arquivo pequeno; regras cruzadas (relatório × contrato × Git) que um schema não expressa |
| DEC-P08-03 | Estado das waves derivado, não gravado | Evita duplicação que diverge |
| DEC-P08-04 | Concorrência: cada branch altera só a própria entrada; integrador consolida na `main` | Mais simples com PR + merge commit; conflitos raros e locais ([guia §6](project-state-guide.md#6-atualização-concorrente)) |
| DEC-P08-05 | GATE-15 nos perfis full e fast; validação `--final` só na homologação | Governança barata e sempre verificada; entrega final não bloqueia o desenvolvimento incremental |
| DEC-P08-06 | Relatório com front matter (`verdict`, `evaluatedCommit`, `agentTool`, `agentModel`, `independentContext`…) | Permite que o validador leia metadados e itens em vez de confiar no nome do arquivo |
| DEC-P08-07 | Um template de handoff para os tipos de sessão; o de integração continua o `feature-handoff-template` | Consolidação pedida na Etapa 7.34, sem quebrar o handoff do PRD §28 |
| DEC-P08-08 | Avaliador trabalha num worktree na ponta da branch e prova que o código é o do candidato (`git diff --name-only <candidato> HEAD`) | O commit do pedido de avaliação vem depois do candidato; evita avaliar um commit e registrar estado de outro |
| DEC-P08-09 | FND registrada como `BLOCKED` (origem `IN_PROGRESS`) | Reflete trabalho real já integrado e impedimentos reais; não declara implementação concluída |
| DEC-P08-10 | Só `CLAUDE.md` como arquivo de ferramenta | Claude Code é a ferramenta em uso; Gemini/Cursor não configurados por não serem usados |

### 12.2 Divergências registradas

| ID | Divergência | Artefatos | Impacto | Resolução proposta |
|---|---|---|---|---|
| DIV-P08-01 | PRD §31.1 tem 9 estados; o arquivo usa 10 (acrescenta `AWAITING_EVALUATION`) e nomes em inglês | PRD §31.1, project-state-guide §3 | Nenhum no fluxo; mapeamento 1:1 documentado | Atualizar o PRD §31.1 na próxima revisão humana do PRD |
| DIV-P08-02 | Template do P04 propunha `docs/project-state.md` (tabela Markdown) | project-state-template.md, features/README §6, git-workflow §8, conventions §3 | Agentes poderiam criar dois arquivos de estado | Template marcado como substituído; notas no features/README e git-workflow; `conventions.md` não alterado (citação histórica) |
| DIV-P08-03 | features/README §6 previa a verificação de imutabilidade "no gate G7" | features/README, testing-strategy | Nenhum | Implementada no GATE-15 (nota no §6) |
| DIV-P08-04 | Relatórios de avaliação ganharam front matter obrigatório; o template do P04 usava caixas de seleção para o veredito | evaluation-report-template | Nenhum relatório existe ainda | Template revisado; seções anteriores preservadas |
| DIV-P08-05 | features/README §3.3 ainda diz que nenhum comando existe (`[PLANEJADO]`) | features/README §3.3 | Confundiu o subagente de verificação (§8) | Nota explícita no §3.3 apontando o AGENTS §9; tabela original preservada |
| DIV-P08-06 | PRD §30 (DoR, de 2026-11-28) marca spec, plano e contrato como ❌, mas eles existem desde o Passo 04 | PRD §30 | DoR lida literalmente parece mais atrasada | PRD não alterado; DoR atual da F01 em foundation-readiness.md; atualizar o PRD na revisão humana |

### 12.3 Suposições, riscos e limitações

- **Suposição:** Claude Code é a ferramenta dos agentes (uso real deste projeto); o mecanismo `@AGENTS.md` do `CLAUDE.md` é o documentado pela ferramenta.
- **Limitações:** independência de contexto não é verificável por script; imutabilidade é detectiva (reescrita de histórico remove a prova; depende de BLK-003); o validador não consulta o GitHub (PR merged e CI são conferidos pelo integrador); `IN_EVALUATION` normalmente só existe localmente.
- **Riscos:** agentes editarem o JSON à mão (mitigado pelo GATE-15 e pela regra do AGENTS.md); conflitos de merge no estado na W4 (mitigado por entradas separadas e `git merge main` antes do segundo PR).
- **Impedimentos:** BLK-001, BLK-002 (críticos), BLK-003; Docker parado na máquina local durante este passo (gates reais só na CI).
- **Pendências:** proteção da `main` com os checks obrigatórios; revisão humana dos ADRs; brief; PR desta branch.

## 13. Matriz de validação da governança (§10 do prompt)

| ID | Validação | Procedimento | Esperado | Real | Evidência |
|---|---|---|---|---|---|
| GOV-001 | AGENTS.md na raiz | `ls AGENTS.md` | existe | PASS | `AGENTS.md` |
| GOV-002 | Comandos operacionais | conferir AGENTS §9 × `scripts/` e `package.json` | só comandos existentes | PASS | AGENTS §9; subagente conferiu |
| GOV-003 | Mapa dos artefatos | AGENTS §8; existência dos alvos | links válidos | PASS | subagente: ~55 caminhos conferidos |
| GOV-004 | Hierarquia das fontes | AGENTS §4 | 7 níveis, brief no topo | PASS | AGENTS §4 |
| GOV-005 | Papéis | governança §3 | 4 papéis | PASS | agent-governance.md §3 |
| GOV-006 | Separação implementação × avaliação | governança §3–§4, §8; validador exige `independentContext: yes` | proibição explícita + verificação de metadados | PASS | testes "sem contexto independente" |
| GOV-007 | Protocolo de avaliação | governança §8, evaluator.md | 17 passos | PASS | — |
| GOV-008 | Template de relatório | front matter com data, commit, ferramenta, modelo, veredito por item, evidências | campos presentes e lidos pelo validador | PASS | evaluation-report-template.md; testes |
| GOV-009 | Imutabilidade | regras + `check-report-immutability.mjs` | detecta M/D/R/recriação/merge/local | PASS | 13 testes |
| GOV-010 | Correção | governança §9, correction.md | ciclo e limite | PASS | — |
| GOV-011 | Reavaliação | relatório novo, todos os itens, `state.mjs` recusa relatório reaproveitado | definido e verificado | PASS | teste do ciclo completo |
| GOV-012 | Integração | governança §10, integrator.md | verificações antes/depois; 3 commits distintos | PASS | — |
| GOV-013 | Desenvolvimento paralelo | governança §11 | 18 passos + coordenação | PASS | — |
| GOV-014 | Comprovação do paralelismo | `check-parallelism.mjs` | regra par a par sobre commits reais | PASS | 4 testes (repositórios temporários); modo GitHub não exercitado (não há PRs da W4) |
| GOV-015 | Arquivo de estado | `project-state.json` | existe, schema v1 | PASS | — |
| GOV-016 | Todas as features | validador regra 1–2 | FND + F01–F07 | PASS | `validate-state` = 0 |
| GOV-017 | Estados e transições | guia §3–§4; `TRANSITIONS` | 10 estados, matriz | PASS | testes de transição |
| GOV-018 | Relatórios referenciados consistentes | validador regras 6–10 | reprova incoerências | PASS | 9 testes |
| GOV-019 | Atualização concorrente | guia §6 | estratégia e regras | PASS | — |
| GOV-020 | Validador de estado | `validate-state.mjs` | 0/1/2 | PASS | — |
| GOV-021 | Testes dos mecanismos | `node --test tests/governance/*.test.mjs` | todos passam | PASS | 52/52 local; CI §7.1 |
| GOV-022 | Templates de handoff | handoff-template + feature-handoff-template | tipos cobertos | PASS | — |
| GOV-023 | Retomada de sessões | session-resume.md | 14 passos | PASS | — |
| GOV-024 | Controle de alterações | governança §20 + change-record-template | campos e aprovação | PASS | — |
| GOV-025 | Impedimentos | schema de `blockers` + `state.mjs block/unblock` | campos validados | PASS | teste de bloqueio |
| GOV-026 | Integração com os gates | GATE-15 em `gates.sh` (full, fast) | executa e classifica | PASS local no harness (com docker falso); CI: ver §7.1 | §7 |
| GOV-027 | README | seção de governança, estados, placeholders | presente sem links/resultados inventados | PASS | README |
| GOV-028 | Prontidão da F01 | foundation-readiness.md | revisão feita | PASS (resultado: F01 **não** apta) | foundation-readiness.md |
| GOV-029 | Sem relatórios fictícios | nenhuma pasta `evaluations/` | nenhum | PASS | — |
| GOV-030 | Artefatos anteriores preservados | diff: requisitos, arquitetura, ADRs, PRD, specs, planos, contratos intactos; GATE-01..14 intactos | sem alteração indevida | PASS | `git diff --stat main...` |

## 14. Resultado final (13.11)

| Grupo | Critério | Resultado |
|---|---|---|
| AGENTS.md | na raiz; subida, encerramento, gates; regras; mapa; hierarquia; restrições; fluxo; separação; referências; não contradiz requisitos; CLAUDE.md aponta para ele | ✅ todos |
| Governança | papéis, responsabilidades, protocolos de início, implementação, avaliação, correção, integração, paralelo, retomada; alterações; impedimentos | ✅ todos |
| Avaliação independente | separação exigida; vereditos; metadados no template; evidências; relatório novo; imutabilidade; ciclo de correção; commit avaliado × relatório; nenhuma avaliação fictícia | ✅ todos |
| Project State | arquivo; todas as features; ids únicos; estados; transições; caminho do relatório; nulos corretos; atualização documentada; concorrência planejada; nada aprovado/concluído sem evidência | ✅ todos |
| Contexto e handoffs | estratégia; fontes canônicas; templates; handoffs suficientes; sessão futura acha a próxima atividade; independe do histórico | ✅ todos (verificado pelo subagente) |
| Validação | testes dos mecanismos; gates preservados; resultados reais; impedimentos; prontidão da F01; nada fictício | ✅ — gates completos só na CI (Docker local parado) |
| Entrega | README; artefatos; relatório; prontidão; commits; situação da integração; handoff do Passo 09; nenhuma feature de negócio | ✅ commits e branch publicados; ⏳ **PR não aberto** (sem `gh` na máquina; abrir pelo link do §11) |

**Classificação: PARCIALMENTE CONCLUÍDO.** Os mecanismos de governança estão implementados, testados e documentados, mas: (1) o PR desta branch ainda precisa ser aberto e integrado pelo mantenedor; (2) os gates completos só rodaram na CI (Docker parado localmente); (3) BLK-001 e BLK-002 seguem abertos e impedem a FND e a F01; (4) a proteção da `main` (BLK-003) não está configurada, o que limita a imutabilidade a uma garantia detectiva.

A conclusão desta etapa **não** significa funcionalidades implementadas, avaliações de features realizadas, wave paralela executada nem produto homologado.

## 15. Handoff para o Passo 09 — F01: identidade, autenticação e autorização

> Autossuficiente com [AGENTS.md](../../AGENTS.md), [foundation-readiness.md](foundation-readiness.md) e [docs/agents/implementer.md](../agents/implementer.md).

| Item | Valor |
|---|---|
| Repositório | https://github.com/igorblopes/desafio-catraca |
| Branch principal / referência | `main` @ `75684cd` + esta branch `chore/agent-governance` (integrar antes) |
| Situação da fundação | FND `BLOCKED` (parcial); ver [foundation-readiness.md](foundation-readiness.md) |
| Arquitetura | monólito modular, ADR-001..012 **Proposed** (BLK-002) |
| Stack | Java 21 + Spring Boot 4.1.3, PostgreSQL 17.12, React 19.3 + TS 7 + Vite 8.4, Docker Compose |
| Comandos | `./scripts/up.sh`, `./scripts/down.sh`, `./scripts/seed.sh` (AGENTS §9) |
| Gates | `./scripts/gates.sh` (GATE-01..15) |
| Estratégia de testes | [testing-guide.md](testing-guide.md), [test-strategy-matrix.md](test-strategy-matrix.md) |
| Estado | [project-state.json](../../project-state.json): F01 `PLANNED` |
| Spec / plano / contrato | [spec](../features/F01-identity/spec.md), [plano](../features/F01-identity/plan.md), [contrato](../features/F01-identity/contract.md) (0.1.0) |
| Dependências | FND (CAP-FND-001, CAP-FND-006: esquema `users`/`partner_credentials`, `SecurityConfig`, interfaces `CurrentActor`/`PartnerAuthenticator`) — **ainda não existem** |
| ADRs relevantes | ADR-003 (dados), ADR-008 (segurança), ADR-009 (integração entre módulos), ADR-012 (infra) |
| Segurança | sessão + CSRF para `/api/organizer/**` e `/api/me/**`; `X-Api-Key` para `/api/partner/**`; isolamento entre organizadores e entre participantes (INV-011, INV-014) — [security.md](../architecture/security.md) |
| Seed | definitiva da F01: **dois organizadores e um participante** + chave de parceiro, por `SeedContributor` de `identity`, **idempotente** (rodar `seed.sh` 2× sem efeito) |
| DoR / DoD | [PRD §30](../PRD.md#30-definition-of-ready) (DoR **não** atendida), [PRD §31](../PRD.md#31-definition-of-done) |
| Avaliação independente | [governança §8](agent-governance.md#8-protocolo-de-avaliação), [evaluator.md](../agents/evaluator.md), [template](../templates/evaluation-report-template.md) |
| Handoff | [handoff-template](../templates/handoff-template.md), [feature-handoff-template](../templates/feature-handoff-template.md) |
| Impedimentos | BLK-001 (brief), BLK-002 (ADRs), FND não concluída; BLK-003 (proteção da `main`) |
| Riscos | RISK-006 (PRD W1); implementar F01 sobre uma FND incompleta criaria `SecurityConfig` e esquema fora do lugar |

A F01 entrega: cadastro de participantes, login, logout, perfis, autenticação e autorização, migrations de usuários (faixa da F01), seed definitiva de dois organizadores e um participante e a idempotência da seed.

**Próxima ação autorizada:** nenhuma implementação. O mantenedor decide BLK-001 e BLK-002; com isso, `state.mjs unblock FND`, conclusão e avaliação da FND, e só então `F01 → READY` e uma sessão de implementador com [implementer.md](../agents/implementer.md).
