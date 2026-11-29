# HO-20261129 — Handoff de partida da W4 para o implementador da F05

> Handoff de atividade fora de feature ([template](../templates/handoff-template.md)): coordenação da wave paralela (Passo 12) → implementador da F05 (Passo 14). Baseline, branch e worktree já criadas em 2026-11-29; F03 aceita pelo mantenedor com o relatório independente ainda pendente ([readiness](../development/parallel-wave-04-readiness.md)). Não substitui spec, plano nem contrato.

## Identification

| Campo | Valor |
|---|---|
| Tipo | `blocker` → implementação (partida da wave) |
| Atividade | Preparação da wave paralela W4 (Passo 12) |
| Papel de quem recebe | Implementador (sessão B) |
| Feature / Wave | F05 — Check-in de participantes / W4, **simultânea** com F04 |
| Branch | `feature/F05-check-in` (criada localmente a partir da baseline; ainda sem push) |
| Worktree | `D:/Projetos/Fullcycle/catraca-f05` (criada, com `.env` pronto) |
| Baseline (`wave-3-done`, tag local) | `a55a47352e5203561e63b082a4fd3c132a591b6d` — mesmo SHA da F04 |
| Data (UTC) | 2026-11-29 |

## Objective

Implementar CAP-F05-001/002: check-in atômico, de uso único, com a precedência da R10 e as cinco mensagens literais, na página de gestão do evento, para ingressos de qualquer canal, até um commit candidato com gates verdes. Não começar antes da baseline e da atribuição pelo mantenedor. **Não depende da F04.**

## Documents (ler nesta ordem, nada além)

