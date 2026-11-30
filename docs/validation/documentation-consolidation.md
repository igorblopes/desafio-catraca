# Consolidação da documentação e das decisões arquiteturais — Passo 19

> Relatório da consolidação documental do Catraca depois da integração de F01–F07 e da validação integrada XFV-001. **Não é avaliação independente de feature, nem auditoria (Passo 20), nem homologação (Passos 21–22).** Nenhum código de produção, teste, contrato ou relatório de avaliação foi alterado. Handoff para o Passo 20: [HO-P19-handoff.md](HO-P19-handoff.md).

## 1. Objetivo

Fazer a documentação representar o produto que existe na `main`: arquitetura implementada, decisões, contratos, garantias (R07, transações, gateway, cancelamento, check-in, painel, segurança) e procedimentos operacionais, distinguindo decisão aprovada, implementação verificada, limitação conhecida e proposta futura, para que uma pessoa ou um agente sem acesso às sessões anteriores consiga operar, avaliar e evoluir o produto.

## 2. Baseline analisada

| Campo | Informação |
|---|---|
| Repositório | https://github.com/igorblopes/desafio-catraca |
| Branch de referência | `main` |
| Baseline | `9158041d0a7bb8c860b1153dbbd6adf9b0f579d3` (merge do PR #33, 2026-11-30T20:43:56Z) |
| Código de produção | idêntico ao de `a8c3c0f` (merge do PR #31): `git diff a8c3c0f 9158041` toca só `project-state.json` e `docs/validation/` |
| Branch documental | `docs/consolidation`, criada a partir de `9158041` |
| Features integradas | FND, F01–F07 `COMPLETED` (`validate-state.mjs --summary` = 0, 8 features válidas). A F07 passou a `COMPLETED` pelo PR #33 (`9c39083`, transição `AWAITING_INTEGRATION → COMPLETED` em 20:38:18Z com `--pr …/pull/31 --integrated a8c3c0f…`): a pendência G-1 da XFV-001 está **resolvida no estado**, exceto o handoff de integração da F07 (ver §8) |
| Validação integrada | [XFV-001](cross-feature/evaluation-001.md): VALIDAÇÃO INTEGRADA APROVADA em `a8c3c0f` (65/65 XAC, gates 17/17); checkpoint `XFV-001` `PASSED` no estado |
| Quality gates | execução do Passo 19 em `9158041`: ver §14 |
| Impedimentos abertos | BLK-003 (proteção da `main`), **BLK-006 (crítico, paralelismo da W4 não comprovado)** |
| Ambiente da sessão | Claude Code em nuvem (`claude-opus-5-5`), clone público; sem acesso autenticado ao GitHub (API e push bloqueados nesta sessão); Docker local com imagens base adaptadas ao proxy (mesmo procedimento da XFV-001 §5); entrega da branch por `git bundle` no repositório local do mantenedor |

## 3. Artefatos revisados (inventário)

Estados: Atualizado · Desatualizado · Incompleto · Ausente · Duplicado · Contraditório · Histórico · Imutável.

| Artefato | Caminho real | Finalidade | Estado inicial | Ação | Estado final |
|---|---|---|---|---|---|
| **Produto** | | | | | |
| Brief | `docs/brief.md` | fonte 1 | Imutável | nenhuma | Imutável |
| Requisitos | `docs/requirements.md` | requisitos consolidados (Passo 01, reconciliados por CHG-002) | Histórico (cabeçalho "PARCIAL" de 2026-11-28; §13 já com o texto do brief) | nenhuma (registro histórico) | Histórico |
| PRD | `docs/PRD.md` | features, P/C, grafo, waves, AC, XAC, fora de escopo | Atualizado; **contraditório** interno L-1 (§26 × §32.1) | CHG-008 proposto, sem edição | Atualizado + CHG pendente |
| Produto (P03/P04) | `docs/product/*.md` | grafo, capacidades, rastreabilidade, reconciliação, relatórios dos passos | Histórico / Atualizado (grafo e matrizes) | nenhuma | idem |
| **Arquitetura** | | | | | |
| Arquitetura planejada | `docs/architecture.md` | arquitetura do Passo 02 | **Desatualizado** (v0.1.0 "sem brief", ADRs `Proposed`) | nota de situação, v0.1.1, link para as-built; conteúdo preservado | Histórico sinalizado |
| Documentos de arquitetura | `docs/architecture/{diagrams,data-model,concurrency,transaction-boundaries,async-processing,security,integration-contracts,testing-strategy,architecture-review}.md` | detalhes planejados | Histórico (escritos antes do código, "evidência virá") | nota no topo de cada um apontando a seção do as-built | Histórico sinalizado |
| Relatório do Passo 02 | `docs/architecture/execution-report.md` | registro | Histórico | nenhuma | Histórico |
| **Arquitetura as-built** | `docs/architecture/as-built.md` | sistema real | **Ausente** | criado | Atualizado |
| **Decisões** | | | | | |
| ADR-001..012 | `docs/adrs/ADR-0*.md` | decisões | Atualizado (`Accepted`, conteúdo coerente com o código) | nenhuma (ADR aceito não é reescrito) | Atualizado |
| Índice de ADRs | `docs/adrs/README.md` | navegação | Desatualizado ("brief indisponível") | colunas implementação, evidência, substituição; nota | Atualizado |
| Alterações | `docs/changes/CHG-001..007` | histórico de mudanças | Histórico | nenhuma | Histórico |
| CHG-008 | `docs/changes/CHG-008-xac-rule-citations.md` | proposta L-1 | Ausente | criado como **PROPOSTA** | Pendente de aprovação |
| **Especificações, planos, contratos** | | | | | |
| Índice das features | `docs/features/README.md` | entrada do Passo 04 | **Contraditório** ("brief continua ausente"; "`eval:concurrency` e `--only` não existem") | notas corrigidas (texto original riscado, não apagado); tabela de execução | Atualizado |
| Specs | `docs/features/*/spec.md` (8) | decisões técnicas | Incompleto (rascunho 0.2.0 sem registro do que foi implementado) | seção final "Notas de implementação (Passo 19)" | Atualizado |
| Planos | `docs/features/*/plan.md` (8) | estratégia | Incompleto (nenhuma tarefa marcada) | seção final com mudanças de estratégia e evidência de execução; tarefas **não** marcadas individualmente | Atualizado |
| Contratos | `docs/features/*/contract.md` (8 + HML) | acordo implementador × avaliador | Atualizado (0.2.0; FND 0.2.1) | **nenhuma** | Preservado |
| Procedimentos comuns | `docs/features/shared-test-procedures.md` | PROC-* | Atualizado (citado pelos relatórios) | nenhuma | Atualizado |
| **Operacional** | | | | | |
| README | `README.md` | entrada do avaliador | **Desatualizado** (banner "F02 aguardando avaliação", F07 `IN_PROGRESS`, próximos passos do Passo 09) e sem a estrutura pedida | reescrito em 16 seções; detalhes por feature movidos | Atualizado |
| Guia operacional | `docs/operations/feature-guide.md` | uso de cada feature | Ausente (conteúdo estava no README) | criado com o conteúdo movido do README | Atualizado |
| Ambiente local | `docs/development/local-environment.md` | operação | Atualizado, §20 desatualizada | nota na §20 | Atualizado |
| Testes / gates | `docs/development/{testing-guide,quality-gates}.md` | estratégia e catálogo | Atualizado, limitações desatualizadas | nota nas seções de limitações | Atualizado |
| Matriz de testes | `docs/development/test-strategy-matrix.md` | planejamento P07 | Histórico | nenhuma | Histórico |
| Relatórios dos Passos 05–08 | `docs/development/{bootstrap,infrastructure,quality-gates,governance}-report.md`, `foundation-readiness.md` | registro | Histórico | nenhuma | Histórico |
| **Agentes** | | | | | |
| AGENTS.md | `AGENTS.md` | entrada dos agentes | **Desatualizado** (§1 "nenhuma funcionalidade", seed "sem contas", GATE-01..15) | §1, §4, §5, §6, §7, §8, §9, §18 atualizados | Atualizado |
| CLAUDE.md | `CLAUDE.md` | aponta para o AGENTS.md | Atualizado (`@AGENTS.md`) | nenhuma | Atualizado |
| Protocolos por papel | `docs/agents/*.md`, `docs/development/{agent-governance,conventions,git-workflow,project-state-guide}.md` | governança | Atualizado (governança: GATE-01..15 numa tabela) | `agent-governance.md`: GATE-01..17 | Atualizado |
| Templates | `docs/templates/*` | modelos | Atualizado | nenhuma | Atualizado |
| **Avaliações e evidências** | | | | | |
| Relatórios EVAL | `docs/features/*/evaluations/EVAL-*.md` (11) | avaliações independentes | Imutável | nenhuma | Imutável (verificado, §12) |
| Pedidos e evidências | `docs/features/*/evaluations/{requests,evidence}/` | pacotes e evidências | Imutável; **Incompleto**: `EVAL-F04-002` cita `evidence/EVAL-F04-002/gates/gates-console.log` inexistente | nenhuma (registrado E-02) | Imutável |
| Validação integrada | `docs/validation/cross-feature/` | XFV-001 + evidências + handoff | Imutável; **Incompleto**: 6 evidências citadas em `evaluation-001/logs/` e `gates/gates-console.log` não versionadas (`.gitignore`: `logs/`, `*.log`) | nenhuma (registrado E-01) | Imutável |
| Evidências do paralelismo/integração | `docs/development/evidence/`, `parallel-wave-04*.md` | W4 | Atualizado / Histórico | nenhuma | idem |
| **Estado e integração** | | | | | |
| Arquivo de estado | `project-state.json` | memória do projeto | Status e caminhos coerentes; **notas e checkpoints desatualizados** (§8) | **nenhuma** (fora do papel desta etapa; §13) | Coerente em status; pendências registradas |
| Handoffs de integração | `docs/features/<F>/handoff.md` | pós-merge | FND–F06 presentes; **F07 ausente** | nenhuma (papel do integrador) | Ausente (G-1 residual) |
| Handoffs de etapa | `docs/handoffs/HO-*.md`, `docs/features/*/handoffs/` | continuidade | Histórico | nenhuma | Histórico |
| **Saída deste passo** | `docs/validation/documentation-consolidation.md`, `docs/validation/HO-P19-handoff.md` | relatório e handoff | Ausente | criados | Atualizado |

Duplicidades identificadas (não removidas): o README antigo repetia as seções operacionais das specs e dos handoffs (resolvido movendo-as para o guia operacional); `docs/architecture/*.md` (planejamento) e `as-built.md` cobrem os mesmos temas em momentos diferentes (resolvido com notas cruzadas, sem apagar o histórico).

## 4. Documentos atualizados

| Documento | Alteração |
|---|---|
| `README.md` | reescrito nas 16 seções do Passo 19 (visão, pré-requisitos, executar, endereços, credenciais, gates, encerrar, gateway, API, arquitetura, decisões, mapa, wave paralela, testes, fora de escopo, limitações) |
| `AGENTS.md` | situação atual, mapa (as-built, validation, operations, changes), seed real, GATE-01..17, `eval:concurrency`, PRs e situação da W4 |
| `docs/architecture/as-built.md` | **novo**: arquitetura implementada e reconciliação |
| `docs/operations/feature-guide.md` | **novo**: seções por feature movidas do README (sem mudança de sentido) |
| `docs/adrs/README.md` | índice com implementação, evidência e substituição |
| `docs/architecture.md`, `docs/architecture/*.md` (9) | notas de situação; nenhum conteúdo do Passo 02 reescrito |
| `docs/features/README.md` | tabela de execução; notas contraditórias corrigidas com o texto antigo preservado |
| `docs/features/*/spec.md`, `plan.md` (16) | seção final "Notas de implementação (Passo 19)" |
| `docs/development/{testing-guide,quality-gates,local-environment,agent-governance}.md` | notas sobre limitações superadas; GATE-01..17 |
| `docs/changes/CHG-008-xac-rule-citations.md` | **novo**: proposta para L-1 (não aplicada) |

## 5. Decisões consolidadas

| ADR | Decisão | Situação | Evidência |
|---|---|---|---|
| ADR-001 | monólito modular, hexagonal leve | Accepted, implementada | 8 módulos + `shared`; GATE-05 (35 regras) |
| ADR-002 | Java/Spring Boot, JDBC, PostgreSQL, Flyway, React/Vite, Nginx, Playwright, Compose | Accepted, implementada | versões reais em as-built §4 |
| ADR-003 | 5 tabelas, ocupação e indicadores derivados, preço histórico | Accepted, implementada | `V1_001__base_schema.sql` |
| ADR-004 | lock pessimista na linha do evento, `READ COMMITTED` | Accepted, implementada | `JdbcEventLocks`, `TicketPurchaseService`; GATE-16; XFV-001 §13 |
| ADR-005 | `payment_jobs` + worker `@Scheduled` + `SKIP LOCKED` | Accepted, implementada (adaptador chamado `SimulatedCardPolicy`, não `SimulatedGateway`) | `PaymentAsyncIT`, GATE-17 |
| ADR-006 | `TicketLifecycle` + UPDATE condicional | Accepted, implementada | `TicketWriteRepository`; ArchUnit |
| ADR-007 | cancelamento em uma transação | Accepted, implementada | `TransactionalEventCancellationService`; XFV-001 §15 (3–30 ms) |
| ADR-008 | sessão + CSRF, API Key, dono no `WHERE`, 404 alheio | Accepted, implementada | `SecurityConfiguration`, `PartnerKeyFilter`; XFV-001 §16 |
| ADR-009 | APIs por módulo, portas | Accepted, implementada | imports só de `api`/`api.spi` (as-built §5.3) |
| ADR-010 | indicadores por uma consulta | Accepted, implementada (SQL idêntico) | `JdbcDashboardMetrics`; O-1 |
| ADR-011 | testes contra PostgreSQL real, ArchUnit, Playwright, gates | Accepted, implementada e ampliada (GATE-16/17) | `scripts/gates.sh` |
| ADR-012 | Compose por worktree, gates efêmeros | Accepted, implementada | `docker-compose*.yml`, GATE-11 |

**Cobertura dos temas (Etapa 6.21).** Estilo → ADR-001; stack → ADR-002; persistência → ADR-003; R07 → ADR-004 + as-built §10; gateway → ADR-005 + as-built §12; estados → ADR-006; cancelamento × concorrência → ADR-007 + as-built §11/§13; segurança → ADR-008; indicadores → ADR-010; testes → ADR-011; harness → ADR-012 + local-environment.md; **independência das avaliações** e **isolamento do paralelismo** → não são decisões de arquitetura do produto: estão na governança ([agent-governance.md §8, §11](../development/agent-governance.md)) e no as-built §21–§22. Nenhum ADR novo foi criado: todos os temas já estavam cobertos, e nenhuma decisão histórica foi inventada.

## 6. Divergências encontradas

| ID | Divergência | Origem | Classe | Impacto | Resolução ou encaminhamento |
|---|---|---|---|---|---|
| D-01 | Paralelismo da W4 não comprovado pela lista de commits dos PRs (first(F05) 23:58:23Z > last(F04) 22:19:25Z); nenhuma outra wave paralela (F06 terminou 15:48Z, F07 começou 16:58Z) | execução da W4 × PRD §24 × brief | **4 — desvio não aprovado** (BLK-006 aberto, sem CHG) | critério obrigatório "Paralelismo e entrega" não atendido | registrado no README §13/§16; decisão do mantenedor; auditoria Passo 20 |
| D-02 | Checkpoint IC-W4 `IN_PROGRESS` no estado, sem referência ao relatório [EVAL-HML-001](../features/HML-homologation/evaluations/EVAL-HML-001-20261130.md) (REPROVADA por CT-HML-005/006) | estado × relatórios | 6 | `validate-state --final` falha | integrador; não alterado aqui |
| D-03 | `currentPhase: "implementation"`; notas das entradas FND, F01 (DoR não atendida, "nenhuma avaliação da FND"), F04, F05 ("aguarda IC-W4") descrevem situações superadas | estado × relatórios | 6 | leitura enganosa do estado | integrador (o `state.mjs` não tem comando de notas; a governança proíbe editar a entrada de outra feature) |
| D-04 | Handoff de integração da F07 (`docs/features/F07-dashboard/handoff.md`) inexistente | G-1 residual × AGENTS §20 | Ausente | continuidade | integrador |
| D-05 | PRD §26 não cita R03/R05/R06/R08 na coluna "Regras", embora §32.1 ligue essas regras aos mesmos XAC (L-1) | PRD × PRD | 6 (contraditório) | rastreabilidade; nenhum no comportamento | **CHG-008 proposto**, PRD não alterado |
| D-06 | Faixa rápida do gateway 2–4 s × brief 2–5 s | código × brief | 2 — complementação | nenhum (subconjunto) | documentada (README §8, as-built §12) |
| D-07 | Vagas do painel com `greatest(…, 0)` × fórmula do brief (O-1) | código/ADR-010 × brief | 1 — compatível com ADR | só em estado impossível | documentada; opcional via CHG |
| D-08 | `GET /api/auth/me` sem sessão → `unauthorized` × spec F01 §20 `unauthenticated` | código × spec | 2 (registrada pelo implementador, sem CHG) | nenhum no brief/contrato | nota na spec F01; CHG se o mantenedor quiser |
| D-09 | Seções F05–F07 registradas em `App.tsx` × planos (`featureRoutes.ts`) | código × planos | 2 | nenhum | notas nos planos |
| D-10 | `payments` sem pacote `api` (portas em `tickets.api.spi`) × diagrama planejado | código × architecture/diagrams.md | 1 | nenhum | as-built §5.3/§18 |
| D-11 | Migrations por faixa de feature (AGENTS §11.2, README de migrations) × uma única migration | código × convenção | 1 | nenhum (regra continua válida para mudanças futuras) | as-built §7 |
| D-12 | README antigo: "JUnit 5"; real: JUnit Jupiter 6.0.3 gerenciado pelo Boot 4.1.3 | README × `pom.xml`/dependências resolvidas | 6 | baixo | corrigido (as-built §4; README §10 sem número de versão do JUnit) |
| D-13 | `scripts/gates.sh` linha 135: resumo lista como `PLANNED` suítes que existem e rodam (contrato da API, CONC-01/02, AUTHZ, XAC, E2E, seed) | harness × realidade | **5 — defeito do harness** (texto informativo; não afeta o resultado) | confunde o leitor do resumo | **H-P19-01**, encaminhado ao integrador; não corrigido nesta etapa documental |
| D-14 | Evidências citadas pela XFV-001 não versionadas: `evaluation-001/logs/{up-1.log,xac-coverage.json,conc-E4.txt,conc-E5.txt,http.log}` e `gates/gates-console.log` (excluídos pelo `.gitignore`: `logs/`, `*.log`) | relatório × repositório | Incompleto (**E-01**) | links quebrados num relatório imutável; os resultados continuam em `results/*.json` e `gates/summary.*` | Passo 20 (auditoria das evidências); o relatório não foi alterado |
| D-15 | `EVAL-F04-002` cita `evidence/EVAL-F04-002/gates/gates-console.log`, inexistente (mesma causa) | relatório × repositório | Incompleto (**E-02**) | link quebrado | Passo 20 |
| D-16 | `docs/features/README.md`: nota "brief continua ausente" e "`eval:concurrency`/`--only` não existem" | doc × realidade | 6 (contraditório) | enganoso para agentes | corrigido com o texto antigo preservado |
| D-17 | AGENTS.md §1 e §9 e README desatualizados (F02 aguardando avaliação; seed sem contas; GATE-01..15) | doc × estado | 6 | enganoso para avaliador e agentes | corrigido |

Nenhum **defeito de produto** foi encontrado. Nenhuma divergência foi transformada em decisão arquitetural.

## 7. Evoluções arquiteturais

Todas compatíveis com ADRs existentes (classes 1–2): portas de pagamento em `tickets.api.spi` (ADR-009), esquema completo na FND (ADR-003 + CHG-002), GATE-16/17 (ADR-011), faixa rápida 2–4 s (ADR-005 "atrasos configuráveis"), normalização do código de check-in, botão "Atualizar indicadores". Nenhuma exigiu ADR novo; nenhuma foi apresentada como decisão histórica.

## 8. Desvios não aprovados

| Desvio | Situação | Encaminhamento |
|---|---|---|
| D-01 — W4 não executada em paralelo (BLK-006) | aberto, crítico, sem CHG aprovado | mantenedor decide (nova wave genuinamente paralela via CHG, ou registro da não conformidade na entrega) |

Pendências de governança associadas: D-02, D-03, D-04 (integrador) e BLK-003 (mantenedor).

## 9. Referências corrigidas

- README: links para relatórios mais recentes, handoffs de integração, PRs #6/#7/#9/#13/#18/#21/#28/#31, as-built, consolidação, guia operacional e CHG-008.
- Âncoras internas recriadas com a nova numeração do README (`#5-credenciais-de-demonstração`, `#9-api-de-parceiros` etc.); o guia operacional aponta para elas.
- AGENTS.md: `README.md#stack` (âncora que deixaria de existir) substituída por `as-built §4`; GATE-01..17.
- Verificação mecânica de links relativos e âncoras em todos os arquivos alterados ou criados: **0 quebrados** (script de verificação descrito em §14). Links quebrados encontrados em arquivos imutáveis (D-14, D-15) foram registrados, não corrigidos.
- Placeholders: nenhum `TODO`, `TBD`, SHA fictício, URL de exemplo como real ou credencial genérica nos documentos alterados. Os `<id de um evento…>` e `<ticketId…>` dos exemplos `curl` são variáveis de uso, intencionais. "Estado final do projeto: *Pendente*" do README antigo foi substituído pela situação real (§16).

## 10. Documentação operacional

Comandos reais (todos existem e aceitam `--help`): `./scripts/up.sh`, `down.sh`, `reset.sh --yes`, `status.sh`, `logs.sh`, `seed.sh`, `db-sql.sh`, `gates.sh [--profile fast] [--only=G…]`, `scripts/eval/official-concurrency.sh` (`npm run eval:concurrency`), `node scripts/governance/{validate-state,state,check-report-immutability,check-parallelism}.mjs`; atalhos em `package.json`. A subida de clone limpo não exige `.env` nem passo manual (padrões no Compose); seed carregada na subida e idempotente; modo de testes (`test`) não alcançável pelo `up.sh`. Nenhuma instrução manual foi acrescentada para compensar o harness.

## 11. Situação do README

| Informação obrigatória (brief "Entregável" + Passo 19) | Localização | Situação |
|---|---|---|
| Pré-requisitos | §2 | ✅ só Docker, Git, Node.js LTS, Bash; Java/Maven/PostgreSQL em containers |
| Comando de subida | §3 `./scripts/up.sh` | ✅ |
| Comando de encerramento | §7 `./scripts/down.sh` | ✅ (+ `reset.sh`) |
| Comando de gates | §6 `./scripts/gates.sh` | ✅ |
| `$WEB` e `$API` | §4 | ✅ `http://localhost:8080/` e `http://localhost:8080` |
| Organizador A e B, participante | §5 | ✅ valores reais da seed |
| Chave de parceiro | §5 | ✅ `catraca-local-partner-key-2026` |
| Gateway simulado (tabela do brief) | §8 | ✅ + faixa configurada e aviso sobre o perfil `test` |
| API de parceiros e exemplos `curl` | §9 | ✅ |
| Stack e justificativa | §10, §11.1 | ✅ |
| R07 sob concorrência | §11.2 | ✅ |
| Resposta assíncrona do gateway | §11.3 | ✅ |
| Isolamento da avaliação | §11.4 | ✅ |
| Mapa dos artefatos (PRD, pasta de cada feature, estado, AGENTS.md) | §12 | ✅ tabela por feature com spec, plano, contrato, relatórios, handoff |
| Links dos PRs da wave paralela | §13 | ✅ #18 e #21, com o resultado **não comprovado** |
| Fora de escopo | §15 | ✅ |
| Limitações conhecidas (separadas do fora de escopo) | §16 | ✅ obrigatórios pendentes × trade-offs |

## 12. Situação do AGENTS.md

Atende aos 20 itens da Etapa 6.33: visão, objetivo, brief, PRD, arquitetura e ADRs, specs/planos/contratos, estado, subir/derrubar, gates, feature atual e baseline (§24 + `validate-state`), regras arquiteturais (§11), invariantes (§10), implementação (§14), avaliação (§15), versionamento (§13), paralelismo (§18), estado (§19), handoff (§20). `CLAUDE.md` só importa o AGENTS.md. Tamanho: ~200 linhas, com referências em vez de cópia.

## 13. Situação do Project State

| Feature | Estado | Relatório mais recente (existe?) | Commit avaliado | Integração | Coerente? |
|---|---|---|---|---|---|
| FND | COMPLETED | EVAL-FND-001 ✅ | `2dd9630` | PR #6 / `6293b35` | status sim; notas desatualizadas (D-03) |
| F01 | COMPLETED | EVAL-F01-001 ✅ | `1863881` | PR #7 / `d3fbdcf` | status sim; nota DoR desatualizada (D-03) |
| F02 | COMPLETED | EVAL-F02-001 ✅ | `0ba8a30` | PR #9 / `c6d1fd7` | sim |
| F03 | COMPLETED | EVAL-F03-001 ✅ | `a366b93` | PR #13 / `a55a473` | sim |
| F04 | COMPLETED | EVAL-F04-002 ✅ | `b00037f` (`main`) | PR #18 / `1149585` | status sim; nota "aguarda IC-W4" (D-03) |
| F05 | COMPLETED | EVAL-F05-002 ✅ | `b00037f` (`main`) | PR #21 / `3a3efe6` | status sim; nota "aguarda IC-W4" (D-03) |
| F06 | COMPLETED | EVAL-F06-001 ✅ | `f4735f8` | PR #28 / `4e13171` | sim |
| F07 | COMPLETED | EVAL-F07-001 ✅ | `cf98056` | PR #31 / `a8c3c0f` | sim (sem `handoff.md`, D-04) |

Checkpoints: `wave-3-done` PASSED, `XFV-001` PASSED, `IC-W4` IN_PROGRESS (D-02), `HML` PLANNED. `validate-state.mjs --summary` = 0; `--final` falha com 3 inconsistências (IC-W4, HML, BLK-003/006 abertos). **O Passo 19 não alterou o `project-state.json`**: a governança só permite mudanças pelo `state.mjs` e na entrada da própria feature, e as correções pendentes são do integrador ou do mantenedor. Atualização documental não é aprovação independente.

## 14. Resultados das verificações

| Verificação | Comando ou procedimento | Resultado | Evidência |
|---|---|---|---|
| Estado | `node scripts/governance/validate-state.mjs --summary` | rc 0, 8 features válidas | §13 |
| Estado final | `node scripts/governance/validate-state.mjs --final --summary` | 3 inconsistências (esperado antes do Passo 22) | §13 |
| Imutabilidade | `node scripts/governance/check-report-immutability.mjs` (histórico completo) | OK, 1.320 arquivos protegidos íntegros em `9158041`; repetido no SHA candidato: ver HO-P19 | saída da sessão |
| Relatórios intocados | `git diff --stat 9158041 -- '**/evaluations/**' 'docs/validation/cross-feature/**' '**/contract.md' project-state.json` | vazio | §15 |
| Links | verificação de links relativos e âncoras (slug do GitHub) nos 40 arquivos alterados/criados | 0 quebrados; 7 quebrados em arquivos imutáveis (D-14, D-15) | §9 |
| Quality gates | `./scripts/gates.sh` (full) em `9158041`, árvore limpa | **PASS — BASELINE ATUAL**, 17/17, exit 0 (execução `20261130t205634z-640ed5`): backend 277 unit + 35 ArchUnit + 248 integração + 35 CONC/ASYNC; frontend 99; E2E 29; GATE-11 smoke 19/19, seed 2× sem linhas novas; GATE-17 10/10 nos tempos oficiais | console da sessão (não versionado; ver E-01 sobre `*.log`). Como a branch só altera Markdown, o resultado vale para o código do SHA candidato |
| Verificação operacional pontual | `up.sh` → `status.sh` → saúde → seed (login das 3 contas) → API de parceiros (401 sem chave, 200 com chave) → `down.sh` → `docker ps` | `up.sh` rc 0 em 14 s, `READY`, 1 migration, seed OK; `/api/health` 200 `UP`; web 200; parceiros: sem chave 401, chave inválida 401, chave da seed 200; login 200 para Organizador A, Organizador B e Participante com `catraca-local-123`; `status.sh` READY; `down.sh` rc 0, 0 containers, porta 8080 livre (curl 000), volume preservado | saída da sessão, na árvore da branch documental |

A verificação operacional **não** equivale à validação a partir de clone limpo do Passo 21.

## 15. Integridade das evidências

`git diff 9158041 --stat` da branch documental não toca nenhum arquivo em `*/evaluations/**`, `docs/validation/cross-feature/**`, `docs/development/evidence/**`, `*/contract.md`, `docs/brief.md` nem `project-state.json`. Vereditos, SHAs avaliados, datas e resultados observados dos relatórios anteriores foram citados sem alteração. Nenhum relatório novo foi produzido em nome de avaliadores anteriores. Nenhum código de produção, teste, script ou configuração foi alterado.

## 16. Revisão da experiência do avaliador (Etapa 6.43)

| Pergunta | Resposta só com o repositório | Onde |
|---|---|---|
| O que é o Catraca? Funcionalidades? | sim | README §1 |
| Como executar? Web e API? Credenciais? | sim | README §3–§5 |
| Gateway simulado? | sim | README §8 |
| Gates? Encerrar? | sim | README §6–§7 |
| PRD, contratos, avaliações? | sim | README §12 |
| Concorrência, pagamento assíncrono? | sim | README §11.2–§11.3, as-built §10–§13 |
| Paralelismo? | sim, com o resultado negativo explícito | README §13 |
| Limitações? | sim, separadas do fora de escopo | README §16 |

Dependência de conhecimento informal encontrada: nenhuma para operar o produto. O ambiente de nuvem usado nas avaliações F03/F04/F07/XFV (imagens re-etiquetadas para o proxy) está descrito nos próprios relatórios; o avaliador oficial não precisa dele.

## 17. Revisão da experiência dos agentes (Etapa 6.44)

Partindo do AGENTS.md, um agente novo encontra: arquitetura (§6 → as-built), feature e seus documentos (§8 → `docs/features/<F>/`), Provides/Consumes (PRD §21, as-built §18), estado (`validate-state.mjs`), ambiente e gates (§9), invariantes (§10), limites (§11, §23), protocolo de avaliação (§15 → `docs/agents/evaluator.md`), handoff (§20 → templates). Contexto não persistido identificado e agora registrado: o procedimento de Docker em nuvem por trás do proxy (só nos relatórios; não é necessário fora da nuvem) e a situação de G-1/IC-W4 (agora no README §16 e no handoff HO-P19).

## 18. Limitações desta consolidação

- Sessão sem acesso autenticado ao GitHub: a lista de commits dos PRs não foi consultada de novo na API; foram usados a evidência commitada (`parallel-wave-04-prs.json`, gerada por `check-parallelism.mjs --github`) e os commits dos merges no histórico local (mesmos SHAs e datas). PR e push desta branch ficam para o mantenedor.
- Gates e verificação pontual executados em Docker na nuvem com imagens base adaptadas ao proxy (CA e espelho Maven), sem alterar a árvore versionada; não substitui a máquina do avaliador.
- Specs e planos não foram revisados linha a linha contra o código: as notas acrescentadas resumem as divergências já registradas pelos implementadores e confirmadas no código citado.
- A cobertura e a validade das avaliações, a rastreabilidade formal e o paralelismo são objeto do Passo 20.

## 19. Impedimentos

Nenhum impedimento para a consolidação. Impedimentos do projeto que continuam abertos: BLK-006 (crítico) e BLK-003.

## 20. Pendências

| ID | Responsável | Ação |
|---|---|---|
| BLK-006 / D-01 | mantenedor | decidir o tratamento do paralelismo da W4 via CHG |
| D-02, D-03 | integrador | fechar ou registrar o IC-W4 com EVAL-HML-001; atualizar notas e `currentPhase` (exige comando de estado ou CHG de governança) |
| D-04 | integrador | criar `docs/features/F07-dashboard/handoff.md` |
| D-05 / CHG-008 | mantenedor | aprovar ou recusar |
| D-13 / H-P19-01 | integrador | atualizar a lista `PLANNED` do `gates.sh` |
| D-14, D-15 / E-01, E-02 | Passo 20 | auditar as evidências não versionadas |
| BLK-003 | mantenedor | proteção da `main` |

## 21. Handoff

[HO-P19-handoff.md](HO-P19-handoff.md).

## 22. Resultado

**DOCUMENTAÇÃO CONSOLIDADA — PRONTA PARA AUDITORIA**, com pendências de governança registradas (D-01 a D-04, D-13 a D-15) que não dependem de documentação e são entradas explícitas do Passo 20. O produto **não** está homologado.
