# HO-F01-001 — Handoff de implementação da F01

> Implementador → avaliador. Resultados aqui são **validações do implementador**, não avaliação independente. O avaliador executa o [contrato](../contract.md) no commit candidato.

## Identification

| Campo | Valor |
|---|---|
| Tipo | `implementation` (implementador → avaliador) |
| Atividade | Implementação da F01 (Passo 09), atribuída pelo mantenedor em 2026-11-29 |
| Papel do agente | implementador |
| Feature / Wave | F01 / W1 |
| Branch | `feature/F01-identity`, criada de `origin/docs/fnd-eval-001` @ `fbb5d75` (= `main` @ `6293b35`, com a FND integrada pelo PR #6, + o relatório EVAL-FND-001) |
| Commit candidato (hash completo) | `1863881162fdc7f2b452713439a06c98efb5e1b0` |
| Data (UTC) | 2026-11-29 |
| Ferramenta e modelo da sessão | Claude Code (desktop, Remote Control) |

## Objective

Entregar CAP-F01-001..005 com AC-F01-001..009, AC-ENG-005 (dados) e AC-ENG-006, pelo [plano](../plan.md), para avaliação independente pelo contrato 0.2.0.

## Completed work

| Tarefa | Entrega | Commit |
|---|---|---|
| TASK-F01-001 | Partida conferida: FND integrada na `main` (PR #6, merge `6293b35`); relatório EVAL-FND-001 APROVADA (14/14) na branch `docs/fnd-eval-001`; interfaces `identity.api` presentes. Ver [Dependencies](#dependencies) | — |
| TASK-F01-002 | `identity.domain` (`EmailAddress`, `Registration`, `RoleCodes`, `UserAccount`, `PartnerKeyHash`); `identity.persistence` (`JdbcUserAccounts`, `JdbcPartnerCredentials`); `PasswordEncoder` = `DelegatingPasswordEncoder` (BCrypt custo 10); `AccountUserDetailsService` substitui `NoUsersYetConfiguration` | `2780a0b` |
| TASK-F01-003 | `POST /api/auth/register`: validação, papel fixo `participant`, campos extras ignorados, 409 pelo `UNIQUE(email)` sem consulta prévia, sessão aberta | `b9cdafe` |
| TASK-F01-004 | `POST /api/auth/login` (sessão nova, ID trocado), `POST /api/auth/logout` (invalida no servidor, apaga cookie), `GET /api/auth/me`; `SessionCurrentActor` substitui `DenyAllCurrentActor` | `b9cdafe` |
| TASK-F01-005 | Matriz de papéis com sessões reais (`RoleMatrixIT`); `authz.denied` por evento do Spring Security, sem editar `SecurityConfiguration` | `b9cdafe` |
| TASK-F01-006 | `HashedPartnerAuthenticator` (SHA-256, `active`) substitui `DenyAllPartnerAuthenticator`; o filtro da FND já devolve `{"error":"unauthorized"}` | `b9cdafe` |
| TASK-F01-007 | `IdentitySeedContributor`: Organizador A, Organizador B, Participante, "Parceiro Demo" (ativo), `INSERT … ON CONFLICT DO NOTHING`; variáveis `CATRACA_SEED_PASSWORD` e `CATRACA_SEED_PARTNER_KEY` no Compose, `application.yml` e `.env.example`; README | `b225f82`, `1863881` |
| TASK-F01-008 | `frontend/src/features/auth`: `/login`, `/register`, cabeçalho com identidade e "Sair", `AuthProvider` (estado vindo de `GET /api/auth/me`), redirecionamento ao login em 401 e "Acesso negado"; E2E das 5 jornadas | `55587f1` |
| TASK-F01-009 (parte do implementador) | Gates completos no candidato, este handoff e o pedido de avaliação. Avaliação, PR, merge e gates na `main` ficam para os outros papéis | — |

Checkpoints: CP-F01-01..05 validados pelos testes abaixo; CP-F01-06 pela execução dos gates no candidato.

## Relevant artifacts

- Spec 0.2.0, plano 0.1.0, contrato 0.2.0: `docs/features/F01-identity/{spec,plan,contract}.md` (não alterados).
- Backend: `backend/src/main/java/br/com/catraca/identity/{domain,persistence,application,web,seed}/`; removidos `DenyAllCurrentActor`, `DenyAllPartnerAuthenticator`, `NoUsersYetConfiguration` (provisórios previstos para a F01 no AGENTS.md §11.2).
- Testes backend: `identity/{AuthFlowIT, RoleMatrixIT, PartnerKeyIT, CredentialStorageIT}`, `identity/seed/IdentitySeedIT`, `identity/domain/IdentityDomainTest`, `identity/application/SessionCurrentActorTest`, `support/integration/BrowserSession` (cliente HTTP com cookies e CSRF, reutilizável por F02/F03).
- Frontend: `frontend/src/features/auth/*`, `App.tsx`, uma linha em `shared/routing/featureRoutes.ts`; aditivos em `shared/api/httpClient.ts` (`onUnauthorized`) e `shared/routing/RequireRole.tsx` (guarda o endereço pedido).
- E2E: `tests/e2e/specs/f01-identity.spec.ts`.
- Infra: `docker-compose.yml`, `.env.example`, `application.yml` (variáveis da seed); `scripts/gates.sh` (`stack_env` zera `CATRACA_SEED_*`; GATE-14 procura a senha e a chave da seed nos logs dos serviços); `scripts/seed.sh` (só comentário).
- Migrations: **nenhuma** (spec §18: `users` e `partner_credentials` vêm do `V1_001` da FND).

## Delivered capabilities

| Provide | Interface | Entrada → saída | Erros | Consumidores | Testes / itens |
|---|---|---|---|---|---|
| CAP-F01-001 Identidade | `identity.api.CurrentActor` — `current(): Optional<Actor>`, `require(Role): Actor` | sessão → `Actor{id, role}` | sem sessão → `AuthenticationException` (401); outro papel → `AccessDeniedException` (403) | F02, F03, F05, F06, F07 | `SessionCurrentActorTest`, `AuthFlowIT.actorComesFromSession` · CT-F01-009 |
| CAP-F01-002 Perfil | Regras por prefixo da `SecurityConfiguration` (FND) com `ROLE_ORGANIZER`/`ROLE_PARTICIPANT` gravados na sessão pelo login | rota + sessão → 401 / 403 / segue | 401 `unauthorized`, 403 `forbidden` | F02, F03, F05, F06, F07 | `RoleMatrixIT`, `SecurityPrefixIT` · CT-F01-006 |
| CAP-F01-003 Parceiro | `identity.api.PartnerAuthenticator.authenticate(rawKey): Optional<Partner>` + `PartnerKeyFilter` (FND) | `X-Api-Key` → `Partner{id}` no contexto | ausente, inválida, inativa → 401 `{"error":"unauthorized"}` | F04 | `PartnerKeyIT` · CT-F01-007 |
| CAP-F01-004 Cadastro e sessão | `POST /api/auth/register`, `/login`, `/logout`, `GET /api/auth/me` | JSON → `{id,name,email,role}` | 422 `invalid_request`, 409 `email_taken`, 401 `invalid_credentials` | F03 (participante), SPA | `AuthFlowIT`, `auth.test.tsx`, E2E · CT-F01-001..005 |
| CAP-F01-005 Seed | `SeedContributor` `identity` (ordem 100) | `CATRACA_SEED_*` → 3 linhas em `users`, 1 em `partner_credentials` | falha explícita se senha < 8 ou chave < 16 caracteres | F02–F07 (testes), avaliador | `IdentitySeedIT`, `SeedCommandIT`, GATE-11 · CT-F01-010, CT-F01-011 |

**Como consumir (F02 em diante):** injete `CurrentActor`; use `require(Role.ORGANIZER).id()` como dono e filtre por ele no `WHERE` (ex.: `organizer_id = :actorId`, 404 para alheio). Nunca leia id de ator do corpo, da query ou de cabeçalho. Nos ITs, `BrowserSession` faz login real (`login(email, senha)`) com cookie e CSRF.

## Dependencies

| Dependência | Situação observada |
|---|---|
| FND (CAP-FND-001, CAP-FND-006) | Código integrado na `main` (PR #6, merge `6293b35`). Relatório EVAL-FND-001 (APROVADA, 14/14, commit avaliado `2dd9630`) só na branch `docs/fnd-eval-001`, ainda não na `main`. Estado na `main`: FND `AWAITING_EVALUATION`; nesta branch (herdado de `docs/fnd-eval-001`): `AWAITING_INTEGRATION`. **O fechamento da FND (`COMPLETED` com PR e merge) é passo do integrador e não foi feito**; por isso o estado da F01 não pôde ir a `IN_PROGRESS`/`AWAITING_EVALUATION` (ver [Blockers](#blockers)) |

## Commands executed and results

| Comando | Resultado | Código |
|---|---|---|
| `./scripts/gates.sh` no candidato, árvore limpa | GATE-01..15 PASS, `Resultado: PASS`, árvore limpa (execução `20261129t144645z-308777`): 69 unitários, 25 ArchUnit (10 ignorados por módulos planejados, como na FND), 93 de integração, 17 de frontend, smoke 19/19, seed 2× sem linhas novas, 8 E2E (3 da fundação + 5 da F01); G4 `PLANNED` | 0 |
| `CATRACA_ENV=f01check CATRACA_HTTP_PORT=8191`: `reset.sh --yes` → `up.sh` → `status.sh` | READY; 1 migration; seed `status=OK contributors=1` | 0 |
| Contas após a 1ª subida (`db-sql.sh`) | 3 usuários (2 `organizer`, 1 `participant`), hash `{bcrypt}$2a$10$`; "Parceiro Demo" ativo, `key_hash` com 64 caracteres | 0 |
| Login das 3 contas (curl com cookie e CSRF) | 200 com o papel certo; sessão ausente → nova; `me` devolve o mesmo id | — |
| Logout do participante; `me`; `me` com o cookie antigo | 204; 401; 401 | — |
| `X-Api-Key` da seed / sem chave em `/api/partner/events` | 404 (passa do filtro; rotas só na F04) / 401 `{"error":"unauthorized"}` | — |
| Cadastro de participante extra; `seed.sh` 2×; `down.sh`; `up.sh` | contagens 4/2/1 em todas as leituras; mesmos ids das 3 contas; participante extra preservado; logins de novo 200 | 0 |
| `logs.sh api` procurando a senha e a chave da seed | 0 ocorrências | — |

## Evidence references

- Gates no candidato: `artifacts/quality-gates/20261129t144645z-308777/summary.json` (local, fora do Git).
- Ciclo do ambiente: `artifacts/f01-cycle/01-up.txt`, `02-cycle.txt` (local, fora do Git).
- Os avaliadores devem gerar as próprias evidências.

## Rastreabilidade (implementador)

| Regra | Requisito | Critério | Item do contrato | Testes automatizados | Resultado (implementador) |
|---|---|---|---|---|---|
| R13 | RF-001 | AC-F01-001 | CT-F01-001 | `AuthFlowIT.registerOpensSessionAndAllowsLogin`, `auth.test.tsx [TS-F01-001]`, E2E `[E2E-F01-01]` | verde |
| R13 | RF-001 | AC-F01-002 | CT-F01-002 | `AuthFlowIT.loginRotatesSession`, E2E `[E2E-F01-02]`, `IdentitySeedIT` | verde |
| R13 | RF-001 | AC-F01-003 | CT-F01-003 | `AuthFlowIT.invalidCredentials`, E2E `[E2E-F01-03]` | verde |
| R13 | RF-001 | AC-F01-004 | CT-F01-004 | `AuthFlowIT.logoutInvalidatesSession`, E2E `[E2E-F01-05]` | verde |
| R13 | RF-001 | AC-F01-005 | CT-F01-005 | `AuthFlowIT.registerIgnoresRoleAndIdFromBody`, `noOrganizerRegistrationRoute`, `auth.test.tsx [CT-F01-005]` | verde |
| R13 | RF-001 (sustenta RNF-001/RNF-002, aplicados por F02/F03) | AC-F01-006, XAC-FND-F01-001 | CT-F01-006 | `RoleMatrixIT`, `SecurityPrefixIT`, E2E `[E2E-F01-04]` | verde |
| R13 | RF-002, RNF-003 | AC-F01-007 | CT-F01-007 | `PartnerKeyIT` | verde |
| — | security.md §3 (senhas e chave) | AC-F01-008 | CT-F01-008 | `CredentialStorageIT`, `AuthFlowIT.responsesNeverExposeSecrets`, GATE-14 | verde |
| R13 | RF-001 | AC-F01-009 | CT-F01-009 | `AuthFlowIT.actorComesFromSession`, `SessionCurrentActorTest` | verde |
| — | [P01] 6.6 (seed) | AC-ENG-006 | CT-F01-010 | `IdentitySeedIT`, README "Credenciais" | verde |
| — | RE-011 | AC-ENG-005 | CT-F01-011 | `IdentitySeedIT`, `SeedCommandIT`, GATE-11 (seed 2×) | verde |

**Cross-feature (não são deste contrato, ficam com as consumidoras):** XAC-F01-F02-001..003 (isolamento de eventos, F02), XAC-F01-F03-001/002 (ingressos do participante, F03), XAC-F01-F04-001 e XAC-M-001 (F04), XAC-F01-F05-001, XAC-F01-F06-001, XAC-F01-F07-001. **R13 não está integralmente validada:** a F01 entrega papel por rota e ator da sessão; o isolamento entre organizadores só é comprovável quando existirem eventos (F02).

## Decisions

| Decisão | Motivo |
|---|---|
| Login e logout em controlador (`AuthController`), não com `formLogin`/`logout` do Spring | `SecurityConfiguration` é fechada na FND (logout desligado na cadeia); spec §28 proíbe editá-la. A verificação de senha usa o `DaoAuthenticationProvider` oficial |
| Fixação de sessão: a sessão anterior é invalidada e uma nova é criada no login e no cadastro | Spec B-F01-02 (ID trocado) e security.md §3 |
| Na sessão fica só `SessionPrincipal{id, role}` (o "username" do Spring é o UUID) | Nem e-mail nem hash na sessão; `CurrentActor` lê só daí |
| Cadastro já autentica (201 + sessão) | Spec B-F01-01 e security.md §3 ("já autentica") |
| Senha: 8 a 72 bytes; nome 1–100; e-mail normalizado em minúsculas e sem espaços nas pontas | Spec §14; 72 bytes é o limite do BCrypt (bytes a mais seriam ignorados em silêncio) |
| Corpo ilegível no cadastro/login → 422 `invalid_request` (login sem campos → 401) | Formato de erro interno da spec §20 |
| `authz.denied` registrado por um bean `AuthorizationEventPublisher` + listener | Spec §23/§24, sem editar a `SecurityConfiguration` |
| Credenciais da seed: `catraca-local-123` e `catraca-local-partner-key-2026` como padrões (Compose, `application.yml`, `.env.example`) | Brief exige subir sem `.env`; e-mails propostos em shared-test-procedures §1 |
| Divergência em conta da seed existente (papel, senha ou chave diferentes): não corrige, só `WARN catraca.seed contributor=identity divergence=…` | Regra do `SeedContributor` (não sobrescrever); para aplicar valores novos: `reset.sh --yes` |
| Áreas privadas mínimas `/me/*` e `/organizer/*` no frontend (só título e "nenhuma funcionalidade") | CT-F01-004 pede página privada (`/me/tickets`); rotas específicas de F02/F03 têm precedência |
| `scripts/gates.sh`: `stack_env` zera `CATRACA_SEED_*`; GATE-14 também procura a senha e a chave da seed nos logs dos serviços | O `.env` local não muda o que os gates validam; TS-F01-007 (G7). Só aditivo |
| Testes da FND ajustados onde a F01 criou controlador: `SecurityPrefixIT` (`GET /api/auth/login` agora 405; POST com CSRF válido agora 422, não 404) e `SeedCommandIT` (agora `status=OK` com a contribuição `identity`) | A intenção de cada caso foi mantida; nenhum teste foi desabilitado |

## Known limitations

- `GET /api/auth/me` sem sessão responde 401 com `"error":"unauthorized"` (corpo do ponto de entrada da `SecurityConfiguration` da FND), e não `unauthenticated` como na tabela da spec §20; o contrato (CT-F01-003/004) só exige 401. O `unauthenticated` aparece só quando a sessão aponta para conta inexistente. Divergência registrada, não resolvida em silêncio: mudar exigiria editar a configuração fechada da FND.
- O token CSRF não é trocado no login (o cookie `XSRF-TOKEN` não depende da sessão). Risco baixo; o `SameSite=Lax` e o token continuam valendo.
- Sessões ficam em memória do backend: reiniciar o `api` (ex.: `down`/`up`) encerra todas as sessões; as contas continuam.
- Cookie `Secure` não é definido: o ambiente local é HTTP. Num ambiente HTTPS seria preciso `server.servlet.session.cookie.secure=true`.
- O estado da F01 está `BLOCKED` (BLK-005) no `project-state.json`, e não `AWAITING_EVALUATION` (ver Blockers).

## Blockers

Sem impedimento de código. **BLK-005** (`DEPENDENCY_UNAVAILABLE`, responsável: integrador) registrado na F01 (`PLANNED → BLOCKED`) com esta pendência: o `validate-state.mjs` recusa F01 em `READY`/`IN_PROGRESS` enquanto a FND não estiver `COMPLETED` (ou `AWAITING_CROSS_FEATURE`). Falta o passo do integrador da FND: integrar `docs/fnd-eval-001` na `main` e `state.mjs transition FND COMPLETED --pr https://github.com/igorblopes/desafio-catraca/pull/6 --integrated 6293b35a7af697ecf62af32fc5403d6d07c53f0d`. Depois disso, `state.mjs unblock F01 --id BLK-005`, trazer a `main` para esta branch e registrar `F01 READY → IN_PROGRESS → AWAITING_EVALUATION --candidate 1863881162fdc7f2b452713439a06c98efb5e1b0 --gates-evidence …` (sem mudar o candidato). BLK-003 (proteção da `main`) segue aberto.

## Remaining work

Transições de estado da F01 (acima); avaliação independente CT-F01-001..011; PR; merge; gates na `main`; handoff de integração.

## Next action

1. Mantenedor/integrador: fechar a FND como descrito em Blockers.
2. Avaliador em **sessão nova**: avaliar a F01 no commit `1863881162fdc7f2b452713439a06c98efb5e1b0` pelo pedido em `../evaluations/requests/REQ-F01-20261129-1863881.md`.
