# Catraca — Guia do arquivo de estado

> Regras de estrutura, transição, atualização e validação do [`project-state.json`](../../project-state.json), o estado consolidado do projeto (RE-019, AC-ENG-020/021). Protocolos dos papéis: [agent-governance.md](agent-governance.md). Implementação: [`scripts/governance/`](../../scripts/governance/).

| Campo | Valor |
|---|---|
| Versão | 0.1.0 (Passo 08, 2026-11-29) · `schemaVersion: 1` |
| Substitui | a proposta `docs/project-state.md` do [project-state-template](../templates/project-state-template.md) (DIV-P08-02) |

---

## 1. Por que JSON na raiz

Legível por humanos, processável por agentes e pelo Node.js sem dependência, diffs pequenos por entrada, e validado em todo `./scripts/gates.sh` (GATE-15). Ele **referencia** os artefatos canônicos (spec, plano, contrato, relatórios) em vez de copiá-los, para não divergir. A história das mudanças é o próprio Git (`git log -p project-state.json`).

## 2. Estrutura

| Campo | Tipo | Conteúdo |
|---|---|---|
| `schemaVersion` | número | `1` |
| `project`, `repository`, `mainBranch` | texto | identificação |
| `currentPhase` | texto | `foundation`, `implementation`, `homologation`, `delivered` (declarado pelo integrador) |
| `waveOrder` | lista | ordem das waves (`W0`..`W6`) |
| `features[]` | lista | uma entrada por pasta `docs/features/<ID>-*` (FND, F01..F07); HML é checkpoint, não feature |
| `checkpoints[]` | lista | `wave-3-done`, `IC-W4`, `HML`: `status` (`PLANNED`, `IN_PROGRESS`, `PASSED`, `FAILED`), `commit`, `evidence[]` |
| `parallelWave` | objeto | `wave`, `features`, `baseCommit`, `pullRequests{F04,F05}`, `evidence` (JSON do `check-parallelism.mjs`) |
| `blockers[]` | lista | impedimentos do projeto (com `affects`) |

**Entrada de feature:**

