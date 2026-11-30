# Catraca — Guia operacional por feature

> Como usar e inspecionar cada funcionalidade do produto em execução (rotas internas, telas, erros, comandos de inspeção) e detalhes de configuração do ambiente local. Conteúdo **movido sem alteração de sentido** das seções por feature do README no Passo 19 (2026-11-30), para que o [README](../../README.md) fique focado no avaliador. Comandos de subida, credenciais, gateway e API de parceiros: [README](../../README.md). Arquitetura implementada: [as-built.md](../architecture/as-built.md). Operação detalhada do ambiente: [local-environment.md](../development/local-environment.md).

> [!NOTE]
> As rotas `/api/auth/*`, `/api/public/*`, `/api/me/*` e `/api/organizer/*` são **internas** (usadas pelo frontend); o contrato externo fixo é só o da API de parceiros. Exemplos assumem `CATRACA_HTTP_PORT=8080`.

## Identidade (F01)

| Operação | Interface | Rota (interna) | Autenticação |
|---|---|---|---|
| Cadastrar participante (nome, e-mail, senha ≥ 8) | `/register` | `POST /api/auth/register` → 201, já autenticado | visitante; CSRF |
| Entrar | `/login` | `POST /api/auth/login` → 200 `{id,name,email,role}` | visitante; CSRF |
| Sair | botão "Sair" no cabeçalho | `POST /api/auth/logout` → 204 | sessão; CSRF |
| Quem sou eu | cabeçalho | `GET /api/auth/me` → 200 ou 401 | sessão |

Não existe cadastro de organizador: os dois organizadores vêm da seed. A sessão é um cookie `JSESSIONID` `HttpOnly`, `SameSite=Lax`, trocado no login e invalidado no servidor no logout; os POST exigem o token do cookie `XSRF-TOKEN` no cabeçalho `X-XSRF-TOKEN` (o frontend faz isso sozinho). Papéis por prefixo: `/api/organizer/**` só organizador, `/api/me/**` só participante (401 sem sessão, 403 papel errado). Detalhes: [handoff da F01](../features/F01-identity/handoffs/HO-F01-001-implementation.md).

### Seed

**Como funciona a seed.** Senhas são gravadas só como hash BCrypt (`{bcrypt}$2a$10$…`) e a chave só como SHA-256. A seed é idempotente (`INSERT … ON CONFLICT DO NOTHING` pelo e-mail e pelo nome/hash do parceiro): reexecutar não duplica, não muda ids, não altera nem apaga nada, e contas criadas pelo uso ficam intactas. Se você mudar `CATRACA_SEED_PASSWORD` ou `CATRACA_SEED_PARTNER_KEY` depois da primeira subida, a linha existente **não** é corrigida: o log mostra `catraca.seed contributor=identity divergence=...` e os valores antigos continuam valendo; para aplicar os novos, `./scripts/reset.sh --yes` e `./scripts/up.sh` (apaga os dados locais).

```bash
./scripts/seed.sh                                   # reaplica a seed (idempotente)
./scripts/db-sql.sh "select name, email, role from users order by created_at"
./scripts/db-sql.sh "select name, active from partner_credentials"
```

**Identidade na interface e na API (F01).**

| Operação | Interface | Rota (interna) | Autenticação |
|---|---|---|---|
| Cadastrar participante (nome, e-mail, senha ≥ 8) | `/register` | `POST /api/auth/register` → 201, já autenticado | visitante; CSRF |
| Entrar | `/login` | `POST /api/auth/login` → 200 `{id,name,email,role}` | visitante; CSRF |
| Sair | botão "Sair" no cabeçalho | `POST /api/auth/logout` → 204 | sessão; CSRF |
| Quem sou eu | cabeçalho | `GET /api/auth/me` → 200 ou 401 | sessão |

Não existe cadastro de organizador: os dois organizadores vêm da seed. A sessão é um cookie `JSESSIONID` `HttpOnly`, `SameSite=Lax`, trocado no login e invalidado no servidor no logout; os POST exigem o token do cookie `XSRF-TOKEN` no cabeçalho `X-XSRF-TOKEN` (o frontend faz isso sozinho). Papéis por prefixo: `/api/organizer/**` só organizador, `/api/me/**` só participante (401 sem sessão, 403 papel errado). Detalhes para as próximas features: [handoff da F01](../features/F01-identity/handoffs/HO-F01-001-implementation.md).

## Eventos e vitrine (F02)

