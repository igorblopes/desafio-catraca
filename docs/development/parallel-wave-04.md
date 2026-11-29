# Wave W4 — F04 ∥ F05: documento operacional

> Como a wave paralela é preparada, executada, avaliada e integrada. Este documento **não repete** PRD, specs, contratos nem governança: aponta para eles e registra só o que é operacional da W4 (baseline, ambientes, fronteiras, comandos, riscos). Situação da prontidão: [parallel-wave-04-readiness.md](parallel-wave-04-readiness.md). Evidências futuras: [parallel-wave-04-evidence.md](parallel-wave-04-evidence.md).

| Campo | Valor |
|---|---|
| Wave | W4 ([PRD §23–§24](../PRD.md#24-estratégia-de-paralelização)) |
| Features | F04 — API de parceiros · F05 — Check-in de participantes |
| Preparação | Passo 12, 2026-11-29 |
| Situação | **Preparada: branches, worktrees e ambientes criados e validados**; F03 aceita pelo mantenedor, relatório independente pendente (ver §3) |

## 1. Objetivo

Permitir que F04 e F05 sejam implementadas **ao mesmo tempo**, por sessões independentes, em branches e worktrees próprias, a partir da **mesma** baseline, sem que uma dependa do código da outra, e com avaliação, PR e integração próprios. A comprovação do paralelismo é a lista real de commits dos dois PRs (§20).

## 2. Features participantes

| Feature | Spec / Plano / Contrato | Módulos | Agente |
|---|---|---|---|
| F04 | [spec](../features/F04-partner-api/spec.md) · [plan](../features/F04-partner-api/plan.md) · [contract](../features/F04-partner-api/contract.md) (0.2.0) | `partnerapi` (backend), `scripts/eval/` | Implementador A; avaliador C ≠ A |
| F05 | [spec](../features/F05-check-in/spec.md) · [plan](../features/F05-check-in/plan.md) · [contract](../features/F05-check-in/contract.md) (0.2.0) | `checkin` (backend), `frontend/src/features/checkin` | Implementador B; avaliador D ≠ B |

## 3. Baseline

Regra ([PRD §24.1](../PRD.md#241-partida-comum), [governança §11](agent-governance.md#11-desenvolvimento-paralelo)): F04 e F05 partem do **mesmo commit da `main`** que contém F03 **aprovada e integrada**, com o `./scripts/gates.sh` completo verde **nesse SHA exato**. Esse commit recebe a tag `wave-3-done` e é gravado em `checkpoints[wave-3-done].commit` e `parallelWave.baseCommit` pelo integrador.

| Item | Situação em 2026-11-29 |
|---|---|
| **Baseline da W4** | **`a55a47352e5203561e63b082a4fd3c132a591b6d`** (`main` = `origin/main`, merge do PR #13); tag anotada local `wave-3-done` |
| Decisão | O mantenedor (Igor) aceitou a F03 como dependência da wave em 2026-11-29 20:46 UTC ("Eu aprovo a F03. pode seguir"), com a avaliação independente ainda em andamento |
| F03 na `main` | Código do candidato `a366b93` integrado pelos PRs #12 e #13 **antes** da avaliação independente; depois de `a366b93` só há docs e estado (`f8990e3`) |
| Avaliação de F03 | **Em andamento** (pedido [REQ-F03-20261129-a366b93](../features/F03-purchases/evaluations/requests/REQ-F03-20261129-a366b93.md)); nenhum `EVAL-F03-*` ainda |
| Estado de F03 | `AWAITING_EVALUATION`; `integration` vazio |
| Gates na baseline | `./scripts/gates.sh` = 0 em `a55a473` (GATE-01..17); repetidos nas duas worktrees ([prontidão §3](parallel-wave-04-readiness.md#3-baseline)) |

> [!IMPORTANT]
> A aceitação do mantenedor **não substitui** o relatório independente da F03 (brief: cada feature tem avaliação própria). Enquanto não houver `EVAL-F03-*` aprovado, o validador não aceita F04/F05 em `READY`/`IN_PROGRESS` e o integrador não fecha a F03. Se a avaliação reprovar, a correção entra na `main` por `fix/F03-…` e as duas branches recebem a correção pelo mesmo `git merge main` (sem rebase), registrando o fato no handoff; a baseline de partida continua sendo `a55a473` para fins de paralelismo.

**Gravação da baseline (integrador):** `git push origin wave-3-done` (a tag hoje é só local, porque a F03 ainda não tem relatório) → `state.mjs` (checkpoint `wave-3-done` + `parallelWave.baseCommit = a55a473…`) num commit `chore(state): …` **posterior** na `main`, depois do `EVAL-F03` aprovado. As branches partem de `a55a473`, não do commit de estado; recebem o estado consolidado no `git merge main` antes do PR ([project-state-guide §6](project-state-guide.md#6-atualização-concorrente), regra 3).

## 4. Dependências

```mermaid
flowchart LR
    FND["FND fundação"]:::fnd --> F01["F01 identidade"]:::seq
    F01 --> F02["F02 eventos e vitrine"]:::seq
    F02 --> F03["F03 compras e pagamentos"]:::seq
    F03 --> B{{"wave-3-done baseline comum"}}:::chk
    B --> F04["F04 API de parceiros"]:::par
    B --> F05["F05 check-in"]:::par
    F04 -. "validação IC-W4 (XAC-F04-F05-001/002)" .-> IC{{"IC-W4 na main"}}:::chk
    F05 -. "validação IC-W4" .-> IC
    IC -.-> F06["F06 cancelamento W5"]:::seq
    classDef fnd fill:#F3F4F6,stroke:#6B7280,color:#111827
    classDef seq fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef par fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
    classDef chk fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
```

| Tipo | F04 | F05 |
|---|---|---|
| Implementação | F01 (CAP-F01-003), F02 (CAP-F02-001), F03 (CAP-F03-001..003, 005) | F01 (CAP-F01-001/002), F02 (CAP-F02-003, 005), F03 (CAP-F03-002), FND (CAP-FND-004 `markCheckedIn`) |
| Integração | F05 integrada para CT-F04-021 | F04 integrada para CT-F05-012 |
| Validação futura | F06 (XAC-F04-F06-001, XAC-M-002), F07 (XAC-M-003, XAC-M-008, XAC-F03-F07-003) | F06 (XAC-F05-F06-001..003, XAC-M-007), F07 (XAC-F05-F07-001, XAC-M-004) |
| Entre F04 e F05 | **Nenhuma dependência de implementação.** Só a validação integrada IC-W4 | idem; ingresso de canal `partner` por fixture até o IC-W4 |

Fonte do grafo: [dependency-graph.md](../product/dependency-graph.md), [PRD §22](../PRD.md#22-grafo-de-dependências). A revisão do Passo 12 não encontrou aresta nova.

## 5. Provides e Consumes (interfaces reais na `main` a55a473)

| Capacidade | Provedor | Interface real | F04 | F05 | Restrição transacional | Evidência |
|---|---|---|---|---|---|---|
| Identidade autenticada | F01 | `identity.api.CurrentActor` (`SessionCurrentActor`) | — | `require(ORGANIZER)` | — | `SecurityIT`, EVAL-F01-001 |
| Autorização por perfil | F01/FND | `SecurityConfiguration`: `/api/organizer/**` → `ORGANIZER` | — | Sim (prefixo) | — | EVAL-F01-001 |
| Autenticação de parceiro | F01 | `PartnerAuthenticator` (`HashedPartnerAuthenticator`) + `PartnerKeyFilter` na cadeia `/api/partner/**` | Sim (pronto: 401 `{"error":"unauthorized"}`) | — | — | README "Contas de desenvolvimento"; EVAL-F01-001 |
| Eventos publicados | F02 | `EventQueries.listPublished()` / `findPublished` → `PublicEventView(id, name, startsAt, venue, priceCents, availableSeats)` | Sim (DTO próprio omite `venue`) | — | sem lock | EVAL-F02-001 |
| Propriedade do evento | F02/FND | `EventLocks.lockOwnedForShare(eventId, organizerId)` | — | Sim (404 se vazio) | exige transação ativa; lock S, timeout 5 s | `JdbcEventLocks` |
| Estado do evento | F02 | `EventSnapshot` (via lock) | indireto (compra) | regra 2 da R10 | sob lock | — |
| Preço atual e vagas | F02/F03 | `PublicEventView.priceCents/availableSeats` (fórmula única) | Sim | — | sem lock | EVAL-F02-001 |
| Compra transacional | F03 | `PurchaseService.purchase(PurchaseCommand.partner(...))` → `PurchaseResult` (`Accepted`/`InvalidRequest`/`EventNotAvailable`/`SoldOut`) | Sim | **Não** | **fora** de transação (abre T-01 própria) | `PurchaseIT`, `PurchaseConcurrencyIT` (validações do implementador; avaliação pendente) |
| Ingresso por ID | F03 | `TicketQueries.findById` → `TicketView` | Sim | opcional | sem lock | idem |
| Ingresso por código | F03/FND | `TicketQueries.findByCode` | — | Sim | sem lock (decisão sob lock S do evento) | idem |
| Estado e `checkedIn` | FND/F03 | `TicketView.status`, `TicketView.checkedIn` | leitura | leitura | — | idem |
| Marcar entrada | FND | `TicketLifecycle.markCheckedIn(ticketId)` → `boolean` (só `confirmed` e não usado) | **Proibido** | única escrita | transação do chamador + lock S do evento | `TicketLifecycleService` |
| Seção na página de gestão | F02 | `registerManagementSection` em `features/organizer-events/managementSections.ts` | — | Sim | — | `organizerEvents.test.tsx` |

**Pendência comum:** as interfaces de F03 só ficam "congeladas" quando F03 for aprovada (`wave-3-done`). Javadoc de `PurchaseService`, `PurchaseCommand` e `PurchaseResult` já declara o congelamento.

## 6. Fronteiras de responsabilidade

| | Agente A — F04 | Agente B — F05 |
|---|---|---|
| Faz | DTOs e controllers de `/api/partner/*`; validação do corpo; mapeamento `PurchaseResult` → status/código literal (um `PartnerErrorMapper`); listagem; consulta; testes de contrato; `scripts/eval/official-concurrency.sh` + `npm run eval:concurrency`; seção "API de parceiros" do README | `CheckInRules` (precedência pura) + constantes de mensagem; `CheckInService` transacional (lock S → `findByCode` → regras → `markCheckedIn` → releitura); rota `POST /api/organizer/events/{id}/check-ins`; seção de check-in registrada na página de gestão; testes UT/IT/CONC-05/E2E; seção "Check-in" do README |
| Não faz | Reserva de vagas, lock, contagem, validação de cartão (é do `PurchaseService`); autenticação de chave (já existe); acesso a persistência ou `payments`; frontend | Domínio de ingressos paralelo; mudança de `status`; segunda representação de check-in; API de parceiros; nova página ou URL |
| Edita fora do módulo | `package.json` (1 linha), README (própria seção), própria entrada do estado | `AppRoutes.tsx` ou agregador equivalente (1 linha de import), README (própria seção), própria entrada do estado |

## 7. Contratos compartilhados e política de estabilidade

Baseline de contratos = pacotes `identity.api`, `events.api`, `events.api.spi`, `tickets.api`, `tickets.api.spi`, esquema `V1_001`, cadeias de `SecurityConfiguration`, `managementSections.ts`, no SHA `wave-3-done`. Estados de ingresso: literais `pending|confirmed|declined|cancelled|refunded`; `checked_in` independente do status.

Mudança durante a wave ([governança §11](agent-governance.md#11-desenvolvimento-paralelo)):

1. **Aditiva** (novo método, novo record, novo valor opcional) — permitida se o agente: registra motivação e consumidores no handoff; avisa o coordenador humano **antes** do PR; inclui teste; não altera assinatura existente.
2. **Incompatível** (renomear, mudar semântica, assinatura, esquema) — o agente **para**, registra `state.mjs block <F> --category INTEGRATION_CONFLICT …`, e o coordenador decide (ADR novo, fora da wave). Nenhum agente edita arquivo que pertence ao outro.
3. A outra feature recebe a mudança só pelo `git merge main` depois da integração de quem a introduziu.

## 8. Arquivos compartilhados

| Arquivo ou componente | F04 modifica? | F05 modifica? | Classe | Risco | Estratégia |
|---|---|---|---|---|---|
| `tickets.api.*`, `events.api.*`, `identity.api.*` | Não (consome) | Não (consome) | Somente leitura | Médio se alguém editar | §7 |
| `TicketLifecycleService`, `TicketWriteRepository` | Não | Não (chama `markCheckedIn`) | Somente leitura | Baixo | Se `markCheckedIn` precisar mudar: §7 |
| `identity/web/SecurityConfiguration.java` | Não (prefixo `/api/partner/**` e filtro já existem) | Não (`/api/organizer/**` já exige ORGANIZER) | Somente leitura | Baixo | Fechada na FND; exceção = §7 |
| `PartnerKeyFilter` | Não | Não | Somente leitura | Baixo | — |
| Tratadores de erro (`shared.error.DataErrorHandler` global da FND; advices por controller) | Não: `PartnerErrorMapper` próprio em `partnerapi.web` | Não: erros próprios em `checkin.web` | Somente leitura | Médio (semântico) | Advice com `assignableTypes` (padrão de `EventErrorHandler`/`TicketErrorHandler`), nunca global |
| `db/migration/` | Nenhuma prevista (faixa `V4_*`) | Nenhuma prevista (faixa `V5_*`) | Exclusivo por faixa | Baixo | §9 |
| `application*.yml`, `docker-compose*.yml`, `.env.example` | Não | Não | Somente leitura | Baixo | Mudança só aditiva e registrada |
| `pom.xml`, `package.json`, lockfiles | `package.json`: 1 script `eval:concurrency` | Não | Alteração coordenada | Baixo | Commit `build(deps)` próprio se dependência; avisar |
| `frontend/src/shared/routing/AppRoutes.tsx` (agregador) | Não | 1 linha de import do registro da seção | Exclusivo F05 nesta wave | Baixo | F06/F07 fazem o mesmo depois |
| `features/organizer-events/*` | Não | Não (usa o ponto de extensão) | Somente leitura | Baixo | — |
| `README.md` | Seção "API de parceiros" | Seção "Check-in" | Alteração coordenada | Médio (textual) | Seções separadas; conflito resolvido no 2º PR |
| `project-state.json` | Só entrada F04 | Só entrada F05 | Alteração coordenada | Médio (textual) | [project-state-guide §6](project-state-guide.md#6-atualização-concorrente) |
| `scripts/gates.sh`, `tests/`, gates | Não | Não | Somente leitura | Baixo | Só FND/Passo 07 altera |
| Testes compartilhados (ArchUnit genéricas) | Não | Não | Somente leitura | Baixo | Testes novos só no próprio módulo |
| `AGENTS.md`, `docs/development/*` | Não | Não | Somente leitura | Baixo | Coordenador |

Conflito textual é aceitável e esperado (README, estado). O risco real é **semântico**: dois `@RestControllerAdvice` globais, mudança de `markCheckedIn`, nova regra de visibilidade fora de `EventQueries`.

## 9. Estratégia de migrations

Existe só `V1_001__base_schema.sql` (F01–F03 não criaram migration). O esquema já tem tudo que a W4 usa: `tickets.checked_in`, `checked_in_at` (com `tickets_checked_in_at_check` e `tickets_checked_in_status_check`), `buyer_email`, `partner_id`, `partner_credentials`. **Nenhuma migration é esperada.** Se surgir uma necessidade real: F04 usa `V4_001__…`, F05 `V5_001__…` (versões distintas, ordem de execução estável após o merge), nunca editam `V1_001` e nunca criam migration vazia para reservar número. Não criar segunda representação de check-in.

## 10. Estratégia de branching

```text
main (wave-3-done = B)
├── feature/F04-partner-api   ← worktree ../catraca-f04
└── feature/F05-check-in      ← worktree ../catraca-f05
```

As duas branches foram criadas em 2026-11-29 a partir de `a55a473`, **só localmente**: o primeiro `push` é feito pelo implementador junto do primeiro commit real. Push cedo (`git push -u origin <branch>` no primeiro commit real); nada de `push --force`, `rebase` de branch publicada ou alteração de data. PR próprio de cada uma para `main`; merge commit (sem squash nem rebase-merge).

## 11. Worktrees

Criadas em 2026-11-29 (Passo 12) com os comandos abaixo, a partir do repositório principal `D:/Projetos/Fullcycle/desafio-catraca`. Para recriar numa outra máquina:

```bash
git fetch origin --tags
B=$(git rev-parse wave-3-done^{commit})
test "$B" = "$(git rev-parse origin/main)" || echo "AVISO: main avançou depois da baseline"
git worktree add -b feature/F04-partner-api ../catraca-f04 "$B"
git worktree add -b feature/F05-check-in    ../catraca-f05 "$B"
git worktree list
for w in ../catraca-f04 ../catraca-f05; do git -C "$w" status --short --branch; git -C "$w" rev-parse HEAD; done
```

Worktrees compartilham o banco de objetos e as referências do repositório (`.git`), mas têm diretório de trabalho, `HEAD` e index próprios. **Não isolam** processos, Docker nem portas: isso é §12. Avaliador: `git worktree add --detach ../catraca-eval-f04 <candidato>` (idem F05).

## 12. Configurações dos ambientes

O harness já isola por worktree ([ADR-012](../adrs/ADR-012-local-infrastructure.md), [local-environment](local-environment.md)): projeto Compose `catraca-<CATRACA_ENV>` (prefixa containers, rede, volume **e imagens** `catraca-<env>-api/-web`), sem `container_name`, rótulo `br.com.catraca.root` que impede um diretório de operar o ambiente de outro, única porta publicada `CATRACA_HTTP_PORT` em `127.0.0.1`. **Nenhuma mudança de harness é necessária**; a subida padrão (`./scripts/up.sh`, porta 8080) continua igual para o avaliador final.

| Recurso | Principal (`desafio-catraca`) | F04 | F05 |
|---|---|---|---|
| Worktree | `D:/Projetos/Fullcycle/desafio-catraca` | `D:/Projetos/Fullcycle/catraca-f04` | `D:/Projetos/Fullcycle/catraca-f05` |
| `.env` local (não versionado) | — | `CATRACA_ENV=f04` · `CATRACA_HTTP_PORT=8084` | `CATRACA_ENV=f05` · `CATRACA_HTTP_PORT=8085` |
| Projeto Compose | `catraca-desafio-catraca` | `catraca-f04` | `catraca-f05` |
| URL (web + `/api` same-origin) | http://localhost:8080 | http://localhost:8084 | http://localhost:8085 |
| API / banco | sem porta no host | sem porta no host | sem porta no host |
| Volume | `catraca-desafio-catraca_db-data` | `catraca-f04_db-data` | `catraca-f05_db-data` |
| Redes | `catraca-desafio-catraca_{backend,frontend}` | `catraca-f04_{backend,frontend}` | `catraca-f05_{backend,frontend}` |
| Imagens da aplicação | `catraca-desafio-catraca-{api,web}` | `catraca-f04-{api,web}` | `catraca-f05-{api,web}` |
| Gates | projeto efêmero aleatório, sem porta, banco em `tmpfs` | idem | idem |
| Evidências | `artifacts/`, `reports/` da própria pasta | idem (pasta própria) | idem |

Portas 8080–8099 estavam livres no host em 2026-11-29. O `.env` contém só identificador e porta (nenhuma credencial); `.env` e `.env.*` estão no `.gitignore`. Imagens base (`postgres:17.12-alpine`, Maven/Node de build) e caches de build são compartilhados com segurança.

## 13. Comandos operacionais

Em cada worktree (Git Bash ou WSL 2):

| Operação | Comando |
|---|---|
| Criar o `.env` (F04) | `printf 'CATRACA_ENV=f04\nCATRACA_HTTP_PORT=8084\n' > .env` |
| Criar o `.env` (F05) | `printf 'CATRACA_ENV=f05\nCATRACA_HTTP_PORT=8085\n' > .env` |
| Subir / estado / logs | `./scripts/up.sh` · `./scripts/status.sh` · `./scripts/logs.sh -f api` |
| Derrubar só este ambiente (preserva dados) | `./scripts/down.sh` |
| Apagar só o volume deste ambiente | `./scripts/reset.sh --yes` (só com autorização) |
| SQL neste ambiente | `./scripts/db-sql.sh "<SQL>"` |
| Gates oficiais / rápidos | `./scripts/gates.sh` · `./scripts/gates.sh --profile fast` |
| Estado | `node scripts/governance/validate-state.mjs --summary` |
| Paralelismo antes do PR | `node scripts/governance/check-parallelism.mjs --range F04=wave-3-done..feature/F04-partner-api --range F05=wave-3-done..feature/F05-check-in` |
| Encerrar a wave | `./scripts/down.sh` em cada worktree; após o merge, `git worktree remove ../catraca-f0X` e `git worktree prune` |

Proibido: `docker system prune`, `docker volume prune`, `docker compose down -v` manual ou qualquer comando que atue fora do próprio projeto Compose.

## 14. Sessões dos agentes

Ferramenta usada no projeto: Claude Code (app desktop / CLI) em Windows. `tmux` **não** está disponível no host (sem distro WSL de uso geral; só `docker-desktop`), e é opcional. Estratégia:

| Sessão | Papel | Diretório | Contexto inicial |
|---|---|---|---|
| A | Implementador F04 | `D:/Projetos/Fullcycle/catraca-f04` | [handoff F04](../handoffs/HO-20261129-wave-kickoff-F04.md) |
| B | Implementador F05 | `D:/Projetos/Fullcycle/catraca-f05` | [handoff F05](../handoffs/HO-20261129-wave-kickoff-F05.md) |
| C / D | Avaliadores | `../catraca-eval-f04` / `../catraca-eval-f05` (detached no candidato) | só o pacote de avaliação |

Cada sessão é uma **conversa nova** aberta na pasta da worktree (no app desktop: nova sessão com a pasta da worktree; no terminal: `cd ../catraca-f0X && claude`). Duas abas da mesma conversa, ou subagentes de uma sessão que conhece a outra feature, **não** contam como isolamento. Codex, Gemini CLI ou Cursor podem substituir qualquer sessão se abertos na worktree correspondente com o mesmo handoff. Com `tmux` (opcional, em WSL/Linux): `tmux new-session -d -s catraca-wave-4 -c <f04>` e `tmux split-window -h -t catraca-wave-4 -c <f05>`.

## 15. Checkpoints

Os checkpoints são os dos planos; não há sincronização entre as features.

| Ordem | F04 ([plano §12](../features/F04-partner-api/plan.md#12-checkpoints)) | F05 ([plano §12](../features/F05-check-in/plan.md#12-checkpoints)) |
|---|---|---|
| CP-01 | Partida registrada (TASK-F04-001, `git log -1` = B) | Partida registrada (TASK-F05-001) |
| CP-02 | CP-F04-01 testes de contrato escritos | CP-F05-01 precedência (UT de tabela) |
| CP-03 | CP-F04-02 três rotas verdes | CP-F05-02 registro atômico (IT) |
| CP-04 | CP-F04-03 fronteira (ArchUnit) | CP-F05-03 concorrência (CONC-05) |
| CP-05 | CP-F04-04 concorrência oficial 5/25 × 2 | CP-F05-04 HTTP e página |
| CP-06 | CP-F04-05 candidato com gates verdes | CP-F05-05 candidato com gates verdes |
| CP-07 | Avaliação individual (CT-F04-021 BLOCKED) | Avaliação individual (CT-F05-012 BLOCKED) |
| CP-08 | PR | PR |
| CP-09 | CP-F04-06 IC-W4 | CP-F05-06 IC-W4 |

## 16. Comunicação

Só mecanismos versionados ou humanos: handoffs (`docs/features/<F>/handoffs/`), PRs, impedimentos no estado (`state.mjs block`) e o coordenador humano (Igor), que repassa à outra sessão. Comunicar **antes** de agir: mudança em contrato compartilhado, arquivo compartilhado fora do previsto em §8, migration, dependência nova, problema arquitetural. Comunicar **depois**: checkpoints, gates vermelhos fora do próprio escopo, mudança de escopo. Nenhum agente abre, edita ou executa comandos na worktree do outro.

## 17. Estado do projeto

| Nível | Onde | Quem escreve |
|---|---|---|
| Estado local da branch | `project-state.json` da branch | O implementador, só a própria entrada, via `state.mjs` |
| Estado consolidado | `project-state.json` da `main` | Integrador (checkpoints, `parallelWave`, `currentPhase`, impedimentos do projeto) |
| Estado operacional da wave | este documento + [evidence](parallel-wave-04-evidence.md) | Coordenador/integrador |

F04 e F05 continuam `PLANNED` até existir `EVAL-F03` aprovado e o integrador fechar a F03 (o validador exige dependências integradas); `READY` só quando a DoR (§23) estiver satisfeita; `IN_PROGRESS` só quando a sessão de implementação começar de fato.

## 18. Estratégia de avaliação

| | F04 | F05 |
|---|---|---|
| Quem | Sessão nova (C), contexto vazio, ≠ A | Sessão nova (D), contexto vazio, ≠ B |
| Entrada | Pacote ([template](../templates/evaluation-request-template.md)): branch, candidato, contrato 0.2.0 | idem |
| Onde | Worktree detached no candidato, `CATRACA_ENV=eval-f04`, porta própria | `CATRACA_ENV=eval-f05`, porta própria |
| Itens | CT-F04-001..020 (inclui CT-F04-019: 2 rodadas × 30 compras, 5 × 202 + 25 × 409 `sold_out`, eventos novos de lotação 5; CT-F04-020 vitrine × API) | CT-F05-001..011 (precedência, isolamento, concorrência, UI; evento cancelado por fixture) |
| Pendente por dependência | CT-F04-021 → BLOCKED "aguarda F05 integrada" | CT-F05-012 → BLOCKED "aguarda F04 integrada" |
| Resultado máximo individual | APROVADA PARCIALMENTE (só por CT-F04-021) | APROVADA PARCIALMENTE (só por CT-F05-012) |
| IC-W4 | Novo relatório na `main` com as duas: contrato inteiro, inclusive CT-F04-021 | idem, inclusive CT-F05-012 |

Relatórios novos, imutáveis, com data, commit, ferramenta, modelo, veredito por item e evidências.

## 19. Critérios cross-feature

| Critério | Features | Contrato responsável | Pré-requisitos | Momento |
|---|---|---|---|---|
| XAC-F01-F04-001, XAC-M-001 | F01+F04 | F04 (CT-F04-006, 018) | F01 integrada | W4 individual |
| XAC-F02-F04-001 | F02+F04 | F04 (CT-F04-002) | F02 | W4 individual |
| XAC-F03-F04-001..005 | F03+F04 | F04 (CT-F04-014..017) | F03 aprovada | W4 individual |
| XAC-M-005 (concorrência oficial) | F03+F04 | F04 (CT-F04-019) | F03 | W4 e HML |
| XAC-M-006 (vitrine × API) | F03+F04 | F04 (CT-F04-020) | F03 | W4 |
| XAC-FND-F04-001 | FND+F04 | F04 (CT-F04-015) | — | W4 |
| XAC-F01-F05-001 | F01+F05 | F05 (CT-F05-009) | F01 | W4 individual |
| XAC-F02-F05-001 | F02+F05 | F05 (CT-F05-003) | F02 | W4 individual |
| XAC-F03-F05-001..005 | F03+F05 | F05 (CT-F05-001, 003, 005, 008) | F03 aprovada | W4 individual |
| XAC-FND-F05-001 | FND+F05 | F05 (CT-F05-008) | — | W4 |
| XAC-F04-F05-001 | F04+F05 | F05 (CT-F05-012) | as duas integradas | **IC-W4** |
| XAC-F04-F05-002 | F04+F05 | F04 (CT-F04-021) | as duas integradas | **IC-W4** |
| XAC-F04-F06-001, XAC-M-002 | F04+F06 | F06 | F06 | W5 |
| XAC-F05-F06-001..003, XAC-M-007 | F05+F06 | F06 | F06 | W5 |
| XAC-M-003, XAC-M-008, XAC-F03-F07-003 | F04+F07 | F07 | F07 | W6 |
| XAC-F05-F07-001, XAC-M-004 | F05+F07 | F07 | F07 | W6 |

Fonte: [contract-traceability.md](../product/contract-traceability.md), contratos F04 §15 e F05 §15. Nenhum XAC de integração aprovado com mock ou fixture.

## 20. Comprovação do paralelismo

Regra: `first(F04) < last(F05)` e `first(F05) < last(F04)`, pelas datas reais dos commits **listados nos PRs do GitHub**. Ferramenta: `scripts/governance/check-parallelism.mjs` (`--range` antes do PR; `--github igorblopes/desafio-catraca --pr F04=<n> --pr F05=<n>` depois). Como a integração é por merge commit, os commits individuais permanecem na `main` mesmo após apagar as branches. Registro: [parallel-wave-04-evidence.md](parallel-wave-04-evidence.md). Proibido: commits vazios, preparatórios artificiais, alteração de data, atraso proposital.

Commits: pequenos e reais, Conventional Commits em inglês com o ID (`feat(F04): …`, `test(F05): …`), push cedo e frequente, nada concentrado num único commit tardio.

## 21. Estratégia de integração (Passo 15)

1. Conferir relatórios (mais recente aprovado ou aprovado parcialmente só pelo item IC-W4), commit avaliado = candidato, gates.
2. Escolher a ordem pelo **risco e estado real** (não pela numeração): entra primeiro o PR aprovado com menor superfície em arquivos compartilhados.
3. Merge commit do primeiro → gates na `main`.
4. Segunda branch: `git merge main` (não rebase), resolver conflitos sem mudar contratos, gates; se o código mudou, reavaliação dos itens individuais em novo relatório.
5. Merge commit do segundo → gates na `main`.
6. IC-W4: avaliador independente na `main` → novos relatórios de F04 e F05 com CT-F04-021 e CT-F05-012.
7. Estado consolidado (`COMPLETED` ou `AWAITING_CROSS_FEATURE`), `checkpoints[IC-W4]`, `parallelWave.pullRequests`, evidência de paralelismo, links dos PRs no README.

## 22. Resolução de conflitos

| Tipo | Tratamento |
|---|---|
| Textual (README, estado) | No 2º PR: manter a versão da `main` para a outra feature e a da branch para a própria; `validate-state.mjs` |
| Migrations | Faixas distintas; colisão de versão ⇒ renomear a migration **ainda não integrada** |
| Segurança | Nenhuma feature edita `SecurityConfiguration`; se editada, revisão do integrador e teste de 401/403 nas três famílias de rotas |
| Interfaces públicas | Só aditivo (§7); incompatível ⇒ impedimento |
| Testes | Nenhum teste da outra feature é desabilitado ou alterado |
| Semântico | Rodar gates completos e os XAC do IC-W4 após o merge; ausência de conflito Git não prova integração |

Se a resolução mudar comportamento avaliado, nova avaliação; relatórios antigos permanecem.

## 23. Definition of Ready da wave

Dependências integradas e aprovadas (F01, F02, **F03**); baseline `wave-3-done` com gates verdes no SHA; contratos compartilhados estáveis; specs, planos e contratos disponíveis; fronteiras (§6); branches e worktrees criadas do mesmo SHA; ambientes isolados validados (subida simultânea e encerramento isolado); sessões planejadas (§14); XAC mapeados (§19); estratégias de avaliação, integração e paralelismo (§18, §20, §21). Situação item a item: [readiness](parallel-wave-04-readiness.md).

## 24. Definition of Done da wave

F04 e F05 implementadas; paralelismo comprovado pelos PRs; avaliações independentes com relatórios mais recentes satisfazendo os contratos (salvo itens formalmente atribuídos a W5/W6); PRs integrados por merge commit; gates verdes na `main` integrada; IC-W4 executado; conflitos resolvidos; estado consolidado; links dos PRs no README; evidências preservadas. Não equivale a homologação do produto.

## 25. Riscos

| Risco | Impacto | Prob. | Mitigação | Responsável |
|---|---|---|---|---|
| F03 reprovada após já estar na `main` | Alto: baseline muda, W4 atrasa | Média | Não criar branches antes de EVAL-F03 aprovar; correção por `fix/F03-…` | Integrador |
| Ausência de commits sobrepostos | Alto: critério do desafio | Média | Sessões iniciadas juntas, commits pequenos, push cedo, `check-parallelism --range` no meio da wave | Coordenador |
| Avaliação feita pelo implementador | Alto | Baixa | Sessões C/D novas; relatório registra sessão e modelo | Coordenador |
| Contrato compartilhado alterado por um lado | Alto | Baixa | §7; ArchUnit; revisão do integrador | Implementadores |
| Regressão de F03 (compra, concorrência) | Alto | Baixa | F04 só adapta; gates G4 (CONC/ASYNC) no 2º merge | Integrador |
| Advice global de erro de um lado quebrando o outro | Médio (semântico) | Média | Advices com `assignableTypes`; testes de contrato literal | Implementadores |
| Colisão de migration | Médio | Baixa | Nenhuma prevista; faixas `V4_*`/`V5_*` | Implementadores |
| Segurança web desligada pela API de parceiros | Alto | Baixa | Cadeias separadas já existem; `SecurityConfiguration` fechada | Integrador |
| Banco, porta ou imagem compartilhados | Médio | Baixa | `.env` por worktree; rótulo de dono; gates efêmeros | Implementadores |
| Relatórios de teste sobrescritos | Baixo | Baixa | `artifacts/`/`reports/` por pasta; IDs de execução únicos | — |
| Sobrescrita do estado | Médio | Baixa | `state.mjs` só a própria entrada; validador | Implementadores |
| Recursos locais (16 CPUs, ~15 GB RAM no Docker) | Médio: flakiness em ASYNC/timing (GATE-17) | Média | Não rodar os dois gates completos ao mesmo tempo que uma avaliação com medição de tempo; `--profile fast` durante o trabalho | Coordenador |
| Proteção da `main` ausente (BLK-003) | Médio | — | Merge só pelo integrador, por PR | Mantenedor |

## 26. Limitações

- Worktrees isolam arquivos, não processos: o isolamento operacional vem do Compose.
- A comprovação de paralelismo depende de datas de commit reais; nada aqui a garante, só a torna verificável.
- `tmux` indisponível no host; sessões em janelas/conversas separadas.
- `gh` não instalado: PRs e números são registrados manualmente pelo mantenedor.

## 27. Handoffs

- Implementador F04 (Passo 13): [HO-20261129-wave-kickoff-F04](../handoffs/HO-20261129-wave-kickoff-F04.md)
- Implementador F05 (Passo 14): [HO-20261129-wave-kickoff-F05](../handoffs/HO-20261129-wave-kickoff-F05.md)

Os Passos 13 e 14 rodam **ao mesmo tempo**; a numeração não impõe ordem.
