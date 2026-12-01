# HO-HML-001 — Handoff de avaliação da homologação oficial (Passo 22 → Passo 23)

> Handoff do avaliador de homologação para o Passo 23 (correções, hardening e regressão final). Não substitui o relatório: a fonte é [EVAL-HML-002](../evaluations/EVAL-HML-002-20261201.md) e as evidências em [`evidence/EVAL-HML-002/`](../evaluations/evidence/EVAL-HML-002/).

## Identification

| Campo | Valor |
|---|---|
| Tipo | `evaluation` (avaliador → mantenedor / coordenador / sessões de correção do Passo 23) |
| Atividade | Passo 22 — execução integral do fluxo oficial do avaliador (18 passos) |
| Papel do agente | avaliador independente de homologação |
| Feature / Wave | HML (homologação final, depois da W6) |
| Repositório | https://github.com/igorblopes/desafio-catraca |
| Branch | `main` |
| Commit homologado (hash completo) | `80228231ea96debedbe3f936a99da7cff15534ff` |
| Data (UTC) | 2026-12-01, 11:02–11:21 |
| Ferramenta e modelo da sessão | Claude Code (Remote Control na máquina do mantenedor) / `claude-opus-5-5`; sessão `local_9398f004-5412-4b85-b7eb-84844fcaa6a2` |

## Objective

Atestar, num clone novo da `main`, se o Catraca cumpre os 18 passos do fluxo oficial do brief e os critérios obrigatórios de engenharia, sem corrigir nada.

## Completed work

- Prontidão: a `main` @ `8022823` já contém a correção F-H21-01 do Passo 21.2 (PR #39).
- 18 passos executados na ordem, uma única vez cada, num clone novo com volume de banco novo.
- Relatório oficial `EVAL-HML-002` (veredito **REPROVADA**), matriz dos 18 passos (§5), subverificações (`checks.jsonl`), temporais (§6), painel (§7), concorrência (§8), contrato HTTP (§10), harness (§11), artefatos (§12), rastreabilidade (§13–14), falhas (§15).

## Result in one table

| Passo | Veredito | Observação |
|---|---|---|
| 1–16 | PASS | 92 subverificações, 0 falhas; todas as janelas de tempo cumpridas |
| 17 | **FAIL** | `./scripts/gates.sh` saída 1: só o GATE-01 falhou; down, portas, nova subida e credenciais PASS |
| 18 | **FAIL** | paralelismo W4 não comprovado; FND sem avaliação do código integrado; estado não final; texto de situação desatualizado |

## Reproducible failures

| Falha | Regra / critério | Features | Reprodução | Correção recomendada |
|---|---|---|---|---|
| HOM-FAIL-001 | AC-ENG-025 (gates verdes) | FND (harness) | clone da `main` → `./scripts/gates.sh` → GATE-01 "sem modo 100755 no Git: docs/validation/harness/correction-001/repro/repro.sh" | `git update-index --chmod=+x docs/validation/harness/correction-001/repro/repro.sh` (ou tirar o shebang) numa branch `fix/…`; gates completos na branch e na `main` depois do merge. O arquivo é evidência do Passo 21.2, não relatório `EVAL-*`; confirmar com o GATE-15 que mudar só o modo não conta como edição de evidência protegida antes de escolher a opção |
| HOM-FAIL-002 | AC-ENG-017, 018 (paralelismo) | F04, F05 | `node scripts/governance/check-parallelism.mjs --github igorblopes/desafio-catraca --pr F04=18 --pr F05=21` → saída 1; o primeiro commit da F05 (`0f88384`, 2026-11-29T23:58:23Z) é posterior ao último da F04 (`78d5cd3`, 22:19:25Z) e descende do merge do PR #18 | não há correção técnica: histórico publicado não pode ser reescrito. Decisão do mantenedor (BLK-006, CHG-009): só uma nova wave realmente paralela, com branches da mesma partida e PRs próprios, produz a evidência |
| HOM-FAIL-003 | AC-ENG-016, 020, 021 | FND | `node scripts/governance/validate-state.mjs --final` → saída 1 (FND `AWAITING_EVALUATION`, IC-W4 `FAILED`, HML `PLANNED`, BLK-003/006) | avaliação independente da FND no candidato `8035afa` (pedido REQ-FND-20261201-8035afa) → EVAL-FND-002; reavaliação do harness (`docs/validation/harness/evaluation-002`); registrar o checkpoint HML com este relatório |
| HOM-FAIL-004 | AC-ENG-024 | — | README "Situação em 2026-11-30" e AGENTS.md §1 dizem FND e F01–F07 aprovadas/`COMPLETED`; o estado tem FND `AWAITING_EVALUATION` | atualizar os dois textos com o estado real |

## Temporal, concurrency and gates results

- Temporais: T1 confirmado aos 3,65 s (pendente visto aos 0,15 s); 409 e "Ingressos esgotados" a +0,05 s e +0,10 s de T2; T2 `declined` aos 30,48 s, consulta aos 46,6 s; T3 2,43 s; cancelamento de E3 3,82 s após T5; T5 `cancelled` e T6 `refunded` em 0,08 s e 0,09 s; aprovação tardia de T5 aos 37,67 s ignorada; T5 `cancelled` aos 45,24 s.
- Concorrência: E4 e E5, uma rodada cada, `5 202` + `25 409`, 0 outros; painel 5 confirmados e 0 vagas aos 3,83 s e 4,28 s.
- Gates: GATE-01 FAIL; GATE-02..17 PASS; 726 testes PASS (277 + 35 + 251 + 35 backend, 99 frontend, 29 E2E).

## Known limitations

Plataforma Windows + Git Bash (sem Linux/macOS nem WSL); cache do Docker reaproveitado; Passo 21 não reavaliado; CT-HML-002 bloqueado por falta do registro da sessão do implementador; reexecução item a item de todos os XAC não feita (§17 do relatório).

## Risks identified

- A CI da `main` provavelmente está vermelha pelo mesmo GATE-01; qualquer PR novo herda a falha até a correção.
- Arquivos `.sh` criados no Windows entram com `100644`; o GATE-01 só pega isso nos gates completos.
- O PR #39 integrou código da FND antes da avaliação independente: repetir isso num hardening pode criar outra pendência de estado.

## Blockers

BLK-006 (paralelismo, crítico) e BLK-003 (proteção da `main`) continuam abertos. Nenhum bloqueio novo foi registrado no estado por esta sessão (o avaliador não altera o `project-state.json`).

## Remaining work

1. HOM-FAIL-001 (correção pequena, por PR).
2. EVAL-FND-002 em sessão independente; `evaluation-002` do harness.
3. Decisão do mantenedor sobre HOM-FAIL-002.
4. HOM-FAIL-004 (documentação).
5. Registrar o checkpoint HML no estado com EVAL-HML-002 (REPROVADA), por quem tiver esse papel.

## Next action

Mantenedor/coordenador: abrir o Passo 23 pelas falhas acima. Depois de qualquer alteração na `main`, a homologação inteira (18 passos) precisa ser repetida num **novo** clone limpo, gerando `EVAL-HML-003`; repetir só os passos reprovados não basta.
