# AGENTS.md — Catraca

> **Porta de entrada de qualquer agente** (Claude Code, Codex, Gemini CLI, Cursor ou outro). Este arquivo é a fonte canônica das instruções; ele **não substitui** o brief, os requisitos, o PRD nem os contratos, e perde para eles em caso de conflito (§4). Procedimentos detalhados: [docs/development/agent-governance.md](docs/development/agent-governance.md). Estado real do projeto: [project-state.json](project-state.json).

## 1. Visão geral

Catraca é uma plataforma de venda de ingressos para pequenos eventos: vitrine web, API de parceiros, pagamento assíncrono por gateway **simulado**, check-in de uso único, cancelamento com estornos e painel de indicadores. A tentativa anterior falhou na **integração** (overselling, check-in em evento cancelado, estorno contado como receita, agentes avaliando o próprio trabalho). Esta reconstrução usa Spec-Driven Development, Harness Engineering, waves, avaliação independente e integração por PR.

**Situação em 2026-12-09:** FND e F01–F07 integradas na `main` por PR, cada uma com relatório de avaliação independente mais recente **APROVADA** e estado `COMPLETED` ([project-state.json](project-state.json) é a fonte da situação atual). Validação integrada cross-feature [XFV-001](docs/validation/cross-feature/evaluation-001.md) aprovada. Homologação independente mais recente: [EVAL-HML-004](docs/features/HML-homologation/evaluations/EVAL-HML-004-20261209.md) na `main` `886db84` (clone limpo, Linux): **18/18 passos do fluxo oficial do brief PASS** e gates 17/17; o contrato HML segue **reprovado** por itens de governança (CT-HML-001, 003, 008 FAIL; CT-HML-002 BLOCKED), então o checkpoint HML continua `FAILED` (agora apontando o EVAL-HML-004) e o IC-W4 continua `FAILED` como registro histórico da W4. **Paralelismo:** a W4 original foi sequencial; a wave W7 ([CHG-012](docs/changes/CHG-012-parallel-wave-w7.md), 2026-12-08) executou **F04 ∥ F05** (as duas features da W4 do PRD; a F06/W5 não fez parte) com trabalho real e comprovou o paralelismo ([parallel-wave-07.md](docs/development/parallel-wave-07.md)); BLK-006 resolvido. PRs da W7: [#45](https://github.com/igorblopes/desafio-catraca/pull/45) (CHG-012), [#46](https://github.com/igorblopes/desafio-catraca/pull/46) (F04, EVAL-F04-003), [#47](https://github.com/igorblopes/desafio-catraca/pull/47) (F05, EVAL-F05-003), [#48](https://github.com/igorblopes/desafio-catraca/pull/48) (registro e avaliação da wave), [#49](https://github.com/igorblopes/desafio-catraca/pull/49) (correção da corrida de foco do CT-F05-013; relatório mais recente da F05: [EVAL-F05-004](docs/features/F05-check-in/evaluations/EVAL-F05-004-20261208.md)). **Em aberto (contrato HML, não o brief):** divergências D-1 (contrato HML ainda cita `wave-3-done`) e D-2 (CHG-012 mantém IC-W4 `FAILED`, `validate-state --final` exige `PASSED`) do EVAL-HML-004, evidência citada inexistente no EVAL-F04-002 ([CHG-011](docs/changes/CHG-011-f04-missing-gates-console-evidence.md), proposto), CT-HML-002 bloqueado, proteção da `main` (BLK-003). Brief em [docs/brief.md](docs/brief.md); onde um documento divergir do brief, **vale o brief**. ADR-001..012 aceitos. Nenhuma feature nova começa sem atribuição explícita do mantenedor.

## 2. Objetivos do Catraca

- Nunca vender acima da lotação, inclusive com compras simultâneas pelos dois canais.
- Check-in só de ingresso válido, de evento ativo, uma única vez.
- Cancelamento irreversível, com estornos que não contam como receita.
- Ambiente reproduzível por um comando a partir de clone limpo (Docker, Git, Node.js LTS).

## 3. Princípios de desenvolvimento

1. O **repositório** é a memória: o que não está commitado não existe para a próxima sessão.
2. Spec → plano → contrato → código → testes → gates → **avaliação independente** → PR → estado.
3. **Declarado ≠ comprovado.** Só artefato verificável (relatório, commit, PR, saída de gate) comprova algo ([governança §2](docs/development/agent-governance.md#2-princípios)).
4. Regras de negócio são garantidas no banco e no serviço, nunca só na interface.
5. Mecanismos simples, versionados e verificáveis; nada de plataforma de orquestração.

## 4. Hierarquia das fontes de verdade

| Ordem | Fonte | Onde |
|---|---|---|
| 1 | Brief original e critérios de aceite oficiais | [docs/brief.md](docs/brief.md) (não editar) |
| 2 | Requisitos consolidados | [docs/requirements.md](docs/requirements.md) |
| 3 | Decisões arquiteturais aprovadas | [docs/adrs/](docs/adrs/README.md) (ADR-001..012 `Accepted`, [CHG-001](docs/changes/CHG-001-accept-adrs.md)), [docs/architecture.md](docs/architecture.md) (planejada); o que existe de fato: [as-built.md](docs/architecture/as-built.md) |
| 4 | PRD | [docs/PRD.md](docs/PRD.md) |
| 5 | Specs, planos e contratos | [docs/features/](docs/features/README.md) |
| 6 | Governança e convenções | este arquivo, [agent-governance.md](docs/development/agent-governance.md), [conventions.md](docs/development/conventions.md), [git-workflow.md](docs/development/git-workflow.md) |
| 7 | Recomendações complementares | relatórios dos passos, handoffs |

Divergência entre fontes: **não resolva em silêncio**. Registre (artefatos, impacto, proposta) e siga a [gestão de alterações](docs/development/agent-governance.md#20-controle-de-alterações). Fonte ausente: registre o impedimento; **nunca invente** o conteúdo.

## 5. Stack tecnológica

Java 21 + Spring Boot 4.1.3 (JDBC, Flyway, Actuator, Maven Wrapper) · PostgreSQL 17.12 · React 19.3 + TypeScript 7.0.2 + Vite 8.4 (oxlint) · Nginx · Docker Compose v2 · JUnit, ArchUnit, Vitest + RTL, Playwright. Java, Maven, PostgreSQL e navegadores rodam **em containers**; no host bastam Docker, Git, Node.js LTS e Bash. Versões reais: [as-built §4](docs/architecture/as-built.md#4-stack-efetivamente-utilizada); decisão: [ADR-002](docs/adrs/ADR-002-technology-stack.md).

## 6. Arquitetura

Monólito modular ([ADR-001](docs/adrs/ADR-001-architecture-style.md)): módulos `identity`, `events`, `tickets`, `payments`, `partnerapi`, `checkin`, `cancellation`, `dashboard` + `shared`, cada um com `api/` (único pacote visível a outros), `application/`, `domain/`, `persistence/`, `web/`. Arquitetura implementada (módulos, dependências reais, protocolos de lock, gateway, segurança): [as-built.md](docs/architecture/as-built.md). Mapa planejado e fronteiras: [architecture.md §10](docs/architecture.md#10-organização-dos-módulos), [conventions.md §5](docs/development/conventions.md#5-módulos-do-backend), [integration-contracts.md](docs/architecture/integration-contracts.md).

## 7. Estrutura do repositório

```text
AGENTS.md  CLAUDE.md  project-state.json  README.md  package.json
backend/        Spring Boot (src/main/java/br/com/catraca/<módulo>)
frontend/       React + Vite
scripts/        up, down, status, logs, seed, reset, db-sql, gates + governance/ (estado, imutabilidade, paralelismo)
tests/          infrastructure/, concurrency/, e2e/, governance/
docs/           brief, requirements, architecture(+/ com as-built.md), adrs/, PRD, product/, features/<F>/{spec,plan,contract,evaluations/,handoffs/}, validation/, operations/, changes/, handoffs/, templates/, agents/, development/
```

## 8. Mapa dos artefatos

| Preciso de… | Arquivo |
|---|---|
| Estado das features, relatórios mais recentes, impedimentos | [project-state.json](project-state.json) · [guia](docs/development/project-state-guide.md) |
| Features, waves, dependências | [docs/features/README.md](docs/features/README.md), [PRD §13, §21–§24](docs/PRD.md#13-visão-geral-das-features), [dependency-graph](docs/product/dependency-graph.md) |
| Spec / plano / contrato da feature X | `docs/features/<X>-*/spec.md`, `plan.md`, `contract.md` |
| Critérios cross-feature e momento de validação | [PRD §26](docs/PRD.md#26-critérios-de-aceite-cross-feature), [contract-traceability](docs/product/contract-traceability.md) |
| DoR / DoD | [PRD §30](docs/PRD.md#30-definition-of-ready), [PRD §31](docs/PRD.md#31-definition-of-done) |
| Procedimentos de teste dos contratos | [shared-test-procedures.md](docs/features/shared-test-procedures.md) |
| Protocolos de cada papel | [docs/agents/](docs/agents/) (implementer, evaluator, integrator, correction, session-resume) |
| Templates (relatório, handoff, pedido de avaliação, alteração) | [docs/templates/](docs/templates/) |
| Ambiente, testes e gates | [local-environment](docs/development/local-environment.md), [testing-guide](docs/development/testing-guide.md), [quality-gates](docs/development/quality-gates.md) |
| Arquitetura implementada, invariantes e mecanismos | [docs/architecture/as-built.md](docs/architecture/as-built.md), [ADRs](docs/adrs/README.md) |
| Validação integrada e consolidação | [docs/validation/](docs/validation/) (XFV-001, consolidação do Passo 19 e handoff para o Passo 20) |
| Uso de cada feature no produto (rotas internas, telas) | [docs/operations/feature-guide.md](docs/operations/feature-guide.md) |
| Alterações aprovadas ou propostas (CHG) | [docs/changes/](docs/changes/) |

## 9. Comandos operacionais

Rode de qualquer pasta do clone/worktree. No Windows, use WSL 2 ou Git Bash. Todos aceitam `--help`.

| Operação | Comando | Observação |
|---|---|---|
| Subir ambiente | `./scripts/up.sh` (`npm run up`) | 0 = READY; imprime URLs |
| Derrubar ambiente | `./scripts/down.sh` (`npm run down`) | preserva dados; `./scripts/reset.sh --yes` apaga o volume |
| Estado do ambiente | `./scripts/status.sh` | 0 = READY |
| Logs | `./scripts/logs.sh [-f] [db\|api\|web]` | |
| Saúde do produto | `curl http://localhost:8080/api/health` | `{"status":"UP"}` |
| Seed | `./scripts/seed.sh` | idempotente; roda também em toda subida: Organizador A/B, Participante, Parceiro Demo ([README §5](README.md#5-credenciais-de-demonstração)) |
| SQL no banco do ambiente | `./scripts/db-sql.sh "<SQL>"` | leitura e fixtures de avaliação |
| **Quality gates (oficial)** | `./scripts/gates.sh` (`npm run gates`) | GATE-01..17; obrigatório antes de pedir avaliação, abrir PR e integrar |
| Gates rápidos | `./scripts/gates.sh --profile fast` | só feedback; **não substitui** o completo |
| Gates por grupo | `npm run gates -- --only=G2,G3` | G1–G7 do ADR-011; resultado parcial |
| Validar o estado | `node scripts/governance/validate-state.mjs --summary` | 0 = consistente |
| Mudar o estado | `node scripts/governance/state.mjs <comando>` | [guia](docs/development/project-state-guide.md#5-como-atualizar) |
| Imutabilidade dos relatórios | `node scripts/governance/check-report-immutability.mjs` | precisa de histórico completo |
| Comprovar paralelismo | `node scripts/governance/check-parallelism.mjs --github igorblopes/desafio-catraca --pr F04=46 --pr F05=47` | W7: comprovado ([parallel-wave-07.md](docs/development/parallel-wave-07.md)); W4 (`--pr F04=18 --pr F05=21`): não comprovado |
| Concorrência oficial (passo 15 do brief) | `npm run eval:concurrency` | com o ambiente no ar; duas rodadas em eventos novos |
| Estado Git | `git status`, `git branch --show-current`, `git log -5 --oneline` | |

- **Ambiente isolado / porta:** `CATRACA_ENV=<id> CATRACA_HTTP_PORT=<porta> ./scripts/up.sh` (ou `.env` não versionado na worktree). Gates não precisam de configuração: projetos, imagens e portas são aleatórios por execução.
- **Testes específicos:** [testing-guide §23](docs/development/testing-guide.md#23-diagnóstico).
- **Evidências e diagnóstico:** `reports/latest/` (cópia da última execução) e `artifacts/quality-gates/<execução>/summary.txt` aponta o log de cada gate; ambiente: [local-environment §18](docs/development/local-environment.md#18-diagnóstico-de-falhas).
- Códigos de saída dos gates: 0 aprovado · 1 falha · 2 uso · 3 impedimento · 130 interrompido.

## 10. Regras de negócio e invariantes críticos

Fonte: [requirements.md §13](docs/requirements.md) (INV-001..015). Nenhuma mudança pode violar:

| Garantia | Invariantes | Como se mantém |
|---|---|---|
| **Sem overselling** (inclusive concorrente, nos dois canais) | INV-001 | lock na linha do evento + contagem na mesma transação ([ADR-004](docs/adrs/ADR-004-concurrency-control.md)) |
| **Reserva imediata de vaga**: `pending` e `confirmed` ocupam vaga | INV-002, INV-003 | ocupação derivada de `tickets` |
| **Preço histórico** preservado | INV-008 | preço gravado no ingresso |
| **Resposta tardia** do gateway não reativa `cancelled`/`refunded` | INV-007 | UPDATE condicional por estado ([ADR-006](docs/adrs/ADR-006-state-machine.md)) |
| **Cancelamento irreversível**; evento cancelado: 0 vagas, sem compra, sem edição | INV-004..006 | `EventCancellation` único ([ADR-007](docs/adrs/ADR-007-event-cancellation.md)) |
| **Ingresso usado uma única vez**; check-in só de `confirmed` do evento, evento ativo | INV-009, INV-010, INV-015 | `TicketLifecycle.markCheckedIn` condicional |
| **Isolamento** entre organizadores e entre participantes | INV-011, INV-014 | posse verificada no serviço ([ADR-008](docs/adrs/ADR-008-security.md)) |
| **Indicadores consistentes**: receita só de `confirmed` | INV-012 | consulta derivada ([ADR-010](docs/adrs/ADR-010-dashboard-consistency.md)) |
| **Mesma operação de compra** para vitrine e API | INV-013 | `PurchaseService` único; `partnerapi` é só adaptador |

Do brief: confirmação do cartão `0001` em até 5 s; check-in e painel na **mesma** página de gestão do evento; a interface mostra os rótulos (pendente, confirmado, recusado, cancelado, estornado). Status de ingresso são literais da API: `pending`, `confirmed`, `declined`, `cancelled`, `refunded`. O contrato da API de parceiros é **fixo** ([F04 spec §20](docs/features/F04-partner-api/spec.md#20-contratos-http)).

## 11. Restrições arquiteturais

### 11.1 Fronteiras de módulo

- Um módulo só chama o pacote `api` (ou `api.spi`) de outro; nunca `persistence`/`domain` alheios. `web` não acessa `persistence`; JDBC só em `persistence` (ArchUnit, GATE-05).
- Única escrita em `tickets`: `TicketLifecycle`. Única passagem de evento para `cancelled`: `EventCancellation`. Lock de `events` só por `EventLocks` (varredura do SQL no GATE-05).
- Dinheiro em centavos (`Money`), nunca ponto flutuante; "agora" de domínio vem do bean `Clock`.

### 11.2 Contratos compartilhados (só aditivos)

- `EventLocks`, `OccupancyQuery`, `EventCancellation`, `TicketLifecycle`, `TicketQueries`, `CurrentActor`, `PartnerAuthenticator` e o esquema base são da fundação ([spec §19](docs/features/FND-foundation/spec.md#19-interfaces-de-integração)). Mudanças são **só aditivas**, registradas no handoff; após W3 ficam congelados.
- `SecurityConfiguration` (`identity.web`) é fechada na FND por prefixo de rota; features não a editam. (Histórico, já cumprido na W1: a F01 substituiu as implementações provisórias `DenyAll*` e `NoUsersYetConfiguration`, que não existem mais no código; só aparecem citadas em javadoc.)
- Migrations por faixa: FND `V1_0NN`, F01 `V1_1NN`, demais `V<n>_*`. Migration integrada à `main` nunca é editada.

## 12. Convenções de desenvolvimento

[conventions.md](docs/development/conventions.md): código em inglês, documentação em português; dependências com versão exata; nenhuma credencial versionada. Testes: nomes `*Test`, `*IT`, `*.test.tsx`, `specs/*.spec.ts`, com o ID `CT-*` no nome quando cobrem item de contrato ([testing-guide §5](docs/development/testing-guide.md#5-convenções)).

## 13. Convenções de versionamento

[git-workflow.md](docs/development/git-workflow.md): branches `feature/<ID>-<slug>`, `fix/<ID>-<slug>`, `chore/…`, `docs/…`; Conventional Commits em inglês (`feat(F01): …`); PR com o [template](.github/pull_request_template.md); **merge commit, sem squash nem rebase-merge**; nada de reescrever histórico publicado nem alterar datas de commit.

### 13.1 Branches e worktrees

Uma branch por atividade a partir da `main`; implementação e avaliação em **worktrees separadas** (`git worktree add -b feature/<ID>-<slug> ../catraca-<id> main`; avaliador: `git worktree add --detach ../catraca-eval-<id> origin/feature/<ID>-<slug>`). Cada worktree usa `CATRACA_ENV` e porta próprios ([git-workflow §8](docs/development/git-workflow.md#8-desenvolvimento-paralelo-com-git-worktrees)).

## 14. Fluxo de implementação

Papel **implementador** — [docs/agents/implementer.md](docs/agents/implementer.md). Resumo: inicialização (§24) → DoR e dependências conferidas no estado → branch/worktree `feature/<ID>-<slug>` → spec, plano, contrato → tarefas do plano com testes → `./scripts/gates.sh` = 0 → commit candidato → handoff de implementação → `state.mjs transition <F> AWAITING_EVALUATION --candidate <sha> --gates-evidence <ref>` → encerra. Validações próprias são **do implementador**, nunca avaliação.

## 15. Fluxo de avaliação

Papel **avaliador** — [docs/agents/evaluator.md](docs/agents/evaluator.md). Obrigatório: **sessão nova ou subagente com contexto vazio**, separado do implementador (mesmo modelo é permitido; trocar de papel na mesma sessão não é). Entrada: [pacote de avaliação](docs/templates/evaluation-request-template.md) (feature, branch, commit, contrato). Executa o contrato no commit exato, registra evidências e produz um relatório **novo** `docs/features/<F>-*/evaluations/EVAL-<F>-NNN-<AAAAMMDD>.md` pelo [template](docs/templates/evaluation-report-template.md). Vereditos por item: PASS, FAIL, BLOCKED, NOT_RUN — só PASS aprova. **Não corrige código, não altera contrato, não edita relatório commitado.**

### 15.1 Imutabilidade dos relatórios

Cada avaliação cria um arquivo **novo**; relatório e evidências commitados nunca são editados, removidos nem renomeados (GATE-15 verifica todo o histórico). Correção documental = novo artefato ([governança §19](docs/development/agent-governance.md#19-imutabilidade)).

## 16. Fluxo de correção

[docs/agents/correction.md](docs/agents/correction.md): relatório reprovado permanece → `CHANGES_REQUIRED` → correção + teste de regressão → gates → novo candidato → **nova** avaliação de **todos** os itens do contrato → novo relatório. Falha que persiste após duas rodadas vira impedimento para revisão humana.

## 17. Fluxo de integração

[docs/agents/integrator.md](docs/agents/integrator.md): só integra com relatório mais recente aprovado (ou aprovado parcialmente por dependência futura), commit avaliado = commit candidato, e nada além de relatório/estado/handoff depois dele. Merge commit na `main`, gates na `main`, handoff de integração, estado atualizado. O relatório continua apontando o commit **avaliado**, nunca o de merge.

## 18. Desenvolvimento paralelo

W4 (F04 ∥ F05, PRs [#18](https://github.com/igorblopes/desafio-catraca/pull/18) e [#21](https://github.com/igorblopes/desafio-catraca/pull/21)) é a wave paralela planejada ([PRD §24](docs/PRD.md#24-estratégia-de-paralelização), [governança §11](docs/development/agent-governance.md#11-desenvolvimento-paralelo)): mesmo commit de partida (`wave-3-done`), worktrees e sessões próprias, commits reais ao longo do trabalho, avaliações e PRs próprios. Comprovação: `check-parallelism.mjs` sobre a lista real de commits dos PRs. **Proibido** commit vazio, data alterada ou branch fictícia. **Situação:** a W4 foi integrada, mas o paralelismo **não** foi comprovado (a F05 começou depois da integração da F04). A wave **W7** ([CHG-012](docs/changes/CHG-012-parallel-wave-w7.md), supersede o CHG-009) reexecutou F04 ∥ F05 com trabalho real a partir de `wave-7-start` (`ce01cfc`): PRs [#46](https://github.com/igorblopes/desafio-catraca/pull/46) e [#47](https://github.com/igorblopes/desafio-catraca/pull/47) sobrepostos, comprovados por `check-parallelism.mjs` e pela avaliação [wave-07-evaluation-001](docs/development/evaluations/wave-07-evaluation-001.md); BLK-006 resolvido. A W7 paralelizou só F04 e F05 (ambas da W4 do PRD), com sobreposição real de 21:45Z a 22:28Z de 2026-12-08, por uma única sessão alternando as duas worktrees (D-3 do EVAL-HML-004). Lição: numa wave paralela, nenhum PR é integrado antes de todas as branches terem o primeiro commit publicado.

## 19. Arquivo de estado

[project-state.json](project-state.json) é o estado consolidado (status e relatório mais recente de cada feature). Estados (equivalência com os nomes do PRD §31.1 no [guia §3](docs/development/project-state-guide.md#3-máquina-de-estados)): `PLANNED`, `READY`, `IN_PROGRESS`, `AWAITING_EVALUATION`, `IN_EVALUATION`, `CHANGES_REQUIRED`, `AWAITING_INTEGRATION`, `AWAITING_CROSS_FEATURE`, `COMPLETED`, `BLOCKED` ([máquina de estados](docs/development/project-state-guide.md#3-máquina-de-estados)). Mude-o **só** pelo `state.mjs` e **só a entrada da sua feature**; o validador recusa estado sem evidência. Nunca sobrescreva o arquivo inteiro com uma cópia antiga.

## 20. Handoffs

Toda sessão termina com handoff em arquivo ([template](docs/templates/handoff-template.md)): `docs/features/<F>-*/handoffs/HO-<F>-NNN-<tipo>.md` (implementação, avaliação, interrupção, impedimento). Após o merge, o handoff de integração da feature usa o [feature-handoff-template](docs/templates/feature-handoff-template.md) em `docs/features/<F>-*/handoff.md`. Handoff nunca substitui avaliação.

## 21. Tratamento de impedimentos

Impedimento real (dependência ausente, decisão pendente, infraestrutura, autorização, inconsistência documental) → registre no estado (`state.mjs block …`, ou no `blockers` do projeto) com evidência, tentativas, ação e responsável, e **pare** a parte afetada. Teste falhando dentro do seu escopo **não** é impedimento: é trabalho. Nunca contorne um impedimento que compromete requisito obrigatório.

## 22. Segurança

Nunca versionar `.env`, chaves, tokens ou senhas reais (GATE-14). Logs e evidências sem número de cartão completo nem credenciais. Ambientes de teste só com dados de teste; nada de dados de teste no banco de desenvolvimento. Não exponha informações pessoais em requisições a serviços externos.

## 23. Proibições explícitas

- Implementar fora do escopo da atividade atribuída, ou começar feature/wave futura por ter "capacidade ociosa".
- Duplicar regra de negócio que já existe em outro módulo; contornar `PurchaseService`, `TicketLifecycle`, `EventLocks`, `EventCancellation`.
- Alterar contrato compartilhado, PRD, spec ou contrato sem a gestão de alterações; **reduzir critério de aceite**.
- Declarar sucesso sem evidência; inventar resultados, comandos, hashes, URLs de PR ou relatórios.
- **Avaliar formalmente a própria implementação**; editar, remover ou renomear relatório commitado.
- Modificar trabalho de outro agente sem autorização; editar a entrada de outra feature no estado.
- Comandos Git destrutivos: `push --force`, `reset --hard` em branch publicada, `rebase` de branch publicada, `filter-branch`, apagar branch alheia, alterar datas (`GIT_*_DATE`, `--date`).
- Desabilitar/ignorar testes ou gates, `|| true` em verificação obrigatória, `allowEmptyShould`.

## 24. Início e encerramento de uma sessão

**Ao iniciar** ([governança §5](docs/development/agent-governance.md#5-inicialização-de-sessões)): (1) identifique seu papel; (2) leia este arquivo; (3) `node scripts/governance/validate-state.mjs --summary`; (4) identifique a atividade atribuída pelo mantenedor/coordenador e a wave; (5) `git status`, `git branch --show-current`, `git rev-parse HEAD`; (6) leia só os artefatos da atividade ([estratégia de contexto](docs/development/agent-governance.md#6-estratégia-de-contexto)); (7) confira dependências e impedimentos; (8) apresente o resumo de início (papel, atividade, wave, branch, commit, documentos, dependências, impedimentos, escopo autorizado) e só então execute.

**Ao encerrar:** árvore limpa ou alterações explicadas; gates executados quando houve código; estado atualizado **somente com evidência** (`validate-state.mjs` = 0); handoff commitado; impedimentos registrados; nada declarado além do que foi comprovado.