| Operação | Interface | Rota (interna) | Quem |
|---|---|---|---|
| Ver a vitrine (publicados, inclusive esgotados) | `/` | `GET /api/public/events` → `[{id,name,startsAt,venue,priceCents,availableSeats}]` | qualquer pessoa |
| Ver um evento publicado | `/events/<id>` | `GET /api/public/events/<id>` → 200 ou 404 | qualquer pessoa |
| Listar os próprios eventos | "Meus eventos" no cabeçalho → `/organizer/events` | `GET /api/organizer/events` | organizador |
| Criar evento (nasce **rascunho**) | `/organizer/events/new` | `POST /api/organizer/events` → 201 | organizador; CSRF |
| Gerenciar (dados, status, edição, publicação) | `/organizer/events/<id>` | `GET` / `PUT /api/organizer/events/<id>` | organizador dono; CSRF no PUT |
| Publicar | botão "Publicar evento" na página de gestão | `POST /api/organizer/events/<id>/publish` → 200 | organizador dono; CSRF |

Passo a passo: entre como `organizador.a@catraca.test`, clique em **Meus eventos → Criar evento**, preencha nome, data e hora de início (no futuro), local, lotação (inteiro ≥ 1) e preço em reais (ex.: `100,00`) e salve. O evento abre na página de gestão como **Rascunho** e não aparece na vitrine; clique em **Publicar evento** e ele passa a aparecer em `/`. A edição acontece na própria página de gestão (inclusive depois de publicado); preço novo vale só para compras futuras.

Corpo de criação e edição: `{"name","startsAt","venue","capacity","priceCents"}` (`startsAt` ISO-8601 com fuso, `priceCents` inteiro em centavos). Erros: 422 `invalid_request` com `fields`; 404 `not_found` para evento inexistente **ou de outro organizador**; 409 `event_cancelled`, `capacity_below_occupied` (lotação abaixo de pendentes + confirmados) e `invalid_transition` (publicar de novo). Contratos internos para as próximas features (`EventQueries`, `EventLocks`, registro de seções da página de gestão): [handoff da F02](../features/F02-events/handoffs/HO-F02-002-implementation.md).

```bash
./scripts/db-sql.sh "select name, status, capacity, price_cents, starts_at from events order by created_at"
```

## Compras e pagamentos (F03)

| Operação | Interface | Rota (interna) | Quem |
|---|---|---|---|
| Comprar **1** ingresso | formulário no detalhe do evento `/events/<id>` | `POST /api/me/events/<id>/purchases` com `{"cardNumber":"<16 dígitos>"}` → 202 `{ticketId, code, status:"pending", eventId, priceCents}` | participante; CSRF |
| Ver os próprios ingressos | "Meus ingressos" no cabeçalho → `/me/tickets` | `GET /api/me/tickets` e `GET /api/me/tickets/<id>` | participante (só os próprios) |

Passo a passo: entre como `participante@catraca.test`, abra um evento publicado na vitrine, digite um cartão de teste e clique em **Comprar 1 ingresso**. A resposta é imediata: o ingresso nasce **Pendente** e **já ocupa a vaga**. O pagamento é processado em segundo plano; abra **Meus ingressos** (ou recarregue a página) para ver o status mudar. Não há atualização em tempo real.

| Cartão de teste (16 dígitos) | Resultado | Tempo (padrão oficial) |
|---|---|---|
| final `0001` (ex.: `4000000000000001`) | aprovado → **Confirmado** | 2–4 s (aparece em até 5 s) |
| final `0002` | recusado → **Recusado**; a vaga volta | 2–4 s |
| final `0003` | aprovado lento → **Confirmado** | 30–40 s |
| final `0004` | recusado lento → **Recusado**; a vaga volta | 30–40 s |
| qualquer outro final com 16 dígitos | recusado → **Recusado** | 2–4 s |
| fora de 16 dígitos numéricos | 422 `invalid_request`, nenhum ingresso criado | — |

Rótulos na interface: Pendente, Confirmado, Recusado, Cancelado, Estornado (a API devolve `pending`, `confirmed`, `declined`, `cancelled`, `refunded`). Erros da compra: 404 `event_not_available` (rascunho, cancelado ou inexistente), 409 `sold_out` com a mensagem **"Ingressos esgotados"**, 422 `invalid_request` (cartão), 401 sem sessão, 403 para organizador. O preço pago fica gravado no ingresso: alterar o preço do evento só vale para compras futuras. Só os 4 últimos dígitos do cartão são guardados; o número completo nunca é gravado nem logado.

