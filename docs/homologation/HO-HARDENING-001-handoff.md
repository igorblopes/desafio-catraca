# HO-HARDENING-001 — Handoff de correção do Passo 23.1 (estabilização e hardening)

> Handoff do responsável pela estabilização para o mantenedor, o integrador e os avaliadores independentes. Não substitui o [relatório de estabilização](hardening-report.md) nem é avaliação: os resultados abaixo são **validações do responsável pela correção**. O avaliador produz as próprias evidências.

## Identification

| Campo | Valor |
|---|---|
| Tipo | `implementation` (correção → avaliadores / integrador / mantenedor) |
| Atividade | Passo 23.1 — correções, hardening e estabilização depois do EVAL-HML-002 |
| Papel do agente | responsável pela correção (fluxo de correção); não implementou features, não avaliou, não homologou |
| Feature / Wave | HML (pós-W6); harness da FND |
| Branch | `fix/release-hardening` (a partir de `8cf55d7`) |
| SHA homologado (origem) | `80228231ea96debedbe3f936a99da7cff15534ff` |
| **SHA candidato** | `ab13617170524579574b402a9333ad5b92c988de` |
| Data (UTC) | 2026-12-01, 11:27–11:53 |
| Ferramenta e modelo da sessão | Claude Code (app desktop, Remote Control na máquina do mantenedor) / `claude-opus-5-5`; sessão `local_8a6dd962-1b9a-4a94-8630-3ede60231a12` |

## Objective

Tratar as falhas do [EVAL-HML-002](../features/HML-homologation/evaluations/EVAL-HML-002-20261201.md), revisar os mecanismos críticos e preparar a versão para as reavaliações independentes, sem aprovar o próprio trabalho.

## Completed work

| Commit | Conteúdo |
|---|---|
| `8a4526f` | `fix(harness)`: `docs/validation/harness/correction-001/repro/repro.sh` com modo `100755` (HOM-FAIL-001); conteúdo idêntico |
| `ab13617` | `docs(HML)`: relatório de estabilização, evidências em `docs/homologation/hardening-001/`, checkpoint `HML` → `FAILED` (EVAL-HML-002), textos de situação do README, AGENTS.md e as-built (HOM-FAIL-004) |
| commit deste handoff | só este handoff e a evidência dos gates no SHA candidato |

Nenhum código de produto, teste, contrato, spec, PRD, ADR, relatório `EVAL-*` ou evidência de avaliação foi alterado.

## Failures, causes and fixes

| Falha | Causa raiz | Situação |
|---|---|---|
| HOM-FAIL-001 (gates saída 1) | `repro.sh` commitado no Windows sem bit executável depois do candidato do Passo 21.2; PR #39 integrado com CI vermelha (sem proteção da `main`, BLK-003) | **corrigida** na branch; aguarda integração |
| HOM-FAIL-002 (paralelismo da W4) | F05 começou depois da integração da F04 | **aberta**, não corrigível retroativamente; decisão do mantenedor em CHG-009 |
| HOM-FAIL-003 (FND sem avaliação) | PR #39 integrado antes da avaliação independente | **aberta**; depende do EVAL-FND-002 |
| HOM-FAIL-004 (texto de situação) | textos não revisados no Passo 21.2 | **corrigida** na branch |
| CT-HML-002 (BLOCKED) | handoffs sem ID da sessão do implementador | **aberta**; não se inventam IDs |

## Commands executed and results

| Comando | SHA | Resultado | Código |
|---|---|---|---|
| `./scripts/gates.sh` | `8a4526f` | PASS 17/17, 726 testes | 0 |
| `./scripts/gates.sh` | `ab13617` | PASS 17/17, 726 testes | 0 |
| `official-concurrency.sh --rounds 5` (ambiente `hardening`) | `8a4526f` | 5/5 rodadas PASS (5×202, 25×409, 0 outros) | 0 |
| sondagens de segurança (`probe.sh.txt`) | `8a4526f` | 28/28 conforme esperado; nenhum 500 | — |
| `npm audit` (raiz, frontend) | — | 0 vulnerabilidades | 0 |
| `validate-state.mjs --summary` | `ab13617` | consistente | 0 |
| `validate-state.mjs --final` | `ab13617` | FND, IC-W4, HML, BLK-003/006 | 1 (esperado) |
| `check-report-immutability.mjs` | `8a4526f` | 1422 arquivos protegidos íntegros | 0 |

Os resumos dos gates marcam "árvore COM alterações não commitadas" só pelo arquivo não versionado `.catraca-all.bundle` do mantenedor; nenhum arquivo versionado estava alterado. Depois do candidato, o relatório recebeu só a linha da segunda execução dos gates e essa observação.

## Evidence references

[hardening-001/gates/](hardening-001/gates/) (saídas e resumos dos gates nos dois SHAs; modo do `repro.sh` antes e depois), [hardening-001/concurrency/](hardening-001/concurrency/), [hardening-001/security/](hardening-001/security/), [hardening-001/dependencies/](hardening-001/dependencies/), [hardening-001/ci/](hardening-001/ci/).

## Decisions

- Modo executável em vez de tirar o shebang: preserva o conteúdo da evidência do Passo 21.2 e o uso documentado (`repro.sh <base-url>`). O arquivo não está sob `docs/features/*/evaluations/` (GATE-15 PASS).
- Checkpoint `HML` registrado como `FAILED` (o relatório real), sem tocar em status de feature, IC-W4 ou impedimentos.
- Nenhuma alteração de código: a revisão não encontrou defeito, e o pedido proíbe commits de código desnecessários.

## Known limitations

L-H01..L-H05 do relatório (§17): plataforma só Windows; falhas antigas da CI sem diagnóstico (logs exigem login); árvore Maven transitiva não varrida; cenários concorrentes além da compra oficial verificados pelos testes dos gates; sondagens por amostragem.

## Blockers

BLK-006 (crítico) e BLK-003 continuam `OPEN`. Nenhum impedimento novo registrado.

## Remaining work

1. Mantenedor: push desta branch e PR para a `main` (merge commit); conferir a CI do PR verde antes do merge.
2. Avaliador independente, sessão nova: FND no candidato `8035afac42f3623b706aceb00c75a05333006598` pelo [REQ-FND-20261201-8035afa](../features/FND-foundation/evaluations/requests/REQ-FND-20261201-8035afa.md) → EVAL-FND-002 (pode começar já).
3. Avaliador do harness, sessão nova, depois do merge: Passo 21 em clone limpo da `main`, de preferência Linux/macOS/WSL 2 → `docs/validation/harness/evaluation-002.md`.
4. Avaliador de homologação, sessão nova, depois de 2 e 3: Passo 22 em clone limpo → EVAL-HML-003. Sem decisão nova do mantenedor, o passo 18 continuará FAIL por HOM-FAIL-002.
5. Mantenedor: proteção da `main` (BLK-003); se quiser destravar CT-HML-002, declarar a origem (sessão) de cada implementação.

## Next action

Mantenedor: publicar `fix/release-hardening` e abrir o PR; em paralelo, abrir a sessão nova do avaliador da FND (item 2).
