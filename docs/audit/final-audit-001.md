# FINAL-AUDIT-001 — Auditoria final da entrega publicada (Passo 24.2)

> **Veredito definitivo: CATRACA — ENTREGA REPROVADA.** O produto publicado na `main` `f5df8cd` passou, em clone limpo e com os tempos oficiais do gateway, nos passos 1 a 17 do Fluxo do avaliador, e os quality gates passaram 17/17. A entrega continua reprovada por um critério obrigatório do brief que não pode ser compensado: a wave paralela (W4) não comprova simultaneidade (o primeiro commit do PR #21 é posterior ao último commit do PR #18). Esta é uma avaliação interna de prontidão, não uma decisão da Full Cycle. Relatório imutável: uma nova auditoria gera `final-audit-002`. Evidências em [`final-audit-001/`](final-audit-001/).

## 1. Identificação

| Campo | Valor |
|---|---|
| Projeto | Catraca — desafio Full Cycle |
| URL pública | <https://github.com/igorblopes/desafio-catraca> |
| Branch | `main` |
| SHA final avaliado | `f5df8cd40b117822c191ee5d90eacce8bf5f28e9` (merge do PR #43, 2026-12-01T17:58:41Z) |
| URL do commit | <https://github.com/igorblopes/desafio-catraca/commit/f5df8cd40b117822c191ee5d90eacce8bf5f28e9> |
| Data | 2026-12-01, 17:59–18:21 UTC (execução) |
| Ferramenta | Claude Code, sessão em nuvem própria (thread de projeto do claude.ai), sem acesso de escrita ao GitHub |
| Modelo | `claude-opus-5-5` (modelo configurado da sessão) |
| Ambiente | Ubuntu 24.04.5 LTS (Linux 6.18), Docker 29.9.3 / Compose 5.7.1, Git 2.43.0, Node v22.23.5; Chromium do Playwright do host para a interface |
| Papel | auditor independente: não participou de nenhuma implementação, correção, avaliação ou consolidação anteriores |
| Branch que registra este relatório | `docs/p24-2-final-audit` (base `f5df8cd`); a `main` avaliada **não** foi alterada |

### 1.1 Adaptação do ambiente de nuvem (declarada)

A rede do container de nuvem passa por um proxy com inspeção TLS. Para que os builds dentro do Docker baixassem dependências, as imagens base foram recriadas **localmente, com as mesmas tags**, acrescentando só o certificado do proxy (JDK, Node e Playwright), e o Maven usou um espelho local com cache e novas tentativas (`MVNW_REPOURL`/`MAVEN_ARGS`). Nenhum arquivo do repositório foi alterado (`git status --porcelain` vazio antes e depois dos gates: `p17/gates-sha.txt`, `p17/tree-after-gates.txt`); nada disso muda código, configuração ou tempos do produto. Arquivos em [`tools/env/`](final-audit-001/tools/env/). Não foram usados `.env`, configurações nem bancos de execuções anteriores.

## 2. Verificação pública e baseline (Etapas 5.1, 5.2, 5.13)

| Verificação | Resultado | Evidência |
|---|---|---|
| Clone anônimo por HTTPS (sem credencial; a sessão não tem conta GitHub vinculada) | PASS | `git clone https://github.com/igorblopes/desafio-catraca` em duas pastas novas |
| Branch `main`, README, histórico e refs de PR (`refs/pull/1..43/head`) acessíveis | PASS | `git ls-remote` às 17:59:26Z |
| API pública `branches/main` e páginas dos PRs #18 e #21 sem autenticação | PASS | navegador integrado: `branches/main` → `f5df8cd`; PR #21 "Merged", 7 commits |

| Referência | SHA | Correspondência |
|---|---|---|
| SHA informado no início do Passo 24.2 (fim do Passo 24.1) | `f2356c20059bc072c4ab7f3531befc9b8b046e1f` | **diverge**: a `main` andou um merge (PR #43) |
| Origem da divergência | `f2356c2..f5df8cd` = 4 commits do PR #43 (`docs/p24-1-release-consolidation`) | só `README.md`, `AGENTS.md`, `project-state.json`, `docs/changes/CHG-011…`, `docs/delivery/*`; nenhum código, script, migration ou configuração |
| Último SHA homologado (EVAL-HML-003, REPROVADA) | `1690765a267037550c89bb1a44980b08cce449ff` | código idêntico a `f5df8cd` (`git diff --name-only 1690765 f5df8cd` só fora de código), mas **não** é o SHA publicado |
| `main` remota no início (17:59:26Z) | `f5df8cd40b117822c191ee5d90eacce8bf5f28e9` | = avaliado |
| SHA do clone usado na homologação | `f5df8cd40b117822c191ee5d90eacce8bf5f28e9` | = avaliado |
| `main` remota depois da homologação (18:20:46Z) | `f5df8cd40b117822c191ee5d90eacce8bf5f28e9` | = avaliado ([final-sha-check.txt](final-audit-001/final-sha-check.txt)) |

Como nenhuma homologação integral estava vinculada ao SHA `f5df8cd`, o fluxo completo do Passo 22 foi executado nesta auditoria (§5).

## 3. Estrutura, README e especificação (Etapas 5.3–5.5)

Conferido no `f5df8cd` ([structure.txt](final-audit-001/p18/structure.txt), [spec-audit.txt](final-audit-001/p18/spec-audit.txt), script próprio [`spec-audit.mjs`](final-audit-001/tools/spec-audit.mjs)).

| Item | Resultado | Observado |
|---|---|---|
| Código, README, AGENTS.md (com up/down/gates e mapa), CLAUDE.md apontando para o AGENTS.md | PASS | `backend/`, `frontend/`; AGENTS.md linhas 83–91; CLAUDE.md só importa `@AGENTS.md` |
| PRD, grafo, waves, fora de escopo | PASS | `docs/PRD.md` (FND + F01–F07, §21–§24, §8), `docs/product/dependency-graph.md`; W4 = F04 ∥ F05 |
| Spec, plano, contrato por feature | PASS | 8 pastas (FND, F01–F07) com `spec.md`, `plan.md`, `contract.md`, `evaluations/` |
| Harness, seed, testes, gateway simulado | PASS | `scripts/*.sh`, seed em toda subida, 726 testes executados (§6), `SimulatedGatewayRules` |
| R01–R13 citadas em critérios | PASS | 13/13 regras aparecem em linhas de critério (AC/XAC) do PRD |
| Dependências com critério cross-feature | PASS | 22 DEP (DEP-001..022), todas citadas por ao menos um XAC |
| Critérios da feature mapeados no próprio contrato | PASS | 107 AC de feature (AC-FND/AC-F01..F07) presentes no contrato da feature; os 26 AC-ENG são transversais |
| XAC em pelo menos um contrato | PASS | 65/65 |
| README: como rodar, endereços, credenciais, mapa (com PRs #18 e #21), decisões (stack, R07, assíncrono, isolamento) | PASS | §2–§7, §4, §5, §12–§13, §11.1–§11.4; nenhum link relativo quebrado no README nem no AGENTS.md; comandos e credenciais usados literalmente no fluxo (§5) |

## 4. Avaliações, imutabilidade e Project State (Etapas 5.6–5.8)

### 4.1 Resultado das features

| Feature | Último relatório | Status no estado | Resultado |
|---|---|---|---|
| FND | [EVAL-FND-002](../features/FND-foundation/evaluations/EVAL-FND-002-20261201.md) (`8035afa`) | COMPLETED | PASS — APROVADA, 0 itens não aprovados |
| F01 | [EVAL-F01-001](../features/F01-identity/evaluations/EVAL-F01-001-20261129.md) (`1863881`) | COMPLETED | PASS — APROVADA |
| F02 | [EVAL-F02-001](../features/F02-events/evaluations/EVAL-F02-001-20261129.md) (`0ba8a30`) | COMPLETED | PASS — APROVADA |
| F03 | [EVAL-F03-001](../features/F03-purchases/evaluations/EVAL-F03-001-20261129.md) (`a366b93`) | COMPLETED | PASS — APROVADA |
| F04 | [EVAL-F04-002](../features/F04-partner-api/evaluations/EVAL-F04-002-20261130.md) (`b00037f`) | COMPLETED | PASS — APROVADA (com NC de evidência, §4.4) |
| F05 | [EVAL-F05-002](../features/F05-check-in/evaluations/EVAL-F05-002-20261130.md) (`b00037f`) | COMPLETED | PASS — APROVADA |
| F06 | [EVAL-F06-001](../features/F06-cancellation/evaluations/EVAL-F06-001-20261130.md) (`f4735f8`) | COMPLETED | PASS — APROVADA |
| F07 | [EVAL-F07-001](../features/F07-dashboard/evaluations/EVAL-F07-001-20261130.md) (`cf98056`) | COMPLETED | PASS — APROVADA |

Cada relatório mais recente tem `evaluatedAt`, `evaluatedCommit`, `agentTool`, `agentModel`, `independentContext: yes` e veredito por item, sem linha FAIL/BLOCKED/NOT_RUN ([latest-reports.txt](final-audit-001/p18/latest-reports.txt)). Nenhum relatório antigo aprovado substitui um posterior reprovado (F04-001 e F05-001 foram seguidos de -002; FND-001 de FND-002).

### 4.2 Imutabilidade

`git log --format="%h %ad" --date=iso -- <relatório>` para todos os relatórios ([report-git-log.txt](final-audit-001/p18/report-git-log.txt)): os **14** relatórios `EVAL-*`, XFV-001, harness evaluation-001/002, final-regression-001, audit-001, documentation-review-001 e consolidation-001 aparecem em **exatamente 1 commit**. `check-report-immutability.mjs`: `OK 1545 arquivo(s) protegido(s)` ([immutability.txt](final-audit-001/p18/immutability.txt)).

Duas exceções investigadas, **fora** do conjunto de relatórios de avaliação: `docs/audit/remediation-001.md` (`c6a83cc` + adendo §11 em `2b9326b`, só acréscimo) e `docs/homologation/hardening-report.md` (`ab13617` + `255e1bc`, uma linha de tabela reescrita e outra acrescentada). Ambos são registros de correção, não avaliações independentes; não violam o critério do brief, mas ficam como observação (OBS-02).

### 4.3 Project State

`validate-state.mjs --summary` = **0**: 8 features `COMPLETED`, caminho do relatório mais recente correto e existente, W0–W6 concluídas. `validate-state.mjs --final` = **1**: checkpoints IC-W4 e HML `FAILED`, BLK-003 e BLK-006 (crítico) `OPEN` ([validate-state-final.txt](final-audit-001/p18/validate-state-final.txt)). O estado é coerente com os vereditos e **não** oculta a pendência obrigatória: ele declara aberta a falha de paralelismo.

### 4.4 Evidência citada inexistente

O EVAL-F04-002 (linha 55) cita `evidence/EVAL-F04-002/gates/gates-console.log`, ausente do repositório (`.gitignore` ignora `*.log`). A mesma pasta versiona `summary.txt`, `summary.json` e XML do JUnit, que sustentam o resultado do item. Registrado no CHG-011 (proposta, sem decisão). Classificação desta auditoria: não conformidade documental (NC-F02), que não derruba o critério do brief "veredito por item com evidência".

## 5. Homologação — Fluxo do avaliador (Etapa 5.10)

Clone novo de `f5df8cd` em pasta vazia, sem `.env`, sem containers nem volumes prévios (`p01/docker-before-up.txt`). Passos 2–16 executados por script próprio desta auditoria ([`tools/hml242.mjs`](final-audit-001/tools/hml242.mjs)): interface por Playwright (testids do frontend) e API por HTTP, com os cartões, valores, prazos e mensagens do brief; o passo 15 executa o comando `seq 30 | xargs -P 30 … curl` literal do brief. Gateway no modo padrão (`SPRING_PROFILES_ACTIVE=default,seed`, nenhuma variável de atraso). Linha do tempo em `flow/timeline.jsonl`, 55 verificações em `flow/checks.jsonl` (**0 falhas**), respostas em `flow/http.jsonl`, telas em `flow/screens/`.

| Passo oficial | Resultado | Evidência |
|---|---|---|
| 1 | PASS | `./scripts/up.sh` código 0, `READY` (438 s com cache vazio; seed `OK`); 3 contas da seed logam pela interface com o papel certo e a chave do parceiro responde 200 (`p01/`, `p17/after-up2-seed.txt`) |
| 2 | PASS | E1 (2, R$ 100,00, mês seguinte) `draft`; vitrine deslogada e `GET /api/partner/events` sem E1 |
| 3 | PASS | data de ontem → "A data de início precisa estar no futuro."; nada criado |
| 4 | PASS | API: `availableSeats` 2, `priceCents` 10000; vitrine com "R$ 100,00" e "2 vagas disponíveis" |
| 5 | PASS | conta nova por `/register`; compra `…0001` na vitrine; "Meus ingressos" Pendente a 135 ms e Confirmado a 3,9 s, com evento, status e código C1 |
| 6 | PASS | `…0004` pela API → 202 `pending`; `availableSeats` 0 |
| 7 | PASS | 18 ms depois: 409 `sold_out`; participante vê "Ingressos esgotados" a 89 ms |
| 8 | PASS | aos 45,06 s: T2 `declined`, `availableSeats` 1; T3 `…0001` → `confirmed` em 2,9 s |
| 9 | PASS | lotação 1 recusada ("A lotação não pode ficar abaixo das vagas já ocupadas.", continua 2); R$ 150,00 e 3 aceitos; T4 confirmado; painel 3/0/0/0/R$ 350,00/0 |
| 10 | PASS | C1 "Entrada liberada"; C1 "Ingresso já utilizado"; C2 "Ingresso não confirmado"; `ZZZZZZZZ` "Ingresso inválido para este evento"; painel Check-ins 1 |
| 11 | PASS | lista de B sem E1; B no endereço de E1: "Evento não encontrado"; E2 de B (1, R$ 20,00) publicado e comprado (C3); participante: "Acesso negado"; deslogado: tela de login; nenhum dado de E1 exibido; C3 em E1 "Ingresso inválido para este evento" |
| 12 | PASS | E3 (5, R$ 50,00); T5 `…0003` e T6 `…0001` → 202; T6 `confirmed` a 2,1 s; E3 cancelado pela página a 2,2 s da compra de T5 |
| 13 | PASS | E3 fora da vitrine e da API; compra → 404 `event_not_available`; T6 `refunded` e T5 `cancelled` 141 ms após o cancelamento; gestão: "Evento cancelado não pode ser editado." sem formulário |
| 14 | PASS | aos 45,04 s de T5: `cancelled`; C6 "Evento cancelado"; painel E3 0/0/0/0/R$ 0,00/1 |
| 15 | PASS | E4: `5 202` / `25 409`, painel Confirmados 5 e Vagas 0 em 4,9 s; E5: idem, 4,3 s; banco: 5 `confirmed` em cada (`flow/p15-*`, `flow/db-tickets-by-event.txt`) |
| 16 | PASS | 3 rotas × (sem cabeçalho, chave errada) → 401 `unauthorized`; `"cardNumber":"123"` → 422 `invalid_request`; ticket inexistente → 404 `ticket_not_found` |
| 17 | PASS | `./scripts/gates.sh` código 0, 17/17 (§6); `./scripts/down.sh` código 0, `docker ps` vazio, `localhost:8080` recusa conexão em `/`, `/api/health` e `/api/partner/events`; nova subida código 0 em 15 s, seed `OK`; 3 logins e chave do parceiro válidos; compra `…0001` em evento novo confirmada em 3,4 s (`p17/`) |
| 18 | **FAIL** | especificação, relatórios, imutabilidade, estado, AGENTS.md e README conferidos (§3–§4), mas o paralelismo da wave W4 não é comprovado (§7) |

## 6. Quality gates (Etapa 5.11)

| Campo | Valor |
|---|---|
| SHA | `f5df8cd40b117822c191ee5d90eacce8bf5f28e9`, árvore limpa |
| Comando | `./scripts/gates.sh` (perfil full, comando oficial do README §6 e do AGENTS.md) |
| Execução | `20261201t181227z-f1059d`, 18:12:27Z → 18:19:46Z |
| Código de saída | **0** — `Resultado: PASS`, 17/17, grupos G1–G7 PASS |
| Testes executados | backend unitários 277, ArchUnit 35, integração 251, concorrência/assíncrono 35, frontend 99, E2E 29 = **726, 0 falhas, 0 ignorados**; smoke 19/19; tempos oficiais do gateway 10/10 |
| Evidências | [gates-output.txt](final-audit-001/p17/gates-output.txt), [summary.txt](final-audit-001/p17/summary.txt), [summary.json](final-audit-001/p17/summary.json) |

## 7. Paralelismo (Etapa 5.9)

Fonte: commits dos PRs (`refs/pull/18/head`, `refs/pull/21/head` do remoto público) e API/páginas públicas do GitHub ([w4-prs-git.txt](final-audit-001/p18/w4-prs-git.txt)).

| PR | Branch | Commits | Primeiro commit | Último commit | Merge na `main` |
|---|---|---|---|---|---|
| [#18](https://github.com/igorblopes/desafio-catraca/pull/18) F04 | `feature/F04-partner-api` | 8 | `7a2ff75` 2026-11-29T22:01:23Z | `78d5cd3` 2026-11-29T22:19:25Z | `1149585` 22:31:52Z (merge commit) |
| [#21](https://github.com/igorblopes/desafio-catraca/pull/21) F05 | `feature/F05-check-in` | 7 | `0f88384` 2026-11-29T23:58:23Z | `b98a07b` 2026-11-30T10:16:28Z | `3a3efe6` 2026-11-30T10:25:03Z (merge commit) |

| Condição | Resultado |
|---|---|
| Branches separadas, PRs mergeados com lista de commits preservada, links no README §13 | PASS |
| `first(F04) 22:01:23Z < last(F05) 10:16:28Z` | verdadeiro |
| `first(F05) 23:58:23Z < last(F04) 22:19:25Z` | **falso** |
| Base da F05 | `0f88384` descende de `1149585` (merge da F04): a F05 começou depois de a F04 estar integrada |

**FAIL.** A condição temporal do brief não é atendida e a F05 partiu de uma `main` que já continha a F04. A não conformidade (BLK-006, NC-A01) foi aceita formalmente pelo mantenedor no CHG-009 §9, mas aceitar o registro não satisfaz o critério obrigatório.

## 8. Veredito por categoria (Etapa 5.14)

| Categoria | Resultado | Evidência |
|---|---|---|
| Ambiente e harness | PASS | passos 1 e 17; subida em clone limpo sem passo extra; down sem porta nem container; nova subida com seed; modo simulado sem chave |
| Produto e regras de negócio | PASS | passos 2–14 (R01–R13 exercitadas no fluxo) |
| Contrato da API | PASS | passos 4, 6–8, 13, 16; `flow/http.jsonl` |
| Concorrência | PASS | passo 15 (duas rodadas 5×202/25×409, banco com 5 confirmados cada) + GATE-16 |
| Segurança | PASS | passo 11 (isolamento R13 em lista, URL direta, participante e visitante), passo 16 (401), GATE-14 |
| Cancelamento | PASS | passos 12–14 |
| Indicadores | PASS | painéis dos passos 9, 10, 14 e 15 batem com o estado dos ingressos |
| Quality gates | PASS | §6 |
| Especificação | PASS | §3 |
| Avaliação e estado | PASS | §4 (com NC-F02 documental e o estado declarando BLK-006 aberto) |
| Paralelismo e entrega | **FAIL** | §7 |
| Disponibilidade pública | PASS | §2 |

## 9. Governança

- **Rastreabilidade:** PRD → spec/plano/contrato → relatórios → estado, conferida por script (§3, §4).
- **Independência:** todos os relatórios declaram contexto independente e sessão do avaliador; os handoffs de implementação não registram o ID da sessão do implementador, então a separação é declarada e não verificável por artefato (mesma limitação do EVAL-HML-003 CT-HML-002). Esta auditoria rodou em sessão nova de nuvem, sem acesso às máquinas e worktrees do implementador.
- **Imutabilidade:** §4.2.
- **Project State:** §4.3.
- **Pull Requests:** #18 e #21 mergeados por merge commit; o PR #21 tem o corpo do template sem preenchimento (OBS-03). `main` sem proteção de branch (BLK-003, registrado pelo projeto).
- **Paralelismo:** §7, FAIL.

## 10. Limitações e não conformidades

| ID | Tipo | Descrição | Encaminhamento |
|---|---|---|---|
| NC-F01 | **não conformidade obrigatória** | paralelismo da W4 não comprovado (critério "Paralelismo e entrega"; BLK-006, NC-A01, CHG-009 §9). Não é corrigível retroativamente sem fabricar evidência | Passo 23: a única saída legítima é uma nova wave de duas ou mais features **sem aresta entre si**, com trabalho real, implementada em branches simultâneas e PRs próprios, com `first(X) < last(Y)` para todos os pares, avaliação independente e integração; depois, nova homologação e `final-audit-002` |
| NC-F02 | não conformidade documental | evidência `gates-console.log` citada no EVAL-F04-002 inexistente (CHG-011, proposta) | decisão do mantenedor no CHG-011 |
| NC-F03 | consequência | `validate-state.mjs --final` = 1 (IC-W4 e HML `FAILED`; BLK-003 e BLK-006 abertos) | se resolve com NC-F01 e com nova homologação aprovada |
| OBS-01 | governança | `main` sem regra de proteção (BLK-003); merges anteriores sem esperar a CI | mantenedor configura a regra |
| OBS-02 | observação | `remediation-001.md` e `hardening-report.md` têm 2 commits (registros de correção, não avaliações) | nenhum; prefira artefato novo para adendos |
| OBS-03 | observação | corpo do PR #21 é o template vazio | nenhum (o PR e os commits estão preservados) |
| L-01 | limitação do ambiente | adaptação de rede da nuvem (§1.1); sem impacto no código e nos tempos | — |
| L-02 | verificação não realizada | ID de sessão do implementador não verificável (§9); reexecução item a item dos contratos não feita (o fluxo, os gates e os relatórios cobrem o comportamento) | — |
| L-03 | fora do escopo do brief | deploy, pagamento real, e-mail, mobile, cadastro de organizador, mais de um ingresso por compra, tempo real | aceito pelo brief |

Nenhum requisito obrigatório pendente é tratado aqui como melhoria futura.

## 11. Veredito definitivo

**CATRACA — ENTREGA REPROVADA**

Existe pelo menos um requisito obrigatório não atendido: o paralelismo comprovado de uma wave (NC-F01). Tudo o mais que o brief exige foi comprovado na versão publicada `f5df8cd`: produto (passos 1–17 PASS, em Linux, tempos oficiais), gates 17/17, especificação, avaliações, imutabilidade, estado e disponibilidade pública. A entrega **não** está pronta para submissão; nenhuma submissão à Full Cycle foi feita ou é declarada aqui. Encaminhamento: Passo 23 (NC-F01, e decisões do CHG-011 e do BLK-003), depois nova homologação integral na `main` resultante e nova auditoria final.

## 12. Observação do responsável pela entrega

> Esta seção é uma **declaração do responsável pela entrega (Igor, mantenedor)**, acrescentada em 2026-12-01 depois da auditoria, a pedido dele. **Não é achado do auditor** e não altera o veredito (§11), as tabelas, as medições nem os fatos das seções 1 a 11.

**Declaração do responsável: projeto ENTREGUE, com falha registrada na wave paralela W4.** Igor registra o projeto como **entregue**. A única falha é a wave paralela da W4, que não pôde ser comprovada: segundo Igor, entre a F04 e a F05 foi necessário um ajuste para que os quality gates passassem. Todo o restante foi feito e validado, e o produto funciona. Igor aceita a não conformidade do paralelismo (NC-F01 / NC-A01 / BLK-006), conforme registrado no [CHG-009 §9](../changes/CHG-009-parallel-wave-w7.md).

A situação "entregue" é decisão do responsável e fica separada do veredito do auditor, que não muda.

**O que o histórico git confirma.** A ordem dos commits na `main` é compatível com a declaração:

| Horário (UTC, 2026-11-29) | Commit | Fato |
|---|---|---|
| 22:19:25Z | `78d5cd3` | último commit da F04 (PR #18) |
| 22:31:52Z | `1149585` | merge do PR #18 (F04) |
| 23:27:37Z | `7649906` | `chore(gates)`: GATE-01 deixa de rodar `bash -n` nas evidências de avaliação ([CHG-006](../changes/CHG-006-gate01-evidence-syntax.md); execuções de gates reprovadas `20261129t231615z-9b6d28` e `20261129t232020z-f90659`); entra pelo PR #19, mergeado às 23:44:15Z |
| 23:39:21Z e 23:46:33Z | `f5bc57b`, `f6e3ad9` | correção da corrida no teste `listingMatchesStorefront`, que reprovava o GATE-06 ([CHG-007](../changes/CHG-007-f04-listing-test-race.md)); PR #20, mergeado às 23:53:15Z (`452ce15`) |
| 23:58:23Z | `0f88384` | primeiro commit da F05 (PR #21), feito sobre `452ce15`, isto é, sobre a `main` já com os dois ajustes |

O PR #23 (`fix/main-quality-gates`, retentativa de downloads do Maven Central no build, mergeado em 2026-11-30T11:07:27Z) é **posterior** ao merge da F05 (10:25:03Z) e não faz parte dessa sequência.

**O que não é verificável.** O histórico mostra que os ajustes de gates (CHG-006 e CHG-007) aconteceram entre o merge da F04 e o início da F05, e que a F05 partiu da `main` com esses ajustes. Ele **não** prova que o ajuste foi a causa de a F05 não ter começado em paralelo com a F04: nenhum artefato registra a decisão de esperar os gates, e a F04 já estava com o último commit feito (22:19:25Z) e mergeada antes do primeiro ajuste. A relação de causa é, portanto, declaração do responsável e não fato verificado por esta auditoria.

**Efeito sobre o veredito.** Nenhum. A declaração de entrega e a aceitação da não conformidade são decisões do responsável e ficam registradas aqui; para o auditor, o critério obrigatório de paralelismo continua não atendido e o veredito permanece **CATRACA — ENTREGA REPROVADA**.