```bash
./scripts/db-sql.sh "select t.code, t.status, t.price_cents, j.card_last4, j.state, j.result_note from tickets t join payment_jobs j on j.ticket_id = t.id order by t.created_at desc limit 10"
```

### Por que o lock impede o overselling

Toda compra (vitrine hoje, API de parceiros na F04: o mesmo `PurchaseService`) roda **uma** transação curta em `READ COMMITTED`:

1. `SELECT … FROM events WHERE id = ? FOR UPDATE` (via `EventLocks`) trava a **linha do evento**. Compras concorrentes do mesmo evento esperam nesse ponto, uma de cada vez; eventos diferentes não se bloqueiam.
2. Com o lock em mãos, conta `pending + confirmed` daquele evento. Como o lock só é concedido depois que a transação anterior fez commit, e em `READ COMMITTED` cada comando vê o que já foi commitado, a contagem já inclui o ingresso que a compra anterior acabou de criar.
3. Se `ocupadas >= lotação`, responde `sold_out`; senão insere o ingresso `pending` (ocupa a vaga) e agenda o pagamento (`payment_jobs`) na **mesma** transação, e faz commit, liberando o lock.

Assim, verificar a vaga e ocupá-la é atômico em relação às outras compras: duas compras nunca enxergam a mesma última vaga. O gateway **não** é chamado dentro da transação; o atraso é só o `due_at` do job, e o worker (`@Scheduled`, `FOR UPDATE SKIP LOCKED`, uma transação por job) aplica o resultado depois com um `UPDATE … WHERE status = 'pending'`, que nunca reativa ingresso cancelado ou estornado. A edição de lotação do organizador (F02) trava a mesma linha, então reduzir a lotação e comprar ao mesmo tempo também é serializado. Não há lock em memória: a garantia vale com várias instâncias da API. Provas: `PurchaseConcurrencyIT` (30 compras simultâneas para 5 vagas em 20 eventos novos, e pela vitrine em 2 eventos; corrida com redução de lotação) no GATE-16. Decisão completa: [ADR-004](../adrs/ADR-004-concurrency-control.md) e [concurrency.md](../architecture/concurrency.md).

## API de parceiros (F04)

