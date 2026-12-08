# HO-F04-003 — Handoff de implementação da F04 (W7, CHG-012)

> Este handoff **não** é avaliação: tudo abaixo são validações do implementador. A avaliação independente executa o [contrato](../contract.md) 0.3.0 inteiro (CT-F04-001..022) em contexto novo, no commit candidato.

## Identification

| Campo | Valor |
|---|---|
| Tipo | `implementation` (implementador → avaliador) |
| Atividade | W7 (F04 ∥ F05), [CHG-012](../../../changes/CHG-012-parallel-wave-w7.md): AC-F04-017 / CT-F04-022 |
| Papel do agente | implementador |
| Feature / Wave | F04 / W7 (paralela com F05) |
| Branch | `feature/F04-eval-env` (worktree `../catraca-w7-f04`), criada de `wave-7-start` (`ce01cfc`) às 21:44:52Z, junto com `feature/F05-checkin-feedback` (21:44:54Z) |
| Commit candidato | `8bd42c178249f8d2ed7c727a47317eca99d27778` (ver `git log wave-7-start..feature/F04-eval-env`); depois dele só este handoff, evidências e estado |
| Data (UTC) | 2026-12-08 |
| Ferramenta e modelo da sessão | Claude Code (desktop), sessão de implementação da W7; a mesma sessão implementou F04 e F05 em worktrees separadas, com commits intercalados |
| PR | [#46](https://github.com/igorblopes/desafio-catraca/pull/46) (aberto como rascunho logo após o primeiro commit, antes de qualquer merge da wave; o PR da F05 é o [#47](https://github.com/igorblopes/desafio-catraca/pull/47)) |

## Objective

`npm run eval:concurrency -- --base <url> --env <id>` passa a conferir banco e log de outro ambiente local (projeto Compose `catraca-<id>`), somente leitura, em vez de marcá-los `NOT_RUN`. Sem `--env`, o comportamento anterior não muda.

## Completed work

| Commit | Conteúdo |
|---|---|
| `24c13ff` | reabertura da F04 (`state.mjs`, `--reason CHG-012`), contrato 0.3.0 (CT-F04-022), teste `tests/concurrency/official-concurrency-env.test.mjs` **falhando** (teste antes do código) |
| `c617d4b` | `scripts/eval/lib/target-env.sh`: `target_env_check` (id inválido → 2; projeto ausente ou db não saudável → 3), `target_db_sql` (`psql` de consulta no container `db`), `target_api_logs` (`docker logs` do `api`) |
| `b4482dd` | `official-concurrency.sh`: opção `--env`, validação antes de qualquer requisição HTTP, banco e log lidos do alvo; GATE-12 executa `node --test tests/concurrency/*.test.mjs` |
| `5c2c925` | README: uso de `--env` |
| `8bd42c1` | correção depois do CI do `5c2c925` (gates full FAIL em GATE-02 e GATE-12): `node --test` com diretório falha no Node 24 do CI, trocado pelo glob `*.test.mjs`; variável não usada (SC2034) removida (candidato) |

## Relevant artifacts

[spec §Alteração W7](../spec.md), [plano §Alteração W7](../plan.md), [contrato CT-F04-022](../contract.md), [CHG-012](../../../changes/CHG-012-parallel-wave-w7.md).

## Delivered capabilities

CAP-F04-001 (inalterada nas rotas `/api/partner/*`); ferramenta de avaliação `eval:concurrency` com AC-F04-017.

## Dependencies

FND, F01, F02, F03 `COMPLETED`. Nenhuma dependência da F05 (arquivos disjuntos; só `project-state.json`, cada uma na própria entrada).

## Commands executed and results

| Comando | Resultado | Código |
|---|---|---|
| `node --test tests/concurrency/*.test.mjs` | 6/6 PASS (CT-F04-022: id inválido, ambiente ausente, db não saudável, leitura somente consulta, script 2/3 antes de qualquer `curl`, `--help`) | 0 |
| (b) `npm run eval:concurrency -- --base http://localhost:18080 --env w7target`, rodado em `../catraca-w7-f04` contra o ambiente `catraca-w7target` subido **em outra pasta** (`desafio-catraca`, `CATRACA_ENV=w7target CATRACA_HTTP_PORT=18080 ./scripts/up.sh`) | 2 rodadas PASS; "log do api" e "banco" **PASS** em cada rodada | 0 |
| (c) a mesma chamada sem `--env` | banco e log `NOT_RUN`, resultado FAIL (comportamento anterior preservado) | 1 |
| (d) `--env 'X Y'` / `--env naoexiste` | mensagens claras; nenhuma compra disparada | 2 / 3 |
| `./scripts/gates.sh` (full) no `5c2c925` | CI [run 48170202064](https://github.com/igorblopes/desafio-catraca/actions/runs/48170202064): FAIL GATE-02 (SC2034) e GATE-12 (`node --test tests/concurrency/` no Node 24); demais 15 PASS | 1 |
| testes em `node:24-bookworm-slim` | com diretório: falha reproduzida; com `*.test.mjs`: 6/6 PASS | 0 |
| `./scripts/gates.sh` (full) no `8bd42c1` | CI [run 48172375495](https://github.com/igorblopes/desafio-catraca/actions/runs/48172375495): PASS (GATE-12 inclui os testes de CT-F04-022) | 0 |

## Evidence references

[evidence/HO-F04-003/](evidence/HO-F04-003/): `b-with-env.txt`, `c-without-env.txt`, `d-errors.txt`. Cartão sempre mascarado; nenhuma chave nas saídas.

## Decisions

- Acesso ao alvo por rótulos do Compose (`com.docker.compose.project` / `service`) e `docker exec`/`docker logs`, sem `docker compose -p` (que exigiria os arquivos de Compose do alvo e permitiria operações de escrita). O `assert_environment_owner` do `common.sh` continua protegendo `up/down/reset/db-sql` contra outro diretório; `--env` não passa por ele porque só consulta.
- A consulta SQL vai como argumento posicional do `sh` do container (sem interpolação no host).

## Known limitations

- Só ambientes locais (mesmo daemon Docker); ambiente remoto continua `NOT_RUN`.
- O teste automatizado usa `docker` e `curl` simulados; a execução real (b) é evidência do implementador e deve ser refeita pelo avaliador.

## Blockers

Nenhum.

## Remaining work

Avaliação independente (EVAL-F04-003, contrato 0.3.0 inteiro), merge do PR #46 depois do relatório.

## Next action

Avaliador em contexto novo: [pacote de avaliação](../evaluations/requests/REQ-F04-20261208-8bd42c1.md).

## Registro: ordem da marcação `IN_EVALUATION` (2026-12-08)

O avaliador independente foi iniciado alguns instantes antes de a F04 ser marcada `IN_EVALUATION` (`55e7c59`, 22:16:36Z); a marcação foi feita durante a avaliação, antes de existir qualquer relatório, e o próprio avaliador a registrou como commit de estado sem diferença de código. O relatório EVAL-F04-003 (`evaluatedAt` 22:25:00Z) avaliou o candidato `8bd42c1`.