1. [AGENTS.md](../../AGENTS.md) e [implementer.md](../agents/implementer.md)
2. [spec](../features/F05-check-in/spec.md), [plan](../features/F05-check-in/plan.md), [contract](../features/F05-check-in/contract.md) 0.2.0
3. [architecture.md §17](../architecture.md#17-check-in), [concurrency.md §8](../architecture/concurrency.md#8-check-in-concorrente), ADR-004, ADR-006
4. [parallel-wave-04.md](../development/parallel-wave-04.md) §5–§9, §12–§16, §20
5. [HO-F03-001](../features/F03-purchases/handoffs/HO-F03-001-implementation.md) §"Para W4 e seguintes" e o `EVAL-F03-*` mais recente (pendente)

## Environment

| Item | Valor |
|---|---|
| `.env` da worktree (não versionado) | `CATRACA_ENV=f05` e `CATRACA_HTTP_PORT=8085` |
| Projeto Compose / volume / imagens | `catraca-f05` / `catraca-f05_db-data` / `catraca-f05-{api,web}` |
| URL | http://localhost:8085 |
| Subir / derrubar | `./scripts/up.sh` / `./scripts/down.sh` (só este ambiente) |
| SQL / fixtures | `./scripts/db-sql.sh "<SQL>"` (só no próprio ambiente) |
| Gates | `./scripts/gates.sh` · `--profile fast` durante o trabalho |

## Consumes (interfaces reais)

| Capacidade | Interface | Regra de uso |
|---|---|---|
| CAP-F01-001/002 | `CurrentActor.require(Role.ORGANIZER)`; `/api/organizer/**` já exige ORGANIZER | Ator vem da sessão, nunca do corpo |
| CAP-F02-003 | `EventLocks.lockOwnedForShare(eventId, organizerId)` → `Optional<EventSnapshot>` | Dentro da transação; vazio → 404 `not_found` **antes** da precedência |
| CAP-F03-002 | `TicketQueries.findByCode(code)` (código normalizado: trim + maiúsculas) → `TicketView(status, checkedIn, eventId, …)` | Ingresso de outro evento = "Ingresso inválido para este evento" |
| CAP-FND-004 | `TicketLifecycle.markCheckedIn(ticketId)` → `boolean` | **Única** escrita; não altera `status`; `false` ⇒ reler e reaplicar a precedência |
| CAP-F02-005 | `registerManagementSection({ id: 'checkin', … })` em `features/organizer-events/managementSections.ts` | Registro num arquivo da F05, importado por **uma** linha no agregador `frontend/src/shared/routing/AppRoutes.tsx` |

> [!CAUTION]
> A F05 usa o código, o estado e a identificação dos ingressos da F03/FND. Não cria domínio paralelo de ingressos, segunda coluna de check-in nem migration (o esquema `V1_001` já tem `checked_in`, `checked_in_at` e as constraints).

## R10 — precedência (mensagens literais)

| Ordem | Condição | Mensagem |
|---|---|---|
| 1 | Código inexistente ou de outro evento | Ingresso inválido para este evento |
| 2 | Evento cancelado | Evento cancelado |
| 3 | Ingresso não confirmado | Ingresso não confirmado |
| 4 | Ingresso já utilizado | Ingresso já utilizado |
| 5 | Nenhuma anterior | Entrada liberada |

Evento cancelado: a página pode substituir o campo pela mensagem "Evento cancelado" (alternativa do brief); a rota continua respondendo pela precedência. `checkedIn` é independente do `status`.

## Authorization and transaction

`POST /api/organizer/events/{eventId}/check-ins` `{"code": "…"}` → 200 `{outcome, message}` nas cinco saídas; 401/403 pelo prefixo; 404 `not_found` para evento alheio ou inexistente; 422 para `code` vazio ou > 32. Transação T-10: lock S do evento (dono no `WHERE`) → `findByCode` → regras → `markCheckedIn` condicional → releitura se 0 linhas. Dois check-ins simultâneos: exatamente um "Entrada liberada" (CONC-05).

## Shared files and restrictions

Ver [parallel-wave-04 §8](../development/parallel-wave-04.md#8-arquivos-compartilhados). Pode editar: `checkin/**`, `frontend/src/features/checkin/**`, uma linha no agregador de rotas, seção "Check-in" do README, a própria entrada do estado. Não edita: `SecurityConfiguration`, `tickets.*`, `events.*`, `identity.*`, `features/organizer-events/*`, migrations, arquivos da F04. Advice com `assignableTypes`. Mudança em contrato compartilhado: [§7](../development/parallel-wave-04.md#7-contratos-compartilhados-e-política-de-estabilidade).

## Checkpoints

CP-F05-01 precedência (UT de tabela) → CP-F05-02 registro atômico → CP-F05-03 CONC-05 → CP-F05-04 HTTP e página → CP-F05-05 candidato → avaliação individual (CT-F05-012 BLOCKED) → PR → CP-F05-06 IC-W4.

## Commits

Primeiro commit real logo no início (ex.: precedência pura + testes) e `git push -u origin feature/F05-check-in`; depois commits pequenos e frequentes (`feat(F05): …`, `test(F05): …`). Nada de commit vazio ou data alterada.

## Evaluation and cross-feature

Avaliador independente executa CT-F05-001..011 com ingressos reais da vitrine (cartões 0001/0002/0003) e fixtures só onde o contrato manda (evento cancelado); CT-F05-012 (XAC-F04-F05-001) fica BLOCKED até o IC-W4; ingresso de canal `partner` antes disso só por fixture. XAC da F05 na W4: XAC-F01-F05-001, XAC-F02-F05-001, XAC-F03-F05-001..005, XAC-FND-F05-001. Cancelamento real: F06 (W5).

## Blockers

| Impedimento | Ação | Responsável |
|---|---|---|
| `EVAL-F03` ainda não publicado (F03 aceita pelo mantenedor) | Conferir o relatório antes de pedir `IN_PROGRESS`; se a F03 for reprovada, receber a correção por `git merge main` | Integrador / mantenedor |
| Atribuição explícita da F05 | Mantenedor atribui | Mantenedor |

## Next action

Abrir uma sessão nova na worktree já criada, conferir `git rev-parse HEAD` = baseline, com a F05 em `READY` (transição do integrador), `state.mjs transition F05 IN_PROGRESS --branch feature/F05-check-in`, e começar pela TASK-F05-002 **ao mesmo tempo** que a sessão da F04. Não esperar a F04.
