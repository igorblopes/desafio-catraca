# Relatório de estabilização e hardening — Passo 23.1

> Registro do **responsável pela estabilização** (papel de correção, [correction.md](../agents/correction.md)). Não é avaliação independente e **não aprova** as próprias correções: a verificação é das avaliações listadas no §16, em contexto separado. Não declara o produto homologado. Nenhum relatório `EVAL-*`, evidência de avaliação ou commit anterior foi alterado.

**Resultado: ESTABILIZAÇÃO PARCIAL.** A única falha técnica da homologação (HOM-FAIL-001, gates com saída 1 na `main`) foi corrigida e os gates oficiais passaram 17/17 na branch. A revisão de hardening (segurança, concorrência, transações, estados, assíncrono, persistência, indicadores, contratos, harness) **não encontrou defeito novo**, e por isso não houve alteração de código de produto. A versão **não** é apresentada como Release Candidate pronta porque continuam abertas falhas em critérios obrigatórios: o paralelismo da W4 (HOM-FAIL-002, BLK-006, não corrigível retroativamente) e a FND sem avaliação independente do código integrado (HOM-FAIL-003, depende de avaliador).

## 1. Baseline (7.1)

| Campo | Valor |
|---|---|
| Relatório de entrada | [EVAL-HML-002](../features/HML-homologation/evaluations/EVAL-HML-002-20261201.md) (veredito **REPROVADA**) e [HO-HML-001](../features/HML-homologation/handoffs/HO-HML-001-evaluation.md) |
| SHA homologado (Passo 22) | `80228231ea96debedbe3f936a99da7cff15534ff` |
| SHA da `main` no início | `8cf55d74077cc83756fa1475296edce8eda83514` (merge do PR #40: só acrescenta o EVAL-HML-002 e suas evidências) |
| Branch de trabalho | `fix/release-hardening`, a partir de `8cf55d7` |
| Alterações locais existentes | só `.catraca-all.bundle` não versionado (do mantenedor; não tocado) |
| Worktrees | nenhuma criada |
| Data (UTC) | 2026-12-01, 11:27–11:50 |
| Ferramenta / modelo | Claude Code (app desktop, Remote Control na máquina do mantenedor) / `claude-opus-5-5`; sessão `local_8a6dd962-1b9a-4a94-8630-3ede60231a12` |
| Independência | esta sessão não implementou nem avaliou nenhuma feature e não executou a homologação do Passo 22 (sessão `local_9398f004-…`) |
| Ambiente | Windows 11 Pro 10.0.26300, Git Bash, Docker 29.9.2, Compose 5.6.1, Node v26.13.0; Java, Maven, PostgreSQL e Playwright em containers |

## 2. Inventário das falhas (7.2)

| Falha | Passo oficial | Regra / critério | Features | Tipo | Severidade (7.3) | Evidência |
|---|---|---|---|---|---|---|
| HOM-FAIL-001 | 17 | AC-ENG-025 (gates verdes) | FND (harness), artefato do Passo 21.2 | problema operacional | HIGH (gates incorretos na `main`) | EVAL-HML-002 §11; CI #148–#150 vermelhas ([ci-runs.txt](hardening-001/ci/ci-runs.txt)) |
| HOM-FAIL-002 | 18 | AC-ENG-017, 018 (paralelismo pelos PRs) | F04, F05 | não conformidade de processo, histórica | HIGH (critério obrigatório do brief; BLK-006 crítico) | EVAL-HML-002 §12 (18.8); AUDIT-001 NC-A01 |
| HOM-FAIL-003 | 18 | AC-ENG-016, 020, 021 | FND | não conformidade de processo / impedimento de avaliação | HIGH (estado final reprovado) | EVAL-HML-002 §12 (18.4, 18.6) |
| HOM-FAIL-004 | 18 | AC-ENG-024 | — | não conformidade documental | LOW | EVAL-HML-002 §15 |
| CT-HML-002 (BLOCKED) | 18 | AC-ENG-012 (separação de contexto) | FND, F01–F03, F05–F07 | impedimento de avaliação (registro ausente) | MEDIUM | EVAL-HML-002 §16 |
| L-03 | — | reavaliação do harness | FND (harness) | impedimento de avaliação | HIGH (Passo 21 reprovado e não reavaliado) | EVAL-HML-002 §17; [harness evaluation-001](../validation/harness/evaluation-001.md) |
| ENV-01 / HARNESS-015 | todos | brief: Linux ou macOS | — | impedimento de ambiente | MEDIUM | EVAL-HML-002 §16 |
| BLK-003 | — | proteção da `main` | projeto | governança (fora do brief) | LOW para o brief; o PR #39 foi integrado com CI vermelha (#148/#149) | [ci-failed-runs.txt](hardening-001/ci/ci-failed-runs.txt) |

Os passos 1–16 (92 verificações funcionais, tempos oficiais, concorrência, contrato HTTP) passaram na homologação; não há falha de segurança, concorrência, temporal ou de regra de negócio a reproduzir. Nenhum item BLOCKED foi tratado como defeito do produto: CT-HML-002 e ENV-01 são lacunas de registro e de plataforma.

## 3. Reprodução e causa raiz (7.5, 7.6)

| Falha | Sintoma | Causa imediata | Causa raiz | Evidência | Grau |
|---|---|---|---|---|---|
| HOM-FAIL-001 | `./scripts/gates.sh` sai 1: GATE-01 "sem modo 100755 no Git: …/repro.sh" | `docs/validation/harness/correction-001/repro/repro.sh` tem shebang e está no índice com modo `100644` em `8022823` e `8cf55d7` | o arquivo foi criado no Windows (que não guarda o bit executável) no commit documental `a7f33f6`, **depois** do candidato `8035afa`; os gates do Passo 21.2 rodaram no candidato, não no último commit do PR; o PR #39 foi integrado com a CI vermelha (#148, #149), possível porque a `main` não tem proteção (BLK-003) | [repro-sh-mode-before-after.txt](hardening-001/gates/repro-sh-mode-before-after.txt) (`git ls-tree` nos três SHAs); CI #148–#150 | **comprovada** (reprodução determinística pelo índice do Git; a regra `cfg_sh_mode` está em `scripts/gates.sh`) |
| HOM-FAIL-002 | `check-parallelism.mjs` saída 1 | primeiro commit da F05 posterior ao último da F04 | a F05 começou depois da integração da F04 | AUDIT-001, EVAL-HML-001/002 | comprovada (histórico publicado) |
| HOM-FAIL-003 | `validate-state --final` = 1; FND `AWAITING_EVALUATION` | código da FND (`e98d4c9`/`8035afa`) integrado sem relatório | integração do PR #39 antes da avaliação independente pedida em [REQ-FND-20261201-8035afa](../features/FND-foundation/evaluations/requests/REQ-FND-20261201-8035afa.md) | `project-state.json`, EVAL-HML-002 18.4 | comprovada |
| HOM-FAIL-004 | README e AGENTS §1 diziam FND `COMPLETED` | texto do Passo 19 não atualizado no Passo 21.2 | atualização de estado sem revisão dos textos de situação | EVAL-HML-002 §15 | comprovada |
| Falhas antigas da CI (#125, #127, #129, #132, #136, #138, 30/11) | mesmo SHA ora verde, ora vermelho | não visível sem o artefato (logs exigem login) | **hipótese:** F-H21-01 (GATE-13 intermitente pelo CT-F07-017, corrigido no PR #39) ou download do Maven Central (já mitigado com retry no Dockerfile); não confirmada | [ci-failed-runs.txt](hardening-001/ci/ci-failed-runs.txt) | **hipótese** |

## 4. Matriz de impacto (7.7)

| Correção | Provedor | Consumidores | Contratos | Riscos | Reavaliação |
|---|---|---|---|---|---|
| modo `100755` do `repro.sh` | FND (harness / evidência do Passo 21.2) | nenhum código; GATE-01 | nenhum (conteúdo idêntico, blob `020c610…`) | nenhum: o arquivo fica fora de `docs/features/*/evaluations/` (GATE-15) e o GATE-02 já o analisava | não individual; coberta pela reavaliação do harness e pela nova homologação |
| textos de situação (README §topo e §16, AGENTS §1, as-built §15/§23) | documentação | leitores, avaliador | nenhum | nenhum | revisão na nova homologação (CT-HML-010) |
| checkpoint `HML` → `FAILED` com o EVAL-HML-002 | estado | `validate-state` | nenhum | nenhum (alinha o estado ao relatório real; não marca nada como aprovado) | não |

## 5. Plano de estabilização (7.4)

| Problema | Prioridade | Dependências | Estratégia | Testes necessários | Responsável |
|---|---|---|---|---|---|
| HOM-FAIL-001 | HIGH | — | `git update-index --chmod=+x` (recomendação do avaliador) | GATE-01 e gates completos na branch; de novo na `main` depois do merge | esta sessão (feito) |
| HOM-FAIL-004 | LOW | — | atualizar os textos com o estado real | — | esta sessão (feito) |
| Checkpoint HML | — | — | registrar o relatório real (`FAILED`) | `validate-state --summary` | esta sessão (feito); integrador confirma no PR |
| HOM-FAIL-003 | HIGH | nenhuma | avaliação independente da FND no candidato `8035afa` | contrato inteiro da FND | avaliador em sessão nova → integrador |
| L-03 | HIGH | merge desta branch (gates verdes na `main`) | nova execução do Passo 21 (`evaluation-002`) em clone limpo | roteiro do Passo 21 | avaliador do harness em sessão nova |
| HOM-FAIL-002 | HIGH | decisão do mantenedor | nenhuma ação técnica; histórico não pode ser reescrito; CHG-009 registrou a decisão de não criar wave nova | — | mantenedor |
| CT-HML-002 | MEDIUM | — | não inventar IDs de sessão; o mantenedor pode declarar a origem de cada implementação | — | mantenedor |
| ENV-01 | MEDIUM | máquina Linux/macOS/WSL 2 | executar reavaliação/homologação nessa plataforma | — | mantenedor / avaliador |
| BLK-003 | LOW (brief) | — | Settings → Rules: check "quality gates (full)" obrigatório (teria barrado o PR #39) | — | mantenedor |

## 6. Testes de regressão (7.8, 15.1)

| Falha | Teste | Resultado antes | Resultado depois | Evidência |
|---|---|---|---|---|
| HOM-FAIL-001 | GATE-01 `cfg_sh_mode` (já existente; é ele que detectou o defeito) | FAIL em `8022823` (EVAL-HML-002 `host/p17-gate01.txt`; CI #150) | PASS em `8a4526f` ("13 verificações") | [gate-01-config.txt](hardening-001/gates/gate-01-config.txt), [repro-sh-mode-before-after.txt](hardening-001/gates/repro-sh-mode-before-after.txt) |

Não foi criado teste novo: a verificação que reprova o defeito já existe e roda em todo `gates.sh`. A falha de processo (gates do candidato, não do último commit do PR) é coberta pela CI do PR; o que a deixou passar foi a ausência de proteção da `main` (BLK-003).

## 7. Hardening da segurança (8.1–8.7)

Inspeção de código mais sondagens contra o ambiente local `hardening` (porta 8180, banco novo, seed padrão). Roteiro: [probe.sh.txt](hardening-001/security/probe.sh.txt); saída: [probe-output.txt](hardening-001/security/probe-output.txt).

| Área | Risco | Verificação | Alteração | Resultado |
|---|---|---|---|---|
| Cadastro e perfil (8.1) | cliente escolher privilégio | `POST /api/auth/register` com `"role":"organizer"` no corpo → 201 com `role: participant`; o novo usuário recebe 403 em `/api/organizer/events`; `users_role_check` no banco | nenhuma | sem defeito |
| Senhas e chave | armazenamento | BCrypt para senhas e SHA-256 para a chave (README §5, `partner_credentials.key_hash`); nenhum valor em claro no log do `api` | nenhuma | sem defeito |
| Autorização e isolamento (8.2, 8.3) | R13 só na interface | Organizador B em evento de A: ler, editar, publicar, painel, check-in, cancelar → **404** `not_found` (6/6); participante em rotas de organizador → 403; visitante → 401; posse verificada no serviço (`lockOwnedForUpdate/Share` com `organizer_id`) | nenhuma | sem defeito |
| API Key (8.4) | chave dar acesso administrativo | sem chave e chave errada → 401 `{"error":"unauthorized"}`; chave em rota de organizador → 401; cadeias separadas por prefixo (`SecurityConfiguration`) | nenhuma | sem defeito |
| Entradas (8.5) | erro interno exposto, valores extremos | JSON malformado → 422 `invalid_request`; cartão de 15 dígitos → 422; `eventId`/`ticketId` não UUID → 404 do contrato; lotação 0 e 2147483648, preço −1 → 422; código de check-in de 10 KB → 422; nenhum 500 nem stack trace | nenhuma | sem defeito |
| Dados sensíveis (8.6) | cartão, senha, chave em log ou evidência | log completo do `api` após 5 rodadas e sondagens: 0 ocorrências da chave, das senhas, de 16 dígitos seguidos, de stack trace e de WARN/ERROR ([api-log-scan.txt](hardening-001/security/api-log-scan.txt)); banco guarda só `card_last4`; GATE-14: 0 segredos versionados | nenhuma | sem defeito |
| Dependências (8.7) | vulnerabilidade conhecida | `npm audit` raiz e `frontend/`: 0 vulnerabilidades ([npm-audit-root.json](hardening-001/dependencies/npm-audit-root.json), [npm-audit-frontend.json](hardening-001/dependencies/npm-audit-frontend.json)); OSV para `spring-boot`, `-actuator`, `-autoconfigure` 4.1.3: nenhum alerta ([osv-spring-boot-4.1.3.json](hardening-001/dependencies/osv-spring-boot-4.1.3.json)) | nenhuma | sem alerta; **limitação**: árvore transitiva do Maven não varrida (L-H03) |

## 8. Hardening da consistência e da concorrência (9.1–9.10)

### 8.1 Invariantes

| Invariante | Responsável | Mecanismo de proteção | Teste | Risco residual |
|---|---|---|---|---|
| ocupação = pending + confirmed ≤ lotação (INV-001..003) | `TicketPurchaseService` (F03) | `SELECT … FOR UPDATE` na linha do evento (`JdbcEventLocks`), contagem e INSERT na mesma transação `READ COMMITTED`, `lock_timeout` 5 s vira erro técnico | `PurchaseConcurrencyIT` (N=20 eventos, última vaga ×30), `PartnerApiConcurrencyIT` (2 rodadas + vitrine × API), campanha §8.2 | nenhum identificado |
| lotação nunca abaixo da ocupação | `EventManagementService` (F02) | mesmo lock exclusivo + `canChangeCapacity(occupied)` | `PurchaseConcurrencyIT.purchaseRacesWithCapacityReduction`, `manyPurchasesWithReductionSampled` | nenhum |
| preço histórico (INV-008) | F03 | preço lido sob o lock e gravado em `tickets.price_cents` | `purchasesRaceWithPriceChange`; receita R$ 350,00 no passo oficial (EVAL-HML-002 §7) | nenhum |
| vagas = 0 em evento cancelado; cancelamento irreversível (INV-004..006) | `TransactionalEventCancellationService` (F06) | lock exclusivo do dono; `UPDATE` em lote pending→cancelled, confirmed→refunded; constraint `events_cancelled_at_check` | `CancellationConcurrencyIT` (compras, pagamentos, check-ins, edições e 10 cancelamentos simultâneos) | nenhum |
| resposta tardia não reativa (INV-007) | `PaymentResultProcessor` (payments) | job `FOR UPDATE SKIP LOCKED` → evento `FOR SHARE` → `UPDATE … where status = 'pending'` | `PaymentAsyncIT` (ASYNC-05), `CancellationHttpIT` (0003 e 0004 depois do cancelamento), `DashboardHttpIT` | nenhum |
| uso único do ingresso (INV-009, 010, 015) | `TransactionalCheckInService` (F05) | evento `FOR SHARE` do dono + `UPDATE … where status = 'confirmed' and not checked_in`; releitura decide a mensagem | `CheckInConcurrencyIT` (2, 10×5, 20 simultâneos; corrida com confirmação) | nenhum |
| receita só de confirmed; check-ins só de confirmed (INV-012) | `JdbcDashboardMetrics` (F07) | uma consulta, um snapshot, `count/sum … filter` sobre `tickets` sem join que multiplique linhas | `DashboardConcurrencyIT`, `DashboardHttpIT` | `greatest(…, 0)` em vagas (trade-off do ADR-010, já registrado) |
| códigos únicos | banco | `tickets_code_key unique` | testes da F03 | nenhum |

Ordem de locks sem ciclo: compra, edição e cancelamento pegam só o lock do evento; o worker pega job → evento (`FOR SHARE`) e nenhum outro fluxo trava `payment_jobs` depois do evento (`grep` de `payment_jobs` fora de `payments/` só acha comentários). Nenhuma transação espera o gateway (o atraso é `payment_jobs.due_at`). Não há retry automático de compra.

### 8.2 Campanha de concorrência (9.3, 15.4)

Comando oficial (`scripts/eval/official-concurrency.sh --rounds 5`, ambiente `hardening`, modo padrão do gateway, cada rodada num evento novo de lotação 5). Saída: [run-1-output.txt](hardening-001/concurrency/run-1-output.txt); evidências por rodada em [run-1/](hardening-001/concurrency/run-1/) (logs do `api` versionados como `api-log.txt`). O script cria eventos de R$ 100,00, não R$ 10,00: o preço não interfere na disputa de vagas. Todas as rodadas executadas estão abaixo; nenhuma foi descartada.

| Rodada | Evento | HTTP 202 | HTTP 409 | Outros | Convergência (5 confirmed e 0 vagas) | Resultado |
|---|---|---:|---:|---:|---|---|
| R1 | `bd48d605…` | 5 | 25 | 0 | 6,99 s após o fim do disparo | PASS |
| R2 | `9206d88b…` | 5 | 25 | 0 | 6,95 s | PASS |
| R3 | `34363ef0…` | 5 | 25 | 0 | 6,95 s | PASS |
| R4 | `38d99272…` | 5 | 25 | 0 | 6,89 s | PASS |
| R5 | `ce7fea4b…` | 5 | 25 | 0 | 6,96 s | PASS |

Em cada rodada também: 25 corpos `{"error":"sold_out"}`, 5 `pending`, 5 ingressos no banco iguais aos `ticketId` dos 202, 25 `purchase.rejected reason=sold_out` no log, compra extra = 409. A convergência inclui o atraso de 2–5 s do gateway e o polling de 500 ms. Cinco rodadas sem falha **não** provam ausência de corrida; a garantia vem do protocolo de locks (§8.1), testado também com N=20 nos gates.

Web × API, edição × compra, compra × cancelamento, check-in × cancelamento e check-in concorrente: cobertos pelos testes da §8.1, executados no GATE-16 (35/35) desta branch. Não foram repetidos manualmente.

## 9. Assíncrono, estados, persistência e indicadores (10, 11)

| Área | Verificação | Alteração | Resultado |
|---|---|---|---|
| Tempos do gateway | GATE-17: 10/10 dentro dos limites oficiais; EVAL-HML-002 §6 (0001 em 3,65 s; 0003 aos 30–40 s) | nenhuma | sem defeito |
| Lento não bloqueia rápido | `PaymentAsyncIT.slowDoesNotBlockFast` (GATE-16) | nenhuma | sem defeito |
| Transições | só `TicketLifecycle` escreve em `tickets` (GATE-05); `UPDATE` condicional por estado de origem; constraint `tickets_checked_in_status_check` | nenhuma | sem defeito |
| Respostas duplicadas | job com `ticket_id` como chave primária e estado `done`; a segunda aplicação acha o ingresso fora de `pending` e grava `ignored_not_pending` | nenhuma | sem defeito |
| Falha de processamento | job fica `scheduled` e é retomado (`attempts`); compra e job nascem na mesma transação, sem reserva órfã | nenhuma | limitação do MVP já documentada (worker em processo) |
| Persistência | constraints de status, lotação ≥ 1, preço > 0, unicidade de código, chave e e-mail; 1 migration integrada não editada | nenhuma | sem defeito |
| Painel | uma consulta por evento, filtrada por dono; matriz de estados do §11.3 do pedido coberta por `DashboardHttpIT` e pelo passo oficial (EVAL-HML-002 §7) | nenhuma | sem defeito |

## 10. Contratos (12)

Precedência observada na sondagem: chave ausente + corpo inválido → 401; corpo inválido + evento inexistente → 422; evento inexistente → 404 `event_not_available`; ingresso inexistente → 404 `ticket_not_found`; esgotado → 409 `sold_out` (campanha). Corpos iguais ao contrato fixo da F04. Precedência do check-in (R10) coberta por `CheckInRules` e pelos passos 11–14 da homologação. Nenhum contrato alterado.

## 11. Operacional (13)

| Área | Verificação | Resultado |
|---|---|---|
| Subida, seed, migrations, encerramento | `up.sh` do ambiente `hardening` READY em 21 s, seed OK, 1 migration; GATE-11 (seed 2×, sem linhas novas, smoke 19/19); `reset.sh --yes` só do ambiente `hardening` ao final | sem defeito |
| Quality gates | 17/17 PASS em `8a4526f` (§13); nenhum teste desabilitado; códigos de saída propagados (a falha do GATE-01 virou saída 1 na homologação) | sem defeito; o GATE-01 cumpriu o papel |
| Testes instáveis | F-H21-01 (CT-F07-017) corrigido no PR #39; nesta execução GATE-13 29/29; falhas antigas da CI sem diagnóstico (§3, hipótese) | ver L-H02 |
| Desempenho | prazos oficiais cumpridos (GATE-17, campanha, EVAL-HML-002) | nenhuma ação |
| Observabilidade | logs estruturados com `eventId`/`ticketId` (`purchase.accepted/rejected`, `checkin.result`, `tx.lock_timeout`, `authz.denied`), sem dados sensíveis | nenhuma ação |

## 12. Alterações (14.1)

| Alteração | Classificação | Justificativa | Risco | Benefício |
|---|---|---|---|---|
| `8a4526f` modo `100755` em `repro.sh` | correção operacional (obrigatória) | AC-ENG-025: gates verdes na `main` | nenhum (só modo) | `gates.sh` volta a sair 0 |
| README, AGENTS, as-built | alteração documental | HOM-FAIL-004 | nenhum | texto igual ao estado real |
| `project-state.json` checkpoint `HML` | alteração documental de estado | registrar o EVAL-HML-002 | nenhum | `validate-state` reflete a homologação |
| `docs/homologation/**` | registro e evidências | este relatório | nenhum | rastreabilidade |

Rejeitado: qualquer mudança de código de produto (nenhum defeito encontrado), atualização de dependências (nenhum alerta), nova wave para "provar" paralelismo (o mantenedor já decidiu em CHG-009 e não há trabalho real elegível).

## 13. Quality gates (15.5)

| Comando | SHA | Início–fim (UTC) | Saída | Resultado | Evidência |
|---|---|---|---|---|---|
| `./scripts/gates.sh` (perfil full) | `8a4526fceea939c1620696737fca852909eff84c` (branch ainda com o nome provisório `fix/HML-homologation-remediation`) | 11:29:11–11:36:47 | **0** | `PASS — BASELINE ATUAL`, 17/17 | [gates-output-8a4526f.txt](hardening-001/gates/gates-output-8a4526f.txt), [summary-8a4526f.txt](hardening-001/gates/summary-8a4526f.txt) |
| `./scripts/gates.sh` (perfil full) | `ab13617170524579574b402a9333ad5b92c988de` (candidato) | 11:43:47–11:51:16 | **0** | `PASS — BASELINE ATUAL`, 17/17, mesmas contagens | [gates-output-ab13617.txt](hardening-001/gates/gates-output-ab13617.txt), [summary-ab13617.txt](hardening-001/gates/summary-ab13617.txt) |

Nas duas execuções o resumo marca "árvore COM alterações não commitadas" só por causa do arquivo não versionado `.catraca-all.bundle` do mantenedor (`git status --porcelain` = `?? .catraca-all.bundle`); nenhum arquivo versionado estava alterado.

Testes: 277 unitários, 35 ArchUnit, 251 integração, 35 concorrência/assíncrono, 99 frontend, 29 E2E = **726 executados, 726 aprovados, 0 reprovados, 0 ignorados**; smoke de infraestrutura 19/19; tempos do gateway 10/10. A segunda linha foi acrescentada depois do commit candidato, junto com o handoff.

## 14. Regressão (24.4)

| Categoria | Testes executados | Aprovados | Reprovados | Evidência |
|---|---:|---:|---:|---|
| Backend unitário + ArchUnit + integração | 563 | 563 | 0 | GATE-04/05/06 |
| Concorrência e assíncrono (backend) | 35 | 35 | 0 | GATE-16 |
| Frontend | 99 | 99 | 0 | GATE-09 |
| E2E | 29 | 29 | 0 | GATE-13 |
| Concorrência oficial (HTTP) | 5 rodadas | 5 | 0 | §8.2 |
| Sondagens de segurança e contrato | 28 | 28 conforme esperado | 0 | [probe-output.txt](hardening-001/security/probe-output.txt) |

Cross-feature: a matriz do Passo 18 é exercitada pelos testes `XAC-*` dos gates; não foi reexecutada item a item (L-H04).

## 15. Impacto por feature (16, 24.6)

| Feature | Último relatório | Mudança realizada | Contrato afetado | Reavaliação necessária |
|---|---|---|---|---|
| FND | EVAL-FND-001 (`2dd9630`) | nenhuma nesta etapa (o `repro.sh` não é código da FND); código de `8035afa` ainda sem avaliação | FND (por causa do PR #39, não desta etapa) | **sim**: EVAL-FND-002 no candidato `8035afa` |
| F01–F07 | EVAL-*-mais recente APROVADA | nenhuma | nenhum | não |
| Harness | evaluation-001 (REPROVADO) | modo de um arquivo de evidência | — | **sim**: `evaluation-002` |
| Homologação | EVAL-HML-002 (REPROVADA) | — | — | **sim**: EVAL-HML-003 |

## 16. Reavaliações necessárias

Em ordem; cada uma em sessão nova, sem contexto desta, com relatório novo:

1. **Avaliação independente da FND** no candidato `8035afac42f3623b706aceb00c75a05333006598`, pelo pacote [REQ-FND-20261201-8035afa](../features/FND-foundation/evaluations/requests/REQ-FND-20261201-8035afa.md) → `EVAL-FND-002`. Pode começar já (não depende desta branch). Aprovada, o integrador leva a FND a `COMPLETED` pelo `state.mjs`.
2. **Reavaliação do harness (Passo 21)** em clone limpo da `main` **depois do merge desta branch**, de preferência em Linux, macOS ou WSL 2 (HARNESS-015/ENV-01) → `docs/validation/harness/evaluation-002.md`.
3. **Nova homologação oficial (Passo 22)** em clone limpo, depois de 1 e 2 → `EVAL-HML-003`.

Resultado previsível da 3, sem decisão nova do mantenedor: o passo 18 continuará **FAIL** por HOM-FAIL-002 (paralelismo da W4), porque o critério do brief é obrigatório e a aceitação da não conformidade em CHG-009 não o transforma em atendido; `validate-state --final` continuará 1 enquanto IC-W4 estiver `FAILED` e BLK-006/BLK-003 abertos. CT-HML-002 continuará BLOCKED salvo declaração do mantenedor sobre a origem das implementações.

## 17. Limitações (24.8)

- **Não conformidade obrigatória aberta:** HOM-FAIL-002 / BLK-006 (paralelismo da W4). Não é melhoria futura: o critério do brief não está atendido.
- **Pendente de avaliador:** HOM-FAIL-003 (FND), Passo 21 (harness).
- **L-H01** Plataforma: só Windows + Git Bash (ENV-01).
- **L-H02** As falhas da CI de 30/11 não foram diagnosticadas: os logs do GitHub Actions exigem login e não há `gh` na máquina; a hipótese do §3 só se confirma pelos artefatos dessas execuções ou pela CI desta branch.
- **L-H03** Dependências do backend: só os artefatos Spring Boot 4.1.3 foram consultados no OSV; a árvore transitiva resolvida pelo Maven não foi varrida (o harness não tem ferramenta para isso e acrescentar uma seria dependência nova).
- **L-H04** Cenários concorrentes além da compra oficial e a matriz cross-feature foram verificados pelos testes automatizados dos gates e por inspeção, não reexecutados manualmente.
- **L-H05** As sondagens de segurança cobrem amostras, não todas as rotas e combinações.
- **BLK-003** sem proteção da `main`; foi ela que permitiu integrar o PR #39 com a CI vermelha.

## 18. Versionamento (24.9)

| Campo | Valor |
|---|---|
| Branch | `fix/release-hardening` |
| SHA original (homologado) | `80228231ea96debedbe3f936a99da7cff15534ff` |
| Base da branch | `8cf55d74077cc83756fa1475296edce8eda83514` |
| Commits | `8a4526f` fix(harness): mark correction-001 repro.sh as executable in Git · commit documental com este relatório, evidências, textos e estado · commit com a evidência dos gates no SHA final (ver handoff) |
| SHA candidato | último commit **sem evidência** da branch, registrado no [handoff](HO-HARDENING-001-handoff.md) |
| Pull Request | a abrir pelo mantenedor (esta sessão não tem `gh`) |
| Documentos | este relatório; [HO-HARDENING-001-handoff.md](HO-HARDENING-001-handoff.md); evidências em [hardening-001/](hardening-001/) |

## 19. Resultado final

**ESTABILIZAÇÃO PARCIAL.**

Corrigido: HOM-FAIL-001 (gates voltam a sair 0) e HOM-FAIL-004 (textos de situação); checkpoint HML registrado como `FAILED`. Hardening sem defeito novo. Continuam abertos HOM-FAIL-002 (obrigatório, decisão do mantenedor), HOM-FAIL-003 e a reavaliação do harness (avaliadores independentes). Nada aqui é aprovação independente.
