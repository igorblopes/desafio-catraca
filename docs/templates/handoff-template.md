# HO-<F>-NNN — Handoff de <tipo> de <FXX>

> Template único para os handoffs de sessão ([agent-governance.md §16](../development/agent-governance.md#16-handoffs)). Local: `docs/features/<pasta>/handoffs/HO-<F>-NNN-<tipo>.md` (atividade fora de feature: `docs/handoffs/HO-<AAAAMMDD>-<tipo>-<slug>.md`). Um arquivo novo por handoff; não reescreva handoffs anteriores. O handoff de **integração** da feature (após o merge) usa o [feature-handoff-template](feature-handoff-template.md).
>
> Seja objetivo: cite arquivos, commits e evidências em vez de repetir conteúdo. Um handoff de implementação **não** substitui a avaliação independente; resultados do implementador são "validações do implementador".

## Identification

| Campo | Valor |
|---|---|
| Tipo | `implementation` (implementador → avaliador) · `evaluation` (avaliador → implementador/integrador) · `interruption` (→ sessão de retomada) · `blocker` (→ mantenedor/coordenador) |
| Atividade | ex.: "Implementação da F01", "Correção após EVAL-F01-001" |
| Papel do agente | implementador · avaliador · integrador |
| Feature / Wave | |
| Branch | |
| Commit (hash completo) | candidato, avaliado ou último commit da sessão |
| Data (UTC) | |
| Ferramenta e modelo da sessão | |

## Objective

O que esta sessão devia fazer (uma ou duas frases).

## Completed work

Tarefas do plano concluídas (`TASK-*`), checkpoints validados (`CP-*`), commits relevantes.

## Relevant artifacts

Arquivos criados ou alterados e os documentos que orientaram o trabalho (spec, plano, contrato e versões).

## Delivered capabilities

`CAP-*` entregues e o item de contrato que as comprova (ou "nenhuma").

## Dependencies

Dependências consumidas e o estado delas (status no `project-state.json`, PR, handoff).

## Commands executed and results

| Comando | Resultado | Código |
|---|---|---|
| `./scripts/gates.sh` | PASS/FAIL (GATE-xx) | |

## Evidence references

Execução dos gates (URL da CI ou `artifacts/quality-gates/<execução>/summary.json`), relatórios, saídas.

## Decisions

Decisões locais tomadas e por quê; mudanças propostas em contrato/spec (com registro de alteração, se houver).

## Known limitations

## Blockers

`BLK-*` registrados no estado (ou "nenhum").

## Remaining work

Tarefas pendentes do plano e itens do contrato ainda não exercitados.

## Next action

Uma ação concreta, com o papel responsável (ex.: "Avaliador em sessão nova: avaliar F01 no commit <sha> pelo pacote em evaluations/requests/…").
