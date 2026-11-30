# Revisão independente da documentação consolidada — DOC-REVIEW-001 (Passo 19.2)

> Revisão técnica da documentação produzida pela consolidação do Passo 19, feita por um revisor que **não** participou da consolidação. Compara o que os documentos afirmam com o código, os scripts, as configurações, o histórico Git e os relatórios commitados. **Não** é a auditoria formal do Passo 20 nem homologação, e **nenhum** documento, código, contrato, ADR, relatório ou estado foi alterado por esta revisão: o único artefato novo é este arquivo.

## 1. Identificação

| Campo | Valor |
|---|---|
| ID | DOC-REVIEW-001 |
| Data (UTC) | 2026-11-30 |
| Documentação revisada | branch `docs/consolidation` @ `35443f389256a22d1a4c766ec386d03ea2f15cf7` (8 commits só de Markdown, base `9158041`), **já integrada** na `main` pelo PR [#34](https://github.com/igorblopes/desafio-catraca/pull/34), merge `303ed11d1158dd9b3e4295ef6bce3cf56f643226` |
| Árvore revisada | `303ed11` e `35443f3` têm a mesma árvore (`bcfe83bc662b`): o que está na `main` é exatamente o que a consolidação produziu |
| Código analisado | `main` @ `303ed11`. Código de produção idêntico ao de `a8c3c0f` (baseline da XFV-001): `git diff a8c3c0f 303ed11 -- . ':!docs' ':!project-state.json'` toca só `README.md` e `AGENTS.md` |
| Ferramenta | Claude Code (sessão em nuvem, thread de projeto), sem participação no Passo 19 |
| Modelo | `claude-opus-5-5` (configurado na sessão) |
| Ambiente | container Linux; clone novo do repositório público `github.com/igorblopes/desafio-catraca`; Node.js v22.23.5; **sem Docker** nesta revisão (nada foi subido) |
| Acesso ao GitHub | só Git público (`ls-remote`, `fetch` de `refs/pull/*/head`); a API REST do GitHub não estava disponível nesta sessão |

## 2. Escopo

Dentro: README, AGENTS.md (+ CLAUDE.md), `docs/architecture/as-built.md`, índice de ADRs e ADR-001..012, notas de implementação acrescentadas às specs e planos, `docs/features/README.md`, `docs/operations/feature-guide.md`, notas de situação na arquitetura planejada e em `docs/development/`, CHG-008, relatório de consolidação e HO-P19, comparados com o brief, o código, os scripts, as configurações e o histórico Git.

Fora: execução do produto, dos gates ou do fluxo do avaliador (clone limpo, Passos 21–22); auditoria integral de cada item de contrato (Passo 20); correção de qualquer documento.

## 3. Artefatos consultados

| Grupo | Artefatos |
|---|---|
| Fonte primária | `docs/brief.md` |
| Documentação revisada | `README.md`, `AGENTS.md`, `CLAUDE.md`, `docs/architecture/as-built.md`, `docs/architecture.md` (nota), `docs/architecture/*.md` (notas), `docs/adrs/README.md`, `docs/adrs/ADR-001..012`, `docs/features/README.md`, `docs/features/*/spec.md` e `plan.md` (notas de implementação), `docs/operations/feature-guide.md`, `docs/development/{agent-governance,quality-gates,local-environment,testing-guide}.md`, `docs/changes/CHG-008-xac-rule-citations.md`, `docs/validation/documentation-consolidation.md`, `docs/validation/HO-P19-handoff.md` |
| Código | `tickets/application/TicketPurchaseService.java`, `events/persistence/JdbcEventLocks.java`, `events/api/EventLocks.java`, `tickets/persistence/TicketOccupancyQuery.java`, `payments/application/{PaymentWorker,PaymentResultProcessor}.java`, `payments/persistence/PaymentJobRepository.java`, `payments/domain/SimulatedGatewayRules.java`, `cancellation/application/TransactionalEventCancellationService.java`, `checkin/application/TransactionalCheckInService.java`, `checkin/web/CheckInController.java`, `events/application/EventManagementService.java`, `dashboard/persistence/JdbcDashboardMetrics.java`, todos os `@*Mapping` do backend, lista de pacotes e de testes |
| Configuração e scripts | `docker-compose.yml`, `backend/pom.xml`, `backend/src/main/resources/application{,-test}.yml`, `db/migration/`, `frontend/{package.json,nginx.conf}`, `package.json`, `.gitignore`, `.github/workflows/ci.yml`, `scripts/{up,down,reset,gates}.sh`, `scripts/lib/common.sh`, `scripts/governance/*.mjs`, `tests/infrastructure/smoke.sh` |
| Estado e relatórios | `project-state.json`, `docs/validation/cross-feature/evaluation-001.md` (+ `gates/summary.json`), `docs/development/parallel-wave-04*.md`, `docs/development/evidence/parallel-wave-04-prs.json`, cabeçalhos dos `EVAL-*` |
| Histórico Git | `git diff 9158041 303ed11` (39 arquivos), commits dos PRs #18 e #21 (`refs/pull/*/head` e merges `1149585`, `3a3efe6`), merges dos PRs #6, #7, #9, #13, #28, #31, #34 |
| Consolidação | relatório do Passo 19 usado como **referência**; cada afirmação usada abaixo foi conferida na fonte primária |

Comandos executados (todos somente leitura):

| Comando | Resultado |
|---|---|
| `node scripts/governance/check-report-immutability.mjs` | `OK 1320 arquivo(s) protegido(s) íntegro(s) no histórico de 303ed11d1158` |
| `node scripts/governance/validate-state.mjs --summary` | exit 0, `8 features válidas`; impedimentos abertos BLK-003, BLK-006 |
| `node scripts/governance/validate-state.mjs --final --summary` | 3 inconsistências: IC-W4 `IN_PROGRESS`, HML `PLANNED`, BLK-003/BLK-006 abertos |
| verificador de links relativos e âncoras (script próprio, fora do repositório) sobre os 39 arquivos alterados | 0 links ou âncoras quebrados |
| conferência dos caminhos `scripts/…`, `tests/…` e `npm run …` citados em README, AGENTS, as-built, feature-guide, contratos e procedimentos | todos existem (`npm run dev` é do `frontend/package.json`, correto no contexto) |
| conferência das classes de teste citadas (`*IT`, `*Test`) em README, AGENTS, as-built, feature-guide e ADRs | todas existem |

## 4. Matriz de revisão

Resultados: **PASS** (aprovado), **FAIL** (não conformidade), **BLOCKED** (impedido), **NOT_RUN** (não executado). Coluna "Tipo": **O** = requisito documental obrigatório (brief ou prompt do Passo 19.2), **C** = melhoria complementar.

### 4.1 README (5.2)

| Item | Tipo | Fonte documental | Evidência de referência | Resultado | Observação |
|---|---|---|---|---|---|
| R-01 Pré-requisitos compatíveis com o brief | O | README §2 | brief "Tecnologias e restrições"; Dockerfiles; `package.json` | PASS | Docker, Git, Node.js LTS, Bash; Java/Maven/PG em containers. Ver NC-02 (Node ≥ 24) e NC-08 (macOS) |
| R-02 Comando único de subida | O | README §3 | `scripts/up.sh` (build → `up --wait` → resumo `Environment status: READY`), `docker-compose.yml` sem `.env` obrigatório | PASS | |
| R-03 Comando de encerramento | O | README §7 | `scripts/down.sh:30` `compose down --remove-orphans`; `reset.sh --yes` com `--volumes` | PASS | |
| R-04 Comando de gates | O | README §6 | `scripts/gates.sh`, catálogo GATE-01..17 em `gates.sh`, CI `ci.yml` | PASS | |
| R-05 Endereços reais da web e da API | O | README §4 | `docker-compose.yml` (`127.0.0.1:${CATRACA_HTTP_PORT:-8080}`), `nginx.conf` (`/api/`, `= /api/health`) | PASS | |
| R-06 Credenciais dos organizadores | O | README §5 | `docker-compose.yml`, `application.yml` (`catraca-local-123`) | PASS | |
| R-07 Credenciais do participante | O | README §5 | idem | PASS | |
| R-08 Chave de parceiro | O | README §5 | `CATRACA_SEED_PARTNER_KEY` = `catraca-local-partner-key-2026` | PASS | |
| R-09 Mapa dos artefatos | O | README §12 | link checker; árvore `docs/features/*` | PASS | todos os caminhos existem; handoff da F07 marcado como pendente (correto). Ver NC-04 |
| R-10 Links reais dos PRs da wave paralela | O | README §13 | `refs/pull/18/head` = `78d5cd3`, `refs/pull/21/head` = `b98a07b`; merges `1149585`, `3a3efe6` | PASS | primeiro/último commit e datas conferem com o Git e com `parallel-wave-04-prs.json` |
| R-11 Stack e justificativas | O | README §10, §11.1 | `pom.xml`, `frontend/package.json`, Dockerfiles | PASS | |
| R-12 Explicação da garantia de R07 | O | README §11.2 | `TicketPurchaseService`, `JdbcEventLocks`, `TicketOccupancyQuery` | PASS | explicação mecânica (lock, isolamento, ordem), não genérica |
| R-13 Explicação do gateway assíncrono | O | README §8, §11.3 | `SimulatedGatewayRules`, `PaymentJobRepository`, `PaymentWorker`, `application.yml` | PASS | |
| R-14 Explicação da avaliação independente | O | README §11.4 | `agent-governance.md §8`, `evaluator.md`, relatórios `EVAL-*` | PASS | o limite da evidência de independência está só no as-built §22 (C) |
| R-15 Comandos correspondem aos scripts | O | README §3, §6, §7, §9 | `package.json` (`up`, `down`, `down:clean`, `gates`, `eval:concurrency`), `scripts/` | PASS | |
| R-16 Relato histórico da wave paralela | O | README §13 | `git log` dos PRs #18/#21; `parallel-wave-04-integration.md` | **FAIL** | NC-01 |

### 4.2 Arquitetura (5.3)

| Item | Tipo | Fonte documental | Evidência de referência | Resultado | Observação |
|---|---|---|---|---|---|
| A-01 Módulos documentados existem | O | as-built §3, §5.3; AGENTS §6 | `backend/src/main/java/br/com/catraca/*` | PASS | 8 módulos + `shared`; `payments` sem `api` (registrado) |
| A-02 Componentes relevantes não documentados | O | as-built §5.3 | lista completa de classes | PASS | nenhum componente relevante omitido |
| A-03 Persistência | O | as-built §7 | `V1_001__base_schema.sql` única; `migration/README.md` | PASS | |
| A-04 Configurações (tempos, polling, perfis) | O | as-built §12, README §8 | `application.yml` (`2s..4s`, `30s..40s`, `500ms`), `application-test.yml` (`100ms..300ms`, `1s..2s`, `100ms`); Compose não repassa atrasos | PASS | |
| A-05 Fronteiras transacionais | O | as-built §11 | `TransactionTemplate` `REQUIRES_NEW`/`READ COMMITTED` em compra, worker, check-in, cancelamento | PASS | |
| A-06 Processamento assíncrono | O | as-built §5.2, §12 | `PaymentWorker` `@Scheduled` no processo da API | PASS | |
| A-07 Segurança | O | as-built §16 | rotas (`@*Mapping`), `lockOwned*`, `nginx.conf` | PASS | |
| A-08 Indicadores | O | as-built §15 | `JdbcDashboardMetrics` (`filter`, `greatest(…, 0)`, `coalesce(sum…)`) | PASS | |
| A-09 Contagens de testes e gates citadas | C | as-built §3, §19; README §14 | `gates/summary.json` da XFV-001 (277/35/248 = 560); 32 `*IT`, 5 `*ConcurrencyIT`, 11 testes frontend | PASS | |
| A-10 Referências internas do as-built | C | as-built §5.1 | estrutura do próprio documento | FAIL | NC-03 |

### 4.3 ADRs (5.4)

| Item | Tipo | Fonte documental | Evidência de referência | Resultado | Observação |
|---|---|---|---|---|---|
| D-01 Estrutura (contexto, decisão, justificativa, alternativas, consequências, estado) | O | ADR-001..012 | cabeçalhos `##` de cada ADR | PASS | ADR-002 traz "Avaliação por componente" no lugar de "Alternativas", com o mesmo conteúdo |
| D-02 ADRs não reescritos pela consolidação | O | `docs/adrs/ADR-0*.md` | `git diff 9158041 303ed11` não toca nenhum ADR | PASS | só o índice `README.md` mudou |
| D-03 Correspondência com a implementação | O | índice de ADRs, as-built §24 | código conferido em 4.2 e 4.4 | PASS | |
| D-04 Decisões substituídas reescritas | O | índice de ADRs | nenhum ADR `Superseded` | PASS | |
| D-05 Mudanças não aprovadas apresentadas como definitivas | O | índice de ADRs ("decisões fora de ADR") | HO-F03-001, HO-F07-001, HO-F05-001 | PASS | faixa 2–4 s, `greatest`, `App.tsx` apresentadas como decisões de handoff, não como ADR |

### 4.4 Concorrência (5.5)

| Item | Tipo | Fonte documental | Evidência de referência | Resultado | Observação |
|---|---|---|---|---|---|
| C-01 Proteção da última vaga | O | README §11.2, as-built §10 | `TicketPurchaseService.purchase`: `lockForUpdate` → status → `countOccupied` → `createPending` → `schedule`, tudo numa transação `READ COMMITTED` | PASS | explicação cita o motivo (snapshot por comando após o lock) |
| C-02 Web e API compartilham a ocupação | O | README §11.2, as-built §9 | `ParticipantTicketController` e `PartnerApiController` chamam `PurchaseService`; ocupação derivada de `tickets` | PASS | |
| C-03 Coordenação de transações concorrentes | O | as-built §11 | `FOR UPDATE` (compra, edição, publicação, cancelamento) × `FOR SHARE` (worker, check-in), `lock_timeout` 5 s | PASS | |
| C-04 Alteração de capacidade respeita a ocupação | O | as-built §10 | `EventManagementService.update`: `lockOwnedForUpdate` → `countOccupied` → `canChangeCapacity` | PASS | |
| C-05 Cancelamento impede novas compras | O | as-built §10, §13 | cancelamento sob `FOR UPDATE`; compra lê `status` sob o próprio lock e recusa ≠ `published` | PASS | |
| C-06 Resultados observados separados dos mecanismos | O | as-built §10 | XFV-001 §13 e §15, `results/S-7.28.json` | PASS | números conferidos na XFV-001; logs brutos `conc-E4/E5` não versionados, declarado |

### 4.5 Gateway e cancelamento (5.6)

| Item | Tipo | Fonte documental | Evidência de referência | Resultado | Observação |
|---|---|---|---|---|---|
| G-01 Reserva imediata | O | as-built §12 | INSERT `pending` na T-01; 202 após commit | PASS | |
| G-02 Processamento assíncrono | O | as-built §12 | `payment_jobs.due_at`, worker `SKIP LOCKED` | PASS | |
| G-03 Intervalos padrão | O | README §8, as-built §12 | `application.yml`; brief | PASS | faixa 2–4 s ⊂ 2–5 s, declarada como complementação |
| G-04 Transições válidas | O | as-built §8.2 | `TicketLifecycle`, UPDATE `where status = 'pending'` | PASS | |
| G-05 Bloqueio de respostas tardias | O | as-built §8.2, §13 | `PaymentResultProcessor.apply` → `ignored_not_pending` | PASS | |
| G-06 Cancelamento irreversível | O | as-built §8.1, §13 | `CancellationRules.isCancellable` só `published`; `requireNotCancelled` na edição | PASS | |
| G-07 Prazo de 10 s | O | as-built §13 | transição síncrona no commit; observado 0,003–0,03 s (XFV-001 §15) | PASS | requisito, mecanismo e observação estão separados |

### 4.6 Contratos (5.7)

| Item | Tipo | Fonte documental | Evidência de referência | Resultado | Observação |
|---|---|---|---|---|---|
| K-01 Interfaces documentadas existem | O | as-built §17, §18; AGENTS §11.2 | `EventLocks`, `OccupancyQuery`, `TicketLifecycle`, `TicketQueries`, `PurchaseService`, `CurrentActor`, `PartnerAuthenticator`, `EventCancellation`, rotas HTTP | PASS | |
| K-02 Comandos referenciados válidos | O | contratos, `shared-test-procedures.md` | conferência de caminhos (§3) | PASS | |
| K-03 Contratos não enfraquecidos pela consolidação | O | `docs/features/*/contract.md` | `git diff 9158041 303ed11` não toca contratos | PASS | |
| K-04 Rastreabilidade ao PRD | O | PRD, `contract-traceability.md` | PRD não alterado; L-1 tratado como CHG-008 **proposto** | PASS | |
| K-05 Mudanças legítimas versionadas | O | `docs/changes/` | últimas alterações de contratos em `79f6269` (CHG-002) e `2dd9630` (CHG-003) | PASS | |
| K-06 Auditoria integral item a item | — | — | — | NOT_RUN | fora do escopo (Passo 20) |

### 4.7 AGENTS.md (5.8) — simulação de sessão sem contexto

| Item | Tipo | Fonte documental | Evidência de referência | Resultado | Observação |
|---|---|---|---|---|---|
| G-A1 Compreender o projeto | O | AGENTS §1–§2 | brief | PASS | |
| G-A2 Localizar especificações | O | AGENTS §4, §8 | links verificados | PASS | |
| G-A3 Identificar o estado | O | AGENTS §1, §19 | `project-state.json`, `validate-state` | PASS | |
| G-A4 Executar o ambiente | O | AGENTS §9 | scripts | PASS | |
| G-A5 Executar os gates | O | AGENTS §9 | `gates.sh` | PASS | |
| G-A6 Respeitar a arquitetura | O | AGENTS §6, §11 | ArchUnit, `EventLocks` | PASS | uma frase histórica em §11.2 (NC-05) |
| G-A7 Conhecer os invariantes | O | AGENTS §10 | `requirements.md §13` | PASS | |
| G-A8 Protocolo de avaliação | O | AGENTS §15 | `evaluator.md` | PASS | |
| G-A9 Produzir handoffs | O | AGENTS §20 | templates | PASS | |
| G-A10 Arquivo da ferramenta aponta para o AGENTS.md | O | `CLAUDE.md` | `@AGENTS.md` | PASS | não há outros arquivos de ferramenta na raiz |

### 4.8 Navegação (5.9)

| Item | Tipo | Fonte documental | Evidência de referência | Resultado | Observação |
|---|---|---|---|---|---|
| N-01 Links relativos e âncoras | O | 39 arquivos alterados | verificador de links | PASS | 0 quebrados |
| N-02 Caminhos de scripts e testes | O | README, AGENTS, as-built, feature-guide, contratos | conferência de existência | PASS | |
| N-03 IDs e SHAs citados | O | README §12–§13, features/README, notas das specs | merges `6293b35`, `d3fbdcf`, `c6d1fd7`, `a55a473`, `1149585`, `3a3efe6`, `4e13171`, `a8c3c0f`; commits avaliados nos `EVAL-*`; `9432069` existe | PASS | |
| N-04 Diagramas e blocos de código | C | README §10, as-built §5, §7, §8, §13 | leitura | PASS | diagramas coerentes com o código; renderização no GitHub não verificada (NOT_RUN visual) |
| N-05 URLs de PRs | O | README, AGENTS, features/README | `refs/pull/*/head` | PASS | |
| N-06 Placeholders indevidos | O | todos | busca por TODO/TBD/`<…>` | PASS | só placeholders intencionais nos exemplos `curl` |
| N-07 Referências cruzadas internas | C | as-built §5.1 | — | FAIL | NC-03 |

### 4.9 Integridade histórica (5.10)

| Item | Tipo | Fonte documental | Evidência de referência | Resultado | Observação |
|---|---|---|---|---|---|
| H-01 Relatórios anteriores preservados | O | `EVAL-*`, XFV-001, relatórios dos passos | `check-report-immutability.mjs` OK (1.320); diff sem relatórios | PASS | |
| H-02 Vereditos, SHAs e datas preservados | O | idem | diff 9158041..303ed11 | PASS | |
| H-03 Evidências preservadas | O | `evaluations/evidence/` | diff | PASS | |
| H-04 Decisões substituídas preservadas | O | ADRs, `architecture.md` | só acréscimos de nota; o aviso histórico de `architecture.md` recebeu o prefixo "(Histórico, 2026-11-28)" com o texto original intacto | PASS | |
| H-05 Specs e planos só com acréscimos | O | `docs/features/*/spec.md`, `plan.md` | numstat: só inserções | PASS | |
| H-06 Brief, PRD, contratos e estado intocados | O | — | diff | PASS | |
| H-07 Relato do desenvolvimento não reescrito | O | README §13, as-built §21 | `git log` de F04/F05 | **FAIL** | NC-01: o README atual simplifica a história da W4 de forma incompatível com o Git, e a reescrita removeu a ressalva que o README anterior tinha |

### 4.10 Experiência do avaliador (5.11)

| Item | Tipo | Fonte documental | Evidência de referência | Resultado | Observação |
|---|---|---|---|---|---|
| E-01 Executar o produto só com o README | O | README §2–§9 | scripts e Compose | PASS | sem execução real (NOT_RUN da subida; ver §7) |
| E-02 Encontrar todos os artefatos do passo 18 do fluxo | O | README §12–§14 | link checker | PASS | |
| E-03 Informações que dependem de conhecimento informal | C | README | — | PASS com ressalvas | integração da F07 por PR de avaliação (NC-06); Node 22 × "≥ 24" (NC-02) |

### 4.11 Limitações (5.12)

| Item | Tipo | Fonte documental | Evidência de referência | Resultado | Observação |
|---|---|---|---|---|---|
| L-01 Limitações explícitas | O | README §16, as-built §23 | estado, BLK-006, IC-W4, HML | PASS | |
| L-02 Fora de escopo corresponde ao brief | O | README §15 | brief "Fora de escopo" | PASS | |
| L-03 Defeitos não ocultados | O | README §16, as-built §23 | `validate-state --final` (3 inconsistências reproduzidas), H-P19-01 | PASS | |
| L-04 Afirmações não verificadas identificadas | O | as-built §10, §22; consolidação | — | PASS com ressalva | verificações próprias do Passo 19 (gates em `9158041`, operação up/down) não têm evidência versionada (NC-07) |
| L-05 Evidências esperadas não apresentadas como reais | O | README §14, as-built §19 | contagens conferidas no `summary.json` versionado | PASS | |
| L-06 Plataformas não validadas declaradas | C | README §2 | `local-environment.md` ("não foram executados num macOS real") | FAIL | NC-08 |

## 5. Resultados

| Tipo | PASS | FAIL | BLOCKED | NOT_RUN |
|---|---|---|---|---|
| Obrigatórios (O) | 74 (L-04 com ressalva) | 2 (R-16, H-07 — mesma causa, NC-01) | 0 | 0 |
| Complementares (C) | 3 (E-03 com ressalvas) | 3 (A-10/N-07 — NC-03; L-06 — NC-08) | 0 | 0 |
| Fora do escopo (—) | — | — | — | 1 (K-06, auditoria item a item do Passo 20) |

Conclusão técnica: a documentação consolidada representa o produto real com precisão. As explicações de R07, do gateway assíncrono, do cancelamento e das fronteiras transacionais correspondem linha a linha ao código, e distinguem requisito, mecanismo e resultado observado. Os ADRs não foram reescritos, nenhum relatório, contrato, brief, PRD ou estado foi alterado, e a navegação está íntegra. O que impede a aprovação é uma afirmação histórica imprecisa sobre a wave paralela (NC-01), justamente no critério mais sensível da entrega.

## 6. Não conformidades

| ID | Documento | Localização | Descrição | Resultado esperado | Evidência | Impacto | Correção recomendada | Obrigatoriedade |
|---|---|---|---|---|---|---|---|---|
| NC-01 | `README.md`; `docs/architecture/as-built.md` | README §13, 1º parágrafo; as-built §21, linhas "Baseline comum" e "Ordem de integração" | O README afirma que F04 e F05 partiram "ambas a partir do mesmo commit da `main` (tag `wave-3-done`, `a55a473`)" e que a integração foi "F04 primeiro e F05 depois (sem conflito)"; o as-built repete "Baseline comum: `a55a473`" e "fast-forward com a `main`, sem conflito". No Git, o primeiro commit da F05 (`0f88384`) tem como pai `452ce15`, que **já contém** o merge da F04 (`1149585`), o EVAL-F04-001 e o PR #20; `git merge-base pr/18 pr/21` = `78d5cd3` (último commit da F04). A ausência de conflito decorre disso. O README anterior ao Passo 19 dizia "F05 depois, **já atualizada com a `main`**"; a reescrita retirou essa ressalva | O relato deve bater com o Git e com [parallel-wave-04-integration.md](../development/parallel-wave-04-integration.md) §2 e §5: branches criadas em `a55a473`, mas a F05 avançou por fast-forward até `452ce15` (com a F04 integrada) antes do primeiro commit; sem conflito por esse motivo | `git log --format='%h %p' 3a3efe6^1..3a3efe6^2` (último: `0f88384 452ce15`); `git merge-base --is-ancestor 1149585 pr/21` = verdadeiro; `parallel-wave-04-evidence.md` §2 item 2 | Médio: o README é o documento do avaliador e trata o critério "Paralelismo e entrega" (BLK-006); a frase sugere uma partida comum que os PRs não mostram e contradiz o registro histórico detalhado. Não oculta o BLK-006, que aparece logo adiante e na §16 | Reescrever a frase do README §13 e as duas linhas do as-built §21 conforme o registro de integração, com link para ele. Não alterar nenhum relatório | **Obrigatória** |
| NC-02 | `README.md`, `AGENTS.md` (§2) | README §2, linha "Quality gates" | Exige "Node.js LTS (≥ 24)". A última execução completa registrada dos gates (XFV-001, `gates/summary.json`, `host.node` = `v22.23.5`) e os validadores desta revisão rodaram com Node 22, que também é LTS. O `engines` do `package.json` diz `>=24`, mas nenhum script verifica a versão | Requisito coerente com o brief ("Node.js LTS") e com a evidência: declarar as versões testadas ou justificar o mínimo | `summary.json` da XFV-001; `scripts/gates.sh:371` só checa a presença de `node` | Baixo: um avaliador com Node 22 pode achar que não atende ao pré-requisito | Ajustar o texto (ex.: "Node.js LTS; testado com 22 e 24") ou registrar por que 24 é necessário | Complementar |
| NC-03 | `docs/architecture/as-built.md` | §5.1, frase final | "o gateway é simulado dentro do backend (§13)": a §13 é cancelamento; o gateway está na §12 | Referência para a §12 | estrutura do documento | Baixo (navegação) | Trocar a referência | Complementar |
| NC-04 | `README.md` | §12, última linha da tabela | Rótulo "Alterações aprovadas (CHG)" aponta para `docs/changes/`, que contém o CHG-008 em estado **PROPOSTA** | Rótulo "Alterações aprovadas e propostas", como no AGENTS §8 | `CHG-008` cabeçalho | Baixo | Ajustar o rótulo | Complementar |
| NC-05 | `AGENTS.md` | §11.2, 2º item | "A F01 substitui apenas as implementações provisórias `DenyAll*` e `NoUsersYetConfiguration`": instrução já cumprida; essas classes não existem mais (só são citadas em javadoc de `HashedPartnerAuthenticator`, `SessionCurrentActor`, `AccountUserDetailsService`) | Texto no tempo verbal histórico ou removido das restrições vigentes | `grep -rn DenyAll backend/src/main` | Baixo: um agente novo pode procurar classes inexistentes | Marcar como histórico | Complementar |
| NC-06 | `README.md`, `as-built.md` | README §12 (linha F07); as-built §21–§22 | A F07 não teve PR próprio da branch `feature/F07-dashboard`: o código entrou na `main` pelo PR #31, cuja branch é `docs/f07-eval-001` (relatório + commits da feature). Isso está na XFV-001 (§2, G-1) e na tabela de `docs/features/README.md`, mas não no README nem no as-built | Fato de integração explícito onde o avaliador e o auditor leem | `git log a8c3c0f^1..a8c3c0f^2`; `refs/pull/31/head` = `019a0a1` | Baixo: informação necessária ao Passo 20 que hoje depende da XFV-001 | Uma frase no README §12 ou no as-built §22 | Complementar |
| NC-07 | `documentation-consolidation.md`, `HO-P19-handoff.md` | §14; HO §2 | As verificações próprias do Passo 19 (gates 17/17 em `9158041`, execução `20261130t205634z-640ed5`; operação up → saúde → parceiros → login → down) não têm evidência versionada (`artifacts/` é ignorado pelo Git). O README não depende delas (cita a XFV-001), e a imutabilidade foi reproduzida nesta revisão | Marcar essas verificações como declaradas e não versionadas, ou versionar o `summary.json` | `.gitignore` (`artifacts/`, `reports/`) | Baixo | Registrar a limitação no próximo artefato (não editar o relatório existente) | Complementar |
| NC-08 | `README.md` | §2 e §16 | Os pré-requisitos citam "Linux ou macOS" sem ressalva, mas [local-environment.md](../development/local-environment.md) registra que os scripts **não** foram executados num macOS real nem num WSL de usuário. A limitação não aparece no README §16 | Plataformas não validadas listadas nas limitações conhecidas | `local-environment.md` linha 331; `scripts/lib/common.sh:5` (compatibilidade com Bash 3.2 declarada) | Baixo a médio: risco para o avaliador em macOS | Acrescentar a limitação ao README §16 | Complementar |

Pendências já registradas pela consolidação e **confirmadas** nesta revisão (não são novas não conformidades documentais): BLK-006 (paralelismo da W4), IC-W4 `IN_PROGRESS` sem EVAL-HML-001 no estado (D-02), notas e `currentPhase: "implementation"` desatualizados no estado (D-03), ausência de `docs/features/F07-dashboard/handoff.md` (D-04), lista `PLANNED` em `scripts/gates.sh:135` (D-13), evidências da XFV-001 e do EVAL-F04-002 não versionadas (D-14, D-15), CHG-008 aguardando o mantenedor, BLK-003.

Observação sem não conformidade: `docs/operations/feature-guide.md` (seção F07, "Vagas disponíveis") descreve a fórmula sem o `greatest(…, 0)`; o comportamento está documentado corretamente no README §16 e no as-built §15.

## 7. Limitações desta revisão

- Nenhuma execução de produto, gates, seed ou fluxo do avaliador (sem Docker nesta sessão). Afirmações sobre tempos, contagens e rodadas de concorrência foram conferidas contra os artefatos **versionados** da XFV-001, não reexecutadas.
- A lista de commits dos PRs foi lida do Git (`refs/pull/*/head` e merges), não da API do GitHub. Para PRs com merge commit e sem force-push, as duas fontes coincidem; a auditoria do Passo 20 deve confirmar pela API.
- O verificador de âncoras aproxima a geração de slugs do GitHub; renderização visual dos diagramas Mermaid não foi verificada.
- Versões resolvidas de dependências gerenciadas pelo Spring Boot (Flyway 12.4.0, JUnit 6.0.3, Spring 7.0.11, driver 42.7.14) não foram verificadas offline.

## 8. Impedimentos

Nenhum impedimento bloqueou esta revisão. A branch de consolidação já estava na `main` (PR #34), o que permitiu revisar a árvore publicada.

## 9. Veredito

**CORREÇÕES DOCUMENTAIS NECESSÁRIAS.**

Uma correção obrigatória (NC-01) e sete complementares (NC-02 a NC-08). Esta revisão **não** declara o produto homologado: a homologação continua pendente (Passos 21–22) e o critério de paralelismo continua não atendido (BLK-006).

## 10. Próximas ações

1. Responsável pela consolidação documental: corrigir NC-01 (obrigatória) e, a critério do mantenedor, NC-02 a NC-08, em nova branch `docs/…`, sem editar relatórios commitados.
2. Após as correções, nova revisão em contexto independente (DOC-REVIEW-002), restrita aos documentos alterados e a esta lista.
3. Somente então seguir para a auditoria formal (Passo 20), que recebe também as pendências confirmadas na §6.