| Campo | Conteúdo | Preenchido por |
|---|---|---|
| `id`, `name`, `wave` | do PRD | fixo |
| `status`, `blockedFrom`, `lastTransition` | estado atual, estado antes do bloqueio, última transição `{from,to,at,reason}` | `state.mjs` |
| `dependsOn` | dependências de implementação ([features/README §1](../features/README.md#1-mapa-das-features-e-waves)) | fixo (mudança = gestão de alterações) |
| `validationDependsOn` | features necessárias só para validar XAC | fixo |
| `artifacts` | `spec`, `plan`, `contract`, `evaluationsDir` | fixo |
| `implementation` | `branch`, `candidateCommit` (hash completo), `gatesEvidence` (URL da execução da CI ou pasta da execução local) | implementador |
| `evaluation` | `latestReport`, `evaluatedCommit`, `verdict` — os dois últimos **lidos do relatório** pelo `state.mjs` | avaliador |
| `integration` | `pullRequest` (URL), `integratedCommit` (merge na `main`) | integrador |
| `pendingValidations[]` | `{item: CT-…, description, closesAt}`: itens do contrato **desta** feature que aguardam feature futura | avaliador/integrador |
| `blockers[]` | impedimentos da feature ([governança §21](agent-governance.md#21-impedimentos)) | quem encontrou |
| `notes[]` | contexto curto e factual (sem afirmações de aprovação) | qualquer papel |

Informação inexistente é `null` (ou lista vazia). **Nunca** preencher hash, URL ou caminho de relatório que ainda não existe.

## 3. Máquina de estados

Os estados são os do [PRD §31.1](../PRD.md#311-estados-de-progresso), com identificadores em inglês para o arquivo e um estado a mais, `AWAITING_EVALUATION` (DIV-P08-01): o PRD junta "commit candidato registrado" e "avaliador trabalhando" em *Em avaliação*; separados, fica claro quando uma avaliação pode começar e quem está com a feature. O PRD não tem um estado "aprovada": aprovação é o **veredito** do relatório, não um status.

| Estado | PRD | Significado | Entrada | Saída | Atualiza | Evidência exigida (validador) | Próximos |
|---|---|---|---|---|---|---|---|
| `PLANNED` | Planejada | Descrita no PRD | inicial | DoR atendida | integrador | — | `READY`, `BLOCKED` |
| `READY` | Pronta | DoR atendida; pode ser atribuída | dependências integradas, waves anteriores integradas, sem impedimento crítico | atribuição | integrador/mantenedor | dependências em `AWAITING_CROSS_FEATURE`/`COMPLETED` | `IN_PROGRESS`, `PLANNED`, `BLOCKED` |
| `IN_PROGRESS` | Em implementação | Implementador trabalhando | branch criada | candidato pronto | implementador | idem `READY` | `AWAITING_EVALUATION`, `BLOCKED` |
| `AWAITING_EVALUATION` | Em avaliação (fila) | Candidato registrado; branch congelada | gates = 0 no candidato | avaliador inicia | implementador | `branch`, `candidateCommit`, `gatesEvidence` | `IN_EVALUATION`, `IN_PROGRESS`, `BLOCKED` |
| `IN_EVALUATION` | Em avaliação | Avaliador independente executando o contrato | sessão separada iniciada | relatório produzido | avaliador | idem | `CHANGES_REQUIRED`, `AWAITING_INTEGRATION`, `AWAITING_EVALUATION`, `BLOCKED` |
| `CHANGES_REQUIRED` | Reprovada | Relatório mais recente `REPROVADA` | relatório novo | correção iniciada | avaliador | relatório existente, mais recente, coerente, veredito `REPROVADA` | `IN_PROGRESS`, `BLOCKED` |
| `AWAITING_INTEGRATION` | Aguardando integração | Itens próprios aprovados; PR aberto ou a abrir | relatório `APROVADA` ou `APROVADA_PARCIALMENTE` do candidato | PR merged | avaliador | relatório coerente com o contrato; `evaluatedCommit == candidateCommit` | `AWAITING_CROSS_FEATURE`, `COMPLETED`, `AWAITING_EVALUATION`, `IN_PROGRESS`, `BLOCKED` |
| `AWAITING_CROSS_FEATURE` | Aguardando validação cross-feature | Integrada; itens do próprio contrato aguardam feature futura | PR merged, gates na `main`, `pendingValidations` não vazio | nova avaliação no checkpoint | integrador | + `pullRequest`, `integratedCommit` ancestral do HEAD, ≥ 1 pendência | `COMPLETED`, `CHANGES_REQUIRED`, `BLOCKED` |
| `COMPLETED` | Concluída | DoD inteira ([PRD §31](../PRD.md#31-definition-of-done)) | relatório mais recente `APROVADA`, PR merged, gates na `main`, sem pendência | regressão | integrador | + veredito `APROVADA`, nenhuma pendência, nenhum impedimento aberto | `IN_PROGRESS` (com motivo) |
| `BLOCKED` | Bloqueada | Impedimento identificado | impedimento registrado | todos os impedimentos resolvidos | quem encontrou | ≥ 1 impedimento `OPEN` (da feature ou do projeto) e `blockedFrom` | só `blockedFrom` |

## 4. Transições

| Origem | Destino | Condição | Comando |
|---|---|---|---|
| PLANNED | READY | DoR atendida (dependências integradas, sem impedimento crítico) | `state.mjs transition <F> READY` |
| READY | IN_PROGRESS | atribuição + branch criada | `… IN_PROGRESS --branch feature/<F>-<slug>` |
| READY | PLANNED | DoR deixou de valer (ex.: dependência reaberta) | `… PLANNED --reason "<motivo>"` |
| IN_PROGRESS | AWAITING_EVALUATION | commit candidato + `./scripts/gates.sh` = 0 | `… AWAITING_EVALUATION --candidate <sha> --gates-evidence <ref>` |
| AWAITING_EVALUATION | IN_EVALUATION | avaliador em sessão separada começou | `… IN_EVALUATION` |
| AWAITING_EVALUATION | IN_PROGRESS | implementador retira o candidato antes da avaliação | `… IN_PROGRESS --reason` |
| IN_EVALUATION | CHANGES_REQUIRED | relatório novo `REPROVADA` | `… CHANGES_REQUIRED --report <EVAL>` |
| IN_EVALUATION | AWAITING_INTEGRATION | relatório novo `APROVADA`/`APROVADA_PARCIALMENTE` do candidato | `… AWAITING_INTEGRATION --report <EVAL>` |
| IN_EVALUATION | AWAITING_EVALUATION | avaliação abortada **sem** relatório commitado | `… AWAITING_EVALUATION --candidate <sha> --gates-evidence <ref> --reason` |
| CHANGES_REQUIRED | IN_PROGRESS | correção iniciada | `… IN_PROGRESS` |
| AWAITING_INTEGRATION | AWAITING_CROSS_FEATURE | PR merged + gates na `main` + pendências registradas | `pending-add …` e `… AWAITING_CROSS_FEATURE --pr <url> --integrated <sha>` |
| AWAITING_INTEGRATION | COMPLETED | PR merged + gates na `main` + DoD + veredito `APROVADA` | `… COMPLETED --pr <url> --integrated <sha>` |
| AWAITING_INTEGRATION | AWAITING_EVALUATION | integração mudou código avaliado → novo candidato | `… AWAITING_EVALUATION --candidate <sha> --gates-evidence <ref>` |
| AWAITING_INTEGRATION | IN_PROGRESS | conflito exige reimplementação | `… IN_PROGRESS --reason` |
| AWAITING_CROSS_FEATURE | COMPLETED | **novo** relatório `APROVADA` no checkpoint; as pendências que ele aprova são encerradas na própria transição | `… COMPLETED --report <EVAL>` |
| AWAITING_CROSS_FEATURE | CHANGES_REQUIRED | XAC reprovado em novo relatório | `… CHANGES_REQUIRED --report <EVAL>` |
| COMPLETED | IN_PROGRESS | regressão real na `main` | `… IN_PROGRESS --reason "<regressão>"` |
| qualquer (exceto COMPLETED) | BLOCKED | impedimento real | `state.mjs block <F> --id BLK-NNN …` (ou `--id` de impedimento do projeto) |
| BLOCKED | `blockedFrom` | nenhum impedimento aberto afetando a feature | `state.mjs unblock <F> --id BLK-NNN` |

Qualquer outra transição é recusada. `COMPLETED` não é irreversível; os relatórios antigos nunca são apagados.

## 5. Como atualizar

**Sempre pelo utilitário**, nunca editando o arquivo à mão para mudar status, relatório, veredito ou commits:

```bash
node scripts/governance/state.mjs show
node scripts/governance/state.mjs transition F01 READY
node scripts/governance/state.mjs transition F01 IN_PROGRESS --branch feature/F01-identity
node scripts/governance/state.mjs transition F01 AWAITING_EVALUATION --candidate <sha> --gates-evidence <url-da-ci>
node scripts/governance/state.mjs transition F01 IN_EVALUATION
node scripts/governance/state.mjs transition F01 AWAITING_INTEGRATION --report docs/features/F01-identity/evaluations/EVAL-F01-001-20261205.md
node scripts/governance/state.mjs pending-add F05 --item CT-F05-012 --description "check-in de ingresso comprado pela API" --closes-at IC-W4
node scripts/governance/state.mjs transition F01 COMPLETED --pr https://github.com/igorblopes/desafio-catraca/pull/<n> --integrated <sha-do-merge>
node scripts/governance/state.mjs block F03 --id BLK-004 --category INFRASTRUCTURE_FAILURE --description "…" --impact "…" --action "…" --owner HUMAN [--critical]
node scripts/governance/state.mjs unblock F03 --id BLK-004 --resolution "…"
node scripts/governance/validate-state.mjs --summary
```

O utilitário: recebe a feature; confere se ela existe; confere a transição na matriz; exige as evidências da transição; **lê** commit avaliado e veredito do relatório (não confia no que o agente informa); recusa relatório incoerente com o contrato e relatório reaproveitado; altera **só** a entrada da feature; valida o arquivo inteiro antes de gravar; recusa se o arquivo mudou durante a operação; grava de forma atômica. `--dry-run` mostra o resultado sem gravar. Código 1 = recusado, arquivo intacto.

Edição manual só é aceitável para campos descritivos (`notes`, texto de impedimento do projeto, `currentPhase`, checkpoints e `parallelWave` pelo integrador) e sempre seguida de `validate-state.mjs` = 0.

**Limite:** a existência de um relatório coerente não prova que a avaliação foi feita em contexto independente; isso é atestado no relatório e revisado pelo integrador (governança §25).

## 6. Atualização concorrente

| Alternativa | Prós | Contras |
|---|---|---|
| 1. Cada agente atualiza só a própria entrada, na própria branch | Simples; o estado viaja junto do PR que o justifica; Git resolve | Conflito textual possível em entradas vizinhas |
| 2. Agentes só escrevem handoff; o integrador consolida | Zero conflito em branches | Estado da branch fica defasado; mais trabalho manual; risco de esquecer |
| 3. Arquivo por feature + consolidação | Sem conflito | Duas fontes de verdade e um passo de geração |

**Escolha: alternativa 1, com consolidação pelo integrador.** É a mais simples com o fluxo de PR e merge commit já adotado.

Regras:

1. Na branch de uma feature, `state.mjs` altera **só** a entrada dela. Entradas de outras features, checkpoints, `parallelWave`, `currentPhase` e impedimentos do projeto são do **integrador**, na `main` (PR de consolidação `chore/state-…` ou o próprio PR de integração).
2. O estado de uma branch isolada **não** representa a `main`: na branch, as outras entradas refletem a `main` do momento em que a branch partiu (ou do último `git merge main`).
3. Antes de abrir o PR e antes de integrar: `git merge main` na branch. Como cada lado mudou entradas diferentes, o merge do Git normalmente é automático; havendo conflito, resolva **mantendo a versão da `main` para as outras features e a da branch para a própria**, e rode `validate-state.mjs`.
4. Proibido sobrescrever o arquivo inteiro com uma cópia (de outra branch, de memória ou gerada): o validador e a revisão do PR acusam regressão de outras entradas; `state.mjs` recusa se o arquivo mudou durante a operação.
5. Relatório mais recente: o maior `NNN` na pasta da feature; o validador reprova estado que aponte outro.
6. Reconciliação após integração (integrador, na `main`): transição para `AWAITING_CROSS_FEATURE`/`COMPLETED` com PR e commit de merge, checkpoints, `parallelWave`, `currentPhase`; `validate-state.mjs` = 0; commit `chore(state): …`.
7. Na W4, F04 e F05 mudam entradas diferentes; o segundo PR faz `git merge main` e só então é integrado (governança §11, passo 15).

## 7. Regras de consistência

| # | Regra | Verificação |
|---|---|---|
| 1 | Cada feature do PRD (pasta `docs/features/<ID>-*`) tem exatamente uma entrada | automática |
| 2 | Nenhuma feature desconhecida | automática |
| 3 | Identificadores únicos (features e impedimentos) | automática |
| 4 | Status no conjunto permitido | automática |
| 5 | Caminhos de spec, plano e contrato existem e ficam na pasta da feature | automática |
| 6 | Relatório referenciado existe | automática |
| 7 | Relatório pertence à feature (pasta, nome, `feature` e `evaluationId`) | automática |
| 8 | Relatório apontado é o de maior `NNN`; sem números duplicados; nenhum relatório sem referência | automática |
| 9 | `evaluatedCommit` do estado = do relatório; avaliado = candidato em `AWAITING_INTEGRATION` | automática |
| 10 | `verdict` do estado = do relatório; veredito compatível com o status | automática |
| 11 | Aprovada (`APROVADA`) ⇒ todos os itens do contrato PASS (inclusive `Comp`), nenhum omitido, metadados completos, `independentContext: yes` | automática (formato); independência real: **humana** |
| 12 | Concluída ⇒ PR e commit integrado; commit ancestral do HEAD | automática (ancestralidade); PR merged: **integrador/GitHub** |
| 13 | Concluída ⇒ DoD | parcial: relatório `APROVADA`, sem pendência, sem impedimento; handoff, documentação e gates na `main`: **integrador** |
| 14 | Bloqueada ⇒ impedimento aberto registrado | automática |
| 15 | Não inicia (`READY`/`IN_PROGRESS`) sem dependências integradas, waves anteriores integradas e sem impedimento crítico | automática |
| 16 | Não aprova com item fora de PASS (`APROVADA`) nem com qualquer FAIL (`APROVADA_PARCIALMENTE`) | automática |
| + | Dependências existentes, sem autorrelação nem ciclo (inclui `validationDependsOn`) | automática |
| + | Hashes completos (40 hex), URL de PR do GitHub, campos obrigatórios | automática |

O nome de um arquivo nunca basta como evidência: o validador lê o front matter e a tabela de itens de cada relatório apontado e compara com o contrato atual.

## 8. Waves derivadas

O estado das waves **não é gravado**; `validate-state.mjs --summary` e `state.mjs show` o calculam das features:

| Wave | Quando |
|---|---|
| PLANEJADA | todas `PLANNED` |
| APTA A INICIAR / PARCIALMENTE APTA | todas (ou algumas) `READY`, nenhuma iniciada |
| EM EXECUÇÃO | alguma `IN_PROGRESS`, `CHANGES_REQUIRED` ou `READY` com outra já iniciada |
| AGUARDANDO AVALIAÇÕES | restam só `AWAITING_EVALUATION`/`IN_EVALUATION` (e posteriores) |
| AGUARDANDO INTEGRAÇÃO | alguma `AWAITING_INTEGRATION` |
| AGUARDANDO VALIDAÇÃO CROSS-FEATURE | restam `AWAITING_CROSS_FEATURE` |
| CONCLUÍDA | todas `COMPLETED` |
| BLOQUEADA | alguma `BLOCKED` |

W1 só aparece "em execução" quando F01 estiver de fato `IN_PROGRESS`. A W4 só é "paralela comprovada" com `parallelWave.evidence`.

## 9. Validação

```bash
node scripts/governance/validate-state.mjs --summary     # desenvolvimento (também no GATE-15)
node scripts/governance/validate-state.mjs --final       # entrega (só na HML)
node scripts/governance/validate-state.mjs --no-git      # sem consultar o histórico
```

Códigos: 0 válido · 1 inconsistências (listadas) · 2 uso incorreto. Nunca altera arquivos, nunca corrige status por inferência. Clone raso: as verificações de ancestralidade são puladas com aviso (a imutabilidade, no mesmo gate, retorna `BLOCKED`).

Testes: [`tests/governance/`](../../tests/governance/) (fixtures temporárias; Git em repositórios temporários; o estado real só é lido).

## 10. Limites

- Sem acesso ao GitHub: o validador não confirma que o PR está merged nem que a CI passou; confere ancestralidade do commit integrado e formato da URL.
- Não confirma independência de contexto, apenas a declaração no relatório.
- Commits candidatos/avaliados ausentes localmente geram aviso (branch não buscada), não erro.
- O estado é tão bom quanto a disciplina de usar o `state.mjs`; o GATE-15 detecta incoerências, não intenções.
