# Catraca — Governança dos agentes

> Procedimentos operacionais que permitem a agentes de IA trabalhar no Catraca com autonomia, consistência e separação de responsabilidades, usando o repositório como fonte de verdade entre sessões independentes. A instrução inicial de qualquer agente é o [AGENTS.md](../../AGENTS.md); este documento aprofunda o que ele resume. Regras do arquivo de estado: [project-state-guide.md](project-state-guide.md).

| Campo | Valor |
|---|---|
| Versão | 0.1.0 (Passo 08, 2026-11-29) |
| Base | [PRD §27–§31](../PRD.md#27-requisitos-transversais-de-engenharia), [features/README §2–§7](../features/README.md), [architecture.md §25](../architecture.md#25-desenvolvimento-paralelo-por-agentes), [git-workflow.md](git-workflow.md), [quality-gates.md](quality-gates.md) |
| Autoridade | Nível 6 da hierarquia ([AGENTS.md §4](../../AGENTS.md#4-hierarquia-das-fontes-de-verdade)): orienta a execução, **não** altera requisitos, PRD nem contratos |

> **Legenda de cores:** ⬜ estado ou artefato · 🟩 implementação · 🟧 avaliação ou checkpoint · 🟦 integração · 🟥 bloqueio ou reprovação

---

## 1. Objetivos

1. Um agente com contexto vazio consegue entender o projeto, achar a próxima atividade autorizada e executá-la só com o que está versionado.
2. Nenhuma feature é avaliada por quem a implementou.
3. O estado declarado nunca vai além do comprovado.
4. A wave paralela é real e comprovável pelo histórico dos PRs.
5. Tudo com Git, arquivos versionados, Node.js e Bash: nenhum serviço, fila ou banco de tracking.

## 2. Princípios

| # | Princípio | Consequência prática |
|---|---|---|
| 1 | O repositório é a fonte persistente de contexto | Conversa não é artefato; o que importa vai para arquivo e commit |
| 2 | O brief define os requisitos obrigatórios | [docs/brief.md](../brief.md), fonte de nível 1, nunca editado; nada é inventado no lugar dele |
| 3 | O PRD organiza as entregas | Features, waves, Provides/Consumes e XAC vêm de lá |
| 4 | A arquitetura restringe | Fronteiras de módulo e contratos internos valem para todos |
| 5 | Specs orientam a implementação | O implementador parte da spec, não do código existente |
| 6 | Planos organizam a execução | Tarefas e checkpoints na ordem do plano |
| 7 | Contratos orientam a avaliação | O avaliador decide PASS/FAIL pelo contrato, não pela narrativa |
| 8 | Gates dão feedback automatizado | `./scripts/gates.sh` = 0 é condição para pedir avaliação, não aprovação |
| 9 | Relatórios registram evidências | Um arquivo novo por avaliação, imutável |
| 10 | O estado representa o progresso real | `project-state.json`, validado a cada execução dos gates |
| 11 | O Git preserva a evolução | Merge commit, sem reescrita de histórico |
| 12 | O mantenedor humano decide | Escopo, arquitetura, exceções e operações destrutivas |

### 2.1 Planejado × declarado × observado × comprovado

| Nível | O que é | Exemplo | Basta para mudar o estado? |
|---|---|---|---|
| ⬜ **Planejado** | O que o PRD e o plano preveem | "F01 na W1 entrega login" | Não |
| ⬜ **Declarado** | O que um agente afirma | "implementei o login, os testes passam" | Não |
| 🟧 **Observado** | O que alguém viu acontecer, ainda sem registro verificável | saída de terminal numa sessão | Não |
| 🟩 **Comprovado** | Sustentado por artefato verificável e versionado | relatório EVAL com evidência, commit, PR merged, execução dos gates | **Sim** |

O validador de estado só aceita os campos que exigem comprovação (relatório, commit avaliado, veredito, PR, commit integrado) quando o artefato existe e é coerente. Ele **não** consegue provar que a avaliação foi feita em contexto independente: isso é atestado no relatório e revisado pelo integrador e pelo mantenedor (§25, §26).

## 3. Papéis dos agentes

Papéis são responsabilidades, não ferramentas nem modelos. O mesmo modelo pode exercer papéis diferentes **em sessões diferentes**. A separação implementador × avaliador é obrigatória.

| Papel | Faz | Nunca faz | Instruções |
|---|---|---|---|
| 🟩 **Implementador** | Lê spec, plano e contrato; verifica dependências; implementa; cria testes; roda gates; registra o commit candidato; escreve o handoff de implementação; corrige defeitos apontados | Avaliação independente definitiva da própria implementação; editar relatório; alterar contrato para passar | [implementer.md](../agents/implementer.md), [correction.md](../agents/correction.md) |
| 🟧 **Avaliador** | Começa com contexto separado; identifica o commit; lê o contrato; prepara ambiente; executa os itens; registra evidências; emite vereditos; produz relatório novo | Modificar código de produção; alterar contrato; aceitar afirmação do implementador como prova; reutilizar relatório | [evaluator.md](../agents/evaluator.md) |
| 🟦 **Integrador** | Confere estado e artefatos de entrega; verifica compatibilidade; integra PRs; resolve conflitos sem mudar contratos; roda gates na `main`; coordena validações cross-feature; consolida o estado | Declarar avaliação aprovada sem relatório; integrar com relatório reprovado | [integrator.md](../agents/integrator.md) |
| 👤 **Mantenedor humano** | Aprova decisões relevantes, resolve ambiguidades, autoriza mudança de escopo e de arquitetura, revisa exceções, autoriza operações sensíveis, valida a evolução | — | §26 |

Retomada de sessão interrompida (qualquer papel): [session-resume.md](../agents/session-resume.md).

## 4. Responsabilidades

| Atividade | Implementador | Avaliador | Integrador | Humano |
|---|---|---|---|---|
| Interpretar a spec | Executa | Consulta | Consulta | Supervisiona |
| Implementar código | Executa | **Proibido** durante avaliação | Só o necessário para integrar (conflito), seguido de reavaliação | Supervisiona |
| Criar testes | Executa | Pode criar verificações independentes (fora do código de produção) | Consulta | Supervisiona |
| Executar gates | Executa | Executa no commit avaliado | Executa na `main` após o merge | Consulta |
| Avaliação independente | Não realiza a própria | Executa | Consulta | Supervisiona |
| Emitir veredito | Não | Executa | Não substitui o avaliador | Consulta |
| Corrigir defeitos | Executa | Não | Coordena | Supervisiona |
| Integrar PRs | Prepara (abre o PR) | Não | Executa | Autoriza |
| Alterar contratos/spec/PRD | Propõe | Propõe correções | Coordena o registro | **Aprova** |
| Atualizar o estado | Própria feature até `AWAITING_EVALUATION` | Própria avaliação (`IN_EVALUATION` → resultado) | Integração, checkpoints, consolidação | Supervisiona |
| Registrar impedimento | Sim | Sim | Sim | Resolve os de decisão e autorização |

## 5. Inicialização de sessões

Obrigatória para todo papel. Nenhum arquivo é alterado antes do passo 13.

1. Identificar o papel que vai exercer.
2. Ler o [AGENTS.md](../../AGENTS.md).
3. Consultar o estado: `node scripts/governance/validate-state.mjs --summary` (também mostra as waves derivadas e os impedimentos).
4. Identificar a atividade **atribuída** pelo mantenedor ou coordenador (feature + papel). Sem atribuição explícita, o agente só lê e propõe.
5. Verificar a wave da atividade e se ela pode começar (dependências integradas, waves anteriores integradas).
6. `git branch --show-current`.
7. `git rev-parse HEAD`.
8. `git status` (alterações locais não explicadas → [session-resume.md](../agents/session-resume.md)).
9. Ler os artefatos da atividade pelo nível de contexto (§6).
10. Verificar dependências: status no estado, handoffs dos provedores, PRs integrados.
11. Consultar impedimentos abertos (do projeto e da feature).
12. Validar os pré-requisitos (DoR para implementar; pacote completo para avaliar; relatório aprovado para integrar).
13. Executar **somente** a atividade atribuída.

Antes do passo 13, o agente apresenta o **resumo de início**:

```text
Papel: … | Feature/atividade: … | Wave: … | Branch: … | Commit de referência: …
Documentos consultados: …
Dependências satisfeitas: … | Dependências indisponíveis: …
Impedimentos: … | Escopo autorizado: …
```

Atividade bloqueada → registrar o impedimento (§21) em vez de improvisar. Capacidade ociosa **não** autoriza começar uma feature futura.

## 6. Estratégia de contexto

Carregamento progressivo: cada nível só é lido quando a atividade precisa dele. Use identificadores estáveis (`CT-*`, `AC-*`, `XAC-*`, `INV-*`, `ADR-*`, `TASK-*`) e leia a seção apontada, não o documento inteiro.

| Nível | Conteúdo | Quem carrega | Quando |
|---|---|---|---|
| 1 — Global | AGENTS.md, `project-state.json` (via validador), visão geral do PRD (§13, §23), restrições arquiteturais (AGENTS §11), comandos | Todos | Sempre, no início |
| 2 — Atividade | Spec, plano e contrato da feature; regras e invariantes citados; ADRs listados na spec | Implementador, avaliador | Ao começar a atividade |
| 3 — Integração | Provides/Consumes ([PRD §21](../PRD.md#21-provides-e-consumes)), dependências, contratos internos usados ([integration-contracts.md](../architecture/integration-contracts.md)), XAC da feature ([PRD §26](../PRD.md#26-critérios-de-aceite-cross-feature)), handoffs das predecessoras | Implementador, integrador | Quando a feature consome ou fornece capacidade |
| 4 — Execução | Código relevante, testes, logs, `git status`/`git log`, resultado dos gates, evidências | Todos | Durante a execução |

**Não** carregar todos os documentos nem todo o código. O avaliador recebe o pacote de avaliação ([template](../templates/evaluation-request-template.md)) e os níveis 1–2 (contrato primeiro); o handoff do implementador é **informação auxiliar**, nunca fonte de verdade.

## 7. Protocolo de implementação

1. Inicializar a sessão (§5).
2. Consultar o estado: a feature está `READY` (ou `CHANGES_REQUIRED` para correção).
3. Validar a DoR ([PRD §30](../PRD.md#30-definition-of-ready)) e registrar no resumo de início.
4. Verificar as dependências (`INTEGRATED` no estado + handoff do provedor).
5. Criar a branch/worktree: `git worktree add -b feature/<ID>-<slug> ../catraca-<id> main` e `state.mjs transition <ID> IN_PROGRESS --branch feature/<ID>-<slug>` (commit desse estado como primeiro commit da branch).
6. Preparar o ambiente isolado (`CATRACA_ENV`, `CATRACA_HTTP_PORT` em `.env` local).
7. Ler spec, plano e contrato.
8. Identificar os critérios (AC, XAC e itens CT) que a feature precisa satisfazer.
9. Executar as tarefas do plano, em commits pequenos e reais.
10. Criar os testes correspondentes (ID `CT-*` no nome).
11. Validar os checkpoints do plano.
12. `./scripts/gates.sh` = 0 (perfil full).
13. Revisar as alterações (`git diff main...`), escopo e fronteiras.
14. Registrar o commit candidato (`git rev-parse HEAD` com árvore limpa).
15. Escrever o handoff de implementação ([template](../templates/handoff-template.md), tipo `implementation`) e o pedido de avaliação ([template](../templates/evaluation-request-template.md)).
16. `state.mjs transition <ID> AWAITING_EVALUATION --candidate <sha> --gates-evidence <URL da CI ou pasta da execução>`; commit + push (handoff, pedido e estado).
17. Encerrar a atuação como implementador neste ciclo: **não** commitar mais na branch até o resultado da avaliação.

Rodar procedimentos do contrato durante a implementação é permitido e recomendado; o resultado é registrado como **validação do implementador** no handoff, nunca como avaliação.

> [!NOTE]
> Detalhe do passo 16: o commit do handoff e do estado vem **depois** do commit candidato. Ele só pode conter `docs/features/<F>-*/handoffs/**`, `docs/features/<F>-*/evaluations/requests/**` e `project-state.json`. O integrador confere isso (§10).

## 8. Protocolo de avaliação

1. Receber a identificação da feature e o **commit candidato** (pacote de avaliação).
2. Iniciar em **sessão nova** ou **subagente com contexto vazio**. Mesmo modelo é permitido; trocar de papel na sessão do implementador **não** atende ao requisito.
3. Identificar a versão do contrato (`contract.md`, cabeçalho de versão) no commit candidato.
4. Ler o AGENTS.md; ler o contrato; consultar requisitos e decisões citados.
5. Verificar dependências (estado + `main`).
6. Preparar um worktree **próprio** na ponta da branch (`git worktree add --detach ../catraca-eval-<id> origin/feature/<ID>-<slug>`) e conferir que o código é o do candidato: `git diff --name-only <candidato> HEAD` só lista handoff, pedido de avaliação e `project-state.json`.
7. Preparar o ambiente ([PROC-ENV](../features/shared-test-procedures.md)).
8. `state.mjs transition <ID> IN_EVALUATION` (local; reserva o próximo `NNN`).
9. Executar os procedimentos de cada item do contrato, na ordem sugerida, inclusive `./scripts/gates.sh` no commit avaliado.
10. Registrar resultados **reais** e evidências em `evaluations/evidence/EVAL-<ID>-NNN/`.
11. Emitir um veredito por item: PASS, FAIL, BLOCKED, NOT_RUN (§18).
12. Produzir o relatório **novo** pelo [template](../templates/evaluation-report-template.md).
13. Registrar impedimentos.
14. `state.mjs transition <ID> CHANGES_REQUIRED|AWAITING_INTEGRATION --report <relatório>` (commit e veredito são lidos do arquivo).
15. Commitar relatório + evidências + estado num commit `docs(<ID>): add evaluation report EVAL-<ID>-NNN` e publicar na branch da feature: `git push origin HEAD:feature/<ID>-<slug>` (avanço rápido: a branch estava parada no pedido de avaliação).
16. Escrever o handoff de avaliação (opcional se o relatório já diz tudo) e encaminhar o resultado.
17. Encerrar sem corrigir nada.

**Pode:** testes adicionais para investigar; fixtures SQL em ambiente descartável; worktree descartável para provas negativas. **Não pode:** corrigir código de produção; alterar contrato; pular item obrigatório; aceitar afirmação do implementador como evidência; declarar PASS sem executar; reutilizar relatório anterior; alterar relatório commitado.

### 8.1 Pacote de avaliação

Mínimo: feature, branch, commit candidato (hash completo), caminho e versão do contrato, referências aos artefatos, dependências esperadas, comandos, configuração de ambiente ([template](../templates/evaluation-request-template.md)). **Não pode conter:** declaração de que a feature está aprovada, instrução para aceitar falhas, evidência apresentada como substituta da execução, narrativa persuasiva.

## 9. Protocolo de correção

1. O relatório reprovado **permanece** (não é editado nem removido).
2. Estado em `CHANGES_REQUIRED` (feito pelo avaliador).
3. O implementador (sessão nova ou a original, mas nunca a do avaliador) identifica os itens reprovados e os requisitos relacionados.
4. `state.mjs transition <ID> IN_PROGRESS`.
5. Corrige; cria ou ajusta teste de regressão para cada item reprovado.
6. `./scripts/gates.sh` = 0.
7. Novo commit candidato → `AWAITING_EVALUATION` com o novo hash.
8. **Novo contexto** de avaliação executa **todos** os itens do contrato no novo candidato (não só os reprovados) → novo relatório `NNN+1`.
9. Estado atualizado com o resultado mais recente.

Limite de ciclos: se o mesmo item falhar em **duas** reavaliações seguidas, o implementador registra um impedimento `EVALUATION_FAILURE` com causa, tentativas e pedido de revisão técnica, e a feature vai para `BLOCKED` até decisão humana. Detalhes: [correction.md](../agents/correction.md).

## 10. Protocolo de integração

**Antes do merge**, o integrador verifica:

| Verificação | Como |
|---|---|
| Escopo | `git diff --stat main...feature/<ID>-<slug>` só toca o módulo/pastas da feature (+ docs da feature) |
| Spec, plano, contrato | versões no relatório = versões na branch |
| Commit candidato | estado `AWAITING_INTEGRATION`, `evaluatedCommit == candidateCommit` (validador) |
| Nada de código depois da avaliação | `git diff --name-only <candidato> feature/<ID>-<slug>` só lista `docs/features/<ID>-*/evaluations/**`, `handoffs/**` e `project-state.json` |
| Gates | CI verde no PR (`quality gates (full)`) |
| Relatório | mais recente `APROVADA` ou `APROVADA_PARCIALMENTE` (pendências só de momento futuro, listadas em `pendingValidations`) |
| Provides / Consumes | handoff lista CAP-* entregues; consumos só por `api`/`spi` |
| Interfaces compartilhadas | só mudanças aditivas, registradas no handoff |
| Migrations | faixa da feature, sem editar migration existente |
| Riscos de regressão | XAC já aprovados das predecessoras continuam executáveis |
| Estado da branch | sem conflito com a `main` ou conflito resolvido sem mudar contrato |

**Integração:** PR com o [template](../../.github/pull_request_template.md) → merge commit (sem squash). **Depois do merge:** gates verdes na `main` (CI do push); `state.mjs transition <ID> AWAITING_CROSS_FEATURE|COMPLETED --pr <url> --integrated <sha do merge>`; handoff de integração (`docs/features/<F>-*/handoff.md`); documentação atualizada; commit do estado na `main` via PR de consolidação ou junto do próprio PR (ver [project-state-guide §6](project-state-guide.md#6-atualização-concorrente)).

**Três commits distintos:** commit **avaliado** (o relatório atesta a feature nele), commit **do relatório** (adiciona o arquivo) e commit **integrado** (merge na `main`). O relatório nunca é alterado para apontar o merge. Como a política é merge commit, o avaliado é ancestral da `main`; se algum dia houver squash, a rastreabilidade fica pelo PR e pela lista de commits dele.

Se a resolução de conflito ou outra mudança de integração **alterar comportamento avaliado**, o integrador devolve a feature (`AWAITING_INTEGRATION → AWAITING_EVALUATION` com novo candidato) para nova avaliação. A homologação final na `main` (HML) detecta regressões introduzidas depois.

### 10.1 Critérios cross-feature

| Conceito | Significa |
|---|---|
| Capacidade implementada | Código existe na branch; nada comprovado |
| Contrato aprovado | Relatório mais recente com todos os itens PASS |
| Feature integrada | PR merged na `main` + gates verdes (`AWAITING_CROSS_FEATURE` ou `COMPLETED`) |
| Critério cross-feature pendente | Item do contrato desta feature que depende de feature futura (`pendingValidations`) |
| Feature concluída | DoD inteira ([PRD §31](../PRD.md#31-definition-of-done)) |

- O critério fica no contrato a que o PRD o atribuiu ([PRD §26.11](../PRD.md#2611-momento-de-validação-e-critérios-que-aguardam-integrações-futuras)); a governança **não** o move.
- Item atribuído ao contrato de uma feature **posterior** não impede a predecessora de concluir.
- Item que está no contrato **desta** feature e depende de outra ainda não integrada: avaliação `APROVADA_PARCIALMENTE`, item `BLOCKED` com o momento que o fecha; a feature é integrada (integração intermediária, prevista no [features/README §4.4](../features/README.md#44-sem-bloqueio-circular)) e fica `AWAITING_CROSS_FEATURE` até uma **nova** avaliação no checkpoint executar o item. Integração intermediária **não** é aprovação integral.
- Exemplo: redução inválida de lotação de F02 só se verifica com ingressos reais de F03. Fica pendente no contrato responsável e só vira PASS depois da execução real com F03 integrada.
- Não há bloqueio circular: nenhuma feature espera outra para **começar**, só para **concluir**.

## 11. Desenvolvimento paralelo

Wave paralela: **W4 = F04 (API de parceiros) ∥ F05 (check-in)** ([PRD §24](../PRD.md#24-estratégia-de-paralelização)). Só começa quando F03 estiver integrada e o checkpoint `wave-3-done` registrado.

| # | Passo | Responsável |
|---|---|---|
| 1 | Validar dependências comuns (F01–F03 integradas, interfaces C-04..C-10 congeladas) | Integrador |
| 2 | Registrar a baseline: commit da `main` com F03 → `checkpoints[wave-3-done].commit` e `parallelWave.baseCommit` (tag opcional `wave-3-done`) | Integrador |
| 3 | Criar as branches a partir dessa baseline: `feature/F04-partner-api`, `feature/F05-check-in` | Implementadores |
| 4 | Worktrees próprias: `git worktree add -b feature/F04-partner-api ../catraca-f04 <baseline>` (idem F05) | Implementadores |
| 5 | Sessões independentes, uma por feature | Mantenedor/coordenador |
| 6 | Atribuição explícita de cada feature | Mantenedor/coordenador |
| 7 | Ambientes isolados (`CATRACA_ENV=f04`/`f05`, portas distintas) | Implementadores |
| 8 | Implementação **simultânea** | Implementadores |
| 9 | Commits reais ao longo do trabalho, com push cedo | Implementadores |
| 10 | Gates em cada worktree (identificadores aleatórios por execução) | Implementadores |
| 11 | Avaliações independentes (avaliador C ≠ A; D ≠ B) | Avaliadores |
| 12 | PRs próprios | Implementadores |
| 13 | Revisão das interfaces compartilhadas (só aditivas) | Integrador |
| 14 | Integração do primeiro PR aprovado; gates na `main` | Integrador |
| 15 | Segundo PR: `git merge main`, conflitos sem mudar contratos, gates; reavaliação se mudou código | Implementador + integrador |
| 16 | IC-W4: avaliação independente na `main` dos XAC F04×F05 → novos relatórios | Avaliador |
| 17 | Estado consolidado na `main` (+ evidência de paralelismo) | Integrador |
| 18 | Encerrar ambientes e worktrees (`down.sh`, `git worktree remove`) | Implementadores |

**Coordenação de recursos compartilhados:**

| Recurso | Regra |
|---|---|
| Modelo de dados / migrations | Esquema da W4 já entregue pela FND; se inevitável, faixa `V4_*` (F04) e `V5_*` (F05), nunca editar migration existente |
| Interfaces `api`/`spi`, `TicketLifecycle`, `EventLocks`, `PurchaseService` | Congeladas; só aditivo, registrado no handoff e comunicado à outra feature **antes** da integração |
| Dependências (`pom.xml`, `package.json`, lockfiles) | Não alterar; se inevitável, commit `build(deps)` próprio e aviso à outra feature |
| Configuração, `SecurityConfig`, rotas | Prefixos fechados na FND; agregador de rotas do frontend: uma linha por feature |
| Arquivos centrais (README, AGENTS.md) | Cada feature só toca a própria seção; conflito resolvido no segundo PR |
| `project-state.json` | Cada branch altera só a própria entrada ([project-state-guide §6](project-state-guide.md#6-atualização-concorrente)) |
| Testes | Cada feature só cria testes no próprio módulo; não desabilitar teste da outra |

Mudança necessária em contrato compartilhado durante a wave: **parar**, registrar impedimento `INTEGRATION_CONFLICT`, comunicar o impacto ao mantenedor antes de integrar. Mudança incompatível exige ADR novo fora da wave paralela.

## 12. Comprovação do paralelismo

Para cada PR da W4, o integrador registra em `docs/development/parallel-wave-evidence.md` (criado na W4, não antes) e no estado:

| Campo | Fonte |
|---|---|
| Feature, branch, worktree/ambiente | handoff de implementação |
| Commit de origem | `parallelWave.baseCommit` |
| Primeiro e último commit do PR, com datas reais | `check-parallelism.mjs --github … --pr F04=<n> --pr F05=<n> --json <arquivo>` (lista de commits da API do GitHub) |
| URL do PR, estado, commit integrado | API do GitHub / `git log --merges` |

Condição (brief, via [PRD §24.3](../PRD.md#243-evidência-de-paralelismo-exigida)): `first(F04) < last(F05)` **e** `first(F05) < last(F04)`. Para mais de duas features, a mesma desigualdade para cada par (o script verifica todos os pares). O script usa as datas de commit da lista de commits do PR (não o histórico pós-squash), só lê e não cria nada. Antes de abrir os PRs, a mesma verificação roda localmente com `--range F04=<base>..feature/F04-partner-api --range F05=<base>..feature/F05-check-in`.

**Proibido:** alterar timestamps, commits vazios, branches fictícias, rebase que reescreva as datas. O README final recebe os links reais dos PRs; `parallelWave.evidence` aponta o JSON gerado e o validador `--final` exige esse arquivo.

## 13. Gestão de estado

Arquivo: [`project-state.json`](../../project-state.json) na raiz (JSON, schema v1). Contém, por feature: status, dependências, artefatos, branch, commit candidato, gates, relatório mais recente, commit avaliado, veredito, PR, commit integrado, validações pendentes, impedimentos, última transição e notas; mais checkpoints, wave paralela e impedimentos do projeto. O estado das **waves é derivado** das features (não é gravado). Estrutura, regras de consistência e comandos: [project-state-guide.md](project-state-guide.md).

## 14. Máquina de estados

```mermaid
stateDiagram-v2
    [*] --> PLANNED
    PLANNED --> READY: DoR atendida
    READY --> IN_PROGRESS: branch criada
    READY --> PLANNED: DoR perdida
    IN_PROGRESS --> AWAITING_EVALUATION: candidato + gates verdes
    AWAITING_EVALUATION --> IN_EVALUATION: avaliador iniciou
    AWAITING_EVALUATION --> IN_PROGRESS: candidato retirado
    IN_EVALUATION --> CHANGES_REQUIRED: relatório REPROVADA
    IN_EVALUATION --> AWAITING_INTEGRATION: relatório APROVADA ou APROVADA_PARCIALMENTE
    IN_EVALUATION --> AWAITING_EVALUATION: avaliação abortada sem relatório
    CHANGES_REQUIRED --> IN_PROGRESS: correção
    AWAITING_INTEGRATION --> AWAITING_CROSS_FEATURE: PR merged, XAC pendentes
    AWAITING_INTEGRATION --> COMPLETED: PR merged, DoD inteira
    AWAITING_INTEGRATION --> AWAITING_EVALUATION: integração mudou o código
    AWAITING_INTEGRATION --> IN_PROGRESS: conflito exige reimplementação
    AWAITING_CROSS_FEATURE --> COMPLETED: novo relatório APROVADA
    AWAITING_CROSS_FEATURE --> CHANGES_REQUIRED: XAC reprovado
    COMPLETED --> IN_PROGRESS: regressão (com motivo)
    BLOCKED --> PLANNED: volta ao estado anterior
    classDef seq fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef chk fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
    classDef int fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
    classDef risk fill:#FEE2E2,stroke:#DC2626,color:#7F1D1D
    class IN_PROGRESS,COMPLETED seq
    class AWAITING_EVALUATION,IN_EVALUATION chk
    class AWAITING_INTEGRATION,AWAITING_CROSS_FEATURE int
    class CHANGES_REQUIRED,BLOCKED risk
```

`BLOCKED` pode ser alcançado de qualquer estado exceto `COMPLETED` e volta **somente** ao estado de origem (`blockedFrom`) quando nenhum impedimento que afeta a feature continua aberto (o diagrama mostra um retorno por legibilidade). `COMPLETED` não é irreversível: uma regressão real reabre a feature (`IN_PROGRESS`, com motivo), e os relatórios antigos permanecem. Significado, entrada, saída, responsável e evidência de cada estado: [project-state-guide §3](project-state-guide.md#3-máquina-de-estados).

## 15. Transições

Matriz completa e evidência exigida por transição: [project-state-guide §4](project-state-guide.md#4-transições). Casos especiais:

| Caso | Tratamento |
|---|---|
| Avaliação bloqueada por dependência futura | Itens `BLOCKED` com o momento; veredito `APROVADA_PARCIALMENTE`; `pendingValidations` preenchido; integração intermediária autorizada; `AWAITING_CROSS_FEATURE` |
| Integração intermediária | Autorizada pelo PRD para fechar XAC depois; não é aprovação integral |
| Reavaliação após mudança de comportamento | `AWAITING_INTEGRATION → AWAITING_EVALUATION` com novo candidato |
| Regressão em feature concluída | `COMPLETED → IN_PROGRESS --reason`; correção; nova avaliação; relatórios antigos intactos |
| Impedimento | `state.mjs block`; volta com `state.mjs unblock` |

## 16. Handoffs

| Tipo | De → para | Onde | Template |
|---|---|---|---|
| Implementação | Implementador → avaliador | `docs/features/<F>-*/handoffs/HO-<F>-NNN-implementation.md` | [handoff-template](../templates/handoff-template.md) |
| Avaliação | Avaliador → implementador/integrador | `…/HO-<F>-NNN-evaluation.md` (o relatório já cobre o essencial) | idem |
| Integração | Integrador → próximas features | `docs/features/<F>-*/handoff.md` (PRD §28) | [feature-handoff-template](../templates/feature-handoff-template.md) |
| Interrupção | Agente atual → sessão de retomada | `…/HO-<F>-NNN-interruption.md` | [handoff-template](../templates/handoff-template.md) |
| Impedimento | Agente atual → mantenedor/coordenador | `…/HO-<F>-NNN-blocker.md` + entrada em `blockers` | idem |

Atividades fora de uma feature usam `docs/handoffs/HO-<AAAAMMDD>-<tipo>-<slug>.md`. O handoff é objetivo, cita arquivos e evidências em vez de repetir conteúdo, e **nunca** substitui a avaliação. Handoffs são acrescentados (novo arquivo ou seção datada), não reescritos.

## 17. Retomada de sessões

Procedimento: [session-resume.md](../agents/session-resume.md). Essência: AGENTS.md → estado → atividade → branch e commit → `git status` (alterações não commitadas) → último handoff → spec/plano/contrato → tarefas feitas e pendentes (commits, checkpoints) → resultados anteriores → **conferir o declarado contra o Git e os artefatos** → próxima ação → retomar. Divergência entre handoff e repositório é registrada; alteração não compreendida **não** é sobrescrita (`git stash` só com registro, nunca `reset --hard`).

## 18. Relatórios de avaliação

| Item | Regra |
|---|---|
| Local | `docs/features/<pasta>/evaluations/EVAL-<F>-NNN-<AAAAMMDD>.md` ([features/README §6](../features/README.md#6-relatórios-de-avaliação-handoff-e-estado)) |
| Evidências | `docs/features/<pasta>/evaluations/evidence/EVAL-<F>-NNN/` |
| Identificador | `NNN` sequencial por feature, nunca reutilizado; o maior é o mais recente |
| Colisão | Só um avaliador por candidato (estado `IN_EVALUATION` registra quem começou); o validador reprova `NNN` duplicado, e o segundo avaliador renumera **antes** do commit |
| Metadados obrigatórios | front matter do [template](../templates/evaluation-report-template.md): `evaluationId`, `feature`, `evaluatedAt`, `evaluatedCommit`, `evaluatedBranch`, `contractVersion`, `agentTool`, `agentModel`, `independentContext`, `verdict` (+ `evaluatorSession`, `previousEvaluation`, `moment`) |
| Metadado indisponível | Escrever `indisponível` **não** é aceito: sem ferramenta, modelo ou confirmação de contexto independente o relatório não sustenta aprovação (validador) |
| Vereditos por item | `PASS` (executado, resultado integralmente esperado, evidência) · `FAIL` (executado, diverge) · `BLOCKED` (não executável: dependência, ambiente, pendência) · `NOT_RUN` (não executado). Só PASS aprova |
| Veredito final | `APROVADA` (todos os itens PASS, inclusive `Comp`) · `APROVADA_PARCIALMENTE` (nenhum FAIL; pendências só por momento futuro, com motivo; estado intermediário) · `REPROVADA` (qualquer FAIL) ([features/README §4.2](../features/README.md#42-veredito-da-avaliação)) |
| Itens complementares | Marcados `(Comp)` no contrato: não vêm do brief, mas precisam de PASS como os demais. Avaliação de checkpoint reexecuta o contrato inteiro. Não existe dispensa de critério |

Três tipos de relatório **não se confundem**: relatórios automáticos de teste (JUnit, cobertura), execuções dos gates (`artifacts/quality-gates/`, fora do Git, artefato da CI) e relatórios formais de avaliação (`EVAL-*`, versionados). A imutabilidade obrigatória vale para os formais e suas evidências.

## 19. Imutabilidade

Regras: cada avaliação gera arquivo novo; o arquivo é versionado; depois de commitado não é editado, removido nem renomeado; relatório reprovado fica no histórico; nova avaliação não substitui fisicamente a anterior; correção documental = novo artefato; o estado aponta o mais recente.

**Verificação automática** (GATE-15): [`check-report-immutability.mjs`](../../scripts/governance/check-report-immutability.mjs) percorre **todos os commits** alcançáveis pelo HEAD (não só o diff do PR) e reprova modificação, remoção, troca de tipo, renomeação (vista como remoção + criação) e recriação de `EVAL-*.md` e de `evidence/**`; confere que o conteúdo no HEAD é o do commit de criação (pega alteração escondida em merge) e que a árvore de trabalho não altera arquivo commitado. Criar relatório novo sempre passa. Não altera arquivos.

**Limites (declarados):**

- Proteção **detectiva**, não preventiva: quem reescreve o histórico (force push, rebase de branch publicada) remove a prova junto. A defesa contra isso é a proteção da `main` no GitHub (BLK-003) e a regra de não reescrever histórico.
- Clone raso não tem o histórico: o gate retorna `BLOCKED` (código 3), nunca PASS. A CI usa `fetch-depth: 0`.
- Não detecta um relatório **novo** que copie conteúdo antigo; isso é responsabilidade do avaliador e da revisão.
- Não prova independência de contexto; só que o arquivo não mudou.

## 20. Controle de alterações

Vale para requisitos, arquitetura, ADRs, PRD, specs, planos, contratos, Provides/Consumes, grafo de dependências e waves. O processo base é o do [features/README §7](../features/README.md#7-gestão-de-alterações); o registro usa o [change-record-template](../templates/change-record-template.md) em `docs/changes/CHG-NNN-<slug>.md`, num commit próprio `docs(<escopo>): …`.

| Campo | Conteúdo |
|---|---|
| Motivação | Erro, inconsistência, brief lido, ADR alterado |
| Artefatos afetados e versões | `F04/contract.md 0.1.0 → 0.2.0` |
| Requisitos relacionados | IDs |
| Impactos | Features, Provides/Consumes, waves |
| Compatibilidade | Aditiva ou incompatível |
| Testes e critérios alterados | Itens criados, alterados, **retirados** (nunca apagados) |
| Reavaliação necessária | Quais features e itens |
| Aprovação | Correção de texto: integrador · mudança de comportamento, contrato, PRD, ADR ou wave: **mantenedor humano** |

- **Proibido** alterar contrato depois de uma reprovação para fazer a feature passar.
- Relatórios antigos continuam válidos **para a versão do contrato que registram**; o próximo relatório registra a versão nova.
- O validador compara o relatório com o contrato **atual**: depois de uma mudança de contrato, uma feature já aprovada passa a acusar itens novos não avaliados até uma nova avaliação. Isso é intencional.

## 21. Impedimentos

| Campo | Conteúdo |
|---|---|
| `id` | `BLK-NNN`, único no arquivo |
| Escopo | Na entrada da feature (`features[].blockers`) ou do projeto (`blockers`, com `affects`) |
| `category` | `DEPENDENCY_UNAVAILABLE`, `DOCUMENT_INCONSISTENCY`, `INFRASTRUCTURE_FAILURE`, `TEST_FAILURE`, `EVALUATION_FAILURE`, `INTEGRATION_CONFLICT`, `TOOL_LIMITATION`, `MISSING_AUTHORIZATION`, `ARCHITECTURE_DECISION_PENDING`, `MISSING_SOURCE_DOCUMENT` |
| `description`, `impact`, `affects` | O que, consequência, features afetadas |
| `evidence`, `attempts` | Arquivos/links e o que já foi tentado |
| `action`, `owner` | Ação necessária e responsável (`HUMAN`, `COORDINATOR`, `IMPLEMENTER`, `EVALUATOR`, `INTEGRATOR`) |
| `critical` | `true` impede `READY`/`IN_PROGRESS` das features afetadas |
| `status` | `OPEN` ou `RESOLVED` (com `resolution`) |

Impedimento real × tarefa comum: teste falhando, bug ou refatoração dentro do escopo do implementador **é trabalho**, não `BLOCKED`. Impedimento é o que o agente não pode resolver sozinho dentro das regras. Não avançar ignorando impedimento que compromete requisito obrigatório.

## 22. Evidências

| Afirmação | Evidência aceita |
|---|---|
| "Os gates passam" | `summary.json` da execução no commit (CI do push/PR, artefato `quality-gates-*`) |
| "O item CT-X passou" | Linha do relatório EVAL com evidência em `evidence/EVAL-…/` gerada pelo avaliador |
| "A feature foi integrada" | PR merged + commit de merge ancestral da `main` (validador confere a ancestralidade) |
| "As features foram paralelas" | JSON do `check-parallelism.mjs` sobre os PRs reais |
| "A avaliação foi independente" | Metadados do relatório (ferramenta, modelo, sessão, `independentContext: yes`) + revisão do integrador/mantenedor |

Nenhuma evidência de outra sessão é reaproveitada como nova; nenhum resultado esperado é copiado como observado.

## 23. Quality gates

| Nível | Comando | Quando | Exige |
|---|---|---|---|
| Desenvolvimento | `./scripts/gates.sh` (GATE-01..17; GATE-16/17 desde a W3) | Antes de pedir avaliação, abrir PR e integrar; CI em todo push e PR | Testes, build, ambiente, higiene **e** GATE-15 |
| Estado atual | `validate-state.mjs` (dentro do GATE-15) | Sempre | Coerência do que está declarado: feature planejada sem relatório passa; aprovada sem evidência reprova |
| Entrega final | `validate-state.mjs --final --summary` | Só na homologação (HML) | Todas `COMPLETED`, relatórios mais recentes `APROVADA`, checkpoints `PASSED`, evidência de paralelismo, nenhum impedimento aberto |

O GATE-15 roda nos perfis `full` e `fast`, só com Node e Git, e executa: os testes dos mecanismos (`node --test tests/governance/*.test.mjs`), o validador de estado e a verificação de imutabilidade. Validação documental **não** substitui teste de software: ela complementa os GATE-01..14, que continuam iguais. A validação final **não** é condição dos gates de desenvolvimento.

## 24. Segurança

- Nada de segredo versionado (GATE-14); `.env` local por worktree.
- Evidências e relatórios sem número de cartão completo, senha ou token; o `http-burst.mjs` mascara cartões.
- `check-parallelism.mjs` consulta só `api.github.com` (repositório público, sem credencial).
- Operações destrutivas (apagar volume, branch, worktree alheia, força no Git) só com autorização humana explícita.
- Agentes não alteram configurações de segurança do repositório nem permissões no GitHub.

## 25. Limitações

| Limitação | Efeito | Mitigação |
|---|---|---|
| Independência de contexto não é verificável por script | Um relatório pode declarar `independentContext: yes` falsamente | Metadados obrigatórios + revisão do integrador + sessão do avaliador registrada |
| Imutabilidade detectiva | Reescrita de histórico apaga a prova | Proteção da `main` (BLK-003, pendente) |
| Integração ao GitHub não é verificada pelo validador | `pullRequest` merged é conferido pelo integrador, não pelo script | `integratedCommit` precisa ser ancestral do HEAD (verificado) |
| Documentos anteriores ao brief | Podem restar notas históricas desatualizadas | O brief prevalece (CHG-002) |
| `IN_EVALUATION` é local | Só aparece no Git se o avaliador publicar um commit de início | Opcional; colisão de `NNN` é reprovada pelo validador |

## 26. Responsabilidades humanas

O mantenedor humano: atribui atividades e papéis; aceita ou rejeita ADRs (BLK-002); fornece o brief (BLK-001); aprova mudanças de contrato, PRD, arquitetura e waves; resolve ambiguidades e impedimentos de autorização; configura a proteção da `main` (BLK-003); autoriza integração e operações destrutivas; revisa a independência das avaliações; aprova a homologação final.
