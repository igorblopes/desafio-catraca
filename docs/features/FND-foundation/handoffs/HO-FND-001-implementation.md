# HO-FND-001 — Handoff de implementação da FND

## Identification

| Campo | Valor |
|---|---|
| Tipo | `implementation` (implementador → avaliador) |
| Atividade | Restante da fundação (TASK-FND-003 a 011), atribuída pelo mantenedor em 2026-11-29 |
| Papel do agente | implementador |
| Feature / Wave | FND / W0 |
| Branch | `feature/FND-foundation` (de `main` @ `15a3261`) |
| Commit candidato | registrado em `project-state.json` (`implementation.candidateCommit`) |
| Ferramenta | Claude Code |

## Objective

Entregar CAP-FND-001..006 para avaliação independente pelo [contrato](../contract.md).

## Completed work

| Tarefa | Entrega |
|---|---|
| TASK-FND-001 | ADRs aceitos (CHG-001), brief reconciliado e DIV-P04-05..07 decididas (CHG-002) |
| TASK-FND-002, 009 | Já entregues nos Passos 05 e 06; acrescidos `/api/health` e `docker-compose.no-ports.yml` |
| TASK-FND-003 | `V1_001__base_schema.sql` |
| TASK-FND-004 | `shared`: `Money`, bean `Clock`, `ApiError`, erro de banco, `requestId`, mascaramento de logs; `READ COMMITTED` fixado no pool; logs JSON |
| TASK-FND-005 | `EventLocks`, `EventCancellation`, porta `OccupancyQuery` |
| TASK-FND-006 | `TicketTransitions`, `TicketLifecycle`, `TicketQueries`, `TicketOccupancyQuery`, gerador de código |
| TASK-FND-007 | `SecurityConfiguration` (duas cadeias por prefixo), `CurrentActor` e `PartnerAuthenticator` com implementação que nega tudo |
| TASK-FND-008 | Mecanismo do Passo 06; testes de idempotência e do comando sem servidor web |
| TASK-FND-010 | Regras ARCH-05..09; gates sem portas, `--only=G1..G7`, seed 2× no GATE-11, `reports/latest/` |
| TASK-FND-011 | Cliente HTTP, agregador de rotas, `RequireRole`; `AGENTS.md`, README e guias |

## Delivered capabilities

CAP-FND-001..006, comprováveis por CT-FND-001..014. Nenhuma capacidade de negócio.

## Interfaces

`br.com.catraca.events.api.{EventStatus, EventSnapshot, EventLocks, EventCancellation}`, `events.api.spi.OccupancyQuery`, `tickets.api.{TicketStatus, Channel, NewTicket, TicketView, CancelCounts, TicketLifecycle, TicketQueries}`, `identity.api.{Role, Actor, CurrentActor, Partner, PartnerAuthenticator}`, `shared.money.Money`, `shared.error.ApiError`. Frontend: `shared/api/httpClient.ts`, `shared/routing/{featureRoutes, RequireRole, actorContext}`.

**Como estender:** seed = um bean `SeedContributor` idempotente no módulo; rota do frontend = `features/<x>/routes.tsx` e uma linha em `shared/routing/featureRoutes.ts`; migration = arquivo na faixa da feature.

## Decisions

| Decisão | Motivo |
|---|---|
| Segurança em `identity.web.SecurityConfiguration`, não em `config/` (plano §8) | Um pacote de primeiro nível novo violaria ARCH-01 e a arquitetura aceita; `identity` é o dono da autenticação |
| Colisão de código com `ON CONFLICT (code) DO NOTHING`, sem savepoint | Mesmo efeito pedido na spec: repete só o INSERT, sem abortar a transação nem soltar o lock |
| `lock_timeout` esgotado é convertido em `CannotAcquireLockException` | O Spring não classifica o SQLSTATE 55P03 |
| Escrita em `tickets` e `EventCancellation` exigem transação ativa | A spec pressupõe lock já obtido na transação do chamador |
| `CHECK` de canal também proíbe `participant_id` em venda de parceiro | O brief diz que a compra pela API não se vincula a conta de participante |
| Sem `CHECK` de formato no código do ingresso | As fixtures do PROC-FIXTURE usam minúsculas; o formato é garantido pelo gerador |
| React Router 8.5.3 e `spring-security-test` | ADR-002 pede a versão estável do React Router; teste de papéis por prefixo |
| Gates sem porta publicada | ADR-012 e CT-FND-009; o Passo 07 publicava porta aleatória em 127.0.0.1 |
| `CatracaApplicationSmokeTest` recebe `JdbcClient` substituto | O teste roda sem banco e agora há repositórios no contexto |

## Validações do implementador (não são avaliação)

Registradas no pedido de avaliação e na execução dos gates do commit candidato.

## Known limitations

- `CurrentActor`, `PartnerAuthenticator` e o usuário do Spring negam tudo até a F01.
- A seed não cria dados (F01). Não há gateway nem worker (F03).
- G4 (concorrência e assíncrono) sem suíte até F03/F04.
- Desenvolvimento e gates feitos no Windows com Git Bash e na CI Linux; o brief pede WSL no Windows e ele ainda não está instalado.
- CT-FND-012 teve o texto atualizado (CHG-003): conferir.

## Blockers

Nenhum crítico. BLK-003 (proteção da `main`) segue aberto.

## Remaining work

TASK-FND-012: avaliação independente, correções se houver, PR, merge e handoff de integração.

## Next action

Avaliador em **sessão nova**: seguir [evaluator.md](../../../agents/evaluator.md) com o pedido em `../evaluations/requests/`.
