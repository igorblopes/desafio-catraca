# Wave W7 — avaliação independente da wave paralela (wave-07-evaluation-001)

> Relatório **novo** do avaliador independente da wave paralela W7 ([CHG-012](../../changes/CHG-012-parallel-wave-w7.md)). Depois de commitado, não é editado: uma nova avaliação gera `wave-07-evaluation-002`. O registro do integrador ([parallel-wave-07.md](../parallel-wave-07.md)) foi usado só para localizar artefatos; todas as verificações abaixo foram refeitas pelo avaliador, com saídas próprias em [`evidence/wave-07-evaluation-001/`](evidence/wave-07-evaluation-001/).

**Veredito final: `APROVADA`.** As seis verificações estão em PASS: partida comum em `wave-7-start`, sobreposição comprovada pela lista real de commits dos PRs #46 e #47, integridade do histórico (sem commit vazio, sem data alterada, merges com 2 pais, nenhum merge antes dos dois primeiros commits publicados), trabalho real com avaliação independente aprovada em cada branch, histórico da W4 preservado e gates completos verdes na `main` integrada. Há observações documentais (§8) que não afetam os critérios, mas devem ser conhecidas.

## 1. Identificação

| Campo | Valor |
|---|---|
| Wave | W7 (paralela): F04 — API de parceiros (CT-F04-022) ∥ F05 — Check-in (CT-F05-013) |
| Data | 2026-12-08, 23:00–23:15 UTC |
| Ferramenta | Claude Code, subagente de contexto vazio |
| SHA avaliado | `da5cb6a42a94ba1398b82f2bedc5445e323291bf` (branch `docs/w7-wave-report`) = `main` integrada `9eccdffc518401bda375dd9644df6c7d6a0df2d0` + 1 commit de registro do integrador (só `docs/` e `project-state.json`; `git diff --stat 9eccdff da5cb6a -- . ':!docs' ':!project-state.json'` = vazio). `origin/main` = `9eccdff` |
| PRs avaliados | [#46](https://github.com/igorblopes/desafio-catraca/pull/46) (F04, `feature/F04-eval-env`) e [#47](https://github.com/igorblopes/desafio-catraca/pull/47) (F05, `feature/F05-checkin-feedback`) |
| Contexto independente | sim: o avaliador não participou da implementação, das avaliações individuais nem da integração; não reaproveitou saída do integrador (o `check-parallelism.mjs` e os gates foram reexecutados) |
| Ambiente dos gates | worktree detached temporário `../catraca-eval-w7` em `9eccdff`, árvore limpa; removido ao final |

## 2. Partida comum — PASS

| Verificação | Comando | Resultado |
|---|---|---|
| Tag publicada | `git ls-remote --tags origin wave-7-start 'wave-7-start^{}'` | `refs/tags/wave-7-start` = objeto tag `1913403…`; `^{}` = `ce01cfcfc9622ae31e26d11bb20e63067a7d50bd` (anotada, aponta o merge do PR #45) |
| Base comum | `git merge-base 6ecda11 55c310b` | `ce01cfcfc9622ae31e26d11bb20e63067a7d50bd` |
| Pai do 1º commit F04 | `git log -1 --format='%H %P' 24c13ff` | pai único `ce01cfc…` |
| Pai do 1º commit F05 | `git log -1 --format='%H %P' e7fa5dc` | pai único `ce01cfc…` |

As duas branches partem exatamente de `wave-7-start`, e nenhuma contém commit da outra (histórico linear de 8 e 7 commits sobre `ce01cfc`, [git-audit.txt](evidence/wave-07-evaluation-001/git-audit.txt)). Diferente da W4, a F05 **não** parte de uma `main` com a F04 integrada.

## 3. Prova do brief (`check-parallelism.mjs`) — PASS

Execução do avaliador, 2026-12-08T23:00:49Z, modo `--github` (lista de commits dos PRs na API do GitHub), código 0 ([check-parallelism-github.txt](evidence/wave-07-evaluation-001/check-parallelism-github.txt)):

```text
F04: 8 commit(s) · primeiro 2026-12-08T21:45:52Z (24c13ff2ad37) · último 2026-12-08T22:28:50Z (6ecda11080ab) · …/pull/46 · merged
F05: 7 commit(s) · primeiro 2026-12-08T21:45:54Z (e7fa5dcb2c3a) · último 2026-12-08T22:37:56Z (55c310b9fb3f) · …/pull/47 · merged
OK   first(F04) < last(F05): 2026-12-08T21:45:52Z < 2026-12-08T22:37:56Z
OK   first(F05) < last(F04): 2026-12-08T21:45:54Z < 2026-12-08T22:28:50Z
[parallelism] OK execução simultânea comprovada pelas datas dos commits.
```

| Condição | Valores | Resultado |
|---|---|---|
| `first(F04) < last(F05)` | 21:45:52Z < 22:37:56Z | verdadeira |
| `first(F05) < last(F04)` | 21:45:54Z < 22:28:50Z | verdadeira |

- Modo local `--range F04=ce01cfc..6ecda11 --range F05=ce01cfc..55c310b` (23:00:51Z): mesmo resultado, código 0 ([check-parallelism-range.txt](evidence/wave-07-evaluation-001/check-parallelism-range.txt)).
- Comparação com `docs/development/evidence/parallel-wave-07-prs.json` (do integrador): mesmos SHAs, datas, contagens (8/7), estados `merged` e merge commits; os 15 commits do JSON são exatamente os 15 eventos `committed` das timelines dos PRs na API ([json-vs-github.txt](evidence/wave-07-evaluation-001/json-vs-github.txt): `json commits == timeline: true`).
- Os commits da prova são os commits originais das branches (não reescritos): os SHAs da API coincidem com `git rev-list` local e estão em `origin/main`.

## 4. Integridade do histórico — PASS

Evidência: [git-audit.txt](evidence/wave-07-evaluation-001/git-audit.txt), [pr-metadata.txt](evidence/wave-07-evaluation-001/pr-metadata.txt), [pr-timeline.txt](evidence/wave-07-evaluation-001/pr-timeline.txt).

| Verificação | Resultado |
|---|---|
| Data de autor = data de committer | 15/15 commits iguais (e também nos dois merges) |
| Commit vazio (árvore igual à do pai) | 0/15; todos alteram de 1 a 353 arquivos, compatíveis com a mensagem (o de 353 é o commit do EVAL-F04-003 com as evidências) |
| Pais por commit das branches | 1 em todos (sem merge interno) |
| `b5cc61b` (PR #46) | merge commit, 2 pais: `ce01cfc` + `6ecda11` |
| `9eccdff` (PR #47) | merge commit, 2 pais: `b5cc61b` + `55c310b` |
| Squash / rebase-merge | não: os dois PRs entraram por merge commit e os commits individuais estão na `main` |
| Force push | nenhum evento `head_ref_force_pushed` nas timelines dos PRs |
| Ordem PR aberto × merge | PR #46 criado 21:46:40Z, PR #47 criado 21:46:58Z (ambos rascunho: eventos `ready_for_review` 22:39:55Z e 22:41:15Z). Primeiros commits 21:45:52Z e 21:45:54Z, publicados antes da criação dos PRs (um PR só existe sobre branch publicada) |
| Nenhum merge antes dos dois 1ºs commits publicados (CHG-012 §3.5) | 1º merge 22:41:02Z (PR #46) > 21:46:58Z (os dois PRs já abertos); cumprido. O 2º merge é 22:48:16Z |
| Commits intercalados | sim: F04 21:47/21:51/21:53/22:04, F05 21:52:30/21:52:53/22:05, ambas ativas até 22:28–22:37 |

## 5. Trabalho real em cada branch — PASS

Evidência: [diff-stat.txt](evidence/wave-07-evaluation-001/diff-stat.txt).

| | F04 (`feature/F04-eval-env`) | F05 (`feature/F05-checkin-feedback`) |
|---|---|---|
| Item de contrato novo | CT-F04-022 (contrato 0.3.0, linha 169; AC-F04-017) | CT-F05-013 (contrato 0.3.0, linha 102; AC-F05-014) |
| 1º commit (teste antes do código) | `24c13ff`: contrato, estado e `tests/concurrency/official-concurrency-env.test.mjs` (119 linhas), sem implementação | `e7fa5dc`: contrato, estado e `checkin.test.tsx` (+39), sem implementação |
| Código até o candidato | `ce01cfc..8bd42c1`: `scripts/eval/lib/target-env.sh` (+49), `official-concurrency.sh`, `gates.sh` (GATE-12), teste, README — 7 arquivos, +217/−19 | `ce01cfc..9d92b5f`: `CheckInSection.tsx`, `checkin.test.tsx`, `f05-checkin.spec.ts` — 5 arquivos, +85/−12 |
| Testes com o ID | 4 testes `[CT-F04-022]` no `.test.mjs` | testes `[CT-F05-013]` em `checkin.test.tsx` |
| Handoff de implementação | [HO-F04-003](../../features/F04-partner-api/handoffs/HO-F04-003-implementation.md) | [HO-F05-003](../../features/F05-check-in/handoffs/HO-F05-003-implementation.md) |
| Avaliação independente | [EVAL-F04-003](../../features/F04-partner-api/evaluations/EVAL-F04-003-20261208.md) APROVADA, 22/22 PASS | [EVAL-F05-003](../../features/F05-check-in/evaluations/EVAL-F05-003-20261208.md) APROVADA, 13/13 PASS |
| Commit avaliado = candidato | `8bd42c1` = `implementation.candidateCommit` | `9d92b5f` = `implementation.candidateCommit` |
| Depois do candidato (fora de `docs/`) | só `project-state.json` | só `project-state.json` |
| Arquivo em comum entre as branches | só `project-state.json`, cada branch alterando só a própria entrada (F04 nas linhas ~198–240, F05 ~243–280) | idem |

O GATE-12 da `main` executa os testes do CT-F04-022 ("testes do eval:concurrency --env OK") e o GATE-09 os do CT-F05-013 (105/105), confirmando que os testes novos rodam no harness oficial.

**Registros de processo divulgados nos handoffs, e efeito na validade:**

- **F04 (HO-F04-003):** o avaliador começou instantes antes de `IN_EVALUATION` (`55e7c59`, 22:16:36Z), registrado durante a avaliação e antes de qualquer relatório. A governança trata `IN_EVALUATION` como reserva local e opcional de numeração (agent-governance, tabela de colisão e "`IN_EVALUATION` é local"); não houve outro avaliador nem colisão de `NNN`. **Não afeta** a validade do EVAL-F04-003.
- **F05 (HO-F05-003):** uma primeira avaliação do mesmo candidato `9d92b5f` rodou antes de `IN_EVALUATION`; o relatório **não commitado** foi descartado com autorização do mantenedor e uma nova avaliação de todo o contrato, em contexto novo, gerou o EVAL-F05-003. Não há relatório commitado alterado (a imutabilidade cobre relatórios commitados; §6), e o código avaliado nas duas tentativas é idêntico (`9d92b5f..55c310b` sem mudança fora de `docs/` e estado), então o resultado aprovado não depende de correção feita entre as tentativas. **Não invalida** o EVAL-F05-003, mas há uma lacuna de transparência: o handoff não informa o veredito da avaliação descartada nem a guarda no repositório (ver §8, O-1).

## 6. Histórico preservado — PASS

Evidência: [report-immutability.txt](evidence/wave-07-evaluation-001/report-immutability.txt), [history.txt](evidence/wave-07-evaluation-001/history.txt).

- `node scripts/governance/check-report-immutability.mjs` (clone completo, `--is-shallow-repository` = false): `OK 1948 arquivo(s) protegido(s) íntegro(s) no histórico de da5cb6a42a94`, código 0.
- `git diff --name-status --diff-filter=DR ce01cfc da5cb6a`: nenhum arquivo removido ou renomeado.
- Entre `ce01cfc` e `da5cb6a`, em CHG-009, `parallel-wave-04*.md`, `wave-04-evaluation-001.md`, evidências da W4, `EVAL-*.md` e HML: só **adições** (EVAL-F04-003, EVAL-F05-003); nenhum arquivo existente alterado.
- Presentes: CHG-009, `parallel-wave-04.md`, `-integration.md`, `-evidence.md`, `-readiness.md`, `parallel-wave-04-prs.json`, EVAL-HML-001. No estado do commit avaliado, `IC-W4` = `FAILED`, BLK-006 `OPEN` e `parallelWave` ainda descreve a W4: o fato histórico da W4 não foi reescrito.

## 7. Gates na `main` e estado — PASS

| Execução | Onde | Código | Resultado |
|---|---|---|---|
| Integrador `20261208t224828z-f62e44` (22:48–22:56Z) | worktree `catraca-w7-docs` em `9eccdff`, árvore **com** alterações não commitadas | 0 | PASS 17/17 ([summary](../evidence/wave-07-integration/gates-main-9eccdff-summary.txt)) |
| **Avaliador** `20261208t230356z-34372e` (23:03:56–23:12:01Z) | worktree detached próprio em `9eccdff`, **árvore limpa** | 0 | PASS 17/17, G1–G7 PASS ([console](evidence/wave-07-evaluation-001/gates-main-9eccdff-clean-console.txt)) |

Números da execução do avaliador: GATE-04 277/277, GATE-05 ArchUnit 35/35, GATE-06 251/251, GATE-09 Vitest 105/105, GATE-11 smoke 19/19, GATE-12 inclui os testes do `--env`, GATE-13 E2E 29/29, GATE-14 0 segredos, GATE-15 PASS, GATE-16 35/35, GATE-17 10/10 em tempos oficiais. Coincidem com os do integrador.

`node scripts/governance/validate-state.mjs --summary` em `da5cb6a`: `[state] OK 8 features válidas`, código 0; F04 e F05 `COMPLETED` com EVAL-F04-003/EVAL-F05-003 APROVADA; impedimentos abertos BLK-003 e BLK-006 ([validate-state.txt](evidence/wave-07-evaluation-001/validate-state.txt)).

## 8. Observações (não alteram os vereditos)

| ID | Observação | Evidência | Recomendação |
|---|---|---|---|
| O-1 | O veredito da primeira avaliação descartada da F05 não está registrado em lugar nenhum do repositório; o relatório foi "guardado fora do repositório". Não é possível verificar se ela aprovou ou reprovou | HO-F05-003 §"Registro: primeira avaliação descartada" | registrar em artefato novo (sem editar o handoff commitado) o veredito e o motivo do descarte, ou versionar o relatório descartado como evidência, como já foi feito com tentativas descartadas em EVAL-F03-001 e EVAL-F04-001 |
| O-2 | O integrador atribui o aviso "árvore com alterações não commitadas" dos gates ao `.catraca-all.bundle`, mas esse arquivo está no clone principal (`desafio-catraca`), não no worktree `catraca-w7-docs` onde os gates rodaram. A causa real não é verificável; o efeito foi neutralizado pela reexecução do avaliador em árvore limpa (§7) | `parallel-wave-07.md` §4; `ls .catraca-all.bundle` no worktree: inexistente | corrigir a explicação num artefato novo |
| O-3 | EVAL-F05-003 declara `evaluatedAt: 2026-12-08T22:45:00Z` e janela 22:25–22:45, mas o commit que o adiciona (`55c310b`) é de 22:37:56Z. Horário de término aproximado/incorreto num relatório imutável; não afeta commit avaliado nem resultados | `git log --format='%h %cI' -- …/EVAL-F05-003-20261208.md` | anotar em artefato futuro; não editar o relatório |
| O-4 | Pendências declaradas pelo próprio CHG-012 ainda não feitas no commit avaliado: `parallelWave` ainda aponta a W4, BLK-006 aberto, README sem os PRs #46/#47 (CHG-012 §3.10) | `history.txt`; `grep pull/46 README.md` vazio | concluir depois deste relatório, citando-o na `--resolution` do BLK-006 |

## 9. Vereditos

| # | Verificação | Veredito | Evidência principal |
|---|---|---|---|
| 1 | Partida comum em `wave-7-start` (`ce01cfc`) | **PASS** | §2, git-audit.txt |
| 2 | Prova do brief (`check-parallelism.mjs` sobre os PRs #46/#47) | **PASS** | §3, check-parallelism-github.txt, check-parallelism-range.txt |
| 3 | Integridade (datas, commits vazios, merges, ordem de merge) | **PASS** | §4, git-audit.txt, pr-metadata.txt, pr-timeline.txt |
| 4 | Trabalho real e avaliação independente por branch | **PASS** (com O-1) | §5, diff-stat.txt |
| 5 | Histórico preservado (imutabilidade, CHG-009, W4) | **PASS** | §6, report-immutability.txt, history.txt |
| 6 | Gates na `main` e estado válido | **PASS** | §7, gates-main-9eccdff-clean-console.txt, validate-state.txt |

**Veredito final: `APROVADA`.** A W7 comprova execução paralela real de F04 e F05: mesma partida (`wave-7-start`), PRs abertos antes de qualquer merge, commits intercalados e sobrepostos no tempo pelos critérios do brief, histórico íntegro e trabalho verificado por avaliação independente em cada branch. Este relatório não altera o registro da W4 (sequencial, IC-W4 `FAILED`) nem o checkpoint HML; ele é a avaliação independente exigida pelo CHG-012 §4 para resolver o BLK-006.
