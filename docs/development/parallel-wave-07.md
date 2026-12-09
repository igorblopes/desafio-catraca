# Wave W7 — F04 ∥ F05: registro da execução paralela

> Registro operacional da wave paralela aprovada no [CHG-012](../changes/CHG-012-parallel-wave-w7.md), que supersede o [CHG-009](../changes/CHG-009-parallel-wave-w7.md). A W7 **não altera** o registro da W4: a W4 continua executada em sequência ([parallel-wave-04-integration.md](parallel-wave-04-integration.md), BLK-006 no histórico, IC-W4 `FAILED` no [EVAL-HML-001](../features/HML-homologation/evaluations/EVAL-HML-001-20261130.md)). Nenhum relatório, commit ou data anterior foi alterado. A prova oficial é a lista real de commits dos PRs no GitHub (§5). Avaliação independente da wave: [wave-07-evaluation-001.md](evaluations/wave-07-evaluation-001.md) (**APROVADA**, 6/6 PASS).

| Campo | Valor |
|---|---|
| Wave | W7 ([CHG-012](../changes/CHG-012-parallel-wave-w7.md), [PRD §24.5](../PRD.md#245-wave-w7--f04--f05-com-trabalho-real-chg-012)) |
| Features | F04 — API de parceiros (AC-F04-017 / CT-F04-022) · F05 — Check-in (AC-F05-014 / CT-F05-013) |
| Aprovação | Mantenedor (Igor), 2026-12-08 21:28Z: "A, F04 ∥ F05" ([CHG-012 §6](../changes/CHG-012-parallel-wave-w7.md#6-aprovação)) |
| Baseline comum | `ce01cfcfc9622ae31e26d11bb20e63067a7d50bd` (merge do PR #45), tag anotada `wave-7-start` publicada |
| Resultado | **Paralelismo comprovado** pela lista de commits dos PRs #46 e #47 (§5) |

## 1. Escopo de cada feature

| | F04 | F05 |
|---|---|---|
| Mudança | `npm run eval:concurrency -- --env <id>` lê o banco e o log da API de **outro** ambiente local (só leitura) | a tela de check-in mostra o código verificado (normalizado) e devolve o foco ao campo após cada resposta |
| Contrato | [contract.md](../features/F04-partner-api/contract.md) 0.3.0 (22 itens) | [contract.md](../features/F05-check-in/contract.md) 0.3.0 (13 itens) |
| Arquivos | `scripts/eval/official-concurrency.sh`, `scripts/eval/lib/target-env.sh`, `tests/concurrency/official-concurrency-env.test.mjs`, `scripts/gates.sh` (GATE-12), README | `frontend/src/features/checkin/CheckInSection.tsx`, `checkin.test.tsx`, `tests/e2e/specs/f05-checkin.spec.ts` |
| Arquivos em comum | `project-state.json` (cada uma só a própria entrada, pelo `state.mjs`) | idem |

Não há dependência de implementação entre as duas mudanças. O merge de teste das duas branches na `main` foi limpo antes da integração, e o GitHub reportou "No conflicts with base branch" para o PR #47 depois do merge do PR #46.

## 2. Branches, worktrees e sessões

| | F04 | F05 |
|---|---|---|
| Branch | `feature/F04-eval-env` (criada 2026-12-08T21:44:52Z) | `feature/F05-checkin-feedback` (criada 2026-12-08T21:44:54Z) |
| Base | `wave-7-start` = `ce01cfc` | `wave-7-start` = `ce01cfc` |
| Worktree | `../catraca-w7-f04` | `../catraca-w7-f05` |
| Ambiente | `CATRACA_ENV` e porta próprios por worktree; gates com projeto e portas aleatórios | idem |
| Handoff de implementação | [HO-F04-003](../features/F04-partner-api/handoffs/HO-F04-003-implementation.md) | [HO-F05-003](../features/F05-check-in/handoffs/HO-F05-003-implementation.md) |
| Candidato | `8bd42c1` (CI "quality gates (full)" run 48172375495 PASS) | `9d92b5f` (CI run 48170159687 PASS) |
| Avaliação independente | [EVAL-F04-003](../features/F04-partner-api/evaluations/EVAL-F04-003-20261208.md) APROVADA (22/22 PASS) | [EVAL-F05-003](../features/F05-check-in/evaluations/EVAL-F05-003-20261208.md) APROVADA (13/13 PASS) |
| PR | [#46](https://github.com/igorblopes/desafio-catraca/pull/46), aberto como rascunho logo após o 1º commit | [#47](https://github.com/igorblopes/desafio-catraca/pull/47), idem |
| Merge commit | `b5cc61bf111e89efe874218fd11dba5d6e2fb253` (2026-12-08T22:41:01Z) | `9eccdffc518401bda375dd9644df6c7d6a0df2d0` (2026-12-08T22:48:16Z) |

As duas implementações foram conduzidas pela mesma sessão coordenadora (Claude Code), alternando entre as duas worktrees; as avaliações foram feitas por subagentes com contexto vazio, um por feature. Registros de processo (divulgados nos handoffs):

- **F05:** a primeira avaliação começou antes de o estado ir a `IN_EVALUATION`; o relatório não commitado foi descartado com autorização do mantenedor ("pode tirar o relatório não commitado da F05 e reavaliar"), o estado foi marcado e uma **nova** avaliação de todos os itens gerou o EVAL-F05-003. O veredito da tentativa descartada (nunca commitada, guardada fora do repositório) também era APROVADA; ela é citada aqui só para transparência (observação O-1 da avaliação da wave) e não tem valor de avaliação.
- **F04:** `IN_EVALUATION` foi registrado cerca de 1 minuto depois de o avaliador começar, antes de existir qualquer relatório (HO-F04-003).

## 3. Linha do tempo (UTC, datas do committer)

| Hora | F04 (`feature/F04-eval-env`) | F05 (`feature/F05-checkin-feedback`) |
|---|---|---|
| 21:45:52 | `24c13ff` reabre F04, contrato 0.3.0, teste falhando | |
| 21:45:54 | | `e7fa5dc` reabre F05, contrato 0.3.0, testes falhando |
| ~21:46 | PR #46 aberto (rascunho) | PR #47 aberto (rascunho) |
| 21:47:34 | `c617d4b` lib de ambiente alvo | |
| 21:51:09 | `b4482dd` `--env` no script e GATE-12 | |
| 21:52:30 | | `58d6e31` implementação |
| 21:52:53 | | `9d92b5f` E2E (candidato) |
| 21:53:06 | `5c2c925` README | |
| 22:04:50 | `8bd42c1` correção Node 24/ShellCheck (candidato) | |
| 22:05:09 | | `7b1c53e` handoff, pedido, `AWAITING_EVALUATION` |
| 22:14:45 | `60b0291` handoff, evidências, `AWAITING_EVALUATION` | |
| 22:16:36 | `55e7c59` `IN_EVALUATION` | |
| 22:26:53 | | `ebe47af` `IN_EVALUATION` |
| 22:27:09 | | `abbce2a` registro da avaliação descartada |
| 22:28:50 | `6ecda11` EVAL-F04-003 APROVADA | |
| 22:37:56 | | `55c310b` EVAL-F05-003 APROVADA |
| 22:41:01 | merge do PR #46 (`b5cc61b`) | |
| 22:48:16 | | merge do PR #47 (`9eccdff`) |

Regra do CHG-012 §3 item 5 cumprida: nenhum PR foi integrado antes de os dois PRs estarem abertos com o primeiro commit publicado (o primeiro merge foi às 22:41Z; os dois primeiros commits estavam publicados desde ~21:46Z).

## 4. Integração

- Merge commit (sem squash nem rebase-merge) de cada PR, pelo GitHub, depois do relatório aprovado e da CI verde no último commit de cada branch.
- Ordem: F04 (PR #46), depois F05 (PR #47). Sem conflito.
- `./scripts/gates.sh` completo na `main` resultante `9eccdff`: **PASS** (GATE-01..17, grupos G1–G7), execução `20261208t224828z-f62e44`. Evidência: [console](evidence/wave-07-integration/gates-main-9eccdff-console.txt), [resumo](evidence/wave-07-integration/gates-main-9eccdff-summary.txt). Essa execução rodou no clone principal (`desafio-catraca`, HEAD `9eccdff`); o aviso "árvore com alterações não commitadas" do console se deve a um arquivo não versionado desse clone (`.catraca-all.bundle`), que não faz parte do repositório. O avaliador da wave reexecutou os gates completos em `9eccdff` numa worktree destacada e **limpa**: PASS 17/17 ([evidência](evaluations/evidence/wave-07-evaluation-001/gates-main-9eccdff-clean-console.txt)).
- `validate-state.mjs --summary` = 0 na `main` integrada e depois das transições para `COMPLETED`.

## 5. Comprovação do paralelismo

```bash
node scripts/governance/check-parallelism.mjs --github igorblopes/desafio-catraca \
  --pr F04=46 --pr F05=47 --json docs/development/evidence/parallel-wave-07-prs.json
```

Saída (2026-12-08T22:59:29Z, data do committer, lista de commits dos PRs no GitHub):

```text
F04: 8 commit(s) · primeiro 2026-12-08T21:45:52Z (24c13ff2ad37) · último 2026-12-08T22:28:50Z (6ecda11080ab) · https://github.com/igorblopes/desafio-catraca/pull/46 · merged
F05: 7 commit(s) · primeiro 2026-12-08T21:45:54Z (e7fa5dcb2c3a) · último 2026-12-08T22:37:56Z (55c310b9fb3f) · https://github.com/igorblopes/desafio-catraca/pull/47 · merged
OK   first(F04) < last(F05): 2026-12-08T21:45:52Z < 2026-12-08T22:37:56Z
OK   first(F05) < last(F04): 2026-12-08T21:45:54Z < 2026-12-08T22:28:50Z
[parallelism] OK execução simultânea comprovada pelas datas dos commits.
```

| Condição | Valores | Resultado |
|---|---|---|
| `first(F04) < last(F05)` | 21:45:52Z < 22:37:56Z | **verdadeiro** |
| `first(F05) < last(F04)` | 21:45:54Z < 22:28:50Z | **verdadeiro** |

Evidência versionada: [parallel-wave-07-prs.json](evidence/parallel-wave-07-prs.json). Datas de autor e de committer são iguais em todos os commits; nenhum commit vazio, nenhuma data alterada, nenhum force push, nenhum rebase de branch publicada. Verificação local equivalente: `check-parallelism.mjs --range F04=ce01cfc..6ecda11 --range F05=ce01cfc..55c310b` (mesmo resultado).

## 6. Efeito no estado

- F04 e F05 voltam a `COMPLETED` com `integration` apontando os PRs #46/#47 e os merges `b5cc61b`/`9eccdff`; relatórios mais recentes EVAL-F04-003 e EVAL-F05-003.
- `parallelWave` passa a apontar a execução W7 (baseline `ce01cfc`, PRs #46/#47, esta evidência). O campo `wave` continua `W4`, porque o validador exige que seja a wave das features no `waveOrder` (F04 e F05 são W4 no PRD); o campo `execution` diz que se trata da reexecução W7 e `previousExecution` preserva os dados da W4 (PRs #18/#21, não comprovado).
- BLK-006 foi resolvido (status `RESOLVED`) citando esta comprovação e a avaliação independente da wave ([CHG-012 §4](../changes/CHG-012-parallel-wave-w7.md#4-tratamento-dos-critérios-e-do-histórico-da-w4)). O fato histórico da W4 (sequencial) permanece.
- Os checkpoints `IC-W4` e `HML` continuam `FAILED`: só uma nova avaliação (EVAL-HML-NNN) pode mudá-los.

## 7. Correção posterior (PR #49)

Depois da wave, a CI do [#48](https://github.com/igorblopes/desafio-catraca/pull/48) expôs uma corrida no teste `[CT-F05-013]` da F05: o foco voltava ao campo num `useEffect`, depois do commit que mostra a mensagem. A F05 foi reaberta e corrigida fora da wave, pela branch `fix/F05-checkin-focus-race` (teste de regressão determinístico + `useLayoutEffect`, [HO-F05-004](../features/F05-check-in/handoffs/HO-F05-004-implementation.md)), com nova avaliação independente de todo o contrato ([EVAL-F05-004](../features/F05-check-in/evaluations/EVAL-F05-004-20261208.md), APROVADA) e integração pelo [#49](https://github.com/igorblopes/desafio-catraca/pull/49) (merge `e0c74fc`). Isso não altera a prova de paralelismo (§5), que usa só os PRs #46 e #47.
