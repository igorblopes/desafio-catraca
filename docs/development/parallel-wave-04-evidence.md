# Wave W4 — registro de evidências do paralelismo

> Registro **complementar** da execução paralela de F04 e F05 ([documento operacional §20](parallel-wave-04.md#20-comprovação-do-paralelismo)). A evidência oficial é a **lista real de commits dos PRs no GitHub**; este arquivo só aponta para ela. Preencha um campo apenas quando houver valor verificável (hash completo, data do commit, URL real). Campo sem evidência fica `pendente`. Nunca registre valor estimado, de memória ou ilustrativo.

## 1. Identificação

| Campo | F04 | F05 |
|---|---|---|
| Branch | `feature/F04-partner-api` (criada 2026-11-29, local, sem push) | `feature/F05-check-in` (criada 2026-11-29, local, sem push) |
| Worktree | `D:/Projetos/Fullcycle/catraca-f04` | `D:/Projetos/Fullcycle/catraca-f05` |
| Baseline SHA (`wave-3-done`) | `a55a47352e5203561e63b082a4fd3c132a591b6d` | `a55a47352e5203561e63b082a4fd3c132a591b6d` |
| Sessão de implementação (ferramenta, modelo) | pendente | pendente |
| Início real da sessão (UTC) | pendente | pendente |
| Encerramento real da sessão (UTC) | pendente | pendente |
| Primeiro commit de implementação (hash, data do committer) | pendente | pendente |
| Último commit do PR (hash, data do committer) | pendente | pendente |
| URL do PR | pendente | pendente |
| Relatório de avaliação mais recente | pendente | pendente |
| Commit de merge na `main` | pendente | pendente |

## 2. Condição do desafio

| Condição | Valores | Resultado |
|---|---|---|
| `first(F04) < last(F05)` | pendente | NOT_RUN |
| `first(F05) < last(F04)` | pendente | NOT_RUN |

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

## 4. Histórico de preenchimento

| Data (UTC) | Quem | O que foi registrado | Fonte |
|---|---|---|---|
| 2026-11-29 | Coordenação do Passo 12 | Estrutura criada; nenhum valor verificável ainda | — |
| 2026-11-29 | Coordenação do Passo 12 | Branch, worktree e baseline (iguais para F04 e F05) | `git worktree list`; `git -C <worktree> rev-parse HEAD` |
