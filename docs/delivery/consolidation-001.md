# Consolidação da entrega 001 — Passo 24.1

> **Resultado: ENTREGA NÃO APTA.** O gate de entrada da entrega (Etapa 7.2) falha: a última homologação independente ([EVAL-HML-003](../features/HML-homologation/evaluations/EVAL-HML-003-20261201.md)) e a regressão final ([final-regression-001](../homologation/final-regression-001.md)) reprovaram a versão candidata `1690765`. Por isso esta consolidação **não** declara prontidão, **não** cria tag, **não** encaminha a baseline para a auditoria final e **não** publica nada sozinha. Foram feitos só os passos legítimos com a candidata reprovada: identificação das versões, inventário, conferência no GitHub, consolidação do estado e da documentação com base em evidências, manifesto ([release-manifest.md](release-manifest.md)) e as decisões que cabem ao mantenedor (§9).

## 1. Registro

| Campo | Valor |
|---|---|
| Data (UTC) | 2026-12-01 |
| Papel | responsável pela consolidação da entrega (release manager); **não** é avaliador e não aprova o próprio trabalho |
| Ferramenta / execução | Claude Code, sessão própria na máquina do mantenedor (Windows 11, Git Bash) |
| Branch desta consolidação | `docs/p24-1-release-consolidation`, a partir da `main` `f2356c2` |
| Escopo das mudanças | só documentação e a entrada FND do `project-state.json` (via `state.mjs`); nenhum código, teste, script, contrato, relatório ou evidência histórica alterado |

## 2. Identificação da versão (Etapa 7.1)

