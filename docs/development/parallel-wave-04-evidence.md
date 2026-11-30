# Wave W4 — registro de evidências do paralelismo

> Registro **complementar** da execução paralela de F04 e F05 ([documento operacional §20](parallel-wave-04.md#20-comprovação-do-paralelismo)). A evidência oficial é a **lista real de commits dos PRs no GitHub**; este arquivo só aponta para ela. Preencha um campo apenas quando houver valor verificável (hash completo, data do commit, URL real). Campo sem evidência fica `pendente`. Nunca registre valor estimado, de memória ou ilustrativo.

## 1. Identificação

| Campo | F04 | F05 |
|---|---|---|
| Branch | `feature/F04-partner-api` (criada 2026-11-29, local, sem push) | `feature/F05-check-in` (criada 2026-11-29; publicada no primeiro commit real `0f88384`, 2026-11-29T23:58Z) |
| Worktree | `D:/Projetos/Fullcycle/catraca-f04` | `D:/Projetos/Fullcycle/catraca-f05` |
| Baseline SHA (`wave-3-done`) | `a55a47352e5203561e63b082a4fd3c132a591b6d` | `a55a47352e5203561e63b082a4fd3c132a591b6d` |
| Sessão de implementação (ferramenta, modelo) | pendente | Claude Code (thread de projeto, Remote Control na máquina do mantenedor, Windows + Git Bash); modelo registrado no handoff HO-F05-001 |
| Início real da sessão (UTC) | pendente | 2026-11-29T23:54Z (pedido do Passo 14 entregue 23:53:38Z; `state.mjs transition F05 IN_PROGRESS` às 23:56:26Z). Sessão interrompida pela suspensão da máquina e retomada em 2026-11-30 ~09:50Z |
| Encerramento real da sessão (UTC) | pendente | pendente |
| Primeiro commit de implementação (hash, data do committer) | `7a2ff7543be372b0e3f6aa0c37ad7d24eb11d186`, 2026-11-29T19:01:23-03:00 (22:01:23Z) | `0f88384c2538565ec384450fda52b346db1d4f90`, 2026-11-29T20:58:23-03:00 (23:58:23Z) |
| Último commit do PR (hash, data do committer) | `78d5cd36fc453b72199df77e8a1c34fbe9cc347d`, 2026-11-29T19:19:25-03:00 (22:19:25Z), confirmado na lista de commits do PR #18 (8 commits) | `b98a07b1c7dee2772e8542c73a0cec8ba18d897d`, 2026-11-30T07:16:28-03:00 (10:16:28Z), lista de commits do PR #21 (7 commits) |
| URL do PR | https://github.com/igorblopes/desafio-catraca/pull/18 (merged) | https://github.com/igorblopes/desafio-catraca/pull/21 (merged) |
| Relatório de avaliação mais recente | [EVAL-F04-001](../features/F04-partner-api/evaluations/EVAL-F04-001-20261129.md) (APROVADA_PARCIALMENTE) | [EVAL-F05-001](../features/F05-check-in/evaluations/EVAL-F05-001-20261130.md) (APROVADA) |
| Commit de merge na `main` | `114958542163726e9e4de31f7db0bbd461d62d8e`, 2026-11-29T19:31:52-03:00 (22:31:52Z) | `3a3efe659dca2155e3696503fcf985eed816b527`, 2026-11-30T07:25:03-03:00 (10:25:03Z) |

## 2. Condição do desafio

| Condição | Valores | Resultado |
|---|---|---|
| `first(F04) < last(F05)` | 2026-11-29T22:01:23Z < 2026-11-30T10:16:28Z | **verdadeiro** (lista de commits dos PRs, §5) |
| `first(F05) < last(F04)` | 2026-11-29T23:58:23Z < 2026-11-29T22:19:25Z | **falso** (lista de commits dos PRs, §5): paralelismo **não comprovado** (BLK-006) |

## 3. Como coletar

```bash
# durante a wave (histórico local, antes dos PRs)
node scripts/governance/check-parallelism.mjs \
  --range F04=wave-3-done..origin/feature/F04-partner-api \
  --range F05=wave-3-done..origin/feature/F05-check-in

# oficial (lista de commits dos PRs no GitHub), com cópia JSON versionável
node scripts/governance/check-parallelism.mjs --github igorblopes/desafio-catraca \
  --pr F04=<número> --pr F05=<número> \
  --json docs/development/evidence/parallel-wave-04-prs.json
```

Código de saída 0 = paralelismo comprovado; 1 = não comprovado (não "corrigir" o histórico: registrar e tratar como impedimento). A saída e o JSON entram neste arquivo por um commit do integrador no Passo 15.

## 4. Situação registrada pela sessão da F05 (2026-11-30)

Fatos verificáveis (`git log` na worktree `catraca-f05`):

1. A F04 foi implementada, avaliada (EVAL-F04-001, PR #19) e integrada à `main` (PR #18, merge `1149585` às 22:31:52Z de 2026-11-29) **antes** de a F05 ter qualquer commit. O último commit da branch da F04 é de 22:19:25Z; a correção posterior do teste instável da F04 (`f6e3ad9`, 23:46:33Z, PR #20) foi um PR separado (`fix/F04-flaky-listing-test`), não o PR da F04.
2. A sessão da F05 começou às 23:54Z, atualizou a branch com `git merge main` (fast-forward de `a55a473` para `452ce15`, sem commit próprio) e fez o primeiro commit real às 23:58:23Z.
3. Portanto `first(F05) = 23:58:23Z` é **posterior** a `last(F04) = 22:19:25Z`: a condição `first(F05) < last(F04)` do desafio **não se cumpre**. A execução das duas features não foi simultânea.
4. Atenção à ferramenta: `check-parallelism.mjs --range F05=a55a473..origin/feature/F05-check-in` responde "OK", mas só porque o intervalo a partir de `a55a473` inclui os commits já integrados na `main` (documentos da W4 e os próprios commits da F04). Esse resultado **não** é evidência. O intervalo correto da F05 é `main..feature/F05-check-in` (ou a lista de commits do PR no GitHub).
5. Nenhuma data foi alterada e nenhum commit artificial, vazio ou retroativo foi criado para "corrigir" a condição (AGENTS.md §18, §23). A decisão sobre como tratar a falha da prova (impedimento, registro no relatório da wave, nova execução paralela de outra feature) é do mantenedor/integrador no Passo 15.

## 5. Evidência oficial (integrador, Passo 15)

Comando, em 2026-11-30T11:09:26Z, com a API pública do GitHub:

```bash
node scripts/governance/check-parallelism.mjs --github igorblopes/desafio-catraca   --pr F04=18 --pr F05=21 --json docs/development/evidence/parallel-wave-04-prs.json
```

Saída (código 1):

```text
Data usada: committer
F04: 8 commit(s) · primeiro 2026-11-29T22:01:23Z (7a2ff7543be3) · último 2026-11-29T22:19:25Z (78d5cd36fc45) · https://github.com/igorblopes/desafio-catraca/pull/18 · merged
F05: 7 commit(s) · primeiro 2026-11-29T23:58:23Z (0f88384c2538) · último 2026-11-30T10:16:28Z (b98a07b1c7de) · https://github.com/igorblopes/desafio-catraca/pull/21 · merged
OK   first(F04) < last(F05): 2026-11-29T22:01:23Z < 2026-11-30T10:16:28Z
FAIL first(F05) < last(F04): 2026-11-29T23:58:23Z < 2026-11-29T22:19:25Z
[parallelism] FAIL as datas dos commits não comprovam execução simultânea.
```

JSON com a lista completa de commits de cada PR: [evidence/parallel-wave-04-prs.json](evidence/parallel-wave-04-prs.json) (apontado por `parallelWave.evidence`). A não conformidade está registrada como **BLK-006** no estado (crítico para a HML), com causa, impacto e encaminhamento em [parallel-wave-04-integration.md §7](parallel-wave-04-integration.md#7-histórico-de-paralelismo). Nenhum timestamp foi alterado e nenhum commit foi criado para simular sobreposição.

## 6. Histórico de preenchimento

| Data (UTC) | Quem | O que foi registrado | Fonte |
|---|---|---|---|
| 2026-11-29 | Coordenação do Passo 12 | Estrutura criada; nenhum valor verificável ainda | — |
| 2026-11-29 | Coordenação do Passo 12 | Branch, worktree e baseline (iguais para F04 e F05) | `git worktree list`; `git -C <worktree> rev-parse HEAD` |
| 2026-11-30 | Implementador da F05 (Passo 14) | Início da sessão, primeiro commit da F05, commits e merge da F04 vistos no histórico local, situação da condição (§4) | `git log --format='%H %cI %s' b354484..origin/feature/F04-partner-api`, `git log main..feature/F05-check-in`, `git log --merges a55a473..main` |
| 2026-11-30 | Integrador (Passo 15) | Últimos commits, URLs, merges e relatórios dos dois PRs; resultado oficial das duas condições (§2, §5) | `check-parallelism.mjs --github … --pr F04=18 --pr F05=21`, `git log --merges a55a473..main` |
