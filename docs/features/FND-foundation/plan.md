# FND — Fundação e harness · Plano

> Sequência de implementação da wave W0: do esqueleto do repositório até o commit candidato avaliado. Cada tarefa termina num estado verificável; os testes entram junto com cada primitiva, não no fim.

## 1. Identificação

| Campo | Valor |
|---|---|
| Feature / Wave | FND / W0 |
| Versão / Status | 0.1.0 / Rascunho |
| Branch | `feature/FND-foundation` |

## 2. Objetivo da implementação

Entregar CAP-FND-001..006 com AC-FND-001..006 e AC-ENG-001..005, 008 (higiene), 009 aprovados por avaliador independente, e com as interfaces de [spec §19](spec.md#19-interfaces-de-integração) disponíveis para F01–F07.

## 3. Referências

[spec.md](spec.md) · [contract.md](contract.md) · [PRD §13.1, §27](../../PRD.md#271-fundação-w0) · [architecture.md §24, §25](../../architecture.md#24-infraestrutura-local)

## 4. Wave

W0, sequencial. Habilita W1.

## 5. Dependências

Nenhuma feature. Depende do **Passo 05** (estrutura do repositório) se ele já tiver criado o esqueleto; caso contrário TASK-FND-002 cria.

## 6. Pré-requisitos

| Item | Situação em 2026-11-29 |
|---|---|
| ADR-003, 004, 006, 009, 011, 012 revisados ou "assumidos" por decisão humana registrada | ✅ `Accepted` (CHG-001, 2026-11-29) |
| DIV-P04-05/06/07 decididas (esquema e faixas de migration) | ✅ CHG-002 |
| Brief verificado (se chegou, reconciliar antes) | ✅ recebido e reconciliado (CHG-002) |
| Spec, plano e contrato da FND | ✅ este passo |

## 7. Estado esperado do repositório

Partida: `main` com `docs/` (Passos 01–04) e o que o Passo 05 criar (estrutura de pastas, build vazio). Nenhum código de produto.

## 8. Componentes afetados

```text
backend/src/main/java/br/com/catraca/
├── shared/                     # Money, Clock, ApiError, advice, config de transação
├── identity/api/               # Actor, Role, CurrentActor, Partner, PartnerAuthenticator (interfaces)
├── events/api/ (+ spi/)        # EventStatus, EventSnapshot, EventLocks, EventCancellation, OccupancyQuery
├── events/persistence/         # implementação de EventLocks e EventCancellation
├── tickets/api/                # enums, TicketView, NewTicket, TicketLifecycle, TicketQueries
├── tickets/domain/             # TicketTransitions, gerador de código
├── tickets/application/        # TicketLifecycleImpl
├── tickets/persistence/        # SQL de tickets, TicketOccupancyQuery
└── config/SecurityConfig.java  # regras por prefixo
backend/src/main/resources/db/migration/V1_0NN__*.sql
backend/src/test/java/.../architecture/ArchitectureTest.java
frontend/src/{shared/api,shared/routing,features/}   # cliente HTTP, agregador de rotas
docker-compose.yml · package.json (scripts) · scripts/ · .env.example · AGENTS.md · docs/project-state.md
```

Nomes de pacote e pastas: propostos em [architecture.md §10](../../architecture.md#10-organização-dos-módulos); confirmados no Passo 05.

## 9. Estratégia de implementação

De dentro para fora: esquema → primitivas com testes de integração contra PostgreSQL real → regras de arquitetura → harness. O harness de gates nasce cedo (TASK-FND-010 logo após as primeiras migrations, em versão mínima) para que cada tarefa seguinte já rode dentro do gate.

## 10. Sequência de tarefas

| ID | Nome | Dep. | Descrição | Entradas | Componentes | Restrições | Resultado | Validação | Critérios |
|---|---|---|---|---|---|---|---|---|---|
| TASK-FND-001 | Validar pré-requisitos | — | Conferir brief, status dos ADRs e decisões DIV-P04-05..07; registrar no handoff o que foi assumido | §6 | `docs/` | Não começar com ADR rejeitado | Registro de partida | Inspeção | — |
| TASK-FND-002 | Preparar branch e esqueleto | 001 | Branch `feature/FND-foundation`; build Maven e Vite vazios (se o P05 não criou) | estrutura do P05 | raiz | Sem código de produto | Build vazio compila | G1 mínimo | AC-ENG-003 (parcial) |
| TASK-FND-003 | Migrations `V1_0NN` | 002 | 5 tabelas, `CHECK`, `UNIQUE`, índices, ajustes da [spec §18](spec.md#18-modelo-de-dados-relevante) | data-model.md | `db/migration` | Nenhuma tabela fora das 5 | Flyway aplica do zero | TS-FND-001 | AC-FND-001 |
| TASK-FND-004 | `shared` | 002 | `Money`, `Clock` bean, `ApiError`, advice, `READ COMMITTED` fixo | — | `shared` | Sem `double` para dinheiro | Tipos disponíveis | TS-FND-007 | AC-FND-006 |
| TASK-FND-005 | `EventLocks`, `EventCancellation`, `OccupancyQuery` | 003, 004 | SQL de lock com `lock_timeout`, exigência de transação ativa, porta declarada | concurrency.md P1–P9 | `events` | Nenhum outro módulo faz `FOR UPDATE` | Lock funcional | TS-FND-003, 004 | AC-FND-003 |
| TASK-FND-006 | `TicketTransitions`, `TicketLifecycle`, `TicketQueries`, `TicketOccupancyQuery` | 005 | Matriz completa, UPDATE condicional, gerador de código com retry | ADR-006 | `tickets` | Única escrita de `tickets` | Primitivas testadas | TS-FND-002, 005 | AC-FND-002, 004 |
| TASK-FND-007 | `SecurityConfig` e interfaces de `identity` | 004 | Duas cadeias, regras por prefixo, CSRF por cookie; `CurrentActor`/`PartnerAuthenticator` como interfaces com implementação "nega tudo" até F01 | security.md | `config`, `identity.api` | Features não editam `SecurityConfig` | Prefixos protegidos | IT de prefixo (401 sem sessão) | AC-FND-005 (fronteira) |
| TASK-FND-008 | Mecanismo de seed | 003 | `SeedContributor`, execução na subida e por comando, idempotência por chave natural | architecture.md §24 | `shared/seed` | Seed vazia nesta wave | `npm run seed` 2× sem efeito | TS-FND-008 | AC-ENG-005 |
| TASK-FND-009 | Compose e comandos | 002 | `db`, `api`, `web`, perfil `test`; `up`, `down`, `down:clean`, `logs`, `db:sql`; projeto por pasta; porta configurável; health | ADR-012 | `docker-compose.yml`, `package.json`, `scripts/` | Sem `container_name`; banco sem porta publicada | Ambiente sobe de clone limpo | CT-FND-007, 008 | AC-ENG-001, 002 |
| TASK-FND-010 | Gates G1–G7 e ArchUnit | 003 (mínimo), 006, 009 | `npm run gates` em projeto efêmero sem portas, `tmpfs`; relatórios em `reports/`; regras ArchUnit; G7 (LOG-01, segredos) | testing-strategy §7, §9 | `scripts/gates`, testes | Mesmo comando local e CI | Gates verdes | CT-FND-005, 009, 011 | AC-FND-005, AC-ENG-003, 004, 008 |
| TASK-FND-011 | Frontend, `AGENTS.md`, estado, README | 007, 009 | Cliente HTTP, agregador de rotas, `RequireRole`; `AGENTS.md` com regras de fronteira, contratos, avaliação, imutabilidade, branches; `docs/project-state.md` pelo template; README com comandos | templates | `frontend/`, raiz | Sem telas de produto | Documentos presentes | CT-FND-012 | AC-ENG-009, AC-ENG-020 (criação) |
| TASK-FND-012 | Commit candidato, avaliação, PR, handoff | 010, 011 | Gates verdes; registrar hash; pedir avaliação; corrigir reprovações; PR (merge sem squash); gates na `main`; handoff; estado | contrato | — | Implementador não avalia | FND `Concluída` | Relatório EVAL-FND | todos |

## 11. Estratégia de testes

| Camada | Quem | O quê |
|---|---|---|
| Testes do implementador | Implementador | TS-FND-001..009 (UT, IT, ARCH) |
| Gates automatizados | Harness | G1–G3 e G7 obrigatórios na W0; G4–G6 com suítes vazias ou mínimas (G6 já executa clone → up → seed 2× → down) |
| Avaliador independente | Avaliador | [contract.md](contract.md) CT-FND-001..014 |
| Homologação | HML | Reexecuta CT-FND-007/008 (G6) na `main` final |

## 12. Checkpoints

| Checkpoint | Resultado esperado | Validação |
|---|---|---|
| CP-FND-01 | Esquema aplicado do zero | TS-FND-001 verde |
| CP-FND-02 | Primitivas de evento e ingresso | TS-FND-002..005 verdes |
| CP-FND-03 | Fronteiras protegidas | ArchUnit verde; prova negativa falha como esperado |
| CP-FND-04 | Ambiente reproduzível | clone limpo → `up` → health → `down` |
| CP-FND-05 | Gates unificados | `npm run gates` com relatórios em `reports/` |
| CP-FND-06 | Implementação candidata | Gates G1–G3, G6 (mínimo), G7 verdes; commit registrado |

Checkpoints não são aprovação.

## 13. Comandos de validação

Todos [PLANEJADO] e criados nesta wave: `npm run up`, `npm run down`, `npm run down:clean`, `npm run gates`, `npm run gates -- --only=G2,G3`, `npm run seed`, `npm run db:sql -- "<SQL>"`. Existentes: `git`, `docker compose`.

## 14. Restrições de implementação

As da [spec §28](spec.md#28-restrições-de-implementação). Mudança de interface depois do congelamento (fim de W3) só aditiva.

## 15. Estratégia de integração

1. Revisar Provides (spec §12) contra as assinaturas reais. 2. Gates. 3. Registrar commit candidato no estado. 4. Avaliação independente. 5. Corrigir e reavaliar (novo relatório). 6. PR com merge sem squash. 7. Gates na `main`. 8. Sem XAC nesta wave. 9. Estado: FND `Concluída`; handoff publicado.

## 16. Preparação para avaliação independente

README com comandos; `.env.example`; contrato referenciando nomes reais de comandos (atualização de nomes é mudança de texto `0.1.1`, não de exigência); relatórios de gate gerados no mesmo diretório `reports/`.

## 17. Entregáveis

Os da [spec §30](spec.md#30-entregáveis-esperados) + relatório EVAL-FND-NNN aprovado + handoff `docs/features/FND-foundation/handoff.md`.

## 18. Definition of Done

[PRD §31](../../PRD.md#31-definition-of-done) + interfaces da spec §19 presentes com Javadoc apontando para a spec + `AGENTS.md` e `docs/project-state.md` na `main`.

## 19. Handoff

Template [feature-handoff-template.md](../../templates/feature-handoff-template.md). Destacar: assinaturas reais, nomes finais dos comandos, como escrever um `SeedContributor`, como registrar rota no frontend, faixas de migration.

---

## Notas de implementação (Passo 19, 2026-11-30)

> Seção **acrescentada** na consolidação documental. O texto acima é a estratégia planejada original e não foi alterado; esta seção registra o que foi efetivamente executado, com base no handoff, no relatório e no código da `main` @ `9158041`. Ela não substitui o contrato nem a avaliação.

| Item | Valor |
|---|---|
| Situação | implementada, avaliada e integrada (`COMPLETED` no [project-state.json](../../../project-state.json)) |
| Commit candidato | `2dd9630` |
| Relatório mais recente | [EVAL-FND-001-20261129.md](evaluations/EVAL-FND-001-20261129.md) |
| Integração | PR [#6](https://github.com/igorblopes/desafio-catraca/pull/6), merge `6293b35` |
| Handoff de implementação | [HO-FND-001-implementation.md](handoffs/HO-FND-001-implementation.md) |
| Arquitetura implementada | [as-built.md](../../architecture/as-built.md) |

Mudanças de estratégia em relação ao plano (fonte: handoff e commits do PR). As tarefas não foram marcadas uma a uma: a evidência de execução é o conjunto de commits do PR, o handoff e o relatório de avaliação.

- As tarefas TASK-FND-002, 008, 009 e 010 foram entregues antes da avaliação pelos PRs #1 e #2 (Passos 05–07); as demais, na branch `feature/FND-foundation` (PR #6). As notas da entrada FND no `project-state.json` ainda descrevem a situação anterior à avaliação (registrado no relatório de consolidação; a correção é do integrador).