| Referência | SHA | Finalidade | Situação |
|---|---|---|---|
| Repositório | <https://github.com/igorblopes/desafio-catraca> | remoto `origin` | público (API sem autenticação: `private: false`, `visibility: public`) |
| Baseline do Passo 22 | `80228231ea96debedbe3f936a99da7cff15534ff` | homologação original ([EVAL-HML-002](../features/HML-homologation/evaluations/EVAL-HML-002-20261201.md)) | REPROVADA |
| Release Candidate (Passo 23.2) | `1690765a267037550c89bb1a44980b08cce449ff` | regressão final (EVAL-HML-003) | **REPROVADA** (passos 1–17 PASS, 18 FAIL) |
| Main remota | `f2356c20059bc072c4ab7f3531befc9b8b046e1f` | estado publicado (merge do PR #42, 2026-12-01T16:05:26Z) | `git fetch origin` + API `branches/main` |
| Main local | `f2356c2` | atualizada por fast-forward a partir de `1690765` | igual à remota |
| PRs abertos | nenhum | API `pulls?state=open` = `[]` | — |
| Worktrees locais | `catraca-f04`, `catraca-f05`, `catraca-f06`, `catraca-f07`, `catraca-int-f06` | trabalho já integrado | nada pendente de integração encontrado |

## 3. Gate de entrada (Etapa 7.2)

| Condição | Situação | Evidência |
|---|---|---|
| Passo 18 aprovado | sim | [XFV-001](../validation/cross-feature/evaluation-001.md) 65/65 |
| Passo 19 consolidado | sim | [documentation-consolidation.md](../validation/documentation-consolidation.md) |
| Passo 20 aprovado | **não** | [audit-001](../audit/audit-001.md) REPROVADA (NC-A01); [remediation-001](../audit/remediation-001.md) correções parciais |
| Passo 21 aprovado | com ressalva | [harness evaluation-002](../validation/harness/evaluation-002.md): aprovado com ressalva de plataforma (HARNESS-015 BLOCKED) |
| Passo 22 executado integralmente | sim, reprovado | EVAL-HML-002 |
| Passo 23 concluído | sim, reprovado | [hardening-report](../homologation/hardening-report.md), final-regression-001, EVAL-HML-003 |
| Correções obrigatórias tratadas | parcialmente | HOM-FAIL-001 e HOM-FAIL-003 tratadas; HOM-FAIL-002 (paralelismo) não corrigível |
| Release Candidate aprovada independentemente | **não** | EVAL-HML-003 REPROVADA |
| Ausência de falhas obrigatórias conhecidas | **não** | CT-HML-006, CT-HML-008, CT-HML-003 FAIL; CT-HML-002 BLOCKED |

**Gate de entrada: FALHA.** As etapas 7.22 (integração definitiva), 7.25–7.26 (baseline definitiva e encaminhamento à auditoria) e 7.28 (tag) não foram executadas.

## 4. Diferenças depois da última homologação (Etapa 7.4)

`git log --oneline 1690765..f2356c2`: `3019488` (estado FND → IN_EVALUATION), `36872f1` (relatórios do Passo 23.2), `f2356c2` (merge do PR #42).

| Alteração | Classificação | Impacto | Validação necessária |
|---|---|---|---|
| `docs/features/FND-foundation/evaluations/EVAL-FND-002*` e evidências | relatório | nenhum no produto | nenhuma (relatório novo) |
| `docs/features/HML-homologation/evaluations/EVAL-HML-003*` e evidências | relatório | nenhum | nenhuma |
| `docs/validation/harness/evaluation-002*` | relatório | nenhum | nenhuma |
| `docs/homologation/final-regression-001*`, `HO-P232-001-handoff.md` | relatório / handoff | nenhum | nenhuma |
| `project-state.json` | Project State | FND `AWAITING_INTEGRATION`; checkpoint HML atualizado | `validate-state.mjs --summary` = 0 |

Nenhum código, configuração, infraestrutura, persistência, teste ou gate mudou depois do SHA homologado.

Mudanças desta consolidação (branch `docs/p24-1-release-consolidation`):

| Alteração | Classificação | Impacto | Validação necessária |
|---|---|---|---|
| `project-state.json`: FND `AWAITING_INTEGRATION` → `COMPLETED` (`state.mjs transition FND COMPLETED --pr …/pull/39 --integrated 8022823…`) | Project State | representa a realidade: EVAL-FND-002 APROVADA do candidato `8035afa`, integrado pelo PR #39; gates na `main` em EVAL-HML-003 passo 17 e §7 abaixo | `validate-state.mjs --summary` = 0 |
| `README.md` (situação, §12, §14, §16), `AGENTS.md` §1 | documentação | referências que ainda citavam o Passo 23.1 (FND sem avaliação, homologação pendente) | revisão do mantenedor |
| `docs/delivery/release-manifest.md`, este relatório | documentação nova | nenhum | revisão |
| `docs/changes/CHG-011-…` | proposta de alteração | registra NC-P232-01 sem tocar o EVAL-F04-002 | decisão do mantenedor |

## 5. Inventário dos artefatos obrigatórios (Etapa 7.5)

Conferido em `f2356c2` (`git ls-tree -r origin/main`).

| Artefato | Caminho real | Situação |
|---|---|---|
| Código do produto | `backend/`, `frontend/` | presente |
| README.md | `README.md` | presente; 5 categorias do brief (§2–§7 como rodar, §4 endereços, §5 credenciais, §12–§13 mapa e PRs, §11 decisões) |
| AGENTS.md | `AGENTS.md` (`CLAUDE.md` só importa o AGENTS.md) | presente |
| PRD | `docs/PRD.md` | presente: 8 features (FND + F01–F07), Provides/Consumes §21, grafo §22, waves §23, wave paralela W4 §24, critérios §25–§26 (66 XAC), fora de escopo §8, R01–R13 §32.1 |
| Grafo de dependências | `docs/product/dependency-graph.md`, PRD §22 | presente |
| Waves | PRD §23–§24 | presente |
| Specs, planos, contratos | `docs/features/<F>/{spec,plan,contract}.md` | presentes para FND e F01–F07 |
| Relatórios independentes | `docs/features/<F>/evaluations/EVAL-*.md` | 14 relatórios, ao menos 1 por feature |
| Project State | `project-state.json` | presente |
| Harness de subida / encerramento | `scripts/up.sh`, `scripts/down.sh` (+ `status`, `logs`, `seed`, `reset`, `db-sql`) | presentes |
| Quality gates | `scripts/gates.sh` (GATE-01..17) | presente |
| Testes automatizados | 56 classes `*Test`/`*IT` Java, 19 arquivos `.test.tsx`/`.spec.ts`, `tests/` | presentes |
| Seed | `backend/.../shared/seed/`, `identity/seed/`, `scripts/seed.sh` | presente |
| Gateway simulado | `backend/.../payments/domain/SimulatedGatewayRules.java` | presente |
| Links dos PRs da wave paralela | README §13 | presentes (#18, #21) |

Complementares: requisitos, arquitetura (`architecture.md`, `architecture/as-built.md`), ADR-001..012, documentação operacional, XFV-001, auditoria, harness, homologação, hardening e regressão final estão na `main`.

## 6. Relatórios, imutabilidade e estado (Etapas 7.8–7.10)

- Relatório mais recente por feature, SHA avaliado e PR: [manifesto §2](release-manifest.md#2-features). Todos **APROVADA**.
- `node scripts/governance/check-report-immutability.mjs` em `f2356c2`: `OK 1545 arquivo(s) protegido(s) íntegro(s)`.
- `git log --format="%h %ad" --date=iso -- <relatório>`: cada um dos 14 `EVAL-*`, XFV-001, harness evaluation-001/002 e final-regression-001 aparece em **exatamente 1 commit**.
- Exceção de evidência: o EVAL-F04-002 cita `evidence/EVAL-F04-002/gates/gates-console.log`, que nunca foi versionado (NC-P232-01, [CHG-011](../changes/CHG-011-f04-missing-gates-console-evidence.md)).
- Estado depois desta consolidação: `validate-state.mjs --summary` = 0, todas as features `COMPLETED`. `validate-state.mjs --final` = 1 com 3 inconsistências reais: checkpoints IC-W4 e HML `FAILED`; BLK-003 e BLK-006 abertos. Nenhuma delas pode ser mudada por esta etapa sem nova evidência.

## 7. Quality gates (Etapa 7.21)

| Campo | Valor |
|---|---|
| SHA | `f2356c20059bc072c4ab7f3531befc9b8b046e1f` (`main` remota, clone novo de `https://github.com/igorblopes/desafio-catraca.git` em `D:\Projetos\Fullcycle\catraca-p241-gates`, árvore limpa) |
| Comando | `./scripts/gates.sh` (perfil full) |
| Execução | `20261201t160655z-86b87b`, 2026-12-01T16:06:55Z → 16:14:36Z |
| Código de saída | **0** — 17/17 PASS, grupos G1–G7 PASS |
| Testes | backend unitários 277/277, ArchUnit 35/35, integração 251/251, concorrência/assíncrono 35/35; frontend 99/99; E2E Playwright 29/29; smoke de infraestrutura 19/19; tempos do gateway 10/10. **0 falhas, 0 ignorados** |
| Evidências | [summary.txt](consolidation-001/gates/summary.txt), [summary.json](consolidation-001/gates/summary.json) (cópia de `reports/latest/`) |

Os gates aprovam o código da `main` publicada; isso **não** é homologação nem avaliação independente. O código é idêntico ao de `1690765` (§4), homologado nos passos 1–17 do EVAL-HML-003.

## 8. Wave paralela, segurança e publicação (Etapas 7.14–7.17, 7.24)

**PRs da W4** (API pública do GitHub, 2026-12-01): ver [manifesto §4](release-manifest.md#4-wave-paralela-w4). Ambos `closed`/merged para `main`, listas de commits preservadas (8 e 7 commits), links no README §13. `first(F05)` 23:58:23Z **não** é anterior a `last(F04)` 22:19:25Z: paralelismo **não comprovado**. Não há conserto retroativo sem fabricar evidência.

**PRs pendentes:** nenhum aberto.

**Segurança:** GATE-14 (higiene de segredos) no §7; busca manual por `.env`, chaves privadas, tokens `ghp_`/`AKIA` nos arquivos versionados: nada encontrado. O único `*.env` versionado (`docs/features/F03-purchases/evaluations/evidence/EVAL-F03-001/timing/events.env`) contém só UUIDs de eventos de teste. Caminhos absolutos da máquina do desenvolvedor aparecem apenas em documentos e evidências históricos (handoffs, relatórios de avaliação, registros da W4), nunca em código, script ou configuração. As credenciais de demonstração do README §5 são as da seed local exigidas pelo brief.

**Estrutura:** um projeto por repositório; `artifacts/` está no `.gitignore`, mas 3 execuções antigas de gates (157 arquivos, Passo 07) continuam versionadas como evidência histórica; não foram removidas.

**Disponibilidade pública:** repositório público, `main` visível, PRs #18 e #21 acessíveis pela API sem autenticação. **Proteção da `main`:** `protected: false` (BLK-003).

## 9. Decisões do mantenedor

A versão não pode ser declarada pronta enquanto o critério "Paralelismo e entrega" do brief não estiver atendido. Esse é o único bloqueio que não depende de trabalho documental:

| # | Pendência | Opções | Recomendação |
|---|---|---|---|
| 1 | **BLK-006 / NC-A01** (paralelismo da W4) | (a) entregar com a não conformidade registrada (CHG-009 §9), aceitando o resultado ENTREGA NÃO APTA nesse critério; (b) executar uma wave paralela nova e real, planejada antes de começar, com duas sessões simultâneas e PRs próprios (CHG-009 §1–§3 descreve uma, suspensa por conflito com o grafo) | decisão do mantenedor; sem (b), nenhuma homologação futura aprova o passo 18 |
| 2 | **BLK-003** (proteção da `main`) | o mantenedor configura Settings → Rules → `main` ([quality-gates-report §12](../development/quality-gates-report.md)) | fazer antes da próxima homologação; custo baixo |
| 3 | **NC-P232-01** | CHG-011: aceitar a NC, ou nova avaliação da F04 com evidências completas | ver [CHG-011 §2](../changes/CHG-011-f04-missing-gates-console-evidence.md#2-opções-para-o-mantenedor) |
| 4 | **CT-HML-002** (separação de contexto) | declaração do mantenedor, em artefato novo, da origem das sessões de implementação e avaliação | só o mantenedor tem essa informação |
| 5 | Integração desta consolidação | PR da branch `docs/p24-1-release-consolidation` com merge commit, depois de revisar o diff | integrar: corrige referências e o estado da FND |

Depois das decisões 1–4, o próximo passo é uma **nova homologação independente** (Passo 22) na `main` resultante. Só com ela aprovada a baseline vai para a auditoria final e a tag `v1.0.0` pode ser considerada.

## 10. Resultado

**ENTREGA NÃO APTA.** O produto passou em todas as verificações funcionais da última homologação, a documentação e o estado estão consolidados com base nas evidências existentes, e o repositório é público. A entrega continua reprovada por critérios obrigatórios de engenharia (§9). Esta consolidação não aprova a própria entrega e não encaminha a baseline para a auditoria final.
