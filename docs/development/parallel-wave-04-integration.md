# Wave W4 — relatório de integração (F04 ∥ F05)

> Relatório do **integrador** (Passo 15). Registra a integração, as verificações do integrador e o estado consolidado. **Não é avaliação independente** e não substitui os relatórios `EVAL-*`: o checkpoint IC-W4 continua dependendo de um avaliador com contexto próprio ([§19](#19-reavaliações-e-encaminhamento-ao-ic-w4)). Documento operacional da wave: [parallel-wave-04.md](parallel-wave-04.md). Registro de paralelismo: [parallel-wave-04-evidence.md](parallel-wave-04-evidence.md).

**Resultado: WAVE INTEGRADA — AGUARDANDO VALIDAÇÃO INDEPENDENTE**, com uma não conformidade registrada: o **paralelismo exigido pelo brief não foi comprovado** (BLK-006, [§7](#7-histórico-de-paralelismo)).

## 1. Identificação da wave

| Campo | Valor |
|---|---|
| Wave | W4 (paralela, [PRD §24](../PRD.md#24-estratégia-de-paralelização)) |
| Features | F04 — API de parceiros · F05 — Check-in de participantes |
| Papel desta sessão | Integrador ([docs/agents/integrator.md](../agents/integrator.md)) |
| Ferramenta | Claude Code (thread de projeto do claude.ai, Remote Control na máquina do mantenedor, Windows 11 + Git Bash, Docker 29.9.2) |

## 2. Data

2026-11-30, de 11:08 a ~11:40 UTC.

## 3. Baseline

| Item | Valor |
|---|---|
| `wave-3-done` (`parallelWave.baseCommit`) | `a55a47352e5203561e63b082a4fd3c132a591b6d` (tag anotada no origin) |
| Merge-base F04 × baseline | `a55a473` (a branch avançou por fast-forward até `b354484`, só documentos e estado, antes do primeiro commit) |
| Merge-base F05 × `main` | `b98a07b` (a branch avançou por fast-forward de `a55a473` até `452ce15`, que **já contém a F04 integrada** e o EVAL-F04-001) |
| `main` validada | `eb3ab42fb12b22e7c193825391c26528a45b21cb` (merge do PR #23) |

Alterações na `main` entre a baseline e o fim da wave, todas por PR com merge commit:

| PR | Merge | Data (UTC) | Conteúdo | Impacto na W4 |
|---|---|---|---|---|
| #14, #15 | `9af8f52`, `5ae9f71` | 2026-11-29 20:50, 21:02 | documentos da W4 | nenhum (só docs) |
| #16 | `6079e7a` | 21:47 | EVAL-F03-001 | nenhum (só docs) |
| #17 | `b354484` | 21:56 | estado: F03 `COMPLETED`, F04/F05 `READY` | nenhum (só estado) |
| **#18** | **`1149585`** | **22:31:52** | **F04** | — |
| #19 | `c488076` | 23:44 | EVAL-F04-001 + CHG-006 (GATE-01 ignora `bash -n` em evidências de avaliação) | gate; nenhum código de produto |
| #20 | `452ce15` | 23:53 | `fix/F04-flaky-listing-test` (CHG-007): só `PartnerApiContractIT` | teste; nenhum código de produto |
| **#21** | **`3a3efe6`** | **2026-11-30 10:25:03** | **F05** | — |
| #22 | `ebaac11` | 10:41 | EVAL-F05-001 | nenhum (só docs/estado) |
| #23 | `eb3ab42` | 11:07 | `fix/main-quality-gates`: novas tentativas de download do Maven Central no `backend/Dockerfile` | build; nenhum código de produto |

Nenhum commit inesperado; nenhuma alteração fora de escopo nas branches (ver [§9](#9-commits-avaliados-e-correspondência-com-o-código)).

## 4. Features integradas

| Feature | Commit candidato | Gates no candidato | Avaliação | PR | Pendências |
|---|---|---|---|---|---|
| F04 | `33094de4e3e5c518936d951341c53df28df70aab` | full 17/17 PASS (`20261129t221345z-d78805`, HO-F04-001) | EVAL-F04-001 APROVADA_PARCIALMENTE (20 PASS, CT-F04-021 BLOCKED) | [#18](https://github.com/igorblopes/desafio-catraca/pull/18) merged | CT-F04-021 (XAC-F04-F05-002) → IC-W4 |
| F05 | `12a191fb51745980125764a13dcfd48718b9b4f1` | full 17/17 PASS (`20261130t100918z-515125`, HO-F05-001) | EVAL-F05-001 APROVADA (12/12 PASS) | [#21](https://github.com/igorblopes/desafio-catraca/pull/21) merged | CT-F05-012 (XAC-F04-F05-001): reexecução no IC-W4 ([§21](#21-estado-consolidado)) |

## 5. Branches

| Feature | Branch | Worktree | Último commit do PR |
|---|---|---|---|
| F04 | `feature/F04-partner-api` (apagada no origin após o merge; local preservada) | `D:/Projetos/Fullcycle/catraca-f04` | `78d5cd3` |
| F05 | `feature/F05-check-in` (apagada no origin após o merge; local preservada) | `D:/Projetos/Fullcycle/catraca-f05` | `b98a07b` |
| Integração (esta sessão) | `chore/integrate-wave-4` (de `eb3ab42`, só docs/estado/evidências) | worktree de validação `D:/Projetos/Fullcycle/catraca-int-w4` (detached em `eb3ab42`, ambiente `int-w4`, porta 8090) | — |

Como a integração é por merge commit, os commits individuais das duas branches continuam na `main` mesmo sem as branches.

## 6. Pull Requests

| Feature | PR | Base ← head | Estado | Merge na `main` | Data do merge (UTC) | Método |
|---|---|---|---|---|---|---|
| F04 | https://github.com/igorblopes/desafio-catraca/pull/18 | `main` ← `feature/F04-partner-api` | merged | `114958542163726e9e4de31f7db0bbd461d62d8e` | 2026-11-29T22:31:52Z | merge commit |
| F05 | https://github.com/igorblopes/desafio-catraca/pull/21 | `main` ← `feature/F05-check-in` | merged | `3a3efe659dca2155e3696503fcf985eed816b527` | 2026-11-30T10:25:03Z | merge commit |

Os dois merges foram feitos pelo mantenedor **antes** desta sessão (e antes das respectivas avaliações independentes, ver [§13](#13-desvios-de-processo-e-correções)). O Passo 15 não refez merges: as etapas 7.44–7.47 viraram auditoria do que foi integrado e validação da `main` resultante. Estado `merged` e lista de commits conferidos na API do GitHub em 2026-11-30T11:09:26Z.

## 7. Histórico de paralelismo

Fonte oficial: lista de commits dos PRs na API do GitHub, por `node scripts/governance/check-parallelism.mjs --github igorblopes/desafio-catraca --pr F04=18 --pr F05=21 --json docs/development/evidence/parallel-wave-04-prs.json` (datas do committer, UTC). Código de saída **1**. JSON: [evidence/parallel-wave-04-prs.json](evidence/parallel-wave-04-prs.json).

| Informação | F04 | F05 |
|---|---|---|
| Número do PR | #18 | #21 |
| Branch de origem | `feature/F04-partner-api` | `feature/F05-check-in` |
| Primeiro commit | `7a2ff7543be372b0e3f6aa0c37ad7d24eb11d186` | `0f88384c2538565ec384450fda52b346db1d4f90` |
| Data do primeiro commit | 2026-11-29T22:01:23Z | 2026-11-29T23:58:23Z |
| Último commit | `78d5cd36fc453b72199df77e8a1c34fbe9cc347d` | `b98a07b1c7dee2772e8542c73a0cec8ba18d897d` |
| Data do último commit | 2026-11-29T22:19:25Z | 2026-11-30T10:16:28Z |
| Commits no PR | 8 (6 de implementação/teste + 2 documentais) | 7 (5 de implementação/teste + 2 documentais) |
| Período | 22:01 → 22:19 de 29/11 | 23:58 de 29/11 → 10:16 de 30/11 |

| Condição do brief | Valores | Resultado |
|---|---|---|
| `first(F04) < last(F05)` | 22:01:23Z < 10:16:28Z (+1 dia) | **verdadeira** |
| `first(F05) < last(F04)` | 23:58:23Z < 22:19:25Z | **falsa** |

**Não conformidade (BLK-006, crítico para HML/entrega, aberto).**

- **Causa:** a F05 só começou depois que a F04 foi implementada (22:19Z) e integrada (22:31:52Z). As sessões dos Passos 13 e 14 não rodaram ao mesmo tempo; a F05 partiu de `452ce15`, que já continha a F04. O PR #20 (correção de teste da F04, 23:46Z) é um PR separado e não entra na lista de commits do PR #18.
- **Histórico preservado:** nenhuma data alterada, nenhum commit vazio, retroativo ou "de sobreposição", nenhum rebase de branch publicada. Correções posteriores não foram usadas para simular paralelismo.
- **Impacto:** AC-ENG-016 / PRD §24.3 não é atendido pela W4; a entrega final não pode declarar o paralelismo comprovado. O funcionamento e as avaliações de F04 e F05 não são afetados.
- **Encaminhamento:** decisão do mantenedor pela gestão de alterações. Opção que respeita o grafo de dependências: F06 e F07 dependem só de F01–F03 para **começar** (`dependsOn`); F07 depende de F06 apenas para **validar** (`validationDependsOn`). Uma wave paralela genuína F06 ∥ F07 é possível, mas exige alterar PRD §13/§24, o [dependency-graph](../product/dependency-graph.md) e as waves do estado (W5/W6) **antes** de começar, sem inventar retroativamente a W4. Nada disso foi alterado nesta sessão.

## 8. Relatórios individuais

| Feature | Relatório | Data | Ferramenta / modelo | Sessão do avaliador | Contrato | PASS | FAIL | BLOCKED | NOT_RUN | Veredito |
|---|---|---|---|---|---|---|---|---|---|---|
| F04 | [EVAL-F04-001](../features/F04-partner-api/evaluations/EVAL-F04-001-20261129.md) | 2026-11-29 22:33–23:05Z | Claude Code (nuvem) / `claude-opus-5-5` | `session_01F7PWCQqeu5gU7fxYG2e4dU` | 0.2.0 | 20 | 0 | 1 (CT-F04-021, IC-W4) | 0 | APROVADA_PARCIALMENTE |
| F05 | [EVAL-F05-001](../features/F05-check-in/evaluations/EVAL-F05-001-20261130.md) | 2026-11-30 10:26–10:36Z | Claude Code (Remote Control) / `claude-opus-5-5` | `cse_01F7PWCTDJxfHZNNVevZCcUV` | 0.2.0 | 12 | 0 | 0 | 0 | APROVADA |

- **Independência:** os dois relatórios declaram sessão nova, worktree detached no candidato e handoff do implementador usado só para localizar comandos; as sessões dos avaliadores diferem das de implementação (HO-F04-001: app desktop; HO-F05-001: thread própria). O mesmo modelo foi usado, o que a governança permite (AGENTS.md §15).
- **Evidências:** cada item aponta arquivos em `evaluations/evidence/EVAL-F0x-001/`, presentes no repositório.
- **Imutabilidade:** `git log --follow` mostra um único commit por relatório (`95dd684` para EVAL-F04-001, `b2cffb7` para EVAL-F05-001); `node scripts/governance/check-report-immutability.mjs` = 0 (686 arquivos protegidos íntegros em `eb3ab42`); GATE-15 PASS. Nenhum relatório foi editado nesta sessão.

## 9. Commits avaliados e correspondência com o código

| Comparação | Resultado |
|---|---|
| `git diff --stat 33094de eb3ab42 -- backend frontend scripts tests docker-compose*.yml package.json` | só código da F05 (módulo `checkin`, `frontend/src/features/checkin`, 1 linha em `App.tsx`, E2E da F05), `PartnerApiContractIT` (+8, PR #20), `scripts/gates.sh` (+1/−1, CHG-006) e `backend/Dockerfile` (PR #23). **Nenhuma linha de produção da F04** (`partnerapi`) nem dos módulos compartilhados mudou |
| `git diff --stat 12a191f eb3ab42 -- …` (mesmos caminhos) | só `backend/Dockerfile` (PR #23) |
| `git diff --stat a55a473 eb3ab42 -- identity tickets events resources pom.xml package*.json docker-compose*.yml` | vazio: segurança, módulos compartilhados, migrations, dependências e Compose intocados pela wave |

Análise de impacto das mudanças posteriores às avaliações (todas fora do código de produto): teste de F04 mais estável (espera `payment_jobs` agendados), exclusão de evidências de avaliação do `bash -n` do GATE-01, novas tentativas de download no build da imagem. Nenhuma muda comportamento avaliado; **não há reavaliação individual exigida**. A avaliação adicional pendente é a do IC-W4, que já estava prevista.

## 10. Ordem de integração

Executada pelo mantenedor: **F04 primeiro (PR #18), F05 depois (PR #21)**. Justificativa a posteriori, pelos critérios do [documento operacional §21](parallel-wave-04.md#21-estratégia-de-integração-passo-15): a F04 tem a menor superfície compartilhada (só `partnerapi.web`, `package.json` com 1 script e README), nenhuma migration, nenhuma mudança de segurança; a F05 toca o frontend (seção da página de gestão) e a escrita em `tickets` (via `TicketLifecycle.markCheckedIn`). Como a F05 partiu de uma `main` que já continha a F04, a "atualização da segunda branch" (7.46) foi um fast-forward sem conflito e sem reescrita de histórico.

## 11. Conflitos textuais

Nenhum. A branch da F05 foi criada/avançada a partir de `452ce15` (já com F04), então o PR #21 não teve conflito com a `main`. Arquivos alterados pelos dois PRs: `README.md` (seções próprias: "API de parceiros (F04)" e "Check-in (F05)") e `project-state.json` (só a entrada de cada feature, via `state.mjs`).

### Matriz de alterações compartilhadas

| Arquivo ou componente | F04 | F05 | Risco | Resolução |
|---|---|---|---|---|
| Ingresso (`tickets`, `TicketView`, `TicketRows`) | só lê (`TicketQueries`) | só lê; escreve por `TicketLifecycle.markCheckedIn` | baixo | nenhum arquivo alterado; `checked_in` do esquema V1_001 é a única representação |
| `TicketWriteRepository` | — | — (usa o UPDATE condicional existente da FND) | baixo | inalterado |
| Interfaces `api`/`spi` (`PurchaseService`, `TicketQueries`, `TicketLifecycle`, `EventLocks`, `EventQueries`) | consome | consome | médio se editadas | inalteradas (diff vazio) |
| `SecurityConfiguration`, `PartnerKeyFilter` | não | não | alto se editada | inalteradas; prefixos `/api/partner/**` (chave) e `/api/organizer/**` (sessão ORGANIZER) já fechados na FND |
| Tratadores de erro | `PartnerErrorMapper` em `partnerapi.web` | `CheckInErrorHandler` em `checkin.web` | médio (semântico) | advices restritos ao próprio controller; contrato literal de erro conferido em 7.37 |
| Migrations | nenhuma | nenhuma | baixo | só `V1_001__base_schema.sql` |
| `application*.yml`, Compose, `.env.example` | não | não | baixo | inalterados |
| `pom.xml`, lockfiles | não | não | baixo | inalterados; `package.json` raiz: script `eval:concurrency` (F04) |
| Página de gestão / rotas do frontend | não | 1 linha em `App.tsx` + `registerCheckInSection` | baixo | ponto de extensão da F02; lista de seções da F02 intacta (Vitest 80/80) |
| Testes | `identity/*IT` ajustados para rota existente (`131cc64`) | testes só em `checkin` | baixo | nenhum teste desabilitado |
| `README.md` | seção própria | seção própria | médio (textual) | sem conflito |
| `project-state.json` | entrada F04 | entrada F05 | médio (textual) | sem conflito; `validate-state` = 0 |

## 12. Conflitos semânticos

| Cenário | Análise | Invariante / contrato | Teste | Resolução |
|---|---|---|---|---|
| A — representação do check-in | F05 grava só `checked_in`/`checked_in_at` pelo UPDATE condicional (`status = 'confirmed' and not checked_in`); não existe estado `used`; F04 devolve `checkedIn` de `TicketView.checkedIn()` | INV-009, INV-010 · CT-F04-021, CT-F05-012 | 7.25, 7.26, 7.30, 7.33 | sem conflito |
| B — segurança | nenhuma das duas alterou a configuração; chave e sessão não se substituem | INV-011, INV-014 · CT-F04-006, CT-F05-009 | 7.31, 7.37 | sem conflito |
| C — persistência | nenhuma migration; uma única coluna `checked_in` | — | gates (Flyway em banco limpo) + 7.49 (banco existente reiniciado) | sem conflito |
| D — concorrência | check-in em T-10 própria (`READ COMMITTED`, lock S no evento via `EventLocks.lockOwnedForShare`, UPDATE condicional, releitura em corrida); compra pela API usa o `PurchaseService` da F03 (lock X no evento) | INV-001, INV-009 · CT-F04-019, CT-F05-008 | 7.32, 7.33, 7.34, GATE-16 | sem conflito |
| E — ocupação | F04 lê vagas de `EventQueries` (ocupação derivada de `tickets` pending+confirmed); F05 não muda `status`, logo não muda a ocupação | INV-002, INV-003 · CT-F04-020 | 7.28, 7.29, 7.36 | sem conflito |

Revisão arquitetural: a F04 é adaptador puro (`PurchaseService.purchase(PurchaseCommand.partner(…))`, `TicketQueries`, `EventQueries`; sem SQL, transação, lock, gateway ou gerador de código próprios; `participant_id` nulo e `buyer_email` gravado). A F05 consome identidade (`Actor` com papel ORGANIZER, verificação no serviço), propriedade e estado do evento (`lockOwnedForShare` com o dono no `WHERE`, 404 antes de ler o ingresso), ingressos da F03 (`findByCode`), aplica a precedência R10 como função pura (`CheckInRules`) e já reconhece `cancelled` (regra 2, exercitada por fixture no EVAL-F05-001). Nenhuma duplicação de regra.

## 13. Desvios de processo e correções

| Desvio | Fato | Impacto | Tratamento |
|---|---|---|---|
| Merge antes da avaliação | PR #18 integrado às 22:31:52Z, EVAL-F04-001 das 22:33 às 23:05Z; PR #21 às 10:25:03Z, EVAL-F05-001 das 10:26 às 10:36Z (5º e 6º casos no projeto) | a `main` recebeu código ainda não avaliado | código integrado = candidato avaliado ([§9](#9-commits-avaliados-e-correspondência-com-o-código)); ambos aprovados; registrado aqui |
| Paralelismo | [§7](#7-histórico-de-paralelismo) | AC-ENG-016 | BLK-006 |
| Correções de código nesta sessão | nenhuma | — | — |

Falhas encontradas pelo integrador: nenhuma no produto. A primeira rodada do roteiro cross-feature ([evidence/wave-04-integration/cross-feature-run1/all.txt](evidence/wave-04-integration/cross-feature-run1/all.txt)) teve 9 FAIL, todas **erros do próprio roteiro**, corrigidos sem mudar o critério:

| FAIL da 1ª rodada | Causa | Correção no roteiro |
|---|---|---|
| chave de API na rota de check-in → 403 (esperava 401) | POST sem sessão e sem token CSRF é recusado pelo CSRF antes da autenticação | duas verificações: sem token = 403, com token CSRF e sem sessão = 401; nos dois casos o ingresso não muda |
| "outros = 409 sold_out" = 1 | `grep -c` contou linhas, e os corpos concatenados formam uma linha | contar ocorrências (`grep -o`) |
| redução de lotação → 409 (esperava 422) | o contrato da F02 define **409** `capacity_below_occupied` (CT-F02, spec §20) | expectativa corrigida para 409 |
| cadastro → 422 e 4 falhas em cascata | nome com "ã" enviado pelo `curl` do Git Bash com codificação inválida (mesmo cadastro com nome ASCII → 201) | nome ASCII |

## 14. Decisões arquiteturais

Nenhum ADR novo ou alterado; nenhum contrato, gate ou spec alterado. Decisões de integração:

1. F04 vai a `AWAITING_CROSS_FEATURE` (pendência CT-F04-021 já registrada pelo avaliador).
2. F05 vai a `AWAITING_CROSS_FEATURE` com a pendência **CT-F05-012 → IC-W4** acrescentada pelo integrador. O item passou no EVAL-F05-001, mas no candidato; o PRD §24.4 (passos 4 e 5) exige que o IC-W4 o reexecute na `main` com as duas integradas e que F04 e F05 só vão a `Concluída` depois disso. O próprio EVAL-F05-001 (§7) diz que não substitui o IC-W4.
3. Checkpoint `IC-W4` → `IN_PROGRESS` (verificações do integrador feitas; falta a avaliação independente). `parallelWave.pullRequests` e `parallelWave.evidence` preenchidos.
4. Evidência de paralelismo em `docs/development/evidence/parallel-wave-04-prs.json` (caminho previsto em [parallel-wave-04-evidence.md §3](parallel-wave-04-evidence.md#3-como-coletar); a governança §12 cita `parallel-wave-evidence.json`, nome genérico).

## 15. Resultados dos gates

| Versão | SHA | Comando | Código | Resultado | Evidência |
|---|---|---|---|---|---|
| Candidato F04 | `33094de` | `./scripts/gates.sh` | 0 | 17/17 PASS (implementador) e GATE-04/05 PASS (avaliador) | HO-F04-001, EVAL-F04-001 §2 |
| Candidato F05 | `12a191f` | `./scripts/gates.sh` | 0 | 17/17 PASS (implementador e avaliador) | HO-F05-001, EVAL-F05-001 (`20261130t102716z-395d2e`) |
| **`main` integrada** | **`eb3ab42`** | `./scripts/gates.sh` (perfil full, worktree detached limpa) | **0** | **17/17 PASS**: GATE-04 265/265, GATE-05 31 + 4 ignorados herdados, GATE-06 198/198, GATE-09 80/80, GATE-13 E2E 24/24, GATE-16 25/25, GATE-17 10/10 | execução `20261130t110939z-21ea4e`: [resumo](evidence/wave-04-integration/gates-main-eb3ab42-summary.txt), [console](evidence/wave-04-integration/gates-main-eb3ab42-console.txt) |

Os gates não foram reexecutados nos candidatos nesta sessão: os relatórios independentes já os rodaram no commit exato, e o que importa para a integração é a `main` resultante (7.48).

## 16. Resultados dos testes cross-feature

Roteiro do integrador ([run.sh.txt](evidence/wave-04-integration/run.sh.txt), [lib.sh.txt](evidence/wave-04-integration/lib.sh.txt)) em ambiente isolado na `main` `eb3ab42` (`CATRACA_ENV=int-w4`, porta 8090, volume, rede e containers próprios, gateway simulado com tempos oficiais, seed padrão), só HTTP real e SQL de leitura, sem fixtures nem mocks. 2ª rodada: **128 verificações, 0 FAIL** (11:19:36–11:22:49Z) — [saída completa](evidence/wave-04-integration/cross-feature/all.txt), um arquivo por cenário em [cross-feature/](evidence/wave-04-integration/cross-feature/).

| Etapa | Critério | Esperado | Observado | Resultado |
|---|---|---|---|---|
| 7.25 | Compra pela API → check-in → API (XAC-F04-F05-001/002) | 202 `pending`; `confirmed`, `checkedIn:false`; "Entrada liberada"; `checkedIn:true`; reuso "Ingresso já utilizado" | ZNNKY608: confirmado em 3,76 s; `{"status":"confirmed","checkedIn":true}` com mesmo código e evento; vagas 9 antes e depois; preço 5000, canal `partner` inalterados | PASS |
| 7.25 (página) | Check-in do código da API pela página de gestão | "Entrada liberada" na página | E2E `[CT-F05-012][XAC-F04-F05-001]` no GATE-13 da `main` | PASS |
| 7.26 | Ingresso da vitrine consultado pela API | consultável; `false → true`; código estável | confirmado em 3,74 s; aparece em `/api/me/tickets`; API `false` → check-in → `true` | PASS |
| 7.27 | Comprador de parceiro sem conta | sem conta criada, sem vínculo, check-in funciona | `users` 4 → 4; ingresso com e-mail do participante: `participant_id` nulo, fora de "Meus ingressos", detalhe 404; os dois check-ins "Entrada liberada" | PASS |
| 7.28 | Ocupação compartilhada (lotação 2, 0004 lento) | 0 vagas; 409 `sold_out` antes de 30 s; vitrine esgotada; `declined` após 45 s; 1 vaga; nova compra confirmada | tudo conforme; 409 aos 1 s; vitrine 409 `sold_out`; ainda `pending` logo após as recusas e `declined` na checagem dos 45 s; vagas 1; nova 0001 confirmada em 3,08 s | PASS |
| 7.29 | Check-in não libera vaga | ocupação e vagas inalteradas; 409 nos dois canais | lotação 2, 0 pendentes, 2 confirmados, ocupadas 2, vagas 0 antes e depois; vitrine 409 `sold_out`, API 409 `{"error":"sold_out"}` | PASS |
| 7.30 | Código de outro evento | "Ingresso inválido para este evento"; API inalterada; B libera em E2 | conforme; `checkedIn:false`, `confirmed`, `eventId`=E2; B: "Entrada liberada" | PASS |
| 7.31 | Isolamento entre organizadores | B sem acesso; participante/visitante recusados; ingresso intacto | E1 fora da listagem de B; gestão 404 sem nome; check-in de B 404; participante 403; visitante 401; chave de API na rota de check-in: 403 sem CSRF, 401 com CSRF; ingresso `confirmed`/`false`; A depois libera | PASS |
| 7.35 | Preço histórico | 10000, 10000, 15000; soma 35000; API 15000 | conforme | PASS |
| 7.36 | Lotação não cai abaixo da ocupação | rejeição antes e depois do check-in | 409 `capacity_below_occupied` nas duas tentativas; lotação 5 | PASS |
| 7.37 | Segurança da API | 401 sem chave/chave inválida nas 3 rotas; 401 > 422 > 404; chave não abre gestão; sessão não substitui chave; nada persistido | 6 × 401 `{"error":"unauthorized"}`; inválida+chave inválida 401; inválida+válida 422 `invalid_request`; evento inexistente 404 `event_not_available`; ingresso inexistente 404 `ticket_not_found`; chave em `/api/organizer` e `/api/me` 401; sessões de organizador e participante em `/api/partner` 401; total de ingressos inalterado | PASS |
| 7.38 | Regressão F01–F03 (smoke; suítes completas nos gates) | cadastro, perfis, logout, data passada, rascunho, publicação, propriedade, reserva, recusa, códigos únicos, isolamento de participantes | 201; `participant`; 403 na gestão; 204; 401 após logout; 422 data passada; rascunho fora da vitrine (404) e da API; publicar 200; B edita evento de A → 404; reserva imediata (5 → 4), recusa libera (→ 5); 0 códigos duplicados; outro participante → 404 | PASS |
| 7.24 / R10 | Mensagens e precedência | 5 mensagens literais | 1, 3 (pendente/recusado), 4, 5 exercitadas aqui e no EVAL-F05-001; 2 ("Evento cancelado") só por fixture no EVAL-F05-001 (CT-F05-004/007/011) | PASS isolado; **R11 real depende da F06** |
| 7.49 | Ciclo operacional | sobe, seed, chave, gateway, API, check-in, persistência, encerra limpo | `up.sh` READY (1 migration, seed OK); `down.sh` + `up.sh`: ZNNKY608 continua `checked_in=t` e a API devolve `checkedIn:true`; `down.sh`: 0 containers, 0 redes, porta livre — [49-lifecycle.txt](evidence/wave-04-integration/49-lifecycle.txt) | PASS |

Migrations: cenário A (banco limpo) coberto pelos gates (GATE-06/11/13 sobem do zero); cenário B (banco existente) coberto pela reinicialização acima. Não há migration nova na W4, então não há inicialização de `checkedIn` a validar.

## 17. Resultados dos testes concorrentes

Compras pela API (7.32, comando oficial `seq 30 | xargs -P 30 curl …`, eventos novos, lotação 5, R$ 10,00, cartão `4000000000000001`, modo padrão do gateway):

| Rodada | Lotação | Solicitações | 202 | 409 | Outros | Ingressos persistidos | Confirmados / vagas |
|---|---|---|---|---|---|---|---|
| R1 | 5 | 30 | 5 | 25 (25 corpos `{"error":"sold_out"}`) | 0 | 5 | 5 / 0 em ~4 s |
| R2 | 5 | 30 | 5 | 25 (25 corpos `{"error":"sold_out"}`) | 0 | 5 | 5 / 0 em ~4 s |

Entre canais (7.34, 15 vitrine + 15 API simultâneas, lotação 5): 3 web 202 + 2 API 202 = 5 aceites; 25 × 409 `sold_out`; 5 ingressos (`storefront`=3, `partner`=2); 5 jobs de pagamento = 5 ingressos (sem reserva órfã).

Check-in (7.33, ingressos comprados pela API, sessões autorizadas independentes):

| Cenário | Solicitações | Entradas liberadas | Rejeições | Estado final |
|---|---|---|---|---|
| 2 sessões do organizador A | 2 | 1 | 1 "Ingresso já utilizado" | API `confirmed`, `checkedIn:true`; vagas inalteradas |
| 10 simultâneas (2 sessões alternadas) | 10 | 1 | 9 "Ingresso já utilizado" | um único `checked_in_at` |

Complementos nos gates da `main`: GATE-16 25/25 (inclui `CheckInConcurrencyIT` e `PartnerApiConcurrencyIT`), GATE-17 10/10 tempos oficiais.

## 18. Regressões identificadas

Nenhuma. F01, F02 e F03 seguem verdes nos gates da `main` (unitários 265/265, integração 198/198, E2E 24/24, ArchUnit) e no smoke 7.38.

## 19. Reavaliações e encaminhamento ao IC-W4

- Reavaliação individual: **não exigida** (nenhum código de produto mudou depois dos candidatos avaliados, [§9](#9-commits-avaliados-e-correspondência-com-o-código)).
- **IC-W4 (obrigatório, pendente):** avaliador independente, em sessão nova, executa na `main` integrada o contrato inteiro da F04 (inclusive CT-F04-021) e o da F05 (inclusive CT-F05-012), com evidências próprias, e produz **EVAL-F04-002** e **EVAL-F05-002**. Pacotes: [REQ-F04-20261130-eb3ab42](../features/F04-partner-api/evaluations/requests/REQ-F04-20261130-eb3ab42.md) e [REQ-F05-20261130-eb3ab42](../features/F05-check-in/evaluations/requests/REQ-F05-20261130-eb3ab42.md). Este relatório é contexto, não evidência: o avaliador não deve apenas confirmá-lo.
- Com os relatórios aprovados: `state.mjs transition F04 COMPLETED --report …EVAL-F04-002…`, idem F05; checkpoint `IC-W4` → `PASSED` com o commit avaliado.

## 20. Commit integrado validado

`eb3ab42fb12b22e7c193825391c26528a45b21cb` (código idêntico ao do merge do PR #21 `3a3efe6`, salvo `backend/Dockerfile` do PR #23). O merge desta branch de integração na `main` só acrescenta documentos, evidências e estado.

## 21. Estado consolidado

| Feature | Status | Relatório mais recente | Pendências |
|---|---|---|---|
| FND, F01, F02, F03 | `COMPLETED` | EVAL-*-001 APROVADA | — |
| F04 | `AWAITING_CROSS_FEATURE` (PR #18, `1149585`) | EVAL-F04-001 APROVADA_PARCIALMENTE | CT-F04-021 → IC-W4 |
| F05 | `AWAITING_CROSS_FEATURE` (PR #21, `3a3efe6`) | EVAL-F05-001 APROVADA | CT-F05-012 → IC-W4 (reexecução na `main`) |
| F06 | `PLANNED` (pode ir a `READY`: F01–F03 `COMPLETED`, W4 integrada) | — | — |
| F07 | `PLANNED` | — | — |
| Checkpoints | `wave-3-done` PASSED · `IC-W4` IN_PROGRESS · `HML` PLANNED | | |
| Impedimentos do projeto abertos | BLK-003 (proteção da `main`, não crítico) · **BLK-006** (paralelismo, crítico para HML) | | |

`node scripts/governance/validate-state.mjs --summary` = 0 nesta branch.

### Definition of Done da wave (situação)

| Bloco | Situação |
|---|---|
| Avaliações | relatórios independentes, imutáveis, com commit e veredito por item: sim. "Mais recentes aprovam todos os itens": **não para F04** (CT-F04-021 BLOCKED até o IC-W4) |
| Paralelismo | branches independentes e PRs merged com links no README: sim; **trabalho simultâneo: não comprovado** (BLK-006); nenhuma evidência manipulada |
| Integração | todos os itens verificados pelo integrador ([§11](#11-conflitos-textuais), [§12](#12-conflitos-semânticos), [§16](#16-resultados-dos-testes-cross-feature)) |
| Qualidade | concorrência 5/25 × 2, check-in 1/1 e 1/9, segurança, regressões e gates na `main`: verificados pelo integrador |
| Governança | estado, README, este relatório, evidências, critérios futuros e handoff da F06: feitos; F06/F07 não iniciadas |

## 22. Limitações

- As verificações desta sessão são do integrador; não aprovam itens de contrato.
- A página de gestão foi exercitada pelo E2E do GATE-13 (inclui o fluxo da API até a página), não por um roteiro de navegador próprio.
- "Evento cancelado" só existe por fixture até a F06; a R11 não está aprovada.
- `gh` não está instalado: os PRs foram lidos pela API pública do GitHub (sem login), e o PR desta branch fica com o mantenedor.

## 23. Pendências

| Pendência | Responsável | Momento |
|---|---|---|
| Avaliação independente do IC-W4 (EVAL-F04-002, EVAL-F05-002) | avaliador em sessão nova | agora |
| Integrar o PR de `chore/integrate-wave-4` | mantenedor | agora |
| Decisão sobre BLK-006 (nova wave paralela genuína ou registro da não conformidade) | mantenedor (CHG) | antes do Passo 16 |
| BLK-003 (proteção da `main`) | mantenedor | quando possível |
| Validações futuras (abaixo) | F06, F07, HML | W5, W6, HML |

### Validações futuras (não fazem parte dos contratos de F04/F05)

| Critério | Features | Contrato responsável | Momento |
|---|---|---|---|
| Evento cancelado sai da vitrine e da API; compra rejeitada (XAC-F04-F06-001, XAC-M-002) | F04+F06 | F06 | W5 |
| Pendentes → `cancelled`, confirmados → `refunded`, respostas tardias não reativam (XAC-F03-F06-*, XAC-M-007) | F03+F06 | F06 | W5 |
| Check-in em evento cancelado → "Evento cancelado" com cancelamento real (XAC-F05-F06-001..003) | F05+F06 | F06 | W5 |
| Indicadores: confirmados, pendentes, check-ins (`status = confirmed AND checked_in = true`), vagas, receita só de `confirmed`, estornados (XAC-M-003, XAC-M-004, XAC-M-008, XAC-F03-F07-003, XAC-F05-F07-001) | F03/F04/F05+F07 | F07 | W6 |
| Fluxo oficial do avaliador (18 passos), paralelismo (AC-ENG-016), `validate-state --final` | todas | HML | HML |

## 24. Handoff

Próxima etapa: [HO-20261130-wave-5-F06](../handoffs/HO-20261130-wave-5-F06.md) (Passo 16, F06). Handoffs de integração das features: [F04](../features/F04-partner-api/handoff.md), [F05](../features/F05-check-in/handoff.md).
