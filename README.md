# Catraca

Plataforma de venda de ingressos para pequenos eventos (shows, workshops, meetups): vitrine web e API de parceiros, pagamento assíncrono por gateway **simulado**, check-in de uso único, cancelamento de eventos com estornos e painel de indicadores.

> [!IMPORTANT]
> **Status: fundação e identidade na `main`; eventos e vitrine (F02) aguardando avaliação.** O ambiente sobe por um comando (PostgreSQL + backend Spring Boot + frontend React atrás de Nginx) e `./scripts/gates.sh` valida a baseline e o estado do projeto. A FND e a F01 (cadastro, login, logout, papéis e contas da seed) estão na `main` (PRs #6 e #7), com relatórios EVAL-FND-001 e EVAL-F01-001 aprovados; o integrador ainda não conciliou o `project-state.json`. A F02 (criação, edição e publicação de eventos, página de gestão e vitrine) está na branch `feature/F02-events`, aguardando avaliação independente. Não há compra nem gateway de pagamento (F03). Estado real: [`project-state.json`](project-state.json). Agentes começam pelo [AGENTS.md](AGENTS.md).

## Contexto do desafio

Uma tentativa anterior de construir o Catraca falhou na integração: venda acima da lotação, check-in em evento cancelado, estornos contados como receita, funcionalidades incompatíveis e agentes avaliando o próprio trabalho. Esta reconstrução usa **Spec-Driven Development** e **Harness Engineering**: requisitos, arquitetura, PRD e contratos escritos antes do código; implementação em waves por agentes; avaliação independente; integração por PR; critérios individuais e cross-feature; rastreabilidade entre requisito, código e evidência.

> [!IMPORTANT]
> O brief do desafio está em [docs/brief.md](docs/brief.md) desde 2026-11-29. Os documentos dos Passos 01–04 foram escritos sem ele e reconciliados em 2026-11-29 ([CHG-002](docs/changes/CHG-002-brief-reconciliation.md)). Onde divergirem, vale o brief.

## Objetivos

- Nunca vender acima da lotação, inclusive com compras simultâneas nos dois canais.
- Check-in só para ingresso válido de evento ativo, uma única vez.
- Cancelamento irreversível, com estornos que não contam como receita.
- Ambiente reproduzível por um comando a partir de um clone limpo (Docker, Git e Node.js LTS).

## Stack

| Camada | Tecnologia | Versão na baseline | Decisão |
|---|---|---|---|
| Backend | Java + Spring Boot (Maven Wrapper) | Java 21 LTS, Spring Boot 4.1.3, Maven 3.9.16 | [ADR-002](docs/adrs/ADR-002-technology-stack.md) |
| Frontend | React + TypeScript + Vite (npm) | React 19.3.1, TypeScript 7.0.2, Vite 8.4.0 | ADR-002 |
| Banco | PostgreSQL + Flyway + Spring JDBC | PostgreSQL 17.12, Flyway 12.4.0 (esquema de negócio: FND) | ADR-002, ADR-003 |
| Infra local | Docker Compose v2 + Nginx | Compose v2+, nginx 1.30.6 | [ADR-012](docs/adrs/ADR-012-local-infrastructure.md) |
| Testes | JUnit 5, AssertJ, ArchUnit, Playwright | JUnit/AssertJ via Boot; demais **Passo 07** | [ADR-011](docs/adrs/ADR-011-testing-strategy.md) |

## Arquitetura

Monólito modular ([ADR-001](docs/adrs/ADR-001-architecture-style.md)): um processo Spring Boot com módulos `identity`, `events`, `tickets`, `payments`, `partnerapi`, `checkin`, `cancellation`, `dashboard` e o núcleo `shared`, um PostgreSQL, SPA servida por Nginx com proxy `/api`. Visão completa: [docs/architecture.md](docs/architecture.md). Mapa dos módulos e fronteiras: [conventions.md §5](docs/development/conventions.md#5-módulos-do-backend).

## Estrutura do repositório

```text
.
├── .github/                 # pull_request_template.md, workflows/ci.yml (gates na CI)
├── backend/                 # Spring Boot (pom.xml, mvnw, Dockerfile, src/)
│   └── src/main/resources/db/migration/   # migrations Flyway (vazio até a FND)
├── frontend/                # React + Vite (package.json, lockfile, Dockerfile, nginx.conf, src/)
├── scripts/                 # up, down, status, logs, seed, reset, db-sql, gates (+ lib/, governance/)
├── tests/
│   ├── infrastructure/      # smoke, ciclo de vida e isolamento do ambiente
│   ├── concurrency/         # http-burst.mjs (rajadas HTTP simultâneas)
│   ├── e2e/                 # Playwright (roda em container)
│   └── governance/          # testes do validador de estado, transições, imutabilidade e paralelismo
├── docs/                    # requisitos, arquitetura, ADRs, PRD, features, produto, templates, agents, development
├── docker-compose.yml  docker-compose.db-port.yml  docker-compose.gates.yml  package.json (atalhos npm)
├── .editorconfig  .gitattributes  .gitignore  .env.example
├── AGENTS.md  CLAUDE.md     # instruções canônicas dos agentes (CLAUDE.md importa o AGENTS.md)
├── project-state.json       # estado consolidado das features (validado no GATE-15)
└── README.md
```

Convenções de estrutura: [conventions.md §3](docs/development/conventions.md#3-estrutura-do-repositório) (o estado, proposto lá como `docs/project-state.md`, é o `project-state.json` desde o Passo 08).

## Pré-requisitos

| Uso | Necessário |
|---|---|
| Subir o ambiente (avaliador e agentes) | Linux ou macOS com **Docker** (Compose v2+), **Git** e Bash. No Windows: **WSL 2** (recomendado) ou Git Bash |
| Quality gates (`./scripts/gates.sh`) | Docker, Git, Bash e **Node.js LTS** (≥ 24) |
| Atalhos `npm run …` (opcional) | **Node.js LTS** (≥ 24); nenhuma dependência npm na raiz |
| Verificações HTTP dos scripts | `curl` **ou** Node.js |

Java, Maven, PostgreSQL, Nginx e navegadores **não** são necessários no host: tudo é construído e executado em containers.

## Como subir

```bash
git clone https://github.com/igorblopes/desafio-catraca.git
cd desafio-catraca
./scripts/up.sh          # ou: npm run up
```

O comando constrói as imagens, sobe `db` → `api` → `web` na ordem dos health checks, espera tudo ficar saudável (limite de 300 s) e imprime o resumo terminando em `Environment status: READY` (saída 0). Qualquer falha termina com erro ou `NOT READY` e saída diferente de 0. A primeira subida com cache vazio leva alguns minutos (download de imagens e dependências); as seguintes, cerca de 20 s. Não é preciso criar `.env`.

## Como derrubar

```bash
./scripts/down.sh        # ou: npm run down — remove containers e redes e PRESERVA os dados
./scripts/reset.sh --yes # ou: npm run down:clean — remove também o volume do banco
```

## Como verificar

```bash
./scripts/status.sh                  # containers, health, HTTP, migrações, seed (saída 0 = pronto)
./tests/infrastructure/smoke.sh      # 19 verificações operacionais (ou: npm run test:infra)
./scripts/logs.sh -f api             # logs (serviços: db, api, web)
./scripts/db-sql.sh "select now()"   # SQL dentro do container do banco
```

## Endereços

Com a porta padrão (`CATRACA_HTTP_PORT=8080`), publicada só em `127.0.0.1`:

| O quê | Endereço | Situação |
|---|---|---|
| Frontend (SPA) | http://localhost:8080/ | Vitrine, login/cadastro, "Meus ingressos", gestão de eventos com painel, check-in e cancelamento (F01–F03, F05–F07) |
| Base da API (mesma origem, proxy Nginx) | http://localhost:8080/api | `/api/public` aberto; `/api/organizer` (sessão de organizador), `/api/me` (sessão de participante) e `/api/partner` (`X-Api-Key`) respondem 401 sem credencial |
| Saúde do produto | http://localhost:8080/api/health (e `/actuator/health/liveness`, `/actuator/health/readiness`) | Disponível |
| API de parceiros | http://localhost:8080/api/partner/events (e `/purchases`, `/api/partner/tickets/{id}`) | Disponível (F04); chave local em [Credenciais](#credenciais) |

O backend e o banco não publicam portas: o navegador e o avaliador falam só com o Nginx.

## Configuração

Todos os valores têm padrão; mude-os exportando a variável ou criando `.env` (não versionado) a partir de [`.env.example`](.env.example). Principais: `CATRACA_HTTP_PORT` (porta), `CATRACA_ENV` (identificador do ambiente; padrão = nome da pasta), `CATRACA_DB_PORT` (publica o banco em 127.0.0.1, opcional), `CATRACA_WAIT_TIMEOUT`, `POSTGRES_*` (credenciais **locais**), `SPRING_PROFILES_ACTIVE` (padrão `default,seed`). Tabela completa: [local-environment.md §9](docs/development/local-environment.md#9-variáveis-de-ambiente).

```bash
CATRACA_HTTP_PORT=8090 ./scripts/up.sh
```

## Persistência

Os dados do PostgreSQL ficam no volume `catraca-<ambiente>_db-data`: sobrevivem a `down.sh` e a novas subidas; só `reset.sh --yes` os apaga. Para recomeçar do zero: `./scripts/reset.sh --yes && ./scripts/up.sh`.

## Desenvolvimento paralelo

Cada clone ou worktree é um ambiente isolado (containers, redes, volume e porta próprios). Basta um identificador e uma porta por worktree:

```bash
(cd ../wt-f04 && CATRACA_ENV=f04 CATRACA_HTTP_PORT=8101 ./scripts/up.sh)
(cd ../wt-f05 && CATRACA_ENV=f05 CATRACA_HTTP_PORT=8102 ./scripts/up.sh)
(cd ../wt-f04 && CATRACA_ENV=f04 ./scripts/down.sh)   # a F05 continua no ar
```

Detalhes e proteção contra identificadores repetidos: [local-environment.md §17](docs/development/local-environment.md#17-isolamento-de-worktrees).

**Wave paralela W4 (F04 ∥ F05).** As duas features partem do mesmo commit da `main` (tag `wave-3-done`), cada uma na própria branch e worktree, com sessão, avaliação e PR próprios:

```bash
git worktree add -b feature/F04-partner-api ../catraca-f04 wave-3-done
git worktree add -b feature/F05-check-in    ../catraca-f05 wave-3-done
printf 'CATRACA_ENV=f04\nCATRACA_HTTP_PORT=8084\n' > ../catraca-f04/.env   # .env não versionado
printf 'CATRACA_ENV=f05\nCATRACA_HTTP_PORT=8085\n' > ../catraca-f05/.env
```

Documento operacional (baseline, fronteiras, arquivos compartilhados, avaliação, integração, riscos): [parallel-wave-04.md](docs/development/parallel-wave-04.md). Prontidão: [parallel-wave-04-readiness.md](docs/development/parallel-wave-04-readiness.md). Evidências do paralelismo: [parallel-wave-04-evidence.md](docs/development/parallel-wave-04-evidence.md). Situação (2026-11-30): F04 e F05 implementadas, avaliadas e integradas por PR com merge commit; gates verdes na `main`; avaliação independente do checkpoint IC-W4 pendente. **O paralelismo não foi comprovado** pela lista de commits dos PRs (a F05 começou depois de a F04 ser integrada): não conformidade registrada como BLK-006, sem alteração de datas nem commits. Relatório do integrador: [parallel-wave-04-integration.md](docs/development/parallel-wave-04-integration.md).

**Estratégia de integração adotada.** Ordem pelo risco: F04 primeiro (menor superfície compartilhada), F05 depois, já atualizada com a `main` (fast-forward, sem conflito). Depois dos merges: gates completos na `main`, verificações cross-feature do integrador em ambiente isolado (`CATRACA_ENV=int-w4`) e avaliação independente na `main` (IC-W4) antes de marcar as features como concluídas.

## Seed e gateway de pagamento

| Item | Situação |
|---|---|
| Infraestrutura de seed | **Pronta**: roda na subida (após as migrações, antes de o ambiente ficar pronto) e por `./scripts/seed.sh` |
| Contas da seed (Organizador A, Organizador B, Participante) e chave do "Parceiro Demo" | **Implementadas na F01** (na `main`, EVAL-F01-001 aprovada); ver [Credenciais](#credenciais) |
| Eventos de exemplo | **Nenhum** (OPEN-P-14): os eventos são criados pelos organizadores na interface ([Eventos e vitrine](#eventos-e-vitrine-f02)) |
| Gateway simulado (finais 0001–0004) | **Implementado na F03** (aguardando avaliação independente): modo `simulated`, sem rede nem credenciais; tempos oficiais por padrão (rápido 2–4 s, lento 30–40 s). Ver [Compras e pagamentos](#compras-e-pagamentos-f03) |

## Diagnóstico

| Problema | O que fazer |
|---|---|
| Porta em uso | `CATRACA_HTTP_PORT=<outra> ./scripts/up.sh` |
| `NOT READY` ou tempo esgotado | O `up.sh` mostra o estado e os logs do serviço com problema; depois `./scripts/logs.sh api` |
| `password authentication failed` | O volume foi criado com outra senha: use a original ou `./scripts/reset.sh --yes` |
| Subida interrompida | `./scripts/down.sh` |

Mais casos: [local-environment.md §18](docs/development/local-environment.md#18-diagnóstico-de-falhas).

## Quality gates

### Comandos principais

```bash
./scripts/up.sh      # sobe o ambiente interativo
./scripts/down.sh    # encerra o ambiente interativo
./scripts/gates.sh   # quality gates completos (ou: npm run gates) — não precisa do up antes
```

`./scripts/gates.sh` cria a própria infraestrutura **isolada por execução** (banco de testes PostgreSQL efêmero, ambiente completo com porta aleatória, containers de Maven, Node e Playwright), roda as verificações, remove tudo o que criou e sai com:

| Código | Significado |
|---|---|
| 0 | todos os gates obrigatórios passaram (`Result: PASS — BASELINE ATUAL`) |
| 1 | algum gate falhou |
| 2 | uso incorreto |
| 3 | impedimento (ex.: Docker indisponível) |
| 130 | interrompido (Ctrl+C) — recursos removidos mesmo assim |

| Gate | Verificação |
|---|---|
| GATE-01 | Configuração, Compose (sem `.env` local), scripts (sintaxe, modo, LF) |
| GATE-02 | ShellCheck |
| GATE-03 | Build do backend (`javac -Xlint:all -Werror`) |
| GATE-04 / 05 / 06 | Testes unitários, de arquitetura (ArchUnit) e de integração com PostgreSQL real |
| GATE-07 / 08 / 09 / 10 | Frontend: `tsc`, oxlint, Vitest + Testing Library, build |
| GATE-11 / 12 / 13 | Ambiente efêmero + smoke, autoteste de concorrência HTTP, E2E (Playwright) |
| GATE-14 | Higiene: segredos versionados e cartões/senhas em logs |
| GATE-15 | Governança: testes dos mecanismos, `project-state.json` válido, relatórios de avaliação imutáveis no histórico |
| GATE-16 | Concorrência e assíncrono (G4) no PostgreSQL real: `*ConcurrencyIT` (30 × 5, corrida com lotação/preço) e `*AsyncIT` (worker, idempotência, resposta tardia) |
| GATE-17 | Tempos **oficiais** do gateway no ambiente efêmero (ASYNC-07): finais 0001–0004, outro final e cinco 0001 simultâneos |

**Por grupo:** `npm run gates -- --only=G2,G3` (G1 build, G2 unitários e arquitetura, G3 integração, G4 concorrência e assíncrono, G5 E2E, G6 ambiente, G7 higiene). A última execução é copiada para `reports/latest/`.

**Perfis:** `./scripts/gates.sh` (full, oficial: CI, avaliação e merge) e `npm run gates:fast` (sem banco nem ambiente, ~1 min; não substitui o full). **Evidências:** `artifacts/quality-gates/<execução>/` (`summary.txt`, `summary.json`, `logs/`, relatórios JUnit, cobertura, traces do Playwright). **Investigar falhas:** o `summary.txt` aponta a evidência de cada gate; ver [testing-guide.md §23](docs/development/testing-guide.md#23-diagnóstico), que também mostra como rodar um teste específico sem Java no host. **Worktrees:** cada execução usa identificadores próprios, então duas worktrees podem rodar os gates ao mesmo tempo sem configuração. **CI:** [`.github/workflows/ci.yml`](.github/workflows/ci.yml) roda o mesmo `./scripts/gates.sh` em PRs para `main`, em pushes e manualmente, e publica as evidências.

**Limitações atuais:** compras simultâneas (30 × 5) e pagamentos assíncronos já são verificados pelo serviço e pela vitrine (F03, GATE-16/17); API de parceiros (F04), check-in (F05) e cancelamento (F06) e painel (F07) têm testes próprios de integração, concorrência e E2E nos mesmos gates; o fluxo oficial completo do avaliador fica para a homologação (HML); estão planejados em [test-strategy-matrix.md](docs/development/test-strategy-matrix.md). Gate aprovado ≠ feature aprovada (avaliação independente) ≠ produto homologado (fluxo oficial na `main`). Catálogo completo: [quality-gates.md](docs/development/quality-gates.md); guia: [testing-guide.md](docs/development/testing-guide.md).

## Desenvolvimento sem Docker (opcional)

```bash
cd frontend && npm ci && npm run dev   # http://localhost:5173 (sem proxy para o backend)
cd frontend && npm ci && npm test      # testes do frontend no host (Node LTS)
cd backend && ./mvnw test              # exige JDK 21 local; unitários e arquitetura (integração: só pelos gates)
```

## Credenciais

Contas e chave **de desenvolvimento**, criadas pela seed da F01 em toda subida (`./scripts/up.sh`), sem passo manual. Valores **simulados**, válidos só no ambiente local; nenhuma credencial real é usada.

| Perfil | E-mail | Senha local |
|---|---|---|
| Organizador A | `organizador.a@catraca.test` | `catraca-local-123` (variável `CATRACA_SEED_PASSWORD`) |
| Organizador B | `organizador.b@catraca.test` | `catraca-local-123` (variável `CATRACA_SEED_PASSWORD`) |
| Participante | `participante@catraca.test` | `catraca-local-123` (variável `CATRACA_SEED_PASSWORD`) |

| Parceiro | Cabeçalho | Chave local |
|---|---|---|
| Parceiro Demo (ativo) | `X-Api-Key` | `catraca-local-partner-key-2026` (variável `CATRACA_SEED_PARTNER_KEY`) |

Para o [contrato da F01](docs/features/F01-identity/contract.md) e os [procedimentos comuns](docs/features/shared-test-procedures.md): `ORG_A_EMAIL=organizador.a@catraca.test`, `ORG_B_EMAIL=organizador.b@catraca.test`, `PART_EMAIL=participante@catraca.test`, `SEED_PASSWORD=catraca-local-123`, `KEY=catraca-local-partner-key-2026`. A chave autentica o parceiro nas rotas da [API de parceiros](#api-de-parceiros-f04); chave ausente, inválida ou inativa recebe 401 `{"error":"unauthorized"}`.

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

Não existe cadastro de organizador: os dois organizadores vêm da seed. A sessão é um cookie `JSESSIONID` `HttpOnly`, `SameSite=Lax`, trocado no login e invalidado no servidor no logout; os POST exigem o token do cookie `XSRF-TOKEN` no cabeçalho `X-XSRF-TOKEN` (o frontend faz isso sozinho). Papéis por prefixo: `/api/organizer/**` só organizador, `/api/me/**` só participante (401 sem sessão, 403 papel errado). Detalhes para as próximas features: [handoff da F01](docs/features/F01-identity/handoffs/HO-F01-001-implementation.md).

### Eventos e vitrine (F02)

| Operação | Interface | Rota (interna) | Quem |
|---|---|---|---|
| Ver a vitrine (publicados, inclusive esgotados) | `/` | `GET /api/public/events` → `[{id,name,startsAt,venue,priceCents,availableSeats}]` | qualquer pessoa |
| Ver um evento publicado | `/events/<id>` | `GET /api/public/events/<id>` → 200 ou 404 | qualquer pessoa |
| Listar os próprios eventos | "Meus eventos" no cabeçalho → `/organizer/events` | `GET /api/organizer/events` | organizador |
| Criar evento (nasce **rascunho**) | `/organizer/events/new` | `POST /api/organizer/events` → 201 | organizador; CSRF |
| Gerenciar (dados, status, edição, publicação) | `/organizer/events/<id>` | `GET` / `PUT /api/organizer/events/<id>` | organizador dono; CSRF no PUT |
| Publicar | botão "Publicar evento" na página de gestão | `POST /api/organizer/events/<id>/publish` → 200 | organizador dono; CSRF |

Passo a passo: entre como `organizador.a@catraca.test`, clique em **Meus eventos → Criar evento**, preencha nome, data e hora de início (no futuro), local, lotação (inteiro ≥ 1) e preço em reais (ex.: `100,00`) e salve. O evento abre na página de gestão como **Rascunho** e não aparece na vitrine; clique em **Publicar evento** e ele passa a aparecer em `/`. A edição acontece na própria página de gestão (inclusive depois de publicado); preço novo vale só para compras futuras.

Corpo de criação e edição: `{"name","startsAt","venue","capacity","priceCents"}` (`startsAt` ISO-8601 com fuso, `priceCents` inteiro em centavos). Erros: 422 `invalid_request` com `fields`; 404 `not_found` para evento inexistente **ou de outro organizador**; 409 `event_cancelled`, `capacity_below_occupied` (lotação abaixo de pendentes + confirmados) e `invalid_transition` (publicar de novo). Contratos internos para as próximas features (`EventQueries`, `EventLocks`, registro de seções da página de gestão): [handoff da F02](docs/features/F02-events/handoffs/HO-F02-002-implementation.md).

```bash
./scripts/db-sql.sh "select name, status, capacity, price_cents, starts_at from events order by created_at"
```

### Compras e pagamentos (F03)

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

#### Por que o lock impede o overselling

Toda compra (vitrine hoje, API de parceiros na F04: o mesmo `PurchaseService`) roda **uma** transação curta em `READ COMMITTED`:

1. `SELECT … FROM events WHERE id = ? FOR UPDATE` (via `EventLocks`) trava a **linha do evento**. Compras concorrentes do mesmo evento esperam nesse ponto, uma de cada vez; eventos diferentes não se bloqueiam.
2. Com o lock em mãos, conta `pending + confirmed` daquele evento. Como o lock só é concedido depois que a transação anterior fez commit, e em `READ COMMITTED` cada comando vê o que já foi commitado, a contagem já inclui o ingresso que a compra anterior acabou de criar.
3. Se `ocupadas >= lotação`, responde `sold_out`; senão insere o ingresso `pending` (ocupa a vaga) e agenda o pagamento (`payment_jobs`) na **mesma** transação, e faz commit, liberando o lock.

Assim, verificar a vaga e ocupá-la é atômico em relação às outras compras: duas compras nunca enxergam a mesma última vaga. O gateway **não** é chamado dentro da transação; o atraso é só o `due_at` do job, e o worker (`@Scheduled`, `FOR UPDATE SKIP LOCKED`, uma transação por job) aplica o resultado depois com um `UPDATE … WHERE status = 'pending'`, que nunca reativa ingresso cancelado ou estornado. A edição de lotação do organizador (F02) trava a mesma linha, então reduzir a lotação e comprar ao mesmo tempo também é serializado. Não há lock em memória: a garantia vale com várias instâncias da API. Provas: `PurchaseConcurrencyIT` (30 compras simultâneas para 5 vagas em 20 eventos novos, e pela vitrine em 2 eventos; corrida com redução de lotação) no GATE-16. Decisão completa: [ADR-004](docs/adrs/ADR-004-concurrency-control.md) e [concurrency.md](docs/architecture/concurrency.md).

### API de parceiros (F04)

Contrato **fixo** ([spec §20](docs/features/F04-partner-api/spec.md#20-contratos-http)): nomes, status e códigos abaixo não mudam. Todas as rotas exigem o cabeçalho `X-Api-Key` (chave do Parceiro Demo em [Credenciais](#credenciais)); a API é só um adaptador do **mesmo** `PurchaseService` da vitrine, então lotação, preço, regra de cartão e gateway são idênticos nos dois canais.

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

**Teste oficial de concorrência** ([PROC-CONC-OFFICIAL](docs/features/shared-test-procedures.md#6-proc-conc-official--teste-oficial-de-concorrência-r07), CT-F04-019): com o ambiente no ar, `npm run eval:concurrency` (ou `./scripts/eval/official-concurrency.sh --help`). O script entra como Organizador A, cria e publica **um evento novo de lotação 5 por rodada** (duas rodadas), dispara o comando oficial `seq 30 | xargs -P 30 … curl … /purchases | sort | uniq -c` (guardando os corpos) e confere `5 202` + `25 409`, os 25 corpos `{"error":"sold_out"}`, os 5 ingressos no banco, as 25 linhas `purchase.rejected reason=sold_out` no log, uma compra extra 409 e, em até 10 s, os 5 `confirmed` com `availableSeats: 0`. Saída 0 só com as duas rodadas PASS; evidências em `artifacts/eval-concurrency/<execução>/` (cartão mascarado). Provas automatizadas: `PartnerApiContractIT` (contrato literal e precedência) e `PartnerApiConcurrencyIT` (forma oficial em duas rodadas e vitrine × API) no GATE-06/GATE-16.

### Check-in (F05)

Fica na **própria página de gestão** do evento, `/organizer/events/:eventId` (seção "Check-in"; não há outra página nem URL). O organizador dono informa o código do ingresso (espaços nas pontas e minúsculas são aceitos: o código é normalizado) e a página mostra a mensagem que o backend devolve. A primeira condição verdadeira decide ([spec §8](docs/features/F05-check-in/spec.md#8-regras-de-negócio)):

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

### Cancelamento de eventos e estornos (F06)

Também fica na **página de gestão** do evento, `/organizer/events/:eventId` (seção "Cancelar evento", só para evento **publicado**): o organizador dono clica em "Cancelar evento" (`management-action-cancel`), confirma (`cancel-confirm`; a operação é irreversível) e a página relê o evento: status "Cancelado" (`management-status`), sem ações de editar, publicar ou cancelar, e a seção de check-in mostra "Evento cancelado" no lugar do campo. Rota interna: `POST /api/organizer/events/{eventId}/cancel` (sem corpo) → 200 `{"status":"cancelled","pendingCancelled":n,"confirmedRefunded":m}`; 401 sem sessão (a chave de parceiro não autentica essa rota), 403 participante, 404 `not_found` para evento de outro organizador, inexistente ou id malformado, 409 `not_cancellable` para rascunho ou evento já cancelado (repetir não duplica nada).

| Antes do cancelamento | Depois |
|---|---|
| Evento `published` | `cancelled` (terminal, `cancelled_at` gravado): sai da vitrine e de `GET /api/partner/events`; compra → 404 `event_not_available` nos dois canais; `PUT`/`publish` → 409 `event_cancelled`; vagas 0 |
| Ingresso `confirmed` (com ou sem check-in) | `refunded`; `checked_in` é preservado como histórico (OPEN-P-12); o painel (F07) conta check-ins só de `confirmed` |
| Ingresso `pending` | `cancelled` |
| `declined`, `cancelled`, `refunded` | inalterados |

Código, preço histórico, comprador e canal nunca mudam, e os ingressos continuam consultáveis em "Meus ingressos" (rótulos Cancelado e Estornado) e em `GET /api/partner/tickets/{ticketId}`. Estorno aqui é a transição de negócio para `refunded`: nenhum dinheiro real é movido.

**Uma transação, ponto lógico = commit.** `EventLocks.lockOwnedForUpdate` (lock exclusivo na linha do evento, dono no `WHERE`) → status lido sob o lock (só `published` segue) → `EventCancellation.markCancelled` → `TicketLifecycle.cancelAllForEvent` (`pending → cancelled` e `confirmed → refunded` numa só instrução) → commit. O lock exclusivo serializa o cancelamento com compras e edições (lock exclusivo) e com o worker de pagamento e o check-in (lock compartilhado): cada operação concorrente fica inteira antes ou inteira depois do commit. Resposta do gateway que chega depois (aprovação ou recusa) encontra o ingresso fora de `pending`, o `UPDATE` condicional afeta 0 linhas e o job termina `ignored_not_pending` (log `payment.late_response_ignored`): nada é reativado. Falha técnica desfaz tudo (evento continua publicado); lock timeout responde 503. Logs: `event.cancel_requested`, `event.cancelled` (`cancelledPending`, `refundedConfirmed`, `durationMs`), `event.cancel_rejected`. Provas: `CancellationRulesTest`, `EventCancellationServiceIT` (inclui 100 ingressos), `CancellationRollbackIT`, `CancellationHttpIT` (ingressos reais dos dois canais, respostas tardias, check-in, autorização), `CancellationConcurrencyIT` (CONC-06/09/10, edição, cancelamentos simultâneos e ordem controlada) e o E2E `tests/e2e/specs/f06-cancellation.spec.ts`, que reproduz o cenário oficial com os **tempos oficiais** do gateway (cerca de 1 minuto, observação aos 45 s da compra lenta).

### Painel de gestão e indicadores (F07)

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

## Mapa dos artefatos

| Artefato | Caminho |
|---|---|
| Brief do desafio | [docs/brief.md](docs/brief.md) |
| Reconciliação com o brief | [docs/product/brief-reconciliation.md](docs/product/brief-reconciliation.md) |
| Requisitos | [docs/requirements.md](docs/requirements.md) |
| Arquitetura | [docs/architecture.md](docs/architecture.md) e [docs/architecture/](docs/architecture/) |
| ADRs | [docs/adrs/](docs/adrs/README.md) |
| PRD | [docs/PRD.md](docs/PRD.md) |
| Specs, planos e contratos | [docs/features/](docs/features/README.md) (`<feature>/spec.md`, `plan.md`, `contract.md`) |
| Rastreabilidade e grafo | [docs/product/](docs/product/) |
| Templates (spec, plano, contrato, avaliação, pedido de avaliação, handoff, alteração) | [docs/templates/](docs/templates/) |
| Instruções dos agentes | [AGENTS.md](AGENTS.md) (canônico), [CLAUDE.md](CLAUDE.md) (importa o AGENTS.md), [docs/agents/](docs/agents/) |
| Governança e estado | [agent-governance.md](docs/development/agent-governance.md), [project-state.json](project-state.json), [project-state-guide.md](docs/development/project-state-guide.md) |
| Relatório da governança / prontidão da F01 | [governance-report.md](docs/development/governance-report.md), [foundation-readiness.md](docs/development/foundation-readiness.md) |
| Convenções | [docs/development/conventions.md](docs/development/conventions.md) |
| Git workflow | [docs/development/git-workflow.md](docs/development/git-workflow.md) |
| Relatório da fundação | [docs/development/bootstrap-report.md](docs/development/bootstrap-report.md) |
| Ambiente local (operação) | [docs/development/local-environment.md](docs/development/local-environment.md) |
| Relatório de infraestrutura | [docs/development/infrastructure-report.md](docs/development/infrastructure-report.md) |
| Guia de testes | [docs/development/testing-guide.md](docs/development/testing-guide.md) |
| Quality gates (catálogo) | [docs/development/quality-gates.md](docs/development/quality-gates.md) |
| Matriz de testes por feature | [docs/development/test-strategy-matrix.md](docs/development/test-strategy-matrix.md) |
| Relatório dos quality gates | [docs/development/quality-gates-report.md](docs/development/quality-gates-report.md) |
| Wave paralela W4 (operação, prontidão, paralelismo, integração) | [parallel-wave-04.md](docs/development/parallel-wave-04.md), [parallel-wave-04-readiness.md](docs/development/parallel-wave-04-readiness.md), [parallel-wave-04-evidence.md](docs/development/parallel-wave-04-evidence.md), [parallel-wave-04-integration.md](docs/development/parallel-wave-04-integration.md), [evidências](docs/development/evidence/) |
| Handoffs de integração e de próxima etapa | `docs/features/<feature>/handoff.md`, [docs/handoffs/](docs/handoffs/) |

## Decisões

ADRs 001–012, todos `Accepted` desde 2026-11-29 ([CHG-001](docs/changes/CHG-001-accept-adrs.md)): índice em [docs/adrs/README.md](docs/adrs/README.md). Decisões complementares do Passo 05: [bootstrap-report.md §6](docs/development/bootstrap-report.md#6-decisões-complementares-e-suposições).

## Estratégia de desenvolvimento

Spec → plano → contrato → implementação na branch/worktree da feature → gates → avaliação independente em sessão própria → PR com merge commit → handoff. Detalhes: [features/README.md](docs/features/README.md) e [git-workflow.md](docs/development/git-workflow.md).

## Governança dos agentes

| Tema | Onde |
|---|---|
| Instruções iniciais de qualquer agente | [AGENTS.md](AGENTS.md) (Claude Code lê pelo [CLAUDE.md](CLAUDE.md), que o importa) |
| Papéis, protocolos, contexto, handoffs, impedimentos | [agent-governance.md](docs/development/agent-governance.md) |
| Instruções prontas por papel | [implementer](docs/agents/implementer.md), [evaluator](docs/agents/evaluator.md), [integrator](docs/agents/integrator.md), [correction](docs/agents/correction.md), [session-resume](docs/agents/session-resume.md) |
| Avaliação independente | [governança §8](docs/development/agent-governance.md#8-protocolo-de-avaliação), [template do relatório](docs/templates/evaluation-report-template.md) |
| Desenvolvimento paralelo (W4) | [governança §11–§12](docs/development/agent-governance.md#11-desenvolvimento-paralelo), [PRD §24](docs/PRD.md#24-estratégia-de-paralelização) |
| Estado do projeto | [project-state.json](project-state.json), [project-state-guide.md](docs/development/project-state-guide.md) |

**Comandos de estado:**

```bash
node scripts/governance/validate-state.mjs --summary   # estado válido? tabela e waves derivadas (npm run state:validate)
node scripts/governance/state.mjs show                 # resumo
node scripts/governance/state.mjs transition <F> <STATUS> [...]   # única forma de mudar o status
node scripts/governance/check-report-immutability.mjs  # relatórios commitados intactos
```

**Como iniciar uma atividade:** o mantenedor atribui feature e papel; o agente segue o [AGENTS.md §24](AGENTS.md#24-início-e-encerramento-de-uma-sessão) e as instruções do papel em [docs/agents/](docs/agents/). Nenhum agente escolhe sozinho uma feature futura.

**Planejada × implementada × avaliada × aprovada × integrada × concluída:**

| Situação | Significa | No estado |
|---|---|---|
| Planejada | Descrita no PRD, com spec, plano e contrato | `PLANNED` / `READY` |
| Implementada | Código e testes na branch, gates verdes, commit candidato registrado (nada comprovado ainda) | `AWAITING_EVALUATION` |
| Avaliada | Um avaliador independente produziu um relatório `EVAL-*` (aprovando ou não) | `IN_EVALUATION` → resultado |
| Aprovada | Relatório mais recente com todos os itens obrigatórios em PASS (ou só pendências de momento futuro) | `AWAITING_INTEGRATION` |
| Integrada | PR merged na `main` com gates verdes | `AWAITING_CROSS_FEATURE` |
| Concluída | Definition of Done inteira, inclusive critérios cross-feature | `COMPLETED` |

## Features e waves

Estado em 2026-11-30 (fonte: [`project-state.json`](project-state.json); `npm run state:validate` mostra a versão viva):

| Wave | Feature | Estado | Avaliação mais recente |
|---|---|---|---|
| W0 | FND — Fundação e harness | `COMPLETED` (PR #6) | EVAL-FND-001 (APROVADA) |
| W1 | F01 — Identidade | `COMPLETED` (PR #7) | EVAL-F01-001 (APROVADA) |
| W2 | F02 — Eventos e vitrine | `COMPLETED` (PR #9) | EVAL-F02-001 (APROVADA) |
| W3 | F03 — Compras e pagamentos | `COMPLETED` (PR #13) | EVAL-F03-001 (APROVADA) |
| W4 (paralela) | F04 — API de parceiros | `COMPLETED` (PR #18) | EVAL-F04-002 (APROVADA) |
| W4 (paralela) | F05 — Check-in | `COMPLETED` (PR #21) | EVAL-F05-002 (APROVADA) |
| W5 | F06 — Cancelamento e estornos | `COMPLETED` (PR #28; relatório PR #29) | EVAL-F06-001 (APROVADA) |
| W6 | F07 — Painel | `IN_PROGRESS` (Passo 17, `feature/F07-dashboard`) | — |
| — | HML — Homologação | checkpoint `PLANNED` | — |

### Relatórios de avaliação

Cada relatório fica em `docs/features/<feature>/evaluations/EVAL-<F>-NNN-<data>.md`. Mais recentes: [EVAL-FND-001](docs/features/FND-foundation/evaluations/EVAL-FND-001-20261129.md), [EVAL-F01-001](docs/features/F01-identity/evaluations/EVAL-F01-001-20261129.md), [EVAL-F02-001](docs/features/F02-events/evaluations/EVAL-F02-001-20261129.md), [EVAL-F03-001](docs/features/F03-purchases/evaluations/EVAL-F03-001-20261129.md), [EVAL-F04-002](docs/features/F04-partner-api/evaluations/EVAL-F04-002-20261130.md), [EVAL-F05-002](docs/features/F05-check-in/evaluations/EVAL-F05-002-20261130.md), [EVAL-F06-001](docs/features/F06-cancellation/evaluations/EVAL-F06-001-20261130.md). O relatório do integrador da W4 ([parallel-wave-04-integration.md](docs/development/parallel-wave-04-integration.md)) não é avaliação.

### Pull Requests da wave paralela (W4)

Integrados por merge commit (sem squash), com a lista real de commits preservada no GitHub e na `main`:

| Feature | Pull Request | Primeiro commit | Último commit | Merge na `main` | Relatório |
|---|---|---|---|---|---|
| F04 — API de parceiros | [#18](https://github.com/igorblopes/desafio-catraca/pull/18) | `7a2ff75` 2026-11-29T22:01:23Z | `78d5cd3` 2026-11-29T22:19:25Z | `1149585` 2026-11-29T22:31:52Z | [EVAL-F04-001](docs/features/F04-partner-api/evaluations/EVAL-F04-001-20261129.md) |
| F05 — Check-in | [#21](https://github.com/igorblopes/desafio-catraca/pull/21) | `0f88384` 2026-11-29T23:58:23Z | `b98a07b` 2026-11-30T10:16:28Z | `3a3efe6` 2026-11-30T10:25:03Z | [EVAL-F05-001](docs/features/F05-check-in/evaluations/EVAL-F05-001-20261130.md) |

Condição do brief: `first(F04) < last(F05)` **verdadeira**; `first(F05) < last(F04)` **falsa** (23:58:23Z não é anterior a 22:19:25Z). **Paralelismo não comprovado** (BLK-006). Evidência oficial: `node scripts/governance/check-parallelism.mjs --github igorblopes/desafio-catraca --pr F04=18 --pr F05=21` → [parallel-wave-04-prs.json](docs/development/evidence/parallel-wave-04-prs.json). Registro detalhado: [parallel-wave-04-evidence.md](docs/development/parallel-wave-04-evidence.md); integração, testes cross-feature e concorrência: [parallel-wave-04-integration.md](docs/development/parallel-wave-04-integration.md) e [evidências](docs/development/evidence/wave-04-integration/). Próxima etapa (F06): [HO-20261130-wave-5-F06](docs/handoffs/HO-20261130-wave-5-F06.md).

### Estado final do projeto

*Pendente.* Preenchido na homologação, com `node scripts/governance/validate-state.mjs --final` = 0.

## Contribuição

Branches `chore/`, `feature/<ID>-<slug>`, `fix/`; Conventional Commits; PR com o [template](.github/pull_request_template.md); merge sem squash. Ver [git-workflow.md](docs/development/git-workflow.md) e [conventions.md](docs/development/conventions.md).

## Próximos passos

1. ~~Passo 06 — Infraestrutura e harness mínimo~~: concluído (ver [local-environment.md](docs/development/local-environment.md) e [infrastructure-report.md](docs/development/infrastructure-report.md)).
2. ~~Passo 07 — Quality gates e estratégia de testes~~: implementado (ver [quality-gates-report.md](docs/development/quality-gates-report.md)).
3. ~~Passo 08 — Governança dos agentes~~: implementado (ver [governance-report.md](docs/development/governance-report.md)).
4. Concluir e avaliar a FND (W0); só então a F01 fica `READY` ([foundation-readiness.md](docs/development/foundation-readiness.md)).
5. Passo 09 — F01 (identidade), seguindo [docs/agents/implementer.md](docs/agents/implementer.md).
6. Passos 09–16 (F01–F06, integração da W4 e da W5): feitos; ver [Features e waves](#features-e-waves) e o [handoff de integração da F06](docs/features/F06-cancellation/handoff.md). Agora: Passo 17 — F07 (painel); pendente a decisão sobre BLK-006 (paralelismo).
