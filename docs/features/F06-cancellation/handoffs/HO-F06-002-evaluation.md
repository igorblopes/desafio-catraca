# HO-F06-002 — Handoff de avaliação de F06

## Identification

| Campo | Valor |
|---|---|
| Tipo | `evaluation` (avaliador → integrador/mantenedor) |
| Atividade | Avaliação independente da F06 (Passo 16.2) |
| Papel do agente | avaliador |
| Feature / Wave | F06 / W5 |
| Branch | avaliada: `feature/F06-cancellation`; relatório: `docs/f06-eval-001` (a partir da `main` @ `4e13171`) |
| Commit (hash completo) | avaliado: `f4735f8f7dd83ade53d03251ec6fce8fd046fde6` |
| Data (UTC) | 2026-11-30 |
| Ferramenta e modelo da sessão | Claude Code, `claude-opus-5-5`, sessão `local_a1666b2a-5d8a-427f-8335-7b5098bcfb02` |

## Objective

Executar o contrato da F06 (0.2.0) no commit candidato, em contexto e ambiente isolados, e produzir um relatório novo.

## Completed work

- Relatório [EVAL-F06-001-20261130.md](../evaluations/EVAL-F06-001-20261130.md): **APROVADA**, CT-F06-001..019 em PASS (19/19), sem FAIL, BLOCKED ou NOT_RUN; testes complementares C1–C10 do Passo 16.2 registrados à parte (todos OK).
- Evidências em [evaluations/evidence/EVAL-F06-001/](../evaluations/evidence/EVAL-F06-001/).
- Estado: F06 `AWAITING_EVALUATION` → `IN_EVALUATION` → `AWAITING_INTEGRATION` pelo `state.mjs`, com `latestReport`, `evaluatedCommit = candidateCommit` e veredito lidos do relatório.

## Relevant artifacts

Contrato, spec e plano da F06 no commit avaliado; [features/README §4–§6](../../README.md#4-regras-comuns-de-avaliação); [shared-test-procedures.md](../../shared-test-procedures.md); pedido [REQ-F06-20261130-f4735f8.md](../evaluations/requests/REQ-F06-20261130-f4735f8.md).

## Delivered capabilities

Nenhuma (o avaliador não altera código).

## Dependencies

FND, F01–F05 `COMPLETED`.

## Commands executed and results

| Comando | Resultado | Código |
|---|---|---|
| `./scripts/up.sh` (`CATRACA_ENV=eval-f06`, porta 8096, perfil `default,seed`) | READY | 0 |
| Itens CT-F06-001..019 (HTTP, SQL, tempo oficial, concorrência, Playwright do avaliador) | 19 PASS | — |
| `./scripts/gates.sh` no commit avaliado | PASS — BASELINE ATUAL, 17/17 (execução `20261130t161314z-f9b092`, `dirty=false`) | 0 |
| `./scripts/eval/official-concurrency.sh` (2 rodadas) | PASS | 0 |
| `./scripts/down.sh` + `./scripts/up.sh` (reinício) | ingressos cancelados/estornados preservados | 0 |
| `node scripts/governance/validate-state.mjs --summary` | consistente | 0 |

## Evidence references

Ver §8 do relatório.

## Decisions

- Consultas com polling de 250 ms feitas por sessão `psql` persistente no container `db` porque `scripts/db-sql.sh` leva ~10 s por chamada nesta máquina (relatório §7).

## Known limitations

Relatório §7. O painel (F07) não foi avaliado; seus critérios continuam no contrato da F07.

## Blockers

Nenhum.

## Next steps

- **Atenção do integrador/mantenedor:** a `main` já contém a F06 (PR #28 mergeado em `4e13171` antes desta avaliação, contrariando AGENTS.md §17). O código integrado é idêntico ao avaliado (`git diff 07afc76 4e13171` vazio). Falta integrar este relatório (PR de `docs/f06-eval-001`) e registrar a integração da F06 no estado (`AWAITING_INTEGRATION` → `COMPLETED` com `--pr`/`--integrated`), conforme o integrador decidir.
