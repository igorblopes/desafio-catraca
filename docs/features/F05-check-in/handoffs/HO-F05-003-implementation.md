# HO-F05-003 — Handoff de implementação da F05 (W7, CHG-012)

> Este handoff **não** é avaliação: tudo abaixo são validações do implementador. A avaliação independente executa o [contrato](../contract.md) 0.3.0 inteiro (CT-F05-001..013) em contexto novo, no commit candidato.

## Identification

| Campo | Valor |
|---|---|
| Tipo | `implementation` (implementador → avaliador) |
| Atividade | W7 (F04 ∥ F05), [CHG-012](../../../changes/CHG-012-parallel-wave-w7.md): AC-F05-014 / CT-F05-013 |
| Papel do agente | implementador |
| Feature / Wave | F05 / W7 (paralela com F04) |
| Branch | `feature/F05-checkin-feedback` (worktree `../catraca-w7-f05`), criada de `wave-7-start` (`ce01cfc`) às 21:44:54Z, junto com `feature/F04-eval-env` (21:44:52Z) |
| Commit candidato | `9d92b5f`; depois dele só este handoff, o pedido de avaliação e estado |
| Data (UTC) | 2026-12-08 |
| Ferramenta e modelo da sessão | Claude Code (desktop), sessão de implementação da W7; a mesma sessão implementou F04 e F05 em worktrees separadas, com commits intercalados |
| PR | [#47](https://github.com/igorblopes/desafio-catraca/pull/47) (aberto como rascunho logo após o primeiro commit, antes de qualquer merge da wave; o PR da F04 é o [#46](https://github.com/igorblopes/desafio-catraca/pull/46)) |

## Objective

Depois de cada resposta da R10 na seção de check-in, mostrar o código verificado (normalizado: `trim` + maiúsculas, igual ao backend) num elemento próprio (`checkin-checked-code`) e devolver o foco ao campo vazio. As cinco mensagens literais, a rota e o backend não mudam.

## Completed work

| Commit | Conteúdo |
|---|---|
| `e7fa5dc` | reabertura da F05 (`state.mjs`, `--reason CHG-012`), contrato 0.3.0 (CT-F05-013), testes Vitest de CT-F05-013 **falhando** (teste antes do código) |
| `58d6e31` | `CheckInSection.tsx`: `checkedCode` no resultado, `<p data-testid="checkin-checked-code">`, `ref` no campo e foco depois de cada resposta ou erro |
| `9d92b5f` | E2E `f05-checkin.spec.ts`: código verificado e foco na jornada real, com reutilização digitada em minúsculas e espaços (candidato) |

## Relevant artifacts

[spec §Alteração W7](../spec.md), [plano §Alteração W7](../plan.md), [contrato CT-F05-013](../contract.md), [CHG-012](../../../changes/CHG-012-parallel-wave-w7.md).

## Delivered capabilities

CAP-F05-001 com AC-F05-014 (feedback na interface). CAP-F05-002 inalterada.

## Dependencies

FND, F01, F02, F03 `COMPLETED`. Nenhuma dependência da F04 (arquivos disjuntos; só `project-state.json`, cada uma na própria entrada).

## Commands executed and results

| Comando | Resultado | Código |
|---|---|---|
| `./scripts/gates.sh --profile fast` (antes do ajuste de lint) | GATE-09 105/105 PASS (99 anteriores + 6 de CT-F05-013); GATE-08 FAIL: `react(only-export-components)` pela função exportada no arquivo do componente | 1 |
| `./scripts/gates.sh --profile fast` (função deixou de ser exportada) | PASS | 0 |
| `./scripts/gates.sh` (full, inclui o E2E) no `9d92b5f` | CI [run 48170159687](https://github.com/igorblopes/desafio-catraca/actions/runs/48170159687): PASS, 17/17 | 0 |

## Evidence references

Saídas dos gates no CI do PR #47; testes `checkin.test.tsx` (`[CT-F05-013]`) e `f05-checkin.spec.ts`.

## Decisions

- A normalização exibida é feita no cliente com a mesma regra do backend (`CheckInRules.normalizeCode`), porque a resposta da rota não devolve o código; o backend continua recebendo o código como digitado e decidindo tudo.
- O código verificado fica **fora** de `checkin-message`, para que a comparação literal das mensagens (CT-F05-011) continue exata.

## Known limitations

- Em erro técnico ou de validação o campo mantém o que foi digitado (comportamento anterior) e só recebe o foco.

## Blockers

Nenhum.

## Remaining work

Avaliação independente (EVAL-F05-003, contrato 0.3.0 inteiro), merge do PR #47 depois do relatório.

## Next action

Avaliador em contexto novo: [pacote de avaliação](../evaluations/requests/REQ-F05-20261208-9d92b5f.md).

## Registro: primeira avaliação descartada (2026-12-08)

Uma primeira avaliação independente do candidato `9d92b5f` rodou **antes** de a F05 ser marcada `IN_EVALUATION` no estado (omissão do implementador). O relatório dela nunca foi commitado e, por decisão do mantenedor (Igor, thread do projeto, 22:26Z: "pode tirar o relatório não commitado da F05 e reavaliar"), foi descartado e guardado fora do repositório. A F05 foi então marcada `IN_EVALUATION` pelo fluxo normal (`ebe47af`) e uma **nova** avaliação independente, em contexto novo, executa o contrato inteiro; o relatório dela é o EVAL-F05-003.
