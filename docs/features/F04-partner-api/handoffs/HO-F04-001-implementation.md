# HO-F04-001 — Handoff de implementação de F04

> Passo 13 (W4, paralelo com a F05). Este handoff **não** é avaliação: tudo abaixo são validações do implementador. A avaliação independente executa o [contrato](../contract.md) 0.2.0 (CT-F04-001..020; CT-F04-021 fica BLOCKED até o IC-W4) em sessão nova, no commit candidato.

## Identification

| Campo | Valor |
|---|---|
| Tipo | `implementation` (implementador → avaliador) |
| Atividade | Implementação da F04 (Passo 13) |
| Papel do agente | implementador (sessão A da W4) |
| Feature / Wave | F04 — API de parceiros / W4, paralela com F05 |
| Branch | `feature/F04-partner-api` (publicada no primeiro commit real) |
| Worktree / ambiente | `D:/Projetos/Fullcycle/catraca-f04`, `CATRACA_ENV=f04`, porta 8084 |
| Baseline (`wave-3-done`) | `a55a47352e5203561e63b082a4fd3c132a591b6d` |
| Commit de partida da sessão | `b354484` (`main`, merge do PR #17: estado consolidado com F03 `COMPLETED` e F04/F05 `READY`), alcançado por **fast-forward** a partir de `a55a473`: a branch não tinha commits próprios, e entre os dois SHAs só há documentos e estado |
| Commit candidato (hash completo) | `33094de4e3e5c518936d951341c53df28df70aab` |
| Data (UTC) | 2026-11-29 |
| Ferramenta da sessão | Claude Code (app desktop, Windows, Git Bash) |

## Objective

Entregar CAP-F04-001: as três rotas fixas `/api/partner/*` (spec §20) como **adaptador** do núcleo de compra da F03, com chaves, tipos, status, códigos e precedência literais, prova HTTP de concorrência (forma oficial em duas rodadas e vitrine × API) e o comando `npm run eval:concurrency`. Fora do escopo (não implementado): regra própria de compra, vagas, lock, cartão ou filtro de eventos; autenticação (já da F01); gestão de parceiros; rate limiting; e-mail ao comprador; frontend; check-in (F05).

## Completed work

| Tarefa | Resultado | Evidência (validação do implementador) |
|---|---|---|
| TASK-F04-001 Partida | Estado da branch defasado (F03 `AWAITING_EVALUATION`, F04 `PLANNED`); como o PR #17 já estava na `main`, a branch avançou por fast-forward até `b354484` e só a entrada da F04 mudou: `READY → IN_PROGRESS` | `validate-state.mjs --summary` = 0 |
| TASK-F04-002 Testes de contrato | `PartnerApiContractIT` (18 testes no candidato, HTTP real, corpos comparados byte a byte), escritos antes das rotas (commit `7a2ff75`) | CP-F04-01 |
| TASK-F04-003 Listagem | `GET /api/partner/events` sobre `EventQueries.listPublished()`; DTO com exatamente `id, name, startsAt, priceCents, availableSeats` | `listingHasExactKeysAndTypes`, `listingMatchesStorefront` |
| TASK-F04-004 Compra | `POST /api/partner/events/{eventId}/purchases` → `PurchaseService.purchase(PurchaseCommand.partner(...))`; `PartnerErrorMapper` traduz `PurchaseResult` | `purchaseAccepted`, `invalidBodies`, `eventNotAvailable`, `soldOut`, `precedence` |
| TASK-F04-005 Consulta | `GET /api/partner/tickets/{ticketId}` sobre `TicketQueries.findById`, sem filtro de canal nem de parceiro | `ticketLookup`, `unknownTicket`, `literalStatuses`, `storefrontTicketVisibleToPartner` |
| TASK-F04-006 Fronteira | Nenhum SQL, transação nem `payments` em `partnerapi`; regras ARCH-02/05 da FND passam a valer sobre classes reais do módulo | GATE-05 (CP-F04-03) |
| TASK-F04-007 Concorrência oficial | `scripts/eval/official-concurrency.sh` (`npm run eval:concurrency`): 2 rodadas, eventos novos de lotação 5, comando oficial na forma 3b | execução no ambiente `f04` (Commands), CP-F04-04 |
| TASK-F04-008 Cross-feature | dois canais, vitrine × API, cartão igual, máquina de estados, compra de parceiro fora de "Meus ingressos" | `PartnerApiContractIT`, `PartnerApiConcurrencyIT` |
| TASK-F04-009 (parte do implementador) | gates completos no candidato; handoff; pedido de avaliação | ver Commands |

Não feitas aqui (outros papéis): avaliação, PR, merge, gates na `main`, IC-W4 (CT-F04-021), `COMPLETED`.

## Relevant artifacts

| Caminho | Conteúdo |
|---|---|
| `backend/src/main/java/br/com/catraca/partnerapi/web/PartnerApiController.java` | as três rotas; parceiro via `@AuthenticationPrincipal Partner` (posto no contexto pelo `PartnerKeyFilter` da F01); log `partner.purchase partnerId=… eventId=… result=…` (nunca chave, cartão ou e-mail) |
| `…/partnerapi/web/PartnerDtos.java` | `PartnerEvent`, `PartnerPurchase`, `PartnerTicket`, `PartnerError` (campos literais) |
| `…/partnerapi/web/PartnerErrorMapper.java` | único mapeamento de códigos; `@RestControllerAdvice(assignableTypes = PartnerApiController.class)`, `HIGHEST_PRECEDENCE`: corpo ilegível ou `Content-Type` não JSON → 422; `RuntimeException` → 500 `{"error":"internal_error"}` |
| `…/partnerapi/web/PartnerIds.java`, `package-info.java` | parse canônico de UUID (malformado = inexistente) |
| `backend/src/test/java/br/com/catraca/partnerapi/PartnerApiContractIT.java` | TS-F04-001, 002, 004 (CT-F04-001..018 na forma do implementador) |
| `…/partnerapi/PartnerApiConcurrencyIT.java` | TS-F04-005, 006 (`@Tag("concurrency")`, GATE-16) |
| `…/partnerapi/web/PartnerErrorMapperTest.java` | tabela de tradução e 500 técnico |
| `…/support/partner/PartnerClient.java`, `PartnerFixtures.java` | cliente HTTP cru (controle de chave, `Content-Type` e corpo) e parceiros com chave real |
| `scripts/eval/official-concurrency.sh`, `package.json` (`eval:concurrency`) | PROC-CONC-OFFICIAL |
| `README.md` | seção "API de parceiros (F04)" (rotas, erros, `curl`, concorrência); frase de "Credenciais" que dizia que as rotas ainda não existiam |

Migrations: **nenhuma**. Contratos compartilhados: **nenhuma alteração** (nem aditiva) em `identity.api`, `events.api`, `tickets.api`, `SecurityConfiguration`, `PartnerKeyFilter`, `DataErrorHandler`.

Testes existentes ajustados (intenção mantida; nenhum desabilitado):

| Teste | Antes | Agora | Motivo |
|---|---|---|---|
| `PartnerKeyIT` (F01, CT-F01-007) | chave válida em `GET /api/partner/events` = 404 (sem controlador) | = 200 | a rota passou a existir; as quatro asserções de 401 literal não mudaram |
| `CredentialStorageIT` (F01, CT-F01-008) | idem = 404 | = 200 | idem |

## Commits (desenvolvimento paralelo)

Todos com data real, publicados em `origin/feature/F04-partner-api` logo depois de criados (primeiro push junto do primeiro commit real). A sobreposição com a F05 só se comprova com os PRs (`check-parallelism.mjs`), não aqui.

| Commit | Data (2026-11-29, UTC−3) | Conteúdo |
|---|---|---|
| `7a2ff75` | 19:01 | testes de contrato e concorrência (vermelhos) + F04 `IN_PROGRESS` — **primeiro commit real** |
| `3cc14be` | 19:03 | controller, DTOs, `PartnerErrorMapper` |
| `131cc64` | 19:03 | ajuste de `PartnerKeyIT` e `CredentialStorageIT` (F01) |
| `582f9d5` | 19:06 | `official-concurrency.sh`, `eval:concurrency`, `PartnerErrorMapperTest` |
| `8af3f60` | 19:07 | README |
| `83b9ddf` | 19:13 | bit executável e ShellCheck do script (GATE-01/02) |
| `33094de` | 19:13 | testes extras de segurança e preço histórico — **candidato** |

## Delivered capabilities

| Provide | Interface | Contrato | Consumidores | Testes |
|---|---|---|---|---|
| CAP-F04-001 | `GET /api/partner/events`, `POST /api/partner/events/{eventId}/purchases`, `GET /api/partner/tickets/{ticketId}` | spec §20, literal; precedência 401 → 422 → 404 → 409 | parceiro externo; CT-F05-012 e CT-F04-021 (IC-W4), F06, F07 | `PartnerApiContractIT`, `PartnerApiConcurrencyIT`, `PartnerErrorMapperTest` |

## Dependencies

| Consome | De | Situação |
|---|---|---|
| `PartnerKeyFilter` + `PartnerAuthenticator` (401 `unauthorized` antes de tudo), principal `identity.api.Partner` | F01 | `COMPLETED`, sem alteração |
| `EventQueries.listPublished()` → `PublicEventView` | F02 | `COMPLETED`, sem alteração |
| `PurchaseService`, `PurchaseCommand.partner`, `PurchaseResult`, `TicketQueries.findById` | F03 | `COMPLETED` (EVAL-F03-001 APROVADA), sem alteração |
| F05 | — | nenhuma dependência de implementação; só CT-F04-021 no IC-W4 |

## Commands executed and results

| Comando | Resultado | Código |
|---|---|---|
| `docker compose -p catraca-gates-f04dev -f docker-compose.gates.yml run … failsafe:integration-test -Dit.test='PartnerApiConcurrencyIT,PartnerApiContractIT'` | 18/18 PASS; concorrência: `conc.partner` rodadas 1 e 2 = `{202=5, 409=25}`; `conc.mixed` rodadas 1–3 = `{202=5, 409=25}` | 0 |
| idem com `PartnerKeyIT, CredentialStorageIT, SecurityPrefixIT, RoleMatrixIT` (testes da F01 que tocam `/api/partner/**`) | PASS | 0 |
| `./scripts/up.sh` (worktree F04, modo padrão, tempos oficiais) | READY em `http://localhost:8084` | 0 |
| `docker compose … -Dit.test='PartnerApiContractIT'` depois dos testes extras (`33094de`) | 18/18 PASS | 0 |
| `npm run eval:concurrency` (3 execuções: `582f9d5` duas vezes e com o script final de `83b9ddf`) | as três: R1 e R2 com `5 202` / `25 409`, 25 corpos `{"error":"sold_out"}`, 25 `purchase.rejected reason=sold_out` no log, compra extra 409, banco = os 5 `ticketId`, 5 `confirmed` e `availableSeats=0` dentro de 10 s; `RESULTADO: PASS (2 rodadas)` | 0 |
| `curl` manual em 8084 | listagem com `startsAt` `…Z`; corpo sem `Content-Type` → 422; id `abc` com corpo válido → 404 `event_not_available`; ticket `abc` → 404 `ticket_not_found`; sem chave → 401 | — |
| `./scripts/gates.sh` (full) | ver "Gates do candidato" | 0 no candidato |
| `node scripts/governance/validate-state.mjs --summary` | consistente | 0 |

### Gates do candidato

| Execução | Commit | Resultado |
|---|---|---|
| `20261129t220728z-9180b6` | `8af3f60` (candidato anterior, nunca submetido) | 15/17: **GATE-01** (script sem bit executável no Git) e **GATE-02** (ShellCheck SC2319 no script) falharam; corrigidos em `83b9ddf`, sem alterar nenhum gate |
| `20261129t221345z-d78805` | **`33094de`** (candidato), árvore limpa | **17/17 PASS — `PASS — BASELINE ATUAL`**: 151 unitários; ArchUnit 35 (29 aprovados, 6 ignorados herdados da FND); **161 integração** (159 da base + os 2 testes novos do contrato); GATE-16 21/21 (inclui `PartnerApiConcurrencyIT`); 65 Vitest; 18 Playwright; GATE-14 sem achados em 19 logs; GATE-17 10/10 nos tempos oficiais |

Os ITs do GATE-06/16 rodam com o perfil `test` (atrasos reduzidos do gateway): não são evidência dos tempos oficiais. Os tempos oficiais estão no GATE-17 e na jornada mista abaixo (modo padrão).

### Jornada mista vitrine + API (Passo 13, etapa 7.32), modo padrão, ambiente `f04`

Script de apoio fora do repositório (curl + sessão com CSRF); evento E1 `18936429-d0b4-49e0-978b-31fe5cba3de2`, lotação 2, 10000 centavos. Horários UTC de 2026-11-29.

| Instante | Passo | Resultado |
|---|---|---|
| 22:09:34.0 | compra pela vitrine, final 0001 | 202; `confirmed` aplicado 4,39 s após a criação (job: atraso sorteado 3,99 s) |
| 22:09:38.8 | compra pela API, final 0004 | 202 `{"ticketId":…,"code":"S39FGQTP","status":"pending"}` |
| 22:09:38.9 | vagas | API `availableSeats=0`; vitrine `availableSeats=0` |
| 22:09:39.4 (t+0,9 s) | nova compra pela API | 409 `{"error":"sold_out"}` |
| 22:09:39.7 | nova compra pela vitrine | 409 `{"error":"sold_out","message":"Ingressos esgotados"}` |
| 22:10:15.1 | 0004 | `declined` aplicado 35,67 s após a criação (atraso 35,25 s, faixa lenta 30–40 s) |
| 22:10:24.1 (t+45 s) | 0004 e vagas | `declined`; `availableSeats=1` |
| 22:10:25.0 | compra pela API, final 0001 | 202 `pending`; `confirmed` aplicado 4,07 s após a criação; `availableSeats=0` |

Tempos "aplicado" vêm do banco (`payment_jobs.processed_at - tickets.created_at`); o polling do script, que dispara um processo por consulta no Windows, observou 4,8 s e 5,1 s, valores que incluem o atraso do próprio cliente. O rótulo "Ingressos esgotados" na tela não foi verificado por navegador aqui (só pela mensagem da rota da vitrine).

### Rastreabilidade (validações do implementador)

| Regra | Critério PRD | Item do contrato | Teste | Resultado do implementador |
|---|---|---|---|---|
| — | AC-F04-001, 014 | CT-F04-001, 011 | `listingHasExactKeysAndTypes` | PASS |
| R02, R07 | AC-F04-002, XAC-F02-F04-001 | CT-F04-002 | `listingMatchesStorefront` | PASS |
| R05, R13 | AC-F04-003 | CT-F04-003 | `purchaseAccepted` | PASS |
| R06 | AC-F04-004 | CT-F04-004 | `ticketLookup` | PASS |
| — | AC-F04-005 | CT-F04-005 | `unknownTicket` | PASS |
| — | AC-F04-006, 007, XAC-F01-F04-001 | CT-F04-006 | `authenticationOnAllRoutes`, `webSessionAndApiKeyDoNotSubstituteEachOther`, `PartnerKeyIT`, `RoleMatrixIT` | PASS |
| — | AC-F04-008 | CT-F04-007 | `invalidBodies` | PASS |
| R11 (parcial) | AC-F04-009 | CT-F04-008 | `eventNotAvailable` (cancelado por fixture) | PASS; prova real na F06 |
| R07 | AC-F04-010 | CT-F04-009 | `soldOut` | PASS |
| — | AC-F04-011..013 | CT-F04-010 | `precedence` | PASS |
| — | AC-F04-015 | CT-F04-012 | `literalStatuses` | PASS |
| INV-013 | AC-F04-016 | CT-F04-013 | GATE-05 + inspeção (nenhum SQL/`payments` em `partnerapi`) | PASS |
| R07 | XAC-F03-F04-001, 004 | CT-F04-014 | `sameAvailabilityAcrossChannels` | PASS (sem screenshot) |
| — | XAC-F03-F04-002, XAC-FND-F04-001 | CT-F04-015 | `storefrontTicketVisibleToPartner` | PASS |
| R08, R09 | XAC-F03-F04-003 | CT-F04-016 | `sameStateMachine` + jornada mista | PASS |
| R05 | XAC-F03-F04-005 | CT-F04-017 | `sameCardRule` | PASS |
| R13 | XAC-M-001 | CT-F04-018 | `partnerPurchaseIsNotLinkedToParticipant` | PASS |
| R07 | XAC-M-005 | CT-F04-019 | `officialShapeTwoRounds` + `npm run eval:concurrency` | PASS |
| R07 | XAC-M-006 | CT-F04-020 | `storefrontAndPartnerCompete` | PASS |
| INV-008 | (apoio a XAC-M-003, F07) | — | `historicalPriceAcrossChannels` | PASS |
| R10 | XAC-F04-F05-002 | CT-F04-021 | — | pendente (IC-W4) |
| R11, R12 | XAC-F04-F06-001, XAC-M-002, XAC-M-003, XAC-M-008 | contratos F06/F07 | — | futuros (W5/W6) |

## Evidence references

`artifacts/quality-gates/20261129t221345z-d78805/summary.txt` (fora do Git, nesta worktree; ver "Gates do candidato"); `artifacts/eval-concurrency/<execução>/` (fora do Git) com `summary.txt`, `conc-R1-codes.txt`, `conc-R2-codes.txt`, `R*/out-*.json`, `R*/sql-status.txt`, `R*/polling.txt`.

## Decisions

1. **OPEN-P-04 (`startsAt` e array na raiz)**: array na raiz; `startsAt` = `Instant.toString()` (ISO-8601 em UTC com `Z`, ex.: `2026-12-29T20:48:24.630Z`), escrito como texto no DTO para não depender da configuração do serializador. `Z` é deslocamento explícito (zero) e o instante é igual ao `starts_at` do banco; a vitrine usa o mesmo instante.
2. **OPEN-P-10 (`eventId` malformado)**: tratado como inexistente → 404 `event_not_available`, mas **depois** da validação do corpo (o `PurchaseService` recebe `eventId` nulo e valida e-mail e cartão antes do evento). `ticketId` malformado → 404 `ticket_not_found`.
3. **Validação do corpo**: o adaptador exige objeto JSON com `Content-Type` JSON; `buyerEmail` e `cardNumber` só valem como **string** (número, booleano ou nulo viram ausência). O formato do e-mail e a regra de 16 dígitos ficam no `PurchaseService` (uma única regra para os dois canais; nenhum regex duplicado aqui). Campos extras são ignorados.
4. **Erros técnicos**: 500 `{"error":"internal_error"}`, inclusive lock timeout (a vitrine responde 503; o contrato da F04 só prevê 500 genérico, spec §17). Nunca vira `sold_out`.
5. **Advice escopado**: `PartnerErrorMapper` com `assignableTypes` e precedência máxima, para não alterar o `DataErrorHandler` global nem os erros de outros módulos (risco semântico apontado na parallel-wave-04 §8).
6. **Cartão na evidência**: o script monta o cartão de teste do brief internamente e imprime o comando oficial com o cartão mascarado (`************0001`); nenhum arquivo de evidência contém o número completo (AGENTS §22, GATE-14). A forma executada é a 3b do PROC-CONC-OFFICIAL (só `-o out-{}.json` no lugar de `-o /dev/null`).
7. **Prazo de 10 s do pós-processamento** contado do fim do disparo, não do início do polling (as leituras de log e banco feitas antes consomem parte dele).

## Known limitations

- `scripts/gates.sh` ainda lista "API de parceiros: contrato HTTP das 3 rotas (F04)" e "Compras simultâneas pela API de parceiros CONC-01/02 e canais misturados (F04)" em `PLANNED` (texto informativo do resumo). O arquivo é da FND/Passo 07 (parallel-wave-04 §8) e não foi editado; o integrador ou o mantenedor pode atualizar a lista.
- `npm run eval:concurrency` lê banco e log pelo ambiente **desta pasta** (`db-sql.sh`, `logs.sh`); com `--base` para outro ambiente, essas duas verificações saem `NOT_RUN` e o resultado não é PASS.
- CT-F04-014(b) exige screenshot da vitrine ("Ingressos esgotados"); o implementador provou a mesma regra só por HTTP (409 `sold_out` na rota da vitrine).
- CT-F04-006 com chave inativa foi exercitado por fixture SQL (`partner_credentials.active = false`), como prevê o contrato.

## Blockers

Nenhum.

## Remaining work

| Item | Responsável | Quando |
|---|---|---|
| Avaliação independente CT-F04-001..020; CT-F04-021 BLOCKED "aguarda F05 integrada" | avaliador C (sessão nova, ≠ esta) | agora |
| PR da branch para a `main` (merge commit, sem squash), com o [template](../../../../.github/pull_request_template.md); `git merge main` antes se a F05 entrar primeiro. Não aberto nesta sessão: `gh` não está instalado no host, e a abertura fica com o mantenedor (https://github.com/igorblopes/desafio-catraca/compare/main...feature/F04-partner-api) | mantenedor / integrador | depois da avaliação |
| IC-W4: CT-F04-021 (XAC-F04-F05-002) na `main` com F04 e F05 | avaliador | depois das duas integrações |
| `parallelWave.pullRequests.F04`, `check-parallelism.mjs --github … --pr F04=<n>` | integrador | Passo 15 |

## Next action

Avaliar a F04 em **sessão nova** a partir do [pedido de avaliação](../evaluations/requests/REQ-F04-20261129-33094de.md), numa worktree detached no candidato `33094de` (`CATRACA_ENV=eval-f04`, porta própria), sem rodar ao mesmo tempo outra medição de tempo pesada.