Contrato **fixo** ([spec §20](../features/F04-partner-api/spec.md#20-contratos-http)): nomes, status e códigos abaixo não mudam. Todas as rotas exigem o cabeçalho `X-Api-Key` (chave do Parceiro Demo em [Credenciais](../../README.md#5-credenciais-de-demonstração)); a API é só um adaptador do **mesmo** `PurchaseService` da vitrine, então lotação, preço, regra de cartão e gateway são idênticos nos dois canais.

| Rota | Sucesso | Erros |
|---|---|---|
| `GET /api/partner/events` | 200, array na raiz com `id`, `name`, `startsAt` (ISO-8601, UTC), `priceCents`, `availableSeats`; publicados e não cancelados, **inclusive esgotados** (`availableSeats: 0`) | 401 |
| `POST /api/partner/events/{eventId}/purchases` com `{"buyerEmail","cardNumber"}` | 202 `{ticketId, code, status:"pending"}` | 401 → 422 `invalid_request` (corpo, e-mail ou cartão) → 404 `event_not_available` → 409 `sold_out` |
| `GET /api/partner/tickets/{ticketId}` | 200 `{ticketId, code, eventId, status, checkedIn}`, ingresso de **qualquer** canal | 401, 404 `ticket_not_found` |

Corpo de erro: `{"error":"<código>"}`. A precedência da compra é 401 → 422 → 404 → 409: o corpo é validado antes de olhar o evento. Id malformado vale como inexistente. A compra pelo parceiro grava o `buyerEmail`, mas **não** é ligada a conta de participante (não aparece em "Meus ingressos"). Erro técnico: 500 `{"error":"internal_error"}`.

```bash
KEY=catraca-local-partner-key-2026; API=http://localhost:8080   # ou a porta do seu CATRACA_HTTP_PORT
curl -s -H "X-Api-Key: $KEY" $API/api/partner/events
EVENT_ID=<id de um evento publicado da listagem>
curl -s -w "\nHTTP %{http_code}\n" -X POST "$API/api/partner/events/$EVENT_ID/purchases" \
  -H "X-Api-Key: $KEY" -H "Content-Type: application/json" \
  -d '{"buyerEmail":"ana@example.com","cardNumber":"4000000000000001"}'
curl -s -H "X-Api-Key: $KEY" $API/api/partner/tickets/<ticketId>   # pending → confirmed em até 5 s com final 0001
```

**Teste oficial de concorrência** ([PROC-CONC-OFFICIAL](../features/shared-test-procedures.md#6-proc-conc-official--teste-oficial-de-concorrência-r07), CT-F04-019): com o ambiente no ar, `npm run eval:concurrency` (ou `./scripts/eval/official-concurrency.sh --help`). O script entra como Organizador A, cria e publica **um evento novo de lotação 5 por rodada** (duas rodadas), dispara o comando oficial `seq 30 | xargs -P 30 … curl … /purchases | sort | uniq -c` (guardando os corpos) e confere `5 202` + `25 409`, os 25 corpos `{"error":"sold_out"}`, os 5 ingressos no banco, as 25 linhas `purchase.rejected reason=sold_out` no log, uma compra extra 409 e, em até 10 s, os 5 `confirmed` com `availableSeats: 0`. Saída 0 só com as duas rodadas PASS; evidências em `artifacts/eval-concurrency/<execução>/` (cartão mascarado). Provas automatizadas: `PartnerApiContractIT` (contrato literal e precedência) e `PartnerApiConcurrencyIT` (forma oficial em duas rodadas e vitrine × API) no GATE-06/GATE-16.

## Check-in (F05)

Fica na **própria página de gestão** do evento, `/organizer/events/:eventId` (seção "Check-in"; não há outra página nem URL). O organizador dono informa o código do ingresso (espaços nas pontas e minúsculas são aceitos: o código é normalizado) e a página mostra a mensagem que o backend devolve. A primeira condição verdadeira decide ([spec §8](../features/F05-check-in/spec.md#8-regras-de-negócio)):

| Ordem | Condição | Mensagem (literal) |
|---|---|---|
| 1 | Código inexistente ou de outro evento (mesmo que seja do mesmo organizador) | Ingresso inválido para este evento |
| 2 | Evento cancelado | Evento cancelado |
| 3 | Ingresso não `confirmed` (`pending`, `declined`, `cancelled`, `refunded`) | Ingresso não confirmado |
| 4 | Ingresso já passou pelo check-in | Ingresso já utilizado |
| 5 | Nenhuma anterior | Entrada liberada |

Em evento cancelado a página mostra **"Evento cancelado" no lugar do campo** (alternativa do brief); a rota continua aplicando a ordem acima. Rota interna: `POST /api/organizer/events/{eventId}/check-ins` com `{"code":"K7Q2M9XA"}` → 200 `{"outcome":"ENTRY_ALLOWED","message":"Entrada liberada"}` nas cinco saídas; 401 sem sessão, 403 participante, 404 `not_found` para evento de outro organizador ou inexistente (antes de qualquer verificação do ingresso, sem revelar se o código existe), 422 `invalid_request` para código vazio ou com mais de 32 caracteres. Do corpo só `code` é lido: o organizador vem da sessão.

O check-in **só** marca `tickets.checked_in = true` (e `checked_in_at`): o status continua `confirmed`, e código, preço, evento, comprador, canal e ocupação não mudam; não existe status `used` nem operação de desfazer. A API de parceiros mostra o mesmo `checkedIn` em `GET /api/partner/tickets/{ticketId}`, e ingressos dos dois canais seguem o mesmo fluxo.

**Uso único sob concorrência.** Numa transação própria: lock compartilhado da linha do evento com o dono no `WHERE` (`EventLocks.lockOwnedForShare`) → leitura do ingresso pelo código → precedência → `UPDATE tickets SET checked_in = true WHERE id = … AND status = 'confirmed' AND NOT checked_in` (`TicketLifecycle.markCheckedIn`, única escrita) → commit. Dois check-ins do mesmo código disputam o lock da **linha do ingresso**: o segundo espera o commit do primeiro, reavalia o `WHERE` e afeta 0 linhas; o serviço relê o ingresso e reaplica a precedência ("Ingresso já utilizado"). O cancelamento (F06) usa o lock exclusivo do evento, então check-in e cancelamento nunca se intercalam. "Entrada liberada" só é devolvida depois do commit. Provas: `CheckInRulesTest` (90 combinações da precedência), `CheckInServiceIT`, `CheckInHttpIT` (compras reais, isolamento) e `CheckInConcurrencyIT` (CONC-05: 2, 10 × 5 ingressos e 20 check-ins simultâneos, 1 "Entrada liberada" em cada rodada); E2E em `tests/e2e/specs/f05-checkin.spec.ts`.

## Cancelamento de eventos e estornos (F06)

Também fica na **página de gestão** do evento, `/organizer/events/:eventId` (seção "Cancelar evento", só para evento **publicado**): o organizador dono clica em "Cancelar evento" (`management-action-cancel`), confirma (`cancel-confirm`; a operação é irreversível) e a página relê o evento: status "Cancelado" (`management-status`), sem ações de editar, publicar ou cancelar, e a seção de check-in mostra "Evento cancelado" no lugar do campo. Rota interna: `POST /api/organizer/events/{eventId}/cancel` (sem corpo) → 200 `{"status":"cancelled","pendingCancelled":n,"confirmedRefunded":m}`; 401 sem sessão (a chave de parceiro não autentica essa rota), 403 participante, 404 `not_found` para evento de outro organizador, inexistente ou id malformado, 409 `not_cancellable` para rascunho ou evento já cancelado (repetir não duplica nada).

| Antes do cancelamento | Depois |
|---|---|
| Evento `published` | `cancelled` (terminal, `cancelled_at` gravado): sai da vitrine e de `GET /api/partner/events`; compra → 404 `event_not_available` nos dois canais; `PUT`/`publish` → 409 `event_cancelled`; vagas 0 |
| Ingresso `confirmed` (com ou sem check-in) | `refunded`; `checked_in` é preservado como histórico (OPEN-P-12); o painel (F07) conta check-ins só de `confirmed` |
| Ingresso `pending` | `cancelled` |
| `declined`, `cancelled`, `refunded` | inalterados |

Código, preço histórico, comprador e canal nunca mudam, e os ingressos continuam consultáveis em "Meus ingressos" (rótulos Cancelado e Estornado) e em `GET /api/partner/tickets/{ticketId}`. Estorno aqui é a transição de negócio para `refunded`: nenhum dinheiro real é movido.

**Uma transação, ponto lógico = commit.** `EventLocks.lockOwnedForUpdate` (lock exclusivo na linha do evento, dono no `WHERE`) → status lido sob o lock (só `published` segue) → `EventCancellation.markCancelled` → `TicketLifecycle.cancelAllForEvent` (`pending → cancelled` e `confirmed → refunded` numa só instrução) → commit. O lock exclusivo serializa o cancelamento com compras e edições (lock exclusivo) e com o worker de pagamento e o check-in (lock compartilhado): cada operação concorrente fica inteira antes ou inteira depois do commit. Resposta do gateway que chega depois (aprovação ou recusa) encontra o ingresso fora de `pending`, o `UPDATE` condicional afeta 0 linhas e o job termina `ignored_not_pending` (log `payment.late_response_ignored`): nada é reativado. Falha técnica desfaz tudo (evento continua publicado); lock timeout responde 503. Logs: `event.cancel_requested`, `event.cancelled` (`cancelledPending`, `refundedConfirmed`, `durationMs`), `event.cancel_rejected`. Provas: `CancellationRulesTest`, `EventCancellationServiceIT` (inclui 100 ingressos), `CancellationRollbackIT`, `CancellationHttpIT` (ingressos reais dos dois canais, respostas tardias, check-in, autorização), `CancellationConcurrencyIT` (CONC-06/09/10, edição, cancelamentos simultâneos e ordem controlada) e o E2E `tests/e2e/specs/f06-cancellation.spec.ts`, que reproduz o cenário oficial com os **tempos oficiais** do gateway (cerca de 1 minuto, observação aos 45 s da compra lenta).

## Painel de gestão e indicadores (F07)

Também fica na **página de gestão** do evento, `/organizer/events/:eventId` (seção "Painel", em todos os status, inclusive depois do cancelamento): seis indicadores com os rótulos "Confirmados", "Pendentes", "Check-ins", "Vagas disponíveis", "Receita" e "Estornados" (`metric-confirmed`, `metric-pending`, `metric-checkins`, `metric-available`, `metric-revenue`, `metric-refunded`). **Recarregue a página** (ou use "Atualizar indicadores") para ver pagamentos e check-ins novos: não há atualização em tempo real. Rota interna: `GET /api/organizer/events/{eventId}/dashboard` → 200 `{"confirmed":3,"pending":0,"checkIns":1,"availableSeats":0,"revenueCents":35000,"refunded":0}` (`Cache-Control: no-store`); 401 sem sessão (a chave de parceiro não autentica a rota), 403 participante, 404 `not_found` para evento de outro organizador, inexistente ou id malformado. A resposta só tem os seis agregados, nenhum dado de comprador.

| Indicador | Definição (R12) |
|---|---|
| Confirmados | ingressos `confirmed`, inclusive os que já fizeram check-in |
| Pendentes | ingressos `pending` (ocupam vaga, não geram receita) |
| Check-ins | ingressos `confirmed` com `checked_in`; estornado com check-in histórico não conta |
| Vagas disponíveis | lotação − (pendentes + confirmados); 0 se o evento está cancelado (mesma regra R05 da vitrine e da API) |
| Receita | soma do **preço histórico** (`tickets.price_cents`) dos `confirmed`, exibida como `R$ 350,00`; nunca o preço atual do evento |
| Estornados | ingressos `refunded` (`declined` e `cancelled` não) |

**Uma instrução, um snapshot (ADR-010).** Os seis números vêm de uma única consulta `events LEFT JOIN tickets … WHERE e.id = ? AND e.organizer_id = ? GROUP BY e.id` com agregados `FILTER`, numa transação `READ ONLY`: nunca misturam o antes e o depois de uma compra, pagamento, check-in ou cancelamento que comite durante a leitura, e a leitura não trava nem é travada pelas escritas. Sem tabela de agregados, sem cache, sem migration; os dois canais estão na mesma tabela. Logs: `dashboard.viewed` (DEBUG), `authz.denied resource=dashboard`, e `dashboard.occupancy_exceeds_capacity` (ERROR) se a ocupação gravada um dia passar da lotação. Provas: `DashboardServiceTest`, `DashboardReadOnlyTest`, `DashboardMetricsIT` (matriz de contribuição por status e fixtures do contrato), `DashboardHttpIT` (compras reais dos dois canais, preço histórico, lotação, check-in, cancelamento, respostas tardias, autorização), `DashboardConcurrencyIT` (leituras durante a rajada de 30 compras e durante check-ins com cancelamento), `dashboard.test.tsx` e o E2E `tests/e2e/specs/f07-dashboard.spec.ts` (tempos oficiais do gateway).

## Configuração do ambiente

Todos os valores têm padrão; mude-os exportando a variável ou criando `.env` (não versionado) a partir de [`.env.example`](../../.env.example). Principais: `CATRACA_HTTP_PORT` (porta), `CATRACA_ENV` (identificador do ambiente; padrão = nome da pasta), `CATRACA_DB_PORT` (publica o banco em 127.0.0.1, opcional), `CATRACA_WAIT_TIMEOUT`, `POSTGRES_*` (credenciais **locais**), `SPRING_PROFILES_ACTIVE` (padrão `default,seed`). Tabela completa: [local-environment.md §9](../development/local-environment.md#9-variáveis-de-ambiente).

```bash
CATRACA_HTTP_PORT=8090 ./scripts/up.sh
```

## Persistência

Os dados do PostgreSQL ficam no volume `catraca-<ambiente>_db-data`: sobrevivem a `down.sh` e a novas subidas; só `reset.sh --yes` os apaga. Para recomeçar do zero: `./scripts/reset.sh --yes && ./scripts/up.sh`.

## Diagnóstico do ambiente

| Problema | O que fazer |
|---|---|
| Porta em uso | `CATRACA_HTTP_PORT=<outra> ./scripts/up.sh` |
| `NOT READY` ou tempo esgotado | O `up.sh` mostra o estado e os logs do serviço com problema; depois `./scripts/logs.sh api` |
| `password authentication failed` | O volume foi criado com outra senha: use a original ou `./scripts/reset.sh --yes` |
| Subida interrompida | `./scripts/down.sh` |

Mais casos: [local-environment.md §18](../development/local-environment.md#18-diagnóstico-de-falhas).

## Desenvolvimento sem Docker (opcional)

```bash
cd frontend && npm ci && npm run dev   # http://localhost:5173 (sem proxy para o backend)
cd frontend && npm ci && npm test      # testes do frontend no host (Node LTS)
cd backend && ./mvnw test              # exige JDK 21 local; unitários e arquitetura (integração: só pelos gates)
```
